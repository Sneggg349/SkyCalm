package ua.skycalm.app;
import android.Manifest;import android.app.*;import android.content.*;import android.content.pm.PackageManager;import android.os.Build;
import java.time.*;import java.util.*;

/**
 * Morning digest: one quiet notification at the chosen time with the night's alerts, today's power schedule,
 * weather, metro and the official exchange rate. Fetches fresh data first, then falls back to what is stored.
 */
public class Digest extends BroadcastReceiver {
 static PendingIntent intent(Context c){return PendingIntent.getBroadcast(c,93,new Intent(c,Digest.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 public static boolean on(Context c){return Notify.on(c,Notify.DIGEST);}
 public static int time(Context c){return Repo.prefs(c).getInt("digestTime",450);}
 /** Inexact on purpose (no exact-alarm permission): Android may deliver it a few minutes late. */
 public static void schedule(Context c){
  AlarmManager am=c.getSystemService(AlarmManager.class);am.cancel(intent(c));if(!on(c))return;
  ZonedDateTime now=ZonedDateTime.now(Weather.KYIV);int m=time(c);ZonedDateTime at=now.toLocalDate().atStartOfDay(Weather.KYIV).plusMinutes(m);
  if(!at.isAfter(now.plusMinutes(1)))at=at.plusDays(1);
  am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at.toInstant().toEpochMilli(),intent(c));
 }
 @Override public void onReceive(Context c,Intent i){
  PendingResult r=goAsync();Context app=c.getApplicationContext();
  new Thread(()->{try{Thread load=new Thread(()->Repo.digestFetch(app));load.start();load.join(25_000);post(app);} catch(Exception ignored){}finally{try{schedule(app);}catch(Exception ignored){}r.finish();}}).start();
 }
 static String build(Context c){
  Context lc=L.context(c);List<String> lines=new ArrayList<>();long now=System.currentTimeMillis();Place place=Place.current(c);
  Repo.Snapshot s=Repo.get(c);if(s.valid()&&s.state==1)lines.add(L.s(lc,R.string.feat_digest_alert_now));else if(s.caution())lines.add(s.title(lc));
  // night: 22:00 yesterday until now
  long from=LocalDate.now(Weather.KYIV).minusDays(1).atTime(22,0).atZone(Weather.KYIV).toInstant().toEpochMilli();
  String json=place.kyiv()?Repo.kyivHistory(c):"";if(json.isEmpty())json=Repo.prefs(c).getString("history:"+place.key,"");
  AlertHistory.Stats st=AlertHistory.stats(AlertHistory.spans(json),AlertHistory.seen(json),from,now);
  boolean blind=AlertHistory.total(AlertHistory.unwatched(json,from,now))>60*60_000L;
  lines.add(st.count==0?L.s(lc,blind?R.string.feat_digest_night_unknown:R.string.feat_digest_night_none):String.format(Locale.ROOT,L.s(lc,R.string.feat_digest_night),st.count,dur(lc,st.total)));
  // power
  try{Power.Schedule sch=PowerInfo.plan(c);Power.Day d=Power.forDate(sch,LocalDate.now(Weather.KYIV).toString());
   if(d!=null&&d.emergency())lines.add(L.s(lc,R.string.feat_power_emergency_title));
   else if(d!=null&&d.applies()){if(d.off.isEmpty())lines.add(L.s(lc,R.string.feat_power_no_more));else{StringBuilder b=new StringBuilder();for(int[] o:d.off){if(b.length()>0)b.append(", ");b.append(Power.hm(o[0])).append("–").append(Power.hm(o[1]));}lines.add(String.format(Locale.ROOT,L.s(lc,R.string.feat_digest_power),b));}
    if(sch.agreement<0.9)lines.add(L.s(lc,R.string.feat_power_differs));if(PowerInfo.emergencyNews(c))lines.add(L.s(lc,R.string.feat_power_maybe));}
  }catch(Exception ignored){}
  // weather
  try{String b=Repo.prefs(c).getString("weatherBody","");if(!b.isEmpty()&&place.key.equals(Repo.prefs(c).getString("weatherKey",""))&&now-Repo.prefs(c).getLong("weatherFetched",0)<3*3600_000L){Weather.Data w=Weather.parse(b);String sky=w.days.isEmpty()||w.days.get(0).code<0?"":" · "+L.s(lc,MainActivity.SKY[City.sky(w.days.get(0).code)]);
   String max=w.days.isEmpty()?"":", "+String.format(Locale.ROOT,L.s(lc,R.string.feat_digest_max),Weather.deg(w.days.get(0).max));lines.add(Weather.deg(w.now)+max+sky);}}catch(Exception ignored){}
  // metro
  Repo.Source m=Repo.metro;if(m!=null&&!m.posts.isEmpty()){Engine.Post n=null;for(Engine.Post x:m.posts)if(n==null||x.time>n.time)n=x;
   if(n!=null&&Engine.fresh(n.time,now,12*3600_000L)){int ms=City.metroState(n.text);if(ms!=City.METRO_UNKNOWN)lines.add(L.s(lc,ms==City.METRO_NORMAL?R.string.feat_metro_normal:R.string.feat_metro_changed));}}
  // rates
  try{String b=Repo.prefs(c).getString("ratesBody","");if(!b.isEmpty()){Map<String,City.Rate> r=City.nbu(b,null);lines.add("USD "+City.money(r.get("USD").official)+" · EUR "+City.money(r.get("EUR").official)+" ("+L.s(lc,R.string.feat_rates_nbu)+")");}}catch(Exception ignored){}
  return String.join("\n",lines);
 }
 static String dur(Context lc,long ms){long m=Math.max(0,ms/60_000);return m>=60?String.format(Locale.ROOT,L.s(lc,R.string.feat_hours_minutes),m/60,m%60):String.format(Locale.ROOT,L.s(lc,R.string.feat_minutes),m);}
 static void post(Context c){
  if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return;
  NotificationManager nm=c.getSystemService(NotificationManager.class);if(!nm.areNotificationsEnabled())return;Context lc=L.context(c);
  String channel=Notify.channel(c,Notify.DIGEST);
  String text=build(c);String title=String.format(Locale.ROOT,L.s(lc,R.string.feat_digest_title),Place.current(c).label());
  PendingIntent open=PendingIntent.getActivity(c,94,new Intent(c,MainActivity.class).putExtra("refresh",true),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  String first=text.contains("\n")?text.substring(0,text.indexOf('\n')):text;
  try{nm.notify(46,new Notification.Builder(c,channel).setSmallIcon(R.drawable.ic_tile).setContentTitle(title).setContentText(first).setStyle(new Notification.BigTextStyle().bigText(text)).setContentIntent(open).setAutoCancel(true).setTimeoutAfter(6*3600_000L).build());}catch(SecurityException ignored){}
 }
}
