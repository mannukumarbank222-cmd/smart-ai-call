package com.smartai.call;
import android.telecom.Call;
import android.telecom.CallScreeningService;
import android.os.Build;
import android.content.SharedPreferences;
import java.text.DateFormat;
import java.util.Date;
public class ScreenService extends CallScreeningService {
 @Override public void onScreenCall(Call.Details details) {
  if(Build.VERSION.SDK_INT<29 || details.getCallDirection()!=Call.Details.DIRECTION_INCOMING) return;
  SharedPreferences p=getSharedPreferences("MainActivity",MODE_PRIVATE);
  String number=details.getHandle()==null?"Unknown":details.getHandle().getSchemeSpecificPart();
  if(!p.getBoolean("assistantOn",true)){respondToCall(details,new CallResponse.Builder().setDisallowCall(false).build());return;}
  boolean muted=p.getStringSet("mutedNumbers",new java.util.HashSet<String>()).contains(MainActivity.key(number));
  boolean silent=p.getBoolean("silent",false)||muted;
  respondToCall(details,new CallResponse.Builder().setDisallowCall(false).setSilenceCall(silent).build());
  String line=number+" • "+DateFormat.getDateTimeInstance().format(new Date())+(muted?" • Muted":silent?" • Silenced":" • Allowed");
  String log=line+"\n"+p.getString("screenEvents","");
  p.edit().putString("screenEvents",log.substring(0,Math.min(log.length(),6000))).apply();
 }
}
