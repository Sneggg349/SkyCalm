package ua.skycalm.app;
import org.json.*;
import java.util.*;

/**
 * Kyiv shelters, invincibility (heating) points and public water pumps from the city's official GIS service
 * gis.kyivcity.gov.ua KYIV_API/stiykist (layers 0 "Укриття", 2 "Пункти обігріву", 1 "Бювети"; checked 04.12.2026:
 * 4772 / 1226 / 181 records). Stored on the phone so "nearest" works without internet. Only records the city marks as
 * actual are kept; shelters open only to a school's own pupils are left out.
 *
 * Other oblasts: the State Emergency Service register shelters.dsns.gov.ua (checked 11.12.2026: about 52 000 records). The app
 * uses the same anonymous /public/ requests as the site's own map: a light list of coordinates for the selected oblast, and the
 * full record only for the few shelters actually shown. Not ready and not recommended ones are not requested. The register has no
 * invincibility points, and no open nationwide list of them was found.
 */
public final class Spots {
 public static final String BASE="https://gis.kyivcity.gov.ua/server/rest/services/KYIV_API/stiykist/MapServer/";
 public static final int SHELTER=0,POINT=1,PUMP=2;
 public static String url(int kind){
  int layer=kind==SHELTER?0:kind==POINT?2:1;
  String fields=kind==SHELTER?"district,address,type,kind,invalid,working_time,actual":kind==POINT?"name_po,type_po,district,address,working_time,heater,generator,charge,water,internet,cellular,first_aid":"district,address,actual_buv";
  return BASE+layer+"/query?where=1%3D1&outFields="+fields+"&returnGeometry=true&outSR=4326&geometryPrecision=5&f=geojson";
 }
 // ---- DSNS register ----
 public static final String DSNS="https://shelters.dsns.gov.ua/",DSNS_LIST=DSNS+"api/v1/public/ukryttya/get",DSNS_ONE=DSNS+"api/v1/public/ukryttya/";
 private static final String[] DSNS_IDS={"4:2","8:3","9:4","28:5","10:6","11:7","12:8","13:9","14:10","15:11","27:13","17:14","18:15","19:16","5:17","20:18","21:19","22:20","23:21","3:22","24:23","26:24","25:25"};
 /** Region number in the register, or 0 where it publishes nothing (Luhansk oblast, Crimea). Kyiv has its own city data. */
 public static int dsns(String stateId){for(String x:DSNS_IDS){int i=x.indexOf(':');if(x.substring(0,i).equals(stateId))return Integer.parseInt(x.substring(i+1));}return 0;}
 /** The query the site's map sends, limited to one region and to ready, partly ready and recommended shelters. */
 public static String dsnsQuery(int region,boolean occupied)throws JSONException{
  JSONObject q=new JSONObject();
  for(String k:new String[]{"versiyaId","yeVyklyuchenoyu","minMistkist","maxMistkist","minRikVvedennyaVEkspluatatsiyu","maxRikVvedennyaVEkspluatatsiyu","statusProvedennyaInventaryzatsiyi","nayavnistDostupuMalomobilnykhVerstvNaselennya","nayavnistYERODV","minPloshcha","maxPloshcha"})q.put(k,JSONObject.NULL);
  for(String k:new String[]{"search","sortBy","sortOrder","nazvaBalansoutrymuvacha","yurydychnaAdresaBalansoutrymuvacha","oblikovyyNomerMistyt","reyestrovyyNomerSporudy","dataProvedennyaOtsinkyStanuHotovnosti"})q.put(k,"");
  for(String k:new String[]{"rayonId","terytorialnaHromadaId","nazvaNaselenohoPunktuId","vidomchaPrynalezhnistId","formaVlasnostiId","rezhymyFiltroventylyatsiyiId","vydSporudyId","typSporudyId","katehoriyaNaselennyaId","nebezpechniZonyId","zakhysniVlastyvostiId","searchOnlyFields","nazvaRayonuMistaId","osnovnyjVydEkonDiyalnostiId","nayavniZasobyZvyazkuId"})q.put(k,new JSONArray());
  if(occupied)q.put("nebezpechniZonyId",new JSONArray().put(8));
  return q.put("format","json").put("skip",0).put("limit",10000).put("isMinimumInfo",true).put("rehionId",new JSONArray().put(region)).put("stanHotovnostiId",new JSONArray().put(1).put(2).put(4)).toString();
 }
 /** Coordinates only; `id` points to the full record. Points outside Ukraine's bounds are typing errors and are dropped. */
 public static List<Spot> parseDsns(String body)throws JSONException{
  JSONArray a=new JSONObject(body).getJSONObject("data").getJSONArray("items");List<Spot> out=new ArrayList<>();
  for(int i=0;i<a.length();i++){JSONObject o=a.getJSONObject(i);Spot x=new Spot();x.id=o.optInt("id");try{x.lat=Double.parseDouble(o.optString("shyrota"));x.lon=Double.parseDouble(o.optString("dovhota"));}catch(Exception e){continue;}
   if(x.id>0&&x.lat>44.3&&x.lat<52.4&&x.lon>22.1&&x.lon<40.3)out.add(x);}
  return out;
 }
 /** Drops shelters the register marks as being in temporarily occupied territory. */
 public static List<Spot> without(List<Spot> all,List<Spot> occupied){Set<Integer> ids=new HashSet<>();for(Spot x:occupied)ids.add(x.id);List<Spot> out=new ArrayList<>();for(Spot x:all)if(!ids.contains(x.id))out.add(x);return out;}
 static String name(JSONObject o,String k){JSONObject x=o.optJSONObject(k);return x==null?"":s(x,"imya");}
 /** Full record; null when people cannot go there: excluded, not for publication, staff only, no free access, or occupied territory. */
 public static Spot dsnsRecord(String body)throws JSONException{
  JSONObject o=new JSONObject(body).getJSONObject("data");int access=o.optInt("bezpereshkodnyyDostupId"),ready=o.optInt("stanHotovnostiId");
  if(o.optBoolean("yeVyklyuchenoyu")||!o.optBoolean("mozhlyvistOprylyudnennyaInformatsiyi",true)||access==1||access==8||ready==3||ready==5||o.optInt("nebezpechniZonyId")==8)return null;
  JSONArray z=o.optJSONArray("nebezpechniZonyMasyvId");if(z!=null)for(int i=0;i<z.length();i++)if(z.getJSONObject(i).optInt("id")==8)return null;
  Spot x=new Spot();x.id=o.getInt("id");x.lat=Double.parseDouble(o.getString("shyrota"));x.lon=Double.parseDouble(o.getString("dovhota"));
  String street=(name(o,"VydVulytsi").toLowerCase(Locale.ROOT)+" "+s(o,"nazvaVulytsi")).trim(),num=s(o,"inshiRekvizytyAdresy"),city=name(o,"NazvaNaselenohoPunktu");
  List<String> parts=new ArrayList<>();for(String p:new String[]{s(o,"nazvaVulytsi").isEmpty()||s(o,"nazvaVulytsi").toLowerCase(Locale.ROOT).contains("не застосов")?"":street,num,city})if(!p.isEmpty())parts.add(p);x.address=String.join(", ",parts);
  x.title=name(o,"VydSporudy");x.hours=name(o,"BezpereshkodnyyDostup");x.extra=s(o,"imya");x.access=o.optBoolean("nayavnistDostupuMalomobilnykhVerstvNaselennya");
  JSONArray r=o.optJSONArray("Vidhuks");if(r!=null)for(int i=0;i<r.length();i++){JSONObject v=r.getJSONObject(i);if(!v.optBoolean("yeOpratsovanyy")&&s(v,"textVidhuku").toLowerCase(Locale.ROOT).contains("зачинен"))x.flags|=CLOSED;}
  return x;
 }
 /** Unresolved "closed" complaints left through Diia. */
 public static final int CLOSED=1<<10;
 public static final class Spot {public int id;public int kind;public double lat,lon;public String title="",address="",hours="",extra="";public boolean access;public int flags;}
 // flags for points: 1 heat, 2 generator, 4 charging, 8 water, 16 internet, 32 mobile signal, 64 first aid
 static String s(JSONObject p,String k){Object v=p.opt(k);if(v==null||v==JSONObject.NULL)return "";String t=String.valueOf(v).trim();return t.equals("<Null>")||t.equals("None")?"":t;}
 static boolean yes(JSONObject p,String k){return "так".equalsIgnoreCase(s(p,k));}
 public static List<Spot> parse(String geojson,int kind)throws JSONException{
  JSONArray f=new JSONObject(geojson).getJSONArray("features");List<Spot> out=new ArrayList<>();
  for(int i=0;i<f.length();i++){JSONObject o=f.getJSONObject(i);JSONObject g=o.optJSONObject("geometry");JSONObject p=o.optJSONObject("properties");if(g==null||p==null)continue;
   JSONArray c=g.optJSONArray("coordinates");if(c==null||c.length()<2)continue;Spot x=new Spot();x.kind=kind;x.lon=c.getDouble(0);x.lat=c.getDouble(1);
   if(x.lat<50.2||x.lat>50.7||x.lon<30.2||x.lon>30.9)continue;x.address=s(p,"address");
   if(kind==SHELTER){if("0".equals(s(p,"actual")))continue;x.hours=s(p,"working_time");if(x.hours.toLowerCase(Locale.ROOT).contains("лише для"))continue;
    x.title=s(p,"kind");if(x.title.isEmpty())x.title=s(p,"type");String inv=s(p,"invalid").toLowerCase(Locale.ROOT);x.access=inv.contains("наявн")||inv.contains("пандус");x.extra=s(p,"district");}
   else if(kind==POINT){x.title=s(p,"name_po");x.hours=s(p,"working_time");x.extra=s(p,"type_po");
    String[] keys={"heater","generator","charge","water","internet","cellular","first_aid"};for(int k=0;k<keys.length;k++)if(yes(p,keys[k]))x.flags|=1<<k;}
   else{if("0".equals(s(p,"actual_buv")))continue;x.extra=s(p,"district");}
   out.add(x);}
  return out;
 }
 /** Compact storage: one record per line, tab separated, no tabs or newlines inside fields. */
 public static String pack(List<Spot> list){StringBuilder b=new StringBuilder();for(Spot x:list)b.append(x.kind).append('\t').append(String.format(Locale.ROOT,"%.5f\t%.5f",x.lat,x.lon)).append('\t').append(clean(x.title)).append('\t').append(clean(x.address)).append('\t').append(clean(x.hours)).append('\t').append(clean(x.extra)).append('\t').append(x.access?1:0).append('\t').append(x.flags).append('\t').append(x.id).append('\n');return b.toString();}
 static String clean(String s){return s.replace('\t',' ').replace('\n',' ').replace('\r',' ');}
 public static List<Spot> unpack(String data){List<Spot> out=new ArrayList<>();for(String line:data.split("\n")){String[] f=line.split("\t",-1);if(f.length<9)continue;try{Spot x=new Spot();x.kind=Integer.parseInt(f[0]);x.lat=Double.parseDouble(f[1]);x.lon=Double.parseDouble(f[2]);x.title=f[3];x.address=f[4];x.hours=f[5];x.extra=f[6];x.access="1".equals(f[7]);x.flags=Integer.parseInt(f[8]);if(f.length>9)x.id=Integer.parseInt(f[9]);out.add(x);}catch(Exception ignored){}}return out;}
 /** Distance in metres (equirectangular; accurate to well under 1% within a city). */
 public static double meters(double lat1,double lon1,double lat2,double lon2){double k=Math.cos(Math.toRadians((lat1+lat2)/2));double dx=(lon2-lon1)*k*111320,dy=(lat2-lat1)*111320;return Math.sqrt(dx*dx+dy*dy);}
 public static List<Spot> nearest(List<Spot> all,int kind,double lat,double lon,int n){
  List<Spot> m=new ArrayList<>();for(Spot x:all)if(x.kind==kind)m.add(x);
  m.sort((a,b)->Double.compare(meters(lat,lon,a.lat,a.lon),meters(lat,lon,b.lat,b.lon)));return m.size()>n?new ArrayList<>(m.subList(0,n)):m;
 }
 public static String distance(double m,String metre,String km){return m<1000?Math.round(m/10)*10+" "+metre:String.format(Locale.ROOT,"%.1f ",m/1000)+km;}
}
