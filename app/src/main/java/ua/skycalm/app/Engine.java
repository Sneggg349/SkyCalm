package ua.skycalm.app;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.jsoup.Jsoup;
import org.jsoup.nodes.*;
public final class Engine {
 public static final long RECENT=15*60_000L, STATUS_TTL=120_000L;
 /** Lines of a post that only advertise the channel. */
 static final String PROMO=".*(підпис(атис|уйт)|подпис(ать|ыв)|надіслати новин|прислать новост|наш канал|youtube|instagram|insta\\b|tiktok|t\\.me/).*";
 public static final String[] DEFAULT_CHANNELS={"AerisRimor","kyiv_nebo","SK_DM_SK"};
 public static final class Post {
  public String source,id,text,url; public long time;
  public Post(String source,String id,String text,long time){this.source=source;this.id=id;this.text=text;this.time=time;url="https://t.me/"+source+"/"+id;}
 }
 public static List<Post> parse(String channel,String html){
  List<Post> posts=new ArrayList<>();
  for(Element node:Jsoup.parse(html).select(".tgme_widget_message[data-post]")){
   Element body=node.selectFirst(".tgme_widget_message_text"), time=node.selectFirst(".tgme_widget_message_date time[datetime]");
   if(body==null||time==null)continue;
   String[] parts=node.attr("data-post").split("/");
   if(parts.length!=2||!parts[0].equalsIgnoreCase(channel)||!parts[1].matches("[0-9]+"))continue;
   try{String text=body.wholeText().trim();if(!text.isEmpty())posts.add(new Post(channel,parts[1],text,OffsetDateTime.parse(time.attr("datetime")).toInstant().toEpochMilli()));}catch(Exception ignored){}
  }
  posts.sort((a,b)->Long.compare(b.time,a.time));return posts;
 }
 public static String channel(String input){
  String s=input.trim().replaceFirst("(?i)^https?://(?:www\\.)?t\\.me/(?:s/)?","").replaceFirst("^@","").replaceFirst("/$","");
  if(!s.matches("[A-Za-z][A-Za-z0-9_]{3,31}"))throw new IllegalArgumentException("Нужна ссылка на публичный канал, например t.me/AerisRimor");
  return s;
 }
 public static boolean fresh(long time,long now,long ttl){return time>0&&now-time>=-30_000&&now-time<=ttl;}
 public static String clock(long time){return time<=0?"ещё не проверяли":Instant.ofEpochMilli(time).atZone(ZoneId.of("Europe/Kyiv")).format(DateTimeFormatter.ofPattern("dd.MM HH:mm:ss"));}
 public static String age(long time,long now){
  long s=(now-time)/1000;if(s< -30)return "время в будущем — проверьте часы";if(s<60)return Math.max(0,s)+" сек. назад";if(s<3600)return s/60+" мин. назад";if(s<86400)return s/3600+" ч. назад";return s/86400+" дн. назад";
 }
 static String norm(String text){return text.toLowerCase(Locale.ROOT).replaceAll("https?://\\S+"," ").replaceAll("[^\\p{L}\\p{N}]+"," ").trim();}
 static boolean has(String text,String... stems){for(String s:stems)if(text.contains(s))return true;return false;}
 public static boolean local(Post p){return has(norm(p.text),"святошин","академміст","академгород","борщаг","білич","белич","нивки","житомирськ","житомирск","коцюбин","чайки");}
 static String places(String text){
  StringBuilder r=new StringBuilder();for(String p:new String[]{"святошин","нивки","борщаг","буч","ірпін","ирпен","гостом","київ","киев","оболон","троєщ","троещ","бровар","вишгород","вышгород","позняк","осокорк","академ","білич","белич","чайки"})if(text.contains(p))r.append(p).append('|');return r.toString();
 }
 static int polarity(String text){return has(text,"відбій","отбой","чисто","не фіксу","не фикс","немає","нет ","зник")?1:0;}
 public static boolean similar(Post a,Post b){
  if(a.source.equalsIgnoreCase(b.source)||Math.abs(a.time-b.time)>180_000)return false;
  String x=norm(a.text),y=norm(b.text);if(x.equals(y))return x.length()>=12;
  if(polarity(x)!=polarity(y)||!places(x).equals(places(y)))return false;
  Set<String> xs=new HashSet<>(Arrays.asList(x.split(" "))),ys=new HashSet<>(Arrays.asList(y.split(" ")));
  if(xs.size()<6||ys.size()<6)return false;Set<String> union=new HashSet<>(xs);union.addAll(ys);xs.retainAll(ys);return (double)xs.size()/union.size()>=0.85;
 }
 public static List<List<Post>> group(List<Post> source){
  List<Post> sorted=new ArrayList<>(source);sorted.sort((a,b)->Long.compare(b.time,a.time));List<List<Post>> groups=new ArrayList<>();
  for(Post p:sorted){List<Post> found=null;for(List<Post> g:groups){boolean all=true;for(Post m:g)if(!similar(p,m)){all=false;break;}if(all){found=g;break;}}
   if(found==null){found=new ArrayList<>();groups.add(found);}found.add(p);
  }return groups;
 }
}
