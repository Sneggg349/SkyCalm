package ua.skycalm.app;
import android.app.*;import android.content.*;import android.os.*;
public class MonitorService extends Service {
 public static volatile boolean running=false;
 private final Handler h=new Handler();private PowerManager.WakeLock wake;private long renewed;
 public static boolean enabled(Context c){return Repo.prefs(c).getBoolean("autoEnabled",true);}
 public static void ensure(Context c){
  if(!enabled(c)||running)return;
  try{c.startForegroundService(new Intent(c,MonitorService.class));}
  catch(RuntimeException e){Repo.prefs(c).edit().putString("autoReason","blocked").apply();RefreshJob.schedule(c);SkyWidget.render(c);}
 }
 public static void enable(Context c){Repo.prefs(c).edit().putBoolean("autoEnabled",true).apply();ensure(c);}
 public static void disable(Context c){Repo.prefs(c).edit().putBoolean("autoEnabled",false).putString("autoReason","paused").apply();c.stopService(new Intent(c,MonitorService.class));SkyWidget.render(c);}
 public static String mode(Context c){
  if(!enabled(c))return L.s(c,R.string.auto_paused);
  String reason=Repo.prefs(c).getString("autoReason","");
  if(reason.equals("limit")||reason.equals("blocked"))return L.s(c,R.string.auto_limited);
  if(reason.equals("boot"))return L.s(c,R.string.auto_boot);
  return L.s(c,R.string.auto_not_running);
 }
 private final Runnable tick=new Runnable(){public void run(){
  if(!enabled(MonitorService.this)){stopSelf();return;}
  if(wake!=null&&(SystemClock.elapsedRealtime()-renewed>60_000||!wake.isHeld())){wake.acquire(10*60_000L);renewed=SystemClock.elapsedRealtime();}
  if(MonitorPolicy.due(Repo.busy.get(),Repo.lastAttempt,System.currentTimeMillis(),Repo.interval(MonitorService.this)))Repo.refresh(MonitorService.this,()->notifyNow());
  h.postDelayed(this,1000);
 }};
 Notification note(){
  PendingIntent stop=PendingIntent.getService(this,2,new Intent(this,MonitorService.class).setAction("stop"),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  PendingIntent open=PendingIntent.getActivity(this,1,new Intent(this,MainActivity.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  return new Notification.Builder(this,"monitor").setSmallIcon(R.drawable.ic_sky).setContentTitle(L.s(this,R.string.auto_note))
   .setContentText(Repo.get(this).title(this)).setContentIntent(open).setOnlyAlertOnce(true).setOngoing(true)
   .addAction(new Notification.Action.Builder(null,L.s(this,R.string.auto_stop),stop).build()).build();
 }
 void notifyNow(){if(running)getSystemService(NotificationManager.class).notify(7,note());}
 @Override public int onStartCommand(Intent intent,int flags,int id){
  if(intent!=null&&"stop".equals(intent.getAction())){disable(this);stopSelf();return START_NOT_STICKY;}
  if(!enabled(this)){stopSelf();return START_NOT_STICKY;}
  NotificationManager nm=getSystemService(NotificationManager.class);
  NotificationChannel ch=new NotificationChannel("monitor",L.s(this,R.string.auto_note),NotificationManager.IMPORTANCE_LOW);ch.setSound(null,null);ch.enableVibration(false);nm.createNotificationChannel(ch);
  try{startForeground(7,note());}
  catch(RuntimeException ex){Repo.prefs(this).edit().putString("autoReason","blocked").apply();RefreshJob.schedule(this);stopSelf();return START_NOT_STICKY;}
  running=true;Repo.prefs(this).edit().putString("autoReason","").apply();
  if(wake==null){wake=getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"SkyCalm:monitor");wake.setReferenceCounted(false);}
  h.removeCallbacks(tick);h.post(tick);SkyWidget.render(this);
  return START_STICKY;
 }
 @Override public void onDestroy(){
  running=false;h.removeCallbacksAndMessages(null);if(wake!=null&&wake.isHeld())wake.release();
  stopForeground(STOP_FOREGROUND_REMOVE);RefreshJob.schedule(this);SkyWidget.render(this);super.onDestroy();
 }
 @Override public void onTimeout(int startId,int fgsType){Repo.prefs(this).edit().putString("autoReason","limit").apply();RefreshJob.schedule(this);stopSelf();}
 @Override public IBinder onBind(Intent i){return null;}
}
