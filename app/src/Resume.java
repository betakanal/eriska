package app.lafix.host;
import android.app.*;
import android.content.*;

// After the APK is updated the system kills the process; bring the saved host back up
// so the bot and the install stage continue instead of starting from zero.
public class Resume extends BroadcastReceiver {
 @Override public void onReceive(Context c,Intent i){
  if(c==null)return;
  SharedPreferences p=c.getSharedPreferences("host",0);
  if(!p.contains("active")||Host.live!=null)return;
  try{c.startForegroundService(new Intent(c,Host.class));}
  catch(Exception e){
   try{
    PendingIntent go=PendingIntent.getActivity(c,0,new Intent(c,Main.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
    NotificationManager nm=c.getSystemService(NotificationManager.class);
    nm.createNotificationChannel(new NotificationChannel("host","Хостинг",NotificationManager.IMPORTANCE_LOW));
    nm.notify(9,new Notification.Builder(c,"host")
     .setSmallIcon(c.getResources().getIdentifier("eriska_mono","drawable",c.getPackageName()))
     .setContentTitle("eriska обновлена").setContentText("Нажми, чтобы продолжить работу юзербота")
     .setContentIntent(go).setAutoCancel(true).build());
   }catch(Exception ignored){}
  }
 }
}
