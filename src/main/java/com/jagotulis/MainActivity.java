package com.jagotulis;
import android.app.*; import android.content.*; import android.os.*; import android.view.*; import android.widget.*;
import android.graphics.*; import android.graphics.pdf.PdfDocument; import android.net.Uri; import android.text.*;
import java.io.*; import java.security.MessageDigest; import java.util.*;
public class MainActivity extends Activity {
  Calendar month=Calendar.getInstance(); String day; int screen;
  public void onCreate(Bundle b){ super.onCreate(b); if(b!=null) day=b.getString("day");
    getWindow().setBackgroundDrawableResource(android.R.color.white);
    if(Build.VERSION.SDK_INT>=33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},0);
    if(Build.VERSION.SDK_INT>=34&&!getSystemService(NotificationManager.class).canUseFullScreenIntent()) startActivity(new Intent("android.settings.MANAGE_APP_USE_FULL_SCREEN_INTENT",Uri.parse("package:"+getPackageName())));
    home(); }
  protected void onSaveInstanceState(Bundle b){ b.putString("day",day); }
  protected void onResume(){ super.onResume(); if(RingService.me!=null) startActivity(new Intent(this,RingActivity.class)); }
  public void onBackPressed(){ if(screen==0) finish(); else if(screen==1) home(); else calendar(); }
  void home(){ screen=0; LinearLayout l=U.col(this);
    U.header(l,"JagoTulis","Tulis Dulu Baru Bangun");
    int h=U.sp(this).getInt("h",-1);
    LinearLayout k=U.card(l);
    ImageView i=new ImageView(this); i.setImageResource(R.drawable.logo); k.addView(i,-1,U.dp(this,120));
    U.text(k,"Alarm harian",14).setGravity(17);
    TextView t=U.text(k,h<0?"--:--":String.format("%02d:%02d",h,U.sp(this).getInt("m",0)),56); t.setGravity(17); t.setTextColor(U.BLUE);
    U.btn(k,"Atur Alarm",()->new TimePickerDialog(this,(p,hh,mm)->{ U.sp(this).edit().putInt("h",hh).putInt("m",mm).apply(); U.schedule(this); home(); },6,0,true).show());
    U.ghost(U.btn(l,"Arsip Diary  🔒",this::pin));
    U.text(l,"Dikembangkan oleh Niko EA, M.Pd",12).setGravity(17); }
  String hash(String s){ try{ return Arrays.toString(MessageDigest.getInstance("SHA-256").digest(s.getBytes())); }catch(Exception e){ return s; } }
  void pin(){ String saved=U.sp(this).getString("pin",null); EditText e=new EditText(this); e.setInputType(18);
    new AlertDialog.Builder(this).setTitle(saved==null?"Buat PIN (min. 4 angka)":"Masukkan PIN").setView(e).setPositiveButton("OK",(d,w)->{ String p=e.getText().toString();
      if(saved==null&&p.length()>=4){ U.sp(this).edit().putString("pin",hash(p)).apply(); calendar(); }
      else if(hash(p).equals(saved)) calendar(); else Toast.makeText(this,"PIN salah / terlalu pendek",0).show(); }).show(); }
  void calendar(){ screen=1; LinearLayout l=U.col(this);
    U.header(l,"Arsip Diary",String.format(new Locale("id"),"%tB %<tY",month));
    U.ghost(U.btn(l,"‹  Bulan sebelumnya",()->{month.add(2,-1); calendar();})); U.ghost(U.btn(l,"Bulan berikutnya  ›",()->{month.add(2,1); calendar();}));
    GridLayout g=new GridLayout(this); g.setColumnCount(7); LinearLayout card=U.card(l); card.setPadding(U.dp(this,8),U.dp(this,8),U.dp(this,8),U.dp(this,8)); card.addView(g);
    int w=(getResources().getDisplayMetrics().widthPixels-U.dp(this,56))/7;
    Calendar k=(Calendar)month.clone(); k.set(5,1); int blank=k.get(7)-1, max=k.getActualMaximum(5);
    for(String s:"Min Sen Sel Rab Kam Jum Sab".split(" ")) cell(g,s,w);
    for(int i=0;i<blank;i++) cell(g,"",w);
    for(int d=1;d<=max;d++){ k.set(5,d); String key=U.date(k); TextView c=cell(g,""+d,w);
      if(U.sp(this).contains("d_"+key)) c.setBackground(U.shape(this,30,0xFFFFD54F)); c.setOnClickListener(v->{day=key; edit();}); }
    U.btn(l,"Ekspor semua ke PDF",()->startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/pdf").putExtra(Intent.EXTRA_TITLE,"JagoTulis.pdf"),2)); }
  TextView cell(GridLayout g,String s,int w){ TextView t=new TextView(this); t.setText(s); t.setGravity(17); t.setTextColor(U.INK); t.setTypeface(U.font(this,600)); g.addView(t,new ViewGroup.LayoutParams(w,w)); return t; }
  File photo(String d){ return new File(getFilesDir(),d+".jpg"); }
  Bitmap load(File f){ BitmapFactory.Options o=new BitmapFactory.Options(); o.inSampleSize=4; return f.exists()?BitmapFactory.decodeFile(f.getPath(),o):null; }
  void edit(){ screen=2; LinearLayout l=U.col(this); U.header(l,"Diary",day);
    EditText e=new EditText(this); e.setText(U.sp(this).getString("d_"+day,"")); e.setHint("Belum ada tulisan"); e.setInputType(0x20001); U.input(e); e.setMinLines(8); U.add(l,e);
    Runnable save=()->U.sp(this).edit().putString("d_"+day,e.getText().toString()).apply();
    Bitmap b=load(photo(day)); if(b!=null){ ImageView i=new ImageView(this); i.setImageBitmap(b); i.setAdjustViewBounds(true); l.addView(i); U.ghost(U.btn(l,"Hapus foto",()->{save.run(); photo(day).delete(); edit();})); }
    U.ghost(U.btn(l,"Tambah / ganti foto",()->{save.run(); startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),1);}));
    U.btn(l,"Simpan",()->{save.run(); calendar();}); }
  protected void onActivityResult(int req,int res,Intent data){ if(res!=-1||data==null) return;
    try{
      if(req==1){ try(InputStream in=getContentResolver().openInputStream(data.getData()); OutputStream o=new FileOutputStream(photo(day))){ byte[] buf=new byte[8192]; for(int n;(n=in.read(buf))>0;) o.write(buf,0,n); } edit(); }
      else { pdf(data.getData()); Toast.makeText(this,"PDF tersimpan",0).show(); }
    }catch(Exception x){ Toast.makeText(this,"Gagal: "+x.getMessage(),1).show(); } }
  void pdf(Uri u)throws IOException{ PdfDocument doc=new PdfDocument(); TextPaint tp=new TextPaint(); tp.setTextSize(12); tp.setTypeface(U.font(this,500)); int no=0;
    for(String key:new TreeSet<>(U.sp(this).getAll().keySet())){ if(!key.startsWith("d_")) continue; String d=key.substring(2);
      StaticLayout s=StaticLayout.Builder.obtain("JagoTulis · "+d+"\n\n"+U.sp(this).getString(key,""),0,("JagoTulis · "+d+"\n\n"+U.sp(this).getString(key,"")).length(),tp,515).build();
      Bitmap b=load(photo(d)); int line=0; boolean pic=b!=null;
      while(line<s.getLineCount()||pic){ PdfDocument.Page p=doc.startPage(new PdfDocument.PageInfo.Builder(595,842,++no).create()); Canvas c=p.getCanvas(); int y=40;
        if(line<s.getLineCount()){ int top=s.getLineTop(line), end=line; while(end<s.getLineCount()&&s.getLineBottom(end)-top<=760) end++;
          int h=s.getLineTop(end)-top; c.save(); c.clipRect(40,40,555,40+h); c.translate(40,40-top); s.draw(c); c.restore(); line=end; y+=h+20; }
        if(pic&&line>=s.getLineCount()&&y<600){ float f=Math.min(515f/b.getWidth(),(802f-y)/b.getHeight()); c.drawBitmap(b,null,new RectF(40,y,40+b.getWidth()*f,y+b.getHeight()*f),null); pic=false; }
        doc.finishPage(p); } }
    try(OutputStream o=getContentResolver().openOutputStream(u)){ doc.writeTo(o); } doc.close(); }
}
