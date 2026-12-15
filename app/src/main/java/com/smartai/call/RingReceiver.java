package com.smartai.call;
import android.content.*;
import android.os.Build;
import android.telecom.TelecomManager;
import android.telephony.TelephonyManager;
import android.content.pm.PackageManager;
import java.util.Date;
public class RingReceiver extends BroadcastReceiver {
 @Override public void onReceive(Context c, Intent i){
 if(!TelephonyManager.ACTION_PHONE_STATE_CHANGED.equals(i.getAction()))return;
 android.content.SharedPreferences p=c.getSharedPreferences("MainActivity",0);
 String state=i.getStringExtra(TelephonyManager.EXTRA_STATE);
 if(!p.getBoolean("autoAnswer",false))return;
 if(TelephonyManager.EXTRA_STATE_OFFHOOK.equals(state)){p.edit().putString("answerStatus",new Date()+" : OFFHOOK (call active or dialing)").apply();return;}
 if(!TelephonyManager.EXTRA_STATE_RINGING.equals(state))return;
 String result;
 try {if(Build.VERSION.SDK_INT<26||c.checkSelfPermission(android.Manifest.permission.ANSWER_PHONE_CALLS)!=PackageManager.PERMISSION_GRANTED)throw new SecurityException("Missing permission or Android version");
 TelecomManager t=c.getSystemService(TelecomManager.class);if(t==null)throw new IllegalStateException("Telecom unavailable");t.acceptRingingCall();result="Answer requested; check OFFHOOK and caller";
 }catch(Exception e){result="Answer failed: "+e.getClass().getSimpleName()+" "+e.getMessage();}
 p.edit().putString("answerStatus",new Date()+" : "+result).apply();
 }
}
