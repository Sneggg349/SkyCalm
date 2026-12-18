package ua.skycalm.app;
import org.json.*;
import java.io.IOException;
public final class AlertData {
 public int state;public String causes="";
 /** Official start of the current state (Kyiv local "yyyy-MM-dd HH:mm:ss"), 0 if absent or implausible. */
 public long since;
 public static AlertData parse(String body,long responseDate,long ageSeconds,long now)throws Exception {
  if(responseDate==0||ageSeconds>120||ageSeconds<0||!Engine.fresh(responseDate,now,Engine.STATUS_TTL))throw new IOException("Ответ устарел или неверное время телефона");
  JSONObject current=new JSONObject(body).getJSONObject("current");Object raw=current.get("state");
  if(!(raw instanceof Number))throw new IOException("Неизвестный формат статуса");
  double value=((Number)raw).doubleValue();if(value!=0&&value!=1)throw new IOException("Неизвестный статус");
  AlertData a=new AlertData();a.state=(int)value;JSONArray ca=current.getJSONArray("causes");
  if(a.state==0&&ca.length()>0)throw new IOException("Противоречивый ответ городского API");
  for(int i=0;i<ca.length();i++)a.causes+=(i==0?"":", ")+ca.getString(i);
  a.since=since(current.optString("created_at",""),now);
  return a;
 }
 static long since(String raw,long now){
  try{long t=java.time.LocalDateTime.parse(raw.replace(' ','T')).atZone(java.time.ZoneId.of("Europe/Kyiv")).toInstant().toEpochMilli();return t>now+60_000L?0:t;}catch(Exception e){return 0;}
 }
}
