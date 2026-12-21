package com.jagotulis;
import android.app.*; import android.content.*; import android.os.*; import android.view.*; import android.widget.*;
import android.graphics.Typeface; import android.graphics.drawable.GradientDrawable; import java.text.SimpleDateFormat; import java.util.*;
class U {
  static SharedPreferences sp(Context c){ return c.getSharedPreferences("j",0); }
  static String date(Calendar k){ return new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(k.getTime()); }
  static void schedule(Context c){
    int h=sp(c).getInt("h",-1); if(h<0) return;
    Calendar k=Calendar.getInstance(); k.set(Calendar.HOUR_OF_DAY,h); k.set(Calendar.MINUTE,sp(c).getInt("m",0)); k.set(Calendar.SECOND,0);
    if(k.getTimeInMillis()<=System.currentTimeMillis()) k.add(Calendar.DATE,1);
    PendingIntent p=PendingIntent.getBroadcast(c,1,new Intent(c,AlarmReceiver.class),PendingIntent.FLAG_IMMUTABLE);
    PendingIntent s=PendingIntent.getActivity(c,2,new Intent(c,MainActivity.class),PendingIntent.FLAG_IMMUTABLE);
    c.getSystemService(AlarmManager.class).setAlarmClock(new AlarmManager.AlarmClockInfo(k.getTimeInMillis(),s),p);
  }
  static int target(Context c){ return sp(c).getInt("target",100); }
  static String nice(String key){ try{ return new SimpleDateFormat("EEEE, d MMMM yyyy",new Locale("id")).format(new SimpleDateFormat("yyyy-MM-dd",Locale.US).parse(key)); }catch(Exception e){ return key; } }
  static void monthly(Context c){ Calendar k=Calendar.getInstance(); k.set(Calendar.DAY_OF_MONTH,1); k.set(Calendar.HOUR_OF_DAY,9); k.set(Calendar.MINUTE,0); k.set(Calendar.SECOND,0);
    if(k.getTimeInMillis()<=System.currentTimeMillis()) k.add(Calendar.MONTH,1);
    c.getSystemService(AlarmManager.class).setAndAllowWhileIdle(0,k.getTimeInMillis(),PendingIntent.getBroadcast(c,4,new Intent(c,AlarmReceiver.class).setAction("export"),PendingIntent.FLAG_IMMUTABLE)); }
  static int count(String t){
    int n=0; String last=""; Map<String,Integer> m=new HashMap<>();
    for(String w:t.toLowerCase().split("\\s+")){
      w=w.replaceAll("[^a-z]","");
      if(w.length()<2||w.length()>20||!w.matches(".*[aiueo].*")||w.matches(".*(.)\\1\\1.*")||w.matches(".*[^aiueo]{5}.*")||w.equals(last)) continue;
      last=w; int x=m.getOrDefault(w,0)+1; m.put(w,x); if(x<=4) n++;
    }
    return m.size()>=Math.min(n,40)?n:m.size();
  }
  static final int BLUE=0xFF0A5BD3, INK=0xFF14213D, BG=0xFFF3F6FC;
  static int dp(Context c,int v){ return (int)(v*c.getResources().getDisplayMetrics().density); }
  static Typeface font(Context c,int w){ return new Typeface.Builder(c.getAssets(),"jakarta.ttf").setFontVariationSettings("'wght' "+w).build(); }
  static GradientDrawable shape(Context c,int r,int... col){ GradientDrawable g=new GradientDrawable(); if(col.length>1){ g.setOrientation(GradientDrawable.Orientation.TL_BR); g.setColors(col); } else g.setColor(col[0]); g.setCornerRadius(dp(c,r)); return g; }
  static void add(LinearLayout l,View v){ LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.setMargins(0,dp(l.getContext(),6),0,dp(l.getContext(),6)); l.addView(v,p); }
  static LinearLayout col(Activity a){
    LinearLayout l=new LinearLayout(a); l.setOrientation(1); int m=dp(a,20); l.setPadding(m,m,m,m);
    ScrollView s=new ScrollView(a); s.setBackgroundColor(BG); s.setFitsSystemWindows(true); s.addView(l); a.setContentView(s);
    a.getWindow().setStatusBarColor(BG); a.getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR); return l;
  }
  static LinearLayout card(LinearLayout l){ Context c=l.getContext(); LinearLayout k=new LinearLayout(c); k.setOrientation(1); int m=dp(c,16); k.setPadding(m,m,m,m); k.setBackground(shape(c,20,-1)); k.setElevation(dp(c,2)); add(l,k); return k; }
  static View header(LinearLayout l,String t,String sub){ Context c=l.getContext(); LinearLayout k=card(l); k.setBackground(shape(c,24,0xFF12A8F4,BLUE,0xFF07358F));
    TextView a=text(k,t,24); a.setTextColor(-1); a.setTypeface(font(c,800)); text(k,sub,14).setTextColor(0xFFFFE08A); return k; }
  static TextView text(LinearLayout l,String t,int size){ TextView v=new TextView(l.getContext()); v.setText(t); v.setTextSize(size); v.setTextColor(INK); v.setTypeface(font(l.getContext(),size>18?700:500)); v.setPadding(0,dp(l.getContext(),4),0,dp(l.getContext(),4)); l.addView(v); return v; }
  static void input(EditText e){ Context c=e.getContext(); GradientDrawable g=shape(c,16,-1); g.setStroke(dp(c,1),0xFFD5DEEE); e.setBackground(g); int m=dp(c,16); e.setPadding(m,m,m,m); e.setTextSize(16); e.setTextColor(INK); e.setTypeface(font(c,500)); e.setGravity(48); }
  static Button btn(LinearLayout l,String t,Runnable r){ Context c=l.getContext(); Button b=new Button(c); b.setText(t); b.setAllCaps(false); b.setTextSize(15); b.setTypeface(font(c,700)); b.setTextColor(-1); b.setStateListAnimator(null); b.setBackground(shape(c,14,0xFF1484F0,BLUE)); b.setMinHeight(dp(c,52)); b.setOnClickListener(v->r.run()); add(l,b); return b; }
  static void ghost(Button b){ Context c=b.getContext(); GradientDrawable g=shape(c,14,0xFFE8F0FD); b.setBackground(g); b.setTextColor(BLUE); }
}
