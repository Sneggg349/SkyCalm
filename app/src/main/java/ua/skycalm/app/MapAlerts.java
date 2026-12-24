package ua.skycalm.app;
import org.json.*;import java.io.*;import java.util.*;
public final class MapAlerts {
 /** Parses the public map response after the same freshness checks used for the selected place. */
 static JSONArray records(String body,long date,long age,long now)throws Exception{
  if(date==0||age<0||age>120||!Engine.fresh(date,now,Engine.STATUS_TTL))throw new IOException("Ответ устарел или неверное время телефона");
  JSONObject root=new JSONObject(body);JSONObject index=root.getJSONObject("actionIndex");
  if(!(index.get("lastActionIndex") instanceof Number))throw new IOException("Неизвестный формат статуса");
  return root.getJSONArray("alerts");
 }
 /** Internal regionIds (oblast, district or community) that currently have an AIR alert. */
 public static Set<String> active(String body,long date,long age,long now)throws Exception{
  JSONArray records=records(body,date,age,now);Set<String> ids=new HashSet<>();
  for(int i=0;i<records.length();i++){
   JSONObject region=records.getJSONObject(i);region.getString("regionId");JSONArray active=region.getJSONArray("activeAlerts");
   for(int k=0;k<active.length();k++){JSONObject a=active.getJSONObject(k);if(a.getString("type").equals("AIR"))ids.add(a.getString("regionId"));}
  }
  return ids;
 }
 /** What the map says about one place, beyond "siren or not". */
 public static final class Look {public int state;public String level="",threats="";public final List<String> parts=new ArrayList<>();}
 /** Kharkiv and Zaporizhzhia are stored as single ids, but an alert for their district or oblast covers them too. */
 public static List<String> covering(List<String> selected){List<String> l=new ArrayList<>(selected);if(l.contains("1293"))l.addAll(Arrays.asList("22","124"));if(l.contains("564"))l.addAll(Arrays.asList("12","149"));return l;}
 /** The yellow/red levels exist since September 2026; the map marks every older alert red, which means nothing. */
 private static final long LEVELS=time("2026-09-04T00:00:00Z");
 public static Look look(String body,List<String> selected,Local towns,long date,long age,long now)throws Exception{
  Look l=new Look();l.state=state(body,selected,date,age,now);List<String> ids=covering(selected);Set<String> threats=new TreeSet<>(),parts=new LinkedHashSet<>();boolean red=false,yellow=false,plain=false;
  JSONArray records=records(body,date,age,now);
  for(int i=0;i<records.length();i++){JSONArray active=records.getJSONObject(i).getJSONArray("activeAlerts");
   for(int k=0;k<active.length();k++){JSONObject a=active.getJSONObject(k);String id=a.getString("regionId"),type=a.getString("type");boolean air=type.equals("AIR"),mine=ids.contains(id);
    if(mine&&!air)threats.add(type);
    if(!mine&&air&&towns!=null&&towns.inside(id,selected))parts.add(id);
    if(mine&&air){String level="";long at=0;JSONArray lv=a.optJSONArray("activeAlertLevels");if(lv!=null)for(int j=0;j<lv.length();j++){JSONObject o=lv.getJSONObject(j);long t=time(o.optString("createdAt",""));if(t>=at){at=t;level=o.optString("alertLevel","");}}
     if(at<LEVELS)level="";if(level.equalsIgnoreCase("Red"))red=true;else if(level.equalsIgnoreCase("Yellow"))yellow=true;else plain=true;}}}
  l.level=red?"level-red":yellow&&!plain?"level-yellow":"";l.threats=String.join(",",threats);l.parts.addAll(parts);return l;
 }
 /** Earliest official start among AIR alerts covering the selected ids; 0 if unknown or implausible. */
 public static long since(String body,List<String> selected,long date,long age,long now)throws Exception{
  selected=covering(selected);JSONArray records=records(body,date,age,now);long best=0;
  for(int i=0;i<records.length();i++){JSONArray active=records.getJSONObject(i).getJSONArray("activeAlerts");
   for(int k=0;k<active.length();k++){JSONObject a=active.getJSONObject(k);if(!a.getString("type").equals("AIR")||!selected.contains(a.getString("regionId")))continue;
    long t=time(a.optString("lastUpdate",""));JSONArray lv=a.optJSONArray("activeAlertLevels");if(lv!=null)for(int j=0;j<lv.length();j++){long x=time(lv.getJSONObject(j).optString("createdAt",""));if(x>0&&(t==0||x<t))t=x;}
    if(t>0&&t<=now+60_000L&&(best==0||t<best))best=t;}}
  return best;
 }
 static long time(String iso){try{return java.time.Instant.parse(iso).toEpochMilli();}catch(Exception e){return 0;}}
 public static int state(String body,List<String> selected,long date,long age,long now)throws Exception{
  if(selected.isEmpty())throw new IOException("Ответ устарел или неверное время телефона");
  selected=covering(selected);for(String id:active(body,date,age,now))if(selected.contains(id))return 1;
  return 0;
 }
}
