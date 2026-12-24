package ua.skycalm.app;
import android.content.*;
import android.os.*;
import org.json.*;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

public final class Repo {
 public static final String API="https://kyiv.digital/open-api/air-alert/state",MAP="https://map.ukrainealarm.com/api/v2/data/mapUpdate";
 /** National picture for the "Ukraine now" card. Memory only; never used for the selected place's status. */
 public static final class Overview {public Set<String> ids=new HashSet<>();public long checked,attempted;public boolean valid(){return Engine.fresh(checked,System.currentTimeMillis(),Engine.STATUS_TTL);}}
 public static volatile Overview overview=new Overview();
 public static volatile boolean uiVisible;
 static void overview(Response r,long now){try{Overview o=new Overview();o.ids=MapAlerts.active(r.body,r.date,r.age,now);o.checked=now;o.attempted=now;overview=o;}catch(Exception ignored){}}
 public static final ExecutorService WORK=Executors.newSingleThreadExecutor();
 private static final ExecutorService FETCH=Executors.newFixedThreadPool(4);
 public static final AtomicBoolean busy=new AtomicBoolean(false);
 public static volatile long lastAttempt=0,revision=0;
 private static volatile Snapshot memory;
 public static class Source {
  String name,error="";long checked,lastPost,retryAt;List<Engine.Post> posts=new ArrayList<>();
  Source(String name){this.name=name;}
 }
 public static class Snapshot {
  String placeKey="31";int state=-1;String causes="",error="Ещё нет данных";long checked,serverTime,since;String via="";
  /** Beyond the siren: other official threats for this very place (ARTILLERY,…) and alerted territories inside a selected oblast or district. */
  String threats="",parts="";
  public boolean caution(){return valid()&&state==0&&!(threats.isEmpty()&&parts.isEmpty());}
  int cautionTitle(){return threats.contains("CHEMICAL")?R.string.feat_caut_chem:threats.contains("NUCLEAR")?R.string.feat_caut_nuclear:threats.contains("URBAN_FIGHTS")?R.string.feat_caut_urban:threats.contains("ARTILLERY")?R.string.feat_caut_artillery:!threats.isEmpty()?R.string.feat_caut_other:R.string.feat_caut_part;}List<Source> sources=new ArrayList<>();
  public boolean valid(){return error.isEmpty()&&Engine.fresh(checked,System.currentTimeMillis(),Engine.STATUS_TTL)&&Engine.fresh(serverTime,System.currentTimeMillis(),Engine.STATUS_TTL);}
  public String title(Context c){return !valid()?L.s(c,R.string.ui_118):state==1?L.s(c,R.string.geo_alert):caution()?L.s(c,cautionTitle()):L.s(c,R.string.geo_clear);}
  public String provider(Context c){return placeKey.equals("31")&&!via.equals("map")?L.s(c,R.string.ui_032):L.s(c,R.string.geo_map_source);} public String shortCause(Context c){return causes.isEmpty()?provider(c):L.causes(c,causes);}
 }
 public static android.content.SharedPreferences prefs(Context c){return c.getSharedPreferences("sky",Context.MODE_PRIVATE);}
 public static final int MAX_CHANNELS=8;
 public static String[] baseChannels(Context c){String own=prefs(c).getString("channels","");Place p=Place.current(c);return own.isEmpty()||own.equals(String.join(",",Engine.DEFAULT_CHANNELS))?Local.channels(p.ids,p.stateId):own.split(",");}
 public static List<String> extraChannels(Context c){
  String raw=prefs(c).getString("extraChannels:"+Place.current(c).key,"");
  List<String> out=new ArrayList<>();if(raw.isEmpty())return out;
  for(String x:raw.split(",")){String t=x.trim();if(!t.isEmpty())out.add(t);}
  return out;
 }
 public static boolean isExtraChannel(Context c,String name){
  for(String x:extraChannels(c))if(x.equalsIgnoreCase(name))return true;
  return false;
 }
 public static boolean hasCustomChannels(Context c){
  return !prefs(c).getString("channels","").isEmpty()||!extraChannels(c).isEmpty();
 }
 public static String[] channels(Context c){
  List<String> out=new ArrayList<>();Set<String> seen=new HashSet<>();
  for(String x:baseChannels(c)){String t=x.trim();if(!t.isEmpty()&&seen.add(t.toLowerCase(Locale.ROOT)))out.add(t);}
  for(String x:extraChannels(c)){String t=x.trim();if(!t.isEmpty()&&out.size()<MAX_CHANNELS&&seen.add(t.toLowerCase(Locale.ROOT)))out.add(t);}
  return out.toArray(new String[0]);
 }
 public static void addExtraChannel(Context c,String name){
  List<String> extras=extraChannels(c);
  for(String cur:channels(c))if(cur.equalsIgnoreCase(name))throw new IllegalArgumentException(L.s(c,R.string.feat_ch_dup));
  if(channels(c).length>=MAX_CHANNELS)throw new IllegalArgumentException(L.s(c,R.string.feat_ch_limit));
  extras.add(name);
  prefs(c).edit().putString("extraChannels:"+Place.current(c).key,String.join(",",extras)).apply();
 }
 public static void removeExtraChannel(Context c,String name){
  List<String> extras=extraChannels(c);
  extras.removeIf(x->x.equalsIgnoreCase(name));
  String key="extraChannels:"+Place.current(c).key;
  if(extras.isEmpty())prefs(c).edit().remove(key).apply();else prefs(c).edit().putString(key,String.join(",",extras)).apply();
 }
 public static void resetChannels(Context c){
  prefs(c).edit().remove("channels").remove("extraChannels:"+Place.current(c).key).apply();
 }
 /** Checks whether a public Telegram channel is reachable and contains readable text posts. Returns null on OK. */
 public static String testChannel(String name){
  try{Response r=http("https://t.me/s/"+name);List<Engine.Post> pp=Engine.parse(name,r.body);if(pp.isEmpty())return "Нет доступных текстовых постов / канал закрыт";return null;}
  catch(Exception e){return e.getMessage()==null?e.getClass().getSimpleName():e.getMessage();}
 }
 public static int interval(Context c){Snapshot s=get(c);boolean kyiv=Place.current(c).kyiv();int want=prefs(c).getInt("interval",30);
  if(prefs(c).getBoolean("turbo",true)&&s.valid()&&s.state==1)want=Math.min(want,s.causes.contains("ballistic")?5:kyiv?10:15);
  // Danger-near-you checks: monitoring channels every 5 s during an alert; with early warning on, at least every 10 s in Kyiv.
  if((Alarms.early(c)||Alarms.near(c))&&s.valid()&&s.state==1)want=5;else if(Alarms.early(c)&&kyiv)want=Math.min(want,10);
  return Math.max(kyiv?5:15,want);}
 public static synchronized Snapshot get(Context c){
  if(memory!=null&&memory.placeKey.equals(Place.current(c).key))return memory;
  Snapshot s=new Snapshot();
  try{JSONObject j=new JSONObject(prefs(c).getString("snapshot","{}"));s.placeKey=j.optString("placeKey","31");s.state=j.optInt("state",-1);s.causes=j.optString("causes");s.error=j.optString("error","Нет данных");s.checked=j.optLong("checked");s.serverTime=j.optLong("serverTime");s.since=j.optLong("since");s.via=j.optString("via","");s.threats=j.optString("threats","");s.parts=j.optString("parts","");
   JSONArray ss=j.optJSONArray("sources");if(ss!=null)for(int i=0;i<ss.length();i++){JSONObject x=ss.getJSONObject(i);Source a=new Source(x.getString("name"));a.error=x.optString("error");a.checked=x.optLong("checked");a.lastPost=x.optLong("lastPost");a.retryAt=x.optLong("retryAt");JSONArray pp=x.getJSONArray("posts");for(int k=0;k<pp.length();k++){JSONObject p=pp.getJSONObject(k);a.posts.add(new Engine.Post(a.name,p.getString("id"),p.getString("text"),p.getLong("time")));}s.sources.add(a);}
  }catch(Exception ignored){} if(!s.placeKey.equals(Place.current(c).key)){s=new Snapshot();s.placeKey=Place.current(c).key;} memory=s;return s;
 }
 public static synchronized void reset(Context c){Snapshot s=new Snapshot();s.placeKey=Place.current(c).key;memory=s;revision++;lastAttempt=0;prefs(c).edit().remove("snapshot").apply();} private static void save(Context c,Snapshot s){
  try{JSONObject j=new JSONObject();j.put("placeKey",s.placeKey).put("state",s.state).put("causes",s.causes).put("error",s.error).put("checked",s.checked).put("serverTime",s.serverTime).put("since",s.since).put("via",s.via).put("threats",s.threats).put("parts",s.parts);JSONArray ss=new JSONArray();
   for(Source a:s.sources){JSONObject x=new JSONObject();x.put("name",a.name).put("error",a.error).put("checked",a.checked).put("lastPost",a.lastPost).put("retryAt",a.retryAt);JSONArray pp=new JSONArray();for(Engine.Post p:a.posts)pp.put(new JSONObject().put("id",p.id).put("text",p.text).put("time",p.time));x.put("posts",pp);ss.put(x);}j.put("sources",ss);prefs(c).edit().putString("snapshot",j.toString()).apply();
  }catch(Exception ignored){}
 }
 static class Response {String body;long date,age;Response(String b,long d,long a){body=b;date=d;age=a;}}
 static class RateException extends IOException {long seconds;RateException(long seconds){super("Источник ограничил частоту запросов");this.seconds=seconds;}}
 static Response http(String address) throws Exception {return http(address,null,6000,7000);}
 static Response httpFast(String address) throws Exception {return http(address,null,4000,5000);}
 /** GET, or POST when a JSON body is given. */
 static Response http(String address,String json) throws Exception {return http(address,json,6000,7000);}
 static Response http(String address,String json,int connectMs,int readMs) throws Exception {
  HttpURLConnection conn=(HttpURLConnection)new URL(address).openConnection();
  conn.setConnectTimeout(connectMs);conn.setReadTimeout(readMs);conn.setUseCaches(false);
  conn.setRequestProperty("User-Agent","SkyCalm/1.0 (personal Android reader)");
  conn.setRequestProperty("Accept","application/json,text/html");conn.setRequestProperty("Cache-Control","no-cache");
  try{
   if(json!=null){conn.setDoOutput(true);conn.setRequestProperty("Content-Type","application/json");try(java.io.OutputStream o=conn.getOutputStream()){o.write(json.getBytes(StandardCharsets.UTF_8));}}
   int code=conn.getResponseCode();if(code==429){long wait=60;try{wait=Long.parseLong(conn.getHeaderField("Retry-After"));}catch(Exception ignored){}throw new RateException(Math.min(3600,Math.max(30,wait)));}
   if(code!=200)throw new IOException("HTTP "+code);
   long date=conn.getDate(),age=0;try{age=Long.parseLong(conn.getHeaderField("Age"));}catch(Exception ignored){}
   ByteArrayOutputStream bytes=new ByteArrayOutputStream();try(InputStream in=conn.getInputStream()){byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1){bytes.write(buf,0,n);if(bytes.size()>3_000_000)throw new IOException("Слишком большой ответ");}}
   return new Response(bytes.toString("UTF-8"),date,age);
  }finally{conn.disconnect();}
 }
 static Source fetchSource(String name,Source old){
  Source s=new Source(name);
  if(old!=null){s.posts=old.posts;s.lastPost=old.lastPost;s.checked=old.checked;s.retryAt=old.retryAt;}
  if(s.retryAt>System.currentTimeMillis()){s.error="Пауза до "+Engine.clock(s.retryAt);return s;}
  try{Response r=http("https://t.me/s/"+name);List<Engine.Post> pp=Engine.parse(name,r.body);if(pp.isEmpty())throw new IOException("Нет доступных текстовых постов / канал закрыт");
   s.posts=pp;s.lastPost=pp.get(0).time;s.checked=System.currentTimeMillis();s.retryAt=0;
  }catch(Exception ex){s.error=ex instanceof RateException?ex.getMessage():"Источник недоступен";s.retryAt=System.currentTimeMillis()+(ex instanceof RateException?((RateException)ex).seconds*1000:30_000);}
  return s;
 }
 public static void refresh(Context context,Runnable done){
  Context c=context.getApplicationContext();if(!busy.compareAndSet(false,true)){if(done!=null)new Handler(Looper.getMainLooper()).post(done);return;}
  lastAttempt=System.currentTimeMillis(); final Place place=Place.current(c);if(place.initial){busy.set(false);if(done!=null)new Handler(Looper.getMainLooper()).post(done);return;} // no place chosen yet: nothing to check
  final long generation=prefs(c).getLong("placeGeneration",0);
  WORK.execute(()->{
   Snapshot prev=get(c),s=new Snapshot();s.placeKey=place.key;
   s.state=prev.state;s.causes=prev.causes;s.checked=prev.checked;s.serverTime=prev.serverTime;s.since=prev.since;s.via=prev.via;s.threats=prev.threats;s.parts=prev.parts;
   try{
    List<Future<Source>> jobs=new ArrayList<>();
    for(String name:channels(c)){Source old=null;for(Source src:prev.sources)if(src.name.equals(name))old=src;final Source prior=old;jobs.add(FETCH.submit(()->fetchSource(name,prior)));}
    // Fetch the official Air Force channel outside Kyiv during an active alert too (or when early/near warnings are on), so all oblasts get live threat vectors.
    boolean wantAf=!place.kyiv()&&((prev.valid()&&prev.state==1)||Alarms.early(c)||Alarms.near(c))&&!Arrays.asList(channels(c)).contains(City.AIRFORCE);
    Future<Source> af=wantAf?FETCH.submit(()->fetchSource(City.AIRFORCE,airforce)):null;
    Future<ImpactReports.Batch> reports=FETCH.submit(()->ImpactReports.fetch(place));
    // Kyiv: city API first. If it fails or is in back-off, the official public map is used for the same territory (id 31).
    // Other places: the map only. Errors never turn into all-clear.
    boolean got=false;String fail=null;
    if(place.kyiv()){long retry=prefs(c).getLong("apiRetry",0);
     if(System.currentTimeMillis()<retry)fail="Ожидание после ошибки API до "+Engine.clock(retry);
     else try{Response r=httpFast(API);long now=System.currentTimeMillis();long real=trusted(r,API,now);AlertData data=AlertData.parse(r.body,r.date,r.age,real);
      s.state=data.state;s.causes=data.causes;s.since=data.since==0?0:data.since-(real-now);s.via="kyiv";s.threats="";s.parts="";s.checked=now;s.serverTime=r.date-(real-now);got=true;prefs(c).edit().remove("apiRetry").remove("mapZeroAt").apply();
     }catch(Exception ex){fail=ex instanceof IOException?ex.getMessage():"Не удалось проверить статус";prefs(c).edit().putLong("apiRetry",System.currentTimeMillis()+(ex instanceof RateException?((RateException)ex).seconds*1000:15_000)).apply();}}
    if(!got){long retry=prefs(c).getLong("mapRetry",0);
     if(System.currentTimeMillis()<retry){if(fail==null)fail="Ожидание после ошибки API до "+Engine.clock(retry);}
     else try{Response r=httpFast(MAP);long now=System.currentTimeMillis(),real=trusted(r,MAP,now);MapAlerts.Look look=MapAlerts.look(r.body,place.ids,Place.towns(c),r.date,r.age,real);int state=look.state;long zero=prefs(c).getLong("mapZeroAt",0);
      // The city said "alert" and then went silent. The map can lag behind it, so its "no alert" must hold for a while before it counts as an all-clear.
      boolean hold=false;if(place.kyiv()&&prev.via.equals("kyiv")&&prev.state==1&&now-prev.checked<15*60_000L&&state==0){if(zero==0||now<zero||now-zero>15*60_000L){zero=now;prefs(c).edit().putLong("mapZeroAt",now).apply();}hold=now-zero<150_000L;}
      if(!hold){prefs(c).edit().remove("mapZeroAt").apply();s.state=state;s.causes=state==1?look.level:"";s.threats=look.threats;s.parts=String.join(",",look.parts);long since=state==1?MapAlerts.since(r.body,place.ids,r.date,r.age,real):0;s.since=since==0?0:since-(real-now);s.via="map";s.checked=now;s.serverTime=r.date-(real-now);}
      got=true;overview(r,now);prefs(c).edit().remove("mapRetry").apply();
     }catch(Exception ex){if(fail==null)fail=ex instanceof IOException?ex.getMessage():"Не удалось проверить статус";prefs(c).edit().putLong("mapRetry",System.currentTimeMillis()+(ex instanceof RateException?((RateException)ex).seconds*1000:15_000)).apply();}}
    if(got)s.error="";else s.error=fail==null?"Не удалось проверить статус":fail;
    // Publish the official status right away; slow Telegram pages must not delay it.
    Snapshot early=new Snapshot();early.placeKey=s.placeKey;early.state=s.state;early.causes=s.causes;early.error=s.error;early.checked=s.checked;early.serverTime=s.serverTime;early.since=s.since;early.via=s.via;early.threats=s.threats;early.parts=s.parts;early.sources=prev.sources;
    boolean published=false;
    synchronized(Repo.class){if(generation==prefs(c).getLong("placeGeneration",0)&&place.key.equals(Place.current(c).key)){memory=early;revision++;save(c,early);observe(c,early);published=true;}}
    if(published)new Handler(Looper.getMainLooper()).post(()->{SkyWidget.render(c);StatusTile.update(c);});
    List<Source> raw=new ArrayList<>();for(Future<Source> job:jobs){Source x=job.get();raw.add(x);Source y=new Source(x.name);y.error=x.error;y.checked=x.checked;y.lastPost=x.lastPost;y.retryAt=x.retryAt;y.posts=place.feed(c,x.name,x.posts);s.sources.add(y);}
    try{List<Source> watch=new ArrayList<>(raw);if(af!=null){airforce=af.get();watch.add(airforce);}Alarms.scan(c,watch,s);
     if(GeminiVectors.enabled(c)){List<Engine.Post> allPosts=new ArrayList<>();for(Source x:watch)if(x!=null&&x.posts!=null)allPosts.addAll(x.posts);GeminiVectors.analyzeIfNeeded(c,allPosts);GeminiVectors.analyzeUtilityIfNeeded(c,allPosts);}}catch(Exception ignored){}
    ImpactReports.Batch batch=reports.get();synchronized(Repo.class){if(generation==prefs(c).getLong("placeGeneration",0)&&place.key.equals(Place.current(c).key)){ImpactReports.latest=batch;memory=s;revision++;save(c,s);observe(c,s);}else lastAttempt=0;}
   }catch(Exception ex){s.error="Обновление не завершено";synchronized(Repo.class){if(generation==prefs(c).getLong("placeGeneration",0)){memory=s;revision++;}}}
   finally{busy.set(false);
    // Weather, schedules and other slow extras never hold back the next status check.
    new Handler(Looper.getMainLooper()).post(()->{SkyWidget.render(c);StatusTile.update(c);});
    if(extraBusy.compareAndSet(false,true))EXTRA.execute(()->{try{national(c,place);extras(c,place);}catch(Exception ignored){}finally{try{power(c);}catch(Exception ignored){}extraBusy.set(false);revision++;new Handler(Looper.getMainLooper()).post(()->{SkyWidget.render(c);if(done!=null)done.run();});}});
    else if(done!=null)new Handler(Looper.getMainLooper()).post(done);}
  });
 }
 private static final ExecutorService EXTRA=Executors.newSingleThreadExecutor();static final java.util.concurrent.atomic.AtomicBoolean extraBusy=new java.util.concurrent.atomic.AtomicBoolean();
 static boolean loading(){return busy.get()||extraBusy.get();}
 /** Kyiv uses the city API for its own status; the national picture comes from the map, only while it can be seen. */
 private static void national(Context c,Place place){
  if(place.kyiv()&&(uiVisible||Widgets.mapShown(c))&&System.currentTimeMillis()-overview.checked>=60_000&&System.currentTimeMillis()-overview.attempted>=60_000){overview.attempted=System.currentTimeMillis();try{overview(http(MAP),System.currentTimeMillis());}catch(Exception ignored){}}
 }
 /** How far the phone's clock is from the real time; 0 while it is right. */
 static volatile long skew;
 /** The time to judge a response by. A wrong phone clock must not silence alerts, but one odd server date proves nothing: a second host has to agree. */
 static long trusted(Response r,String host,long now){
  if(r.date==0||Engine.fresh(r.date,now,Engine.STATUS_TTL)){skew=0;return now;}
  if(skew!=0&&Engine.fresh(r.date,now+skew,Engine.STATUS_TTL))return now+skew;
  try{Response other=httpFast(host.equals(MAP)?API:MAP);if(other.date!=0&&Math.abs(other.date-r.date)<60_000L){skew=r.date-now;return r.date;}}catch(Exception ignored){}
  return now;
 }
 /** Side effects of a published snapshot: notification on a real 0↔1 change and the local alert history. */
 static void observe(Context c,Snapshot s){
  try{StatusNotifications.observe(c,s);}catch(Exception ignored){}
  try{StatusNotifications.ongoing(c,s);}catch(Exception ignored){}
  if(!s.valid())return;
  try{String key="history:"+s.placeKey;android.content.SharedPreferences p=prefs(c);p.edit().putString(key,AlertHistory.record(p.getString(key,""),s.state,s.checked)).apply();}catch(Exception ignored){}
 }
 /** Outage schedule of the place's supplier; sources refresh every 5–7 minutes, so we never ask more often. */
 static void power(Context c){
  Power.Feed f=PowerInfo.feed(c);if(f==null)return;android.content.SharedPreferences p=prefs(c);String group=PowerInfo.choice(c);long now=System.currentTimeMillis();
  if(group.equals("-")||(group.isEmpty()&&(!uiVisible||!PowerInfo.body(c).isEmpty())))return; // without a group only the list of groups is needed
  if(now-p.getLong("powerAttempt",0)<5*60_000L)return;p.edit().putLong("powerAttempt",now).apply();
  for(String url:new String[]{f.url,f.mirror}){if(url==null)continue;
   try{Response r=http(url);if(Power.groups(r.body).isEmpty())throw new IOException("No groups");if(!group.isEmpty())Power.parse(r.body,group);if(PowerInfo.feed(c)!=f)return;
    p.edit().putString("powerBody",r.body).putString("powerBodyFeed",f.id).putLong("powerFetched",now).remove("powerError").apply();PowerInfo.schedule(c);return;}
   catch(Exception ignored){}}
  p.edit().putBoolean("powerError",true).apply();
 }
 /** Extra official/useful data, fetched only while it can be seen (app open or a widget that shows it). */
 public static volatile List<Source> utility=new ArrayList<>();private static volatile String utilityKey="";
 public static volatile Source heat,metro,transit,airforce,energy,rail;
 static final String API_HISTORY="https://kyiv.digital/open-api/air-alert/history";
 static void extras(Context c,Place place){
  android.content.SharedPreferences p=prefs(c);long now=System.currentTimeMillis();boolean shown=uiVisible||Widgets.weatherShown(c);
  if(place.kyiv()&&uiVisible&&(now-p.getLong("kyivHistoryAt",0)>=30*60_000L||(get(c).valid()&&get(c).state!=p.getInt("kyivHistoryState",-1)&&now-p.getLong("kyivHistoryAt",0)>=60_000L))){int live=get(c).valid()?get(c).state:-1;p.edit().putLong("kyivHistoryAt",now).apply();
   try{Response r=http(API_HISTORY);p.edit().putString("kyivHistory",AlertHistory.fromKyiv(r.body,now)).putInt("kyivHistoryState",live).apply();}catch(Exception ignored){}}
  if(shown&&(now-p.getLong("weatherAt",0)>=30*60_000L||!place.key.equals(p.getString("weatherKey","")))){double[] ll=center(place);
   if(ll!=null){p.edit().putLong("weatherAt",now).apply();try{Response r=http(Weather.url(ll[0],ll[1]));Weather.parse(r.body);p.edit().putString("weatherBody",r.body).putLong("weatherFetched",now).putString("weatherKey",place.key).apply();}catch(Exception ignored){}}}
  if(place.kyiv()&&uiVisible&&(heat==null||metro==null||now-p.getLong("heatAt",0)>=5*60_000L)){p.edit().putLong("heatAt",now).apply();heat=fetchSource(Home.HEAT,heat);metro=fetchSource(City.METRO,metro);transit=fetchSource(City.TRANSIT,transit);}
  if(uiVisible&&(airforce==null||now-p.getLong("afAt",0)>=2*60_000L)){p.edit().putLong("afAt",now).apply();airforce=fetchSource(City.AIRFORCE,airforce);}
  if(uiVisible&&(energy==null||now-p.getLong("energyAt",0)>=10*60_000L)){p.edit().putLong("energyAt",now).apply();energy=fetchSource(City.ENERGY,energy);
   if(!p.getString("railRoute","").trim().isEmpty())rail=fetchSource(City.RAIL,rail);}
  if(!place.kyiv()&&uiVisible&&(now-p.getLong("utilityAt",0)>=5*60_000L||!place.key.equals(utilityKey))){p.edit().putLong("utilityAt",now).apply();List<Source> old=place.key.equals(utilityKey)?utility:new ArrayList<>(),fresh=new ArrayList<>();
   for(String ch:City.utilities(place.stateId,place.names)){Source prior=null;for(Source x:old)if(x.name.equals(ch))prior=x;fresh.add(fetchSource(ch,prior));}utility=fresh;utilityKey=place.key;}
  if(uiVisible&&hasSpots(place)&&now-p.getLong(spotsKey("spotsAt",place),0)>=(spotsFetched(c)==0?10*60_000L:7L*24*3600_000L)){p.edit().putLong(spotsKey("spotsAt",place),now).apply();spots(c);}
  if((uiVisible||Widgets.homeShown(c))&&now-p.getLong("ratesAt",0)>=60*60_000L){p.edit().putLong("ratesAt",now).apply();
   try{Response r=http(City.NBU);City.nbu(r.body,null);p.edit().putString("ratesBody",r.body).putLong("ratesFetched",now).apply();}catch(Exception ignored){}
   try{Response r=http(City.MONO);City.mono(r.body,new HashMap<>());p.edit().putString("monoBody",r.body).putLong("monoFetched",now).apply();}catch(Exception ignored){}}
  if(shown&&(now-p.getLong("airAt",0)>=60*60_000L||!place.key.equals(p.getString("airKey","")))){double[] ll=center(place);
   if(ll!=null){p.edit().putLong("airAt",now).apply();try{Response r=http(City.airUrl(ll[0],ll[1]));City.air(r.body);p.edit().putString("airBody",r.body).putLong("airFetched",now).putString("airKey",place.key).apply();}catch(Exception ignored){}}}
 }
 /** Kyiv uses the city's GIS, other oblasts the DSNS register; each oblast is stored separately. */
 public static boolean hasSpots(Place p){return p.kyiv()||Spots.dsns(p.stateId)>0;}
 /** When the last failed download started; 0 while none has failed. */
 static long spotsError(Context c){return prefs(c).getLong(spotsKey("spotsError",Place.current(c)),0);}
 static void spotsRetry(Context c){prefs(c).edit().remove(spotsKey("spotsAt",Place.current(c))).apply();}
 static String spotsKey(String name,Place p){return p.kyiv()?name:name+":"+p.stateId;}
 static java.io.File spotsFile(Context c,Place p){return new java.io.File(c.getFilesDir(),p.kyiv()?"kyiv_spots.tsv":"spots_"+p.stateId+".tsv");}
 public static long spotsFetched(Context c){return prefs(c).getLong(spotsKey("spotsFetched",Place.current(c)),0);}
 public static int spotsCount(Context c){return prefs(c).getInt(spotsKey("spotsCount",Place.current(c)),0);}
 /** Downloads the shelters (for Kyiv also invincibility points and water pumps) and keeps them on the phone for offline search. */
 static boolean spots(Context c){
  Place place=Place.current(c);if(!hasSpots(place))return false;
  try{List<Spots.Spot> all=new ArrayList<>();prefs(c).edit().putLong(spotsKey("spotsError",place),System.currentTimeMillis()).apply();
   if(place.kyiv()){for(int k:new int[]{Spots.SHELTER,Spots.POINT,Spots.PUMP})all.addAll(Spots.parse(http(Spots.url(k)).body,k));if(all.size()<100)return false;}
   else{int r=Spots.dsns(place.stateId);all=Spots.without(Spots.parseDsns(http(Spots.DSNS_LIST,Spots.dsnsQuery(r,false)).body),Spots.parseDsns(http(Spots.DSNS_LIST,Spots.dsnsQuery(r,true)).body));if(all.isEmpty())return false;}
   java.io.File f=spotsFile(c,place);java.io.File tmp=new java.io.File(c.getFilesDir(),f.getName()+".tmp");
   try(java.io.Writer w=new java.io.OutputStreamWriter(new java.io.FileOutputStream(tmp),StandardCharsets.UTF_8)){w.write(Spots.pack(all));}
   if(!tmp.renameTo(f)){f.delete();tmp.renameTo(f);}prefs(c).edit().putLong(spotsKey("spotsFetched",place),System.currentTimeMillis()).putInt(spotsKey("spotsCount",place),all.size()).remove(spotsKey("spotsError",place)).apply();return true;
  }catch(Exception e){return false;}
 }
 private static volatile Object[] spotsMemory;
 public static List<Spots.Spot> spotsLocal(Context c){
  java.io.File f=spotsFile(c,Place.current(c));String key=f.getName()+":"+f.lastModified()+":"+f.length();Object[] m=spotsMemory;
  if(m!=null&&m[0].equals(key)){@SuppressWarnings("unchecked") List<Spots.Spot> hit=(List<Spots.Spot>)m[1];return new ArrayList<>(hit);}
  List<Spots.Spot> l=spotsRead(f);spotsMemory=new Object[]{key,l};return new ArrayList<>(l);
 }
 private static List<Spots.Spot> spotsRead(java.io.File f){
  try{if(!f.exists())return new ArrayList<>();byte[] b=new byte[(int)f.length()];try(java.io.InputStream in=new java.io.FileInputStream(f)){int o=0,n;while(o<b.length&&(n=in.read(b,o,b.length-o))>0)o+=n;}return Spots.unpack(new String(b,StandardCharsets.UTF_8));}catch(Exception e){return new ArrayList<>();}
 }
 /** Cached DSNS record: {record}, {null} if people cannot go there, or null if not read yet. Kept for 30 days, refreshed when online. */
 static Spots.Spot[] spotCached(Context c,int id){
  String v=c.getSharedPreferences("spots",0).getString("d"+id,null);if(v==null)return null;int i=v.indexOf('|');
  try{if(System.currentTimeMillis()-Long.parseLong(v.substring(0,i))>30L*24*3600_000L)return null;if(i==v.length()-1)return new Spots.Spot[]{null};List<Spots.Spot> l=Spots.unpack(v.substring(i+1));return l.isEmpty()?null:new Spots.Spot[]{l.get(0)};}catch(Exception e){return null;}
 }
 static Spots.Spot[] spotDetail(Context c,int id)throws Exception{
  Spots.Spot[] hit=spotCached(c,id);if(hit!=null)return hit;Spots.Spot x=Spots.dsnsRecord(http(Spots.DSNS_ONE+id).body);
  c.getSharedPreferences("spots",0).edit().putString("d"+id,System.currentTimeMillis()+"|"+(x==null?"":Spots.pack(Arrays.asList(x)))).apply();return new Spots.Spot[]{x};
 }
 private static final java.util.concurrent.atomic.AtomicBoolean details=new java.util.concurrent.atomic.AtomicBoolean();private static volatile long detailsFailed;
 public static boolean detailsBusy(){return details.get();}
 /** Reads the records of the nearest shelters one after another, then redraws. After a failure waits a minute. */
 static void spotDetails(Context context,List<Spots.Spot> list,Runnable done){
  Context c=context.getApplicationContext();List<Integer> ids=new ArrayList<>();for(Spots.Spot x:list)if(x.id>0&&spotCached(c,x.id)==null)ids.add(x.id);
  if(ids.isEmpty()||System.currentTimeMillis()-detailsFailed<60_000L||!details.compareAndSet(false,true))return;
  new Thread(()->{try{for(int id:ids)spotDetail(c,id);}catch(Exception e){detailsFailed=System.currentTimeMillis();}finally{details.set(false);}new Handler(Looper.getMainLooper()).post(done);}).start();
 }
 /** Fresh data for the morning digest, fetched in the background regardless of the screen. */
 static void digestFetch(Context c){
  Place place=Place.current(c);android.content.SharedPreferences p=prefs(c);long now=System.currentTimeMillis();
  try{powerNow(c);power(c);}catch(Exception ignored){}
  double[] ll=center(place);if(ll!=null)try{Response r=http(Weather.url(ll[0],ll[1]));Weather.parse(r.body);p.edit().putString("weatherBody",r.body).putLong("weatherFetched",now).putString("weatherKey",place.key).apply();}catch(Exception ignored){}
  try{Response r=http(City.NBU);City.nbu(r.body,null);p.edit().putString("ratesBody",r.body).putLong("ratesFetched",now).apply();}catch(Exception ignored){}
  if(place.kyiv())try{Response r=http(API_HISTORY);p.edit().putString("kyivHistory",AlertHistory.fromKyiv(r.body,now)).putLong("kyivHistoryAt",now).apply();}catch(Exception ignored){}
  if(place.kyiv())try{metro=fetchSource(City.METRO,metro);}catch(Exception ignored){}
 }
 /** Centre of the selected territory (from the bundled boundaries), never the phone's own position. */
 static double[] center(Place p){if(p.kyiv())return new double[]{50.45,30.52};if(p.ids.isEmpty())return null;return AlertMap.center(p.ids.get(p.ids.size()-1));}
 public static String kyivHistory(Context c){String j=prefs(c).getString("kyivHistory","");return !j.isEmpty()&&System.currentTimeMillis()-AlertHistory.seen(j)<3*3600_000L?j:"";}
 public static void powerNow(Context c){prefs(c).edit().remove("powerAttempt").apply();}
 public static String history(Context c){return prefs(c).getString("history:"+Place.current(c).key,"");}
}




