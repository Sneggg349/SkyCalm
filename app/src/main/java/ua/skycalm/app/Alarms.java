package ua.skycalm.app;
import android.Manifest;import android.app.*;import android.content.*;import android.content.pm.PackageManager;import android.media.*;import android.os.Build;
import java.util.*;

/**
 * "Danger near you" notifications built on the unofficial monitoring channels:
 *  - early warning (ballistic/missile for your city) on an alarm-stream channel, so it sounds even in silent mode (unless the user chose no sound);
 *    it bypasses Do Not Disturb only if the user granted that access;
 *  - "near you": danger words together with your district/community, during an alert and 30 min after it;
 *  - all-clear: "you can go out", with a debris reminder, on an observed official 1 -> 0 change.
 * Each notification says it is unofficial (except the all-clear, which follows the official status).
 */
public final class Alarms {
 public static boolean early(Context c){return Notify.on(c,Notify.EARLY);}
 public static boolean near(Context c){return Notify.on(c,Notify.NEAR);}
 public static boolean allClear(Context c){return Notify.on(c,Notify.CLEAR);}
 static boolean allowed(Context c){if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return false;return c.getSystemService(NotificationManager.class).areNotificationsEnabled();}
 /** Called after every refresh with the freshly fetched monitoring posts. */
 public static synchronized void scan(Context c,List<Repo.Source> sources,Repo.Snapshot s){
  boolean e=early(c),n=near(c);if(!e&&!n)return;
  android.content.SharedPreferences p=Repo.prefs(c);LinkedHashSet<String> seen=new LinkedHashSet<>();for(String x:p.getString("dangerSeen","").split("\n"))if(!x.isEmpty())seen.add(x);
  boolean init=p.getBoolean("dangerInit",false);long now=System.currentTimeMillis();Place place=Place.current(c);
  boolean alertOn=s.valid()&&s.state==1,window=alertOn||now-p.getLong("lastAlertEnd",0)<30*60_000L;long lastEarly=p.getLong("lastEarly",0);
  for(Repo.Source src:sources)for(Engine.Post raw:src.posts){Engine.Post post=raw;
   if(!Engine.fresh(post.time,now,10*60_000L))continue;if(!Danger.remember(seen,src.name+"/"+post.id,300)||!init)continue;
   if(!place.kyiv()){String cut=Place.towns(c).excerpt(raw.text,place.ids,place.stateId);if(cut.isEmpty())continue;post=new Engine.Post(raw.source,raw.id,cut,raw.time);}
   int scope=place.scope(c,post.text);
   if(e&&Engine.fresh(post.time,now,3*60_000L)&&(place.kyiv()?Danger.early(post.text,true,place.stateId):Danger.early(post.text,false,scope==Local.MINE||scope==Local.REGION))){if(now-lastEarly>60_000L){notifyEarly(c,post,s,false);lastEarly=now;}}
   else if(n&&window&&Danger.near(post.text,Place.local(c,post))){notifyNear(c,post);p.edit().putBoolean("nearDuring",true).apply();}
  }
  p.edit().putString("dangerSeen",String.join("\n",seen)).putBoolean("dangerInit",true).putLong("lastEarly",lastEarly).apply();
 }
 static int origin(Engine.Post post){return City.AIRFORCE.equals(post.source)?R.string.feat_early_airforce:R.string.feat_early_unofficial;}
 static String excerpt(String t){t=t.replace('\n',' ').trim();return t.length()>220?t.substring(0,220)+"…":t;}
 public static void notifyEarly(Context c,Engine.Post post,Repo.Snapshot s,boolean test){
  if(!test)Voice.say(c,Voice.EARLY);
  if(!allowed(c))return;NotificationManager nm=c.getSystemService(NotificationManager.class);Context lc=L.context(c);String id=Notify.channel(c,Notify.EARLY);
  String official=s==null?"":" "+L.s(lc,R.string.feat_early_official)+" "+s.title(lc)+".";
  String text=test?L.s(lc,R.string.feat_early_test_text):"@"+post.source+": "+excerpt(post.text)+"\n"+L.s(lc,origin(post))+official;
  PendingIntent open=PendingIntent.getActivity(c,95,new Intent(c,MainActivity.class).putExtra("refresh",true),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  Notification note=new Notification.Builder(c,id).setSmallIcon(R.drawable.ic_tile).setColor(0xffe5484d).setContentTitle(L.s(lc,post!=null&&City.AIRFORCE.equals(post.source)?R.string.feat_early_title_af:R.string.feat_early_title)).setContentText(text).setStyle(new Notification.BigTextStyle().bigText(text))
   .setCategory(Notification.CATEGORY_ALARM).setVisibility(Notification.VISIBILITY_PUBLIC).setContentIntent(open).setAutoCancel(true).setTimeoutAfter(10*60_000L).build();
  try{nm.notify(48,note);}catch(SecurityException ignored){}
 }
 static void notifyNear(Context c,Engine.Post post){
  if(!allowed(c))return;NotificationManager nm=c.getSystemService(NotificationManager.class);Context lc=L.context(c);
  String id=Notify.channel(c,Notify.NEAR);
  String text="@"+post.source+": "+excerpt(post.text)+"\n"+L.s(lc,origin(post));
  PendingIntent open=PendingIntent.getActivity(c,96,new Intent(c,MainActivity.class).putExtra("refresh",true),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  try{nm.notify(49,new Notification.Builder(c,id).setSmallIcon(R.drawable.ic_tile).setColor(0xfff5b94b).setContentTitle(L.s(lc,City.AIRFORCE.equals(post.source)?R.string.feat_early_title_af:R.string.feat_near_notify_title)).setContentText(text).setStyle(new Notification.BigTextStyle().bigText(text))
   .setVisibility(Notification.VISIBILITY_PUBLIC).setContentIntent(open).setAutoCancel(true).setTimeoutAfter(30*60_000L).build());}catch(SecurityException ignored){}
 }
 /** Official status changed; on 1 -> 0 tell the user it is over and to mind debris. */
 public static void statusChanged(Context c,int state){
  android.content.SharedPreferences p=Repo.prefs(c);boolean nearDuring=p.getBoolean("nearDuring",false);
  if(state==1){p.edit().putBoolean("nearDuring",false).apply();try{c.getSystemService(NotificationManager.class).cancel(50);}catch(Exception ignored){}return;}
  p.edit().putLong("lastAlertEnd",System.currentTimeMillis()).putBoolean("nearDuring",false).apply();
  try{c.getSystemService(NotificationManager.class).cancel(48);c.getSystemService(NotificationManager.class).cancel(42);}catch(Exception ignored){}
  Voice.say(c,Voice.CLEAR);
  if(!allClear(c)||!allowed(c))return;NotificationManager nm=c.getSystemService(NotificationManager.class);Context lc=L.context(c);
  String id=Notify.channel(c,Notify.CLEAR);
  String text=L.s(lc,R.string.feat_allclear_text)+(nearDuring?"\n"+L.s(lc,R.string.feat_allclear_near):"");
  PendingIntent open=PendingIntent.getActivity(c,97,new Intent(c,MainActivity.class).putExtra("refresh",true),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  try{nm.notify(50,new Notification.Builder(c,id).setSmallIcon(R.drawable.ic_tile).setColor(0xff4cc38a).setContentTitle(String.format(Locale.ROOT,L.s(lc,R.string.feat_allclear_title),Place.current(c).label())).setContentText(text)
   .setStyle(new Notification.BigTextStyle().bigText(text)).setContentIntent(open).setAutoCancel(true).setTimeoutAfter(2*3600_000L).build());}catch(SecurityException ignored){}
 }
}
