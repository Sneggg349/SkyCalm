package ua.skycalm.app;
import java.util.*;

/**
 * Resolves unofficial flight vector items (from local regex or verified Gemini output) into
 * approximate (lat, lon) markers and trajectory arrows for AlertMap.
 * Never invents locations: only resolves known Ukrainian cities/oblasts present in the text.
 */
public final class MapVectors {
 public static final class Mark {
  public final String target, label, source, to, quote;
  public final double fromLat, fromLon, toLat, toLon;
  public final boolean hasOrigin, near;
  public final long time;
  /** Stated course in degrees when the post names no destination, otherwise -1. */
  public final int course;
  Mark(String target,String label,String source,String to,String quote,double fromLat,double fromLon,double toLat,double toLon,boolean hasOrigin,boolean near,long time,int course){
   this.course=course;
   this.target=target;this.label=label;this.source=source;this.to=to==null?"":to;this.quote=quote==null?"":quote;
   this.fromLat=fromLat;this.fromLon=fromLon;this.toLat=toLat;this.toLon=toLon;
   this.hasOrigin=hasOrigin;this.near=near;this.time=time;
  }
 }

 // Stem -> {lat, lon} for major Ukrainian cities, suburbs and oblast nicknames.
 private static final Object[][] PLACES = {
  {"київ",50.45,30.52},{"киев",50.45,30.52},{"києв",50.45,30.52},
  {"бровар",50.51,30.79},{"вишгород",50.58,30.49},{"вышгород",50.58,30.49},
  {"ірпін",50.52,30.25},{"ирпен",50.52,30.25},{"буча",50.54,30.22},{"буч",50.54,30.22},
  {"бориспіль",50.35,30.96},{"бориспол",50.35,30.96},{"васильк",50.18,30.32},{"фастів",50.08,29.92},{"біла церкв",49.80,30.11},
  {"харків",49.99,36.23},{"харьков",49.99,36.23},{"харков",49.99,36.23},
  {"одес",46.48,30.72},{"чорноморськ",46.30,30.66},{"ізмаїл",45.35,28.84},{"заток",46.07,30.46},
  {"дніпр",48.46,35.05},{"днепр",48.46,35.05},{"кривий ріг",47.91,33.39},{"кривбас",47.91,33.39},{"павлоград",48.53,35.87},{"кам'янськ",48.52,34.60},
  {"запоріж",47.84,35.14},{"запорож",47.84,35.14},
  {"миколаїв",46.97,32.00},{"николаев",46.97,32.00},{"очак",46.62,31.55},
  {"херсон",46.64,32.62},
  {"сум",50.91,34.80},{"конотоп",51.24,33.20},{"шостк",51.86,33.47},
  {"черніг",51.49,31.29},{"черниг",51.49,31.29},{"ніжин",51.05,31.89},{"прилук",50.59,32.39},
  {"полтав",49.59,34.55},{"кременчук",49.07,33.41},{"миргород",49.97,33.61},
  {"черкас",49.44,32.06},{"уман",48.75,30.22},{"сміл",49.22,31.88},
  {"кропивниц",48.51,32.26},{"кіровоград",48.51,32.26},{"кировоград",48.51,32.26},{"олександрі",48.67,33.12},
  {"вінниц",49.23,28.47},{"винниц",49.23,28.47},
  {"житомир",50.25,28.66},{"бердич",49.89,28.60},{"коростен",50.95,28.65},
  {"хмельниц",49.42,26.98},{"старокостянтин",49.76,27.22},{"старкон",49.76,27.22},
  {"рівн",50.62,26.25},{"ровн",50.62,26.25},
  {"луцьк",50.75,25.32},{"луцк",50.75,25.32},{"волин",50.75,25.32},{"ковель",51.21,24.71},
  {"львів",49.84,24.03},{"львов",49.84,24.03},{"стрий",49.26,23.85},
  {"терноп",49.55,25.59},
  {"івано-франк",48.92,24.71},{"ивано-франк",48.92,24.71},{"франківськ",48.92,24.71},{"коломи",48.53,25.04},
  {"чернівц",48.29,25.94},{"черновц",48.29,25.94},{"буковин",48.29,25.94},
  {"ужгород",48.62,22.29},{"мукачев",48.44,22.72},{"закарпат",48.62,22.29},
  {"донец",48.02,37.80},{"краматор",48.74,37.58},{"слов'янськ",48.85,37.60},{"покровськ",48.28,37.18},
  {"луган",48.57,39.31},
 };

 public static List<Mark> resolve(List<Vectors.Item> items){
  if(items==null||items.isEmpty())return Collections.emptyList();
  List<Mark> out=new ArrayList<>();
  for(Vectors.Item it:items){
   double[] from,to;boolean arrow=true;
   if(it.to.isEmpty()&&it.course&&it.bearing>=0){
    // "БпЛА на Сумщині курсом на південь": the named place is where it is now, the arrow leaves it.
    from=position(it.quote);if(from==null)continue;
    to=shift(from,it.bearing,.75);
   }else{
    to=findPlace(it.to);if(to==null)to=destination(it.quote);if(to==null)continue;
    from=origin(it.quote,to,it.to);
    if(from==null&&it.bearing>=0)from=shift(to,it.bearing,-1.15);
    if(from==null){from=to;arrow=false;}
   }
   out.add(new Mark(it.target,shortLabel(it.target),it.source,it.to,it.quote,from[0],from[1],to[0],to[1],arrow,it.near,it.time,it.to.isEmpty()&&it.course?it.bearing:-1));
  }
  return out;
 }
 /** Moves a point along a compass heading (negative distance: back along it). */
 private static double[] shift(double[] p,int heading,double by){
  double rad=Math.toRadians(heading);
  return new double[]{clamp(p[0]+Math.cos(rad)*by,44.4,52.3),clamp(p[1]+Math.sin(rad)*by*1.43,22.2,40.1)};
 }

 private static final int PLAIN=0,ORIGIN=1,DEST=2;
 private static final class Hit { int pos,end,role;double lat,lon; }
 private static final java.util.regex.Pattern FROM=java.util.regex.Pattern.compile("(?iu)(?<!\\p{L})(?:через|зі|із|з|со|с|від|от|над|повз|мимо|біля|возле|около|районі|районе)\\s+(?:м\\.\\s*|міста\\s+|города\\s+)?$");
 private static final java.util.regex.Pattern TO=java.util.regex.Pattern.compile("(?iu)(?<!\\p{L})(?:на|бік|сторону|до|к|напрям\\p{L}*|направлен\\p{L}*|курс\\p{L}*)\\s+(?:м\\.\\s*|міста\\s+|города\\s+)?$");
 private static final java.util.regex.Pattern AT=java.util.regex.Pattern.compile("(?iu)(?<!\\p{L})(?:на|в|у)\\s+$");
 private static final java.util.regex.Pattern BREAK=java.util.regex.Pattern.compile("[;!?\\n]|(?<=[\\p{L}\\p{Nd}]{4})\\.");
 /** Known places in the order they are named, with the part each one plays in the sentence. */
 private static List<Hit> hits(String text){
  List<Hit> out=new ArrayList<>();if(text==null)return out;String low=text.toLowerCase(Locale.ROOT);
  for(Object[] p:PLACES){String stem=(String)p[0];
   for(int i=low.indexOf(stem);i>=0;i=low.indexOf(stem,i+1)){
    if(i>0&&Character.isLetter(low.charAt(i-1)))continue;
    boolean taken=false;for(Hit h:out)if(h.pos==i)taken=true;if(taken)continue;
    Hit h=new Hit();h.pos=i;h.end=i+stem.length();while(h.end<low.length()&&Character.isLetter(low.charAt(h.end)))h.end++;
    h.lat=(Double)p[1];h.lon=(Double)p[2];String before=low.substring(0,i),word=low.substring(i,h.end),after=low.substring(h.end);
    boolean at=AT.matcher(before).find()&&(word.endsWith("щині")||word.endsWith("щине"));
    h.role=at||FROM.matcher(before).find()||after.matches("(?s)(?:\\s+област\\p{L}*)?\\s*(?::|\\s[—–-]\\s).*")?ORIGIN:TO.matcher(before).find()?DEST:PLAIN;
    out.add(h);
   }}
  out.sort((a,b)->Integer.compare(a.pos,b.pos));return out;
 }
 private static double[] first(List<Hit> hits,int...roles){for(int r:roles)for(Hit h:hits)if(h.role==r)return new double[]{h.lat,h.lon};return null;}
 private static double[] destination(String quote){double[] p=first(hits(quote),DEST,PLAIN,ORIGIN);return p!=null?p:findPlace(quote);}
 private static double[] position(String quote){double[] p=first(hits(quote),ORIGIN,PLAIN,DEST);return p!=null?p:findPlace(quote);}
 /** True when the text itself names both ends of a route ("через Чернігівщину в бік Києва"). */
 static boolean route(String text){double[] to=first(hits(text),DEST);return to!=null&&origin(text,to,"")!=null;}
 /** True when the text names this place, in any grammatical case. */
 static boolean names(String text,String place){
  double[] p=known(place);if(p!=null){for(Hit h:hits(text))if(h.lat==p[0]&&h.lon==p[1])return true;return false;}
  String stem=place.trim().toLowerCase(Locale.ROOT);if(stem.length()<3)return false;stem=stem.substring(0,Math.max(3,Math.min(5,stem.length()-3)));
  String low=text.toLowerCase(Locale.ROOT);for(int i=low.indexOf(stem);i>=0;i=low.indexOf(stem,i+1))if(i==0||!Character.isLetter(low.charAt(i-1)))return true;return false;
 }
 /** Stable keys of the known places a text mentions. */
 static Set<String> keys(String text){Set<String> out=new HashSet<>();for(Hit h:hits(text))out.add(h.lat+","+h.lon);return out;}
 private static double[] known(String text){List<Hit> h=hits(text);return h.isEmpty()?null:new double[]{h.get(0).lat,h.get(0).lon};}

 private static String shortLabel(String target){
  if("ballistic".equals(target))return "Б";
  if("kab".equals(target))return "КАБ";
  if("missile".equals(target))return "Р";
  if("drone".equals(target))return "БпЛА";
  return "";
 }

 private static double[] findPlace(String text){
  if(text==null||text.isEmpty())return null;
  String low=text.toLowerCase(Locale.ROOT);
  double[] known=known(text);if(known!=null)return known;
  // Fallback: match any official oblast/raion/hromada bundled in regions.bin (all of Ukraine).
  Map<String,AlertMap.Shape> shapes=AlertMap.shapes();
  if(shapes!=null){
   AlertMap.Shape best=null;
   for(AlertMap.Shape s:shapes.values()){
    if(s.name==null||s.name.length()<4)continue;
    String n=s.name.toLowerCase(Locale.ROOT)
     .replace(" область","").replace(" район","").replace(" територіальна громада","")
     .replace(" громада","").replace("м. ","").trim();
    if(n.length()<4)continue;
    // Strip common Ukrainian administrative adjective endings ("ський"/"цький"/"зький") so "Дрогобицький район" matches "Дрогобич".
    String stem=n;
    for(String suf:new String[]{"ський","цький","зький","ська","цька","зька","ий"})if(stem.endsWith(suf)&&stem.length()-suf.length()>=4){stem=stem.substring(0,stem.length()-suf.length());break;}
    if(stem.equals(n)&&stem.length()>=5)stem=stem.substring(0,stem.length()-1);
    if(stem.length()<4)continue;
    int at=low.indexOf(stem);while(at>0&&Character.isLetter(low.charAt(at-1)))at=low.indexOf(stem,at+1);
    if(at>=0&&(best==null||s.rank>best.rank))best=s;
   }
   if(best!=null)return AlertMap.center(best.id);
  }
  return null;
 }

 /**
  * Where the target came from, only when the same sentence says so ("через", "з", "над", "на Сумщині …") and no other place stands between.
  * Two places that are merely listed ("2 на Київ, 3 на Харків") never become a route.
  */
 private static double[] origin(String text,double[] dst,String toName){
  List<Hit> all=hits(text);int at=-1,end=-1;
  for(Hit h:all)if(h.lat==dst[0]&&h.lon==dst[1]&&(at<0||h.role==DEST)){at=h.pos;end=h.end;if(h.role==DEST)break;}
  if(at<0&&!toName.isEmpty()){at=text.toLowerCase(Locale.ROOT).indexOf(toName.toLowerCase(Locale.ROOT));end=at+toName.length();}
  if(at<0)return null;
  for(int i=all.size()-1;i>=0;i--){Hit h=all.get(i);if(h.pos>=at)continue;
   if(h.role!=ORIGIN||BREAK.matcher(text.substring(h.end,at)).find())break;
   if(far(h,dst))return new double[]{h.lat,h.lon};}
  for(Hit h:all){if(h.pos<end)continue;String gap=text.substring(end,h.pos);
   if(h.role!=ORIGIN||gap.indexOf(',')>=0||BREAK.matcher(gap).find())break;
   if(far(h,dst))return new double[]{h.lat,h.lon};}
  return null;
 }
 private static boolean far(Hit h,double[] p){return Math.abs(h.lat-p[0])+Math.abs(h.lon-p[1])>=0.45;}

 private static double clamp(double v,double lo,double hi){return Math.max(lo,Math.min(hi,v));}
}
