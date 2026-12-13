package cz.baterie.straz.note10;
import android.app.*;
import android.content.*;
import android.os.*;
import java.io.*;

public class Watch extends Service {
 static final File node=new File("/sys/class/power_supply/battery/batt_slate_mode");
 static final boolean note10=Rules.note10(Build.MANUFACTURER,Build.DEVICE,Build.MODEL,Build.VERSION.SDK_INT);
 static String model(){return note10?"Note10+ 5G":"Note8";}
 static boolean available(){
  return note10;
 }
 static String capabilities(){
  if(!available())return "Upozornění a zásuvka • přímé řízení nepodporováno";
  if(node.canWrite())return model()+" • přístup k přepínači dostupný do restartu";
  return model()+" • nutné ověřit su pro aplikace nebo přidělit přístup přes ADB";
 }
 static int read() throws IOException {
  try(FileInputStream f=new FileInputStream(node)){
   int v=f.read()-48;
   if(v==0||v==1)return v;
  }catch(IOException ignored){}
  return root(-2);
 }
 private static volatile long verified=-1,retryAt=0;
 static boolean verifiedAccess(){return available()&&(node.canWrite()||(verified>=0&&SystemClock.elapsedRealtime()-verified<900000));}
 private static String failure="";
 static int root(int op)throws IOException{
  if(!available())throw new IOException("nepodporovaný model");
  String command;
  switch(op){
   case -2: command="cat /sys/class/power_supply/battery/batt_slate_mode";break;
   case -1: command="test -w /sys/class/power_supply/battery/batt_slate_mode";break;
   case 0: command="echo 0 > /sys/class/power_supply/battery/batt_slate_mode";break;
   case 1: command="echo 1 > /sys/class/power_supply/battery/batt_slate_mode";break;
   default:throw new IOException("neplatná volba");
  }
  java.lang.Process child;
  try{child=new ProcessBuilder("su","-c",command).start();}
  catch(IOException e){throw new IOException("chybí su pro aplikace nebo přístup po restartu");}
  try{
   if(!child.waitFor(25,java.util.concurrent.TimeUnit.SECONDS)||child.exitValue()!=0)
    throw new IOException("správce root nebo ovladač odmítl přístup");
   if(op==-2){
    int v=child.getInputStream().read()-48;
    if(v!=0&&v!=1)throw new IOException("nečitelný přepínač");
    return v;
   }
   return 0;
  }catch(InterruptedException e){Thread.currentThread().interrupt();throw new IOException("přerušeno");}
  finally{if(child.isAlive())child.destroyForcibly();}
 }
 static synchronized void probe()throws IOException{
  if(!available())throw new IOException("nepodporovaný model");
  if(!node.canWrite())root(-1);
  read();
  verified=SystemClock.elapsedRealtime();retryAt=0;
 }
 static synchronized void set(int v)throws IOException{
  if(!available()||(v!=0&&v!=1))throw new IOException("nepodporovaný přepínač");
  if(read()==v)return;
  if(node.canWrite()){
   try(FileOutputStream out=new FileOutputStream(node)){out.write(new byte[]{(byte)('0'+v),10});}
   catch(IOException e){throw new IOException("ovladač odmítl zápis");}
  }else root(v);
  if(read()!=v)throw new IOException("ovladač nepotvrdil změnu");
 }
 static synchronized String apply(Context c,SharedPreferences s,String a)throws IOException{
  if(!s.getBoolean("active",false)||!s.getBoolean("direct",false))return "";
  long now=SystemClock.elapsedRealtime();
  if(now<retryAt&&!node.canWrite())throw new IOException(failure);
  try{
   if(verified<0||now-verified>=900000)probe();
   if(!s.getBoolean("direct",false))return "";
   boolean paused=Rules.pause(a,s.getBoolean("paused",false));
   boolean changed=read()!=(paused?1:0);
   set(paused?1:0);
   s.edit().putBoolean("paused",paused).apply();
   if(changed)SystemClock.sleep(2500);
   Check.Reading after=new Check.Reading(c);
   if(paused&&after.charging){
    SystemClock.sleep(2500);
    after=new Check.Reading(c);
    if(after.charging)throw new IOException("přepínač zapnutý, telefon stále hlásí nabíjení");
   }
   if(paused)return "Pauza potvrzena • telefon běží na baterii";
   return after.charging?"Nabíjení potvrzeno":"Nabíjení povoleno • nyní nenabíjí";
  }catch(IOException e){
   failure=e.getMessage();verified=-1;retryAt=SystemClock.elapsedRealtime()+60000;throw e;
  }
 }
 Handler h=new Handler(Looper.getMainLooper());
 Runnable tick=new Runnable(){public void run(){
  if(!Check.prefs(Watch.this).getBoolean("direct",false)||!Check.prefs(Watch.this).getBoolean("active",false)){stopSelf();return;}
  Check.queue.execute(()->Check.runCheck(getApplicationContext()));
  h.postDelayed(this,30000);
 }};
 BroadcastReceiver receiver=new BroadcastReceiver(){public void onReceive(Context c,Intent i){
  h.removeCallbacks(tick);h.post(tick);
 }};
 public void onCreate(){
  super.onCreate();
  NotificationManager n=getSystemService(NotificationManager.class);
  n.createNotificationChannel(new NotificationChannel("watch","Dohled "+model(),2));
  startForeground(2,new Notification.Builder(this,"watch").setSmallIcon(R.drawable.cell)
    .setContentTitle(model()+" • řízení nabíjení").setContentText("Klepnutím otevřete stav a nastavení")
    .setContentIntent(PendingIntent.getActivity(this,0,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE)).setOngoing(true).build());
  registerReceiver(receiver,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
  h.removeCallbacks(tick);h.post(tick);
 }
 public int onStartCommand(Intent i,int flags,int id){return START_STICKY;}
 public void onDestroy(){h.removeCallbacks(tick);unregisterReceiver(receiver);super.onDestroy();}
 public IBinder onBind(Intent i){return null;}
}
