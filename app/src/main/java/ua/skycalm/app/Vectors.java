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
  Item(String target, String from, String to, String source, String quote, long time, int bearing){
   this(target,from,to,source,quote,time,bearing,false);
  }
  Item(String target, String from, String to, String source, String quote, long time, int bearing, boolean near){
   this.target=target;this.from=from;this.to=to;this.source=source;this.quote=quote;this.time=time;this.bearing=bearing;this.near=near;
  }
 }

 private static final Pattern NEGATION = Pattern.compile("(?iu)(відбій|отбой|чисто|не фіксуєт|не фиксирует|не спостерігаєт|не наблюдается|відсутні|отсутствуют|локаційно втрач|локационно потер|знищен|сбит|збит)");
 private static final Pattern DRONE = Pattern.compile("(?iu)(бпла|шахед|shahed|мопед|дрон|ударн\\p{L}*\\s+бпла|герань)");
 private static final Pattern BALLISTIC = Pattern.compile("(?iu)(балісти|баллисти|іскандер|искандер|кинджал|кинжал)");
 private static final Pattern KAB = Pattern.compile("(?iu)(\\bкаб\\b|\\bкабів\\b|\\bкаби\\b|авіабомб|авиабомб)");
 private static final Pattern MISSILE = Pattern.compile("(?iu)(ракет|крилат|крылат|калібр|калибр|х-101|х-55|х-22|х-59)");
 private static final Pattern DEST = Pattern.compile("(?iu)(?:курсом на|курс на|в напрямку|у напрямку|напрямок\\s*[—–:-]|в направлении|прямує на|прямують на|летить на|летять на|летит на|летят на|рухаєт\\p{L}*\\s+на|рухают\\p{L}*\\s+на|йде на|идет на)\\s+([\\p{Lu}\\p{Ll}][\\p{L}'’\\-]+(?:[\\s\\-][\\p{Lu}\\p{Ll}][\\p{L}'’\\-]+)?)");
 private static final String[][] ORIGINS = {
  {"північн\\p{L}*\\s+сход|северо-?восток", "225"},
  {"північн\\p{L}*\\s+заход|северо-?запад", "135"},
  {"південн\\p{L}*\\s+сход|юго-?восток", "315"},
  {"південн\\p{L}*\\s+заход|юго-?запад", "45"},
  {"(?:зі|с|із)\\s+сходу|с\\s+востока", "270"},
  {"(?:з|із|с)\\s+заходу|с\\s+запада", "90"},
  {"(?:з|із|с)\\s+півночі|с\\s+севера", "180"},
  {"(?:з|із|с)\\s+півдня|с\\s+юга", "0"},
 };
 private static final Pattern[] ORIGIN_PATTERNS = new Pattern[ORIGINS.length];
 static {
  for(int i=0;i<ORIGINS.length;i++) ORIGIN_PATTERNS[i]=Pattern.compile("(?iu)(?:"+ORIGINS[i][0]+")");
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
   String target=targetOf(raw);
   String to=destinationOf(raw);
   int bearing=originBearing(raw);
   if(to.isEmpty()&&(target.isEmpty()||bearing<0)) continue;
   if(to.isEmpty()&&bearing<0) continue;
   String key=target+"|"+to.toLowerCase(Locale.ROOT)+"|"+bearing;
   if(byKey.containsKey(key)) continue;
   byKey.put(key,new Item(target,"",to,p.source==null?"":p.source,quote(raw),p.time,bearing));
   if(byKey.size()>=MAX_ITEMS) break;
  }
  return new ArrayList<>(byKey.values());
 }

 private static String targetOf(String s){
  if(BALLISTIC.matcher(s).find()) return "ballistic";
  if(KAB.matcher(s).find()) return "kab";
  if(DRONE.matcher(s).find()) return "drone";
  if(MISSILE.matcher(s).find()) return "missile";
  return "";
 }

 private static int originBearing(String s){
  for(int i=0;i<ORIGIN_PATTERNS.length;i++) if(ORIGIN_PATTERNS[i].matcher(s).find()) return Integer.parseInt(ORIGINS[i][1]);
  return -1;
 }

 private static String destinationOf(String s){
  Matcher m=DEST.matcher(s);
  while(m.find()){
   String cand=m.group(1).replaceAll("[,.;:!?()]+$","").trim();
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
