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
  boolean silent=p.getBoolean("silent",false);
  respondToCall(details,new CallResponse.Builder().setDisallowCall(false).setSilenceCall(silent).build());
  String number=details.getHandle()==null?"Unknown":details.getHandle().getSchemeSpecificPart();
  String line=number+" • "+DateFormat.getDateTimeInstance().format(new Date())+(silent?" • Silenced":" • Allowed");
  String log=line+"\n"+p.getString("screenEvents","");
  p.edit().putString("screenEvents",log.substring(0,Math.min(log.length(),6000))).apply();
 }
}
