package cz.baterie.straz.note10;

import android.app.*;
import android.app.job.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.concurrent.*;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONObject;

public class Updates extends JobService {
 static final String BASE="https://raw.githubusercontent.com/RobertBenedikt/note10-battery/";
 static final String HEAD="https://api.github.com/repos/RobertBenedikt/note10-battery/git/ref/heads/main";
 static final ExecutorService worker=Executors.newSingleThreadExecutor();
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("updates",0);}
 static void schedule(Context c){try{scheduleJob(c);}catch(RuntimeException e){android.util.Log.w("BatterySaver","Update scheduling failed",e);}}
 static void scheduleJob(Context c){
  JobScheduler js=c.getSystemService(JobScheduler.class);
  if(!prefs(c).getBoolean("enabled",true)){js.cancel(72);return;}
  if(js.getPendingJob(72)==null)js.schedule(new JobInfo.Builder(72,new ComponentName(c,Updates.class))
    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(6*3600000L).setPersisted(true).build());
 }
 static void controls(Main m){
  m.label("Aktualizace z GitHubu",19,0);
  CheckBox auto=new CheckBox(m);
  auto.setText("Automaticky kontrolovat a instalovat • 6 h");
  auto.setChecked(prefs(m).getBoolean("enabled",true));m.add(auto,-1);
  auto.setOnCheckedChangeListener((v,on)->{prefs(m).edit().putBoolean("enabled",on).apply();schedule(m);});
  TextView info=m.label("",14,0xffd5f3e7);
  m.updateInfo=info;
  m.button("Zkontrolovat aktualizace",m.green,()->{
   status(m,"Kontroluji GitHub…",null);
   render(m);
   worker.execute(()->{check(m.getApplicationContext(),true);m.runOnUiThread(()->render(m));});
  });
  m.label("Instaluje se jen novější APK se stejným podpisem. Android může vyžadovat povolení zdroje nebo potvrzení instalace.",14,0);
  m.button("Povolení instalace aktualizací",-1,()->{
   try{m.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+m.getPackageName())));}
   catch(ActivityNotFoundException e){Toast.makeText(m,"Nastavení není dostupné",1).show();}
  });
 }
 static void render(Main m){
  if(m.updateInfo==null)return;
  SharedPreferences p=prefs(m);
  String result=p.getString("checkedFor","").equals(version(m))?
    p.getString("message","Zatím bez kontroly"):"Tuto verzi jste zatím nekontrolovali.";
  String text="V telefonu  "+version(m)+"\nGitHub při posledním načtení  "+p.getString("remote","—")+"\n"+result;
  if(!text.contentEquals(m.updateInfo.getText()))m.updateInfo.setText(text);
 }
 static String version(Context c){
  try{return c.getPackageManager().getPackageInfo(c.getPackageName(),0).versionName;}
  catch(Exception e){return "?";}
 }
 static void status(Context c,String msg,Intent action){
  prefs(c).edit().putString("checkedFor",version(c)).putString("message",android.text.format.DateFormat.format("dd.MM. HH:mm",System.currentTimeMillis())+"  "+msg).apply();
  NotificationManager n=c.getSystemService(NotificationManager.class);
  if(action==null){n.cancel(72);return;}
  n.createNotificationChannel(new NotificationChannel("updates","Aktualizace",3));
  n.notify(72,new Notification.Builder(c,"updates").setSmallIcon(R.drawable.cell).setContentTitle("Battery Saver Note10+")
    .setContentText(msg).setAutoCancel(true).setContentIntent(PendingIntent.getActivity(c,72,action,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT)).build());
 }
 static void get(String path,OutputStream out,int limit)throws IOException{
  HttpsURLConnection h=(HttpsURLConnection)new URL(path).openConnection();
  h.setRequestProperty("User-Agent","BatterySaver-Android");h.setRequestProperty("Cache-Control","no-cache");
  h.setInstanceFollowRedirects(false);h.setConnectTimeout(12000);h.setReadTimeout(20000);h.setUseCaches(false);
  try{
   if(h.getResponseCode()==404)throw new FileNotFoundException();if(h.getResponseCode()!=200)throw new IOException();
   try(InputStream in=h.getInputStream()){
    byte[] b=new byte[8192];int count;
    while((count=in.read(b))!=-1){if((limit-=count)<0)throw new IOException();out.write(b,0,count);}
   }
  }finally{h.disconnect();}
 }
 static void check(Context c,boolean manual){
  File apk=new File(c.getCacheDir(),"candidate.apk");
  try{
   PackageManager pm=c.getPackageManager();
   PackageInfo old=pm.getPackageInfo(c.getPackageName(),PackageManager.GET_SIGNATURES);
   ByteArrayOutputStream data=new ByteArrayOutputStream();
   // Resolve the branch once. Metadata and APK must be from the same commit.
   String ref;
   try{
    get(HEAD,data,16384);
    ref=new JSONObject(data.toString("UTF-8")).getJSONObject("object").getString("sha");
    if(!ref.matches("[a-f0-9]{40}"))throw new IOException();
   }catch(IOException unavailable){ref="refs/heads/main";}
   data.reset();
   get(BASE+ref+"/update.json",data,4096);
   JSONObject meta=new JSONObject(data.toString("UTF-8"));
   int code=meta.getInt("versionCode");
   String remote=meta.getString("versionName");
   if(!remote.matches("[0-9]+[.][0-9]+[.][0-9]+"))throw new IOException();
   prefs(c).edit().putString("remote",remote).apply();
   android.util.Log.i("BatterySaver","GitHub versionCode="+code+" installed="+old.versionCode);
   if(code<old.versionCode){status(c,"Na GitHubu je zatím starší vydání",null);return;}
   if(code==old.versionCode){status(c,ref.contains("/")?"Záložní zdroj nehlásí novější verzi":"Ověřeno na GitHubu • verze se shodují",null);return;}
   MessageDigest digest=MessageDigest.getInstance("SHA-256");
   try(OutputStream out=new java.security.DigestOutputStream(new FileOutputStream(apk),digest)){
    get(BASE+ref+"/BatterySaver.apk",out,16*1024*1024);
   }
   String hash=String.format("%064x",new java.math.BigInteger(1,digest.digest()));
   if(!hash.equals(meta.getString("sha256")))throw new SecurityException();
   PackageInfo next=pm.getPackageArchiveInfo(apk.getPath(),PackageManager.GET_SIGNATURES);
   if(next==null||!old.packageName.equals(next.packageName)||next.versionCode!=code||!remote.equals(next.versionName)||
      old.signatures==null||old.signatures.length!=1||!Arrays.equals(old.signatures,next.signatures))throw new SecurityException();
   if(!manual&&!prefs(c).getBoolean("enabled",true))return;
   if(!pm.canRequestPackageInstalls()){
    status(c,"Verze "+remote+" • povolte instalaci a zopakujte kontrolu",new Intent(c,Main.class));return;
   }
   PackageInstaller installer=pm.getPackageInstaller();
   PackageInstaller.SessionParams p=new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
   p.setAppPackageName(c.getPackageName());
   if(Build.VERSION.SDK_INT>=31)p.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED);
   int id=installer.createSession(p);
   try(PackageInstaller.Session session=installer.openSession(id)){
    try(InputStream in=new FileInputStream(apk);OutputStream out=session.openWrite("base.apk",0,apk.length())){
     byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);session.fsync(out);
    }
    PendingIntent callback=PendingIntent.getBroadcast(c,id,new Intent(c,Result.class),PendingIntent.FLAG_UPDATE_CURRENT|(Build.VERSION.SDK_INT>=31?PendingIntent.FLAG_MUTABLE:0));
    status(c,"Předáno instalační službě Androidu",null);
    session.commit(callback.getIntentSender());
   }catch(Exception e){installer.abandonSession(id);throw e;}
  }catch(SecurityException e){status(c,"Aktualizace zamítnuta • ověření selhalo",new Intent(c,Main.class));}
   catch(FileNotFoundException e){status(c,"Veřejné vydání zatím není k dispozici.",null);}
   catch(Exception e){status(c,"Kontrola selhala. Ověřte síť a opakujte.",null);}
   finally{apk.delete();}
 }
 public static class Result extends BroadcastReceiver{
  public void onReceive(Context c,Intent i){
   int result=i.getIntExtra(PackageInstaller.EXTRA_STATUS,1);
   if(result==PackageInstaller.STATUS_PENDING_USER_ACTION){
    Intent confirm=i.getParcelableExtra(Intent.EXTRA_INTENT);
    if(confirm!=null){status(c,"Klepnutím potvrďte aktualizaci",confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));return;}
   }
   if(result==PackageInstaller.STATUS_SUCCESS)status(c,"Aktualizováno na "+version(c),null);
   else status(c,"Instalace nedokončena • zopakujte kontrolu",new Intent(c,Main.class));
  }
 }
 public boolean onStartJob(JobParameters p){worker.execute(()->{check(this,false);jobFinished(p,false);});return true;}
 public boolean onStopJob(JobParameters p){return false;}
}
