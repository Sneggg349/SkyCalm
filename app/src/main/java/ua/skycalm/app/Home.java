package ua.skycalm.app;
import java.util.Locale;

/**
 * Heating and water news for Kyiv from official channels: Kyivteploenergo (linked from kte.kmda.gov.ua, checked 02.12.2026)
 * plus the city's own channels already read for Kyiv (KyivCityOfficial, VA_Kyiv). Kyivvodokanal has no channel confirmed by
 * its site (only a bot), so water news comes from the city channels. Text filter, not verification.
 */
public final class Home {
 public static final String HEAT="kyivteploenergo";
 public static final String[] DISTRICTS={"holosiiv","darnytsia","desna","dnipro","obolon","pechersk","podil","sviatoshyn","solomianka","shevchenko"};
 static final String[][] STEMS={{"голосіїв","голосеев"},{"дарниц"},{"деснян"},{"дніпровськ","днепровск"},{"оболон"},{"печерськ","печерск"},{"поділь","подол"},{"святошин"},{"соломянськ","соломенск"},{"шевченків","шевченков"}};
 static String norm(String s){return s.toLowerCase(Locale.ROOT).replaceAll("['’ʼ`]","");}
 public static boolean related(String text){
  String t=norm(text);
  boolean topic=has(t,"опален","теплопостач","тепломереж","гаряч","гвп","водопостач","водопровід","водопровод","без води","тиск води","тиск у мереж","водоканал","каналізац","теплоенерго","котельн","тиск у водо");
  boolean ad=has(t,"показан","лічильник","оплат","рахунк","вакансі","конкурс");
  return topic&&!ad;
 }
 /** -1: mentions another district only; 1: mentions the chosen one; 0: city-wide or no district named. */
 public static int district(String text,String chosen){
  if(chosen==null||chosen.isEmpty())return 0;String t=norm(text);boolean mine=false,other=false;
  for(int i=0;i<DISTRICTS.length;i++)for(String s:STEMS[i])if(t.contains(s)){if(DISTRICTS[i].equals(chosen))mine=true;else other=true;}
  return mine?1:other?-1:0;
 }
 static boolean has(String t,String...p){for(String s:p)if(t.contains(s))return true;return false;}
}
