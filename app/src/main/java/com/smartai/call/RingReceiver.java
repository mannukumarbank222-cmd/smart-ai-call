package com.smartai.call;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.telephony.TelephonyManager;

/** Receives Android's phone state broadcast. Duplicate deliveries are suppressed. */
public class RingReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (intent == null || !TelephonyManager.ACTION_PHONE_STATE_CHANGED.equals(intent.getAction())) return;
        Context c = context.getApplicationContext();
        SharedPreferences p = CallAnswer.prefs(c);
        String state = intent.getStringExtra(TelephonyManager.EXTRA_STATE);
        if (state == null) return;
        long now = System.currentTimeMillis();
        @SuppressWarnings("deprecation") String incoming = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER);
        if (TelephonyManager.EXTRA_STATE_RINGING.equals(state)) CallGreeter.updateNumber(incoming);
        String prior = p.getString("lastPhoneStateV9", "");
        long last = p.getLong("lastPhoneEventV9", 0L);
        // Android may broadcast the same state twice when call log permission is granted.
        if (state.equals(prior) && now >= last && now - last < 4000) return;
        p.edit().putString("lastPhoneStateV9", state).putLong("lastPhoneEventV9", now).apply();
        if (TelephonyManager.EXTRA_STATE_IDLE.equals(state)) {
            CallGreeter.cancel();
            CallAnswer.event(c,"IDLE: no ongoing call");
            return;
        }
        if (TelephonyManager.EXTRA_STATE_OFFHOOK.equals(state)) {
            CallAnswer.event(c,"OFFHOOK: call active or dialing (not proof of auto-answer)");
            return;
        }
        if (!TelephonyManager.EXTRA_STATE_RINGING.equals(state)) return;
        CallAnswer.event(c,"RINGING: incoming call detected");
        if (CallGreeter.enabled(p)) {
            final PendingResult aiPending = goAsync();
            if (CallGreeter.onRinging(c, incoming, aiPending)) return;
            aiPending.finish();
        }
        if (!p.getBoolean("autoAnswerV9", false)) {
            CallAnswer.event(c,"Auto-answer off; leaving call to user");
            return;
        }
        CallAnswer.request(c,true);
        // Some devices report ringing before Telecom is ready. Make at most one retry.
        final PendingResult pending = goAsync();
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            try {
                if (!p.getBoolean("autoAnswerV9", false)
                        || !TelephonyManager.EXTRA_STATE_RINGING.equals(p.getString("lastPhoneStateV9",""))
                        || p.getLong("lastPhoneEventV9",0L) != now) return;
                if (CallAnswer.stillRinging(c)) {
                    CallAnswer.event(c,"Still ringing; making one retry");
                    CallAnswer.request(c,true);
                }
            } finally { pending.finish(); }
        }, 1000L);
    }
}
