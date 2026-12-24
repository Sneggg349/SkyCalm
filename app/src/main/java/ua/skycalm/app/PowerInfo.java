package ua.skycalm.app;
import android.Manifest;import android.app.*;import android.content.*;import android.content.pm.PackageManager;import android.os.Build;
import java.time.*;import java.util.Locale;

/** Current scheduled power state for the chosen group, shared by the widget and the outage reminder. */
public final class PowerInfo {
 public static final class Info {public boolean emergency;public boolean off;public int change=-1;public boolean nextDay;public Power.Day today,tomorrow;}
 static ZonedDateTime now(){return ZonedDateTime.now(ZoneId.of("Europe/Kyiv"));}
 /** Groups are kept per supplier, so switching oblasts never shows a group of another grid. Choices made before 3.5 belong to Kyiv. */
 static void migrate(Context c){
  android.content.SharedPreferences p=Repo.prefs(c);if(p.getBoolean("powerFeeds",false))return;android.content.SharedPreferences.Editor e=p.edit().putBoolean("powerFeeds",true);
  String old=p.getString("powerGroup","");if(!old.isEmpty()){e.putString("powerGroup:kyiv",old);Place place=Place.current(c);if(!old.equals("-")&&!place.kyiv())e.putString("powerFeed:"+place.stateId,"kyiv");}
  if(!p.getString("powerBody","").isEmpty())e.putString("powerBodyFeed","kyiv");e.apply();
 }
 /** The supplier whose schedule is shown for the selected place; null where nobody publishes one. */
 public static Power.Feed feed(Context c){
  migrate(c);String state=Place.current(c).stateId;Power.Feed f=Power.feed(Repo.prefs(c).getString("powerFeed:"+state,""));if(f!=null)return f;
  java.util.List<Power.Feed> l=Power.feeds(state);return l.isEmpty()?null:l.get(0);
 }
 /** Chosen group, "" if none yet, "-" if the card is hidden. */
 static String choice(Context c){Power.Feed f=feed(c);return f==null?"":Repo.prefs(c).getString("powerGroup:"+f.id,"");}
 static void choose(Context c,String g){Power.Feed f=feed(c);if(f!=null)Repo.prefs(c).edit().putString("powerGroup:"+f.id,g).apply();}
 static String group(Context c){String g=choice(c);return g.isEmpty()||g.equals("-")?null:g;}
 /** Last downloaded schedule of the current supplier, or "". */
 static String body(Context c){Power.Feed f=feed(c);android.content.SharedPreferences p=Repo.prefs(c);return f!=null&&f.id.equals(p.getString("powerBodyFeed",""))?p.getString("powerBody",""):"";}
 static Power.Schedule plan(Context c){String g=group(c);if(g==null)return null;try{String body=body(c);return body.isEmpty()?null:Power.parse(body,g);}catch(Exception e){return null;}}
 /** Null when no group is chosen or today's schedule is not known; never guesses. */
 public static Info get(Context c){
  Power.Schedule s=plan(c);if(s==null)return null;ZonedDateTime k=now();
  Info i=new Info();i.today=Power.forDate(s,k.toLocalDate().toString());i.tomorrow=Power.forDate(s,k.toLocalDate().plusDays(1).toString());
  if(i.today==null)return null;
  if(i.today.emergency()){i.emergency=true;return i;}
  if(!i.today.applies())return null;
  Power.Now n=Power.at(i.today,k.getHour()*60+k.getMinute());i.off=n.off;i.change=n.change;
  if(n.off&&n.change==1440&&i.tomorrow!=null&&i.tomorrow.applies()&&!i.tomorrow.off.isEmpty()&&i.tomorrow.off.get(0)[0]==0){i.change=i.tomorrow.off.get(0)[1];i.nextDay=true;}
  return i;
 }
 /** Collected schedules never carry emergency outages, so a fresh Ukrenergo post about them for this oblast is worth a warning. */
 static boolean emergencyNews(Context c){Repo.Source e=Repo.energy;if(e==null)return false;String state=Place.current(c).stateId;long now=System.currentTimeMillis();Engine.Post best=null;int found=0;
  for(Engine.Post x:e.posts){if(!Engine.fresh(x.time,now,12*3600_000L))continue;int v=City.emergency(x.text,state);if(v!=0&&(best==null||x.time>best.time)){best=x;found=v;}}return found>0;}
 public static String line(Context c,Info i){
  if(i==null)return null;
  if(i.emergency)return L.s(c,R.string.feat_power_widget_emergency);
  if(i.change<0)return L.s(c,R.string.feat_power_widget_free);
  String at=(i.nextDay?L.s(c,R.string.feat_power_tomorrow).toLowerCase(Locale.ROOT)+" ":"")+Power.hm(i.change);
  return String.format(Locale.ROOT,L.s(c,i.off?R.string.feat_power_widget_off:R.string.feat_power_widget_on),at);
 }

 /** Next planned outage start (epoch ms) today or tomorrow, or 0. */
 static long[] nextOutage(Context c){
  Power.Schedule s=plan(c);if(s==null)return null;ZonedDateTime k=now();long nowMs=System.currentTimeMillis();
  for(int add=0;add<2;add++){LocalDate date=k.toLocalDate().plusDays(add);Power.Day d=Power.forDate(s,date.toString());if(d==null||!d.applies())continue;
   for(int[] o:d.off){if(add==1&&o[0]==0)continue; // continuation of an outage that started before midnight
    long start=date.atStartOfDay(k.getZone()).plusMinutes(o[0]).toInstant().toEpochMilli(),end=date.atStartOfDay(k.getZone()).plusMinutes(o[1]).toInstant().toEpochMilli();
    if(start>nowMs)return new long[]{start,end};}}
  return null;
 }
 /** Current outage window if power is off by schedule now, otherwise the next one; null if none known. */
 static long[] nextOutageOrNow(Context c){
  Power.Schedule s=plan(c);if(s==null)return null;ZonedDateTime k=now();Power.Day d=Power.forDate(s,k.toLocalDate().toString());
  if(d!=null&&d.applies()){int m=k.getHour()*60+k.getMinute();for(int[] o:d.off)if(m>=o[0]&&m<o[1]){long base=k.toLocalDate().atStartOfDay(k.getZone()).toInstant().toEpochMilli();return new long[]{System.currentTimeMillis(),base+o[1]*60_000L};}}
  return nextOutage(c);
 }
 /** Battery level 0..100 and whether it is charging; {-1,0} if unknown. */
 static int[] battery(Context c){try{android.os.BatteryManager bm=c.getSystemService(android.os.BatteryManager.class);int lvl=bm.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY);return new int[]{lvl<0||lvl>100?-1:lvl,bm.isCharging()?1:0};}catch(Exception e){return new int[]{-1,0};}}
 static PendingIntent alarm(Context c){return PendingIntent.getBroadcast(c,91,new Intent(c,PowerReminder.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 /** Arms one inexact alarm `lead` minutes before the next planned outage. Inexact on purpose: no exact-alarm permission. */
 public static void schedule(Context c){
  AlarmManager am=c.getSystemService(AlarmManager.class);am.cancel(alarm(c));
  int lead=Repo.prefs(c).getInt("powerRemind",30);if(lead<=0)return;long[] next=nextOutage(c);if(next==null)return;
  long at=Math.max(System.currentTimeMillis()+5_000,next[0]-lead*60_000L);
  am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,alarm(c));
 }
 static void remind(Context c){
  int lead=Repo.prefs(c).getInt("powerRemind",30);long[] next=nextOutage(c);
  if(lead>0&&next!=null){long left=next[0]-System.currentTimeMillis();String key=feed(c).id+":"+group(c)+":"+next[0];
   if(left>0&&left<=(lead+10)*60_000L&&!key.equals(Repo.prefs(c).getString("powerRemindKey",""))){notify(c,next,left);Repo.prefs(c).edit().putString("powerRemindKey",key).apply();}}
  schedule(c);
 }
 static void notify(Context c,long[] next,long left){
  if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return;
  NotificationManager nm=c.getSystemService(NotificationManager.class);if(!nm.areNotificationsEnabled())return;
  String channel=Notify.channel(c,Notify.POWER);
  long mins=Math.max(1,Math.round(left/60_000.0));
  String title=String.format(Locale.ROOT,L.s(c,R.string.feat_power_remind_title),mins);
  int[] bat=battery(c);String batt=bat[0]<0?"":" "+String.format(Locale.ROOT,L.s(c,bat[0]<50&&bat[1]==0?R.string.feat_battery_charge:R.string.feat_battery),bat[0])+".";
  String text=Engine.clock(next[0]).substring(6,11)+"–"+Engine.clock(next[1]).substring(6,11)+"."+batt+" "+L.s(c,R.string.feat_power_remind_text);
  PendingIntent open=PendingIntent.getActivity(c,92,new Intent(c,MainActivity.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  try{nm.notify(45,new Notification.Builder(c,channel).setSmallIcon(R.drawable.ic_tile).setContentTitle(title).setContentText(text).setStyle(new Notification.BigTextStyle().bigText(text))
   .setContentIntent(open).setAutoCancel(true).setTimeoutAfter(Math.max(60_000,left+30*60_000L)).build());}catch(SecurityException ignored){}
 }
}
