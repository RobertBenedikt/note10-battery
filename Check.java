package cz.baterie.straz.note10;
import android.app.*;
import android.app.job.*;
import android.content.*;
import android.os.*;
import java.util.concurrent.*;
import javax.net.ssl.HttpsURLConnection;
import java.net.URL;

public class Check extends JobService {
 static final ExecutorService queue=Executors.newSingleThreadExecutor();
 static SharedPreferences prefs(Context c){return c.createDeviceProtectedStorageContext().getSharedPreferences("boot",0);}
 static class Reading {
  int p=-1,t=-999; boolean power,charging; int mv,ma=Integer.MIN_VALUE;
  Reading(Context c){
   Intent i=c.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
   if(i==null)return;
   int size=i.getIntExtra("scale",0),l=i.getIntExtra("level",-1);
   if(size>0&&l>=0&&l<=size)p=Math.round(100f*l/size);
   t=i.getIntExtra("temperature",-999);
   mv=i.getIntExtra("voltage",0);
   charging=i.getIntExtra("status",0)==BatteryManager.BATTERY_STATUS_CHARGING;
   int raw=c.getSystemService(BatteryManager.class).getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
   ma=Rules.currentMa(raw,Build.FINGERPRINT);
   power=i.getIntExtra("plugged",0)!=0;
  }
 }
 static void runCheck(Context c){
  SharedPreferences s=prefs(c);
  if(!s.getBoolean("active",false))return;
  Reading r=new Reading(c);
  int profile=s.getInt("mode",0);
  int lo=profile==4?s.getInt("lo",45):Rules.low[profile];
  int hi=profile==4?s.getInt("hi",60):Rules.high[profile];
  String action=Rules.decide(lo,hi,r.p,r.t,s.getBoolean("hot",false));
  s.edit().putBoolean("hot",action.equals("hot")).apply();
  boolean direct=s.getBoolean("direct",false);
  if(!direct&&!c.getSystemService(UserManager.class).isUserUnlocked())return;
  Device device=new Device(c);
  int method=direct?Rules.DIRECT:device.active(c);
  String url=method==Rules.PLUG?Device.url(c):"";
  boolean system=method==Rules.SYSTEM;
  boolean limitLost=!direct&&Device.choice(c)==Rules.AUTO&&s.getBoolean("capSeen",false)&&device.cap!=1&&(method==Rules.ALERT||system);
  if(system&&device.cap==1)s.edit().putBoolean("capSeen",true).apply();
  boolean above=system&&Rules.exceeds(r.p,r.power);
  boolean manual=Rules.manualHigh(method,hi,r.p,r.power);
  boolean mismatch=method==Rules.PLUG&&s.contains("plugExpected")&&s.getBoolean("plugExpected",false)!=r.power;
  if(s.getInt("diagnosedMethod",-1)!=method){
   android.util.Log.i("BatterySaver","System="+device.os+" cap="+device.cap+" method="+method);
   s.edit().putInt("diagnosedMethod",method).apply();
  }
  boolean error=false;
  String msg=action.equals("hot")?"Vysoká teplota • odpojte a nechte vychladnout":
   action.equals("off")?(r.power?"Horní mez • odpojte napájení":"Nad horní mezí"):
   action.equals("on")?(r.power?"Napájení připojeno":"Dolní mez • připojte nabíječku"):
   action.equals("hold")?"V pásmu • beze změny":"Chybí údaj o teplotě nebo nabití";
  if(direct){
   try{
    String state=Watch.apply(c,s,action);
    if(!action.equals("unknown"))msg=state+(action.equals("hot")?" • teplotní pauza":"");
   }catch(java.io.IOException e){error=true;msg="Automatika selhala • "+e.getMessage()+" • ověřte napájení";}
  }else if(system&&!action.equals("hot")&&!action.equals("unknown")){
   if(above)msg="Překročen limit 80 % • "+(r.charging?"stále nabíjí":"nyní nenabíjí")+" • ověřte nastavení systému";
   else if(manual)msg="Dosažena vlastní mez "+hi+" % • odpojte napájení. Systémový limit je vyšší.";
   else if(action.equals("on")&&!r.power)msg="Dolní mez • připojte nabíječku";
   else if(r.p==80&&r.power)msg=r.charging?"80 % • zatím nabíjí":"80 % • připojeno bez nabíjení";
   else msg="Dohled nad 80 % • pod limitem";
   if(device.cap==0){error=true;msg+="\nSystémový limit je vypnutý.";}
   if(device.cap<0&&!limitLost)msg+="\nStav přepínače nelze ověřit.";
  }else if(!url.isEmpty()&&!action.equals("unknown")){
   HttpsURLConnection h=null;
   try{
    h=(HttpsURLConnection)new URL(url).openConnection();
    h.setConnectTimeout(7000);h.setReadTimeout(7000);h.setInstanceFollowRedirects(false);
    h.setRequestMethod("POST");h.setDoOutput(true);h.setRequestProperty("Content-Type","application/json");
    try(java.io.OutputStream o=h.getOutputStream()){o.write(("{\"command\":\""+action+"\"}").getBytes("UTF-8"));}
    if(h.getResponseCode()/100!=2)throw new java.io.IOException();
    if(!action.equals("hold"))s.edit().putBoolean("plugExpected",action.equals("on")).apply();
    msg=action.equals("hot")?"Teplota • odesláno vypnutí":action.equals("off")?"Odesláno vypnutí":action.equals("on")?"Odesláno zapnutí":"Zásuvka • beze změny";
    if(mismatch){error=true;msg+="\nNapájení neodpovídá předchozímu povelu. Ověřte zásuvku a kabel.";}
    else msg+="\nWebhook přijat • stav zásuvky neověřen";
   }catch(Exception e){error=true;msg+="\nChyba spojení se zásuvkou";}
   finally{if(h!=null)h.disconnect();}
  }
  if(limitLost){error=true;msg+="\nSystémový limit už nelze potvrdit • ověřte nastavení.";}
  if(!s.getBoolean("active",false)||direct!=s.getBoolean("direct",false)||(!direct&&method!=device.active(c))||
      (method==Rules.PLUG&&!url.equals(Device.url(c))))return;
  History.record(c,r,action,error);
  s.edit().putString("last",android.text.format.DateFormat.format("dd.MM. HH:mm",System.currentTimeMillis())+"   "+msg).apply();
  NotificationManager n=c.getSystemService(NotificationManager.class);
  n.createNotificationChannel(new NotificationChannel("limits","Meze baterie",4));
  if(error||action.equals("hot")||action.equals("unknown")||manual||above||(!r.power&&action.equals("on")&&method!=Rules.PLUG)){
   PendingIntent open=PendingIntent.getActivity(c,0,new Intent(c,Main.class),PendingIntent.FLAG_IMMUTABLE);
   n.notify(1,new Notification.Builder(c,"limits").setSmallIcon(R.drawable.cell).setContentTitle("Battery Saver Note10+ • "+(r.p<0?"?":r.p)+" %").setContentText(msg).setStyle(new Notification.BigTextStyle().bigText(msg)).setContentIntent(open).setOnlyAlertOnce(true).build());
  }else n.cancel(1);
 }
 public boolean onStartJob(JobParameters p){
  queue.execute(()->{try{runCheck(this);}finally{new Handler(Looper.getMainLooper()).post(()->jobFinished(p,false));}});
  return true;
 }
 public boolean onStopJob(JobParameters p){return true;}
}
