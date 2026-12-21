package com.jagotulis;
import android.app.*; import android.content.*; import android.os.*; import android.view.*; import android.widget.*;
import android.media.*;
public class RingService extends Service {
  static RingService me; MediaPlayer mp; float vol=1; long typed=0; Handler h=new Handler(Looper.getMainLooper());
  Runnable tick=new Runnable(){ public void run(){
    vol=System.currentTimeMillis()-typed<15000?0.08f:Math.min(1f,vol+0.1f);
    if(mp!=null) mp.setVolume(vol,vol); h.postDelayed(this,1000); }};
  public IBinder onBind(Intent i){ return null; }
  public int onStartCommand(Intent i,int f,int id){
    me=this;
    getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("a","Alarm",NotificationManager.IMPORTANCE_HIGH));
    PendingIntent p=PendingIntent.getActivity(this,3,new Intent(this,RingActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),PendingIntent.FLAG_IMMUTABLE);
    startForeground(1,new Notification.Builder(this,"a").setSmallIcon(R.drawable.logo).setContentTitle("JagoTulis").setContentText("Tulis Dulu Baru Bangun").setCategory(Notification.CATEGORY_ALARM).setContentIntent(p).setFullScreenIntent(p,true).setOngoing(true).build());
    if(mp==null) try{
      AudioManager am=getSystemService(AudioManager.class); am.setStreamVolume(AudioManager.STREAM_ALARM,am.getStreamMaxVolume(AudioManager.STREAM_ALARM),0);
      mp=new MediaPlayer(); mp.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build());
      android.net.Uri def=RingtoneManager.getActualDefaultRingtoneUri(this,RingtoneManager.TYPE_ALARM);
      String tone=U.sp(this).getString("tone",null);
      try{ mp.setDataSource(this,tone==null?def:android.net.Uri.parse(tone)); }catch(Exception x){ mp.reset(); mp.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()); mp.setDataSource(this,def); } mp.setLooping(true); mp.setWakeMode(this,PowerManager.PARTIAL_WAKE_LOCK); mp.prepare(); mp.start(); h.post(tick);
    }catch(Exception e){ mp=null; }
    if(android.provider.Settings.canDrawOverlays(this)) startActivity(new Intent(this,RingActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    return START_STICKY;
  }
  public void onDestroy(){ h.removeCallbacks(tick); if(mp!=null) mp.release(); me=null; }
}
