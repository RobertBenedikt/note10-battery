package cz.baterie.straz.note10;
import android.content.*;
import android.app.*;
import android.os.*;

public class Boot extends BroadcastReceiver {
 public void onReceive(Context c,Intent intent){
  String a=intent.getAction();
  if(Intent.ACTION_MY_PACKAGE_REPLACED.equals(a))Updates.schedule(c);
  if(!Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)&&!Intent.ACTION_BOOT_COMPLETED.equals(a)&&!Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(a))return;
  SharedPreferences d=c.createDeviceProtectedStorageContext().getSharedPreferences("boot",0);
  if(!d.getBoolean("active",false))return;
  // Migrate an existing alerts-only profile once, only when an administrator
  // has explicitly assigned the driver group to this app's private UID.
  if(Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)&&Watch.available()&&
     !d.contains("controlSelected")&&!d.getBoolean("direct",false)&&
     c.getSystemService(UserManager.class).isUserUnlocked()&&
     c.getSharedPreferences("settings",0).getString("url","").isEmpty()){
   try{
    if(Watch.node.canWrite()&&android.system.Os.stat(Watch.node.getPath()).st_gid==android.os.Process.myUid())
     d.edit().putBoolean("controlSelected",true).putBoolean("direct",true).apply();
   }catch(android.system.ErrnoException ignored){}
  }
  if(d.getBoolean("direct",false)){
   try{c.startForegroundService(new Intent(c,Watch.class));}
   catch(RuntimeException e){warn(c);}
  }else if(Intent.ACTION_BOOT_COMPLETED.equals(a)){
   PendingResult p=goAsync();
   Check.queue.execute(()->{try{Check.runCheck(c);}finally{p.finish();}});
  }
 }
 static void warn(Context c){
  NotificationManager n=c.getSystemService(NotificationManager.class);
  n.createNotificationChannel(new NotificationChannel("limits","Meze baterie",4));
  n.notify(1,new Notification.Builder(c,"limits").setSmallIcon(R.drawable.cell)
    .setContentTitle("Řízení nabíjení se nespustilo").setContentText("Otevřete Battery Saver Note10+ a ověřte oprávnění.")
    .setContentIntent(PendingIntent.getActivity(c,0,new Intent(c,Main.class),PendingIntent.FLAG_IMMUTABLE)).build());
 }
}
