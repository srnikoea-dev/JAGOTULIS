package com.jagotulis;
import android.app.*; import android.content.*; import android.os.*; import android.view.*; import android.widget.*;
public class AlarmReceiver extends BroadcastReceiver {
  public void onReceive(Context c,Intent i){
    U.monthly(c);
    if("export".equals(i.getAction())){
      NotificationManager n=c.getSystemService(NotificationManager.class);
      n.createNotificationChannel(new NotificationChannel("e","Pengingat ekspor",NotificationManager.IMPORTANCE_DEFAULT));
      PendingIntent p=PendingIntent.getActivity(c,5,new Intent(c,MainActivity.class),PendingIntent.FLAG_IMMUTABLE);
      n.notify(2,new Notification.Builder(c,"e").setSmallIcon(R.drawable.logo).setContentTitle("Saatnya ekspor diary").setContentText("Buka Arsip Diary, lalu ekspor ke PDF atau backup.").setContentIntent(p).setAutoCancel(true).build());
      return;
    }
    if(Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())){ U.schedule(c); return; }
    c.startForegroundService(new Intent(c,RingService.class));
    if(U.sp(c).getBoolean("daily",true)) U.schedule(c); else U.sp(c).edit().remove("h").apply();
  }
}
