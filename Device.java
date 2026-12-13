package cz.baterie.straz.note10;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.os.Build;
import android.provider.Settings;
import android.widget.*;
import java.util.Locale;

final class Device {
 static final String[] methods={"Automatika","Přímé řízení "+Watch.model()+"","Dohled nad 80 %","Chytrá zásuvka","Pouze upozornění"};
 final String os;
 final boolean pixel,graphPixel;
 final int cap;
 static boolean systemPackage(Context c,String name){
  try{return (c.getPackageManager().getApplicationInfo(name,0).flags&ApplicationInfo.FLAG_SYSTEM)!=0;}
  catch(PackageManager.NameNotFoundException|SecurityException e){return false;}
 }
 Device(Context c){
  boolean graph=systemPackage(c,"app.grapheneos.info")||systemPackage(c,"app.grapheneos.gmscompat");
  boolean lineage=Build.PRODUCT.startsWith("lineage_")||Build.DISPLAY.toLowerCase(Locale.ROOT).contains("lineage")||
   systemPackage(c,"org.lineageos.lineageparts")||systemPackage(c,"org.lineageos.settings");
  os=Build.DISPLAY.startsWith("e_d2x-")?"/e/OS":graph?"GrapheneOS":lineage?"LineageOS":"Android • distribuce nezjištěna";
  pixel="Google".equalsIgnoreCase(Build.MANUFACTURER)&&Build.MODEL.startsWith("Pixel");
  graphPixel=graph&&pixel;
  int value=-1;
  if(graph&&pixel){
   try{value=Settings.Global.getInt(c.getContentResolver(),"battery_charge_limit",-1);}
   catch(RuntimeException denied){value=-1;}
  }
  cap=value==0||value==1?value:-1;
 }
 String title(){
  return Build.MANUFACTURER+" "+Build.MODEL+" · Android "+Build.VERSION.RELEASE+"\n"+os;
 }
 String limit(){
  if(Watch.note10)return "vlastní meze přes Samsung • při pauze běží na baterii";
  if(cap==1)return "80 % zapnuto v nastavení • zásah neověřen";
  if(cap==0)return "80 % vypnuto v nastavení";
  return "stav nelze přečíst";
 }
 static String url(Context c){return c.getSharedPreferences("settings",0).getString("url","");}
 static int choice(Context c){
  SharedPreferences s=Check.prefs(c);
  if(s.contains("choice"))return s.getInt("choice",Rules.AUTO);
  if(s.getBoolean("direct",false))return Rules.DIRECT;
  if(!url(c).isEmpty())return Rules.PLUG;
  // Retain a legacy alert profile on devices where Auto could start an actuator.
  return Watch.available()&&s.getBoolean("active",false)?Rules.ALERT:Rules.AUTO;
 }
 boolean monitor(){return Rules.monitor(cap,graphPixel);}
 int active(Context c){
  if(Check.prefs(c).getBoolean("direct",false))return Rules.DIRECT;
  int pick=choice(c);
  return Rules.select(pick,false,!url(c).isEmpty(),monitor());
 }
 static void settings(Context c){
  try{c.startActivity(new Intent("android.intent.action.POWER_USAGE_SUMMARY"));}
  catch(ActivityNotFoundException e){c.startActivity(new Intent(Settings.ACTION_SETTINGS));}
 }
 String details(Context c){
  String access=!Watch.available()?"pro tento model není v aplikaci ovladač":
   Watch.verifiedAccess()?"přístup dostupný":"přístup neověřen • spusťte test";
  String root=Watch.available()&&Watch.verifiedAccess()&&!Watch.node.canWrite()?"su ověřeno":"nezjištěno";
  if(Watch.available()&&Watch.node.canWrite())root="není nutný • dočasný přístup do restartu";
  int suggested=Rules.select(Rules.AUTO,Watch.verifiedAccess(),!url(c).isEmpty(),monitor());
  return title()+"\n\nDoporučení • "+methods[suggested]+"\n\nSystémový limit • "+limit()+
    "\n\nPřímé řízení • "+access+"\nRoot • "+root+
    "\n\nBypass Charging • nelze spolehlivě zjistit"+
    "\n\nHome Assistant • "+(url(c).isEmpty()?"bez adresy":"adresa uložená, fyzický stav neověřen")+
    "\n\nOznámení • "+(c.getSystemService(NotificationManager.class).areNotificationsEnabled()?"povolena":"zakázána")+
    "\n\nAplikace nemění systémový limit. Pokles proudu sám nepotvrzuje bypass.";
 }
 static void show(Main m){
  Device d=new Device(m);
  AlertDialog.Builder b=new AlertDialog.Builder(m).setTitle("Diagnostika zařízení")
    .setMessage(d.details(m)).setPositiveButton("Zavřít",null)
    .setNeutralButton("Baterie systému",(dialog,which)->settings(m));
  if(Watch.available())b.setNegativeButton("Ověřit přístup",(dialog,which)->{
   Check.queue.execute(()->{
    String message;
    try{Watch.probe();message="Přístup ověřen. Pro přímé řízení vyberte meze a zapněte automatiku.";}
    catch(java.io.IOException e){message="Přístup chybí • "+e.getMessage();}
    final String result=message;
    m.runOnUiThread(()->{if(!m.isFinishing()&&!m.isDestroyed())
     new AlertDialog.Builder(m).setMessage(result).setPositiveButton("OK",null).show();});
   });
  });
  b.show();
 }
}
