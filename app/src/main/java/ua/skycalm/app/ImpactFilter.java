package ua.skycalm.app;
import java.util.Locale;
public final class ImpactFilter {
 public static boolean related(String text){
  String t=text.toLowerCase(Locale.ROOT);
  boolean damage=has(t,"влучан","попадан","пошкодж","поврежд","зруйн","руйнув","разруш","постражд","пострад","загинул","загибл","погиб","ліквід","наслідк");
  boolean attack=has(t,"обстріл","обстрел","атак","російськ","российск","ворож","вражеск","ракет","дрон","бпла","бплa","бпл","шахед","уламк");
  boolean advice=has(t,"не публіку","не знімай","не поширю","правила безпеки","навчання","тренування");
  boolean result=has(t,"пошкоджено","постраждали","загинули","загинула","зафіксовано","влучання","зруйновано","ліквідували");
  return damage&&attack&&(!advice||result);
 }
 /** Looser topical filter for official regional posts: attacks, alerts, shelters, threats. */
 public static boolean security(String text){
  String t=text.toLowerCase(Locale.ROOT);
  // Meetings and statements mention missiles and air defence too, but they are not safety news for the place.
  if(has(t,"коаліц","коалиц","переговор","зустріч з","зустрічі з","зустрічах","саміт","меморандум")&&!has(t,"тривог","тревог","укритт","укрыт","влучан","попадан","пошкодж","уламк","постражд","загинул","евакуац","эвакуац","обстріл","обстрел"))return false;
  return has(t,"тривог","тревог","обстріл","обстрел","атак","ракет","дрон","бпла","шахед","вибух","взрыв","ппо","укритт","укрыт","загроз","угроз","влучан","попадан","пошкодж","уламк","постражд","загинул","евакуац","эвакуац");
 }
 private static boolean has(String t,String...parts){for(String s:parts)if(t.contains(s))return true;return false;}
}
