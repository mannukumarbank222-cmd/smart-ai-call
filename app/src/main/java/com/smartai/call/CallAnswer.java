package com.smartai.call;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.telecom.TelecomManager;
import android.telecom.VideoProfile;
import android.telephony.TelephonyManager;

import java.text.DateFormat;
import java.util.Date;

/** Only uses public Telecom APIs; no hidden API, root or audio injection. */
final class CallAnswer {
    private CallAnswer() {}
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("MainActivity", Context.MODE_PRIVATE); }
    static boolean allowed(Context c) {
        return Build.VERSION.SDK_INT >= 26
            && c.checkSelfPermission(Manifest.permission.ANSWER_PHONE_CALLS) == PackageManager.PERMISSION_GRANTED
            && c.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED;
    }
    static void event(Context c, String status) {
        SharedPreferences p = prefs(c);
        String line = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM).format(new Date()) + " • " + status;
        String all = line + "\n" + p.getString("answerEventsV9", "");
        p.edit().putString("answerStatus", line).putString("answerEventsV9", all.substring(0, Math.min(6500, all.length()))).apply();
    }
    static String request(Context c, boolean automatic) {
        if (automatic && !prefs(c).getBoolean("autoAnswerV9", false)) return "Auto-answer off";
        if (!allowed(c)) { event(c,"Missing call permission / Android below 8"); return "Missing call permission"; }
        try {
            TelecomManager t = c.getSystemService(TelecomManager.class);
            if (t == null) { event(c,"Telecom unavailable"); return "Telecom unavailable"; }
            if (!stillRinging(c)) { event(c,"No ringing call at time of request"); return "No ringing call"; }
            // Calls are answered as audio only. A request does not prove connection.
            t.acceptRingingCall(VideoProfile.STATE_AUDIO_ONLY);
            event(c,automatic ? "Automatic answer requested" : "Manual answer requested");
            return "Answer requested";
        } catch (RuntimeException e) {
            event(c,"Answer failed: " + e.getClass().getSimpleName());
            return "Answer failed: " + e.getClass().getSimpleName();
        }
    }
    static boolean stillRinging(Context c) {
        if (!allowed(c)) return false;
        try {
            TelephonyManager phone = c.getSystemService(TelephonyManager.class);
            return phone != null && phone.getCallState() == TelephonyManager.CALL_STATE_RINGING;
        } catch (RuntimeException e) { return false; }
    }
}
