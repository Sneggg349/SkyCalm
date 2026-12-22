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
  Mark(String target,String label,String source,String to,String quote,double fromLat,double fromLon,double toLat,double toLon,boolean hasOrigin,boolean near,long time){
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
   double[] dst=findPlace(it.to);
   if(dst==null)dst=findPlace(it.quote);
   if(dst==null)continue;
   double fromLat=dst[0],fromLon=dst[1];
   boolean hasOrigin=false;
   // Prefer an explicit second region mentioned in the quote (e.g. "через Чернігівщину в бік Києва").
   double[] src=findOtherPlace(it.quote,dst);
   if(src!=null){
    fromLat=src[0];fromLon=src[1];hasOrigin=true;
   }else if(it.bearing>=0){
    // Compass heading is direction OF travel; origin lies opposite to the heading vector.
    double rad=Math.toRadians(it.bearing);
    double dLat=-Math.cos(rad)*1.15;
    double dLon=-Math.sin(rad)*1.65;
    fromLat=clamp(dst[0]+dLat,44.4,52.3);
    fromLon=clamp(dst[1]+dLon,22.2,40.1);
    hasOrigin=true;
   }
   String lbl=shortLabel(it.target);
   out.add(new Mark(it.target,lbl,it.source,it.to,it.quote,fromLat,fromLon,dst[0],dst[1],hasOrigin,it.near,it.time));
  }
  return out;
 }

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
  for(Object[] p:PLACES){
   if(low.contains((String)p[0]))return new double[]{(Double)p[1],(Double)p[2]};
  }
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
    if(low.contains(stem)&&(best==null||s.rank>best.rank))best=s;
   }
   if(best!=null)return AlertMap.center(best.id);
  }
  return null;
 }

 private static double[] findOtherPlace(String text,double[] dst){
  if(text==null||text.isEmpty())return null;
  String low=text.toLowerCase(Locale.ROOT);
  for(Object[] p:PLACES){
   String stem=(String)p[0];
   if(!low.contains(stem))continue;
   double lat=(Double)p[1],lon=(Double)p[2];
   if(Math.abs(lat-dst[0])+Math.abs(lon-dst[1])<0.45)continue;
   return new double[]{lat,lon};
  }
  return null;
 }

 private static double clamp(double v,double lo,double hi){return Math.max(lo,Math.min(hi,v));}
}
