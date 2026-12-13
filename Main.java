package cz.baterie.straz.note10;
import android.app.*;
import android.app.job.*;
import android.content.*;
import android.os.*;
import android.graphics.drawable.*;
import android.widget.*;
import android.view.*;
import android.graphics.*;
public class Main extends Activity {
 LinearLayout box; TextView updateInfo; Device device; SharedPreferences s; Handler timer=new Handler();
 Runnable plan,closeLimits;
 boolean dark;
 int green=0xff5457c6,ink=0xff102f32;
 int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
 void add(View v,int color){
  if(dark&&color==-1)color=0xff1a1e32;
  if(dark&&color==0xffd5f3e7)color=0xff252945;
  GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(17));v.setBackground(d);
  v.setPadding(dp(16),dp(13),dp(16),dp(13));
  LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(-1,-2);l.bottomMargin=dp(9);box.addView(v,l);
 }
 TextView label(String t,int size,int bg){
  TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setTextColor(bg==green?-1:ink);add(v,bg);return v;
 }
 void button(String t,int bg,Runnable f){
  Button b=new Button(this);b.setText(t);b.setAllCaps(false);b.setTextColor(bg==green?-1:ink);add(b,bg);b.setOnClickListener(v->f.run());
 }

 Button saveButton,stopButton;

 Button action(String title,int bg,Runnable run){
  button(title,bg,run);
  return (Button)box.getChildAt(box.getChildCount()-1);
 }
 void fold(String title,View section,boolean opened){
  Button trigger=action("",-1,()->{});
  box.removeView(section);
  add(section,-1);
  Runnable render=()->trigger.setText(title+(section.getVisibility()==0?"    −":"    ＋"));
  trigger.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
  section.setVisibility(opened?0:8);render.run();
  trigger.setOnClickListener(v->{section.setVisibility(section.getVisibility()==0?8:0);render.run();});
 }
 Runnable refresh=new Runnable(){public void run(){
  Check.Reading r=new Check.Reading(Main.this);

  boolean on=s.getBoolean("active",false);
  if(pageId==0)display(r,on);
  else if(pageId==2)Updates.render(Main.this);
  else {
   saveButton.setText(on?"Uložit změny":"Zapnout dohled");
   stopButton.setVisibility(on?0:8);
  }
  timer.postDelayed(this,2500);
 }};
 String[] names={"Stálý provoz","Každý den","Rezerva","Server 24/7","Vlastní"};
 protected void onResume(){super.onResume();device=new Device(this);if(pageId==0){box.removeAllViews();dashboard();}if(plan!=null)plan.run();refresh.run();}
 protected void onPause(){if(closeLimits!=null)closeLimits.run();timer.removeCallbacks(refresh);super.onPause();}
 public void onCreate(Bundle b){
  dark=true;
  if(dark){setTheme(android.R.style.Theme_Material_NoActionBar);ink=0xfff2f4ff;}
  super.onCreate(b);s=Check.prefs(this);
  ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(dark?0xff0c0e19:0xffeff5f3);
  box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(16),dp(18),dp(16),dp(24));scroll.addView(box);
  if(Build.VERSION.SDK_INT>=35)scroll.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(0,i.getSystemWindowInsetTop(),0,Math.max(i.getSystemWindowInsetBottom(),dp(24)));return i;});
  setContentView(scroll);

  device=new Device(this);
  getWindow().setStatusBarColor(0xff0c0e19);getWindow().setNavigationBarColor(0xff0c0e19);
  pageId=getIntent().getIntExtra("screen",0);
  Updates.schedule(this);
  if(pageId==0)return;
  button(pageId==2?"‹    Nastavení":"‹    Profil nabíjení",0,this::finish);
  if(pageId==2){
   Updates.controls(this);
   button("Diagnostika zařízení",-1,()->Device.show(this));
   button("Nastavení baterie telefonu",-1,()->Device.settings(this));
   label("Battery Saver Note10+  ·  "+Updates.version(this)+"\nRobert Benedikt × ChatGPT",14,0);
   return;
  }
  LinearLayout page=box;
  int[] profileIndex={s.getInt("mode",Watch.note10?4:0)};
  LinearLayout fields=new LinearLayout(this);
  fields.setOrientation(LinearLayout.VERTICAL);
  SeekBar lower=new SeekBar(this),upper=new SeekBar(this);
  int savedLow=s.getInt("lo",Watch.note10?30:45),savedHigh=s.getInt("hi",Watch.note10?80:60);
  if(!Rules.valid(savedLow,savedHigh)){savedLow=45;savedHigh=60;}
  for(SeekBar bar:new SeekBar[]{lower,upper}){
   bar.setProgressTintList(android.content.res.ColorStateList.valueOf(dark?0xffa8b7ff:green));bar.setThumbTintList(bar.getProgressTintList());
   bar.setMax(100);bar.setMin(1);bar.setKeyProgressIncrement(1);
   bar.setProgress(bar==lower?savedLow:savedHigh);
   bar.setMinimumHeight(dp(48));
  }
  for(SeekBar bar:new SeekBar[]{lower,upper}){
   String name=bar==lower?"Obnovit nabíjení":"Pozastavit nabíjení";
   TextView title=new TextView(this);title.setTextColor(ink);title.setTextSize(16);
   fields.addView(title);fields.addView(bar,-1,dp(48));
   Runnable display=()->{
    String value=name+"  ·  "+bar.getProgress()+" %";
    title.setText(value);bar.setContentDescription(value);
   };
   display.run();
   bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
    public void onProgressChanged(SeekBar changed,int value,boolean user){
     int constrained=Rules.slider(changed==lower,value,changed==lower?upper.getProgress():lower.getProgress());
     if(value!=constrained)changed.setProgress(constrained);
     display.run();
    }
    public void onStartTrackingTouch(SeekBar v){}
    public void onStopTrackingTouch(SeekBar v){}
   });
  }
  TextView gap=new TextView(this);gap.setTextColor(ink);gap.setTextSize(14);
  gap.setText("Teplotní pauza při 40 °C až do 36 °C.");fields.addView(gap);



  Button presets=action("",-1,()->{});
  Button limits=action("",-1,()->{});
  add(fields,-1);
  Runnable collapse=()->{
   fields.setVisibility(View.GONE);
   limits.setVisibility(profileIndex[0]==4?View.VISIBLE:View.GONE);
   limits.setText("Meze nabíjení   ·   "+lower.getProgress()+"–"+upper.getProgress()+" %     ＋");
  };
  closeLimits=collapse;
  limits.setOnClickListener(v->{
   if(fields.getVisibility()==View.VISIBLE)collapse.run();
   else{
    fields.setVisibility(View.VISIBLE);
    limits.setText("Skrýt meze nabíjení     −");
   }
  });
  Runnable presetName=()->{
   collapse.run();
   int i=profileIndex[0];
   presets.setText("Profil     ·     "+names[i]+(i<4?"   "+Rules.low[i]+"–"+Rules.high[i]+" %":"")+"    ▾");
  };
  presetName.run();
  presets.setOnClickListener(v->{
   String[] options=names.clone();
   for(int i=0;i<4;i++)options[i]+="   "+Rules.low[i]+"–"+Rules.high[i]+" %";
   new AlertDialog.Builder(this).setTitle("Profil nabíjení").setSingleChoiceItems(options,profileIndex[0],(dialog,i)->{
    profileIndex[0]=i;presetName.run();dialog.dismiss();
   }).show();
  });
  box=new LinearLayout(this);box.setOrientation(1);
  RadioGroup control=new RadioGroup(this);
  for(int j=0;j<Device.methods.length;j++){
   if(j==Rules.DIRECT&&!Watch.available())continue;
   RadioButton v=new RadioButton(this);v.setId(201+j);v.setText(Device.methods[j]);
   v.setTextColor(ink);v.setTextSize(16);v.setPadding(dp(6),dp(8),0,dp(8));control.addView(v);
  }
  control.check(201+(Watch.note10&&!s.getBoolean("active",false)?Rules.DIRECT:Device.choice(this)));add(control,-1);
  EditText url=new EditText(this);url.setHint("HTTPS webhook • volitelné");url.setSingleLine();url.setInputType(129);url.setText(getSharedPreferences("settings",0).getString("url",""));add(url,-1);
  label("Zásuvku používejte pouze pro nabíječku. Uložením režimu se zásuvkou odešlete první povel.",14,0);
  TextView preview=label("",15,0xffd5f3e7);

  LinearLayout advanced=box;box=page;
  plan=()->{
   int pick=control.getCheckedRadioButtonId()-201;
   int target=Rules.select(pick,Watch.verifiedAccess()||s.getBoolean("direct",false),url.length()>0,device.monitor());
   preview.setText("Po uložení • "+Device.methods[target]+(target==Rules.SYSTEM&&device.cap!=1?"\nZapnutí limitu není potvrzené.":""));
  };
  control.setOnCheckedChangeListener((g,id)->plan.run());
  url.addTextChangedListener(new android.text.TextWatcher(){
   public void beforeTextChanged(CharSequence t,int a,int b,int n){}
   public void onTextChanged(CharSequence t,int a,int b,int n){plan.run();}
   public void afterTextChanged(android.text.Editable t){}
  });
  plan.run();
  java.util.function.IntSupplier target=()->Rules.select(control.getCheckedRadioButtonId()-201,
    Watch.verifiedAccess()||s.getBoolean("direct",false),url.length()>0,device.monitor());
  JobScheduler js=getSystemService(JobScheduler.class);
  Runnable save=()->{
   int low=lower.getProgress(),high=upper.getProgress();
   if(profileIndex[0]==4&&!Rules.valid(low,high)){
    Toast.makeText(this,"Zkontrolujte odstup mezí",1).show();return;
   }
   String u=url.getText().toString().trim();
   int pick=control.getCheckedRadioButtonId()-201;
   boolean direct=target.getAsInt()==Rules.DIRECT;
   if(pick==Rules.PLUG&&u.isEmpty()){url.setError("Vyplňte adresu zásuvky");return;}
   if(direct&&!Watch.available()){
    Toast.makeText(this,"Nepodporovaný model nebo verze Androidu",1).show();return;}
   if(s.getBoolean("direct",false)&&!direct){
    Toast.makeText(this,"Nejprve vypněte dohled",1).show();return;}
   if(!u.isEmpty()&&!u.matches("https://[^/\\s]+/api/webhook/[A-Za-z0-9_-]+")){url.setError("Zadejte HTTPS adresu /api/webhook/…");return;}
   if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);
   if(js.schedule(new JobInfo.Builder(71,new ComponentName(this,Check.class)).setPeriodic(900000).setPersisted(true).build())!=1){Toast.makeText(this,"Plánování selhalo",1).show();return;}
   getSharedPreferences("settings",0).edit().putString("url",u).apply();
   SharedPreferences.Editor edit=s.edit();
   if(profileIndex[0]==4)edit.putInt("lo",low).putInt("hi",high);
   edit.putBoolean("controlSelected",true).putBoolean("active",true).putBoolean("direct",direct).putInt("choice",pick).remove("capSeen").remove("plugExpected").putInt("mode",profileIndex[0]).remove("last").apply();
   collapse.run();
   if(direct){
    try{startForegroundService(new Intent(this,Watch.class));}catch(RuntimeException e){Boot.warn(this);}
   }
   Check.queue.execute(()->Check.runCheck(getApplicationContext()));
   finish();
  };
  Runnable verify=()->{
   if(target.getAsInt()!=Rules.DIRECT){save.run();return;}

   Toast.makeText(this,"Ověřuji přístup k přepínači…",0).show();
   Check.queue.execute(()->{
    try{Watch.probe();runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()&&target.getAsInt()==Rules.DIRECT)save.run();});}
    catch(java.io.IOException e){runOnUiThread(()->{
     if(!isFinishing()&&!isDestroyed())new AlertDialog.Builder(this).setTitle("Automatika nebyla aktivována")
      .setMessage(e.getMessage()+". Původní nastavení zůstává."+(Watch.note10?" V Magisku 31.1 otevřete Superuživatel → Udělit superuživatele a povolte aplikaci "+getApplicationInfo().loadLabel(getPackageManager())+" (UID "+android.os.Process.myUid()+"). Potom zapnutí zopakujte.":" Samotné ladění ROOT nestačí.")).setPositiveButton("OK",null).show();
    });}
   });
  };

  saveButton=action("Uložit změny",green,verify);
  stopButton=action("Vypnout dohled",0,()->{
   boolean wasDirect=s.getBoolean("direct",false);
   s.edit().putBoolean("controlSelected",true).putBoolean("active",false).putBoolean("direct",false).remove("paused").apply();
   if(wasDirect)Check.queue.execute(()->{
    try{Watch.set(0);}
    catch(Exception e){
     runOnUiThread(()->new AlertDialog.Builder(this).setTitle("Ověřte napájení")
      .setMessage("Obnovení nabíjení se nepodařilo. Zkontrolujte oprávnění root a restartujte telefon.").setPositiveButton("OK",null).show());
    }
   });
   control.check(Watch.note10?202:201);plan.run();stopService(new Intent(this,Watch.class));js.cancel(71);getSystemService(NotificationManager.class).cancel(1);
   timer.removeCallbacks(refresh);refresh.run();
   if(!wasDirect)Toast.makeText(this,"Zkontrolujte ručně napájení zásuvky.",1).show();

  });

  box=advanced;
  button("Diagnostika zařízení",0,()->Device.show(this));
  button("Nastavení baterie telefonu",0,()->Device.settings(this));
  box=page;
  fold("Další nastavení",advanced,false);
 }
 int pageId;
 Dial dial;
 TextView heat,amps,volts,profile,bounds,warning;
 void open(int page){startActivity(new Intent(this,Main.class).putExtra("screen",page));}
 TextView text(String str,int size,int color){
  TextView t=new TextView(this);t.setText(str);t.setTextSize(size);t.setTextColor(color);return t;
 }
 int muted=0xffa4abc5, blue=0xffa8b7ff;
 TextView metric(LinearLayout row,String title){
  LinearLayout col=new LinearLayout(this);col.setOrientation(1);col.setGravity(Gravity.CENTER);
  TextView number=text("",18,ink);number.setTypeface(Typeface.DEFAULT_BOLD);
  col.addView(number);col.addView(text(title,13,muted));
  row.addView(col,new LinearLayout.LayoutParams(0,-2,1));return number;
 }
 void dashboard(){
  LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);
  TextView title=text("Battery Saver",24,ink);title.setTypeface(Typeface.DEFAULT_BOLD);
  top.addView(title,new LinearLayout.LayoutParams(0,-2,1));
  TextView badge=text("NOTE 10+",12,blue);badge.setLetterSpacing(.15f);top.addView(badge);
  box.addView(top,-1,dp(46));
  dial=new Dial();box.addView(dial,-1,dp(276));
  LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER);
  heat=metric(row,"Teplota");amps=metric(row,"Proud");volts=metric(row,"Napětí");
  box.addView(row,-1,dp(66));
  warning=text("",14,0xffffbf90);box.addView(warning);
  LinearLayout card=new LinearLayout(this);card.setOrientation(1);
  add(card,-1);((LinearLayout.LayoutParams)card.getLayoutParams()).topMargin=dp(18);
  profile=text("",15,blue);bounds=text("",21,ink);bounds.setTypeface(Typeface.DEFAULT_BOLD);
  card.addView(profile);card.addView(bounds);bounds.setPadding(0,dp(5),0,dp(10));
  int i=s.getInt("mode",4);
  int lo=i==4?s.getInt("lo",30):Rules.low[i],hi=i==4?s.getInt("hi",80):Rules.high[i];
  profile.setText("Profil   /   "+names[i]);
  bounds.setText(lo+" %   →   "+hi+" %");
  View band=new View(this){
   protected void onDraw(Canvas c){
    Paint p=new Paint(1);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(dp(4));
    float l=dp(6),w=getWidth()-2*l,y=getHeight()/2f;
    p.setColor(0xff393e59);c.drawLine(l,y,l+w,y,p);
    p.setColor(blue);c.drawLine(l+w*lo/100,y,l+w*hi/100,y,p);
    for(int v:new int[]{lo,hi})c.drawCircle(l+w*v/100,y,dp(5),p);
   }
  };
  card.addView(band,-1,dp(14));
  card.setOnClickListener(v->open(1));
  TextView edit=text("Upravit profil a meze     ›",15,blue);
  edit.setPadding(0,dp(12),0,dp(2));card.addView(edit);
  LinearLayout nav=new LinearLayout(this);box.addView(nav,-1,dp(56));
  for(int j=0;j<2;j++){
   Button item=new Button(this);item.setText(j==0?"Historie":"Nastavení");
   item.setAllCaps(false);item.setTextColor(ink);item.setTextSize(15);
   GradientDrawable d=new GradientDrawable();d.setColor(0xff191c2e);d.setCornerRadius(dp(18));item.setBackground(d);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(50),1);
   if(j==0)lp.rightMargin=dp(10);nav.addView(item,lp);
   if(j==0)item.setOnClickListener(v->History.show(this));else item.setOnClickListener(v->open(2));
  }
 }
 class Dial extends View{
  int percent=-1;String state="",detail="";
  Dial(){super(Main.this);}
  protected void onDraw(Canvas c){
   float x=getWidth()/2f,y=getHeight()*.55f,r=Math.min(x-dp(20),y-dp(22));
   Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
   p.setShader(new RadialGradient(x,y,r,0xff222846,0xff0c0e19,Shader.TileMode.CLAMP));c.drawCircle(x,y,r,p);p.setShader(null);
   RectF arc=new RectF(x-r,y-r,x+r,y+r);
   p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(dp(12));
   p.setColor(0xff282d46);c.drawArc(arc,135,270,false,p);
   c.save();c.rotate(135,x,y);
   p.setShader(new SweepGradient(x,y,new int[]{0xff64defc,0xff839afa,0xffc494ff,0xff64defc},new float[]{0,.38f,.75f,1}));
   if(percent>0)c.drawArc(arc,0,percent*2.7f,false,p);
   p.setShader(null);c.rotate(Math.max(0,percent)*2.7f,x,y);p.setStyle(Paint.Style.FILL);p.setColor(ink);
   if(percent>=0)c.drawCircle(x+r,y,dp(4),p);c.restore();
   for(int k=0;k<=50;k++){
    c.save();c.rotate(135+k*5.4f,x,y);p.setColor(k%5==0?blue:0xff414861);
    p.setStrokeWidth(dp(1));c.drawLine(x+r+dp(12),y,x+r+dp(k%5==0?18:14),y,p);c.restore();
   }
   p.setTextAlign(Paint.Align.CENTER);p.setColor(ink);p.setTypeface(Typeface.create("sans-serif-medium",0));
   p.setTextSize(r*.47f);c.drawText((percent<0?"—":percent)+" %",x,y,p);
   p.setTextSize(r*.119f);p.setColor(blue);c.drawText(state,x,y+r*.28f,p);
   p.setTextSize(r*.105f);p.setLetterSpacing(.12f);p.setColor(0xff79dafa);c.drawText(detail,x,y+r*.85f,p);
  }
 }
 void display(Check.Reading r,boolean on){
  dial.percent=r.p;
  String last=s.getString("last","");
  boolean error=last.contains("selhala")||last.contains("Chyba")||last.contains("Chybí");
  dial.state=r.charging?"Nabíjení":on&&s.getBoolean("paused",false)&&!error?"Pozastaveno":r.power?"Připojeno":"Na baterii";
  dial.detail=error&&on?"CHYBA ŘÍZENÍ":on?"DOHLED ZAPNUT":"DOHLED VYPNUT";
  dial.setContentDescription(r.p+" %, "+dial.state+", "+dial.detail);dial.invalidate();
  heat.setText(r.t==-999?"—":String.format(java.util.Locale.forLanguageTag("cs"),"%.1f °C",r.t/10f));
  amps.setText(r.ma==Integer.MIN_VALUE?"—":r.ma+" mA");
  volts.setText(r.mv<=0?"—":String.format(java.util.Locale.forLanguageTag("cs"),"%.2f V",r.mv/1000f));
  warning.setText(on&&error?last:!on?"Klepnutím na profil zapnete dohled v jeho nastavení.":!s.getBoolean("direct",false)?last:"");
  warning.setVisibility(warning.length()>0?0:8);
 }
}
