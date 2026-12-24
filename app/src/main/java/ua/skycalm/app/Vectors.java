package ua.skycalm.app;
import java.util.*;
import java.util.regex.*;

/**
 * Deterministic extraction of reported flight directions ("vectors") from monitoring Telegram posts.
 * Never invents data: every entry carries a short quote from the source post, and never changes official status.
 */
public final class Vectors {
 public static final long MAX_AGE_MS = 15 * 60_000L;
 public static final int MAX_ITEMS = 3;

 public static final class Item {
  public final String target, from, to, source, quote;
  public final long time;
  /** Compass heading degrees (0 = north, 90 = east, 180 = south, 270 = west) or -1 if no compass origin was stated. */
  public final int bearing;
  /** True when explicitly matched near the user's chosen place/district (never changes official status). */
  public final boolean near;
  /** True when the post states where the target is heading ("курсом на південь"); false when the heading is only derived from where it came from. */
  public final boolean course;
  Item(String target, String from, String to, String source, String quote, long time, int bearing){
   this(target,from,to,source,quote,time,bearing,false);
  }
  Item(String target, String from, String to, String source, String quote, long time, int bearing, boolean near){
   this(target,from,to,source,quote,time,bearing,near,false);
  }
  Item(String target, String from, String to, String source, String quote, long time, int bearing, boolean near, boolean course){
   this.course=course;this.target=target;this.from=from;this.to=to;this.source=source;this.quote=quote;this.time=time;this.bearing=bearing;this.near=near;
  }
 }

 static final Pattern NEGATION = Pattern.compile("(?iu)(відбій|отбой|чисто|не фіксуєт|не фиксирует|не спостерігаєт|не наблюдается|відсутні|отсутствуют|локаційно втрач|локационно потер|знищен|сбит|збит)");
 private static final Pattern DRONE = Pattern.compile("(?iu)(бпла|шахед|shahed|мопед|дрон|ударн\\p{L}*\\s+бпла|герань)");
 private static final Pattern BALLISTIC = Pattern.compile("(?iu)(балісти|баллисти|іскандер|искандер|кинджал|кинжал)");
 private static final Pattern KAB = Pattern.compile("(?iu)(\\bкаб\\b|\\bкабів\\b|\\bкаби\\b|авіабомб|авиабомб)");
 private static final Pattern MISSILE = Pattern.compile("(?iu)(ракет|крилат|крылат|калібр|калибр|х-101|х-55|х-22|х-59)");
 private static final Pattern DEST = Pattern.compile("(?iu)(?:курсом на|курс на|в напрямку|у напрямку|напрямок\\s*[—–:-]|в направлении|прямує на|прямують на|летить на|летять на|летит на|летят на|рухаєт\\p{L}*\\s+на|рухают\\p{L}*\\s+на|йде на|идет на)\\s+([\\p{Lu}\\p{Ll}][\\p{L}'’\\-]+(?:[\\s\\-][\\p{Lu}\\p{Ll}][\\p{L}'’\\-]+)?)");
 // Compass words. "з півночі" says where a target came from, "на північ" / "курсом на північ" / "у бік півночі" where it is going, "на півночі" only where it is.
 private static final String DIR_PREFIX = "(?:(?:північн\\p{L}*|південн\\p{L}*|північно|південно|северо|юго)[\\s\\-]*)?";
 private static final String DIR = DIR_PREFIX+"(?:північ|півночі|південь|півдня|півдню|схід|сходу|захід|заходу|север|севера|северу|юг|юга|югу|восток|востока|востоку|запад|запада|западу)(?!\\p{L})";
 private static final String DIR_TO = DIR_PREFIX+"(?:північ|південь|схід|захід|север|юг|восток|запад)(?!\\p{L})";
 private static final String DIR_ADJ = "(?:(?:північно|південно|северо|юго)[\\s\\-]*)?(?:північн|південн|східн|західн|северн|южн|восточн|западн)\\p{L}*\\s+(?:напрям|направ|курс)\\p{L}*";
 // "на північ від Києва" and "на північ області" name a place, not a course.
 private static final String NOT_PLACE = "(?!\\s+(?:від|от|області|области|міста|города|району|района|столиц\\p{L}*|країни|страны)(?!\\p{L}))(?!\\s+(?-i:\\p{Lu}))";
 private static final Pattern ORIGIN = Pattern.compile("(?iu)(?<!\\p{L})(?:зі|із|з|со|с|від|от)\\s+(?:боку\\s+|сторони\\s+|стороны\\s+)?("+DIR_ADJ+"|"+DIR+")");
 private static final Pattern COURSE = Pattern.compile("(?iu)(?<!\\p{L})(?:(?:курс\\p{L}*|напрям\\p{L}*|направлен\\p{L}*|бік|сторону)\\s*(?:на\\s+|к\\s+|[—–:\\-]\\s*)?("+DIR+")|на\\s+("+DIR_TO+")|к\\s+("+DIR+")|("+DIR_ADJ+"))"+NOT_PLACE);
 private static final Pattern ONLY_DIR = Pattern.compile("(?iu)\\s*(?:"+DIR+"|"+DIR_ADJ+")\\s*");
 private static final Pattern SENTENCE = Pattern.compile("\\n+|;|(?<=[!?])\\s+|(?<=[\\p{L}\\p{Nd}]{4}\\.)\\s+");

 /** Direction of travel stated in one sentence. */
 static final class Heading { final int degrees; final boolean course; Heading(int d,boolean c){degrees=d;course=c;} }

 /** The heading a sentence states, or null when it states none or several different ones. */
 static Heading heading(String s){
  Matcher o=ORIGIN.matcher(s);int from=-1;boolean many=false;StringBuilder rest=new StringBuilder();int last=0;
  while(o.find()){int d=degrees(o.group(1));if(from>=0&&from!=d)many=true;from=d;rest.append(s,last,o.start()).append(" | ");last=o.end();}
  rest.append(s.substring(last));
  Matcher m=COURSE.matcher(rest);int to=-1;
  while(m.find()){String w=null;for(int i=1;i<=4&&w==null;i++)w=m.group(i);int d=degrees(w);if(to>=0&&to!=d)return null;to=d;}
  if(to>=0)return new Heading(to,true);
  return from<0||many?null:new Heading((from+180)%360,false);
 }
 static boolean isDirection(String s){return ONLY_DIR.matcher(s).matches();}
 private static int degrees(String w){
  String x=w.toLowerCase(Locale.ROOT);
  boolean n=x.contains("північ")||x.contains("півноч")||x.contains("север"),s=x.contains("півд")||x.contains("юг")||x.contains("юж");
  boolean e=x.contains("схід")||x.contains("сход")||x.contains("восто"),we=x.contains("захід")||x.contains("заход")||x.contains("запад");
  return n?e?45:we?315:0:s?e?135:we?225:180:e?90:270;
 }
 static List<String> sentences(String text){
  List<String> out=new ArrayList<>();for(String x:SENTENCE.split(text)){String t=x.replaceAll("\\s+"," ").trim();if(!t.isEmpty())out.add(t);}return out;
 }

 private static final Set<String> STOP_DEST = new HashSet<>(Arrays.asList(
  "даний","данный","момент","разі","зараз","сейчас","час","время","напрямку","направлении","курсі","курсе","території","территории","міста","города","області","области","північ","південь","схід","захід","север","юг","восток","запад"
 ));

 public static List<Item> parse(List<Engine.Post> posts, long now, long maxAgeMs){
  if(posts==null||posts.isEmpty()) return Collections.emptyList();
  List<Engine.Post> sorted=new ArrayList<>(posts);
  sorted.sort((a,b)->Long.compare(b.time,a.time));
  Map<String,Item> byKey=new LinkedHashMap<>();
  for(Engine.Post p:sorted){
   if(p==null||p.text==null||p.text.trim().isEmpty()) continue;
   if(p.time<=0||now-p.time>maxAgeMs||p.time>now+120_000L) continue;
   String raw=p.text.replaceAll("\\s+"," ").trim();
   if(NEGATION.matcher(raw).find()) continue;
   String whole=targetOf(raw);
   // Each sentence is read on its own, so a direction said about one target is never given to another.
   for(String line:sentences(p.text)){
    String target=targetOf(line),to=destinationOf(line);
    if(target.isEmpty()) target=whole;
    Heading h=heading(line);
    if(to.isEmpty()&&(target.isEmpty()||h==null)) continue;
    int bearing=h==null?-1:h.degrees;
    String key=target+"|"+to.toLowerCase(Locale.ROOT)+"|"+bearing;
    if(byKey.containsKey(key)) continue;
    byKey.put(key,new Item(target,"",to,p.source==null?"":p.source,quote(line),p.time,bearing,false,h!=null&&h.course));
    if(byKey.size()>=MAX_ITEMS) break;
   }
   if(byKey.size()>=MAX_ITEMS) break;
  }
  return new ArrayList<>(byKey.values());
 }

 static String targetOf(String s){
  if(BALLISTIC.matcher(s).find()) return "ballistic";
  if(KAB.matcher(s).find()) return "kab";
  if(DRONE.matcher(s).find()) return "drone";
  if(MISSILE.matcher(s).find()) return "missile";
  return "";
 }

 private static String destinationOf(String s){
  Matcher m=DEST.matcher(s);
  while(m.find()){
   String cand=m.group(1).replaceAll("[,.;:!?()]+$","").trim();
   if(isDirection(cand)) continue;
   // Drop trailing generic words like "області"/"напрямку" when two words were matched.
   String[] parts=cand.split("\\s+");
   if(parts.length==2&&STOP_DEST.contains(parts[1].toLowerCase(Locale.ROOT))) cand=parts[0];
   if(cand.length()<3||STOP_DEST.contains(cand.toLowerCase(Locale.ROOT))) continue;
   return cand;
  }
  return "";
 }

 private static String quote(String s){
  if(s.length()<=110) return s;
  return s.substring(0,107).trim()+"…";
 }
}
