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
 /** Earliest official start among AIR alerts covering the selected ids; 0 if unknown or implausible. */
 public static long since(String body,List<String> selected,long date,long age,long now)throws Exception{
  JSONArray records=records(body,date,age,now);long best=0;
  for(int i=0;i<records.length();i++){JSONArray active=records.getJSONObject(i).getJSONArray("activeAlerts");
   for(int k=0;k<active.length();k++){JSONObject a=active.getJSONObject(k);if(!a.getString("type").equals("AIR")||!selected.contains(a.getString("regionId")))continue;
    long t=time(a.optString("lastUpdate",""));JSONArray lv=a.optJSONArray("activeAlertLevels");if(lv!=null)for(int j=0;j<lv.length();j++){long x=time(lv.getJSONObject(j).optString("createdAt",""));if(x>0&&(t==0||x<t))t=x;}
    if(t>0&&t<=now+60_000L&&(best==0||t<best))best=t;}}
  return best;
 }
 static long time(String iso){try{return java.time.Instant.parse(iso).toEpochMilli();}catch(Exception e){return 0;}}
 public static int state(String body,List<String> selected,long date,long age,long now)throws Exception{
  if(selected.isEmpty())throw new IOException("Ответ устарел или неверное время телефона");
  for(String id:active(body,date,age,now))if(selected.contains(id))return 1;
  return 0;
 }
}
