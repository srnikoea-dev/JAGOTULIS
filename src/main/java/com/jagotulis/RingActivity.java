package com.jagotulis;
import android.app.*; import android.content.*; import android.os.*; import android.view.*; import android.widget.*;
import android.text.*; import java.util.*;
public class RingActivity extends Activity {
  static final String BYPASS="saya dalam keadaan darurat dan harus mematikan alarm ini sekarang";
  public void onCreate(Bundle b){
    super.onCreate(b); LinearLayout l=U.col(this);
    String[] q={"Apa 3 hal menarik kemarin?","Bagaimana perasaanmu kemarin?","Apa yang kamu pelajari kemarin?","Siapa yang membuatmu bersyukur kemarin?"};
    View title=U.header(l,"JagoTulis","Tulis Dulu Baru Bangun");
    LinearLayout kartu=U.card(l); U.text(kartu,q[new Random().nextInt(q.length)],17);
    TextView info=U.text(kartu,"0 / 100 kata",22);
    ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal); kartu.addView(bar,-1,-2); bar.setProgressTintList(android.content.res.ColorStateList.valueOf(0xFFF5A800));
    EditText e=box(l); e.setText(U.sp(this).getString("draft",""));
    Button off=U.btn(l,"Matikan Alarm",()->{ Calendar y=Calendar.getInstance(); y.add(Calendar.DATE,-1); String k="d_"+U.date(y), old=U.sp(this).getString(k,"");
      U.sp(this).edit().putString(k,(old.isEmpty()?"":old+"\n\n")+e.getText()).remove("draft").apply(); stop(); });
    Runnable upd=()->{ int n=U.count(e.getText().toString()); info.setText(n+" / 100 kata"+(n>150?" (sudah lebih dari cukup)":"")); bar.setProgress(n); off.setEnabled(n>=100); off.setAlpha(n>=100?1f:0.4f); };
    watch(e,upd); upd.run();
    Handler h=new Handler(); Runnable sos=()->emergency();
    title.setOnTouchListener((v,m)->{ if(m.getAction()==0) h.postDelayed(sos,10000); else if(m.getAction()==1||m.getAction()==3) h.removeCallbacks(sos); return true; });
  }
  EditText box(LinearLayout l){
    EditText e=new EditText(this){ public boolean onTextContextMenuItem(int id){ return false; } };
    U.input(e); e.setMinLines(7); e.setLongClickable(false); e.setTextIsSelectable(false); e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
    e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE); U.add(l,e); return e;
  }
  void watch(EditText e,Runnable r){
    e.addTextChangedListener(new TextWatcher(){ int at,added; boolean busy;
      public void beforeTextChanged(CharSequence s,int a,int b,int c){}
      public void onTextChanged(CharSequence s,int a,int before,int c){ at=a; added=c-before; }
      public void afterTextChanged(Editable s){
        if(busy) return;
        if(added>25){ busy=true; s.delete(at+Math.max(0,s.length()>at?0:0),Math.min(s.length(),at+added)); busy=false; }
        else if(added>0&&RingService.me!=null) RingService.me.typed=System.currentTimeMillis();
        U.sp(RingActivity.this).edit().putString("draft",s.toString()).apply(); r.run(); }});
  }
  void emergency(){
    LinearLayout l=new LinearLayout(this); l.setOrientation(1); int m=U.dp(this,20); l.setPadding(m,m,m,0); U.text(l,"Ketik persis: "+BYPASS,16);
    String draft=U.sp(this).getString("draft",""); EditText e=box(l); watch(e,()->{});
    new AlertDialog.Builder(this).setTitle("Darurat").setView(l).setNegativeButton("Batal",null)
      .setPositiveButton("Matikan",(d,w)->{ if(e.getText().toString().trim().equalsIgnoreCase(BYPASS)) stop(); })
      .setOnDismissListener(d->U.sp(this).edit().putString("draft",draft).apply()).show();
  }
  void stop(){ stopService(new Intent(this,RingService.class)); finish(); }
  public void onBackPressed(){}
  public boolean dispatchKeyEvent(KeyEvent k){ int c=k.getKeyCode(); return c==24||c==25||c==164||super.dispatchKeyEvent(k); }
}
