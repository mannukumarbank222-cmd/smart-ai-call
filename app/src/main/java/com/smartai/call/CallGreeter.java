package com.smartai.call;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.media.AudioAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.ContactsContract;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.telecom.TelecomManager;

import java.util.Locale;

/**
 * V11 experimental "AI answers": after a short delay the ringing call is answered (public Telecom API), the speaker is
 * turned on and Android's text-to-speech says a namaste with the user's name. Android gives third-party apps no way to
 * put audio straight into a SIM call, so the caller hears the greeting only through the phone's speaker and microphone.
 * Every step is written to the call diagnostics log so it can be checked on a real phone.
 */
final class CallGreeter {
    private CallGreeter() {}
    private static final Handler H = new Handler(Looper.getMainLooper());
    private static TextToSpeech tts;
    private static boolean ttsReady;
    private static long activeRing;
    private static String ringNumber;
    /** The broadcast is kept open until the greeting ends: Android 14+ freezes a background app the moment it closes,
     *  which stopped the greeting timer and the hang-up on the emulators. Released after at most 50 s. */
    private static BroadcastReceiver.PendingResult held;

    static void release() {
        BroadcastReceiver.PendingResult p = held; held = null;
        if (p != null) try { p.finish(); } catch (RuntimeException ignored) { }
    }

    /** Android sends RINGING twice (with and without the number); keep the number from whichever carries it. */
    static void updateNumber(String n) { if (n != null && !n.isEmpty()) ringNumber = n; }

    static boolean enabled(SharedPreferences p) { return p.getBoolean("aiAnswer", false); }

    static String firstName(SharedPreferences p) {
        String n = p.getString("userName", "").trim();
        int i = n.indexOf(' ');
        return i > 0 ? n.substring(0, i) : n;
    }

    /** Pure text builder (unit-tested): {name} is replaced with the first name of the person using the app. */
    static String greeting(String template, String name, boolean hindi) {
        String t = template == null || template.trim().isEmpty() ? defaultTemplate(hindi) : template;
        String n = name == null || name.trim().isEmpty() ? (hindi ? "जिन्हें आपने फ़ोन किया है, वे" : "the person you called") : name.trim();
        return t.replace("{name}", n);
    }

    static String defaultTemplate(boolean hindi) {
        return hindi
            ? "नमस्ते! मैं {name} का Smart AI सहायक बोल रहा हूँ। {name} अभी फ़ोन नहीं उठा पा रहे हैं। कृपया अपना नाम और काम मैसेज में भेज दीजिए, या थोड़ी देर बाद फिर कॉल कीजिए। धन्यवाद।"
            : "Hello! This is {name}'s Smart AI assistant. {name} can't take your call right now. Please send your name and the reason in a message, or call again a little later. Thank you.";
    }

    static int delaySeconds(SharedPreferences p) { return Math.max(2, Math.min(12, p.getInt("aiDelay", 5))); }

    static boolean isContact(Context c, String number) {
        if (number == null || number.isEmpty()) return false;
        if (c.checkSelfPermission("android.permission.READ_CONTACTS") != 0) return false;
        try (Cursor cur = c.getContentResolver().query(Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number)),
                new String[]{ContactsContract.PhoneLookup._ID}, null, null, null)) {
            return cur != null && cur.moveToFirst();
        } catch (RuntimeException e) { return false; }
    }

    static void warmUp(Context c) {
        if (tts != null) return;
        final Context app = c.getApplicationContext();
        tts = new TextToSpeech(app, s -> ttsReady = s == TextToSpeech.SUCCESS);
    }

    /** Called on RINGING. Returns true when the AI flow took the call (plain auto-answer is then skipped). */
    static boolean onRinging(Context c, String number, BroadcastReceiver.PendingResult pending) {
        final Context app = c.getApplicationContext();
        final SharedPreferences p = CallAnswer.prefs(app);
        if (!enabled(p)) return false;
        if (!CallAnswer.allowed(app)) { CallAnswer.event(app, "AI: call permission missing"); return false; }
        ringNumber = number;
        warmUp(app);
        final long ring = System.currentTimeMillis();
        activeRing = ring;
        release();
        held = pending;
        H.postDelayed(() -> { if (activeRing == ring || activeRing == 0) release(); }, 50000);
        int delay = delaySeconds(p);
        CallAnswer.event(app, "AI: will answer in " + delay + " s");
        H.postDelayed(() -> {
            boolean going = false;
            try {
                if (activeRing != ring) return;
                if (!CallAnswer.stillRinging(app)) { CallAnswer.event(app, "AI: call stopped ringing before answer"); return; }
                final String num = ringNumber;
                if (p.getBoolean("aiOnlyUnknown", true) && isContact(app, num)) { CallAnswer.event(app, "AI: saved contact, left to you"); return; }
                String r = CallAnswer.request(app, false);
                CallAnswer.event(app, "AI: " + r);
                if (!"Answer requested".equals(r)) return;
                logChat(app, num);
                going = true;
                H.postDelayed(() -> speakGreeting(app, ring), 1500);
            } finally {
                if (!going) release();
            }
        }, delay * 1000L);
        return true;
    }

    private static void logChat(Context app, String number) {
        SharedPreferences p = CallAnswer.prefs(app);
        String k = MainActivity.key(number == null ? "" : number);
        p.edit().putLong("ai_" + (k.isEmpty() ? "hidden" : k), System.currentTimeMillis()).putInt("aiCount", p.getInt("aiCount", 0) + 1).apply();
    }

    static void routeToSpeaker(Context app) {
        AudioManager am = app.getSystemService(AudioManager.class);
        if (am == null) return;
        try {
            if (Build.VERSION.SDK_INT >= 31) {
                for (AudioDeviceInfo d : am.getAvailableCommunicationDevices())
                    if (d.getType() == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER) { CallAnswer.event(app, "AI: speaker route " + am.setCommunicationDevice(d)); break; }
            }
            am.setSpeakerphoneOn(true);
            int max = am.getStreamMaxVolume(AudioManager.STREAM_VOICE_CALL);
            am.setStreamVolume(AudioManager.STREAM_VOICE_CALL, max, 0);
            am.setStreamVolume(AudioManager.STREAM_MUSIC, am.getStreamMaxVolume(AudioManager.STREAM_MUSIC), 0);
            CallAnswer.event(app, "AI: speakerphone " + am.isSpeakerphoneOn());
        } catch (RuntimeException e) { CallAnswer.event(app, "AI: speaker failed " + e.getClass().getSimpleName()); }
    }

    static void speakGreeting(Context app, long ring) {
        SharedPreferences p = CallAnswer.prefs(app);
        boolean hindi = p.getBoolean("hi", true);
        final String text = greeting(p.getString("aiGreeting", ""), firstName(p), hindi);
        routeToSpeaker(app);
        final boolean[] finished = {false};
        final Runnable after = () -> {
            if (finished[0]) return;
            finished[0] = true;
            if (p.getBoolean("aiHangUp", true)) H.postDelayed(() -> { endCall(app, ring); release(); }, 2500);
            else release();
        };
        // Android 14+ emulators never reported the voice-call stream finishing, so 14+ uses the media stream, and a
        // timer (about 0.1 s per letter, 6-30 s) makes sure the call is still hung up if "finished" never arrives.
        long limit = Math.max(6000, Math.min(28000, text.length() * 100L + 3000));
        H.postDelayed(() -> { if (!finished[0] && activeRing == ring) { CallAnswer.event(app, "AI: greeting timer ended"); after.run(); } }, limit);
        speak(app, text, hindi, () -> { CallAnswer.event(app, "AI: greeting finished"); after.run(); },
            Build.VERSION.SDK_INT >= 34 ? AudioAttributes.USAGE_MEDIA : AudioAttributes.USAGE_VOICE_COMMUNICATION);
    }

    /** Speaks text; also used by the "test greeting" button without any call. */
    static void speak(Context app, String text, boolean hindi, Runnable done, int usage) {
        warmUp(app);
        final long start = System.currentTimeMillis();
        Runnable attempt = new Runnable() { public void run() {
            if (!ttsReady) {
                if (System.currentTimeMillis() - start < 6000) { H.postDelayed(this, 300); return; }
                CallAnswer.event(app, "AI: text-to-speech not ready");
                if (done != null) done.run();
                return;
            }
            int lang = tts.setLanguage(Locale.forLanguageTag(hindi ? "hi-IN" : "en-IN"));
            if (lang < 0) CallAnswer.event(app, "AI: voice language missing on phone (" + lang + ")");
            tts.setAudioAttributes(new AudioAttributes.Builder().setUsage(usage).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
            tts.setSpeechRate(0.95f);
            tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override public void onStart(String id) { CallAnswer.event(app, "AI: speaking greeting"); }
                @Override public void onDone(String id) { if (done != null) H.post(done); }
                @Override public void onError(String id) { CallAnswer.event(app, "AI: speech error"); if (done != null) H.post(done); }
            });
            Bundle b = new Bundle();
            b.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1f);
            int r = tts.speak(text, TextToSpeech.QUEUE_FLUSH, b, "greet" + start);
            if (r != TextToSpeech.SUCCESS) { CallAnswer.event(app, "AI: speak failed " + r); if (done != null) done.run(); }
        }};
        H.post(attempt);
    }

    @SuppressWarnings("deprecation")
    static void endCall(Context app, long ring) {
        if (activeRing != ring) return;
        try {
            if (Build.VERSION.SDK_INT >= 28) {
                TelecomManager t = app.getSystemService(TelecomManager.class);
                boolean ok = t != null && t.endCall();
                CallAnswer.event(app, "AI: end call " + (ok ? "requested" : "not allowed by phone"));
            } else CallAnswer.event(app, "AI: end call needs Android 9+");
        } catch (RuntimeException e) { CallAnswer.event(app, "AI: end call failed " + e.getClass().getSimpleName()); }
        AudioManager am = app.getSystemService(AudioManager.class);
        try { if (am != null) { am.setSpeakerphoneOn(false); if (Build.VERSION.SDK_INT >= 31) am.clearCommunicationDevice(); } } catch (RuntimeException ignored) { }
    }

    static void cancel() { activeRing = 0; release(); }
}
