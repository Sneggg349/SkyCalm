package ua.skycalm.app;
import java.util.*;

/**
 * Official regional Telegram sources and the word forms used to recognise an oblast in a post.
 * Every channel below was checked on 01.12.2026: it is linked from a gov.ua page (oblast site or the
 * government list republished on decentralization.gov.ua) and was publicly readable and active.
 * Donetsk and Crimea have no channel because no gov.ua confirmation was found (DSNS only). Mykolaiv uses
 * mykolaiv_ova at the user's explicit request although no gov.ua link was found; it is listed in UNCONFIRMED. See SOURCES-1.6.md for the evidence per region.
 * Stems match the start of a word; a stem ending in '=' must match the whole word.
 */
public final class Regions {
 public static final class Info {
  public final String id;public final String[] channels,stems;
  Info(String id,String channels,String[] stems){this.id=id;this.channels=channels.isEmpty()?new String[0]:channels.split(",");this.stems=stems;}
 }
 private static final Map<String,Info> BY_ID=new HashMap<>();
 private static void add(String id,String channels,String...stems){BY_ID.put(id,new Info(id,channels,stems));}
 static {
  add("31","KyivCityOfficial,VA_Kyiv","київ=","києві=","києва=","київська=","киев=","киеве=","киева=");
  add("14","kyivoda","київщин","київськ","киевщин","киевск");
  add("13","onyshchuksvitlana,if_oda","прикарпат","франківськ","франківщин","франковск");
  add("4","VinnytsiaODA","вінниц","вінниччин","винниц");
  add("8","volynskaODA","волин","волын","луцьк","луцк");
  add("9","dnipropetrovskaODA","дніпропетровськ","дніпропетровщин","дніпрі=","днепропетровск");
  add("10","zhytomyrskaODA","житомир");
  add("11","zoda_inform","закарпат","ужгород");
  add("12","zoda_gov_ua","запоріж","запорож");
  add("15","kirovohradskaODA","кіровоградськ","кіровоградщин","кропивницьк","кировоградск","кропивницк");
  add("16","luhanskaVTSA","луганськ","луганщин","луганск");
  add("17","mykolaiv_ova","миколаївськ","миколаївщин","миколаєві=","миколаєва=","миколаїв=","николаев");
  add("18","odeskaODA","одес","одещ");
  add("19","poltavskaOVA","полтав");
  add("20","Sumy_news_ODA","сумськ","сумщин","сумск","суми=","сумах=","сумам=","сумы=");
  add("21","ternopilskaODA","тернопіл","тернопол");
  add("22","synegubov","харків","харков","харьков");
  add("23","khersonskaODA","херсон");
  add("24","cherkaskaODA","черкас");
  add("25","chernigivskaODA","чернігів","чернігов","чернигов");
  add("26","chernivetskaODA","чернівец","чернівц","буковин","черновц");
  add("27","kozytskyy_maksym_official","львів","львов");
  add("28","","донеччин","донецьк","донецк","краматорськ","словянськ","краматорск");
  add("3","khmelnytskaODA","хмельниц");
  add("5","oda_rv","рівненськ","рівненщин","рівному=","ровенск","ровно=");
  add("9999","","крим","крым");
 }
 public static Info get(String stateId){return stateId==null?null:BY_ID.get(stateId);}
 static Set<String> ids(){return BY_ID.keySet();}
 public static String[] channels(String stateId){Info i=get(stateId);return i==null?new String[0]:i.channels;}
 static String[] words(String text){
  return text.toLowerCase(Locale.ROOT).replaceAll("['’ʼ`]","").replaceAll("[^\\p{L}\\p{N}]+"," ").trim().split(" ");
 }
 /** Text mention of the oblast by name forms. A mention is not proof that an event happened there. */
 public static boolean mentions(String stateId,String text){
  Info info=get(stateId);if(info==null||text==null)return false;
  for(String w:words(text))for(String stem:info.stems){
   if(stem.endsWith("=")){if(w.equals(stem.substring(0,stem.length()-1)))return true;}
   else if(w.startsWith(stem))return true;
  }
  return false;
 }
 /**
  * Kharkiv and Zaporizhzhia communities are cut out of their oblast in the official boundaries and get alerts of their own, the
  * way Kyiv is (checked on the live map 11.12.2026: the district and the city are listed separately). Alerts follow only the
  * city's own id; news, power, shelters and curfew use the oblast returned here.
  */
 public static String oblast(String topId){return "1293".equals(topId)?"22":"564".equals(topId)?"12":topId;}
 public static boolean separateCity(String id){return "1293".equals(id)||"564".equals(id);}
 /** Added at the user's request without a gov.ua link; the UI labels it as unconfirmed. */
 public static final Set<String> UNCONFIRMED=new HashSet<>(Arrays.asList("mykolaiv_ova"));
 public static boolean official(String channel){
  for(Info i:BY_ID.values())for(String c:i.channels)if(c.equalsIgnoreCase(channel))return true;
  return false;
 }
}
