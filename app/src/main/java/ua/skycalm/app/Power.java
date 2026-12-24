package ua.skycalm.app;
import org.json.*;
import java.io.IOException;
import java.util.*;

/**
 * Planned outage schedule for Kyiv from the public Yasno blackout service (DTEK Kyiv Electric Networks, region 25, DSO 902).
 * Checked 01.12.2026: 60 groups "1.1".."60.1", slots in minutes from local midnight, types "Definite"/"NotPlanned",
 * day status "ScheduleApplies"/"WaitingForSchedule"/"EmergencyShutdowns" (the last seen 02.12.2026 with empty slots). Only "Definite" slots are treated as planned outages.
 * This is a plan, not the live state of the grid; emergency outages are not in it.
 *
 * Other oblasts (checked 11.12.2026): Dnipropetrovsk also has the official Yasno service (region 3, DSO 301 and 303).
 * The rest come from wattlo-data (github.com/termit-uanic/wattlo-data, MIT), a volunteer collector that reads the DTEK pages,
 * poe.pl.ua, volunteers' mirrors and bezsvitla.com.ua (allowed with an active link). It is unofficial and the app says so.
 * Kherson, Donetsk and Luhansk oblasts and Crimea have no published group schedule.
 */
public final class Power {
 public static final String URL="https://app.yasno.ua/api/blackout-service/public/shutdowns/regions/25/dsos/902/planned-outages";
 public static final String SITE="https://www.dtek-kem.com.ua/ua/shutdowns",OBLAST_SITE="https://www.dtek-krem.com.ua/ua/shutdowns";
 public static final String APPLIES="ScheduleApplies",WAITING="WaitingForSchedule",EMERGENCY="EmergencyShutdowns";
 public static final class Day {public String date="",status="";public List<int[]> off=new ArrayList<>();
  public boolean applies(){return APPLIES.equals(status);}
  /** Emergency shutdowns (seen 02.12.2026): schedules are suspended, outages can happen at any time. */
  public boolean emergency(){return EMERGENCY.equals(status);}
  public boolean waiting(){return WAITING.equals(status);}}
 public static final class Schedule {public Day today,tomorrow;public String updated="";
  /** Collector data only: when it last looked (0 = unknown), the site it took the schedule from, and how far its sources agree (1 = fully). */
  public long checked;public String source="",sourceUrl="";public double agreement=1;}
 public static final class Now {public boolean off;public int change=-1;}

 /** One published schedule: the electricity supplier of an oblast (or part of it) and where to read it. */
 public static final class Feed {public final String id,state,operator,url,mirror,site;public final boolean official;
  Feed(String id,String state,String operator,String url,String mirror,String site,boolean official){this.id=id;this.state=state;this.operator=operator;this.url=url;this.mirror=mirror;this.site=site;this.official=official;}}
 public static final String WATTLO="https://github.com/termit-uanic/wattlo-data";
 static String yasno(int region,int dso){return "https://app.yasno.ua/api/blackout-service/public/shutdowns/regions/"+region+"/dsos/"+dso+"/planned-outages";}
 static Feed wattlo(String state,String slug,String operator,String site){
  return new Feed(slug,state,operator,"https://wattlo.poltorak.family/v1/regions/"+slug+".json","https://raw.githubusercontent.com/termit-uanic/wattlo-data/main/data/v1/regions/"+slug+".json",site,false);}
 public static final Feed[] FEEDS={
  new Feed("kyiv","31","ДТЕК Київські електромережі",URL,null,SITE,true),
  new Feed("dnem","9","ДТЕК Дніпровські електромережі",yasno(3,301),null,"https://www.dtek-dnem.com.ua/ua/shutdowns",true),
  new Feed("cek","9","ЦЕК (Дніпро)",yasno(3,303),null,"https://cek.dp.ua/",true),
  wattlo("14","kyivska-oblast","ДТЕК Київські регіональні електромережі",OBLAST_SITE),
  wattlo("4","vinnytska-oblast","Вінницяобленерго","https://www.voe.com.ua/"),
  wattlo("8","volynska-oblast","Волиньобленерго","https://energy.volyn.ua/"),
  wattlo("10","zhytomyrska-oblast","Житомиробленерго","https://www.ztoe.com.ua/"),
  wattlo("11","zakarpatska-oblast","Закарпаттяобленерго","https://zakarpat.energy/"),
  wattlo("12","zaporizka-oblast","Запоріжжяобленерго","https://www.zoe.com.ua/"),
  wattlo("13","ivano-frankivska-oblast","Прикарпаттяобленерго","https://oe.if.ua/"),
  wattlo("15","kirovohradska-oblast","Кіровоградобленерго","https://kiroe.com.ua/"),
  wattlo("17","mykolaivska-oblast","Миколаївобленерго","https://www.energy.mk.ua/"),
  wattlo("18","odeska-oblast","ДТЕК Одеські електромережі","https://www.dtek-oem.com.ua/ua/shutdowns"),
  wattlo("19","poltavska-oblast","Полтаваобленерго","https://www.poe.pl.ua/"),
  wattlo("20","sumska-oblast","Сумиобленерго","https://www.soe.com.ua/"),
  wattlo("21","ternopilska-oblast","Тернопільобленерго","https://www.toe.com.ua/"),
  wattlo("22","kharkivska-oblast","Харківобленерго","https://www.oblenergo.kharkov.ua/"),
  wattlo("24","cherkaska-oblast","Черкасиобленерго","https://www.cherkasyoblenergo.com/"),
  wattlo("25","chernihivska-oblast","Чернігівобленерго","https://chernihivoblenergo.com.ua/"),
  wattlo("26","chernivetska-oblast","Чернівціобленерго","https://oblenergo.cv.ua/"),
  wattlo("27","lvivska-oblast","Львівобленерго","https://loe.lviv.ua/"),
  wattlo("3","khmelnytska-oblast","Хмельницькобленерго","https://hoe.com.ua/"),
  wattlo("5","rivnenska-oblast","Рівнеобленерго","https://www.roe.vsei.ua/"),
 };
 public static List<Feed> feeds(String state){List<Feed> l=new ArrayList<>();for(Feed f:FEEDS)if(f.state.equals(state))l.add(f);return l;}
 public static Feed feed(String id){for(Feed f:FEEDS)if(f.id.equals(id))return f;return null;}

 public static List<String> groups(String body)throws JSONException{
  JSONObject root=new JSONObject(body);if(root.has("queues")){List<String> q=new ArrayList<>();JSONArray a=root.getJSONArray("queues");for(int i=0;i<a.length();i++)q.add(a.getString(i));return q;}
  List<String> g=new ArrayList<>();Iterator<String> it=new JSONObject(body).keys();while(it.hasNext())g.add(it.next());
  g.sort((a,b)->{try{return Double.compare(Double.parseDouble(a),Double.parseDouble(b));}catch(Exception e){return a.compareTo(b);}});return g;
 }
 static Day day(JSONObject o)throws JSONException,IOException{
  Day d=new Day();if(o==null)return d;d.date=o.optString("date","");d.status=o.optString("status","");
  JSONArray slots=o.optJSONArray("slots");if(slots==null)return d;
  for(int i=0;i<slots.length();i++){JSONObject s=slots.getJSONObject(i);if(!"Definite".equals(s.getString("type")))continue;
   int a=s.getInt("start"),b=s.getInt("end");if(a<0||b>1440||b<=a)throw new IOException("Unknown slot format");
   int[] last=d.off.isEmpty()?null:d.off.get(d.off.size()-1);if(last!=null&&last[1]>=a)last[1]=Math.max(last[1],b);else d.off.add(new int[]{a,b});}
  return d;
 }
 public static Schedule parse(String body,String group)throws Exception{
  JSONObject root=new JSONObject(body);if(root.has("queues"))return collected(root,group);JSONObject g=root.optJSONObject(group);if(g==null)throw new IOException("Unknown group");
  if(!g.has("today"))throw new IOException("Unknown schedule format");
  Schedule s=new Schedule();s.today=day(g.optJSONObject("today"));s.tomorrow=day(g.optJSONObject("tomorrow"));s.updated=g.optString("updatedOn","");return s;
 }
 /** wattlo-data v1: 48 half-hours per queue; 0 on, 1 off, 2 the half-hour of switching, counted as off so nobody is caught out. */
 static Schedule collected(JSONObject root,String group)throws Exception{
  if(root.optInt("version")!=1)throw new IOException("Unknown schedule format");
  boolean known=false;JSONArray q=root.getJSONArray("queues");for(int i=0;i<q.length();i++)known|=group.equals(q.getString(i));if(!known)throw new IOException("Unknown group");
  List<Day> days=new ArrayList<>();JSONObject all=root.getJSONObject("days");List<String> dates=new ArrayList<>();for(Iterator<String> it=all.keys();it.hasNext();)dates.add(it.next());Collections.sort(dates);
  for(String date:dates){String h=all.getJSONObject(date).optString(group,"");if(h.isEmpty())continue;if(!h.matches("[012]{48}"))throw new IOException("Unknown slot format");
   Day d=new Day();d.date=date;d.status=APPLIES;for(int i=0;i<48;i++)if(h.charAt(i)!='0'){int[] last=d.off.isEmpty()?null:d.off.get(d.off.size()-1);if(last!=null&&last[1]==i*30)last[1]=i*30+30;else d.off.add(new int[]{i*30,i*30+30});}
   days.add(d);}
  Schedule s=new Schedule();int n=days.size();if(n>0)s.today=days.get(Math.max(0,n-2));if(n>1)s.tomorrow=days.get(n-1);s.updated=root.optString("updatedAt","");
  try{s.checked=java.time.Instant.parse(root.optString("checkedAt","")).toEpochMilli();}catch(Exception ignored){}
  String src=root.optString("source","");JSONArray a=root.optJSONArray("sources");if(a!=null)for(int i=0;i<a.length();i++){JSONObject o=a.getJSONObject(i);
   if(o.optString("id").equals(src)){s.source=o.optString("name","");s.sourceUrl=o.optString("url","");}else if(o.optBoolean("ok"))s.agreement=Math.min(s.agreement,o.optDouble("agreement",1));}
  return s;
 }
 /** The supplier has published this date for at least one queue. */
 static boolean covers(String body,String isoDate){try{JSONObject d=new JSONObject(body).getJSONObject("days").optJSONObject(isoDate);if(d==null)return false;for(Iterator<String> it=d.keys();it.hasNext();)if(!d.optString(it.next(),"").isEmpty())return true;}catch(Exception ignored){}return false;}
 /** Picks the day whose own date equals `isoDate` (yyyy-MM-dd); a cached response from yesterday is never shown as today. */
 public static Day forDate(Schedule s,String isoDate){
  if(s==null)return null;for(Day d:new Day[]{s.today,s.tomorrow})if(d!=null&&d.date.startsWith(isoDate))return d;return null;
 }
 public static Now at(Day d,int minute){
  Now n=new Now();
  for(int[] o:d.off){if(minute>=o[0]&&minute<o[1]){n.off=true;n.change=o[1];return n;}if(o[0]>minute){n.change=o[0];return n;}}
  return n;
 }
 public static String hm(int minute){return String.format(Locale.ROOT,"%02d:%02d",minute/60,minute%60);}
 public static int total(Day d){int t=0;for(int[] o:d.off)t+=o[1]-o[0];return t;}
}
