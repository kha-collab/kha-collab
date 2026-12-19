package io.github.khacollab.stairs;
import android.app.*;
import android.os.*;
import android.content.*;
import android.hardware.*;
import android.hardware.camera2.*;
import android.hardware.usb.*;
import android.speech.tts.*;
import android.widget.*;
import java.util.*;
import java.io.*;

public class MainActivity extends Activity implements SensorEventListener {
 LinearLayout box;
 TextView info,light,voice;
 CheckBox demo,down,zh;
 Button start,end,save;
 CameraManager camera;
 String led,dir;
 TextToSpeech tts;
 SensorManager sm;
 UsbManager usb;
 boolean ready,asked,torch;
 volatile int active;
 int serial,n,dark,idx;
 int[] window=new int[21];
 StringBuilder log;
 TextView label(String s,int size){
  TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(size>=20?0xff006657:0xff173747);t.setPadding(0,16,0,16);box.addView(t);return t;
 }
 CheckBox option(String s){CheckBox b=new CheckBox(this);b.setText(s);box.addView(b);return b;}
 Button button(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextColor(0xffffffff);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff006657));b.setOnClickListener(v->r.run());box.addView(b);return b;}
 public void onCreate(Bundle b){
  super.onCreate(b);
  ScrollView sv=new ScrollView(this);box=new LinearLayout(this);box.setOrientation(1);box.setPadding(40,130,40,160);box.setBackgroundColor(0xffeff8f6);sv.addView(box);setContentView(sv);
  label("STAIR PULSE    /    樓梯脈搏",17);

  label("Live pulse • 即時脈搏",30);
  label("Seated research test only. Leave both modes off for UNO. Export before the next recording.\n桌面測試，手動選擇方向。下次錄製前請匯出。兩項皆不勾選時使用 UNO。",16);
  demo=option("Demo • 示範，不錄製");demo.setChecked(false);
  tablet=option("IMU only • 僅平板，不需 UNO");
  demo.setOnCheckedChangeListener((v,b1)->{if(b1)tablet.setChecked(false);});
  tablet.setOnCheckedChangeListener((v,b1)->{if(b1)demo.setChecked(false);});
  down=option("Downstairs 下樓 • unchecked = upstairs 未勾選為上樓");
  zh=option("繁體中文語音  •  Mandarin voice");
  start=button("Start • 開始提醒",this::begin);
  end=button("Finish test • 結束測試",()->stop(true));
  end.setEnabled(false);end.setAlpha(.45f);
  pulsePanel();
  light=label("Torch idle",16);voice=label("Preparing speech…",16);info=label("Ready for desk test",20);
  save=button("Export recording • 匯出感測紀錄",()->startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("text/csv").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"Stairs-"+System.currentTimeMillis()+".csv"),7));
  save.setEnabled(false);
  setup();
  diary();
  camera=getSystemService(CameraManager.class);usb=getSystemService(UsbManager.class);sm=getSystemService(SensorManager.class);
  tts=new TextToSpeech(this,status->runOnUiThread(()->{ready=status==0;voice.setText(ready?"Speech ready":"Speech unavailable");}));
  tts.setOnUtteranceProgressListener(new UtteranceProgressListener(){
   public void onStart(String id){runOnUiThread(()->{if(id.equals(""+active)){voice.setText("Reminder started 提醒已啟動");lamp(true);}});}
   public void onDone(String id){}
   public void onError(String id){runOnUiThread(()->{if(id.equals(""+active)){voice.setText("Speech failed");lamp(true);}});}
  });
 }
 void lamp(boolean on){
  if(!on&&!torch)return;
  try{
   if(on){led=null;for(String id:camera.getCameraIdList())if(Boolean.TRUE.equals(camera.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE))){led=id;break;}}
   if(led==null)throw new Exception();
   camera.setTorchMode(led,on);torch=on;light.setText(on?"Torch requested 手電筒已請求":"Torch off 手電筒關閉");
  }catch(Exception e){light.setText(on?"Torch unavailable 手電筒無法使用":"Check torch manually");}
 }
 void begin(){
  if(!asked&&checkSelfPermission("android.permission.CAMERA")!=0){asked=true;requestPermissions(new String[]{"android.permission.CAMERA"},1);info.setText("Tap Start again after permission. 授權後再次按開始。");return;}
  UsbDevice board=null;
  if(!demo.isChecked()&&!tablet.isChecked()){
   for(UsbDevice d:usb.getDeviceList().values())if(d.getVendorId()==9025&&d.getProductId()==67)board=d;
   if(board==null){info.setText("Connect UNO via USB OTG.");return;}
   if(!usb.hasPermission(board)){usb.requestPermission(board,PendingIntent.getBroadcast(this,1,new Intent(getPackageName()+".USB").setPackage(getPackageName()),PendingIntent.FLAG_IMMUTABLE));info.setText("Allow USB and tap Start again. 允許 USB 後再次按開始。");return;}
  }
  int token=active=++serial;
  for(TextView v:new TextView[]{demo,tablet,down,zh,start,save})v.setEnabled(false);
  end.setEnabled(true);end.setAlpha(1f);getWindow().addFlags(128);
  dir=down.isChecked()?"Descent":"Ascent";
  pulse=new Pulse();motionUntil=0;lastArrival=SystemClock.elapsedRealtimeNanos();
  showPulse("—  BPM",board==null?"USB off • 未使用指尖感測":"Waiting for UNO • 等待資料");
  if(board!=null)watchdog(token);
  n=dark=idx=0;acc.clear();gyro.clear();
  info.setText(dir+(tablet.isChecked()?" • IMU":board==null?" • demo":" • waiting for UNO"));
  if(!demo.isChecked()){
   log=new StringBuilder("direction,android_ns,source,x,y,z,sample,read_us,ir_raw,red_raw,ldr_a1,fifo_pending,bpm,ppg_state\n");
   for(int type:new int[]{1,4})sm.registerListener(this,sm.getDefaultSensor(type),20000);
   if(board!=null){UsbDevice d=board;new Thread(()->read(d,token)).start();}
  }
  boolean cn=zh.isChecked();
  String msg=cn?"您正在"+(down.isChecked()?"下":"上")+"樓梯，請扶好扶手。":"Going "+(down.isChecked()?"down":"up")+"stairs. Please use the handrail.";
  if(!ready||tts.setLanguage(cn?Locale.TAIWAN:Locale.US)<0||tts.speak(msg,0,null,""+token)<0){voice.setText("Voice unavailable");lamp(true);}
  box.postDelayed(()->{if(active==token&&!torch)lamp(true);},2500);
  box.postDelayed(()->{if(active==token)stop(false);},180000);
 }
 void stop(boolean done){
  if(active==0)return;
  active=0;tts.stop();lamp(false);sm.unregisterListener(this);getWindow().clearFlags(128);
  for(TextView v:new TextView[]{demo,tablet,down,zh,start})v.setEnabled(true);
  end.setEnabled(false);end.setAlpha(.45f);save.setEnabled(log!=null);
  pulse.bpm=0;
  showPulse("—  BPM",tablet.isChecked()||demo.isChecked()?"USB off • 未使用指尖感測":pulse.summary());
  info.setText(dir+(done?" • Finished 已結束":" • Interrupted 已中斷"));
  if(done&&!demo.isChecked()){
   if(!tablet.isChecked())info.append("\nLow-light samples 低光樣本 "+(n<21?"—":pc(100.0*dark/(n-20)))+"  ·  UNO "+n);
   report();
  }else if(done)info.append("\nDemo • 示範，未記錄\n"+status()+"\nSurvey score only • 非本次跌倒風險");
 }
 public void onPause(){stop(false);super.onPause();}
 public void onDestroy(){if(torch)lamp(false);db.close();tts.shutdown();super.onDestroy();}
 public void onAccuracyChanged(Sensor s,int a){}
 public void onSensorChanged(SensorEvent e){
  if(active!=0&&!demo.isChecked()){
   motion(e);
   boolean a=e.sensor.getType()==1;ArrayList<Double> v=a?acc:gyro;
   if(!tablet.isChecked()&&Pulse.motion(a,v.get(v.size()-1))){
    motionUntil=e.timestamp+500000000L;
    if(pulse.bpm!=0){pulse.clear("MOTION");drawPulse();}
   }
  }
  if(active!=0&&!demo.isChecked())log.append(dir+","+e.timestamp+","+(e.sensor.getType()==1?"acc":"gyro")+","+e.values[0]+","+e.values[1]+","+e.values[2]+",,,,,,,,\n");
 }
 void read(UsbDevice d,int token){
  UsbDeviceConnection c=usb.openDevice(d);
  try{
   UsbInterface ctrl=null,data=null;
   for(int i=0;i<d.getInterfaceCount();i++){
    UsbInterface u=d.getInterface(i);
    if(u.getInterfaceClass()==2)ctrl=u;
    if(u.getInterfaceClass()==10)data=u;
   }
   if(c==null||!c.claimInterface(ctrl,true)||!c.claimInterface(data,true))throw new IOException();
   UsbEndpoint ep=null;
   for(int i=0;i<data.getEndpointCount();i++){
    UsbEndpoint e=data.getEndpoint(i);if(e.getDirection()==128&&e.getType()==2)ep=e;
   }
   byte[] cfg={0,(byte)194,1,0,0,0,8},buf=new byte[64];
   if(ep==null||c.controlTransfer(33,32,0,ctrl.getId(),cfg,7,800)!=7||c.controlTransfer(33,34,3,ctrl.getId(),null,0,800)<0)throw new IOException();
   StringBuilder line=new StringBuilder();
   long last=SystemClock.elapsedRealtime();
   while(active==token){
    int len=c.bulkTransfer(ep,buf,64,300);
    for(int i=0;i<len;i++){
     if(buf[i]==10){
      String row=line.toString().trim();line.setLength(0);
      if(row.startsWith("ERROR,"))throw new IOException(row);
      if(!row.matches("[0-9]+(,[0-9]+){5}"))continue;
      String[] fields=row.split(",");
      int adc=Integer.parseInt(fields[4]),ir=Integer.parseInt(fields[2]),red=Integer.parseInt(fields[3]);
      long seq=Long.parseLong(fields[0]),timeUs=Long.parseLong(fields[1]);
      long ts=SystemClock.elapsedRealtimeNanos();last=ts/1000000;
      runOnUiThread(()->{
       if(active!=token)return;
       lastArrival=ts;
       int before=pulse.bpm;
       pulse.add(seq,timeUs,ir,red,ts<motionUntil);
       if(n%20==0||pulse.bpm!=before)drawPulse();
       log.append(dir+","+ts+",UNO,,,,"+row+","+(pulse.bpm==0?"":Integer.toString(pulse.bpm))+","+pulse.state+"\n");
       window[idx++%21]=adc;
       if(++n>=21){int[] a=window.clone();Arrays.sort(a);if(a[10]>=898)dark++;}
       if(n%25==0){

        int[] copy=window.clone();Arrays.sort(copy);
        info.setText(dir+" • "+n+" rows\nLDR "+adc+(copy[10]>=898?" • Dim 低光":"")+"\nIR "+fields[2]+"   Red "+fields[3]+" • raw 原始值");
       }
      });
     }else if(line.length()<150)line.append((char)buf[i]);
    }
    if(SystemClock.elapsedRealtime()-last>7000)throw new IOException("No six-column data");
   }
  }catch(Exception ex){runOnUiThread(()->{if(active==token){stop(false);info.setText("USB interrupted • "+ex);}});}
  finally{if(c!=null)c.close();}
 }
 protected void onActivityResult(int r,int result,Intent data){
  super.onActivityResult(r,result,data);
  if(r==8&&result==RESULT_OK&&data!=null)exportDiary(data);
  if(r==7&&result==RESULT_OK&&data!=null){
   try(OutputStream out=getContentResolver().openOutputStream(data.getData())){out.write(log.toString().getBytes("UTF-8"));info.append("\nCSV saved");}
   catch(Exception e){info.append("\nExport failed");}
  }
 }
 android.database.sqlite.SQLiteDatabase db;
 TextView summary;
 EditText falls;
 Spinner injury;
 long started;
 void diary(){
  db=openOrCreateDatabase("diary.db",0,null);
  db.execSQL("CREATE TABLE IF NOT EXISTS trips(id INTEGER PRIMARY KEY,ts INTEGER,direction TEXT,falls INTEGER,injury TEXT,score REAL)");
  label("02   /   Trip log • 日誌",26);
  label("Manual log only. Each entry stores the saved profile score. Test runs are separate.\n手動新增已完成的行程並保存問卷分數。測試不會自動記入。",16);
  falls=new EditText(this);falls.setHint("Falls in past year 過去一年跌倒次數，未知留白");falls.setInputType(2);box.addView(falls);
  injury=new Spinner(this);injury.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"Fall injury unknown 傷害未知","No fall injury 無跌倒受傷","Fall injury reported 曾跌倒受傷"}));box.addView(injury);
  SharedPreferences p=getSharedPreferences("profile",0);
  falls.setText(p.getString("falls",""));injury.setSelection(p.getInt("injury",0));
  button("Save fall history 儲存跌倒史",()->{if(profile())Toast.makeText(this,"Saved locally",0).show();});
  button("Log completed ascent 記錄上樓",()->record("Ascent"));
  button("Log completed descent 記錄下樓",()->record("Descent"));
  label("Saved survey scores • 問卷分數平均",20);
  summary=label("",16);
  button("View all trips 查看行程",this::history);
  button("Export diary + fall history 匯出日誌與跌倒史",()->startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("text/csv").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"StairDiary.csv"),8));
  refresh();
 }
 boolean profile(){
  String f=falls.getText().toString().trim();
  if(!f.isEmpty()&&!f.matches("[0-9]{1,6}")){falls.setError("Enter a whole number");return false;}
  if(!f.isEmpty()&&Integer.parseInt(f)==0&&injury.getSelectedItemPosition()==2){falls.setError("Check injury and fall count");return false;}
  getSharedPreferences("profile",0).edit().putString("falls",f).putInt("injury",injury.getSelectedItemPosition()).apply();return true;
 }
 void record(String d){
  if(active!=0||!profile())return;
  String f=falls.getText().toString().trim();
  db.execSQL("INSERT INTO trips(ts,direction,falls,injury,score) VALUES(?,?,?,?,?)",new Object[]{System.currentTimeMillis(),d,f.isEmpty()?null:Integer.valueOf(f),injury.getSelectedItem().toString(),percent});
  refresh();Toast.makeText(this,d+" logged",0).show();
 }
 android.database.Cursor rows(){return db.rawQuery("SELECT id,ts,direction,falls,injury,score FROM trips ORDER BY ts DESC,id DESC",null);}
 void refresh(){
  long now=System.currentTimeMillis();
  Stats[] s={new Stats(),new Stats(),new Stats()};
  long[] from={Stats.start(now,0),Stats.start(now,1),Stats.start(now,2)};
  String current="No trips";
  try(android.database.Cursor c=rows()){
   while(c.moveToNext()){
    long t=c.getLong(1);String d=c.getString(2);Double v=c.isNull(5)?null:c.getDouble(5);
    if(c.isFirst())current=d+" · "+(v==null?"—":v+"%");
    for(int i=0;i<3;i++)if(t>=from[i]&&t<=now)s[i].add(d,v);
   }
  }
  summary.setText("Latest 最近  "+current+"\nWeek 本週   "+s[0].result()+"\nMonth 本月   "+s[1].result()+"\nYear 今年   "+s[2].result()+"\n\nWeek starts Monday. — means unavailable. Trip-weighted profile averages only. Missing scores excluded.\n週一開始。僅平均有問卷分數的行程，非累積跌倒風險。");
 }
 void history(){
  ArrayList<String> items=new ArrayList<>();ArrayList<Long> ids=new ArrayList<>();
  try(android.database.Cursor c=rows()){
   while(c.moveToNext()){
    ids.add(c.getLong(0));items.add(new Date(c.getLong(1))+"\n"+c.getString(2)+" · prior falls "+(c.isNull(3)?"?":c.getString(3))+"\n"+c.getString(4)+" · survey 問卷 "+(c.isNull(5)?"—":pc(c.getDouble(5))));
   }
  }
  new AlertDialog.Builder(this).setTitle(items.size()+" trips • tap to remove").setItems(items.toArray(new String[0]),(dialog,i)->new AlertDialog.Builder(this).setMessage("Delete this trip?").setPositiveButton("Delete",(a,b)->{db.delete("trips","id=?",new String[]{ids.get(i).toString()});refresh();}).setNegativeButton("Cancel",null).show()).setNegativeButton("Close",null).show();
 }
 void exportDiary(Intent data){
  try(PrintWriter w=new PrintWriter(getContentResolver().openOutputStream(data.getData()));android.database.Cursor c=rows()){
   w.println("id,epoch_ms,direction,prior_falls_12m,injury_12m,past_year_survey_percent");
   while(c.moveToNext()){for(int i=0;i<6;i++){if(i>0)w.print(",");if(!c.isNull(i))w.print(c.getString(i));}w.println();}
   if(w.checkError())throw new IOException();
   Toast.makeText(this,"Diary exported",0).show();
  }catch(Exception e){Toast.makeText(this,"Export failed",0).show();}
 }
 protected void onResume(){super.onResume();if(summary!=null)refresh();}
 Model model;
 TextView result;
 SharedPreferences prefs;
 Double percent;
 ArrayList<Double> acc=new ArrayList<>(),gyro=new ArrayList<>();
 CheckBox tablet;
 String imu="";
 String pc(double v){return String.format(Locale.US,"%.2f%%",v);}
 String status(){return percent==null?"No saved profile • 尚無資料":"Past-year fall history • 過去一年曾跌倒\n"+pc(percent)+"   ·   BRFSS 2020";}
 void setup(){
  prefs=getSharedPreferences("clinical",0);
  label("PROFILE     /     問卷",16);
  result=label("",26);
  try{
   model=new Model(getAssets().open("model.bin"));
   if(prefs.contains("x")){String[] parts=prefs.getString("x","").split(",");double[] values=new double[18];for(int i=0;i<18;i++)values[i]=Double.parseDouble(parts[i]);percent=model.score(values)*100;}
   result.setText(status());
   label("32/32 model checks passed  ·  模型檢查通過",14);
  }catch(Exception ex){model=null;result.setText("Model unavailable • 模型無法使用");}
  label("Research only • Score estimates a survey response for adults 65+. It cannot predict a future fall or the next trip.\n僅供研究。分數估計 65 歲以上受訪者過去一年曾跌倒的機率，無法預測未來或本次跌倒。",15);
  button("Profile  /  填寫或更新問卷",()->{if(model!=null&&active==0)questionnaire();});
  button("Clear profile  /  清除問卷",()->{if(active==0)new AlertDialog.Builder(this).setMessage("Clear profile? Trip snapshots remain. 清除問卷？日誌紀錄會保留。").setPositiveButton("Clear 清除",(a,b)->{prefs.edit().clear().apply();percent=null;result.setText(status());}).setNegativeButton("Cancel 取消",null).show();});
 }
 void questionnaire(){
  ScrollView scroll=new ScrollView(this);
  LinearLayout prev=box;
  box=new LinearLayout(this);box.setOrientation(1);box.setPadding(32,16,32,32);scroll.addView(box);
  label("Complete all fields. Saved locally.\n請填寫所有欄位，資料僅儲存於本機。",15);
  String[] titles={"Age • 年齡 65+","Sex • 性別","BMI (kg/m²) • 身體質量指數","Blind or serious difficulty seeing with glasses • 失明或戴眼鏡仍嚴重視障","Deaf or serious difficulty hearing • 失聰或嚴重聽障","Serious difficulty concentrating, remembering or deciding • 專注、記憶或決策有嚴重困難","Serious difficulty walking or climbing stairs • 行走或爬樓梯有嚴重困難","Difficulty dressing or bathing • 穿衣或洗澡有困難","Difficulty doing errands alone • 獨自外出辦事有困難","Diagnosed arthritis, rheumatoid arthritis, gout, lupus or fibromyalgia • 曾診斷關節炎、痛風、狼瘡或纖維肌痛","Diagnosed depressive disorder • 曾診斷憂鬱症","Diagnosed stroke • 曾中風","Diabetes diagnosis • 糖尿病診斷","Housing tenure • 住宅權屬","Poor physical health days in last 30 • 過去30天身體不佳天數","Poor mental health days in last 30 • 過去30天心理不佳天數"};
  EditText[] fields=new EditText[16];Spinner[] sp=new Spinner[16];
  for(int i=0;i<16;i++){
   label(titles[i],16);
   if(i==0||i==2||i>=14){
    EditText e=fields[i]=new EditText(this);e.setInputType(i==2?8194:2);e.setText(prefs.getString("q"+i,""));box.addView(e);
   }else{
    String[] choices=i==1?new String[]{"—","Male 男","Female 女"}:i==12?new String[]{"—","No / pregnancy only 無或僅妊娠期","Diabetes 糖尿病","Prediabetes 糖尿病前期"}:i==13?new String[]{"—","Own 自有","Rent 租用","Other 其他"}:new String[]{"—","No 否","Yes 是"};
    Spinner s=sp[i]=new Spinner(this);s.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,choices));s.setSelection(prefs.getInt("q"+i,0));s.setMinimumHeight(100);box.addView(s);
   }
  }
  button("Fill fictional example • 填入虛構範例",()->{
   int[] options={0,2,0,1,1,1,2,1,1,2,1,1,1,1,0,0};
   for(int i=0;i<16;i++)if(sp[i]!=null)sp[i].setSelection(options[i]);
   fields[0].setText("72");fields[2].setText("24.5");fields[14].setText("4");fields[15].setText("0");
   scroll.smoothScrollTo(0,0);
  });
  box=prev;
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Profile • 問卷").setView(scroll).setNeutralButton("Preview 預覽",null).setPositiveButton("Save 儲存",null).setNegativeButton("Cancel 取消",null).show();
  android.view.View.OnClickListener submit=v->{
   SharedPreferences.Editor edit=prefs.edit();double[] x=new double[18];
   for(int i=0;i<16;i++){
    try{
     if(fields[i]!=null){
      String raw=fields[i].getText().toString().trim().replace(',','.');
      double d=Double.parseDouble(raw);
      if(!Double.isFinite(d)||(i==0?(d<65||d>120):i==2?(d<12.2||d>93.86):(d<0||d>30))||(i!=2&&d!=Math.floor(d)))throw new IllegalArgumentException();
      x[i>=14?i+2:i]=i==0?Math.min(d,80):i==2?Math.round(d*100)/100.0:d;edit.putString("q"+i,raw);
     }else{
      int k=sp[i].getSelectedItemPosition();if(k==0)throw new IllegalArgumentException();
      edit.putInt("q"+i,k);
      if(i<12)x[i]=k-1;else{int j=i==12?12:14;x[j]=k==2?1:0;x[j+1]=k==3?1:0;}
     }
    }catch(Exception err){
     android.view.View bad=fields[i]!=null?fields[i]:sp[i];scroll.smoothScrollTo(0,Math.max(0,bad.getTop()-160));
     Toast.makeText(this,"Check 請確認 "+titles[i]+(i==2?" 12.20–93.86":""),1).show();return;
    }
   }
   StringJoiner j=new StringJoiner(",");for(double d:x)j.add(Double.toString(d));
   if(v==dialog.getButton(-3)){
    new AlertDialog.Builder(this).setMessage("Preview only • 未儲存\nPast-year survey score • 過去一年問卷分數\n"+pc(100*model.score(x))+"\nNo forecast • 非未來風險").setPositiveButton("OK",null).show();return;
   }
   edit.putString("x",j.toString()).apply();percent=100*model.score(x);result.setText(status());dialog.dismiss();
   new AlertDialog.Builder(this).setMessage(status()+"\nSurvey estimate only • 問卷估計，非未來風險").setPositiveButton("OK",null).show();
  };
  dialog.getButton(-1).setOnClickListener(submit);dialog.getButton(-3).setOnClickListener(submit);
 }
 void motion(SensorEvent e){
  double a=e.values[0],b=e.values[1],c=e.values[2];
  (e.sensor.getType()==1?acc:gyro).add(Math.sqrt(a*a+b*b+c*c));
 }
 void report(){
  String motion="IMU —";
  if(acc.size()>=250&&gyro.size()>=250){
   double[] a=Model.features(acc),g=Model.features(gyro);
   if(a[0]>.3&&g[0]>.05)motion="IMU trial estimate • 實驗方向 "+(Model.up(a[0],a[1],g[0],g[1])?"Up 上樓":"Down 下樓");
  }
  info.append("\n"+motion+"\n"+status()+"\nSurvey score only • 非本次跌倒風險");
 }
 Pulse pulse=new Pulse();
 long motionUntil,lastArrival;
 TextView pulseValue,pulseNote;
 Trace trace;
 class Trace extends android.view.View {
  android.graphics.Paint ink=new android.graphics.Paint(1);
  Trace(){super(MainActivity.this);}
  protected void onDraw(android.graphics.Canvas c){
   int w=getWidth(),h=getHeight();
   ink.setColor(0xff155451);ink.setStrokeWidth(1);
   for(int i=1;i<8;i++)c.drawLine(i*w/8,0,i*w/8,h,ink);
   for(int i=1;i<4;i++)c.drawLine(0,i*h/4,w,i*h/4,ink);
   if(pulse.bpm==0)return;
   double[] y=pulse.filter(pulse.ir);if(y==null)return;
   double scale=1;for(int i=300;i<700;i++)scale=Math.max(scale,Math.abs(y[i]));
   ink.setColor(0xff64efd2);ink.setStrokeWidth(4);
   for(int i=301;i<700;i++)c.drawLine((i-301)*w/399f,(float)(h*(.5-.43*y[i-1]/scale)),(i-300)*w/399f,(float)(h*(.5-.43*y[i]/scale)),ink);
  }
 }
 void showPulse(String value,String note){
  pulseValue.setText(value);pulseNote.setText(note);trace.invalidate();
 }
 void pulsePanel(){
  LinearLayout host=box;box=new LinearLayout(this);box.setOrientation(1);box.setPadding(32,14,32,24);
  android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor(0xff083938);bg.setCornerRadius(32);box.setBackground(bg);
  label("FINGERTIP   /   指尖脈搏      •      MAX30100",14).setTextColor(0xffa6dfd5);
  pulseValue=label("—  BPM",38);pulseValue.setTextColor(0xff78f2ce);
  trace=new Trace();box.addView(trace,-1,(int)(85*getResources().getDisplayMetrics().density));
  pulseNote=label("USB mode • Rest your fingertip for 8 seconds.\nUSB 模式，指尖輕放並保持靜止 8 秒。",16);pulseNote.setTextColor(0xffffffff);
  host.addView(box);box=host;
 }
 void drawPulse(){
  String state=pulse.state;
  String note="Place fingertip gently • 請輕放指尖";
  if(state.equals("COLLECT"))note="Hold still • 保持靜止   "+((800-pulse.count+99)/100)+" s";
  if(state.equals("MOTION"))note="Movement • Keep still 請保持靜止";
  if(state.equals("WEAK"))note="Unclear signal • Adjust finger 請調整指尖位置";
  if(state.equals("GAP"))note="Data gap • 重新收集中";
  if(pulse.bpm>0)note="Channels agree • 雙通道一致   /   IR ~4 s";
  showPulse((pulse.bpm>0?Integer.toString(pulse.bpm):"—")+"  BPM",note);
 }
 void watchdog(int token){
  if(token!=active)return;
  if(SystemClock.elapsedRealtimeNanos()-lastArrival>1000000000L){
   pulse.clear("GAP");showPulse("—  BPM","Waiting for UNO • 等待資料");
  }
  box.postDelayed(()->watchdog(token),250);
 }
}
