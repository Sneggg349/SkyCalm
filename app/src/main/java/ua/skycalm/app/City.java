package ua.skycalm.app;
import org.json.*;
import java.util.*;

/**
 * Everyday city data in one place. Sources checked 02.12.2026:
 *  - Kyiv Metro: t.me/kyivmetroalerts (linked from kyivcity.gov.ua and metro.kyiv.ua);
 *  - Kyivpastrans route changes: t.me/kyivpasstrans (linked from kpt.kyiv.ua);
 *  - curfew: see Curfew below;
 *  - exchange rates: NBU open API (official) and Monobank public API (bank rates);
 *  - air quality: Open-Meteo air-quality API (CAMS model, European AQI) — a model, not station measurements.
 */
public final class City {
 public static final String METRO="kyivmetroalerts",TRANSIT="kyivpasstrans";
 public static final String NBU="https://bank.gov.ua/NBUStatService/v1/statdirectory/exchange?json",MONO="https://api.monobank.ua/bank/currency";

 // ---- curfew ----
 /**
  * Checked 11.12.2026. Kyiv, Kyiv, Vinnytsia, Khmelnytskyi, Zaporizhzhia, Poltava, Kirovohrad, Chernivtsi, Sumy and Kharkiv oblasts: the
  * administrations' own pages or channels; the others: the December 2026 overview by freeradio.com.ua, cross-checked with other media.
  * Front-line communities set longer hours of their own, hence `varies`.
  */
 public static final class Curfew {public final int[] rule;public final boolean varies;Curfew(int from,int to,boolean varies){rule=from<0?null:new int[]{from*60,to*60};this.varies=varies;}}
 /** Null where the hours are not known; a Curfew without a rule means there is no curfew (Zakarpattia). */
 public static Curfew curfew(String stateId,List<String> ids,List<String> names){
  String all=names==null?"":String.join("|",names);if(ids==null)ids=new ArrayList<>();
  switch(stateId==null?"":stateId){
   case "31":case "14":case "4":case "15":case "19":return new Curfew(1,5,false);
   // Ochakiv, Kutsurub and Chornomorka: 22:00-06:00 by order 2 of 30.03.2026; no newer order was found.
   case "17":return ids.contains("925")||ids.contains("931")||ids.contains("936")?new Curfew(22,6,true):new Curfew(1,5,true);
   case "8":case "10":case "13":case "27":case "18":case "5":case "21":return new Curfew(0,5,false);
   case "3":case "24":case "25":return new Curfew(0,4,false);
   case "26":return new Curfew(1,4,false);
   case "11":return new Curfew(-1,-1,false);
   case "20":return new Curfew(0,5,true);
   case "22":return new Curfew(0,5,!ids.contains("1293"));
   case "23":return new Curfew(21,5,true);
   case "28":return all.contains("Олександрівська")||all.contains("Черкаська")?new Curfew(21,5,true):new Curfew(16,11,true);
   case "9":if(ids.contains("332"))return new Curfew(0,5,false);if(ids.contains("44")||ids.contains("45"))return new Curfew(23,5,true);if(ids.contains("47"))return new Curfew(22,5,true);if(ids.contains("48"))return new Curfew(21,5,true);return new Curfew(0,5,ids.size()<2);
   case "12":if(ids.contains("566")||ids.contains("145")||ids.contains("146"))return new Curfew(21,6,true);if(ids.contains("149")||ids.contains("564"))return new Curfew(0,5,false);return ids.size()<2?new Curfew(0,5,true):null;
   default:return null;
  }
 }
 public static int[] curfew(String stateId){Curfew c=curfew(stateId,null,null);return c==null?null:c.rule;}
 /** Minutes until the curfew starts (positive) or, while it is on, minus the minutes until it ends. */
 public static int curfewIn(int[] rule,int minute){
  int s=rule[0],e=rule[1];boolean on=s<e?(minute>=s&&minute<e):(minute>=s||minute<e);
  if(on){int left=e-minute;if(left<=0)left+=1440;return -left;}
  int until=s-minute;if(until<=0)until+=1440;return until;
 }

 // ---- utilities outside Kyiv ----
 /**
  * "oblast:channel:city stem". Every channel is linked from the official site of that power company or city council and was
  * active on 11.12.2026. A city council's channel is read only for that city (or when the whole oblast is selected).
  */
 private static final String[] UTILITIES={"10:zhtmr:житомир","11:uzhrada:ужгород","12:zaporizhzhiacitycouncil:запоріж","15:SvitloKropyvnytskyiMisto:кропивниц","15:krrada:кропивниц","17:mk_energy_ua:","19:rada_poltava:полтав","20:sumskamiskarada:сумськ","24:pat_cherkasyoblenergo:","26:oe_cv_ua:","27:lviv_adm:львів","3:khmcitycouncil:хмельниц"};
 public static List<String> utilities(String stateId,List<String> names){
  List<String> out=new ArrayList<>();for(String u:UTILITIES){String[] f=u.split(":",-1);if(!f[0].equals(stateId))continue;boolean fits=f[2].isEmpty()||names.size()<2||names.get(names.size()-1).toLowerCase(Locale.ROOT).contains(f[2]);if(fits)out.add(f[1]);}return out;}
 /**
  * Power, heating, water and gas supply news. The channels write about everything, so a supply word and a disruption word must
  * meet in one sentence (tuned on 170 live posts of 18 channels, 11.12.2026); bills, vacancies and school repairs stay out.
  */
 public static boolean utility(String text){String t=text.toLowerCase(Locale.ROOT).replace('’','\'');
  if(has(t,"ваканс","шахра","світлофор","реверсивн")||(has(t,"показан","показник","лічильник","оплат","сплат","рахунк","конкурс","вітаємо","тендер","тариф","заборгован","автошлях","сесі")&&!has(t,"знеструм","аварійн")))return false;
  for(String s:t.split("[.!?\\n]+")){
   if(has(s,"знеструм","без світла","без води","без опалення","без тепла","без електро","без газу","погодинних відключень","погодинні відключення","графіки погодинн","графік погодинн","гпв","графік заживлення"))return true;
   if(has(s,"електропостач","електроенерг","електромереж","світл","водопостач","водопров","водогон","водоканал","водовідвед","теплопостач","тепломереж","опален","котельн","газопостач","гаряч","холодної води","холодну воду","подачу води","подача води")
    &&has(s,"відключ","вимкн","вимика","обмежен","припин","відсутн","призупин","відновл","аварі","пошкодж","графік","перебо","не буде","тимчасово"))return true;}
  return false;}

 // ---- metro ----
 public static final int METRO_NORMAL=0,METRO_CHANGED=1,METRO_UNKNOWN=-1;
 /** Reads the newest post: "works as usual" vs changes/suspension. Text only, the post itself is shown too. */
 public static int metroState(String newest){
  if(newest==null)return METRO_UNKNOWN;String t=newest.toLowerCase(Locale.ROOT);
  if(t.contains("у звичайному режимі")&&!t.contains("призупин"))return METRO_NORMAL;
  if(t.contains("призупин")||t.contains("зміни в роботі")||t.contains("рух поїздів")||t.contains("не відновлено")||t.contains("закрит"))return METRO_CHANGED;
  return METRO_UNKNOWN;
 }

 // ---- rates ----
 public static final class Rate {public String code;public double official=Double.NaN,buy=Double.NaN,sell=Double.NaN;}
 public static final String[] CODES={"USD","EUR","PLN"};
 public static Map<String,Rate> nbu(String body,String[] date)throws JSONException{
  JSONArray a=new JSONArray(body);Map<String,Rate> m=new LinkedHashMap<>();for(String c:CODES){Rate r=new Rate();r.code=c;m.put(c,r);}
  for(int i=0;i<a.length();i++){JSONObject o=a.getJSONObject(i);String cc=o.optString("cc");if(m.containsKey(cc)){m.get(cc).official=o.getDouble("rate");if(date!=null)date[0]=o.optString("exchangedate");}}
  return m;
 }
 /** Adds Monobank buy/sell (ISO 4217: 840 USD, 978 EUR, 985 PLN against 980 UAH). */
 public static void mono(String body,Map<String,Rate> m)throws JSONException{
  JSONArray a=new JSONArray(body);int[] iso={840,978,985};
  for(int i=0;i<a.length();i++){JSONObject o=a.getJSONObject(i);if(o.optInt("currencyCodeB")!=980)continue;int code=o.optInt("currencyCodeA");
   for(int k=0;k<iso.length;k++)if(iso[k]==code){Rate r=m.get(CODES[k]);if(r==null)continue;r.buy=o.optDouble("rateBuy",Double.NaN);r.sell=o.optDouble("rateSell",Double.NaN);if(Double.isNaN(r.buy)&&o.has("rateCross"))r.sell=o.optDouble("rateCross",Double.NaN);}}
 }
 public static String money(double v){return Double.isNaN(v)?"—":String.format(Locale.ROOT,"%.2f",v);}

 // ---- air ----
 public static String airUrl(double lat,double lon){return String.format(Locale.ROOT,"https://air-quality-api.open-meteo.com/v1/air-quality?latitude=%.2f&longitude=%.2f&current=european_aqi,pm2_5,pm10&timezone=Europe%%2FKyiv",lat,lon);}
 public static final class Air {public int aqi=-1;public double pm25=Double.NaN,pm10=Double.NaN;}
 public static Air air(String body)throws JSONException{JSONObject c=new JSONObject(body).getJSONObject("current");Air a=new Air();a.aqi=c.isNull("european_aqi")?-1:(int)Math.round(c.getDouble("european_aqi"));a.pm25=c.optDouble("pm2_5",Double.NaN);a.pm10=c.optDouble("pm10",Double.NaN);return a;}
 /** European AQI bands: 0 good, 1 fair, 2 moderate, 3 poor, 4 very poor, 5 extremely poor. */
 public static int airLevel(int aqi){return aqi<0?-1:aqi<=20?0:aqi<=40?1:aqi<=60?2:aqi<=80?3:aqi<=100?4:5;}

 // ---- official national channels (all Telegram-verified; checked 04.12.2026) ----
 public static final String AIRFORCE="kpszsu",ENERGY="Ukrenergo",RAIL="UkrzalInfo";
 static boolean has(String t,String...p){for(String x:p)if(t.contains(x))return true;return false;}
 /** Ukrenergo posts about outages, schedules and the state of the grid (not vacancies or anniversaries). */
 public static boolean energy(String text){String t=text.toLowerCase(Locale.ROOT);
  return has(t,"відключен","графік","енергосистем","споживан","обмежен","дефіцит","аварійн","знеструм","атак")&&!has(t,"ваканс","конкурс","річниц","вітаємо");}
 /** 1: emergency outages named together with this oblast, -1: cancelled there, 0: nothing about it. */
 public static int emergency(String text,String stateId){for(String line:text.split("\n+")){String t=line.toLowerCase(Locale.ROOT);if(!has(t,"екстрен","аварійні відключ","аварійних відключ")||!t.contains("відключ")||!Regions.mentions(stateId,line))continue;return has(t,"скасов","відмінен","припинен")?-1:1;}return 0;}
 /** Air Force posts: 2 = mentions the selected oblast/city, 1 = general threat update, 0 = not a threat post. */
 public static int airforce(String text,String stateId){String t=text.toLowerCase(Locale.ROOT);
  if(!has(t,"бпла","шахед","ракет","балістик","курсом","напрямк","загроз","авіабомб","каб","зліт","пуск","крилат"))return 0;
  return Regions.mentions(stateId,text)?2:1;}
 /** Station keywords from a route like "Київ — Івано-Франківськ": word stems of at least 4 letters. */
 public static List<String> stations(String route){List<String> out=new ArrayList<>();if(route==null)return out;
  for(String part:route.toLowerCase(Locale.ROOT).replaceAll("['’ʼ`]","").split("[,;/—–]|\\s-\\s")){String w=part.trim().replaceAll("[^\\p{L}\\- ]","");if(w.length()<4)continue;String stem=w.length()>7?w.substring(0,w.length()-2):w;out.add(stem);}
  return out;}
 public static boolean rail(String text,List<String> stems){if(stems.isEmpty())return false;String t=text.toLowerCase(Locale.ROOT).replaceAll("['’ʼ`]","");for(String s:stems)if(t.contains(s))return true;return false;}

 // ---- weather codes (WMO) ----
 /** 0 clear, 1 cloudy, 2 fog, 3 drizzle, 4 rain, 5 snow, 6 thunderstorm. */
 public static int sky(int code){if(code==0)return 0;if(code<=3)return 1;if(code==45||code==48)return 2;if(code>=51&&code<=57)return 3;if((code>=61&&code<=67)||(code>=80&&code<=82))return 4;if((code>=71&&code<=77)||code==85||code==86)return 5;if(code>=95)return 6;return 1;}
}
