package com.jagotulis;
import android.app.*; import android.content.*; import android.os.*; import android.view.*; import android.widget.*;
public class AlarmReceiver extends BroadcastReceiver {
  public void onReceive(Context c,Intent i){
    if(!Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())) c.startForegroundService(new Intent(c,RingService.class));
    U.schedule(c);
  }
}
