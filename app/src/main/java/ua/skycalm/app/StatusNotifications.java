package ua.skycalm.app;
import android.Manifest;import android.app.*;import android.content.*;import android.content.pm.PackageManager;import android.os.Build;
public final class StatusNotifications {
 public static void observe(Context c,Repo.Snapshot s){
  if(!s.valid())return;
  android.content.SharedPreferences p=Repo.prefs(c);
  int previous=p.getInt("noticeState:"+s.placeKey,-1);
  if(NoticePolicy.changed(true,previous,s.state,true))try{Alarms.statusChanged(c,s.state);}catch(Exception ignored){}
  boolean started=NoticePolicy.changed(true,previous,s.state,true)&&s.state==1;
  // A ballistic threat added to an alert already in progress is also worth a signal (not on first observation).
  boolean ballisticNow=ballistic(s)&&!p.getBoolean("ballistic:"+s.placeKey,false)&&(previous==0||previous==1);
  // Yellow (drones) turning red (missiles, massed attack) during the same alert is a new danger.
  boolean raised=s.state==1&&previous==1&&s.causes.equals("level-red")&&p.getString("level:"+s.placeKey,"").equals("level-yellow");
  String had=p.getString("threats:"+s.placeKey,null);boolean shelling=s.state==0&&!s.threats.isEmpty()&&had!=null&&!had.equals(s.threats)&&s.threats.length()>had.length();
  p.edit().putString("level:"+s.placeKey,s.causes).putString("threats:"+s.placeKey,s.threats).apply();
  p.edit().putInt("noticeState:"+s.placeKey,s.state).putBoolean("ballistic:"+s.placeKey,ballistic(s)||(s.state==1&&s.via.equals("map")&&p.getBoolean("ballistic:"+s.placeKey,false))).apply(); // the map names no causes, so it cannot end a ballistic threat
  if(started||ballisticNow||raised)Voice.say(c,ballistic(s)?Voice.BALLISTIC:Voice.ALERT); // its own switch, whatever the notifications are set to
  int pick=NoticePolicy.pick(started||raised||shelling,ballisticNow,Notify.on(c,Notify.ALERT),Notify.sound(c,Notify.ALERT),Notify.on(c,Notify.BALLISTIC),Notify.sound(c,Notify.BALLISTIC));
  if(pick==NoticePolicy.NONE)return; // the all-clear is announced by Alarms.statusChanged
  Notify.Kind kind=pick==NoticePolicy.BALLISTIC?Notify.BALLISTIC:Notify.ALERT;
  if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return;
  NotificationManager nm=c.getSystemService(NotificationManager.class);
  if(!nm.areNotificationsEnabled())return;
  String channel=Notify.channel(c,kind);
  PendingIntent open=PendingIntent.getActivity(c,41,new Intent(c,MainActivity.class).putExtra("refresh",true),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  String detail=(ballistic(s)?L.s(c,R.string.feat_ballistic_title)+". ":s.causes.startsWith("level-")?L.causes(c,s.causes)+". ":"")+s.provider(c)+" · "+L.clock(c,s.checked)+". "+L.s(c,R.string.ui_088);
  Notification.Builder draft=new Notification.Builder(c,channel).setSmallIcon(R.drawable.ic_sky)
   .setContentTitle(Place.current(c).label()+" · "+s.title(c)).setContentText(detail)
   .setStyle(new Notification.BigTextStyle().bigText(detail)).setContentIntent(open).setAutoCancel(true)
   .setTimeoutAfter(120_000).setShowWhen(true).setWhen(s.checked);if(s.state==1||shelling)draft.addAction(shelters(c));Notification note=draft.build();
  try{nm.cancel(42);nm.notify(42,note);}catch(SecurityException ignored){}
 }
 static Notification.Action shelters(Context c){
  return new Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(c,R.drawable.ic_tile),L.s(c,R.string.feat_notify_shelter),PendingIntent.getActivity(c,45,new Intent(c,MainActivity.class).setAction("ua.skycalm.app.SHELTER"),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE)).build();
 }
 static boolean ballistic(Repo.Snapshot s){return s.valid()&&s.state==1&&s.causes.contains("ballistic");}
 /** Start time to count from: official start if the source gave one, otherwise the first time this phone saw the alert. */
 static long start(Context c,Repo.Snapshot s,boolean[] official){
  if(s.since>0){official[0]=true;return s.since;}
  java.util.List<AlertHistory.Span> spans=AlertHistory.spans(Repo.prefs(c).getString("history:"+s.placeKey,""));
  if(!spans.isEmpty()&&spans.get(spans.size()-1).open())return spans.get(spans.size()-1).start;
  return s.checked;
 }
 public static void cancelOngoing(Context c){try{c.getSystemService(NotificationManager.class).cancel(43);}catch(Exception ignored){}Repo.prefs(c).edit().remove("ongoingShown").apply();}
 /** Persistent row with a running timer while an official alert is on. Cleared only by a valid all-clear; stale data is labelled, never treated as all-clear. */
 public static void ongoing(Context c,Repo.Snapshot s){ongoing(c,s,false);}
 /** unwatched: the frequent checks have stopped, so a ticking timer would promise more than we know. */
 static void ongoing(Context c,Repo.Snapshot s,boolean unwatched){
  android.content.SharedPreferences p=Repo.prefs(c);boolean shown=p.getBoolean("ongoingShown",false);
  if(!Notify.on(c,Notify.ONGOING)){if(shown)cancelOngoing(c);return;}
  if(s.valid()&&s.state==0){if(shown)cancelOngoing(c);return;}if(unwatched&&!shown)return;
  boolean alert=s.valid()&&s.state==1;if(!alert&&!shown)return;
  if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return;
  NotificationManager nm=c.getSystemService(NotificationManager.class);if(!nm.areNotificationsEnabled())return;
  String channel=Notify.channel(c,Notify.ONGOING);
  boolean[] official={false};long start=start(c,s,official);
  String text;
  if(!alert||unwatched)text=L.s(c,R.string.feat_ongoing_stale);
  else{text=(ballistic(s)?L.s(c,R.string.feat_ballistic_short)+" · ":"")+s.shortCause(c)+" · "+(official[0]?L.s(c,R.string.feat_ongoing_official):L.s(c,R.string.feat_ongoing_observed))+" "+Engine.clock(start).substring(6,11);}
  if(alert){int[] bat=PowerInfo.battery(c);if(bat[0]>=0&&bat[0]<=25&&bat[1]==0)text+=" · "+String.format(java.util.Locale.ROOT,L.s(c,R.string.feat_battery_low),bat[0]);}
  PendingIntent open=PendingIntent.getActivity(c,44,new Intent(c,MainActivity.class).putExtra("refresh",true),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  Notification.Builder b=new Notification.Builder(c,channel).setSmallIcon(R.drawable.ic_tile).setColor(0xffd9483b)
   .setContentTitle(Place.current(c).label()+" · "+L.s(c,R.string.feat_tile_alert)).setContentText(text).setStyle(new Notification.BigTextStyle().bigText(text))
   .setOngoing(true).setOnlyAlertOnce(true).setShowWhen(true).setWhen(start).setUsesChronometer(alert&&!unwatched).setCategory(Notification.CATEGORY_STATUS)
   .setVisibility(Notification.VISIBILITY_PUBLIC).setContentIntent(open).addAction(shelters(c));
  try{nm.notify(43,b.build());p.edit().putBoolean("ongoingShown",true).apply();}catch(SecurityException ignored){}
 }
}


