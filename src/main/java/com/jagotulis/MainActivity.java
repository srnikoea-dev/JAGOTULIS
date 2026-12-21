package com.jagotulis;
import android.app.*; import android.content.*; import android.os.*; import android.view.*; import android.widget.*;
import android.graphics.*; import android.graphics.pdf.PdfDocument; import android.net.Uri; import android.text.*;
import java.io.*; import android.text.TextUtils; import java.util.zip.*; import org.json.JSONObject; import android.media.RingtoneManager; import android.provider.Settings; import java.security.MessageDigest; import java.util.*;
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
      if(U.sp(this).contains("d_"+key)) c.setBackground(U.shape(this,30,0xFFFFD54F)); c.setOnClickListener(v->{day=key; if(entries(key).isEmpty()) edit(); else view();}); }
    cards(l);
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
  List<String> entries(String prefix){ List<String> r=new ArrayList<>();
    for(String key:new TreeSet<>(U.sp(this).getAll().keySet())) if(key.startsWith("d_"+prefix)){ String d=key.substring(2);
      if(!U.sp(this).getString(key,"").trim().isEmpty()||photo(d).exists()) r.add(d); }
    return r; }
  void cards(LinearLayout l){ List<String> list=entries(U.date(month).substring(0,7)); Collections.reverse(list);
    U.text(l,list.isEmpty()?"Belum ada diary di bulan ini":"Diary bulan ini ("+list.size()+")",16);
    for(String d:list){ LinearLayout k=U.card(l); U.text(k,U.nice(d),15).setTextColor(U.BLUE);
      TextView t=U.text(k,U.sp(this).getString("d_"+d,""),14); t.setMaxLines(3); t.setEllipsize(TextUtils.TruncateAt.END);
      Bitmap b=load(photo(d)); if(b!=null){ ImageView i=new ImageView(this); i.setImageBitmap(b); i.setScaleType(ImageView.ScaleType.CENTER_CROP); k.addView(i,-1,U.dp(this,140)); }
      U.text(k,U.count(U.sp(this).getString("d_"+d,""))+" kata  ·  Baca ›",12);
      k.setOnClickListener(v->{day=d; view();}); } }
  void view(){ screen=4; LinearLayout l=U.col(this); U.header(l,"Diary",U.nice(day)); LinearLayout k=U.card(l);
    Bitmap b=load(photo(day)); if(b!=null){ ImageView i=new ImageView(this); i.setImageBitmap(b); i.setAdjustViewBounds(true); i.setMaxHeight(U.dp(this,220)); k.addView(i); }
    U.text(k,U.sp(this).getString("d_"+day,""),16).setLineSpacing(0,1.3f);
    U.btn(l,"Edit / tambah foto",this::edit); U.ghost(U.btn(l,"Kembali",this::calendar)); }

  PdfDocument doc; PdfDocument.Page page; Canvas cv; int pageNo; float y;
  Paint paint(int color,float size,int weight){ Paint p=new Paint(Paint.ANTI_ALIAS_FLAG); p.setColor(color); p.setTextSize(size); p.setTypeface(U.font(this,weight)); return p; }
  void newPage(){ if(page!=null) doc.finishPage(page);
    page=doc.startPage(new PdfDocument.PageInfo.Builder(595,842,++pageNo).create()); cv=page.getCanvas();
    Paint band=new Paint(); band.setShader(new LinearGradient(0,0,595,72,0xFF12A8F4,0xFF07358F,Shader.TileMode.CLAMP)); cv.drawRect(0,0,595,72,band);
    cv.drawBitmap(BitmapFactory.decodeResource(getResources(),R.drawable.logo),null,new RectF(40,14,84,58),new Paint(Paint.FILTER_BITMAP_FLAG));
    cv.drawText("JagoTulis",96,36,paint(-1,20,800)); cv.drawText("Tulis Dulu Baru Bangun",96,53,paint(0xFFFFE08A,10,600));
    cv.drawText("Dikembangkan oleh Niko EA, M.Pd",40,820,paint(0xFF7A869A,9,500));
    Paint r=paint(0xFF7A869A,9,500); r.setTextAlign(Paint.Align.RIGHT); cv.drawText("Halaman "+pageNo,555,820,r); y=92; }
  void pdf(Uri u)throws IOException{ doc=new PdfDocument(); page=null; pageNo=0; newPage();
    TextPaint tp=new TextPaint(paint(U.INK,11,500));
    for(String d:entries("")){ String body=U.sp(this).getString("d_"+d,"").trim();
      StaticLayout s=StaticLayout.Builder.obtain(body,0,body.length(),tp,483).setLineSpacing(3,1).build();
      Bitmap b=load(photo(d)); float f=b==null?0:Math.min(200f/b.getWidth(),150f/b.getHeight()); float pw=b==null?0:b.getWidth()*f, ph=b==null?0:b.getHeight()*f;
      int line=0, total=s.getLineCount(); boolean pic=b!=null, first=true;
      while(line<total||pic){
        if(y>690||(line==total&&y+ph+54>800)) newPage();
        int top=line<total?s.getLineTop(line):0, end=line; while(end<total&&s.getLineBottom(end)-top<=800-y-52) end++;
        int th=end>line?s.getLineTop(end)-top:0; boolean now=pic&&end==total&&th+ph+52<=800-y;
        float h=38+th+(now?ph+12:0)+10; RectF box=new RectF(40,y,555,y+h);
        cv.drawRoundRect(box,10,10,paint(0xFFF5F8FE,1,500)); Paint border=paint(0xFFD5DEEE,1,500); border.setStyle(Paint.Style.STROKE); cv.drawRoundRect(box,10,10,border);
        cv.drawRoundRect(new RectF(40,y+10,44,y+28),2,2,paint(0xFFF5A800,1,500));
        cv.drawText(U.nice(d)+(first?"":" (lanjutan)"),56,y+24,paint(U.BLUE,13,800));
        if(th>0){ cv.save(); cv.clipRect(56,y+36,540,y+36+th); cv.translate(56,y+36-top); s.draw(cv); cv.restore(); }
        if(now){ cv.drawBitmap(b,null,new RectF(56,y+42+th,56+pw,y+42+th+ph),new Paint(Paint.FILTER_BITMAP_FLAG)); pic=false; }
        line=end; first=false; y+=h+14; } }
    doc.finishPage(page);
    try(OutputStream o=getContentResolver().openOutputStream(u)){ doc.writeTo(o); } doc.close(); }
}
