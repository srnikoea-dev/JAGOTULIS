package com.jagotulis;
import android.app.*; import android.content.*; import android.os.*; import android.view.*; import android.widget.*;
import android.graphics.*; import android.graphics.pdf.PdfDocument; import android.net.Uri; import android.text.*;
import java.io.*; import java.util.zip.*; import org.json.JSONObject; import android.media.RingtoneManager; import android.provider.Settings; import java.security.MessageDigest; import java.util.*;
public class MainActivity extends Activity {
  Calendar month=Calendar.getInstance(); String day; int screen;
  public void onCreate(Bundle b){ super.onCreate(b); if(b!=null) day=b.getString("day");
    getWindow().setBackgroundDrawableResource(android.R.color.white);
    if(Build.VERSION.SDK_INT>=33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},0);
    if(Build.VERSION.SDK_INT>=34&&!getSystemService(NotificationManager.class).canUseFullScreenIntent()) startActivity(new Intent("android.settings.MANAGE_APP_USE_FULL_SCREEN_INTENT",Uri.parse("package:"+getPackageName())));
    U.monthly(this); home(); }
  protected void onSaveInstanceState(Bundle b){ b.putString("day",day); }
  protected void onResume(){ super.onResume(); if(screen==0) home(); else if(screen==3) settings(); if(RingService.me!=null) startActivity(new Intent(this,RingActivity.class)); }
  public void onBackPressed(){ if(screen==0) finish(); else if(screen==1||screen==3) home(); else calendar(); }
  void home(){ screen=0; LinearLayout l=U.col(this);
    U.header(l,"JagoTulis","Tulis Dulu Baru Bangun");
    int h=U.sp(this).getInt("h",-1);
    LinearLayout k=U.card(l);
    ImageView i=new ImageView(this); i.setImageResource(R.drawable.logo); k.addView(i,-1,U.dp(this,120));
    U.text(k,"Alarm harian",14).setGravity(17);
    TextView t=U.text(k,h<0?"--:--":String.format("%02d:%02d",h,U.sp(this).getInt("m",0)),56); t.setGravity(17); t.setTextColor(U.BLUE);
    U.btn(k,"Atur Alarm",()->new TimePickerDialog(this,(p,hh,mm)->{ U.sp(this).edit().putInt("h",hh).putInt("m",mm).apply(); U.schedule(this); home(); },6,0,true).show());
    U.ghost(U.btn(l,"Arsip Diary  🔒",this::pin));
    U.ghost(U.btn(l,"Pengaturan  ⚙",this::settings));
    if(!Settings.canDrawOverlays(this)) U.ghost(U.btn(l,"Aktifkan layar tulis otomatis",this::overlay));
    U.text(l,"Dikembangkan oleh Niko EA, M.Pd",12).setGravity(17); }
  void overlay(){ startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName()))); }
  void settings(){ screen=3; LinearLayout l=U.col(this); U.header(l,"Pengaturan","Sesuaikan alarm Anda");
    LinearLayout k=U.card(l); U.text(k,"Jumlah kata minimal",16); RadioGroup g=new RadioGroup(this); k.addView(g);
    for(int n:new int[]{100,150,200}){ RadioButton r=new RadioButton(this); r.setText(n+" kata"); r.setId(n); g.addView(r); }
    g.check(U.target(this)); g.setOnCheckedChangeListener((x,id)->U.sp(this).edit().putInt("target",id).apply());
    CheckBox c=new CheckBox(this); c.setText("Ulangi alarm setiap hari"); c.setChecked(U.sp(this).getBoolean("daily",true)); c.setOnCheckedChangeListener((x,v)->U.sp(this).edit().putBoolean("daily",v).apply()); k.addView(c);
    U.text(l,"Nada alarm: "+U.sp(this).getString("toneName","Bawaan HP"),15);
    U.btn(l,"Pilih nada dering HP",()->startActivityForResult(new Intent(RingtoneManager.ACTION_RINGTONE_PICKER).putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE,RingtoneManager.TYPE_ALARM).putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT,false),5));
    U.ghost(U.btn(l,"Pilih file musik",()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("audio/*").addCategory(Intent.CATEGORY_OPENABLE),6)));
    U.ghost(U.btn(l,Settings.canDrawOverlays(this)?"Layar tulis otomatis: aktif ✓":"Aktifkan layar tulis otomatis",this::overlay)); }
  String hash(String s){ try{ return Arrays.toString(MessageDigest.getInstance("SHA-256").digest(s.getBytes())); }catch(Exception e){ return s; } }
  void pin(){ String saved=U.sp(this).getString("pin",null); EditText e=new EditText(this); e.setInputType(18);
    new AlertDialog.Builder(this).setTitle(saved==null?"Buat PIN (min. 4 angka)":"Masukkan PIN").setView(e).setNeutralButton(saved==null?null:"Lupa PIN?",(d,w)->forgot()).setPositiveButton("OK",(d,w)->{ String p=e.getText().toString();
      if(saved==null&&p.length()>=4){ U.sp(this).edit().putString("pin",hash(p)).apply(); calendar(); }
      else if(hash(p).equals(saved)) calendar(); else Toast.makeText(this,"PIN salah / terlalu pendek",0).show(); }).show(); }
  void forgot(){ Intent i=getSystemService(KeyguardManager.class).createConfirmDeviceCredentialIntent("Lupa PIN","Buka kunci HP untuk membuat PIN baru");
    if(i!=null) startActivityForResult(i,7); else Toast.makeText(this,"Aktifkan dulu kunci layar HP, lalu coba lagi",1).show(); }
  void backup(Uri u)throws IOException{ try(ZipOutputStream z=new ZipOutputStream(getContentResolver().openOutputStream(u))){
      JSONObject o=new JSONObject();
      for(String key:U.sp(this).getAll().keySet()) if(key.startsWith("d_")) try{ o.put(key,U.sp(this).getString(key,"")); }catch(Exception e){ throw new IOException(e); }
      z.putNextEntry(new ZipEntry("diary.json")); z.write(o.toString().getBytes("UTF-8"));
      for(File f:getFilesDir().listFiles()) if(f.getName().endsWith(".jpg")){ z.putNextEntry(new ZipEntry(f.getName())); try(InputStream in=new FileInputStream(f)){ copy(in,z); } } } }
  void restore(Uri u)throws Exception{ boolean ok=false; try(ZipInputStream z=new ZipInputStream(getContentResolver().openInputStream(u))){
      for(ZipEntry e;(e=z.getNextEntry())!=null;){
        if(e.getName().equals("diary.json")){ ByteArrayOutputStream b=new ByteArrayOutputStream(); copy(z,b); JSONObject o=new JSONObject(b.toString("UTF-8")); SharedPreferences.Editor ed=U.sp(this).edit();
          for(Iterator<String> it=o.keys();it.hasNext();){ String key=it.next(); if(key.startsWith("d_")) ed.putString(key,o.getString(key)); } ed.apply(); ok=true; }
        else if(e.getName().matches("\\d{4}-\\d{2}-\\d{2}\\.jpg")) try(OutputStream o=new FileOutputStream(new File(getFilesDir(),e.getName()))){ copy(z,o); } } }
    if(!ok) throw new IOException("Bukan file backup JagoTulis"); }
  void copy(InputStream in,OutputStream o)throws IOException{ byte[] b=new byte[8192]; for(int n;(n=in.read(b))>0;) o.write(b,0,n); }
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
    U.ghost(U.btn(l,"Backup ke Google Drive",()->startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/zip").putExtra(Intent.EXTRA_TITLE,"JagoTulis-backup-"+U.date(Calendar.getInstance())+".zip"),3)));
    U.ghost(U.btn(l,"Pulihkan dari backup",()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),4)));
    U.btn(l,"Ekspor semua ke PDF",()->startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/pdf").putExtra(Intent.EXTRA_TITLE,"JagoTulis.pdf"),2)); }
  TextView cell(GridLayout g,String s,int w){ TextView t=new TextView(this); t.setText(s); t.setGravity(17); t.setTextColor(U.INK); t.setTypeface(U.font(this,600)); g.addView(t,new ViewGroup.LayoutParams(w,w)); return t; }
  File photo(String d){ return new File(getFilesDir(),d+".jpg"); }
  Bitmap load(File f){ BitmapFactory.Options o=new BitmapFactory.Options(); o.inSampleSize=4; return f.exists()?BitmapFactory.decodeFile(f.getPath(),o):null; }
  void edit(){ screen=2; LinearLayout l=U.col(this); U.header(l,"Diary",U.nice(day));
    EditText e=new EditText(this); e.setText(U.sp(this).getString("d_"+day,"")); e.setHint("Belum ada tulisan"); e.setInputType(0x20001); U.input(e); e.setMinLines(8); U.add(l,e);
    Runnable save=()->U.sp(this).edit().putString("d_"+day,e.getText().toString()).apply();
    Bitmap b=load(photo(day)); if(b!=null){ ImageView i=new ImageView(this); i.setImageBitmap(b); i.setAdjustViewBounds(true); l.addView(i); U.ghost(U.btn(l,"Hapus foto",()->{save.run(); photo(day).delete(); edit();})); }
    U.ghost(U.btn(l,"Tambah / ganti foto",()->{save.run(); startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),1);}));
    U.btn(l,"Simpan",()->{save.run(); calendar();}); }
  protected void onActivityResult(int req,int res,Intent data){ if(res!=-1) return;
    if(req==7){ U.sp(this).edit().remove("pin").apply(); pin(); return; }
    if(data==null) return;
    try{
      if(req==1){ try(InputStream in=getContentResolver().openInputStream(data.getData()); OutputStream o=new FileOutputStream(photo(day))){ byte[] buf=new byte[8192]; for(int n;(n=in.read(buf))>0;) o.write(buf,0,n); } edit(); }
      else if(req==2){ pdf(data.getData()); Toast.makeText(this,"PDF tersimpan",0).show(); }
      else if(req==3){ backup(data.getData()); Toast.makeText(this,"Backup tersimpan",0).show(); }
      else if(req==4){ restore(data.getData()); Toast.makeText(this,"Diary dipulihkan",0).show(); calendar(); }
      else { Uri u=req==5?data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI):data.getData(); if(u==null) return; String name="Nada pilihan";
        if(req==6){ getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION); name="File musik"; }
        else { android.media.Ringtone r=RingtoneManager.getRingtone(this,u); if(r!=null) name=r.getTitle(this); }
        U.sp(this).edit().putString("tone",u.toString()).putString("toneName",name).apply(); settings(); }
    }catch(Exception x){ Toast.makeText(this,"Gagal: "+x.getMessage(),1).show(); } }
  void pdf(Uri u)throws IOException{ PdfDocument doc=new PdfDocument(); TextPaint tp=new TextPaint(); tp.setTextSize(12); tp.setTypeface(U.font(this,500)); int no=0;
    for(String key:new TreeSet<>(U.sp(this).getAll().keySet())){ if(!key.startsWith("d_")) continue; String d=key.substring(2);
      StaticLayout s=StaticLayout.Builder.obtain("JagoTulis · "+U.nice(d)+"\n\n"+U.sp(this).getString(key,""),0,("JagoTulis · "+U.nice(d)+"\n\n"+U.sp(this).getString(key,"")).length(),tp,515).build();
      Bitmap b=load(photo(d)); int line=0; boolean pic=b!=null;
      while(line<s.getLineCount()||pic){ PdfDocument.Page p=doc.startPage(new PdfDocument.PageInfo.Builder(595,842,++no).create()); Canvas c=p.getCanvas(); int y=40;
        if(line<s.getLineCount()){ int top=s.getLineTop(line), end=line; while(end<s.getLineCount()&&s.getLineBottom(end)-top<=760) end++;
          int h=s.getLineTop(end)-top; c.save(); c.clipRect(40,40,555,40+h); c.translate(40,40-top); s.draw(c); c.restore(); line=end; y+=h+20; }
        if(pic&&line>=s.getLineCount()&&y<600){ float f=Math.min(515f/b.getWidth(),(802f-y)/b.getHeight()); c.drawBitmap(b,null,new RectF(40,y,40+b.getWidth()*f,y+b.getHeight()*f),null); pic=false; }
        doc.finishPage(p); } }
    try(OutputStream o=getContentResolver().openOutputStream(u)){ doc.writeTo(o); } doc.close(); }
}
