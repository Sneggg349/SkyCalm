package ua.skycalm.app;
import org.json.*;
import java.util.*;

/**
 * Alerts this device itself observed for one place. Only valid official snapshots are recorded.
 * Start/end are observation times, so the real start may be earlier (up to one check interval, or more
 * if the phone was not checking). A span is marked "partial" when the alert was already on at the first
 * observation or after a long gap, because then the real start is unknown.
 */
public final class AlertHistory {
 public static final long KEEP=7L*24*3600_000L,GAP=30L*60_000L;
 public static final class Span {public long start,end;public boolean partial;public boolean open(){return end==0;}}
 public static final class Stats {public int count;public long total;public boolean active;}

 public static List<Span> spans(String json){
  List<Span> out=new ArrayList<>();
  try{JSONArray a=new JSONObject(json==null||json.isEmpty()?"{}":json).optJSONArray("spans");if(a!=null)for(int i=0;i<a.length();i++){JSONObject o=a.getJSONObject(i);Span s=new Span();s.start=o.getLong("s");s.end=o.optLong("e",0);s.partial=o.optBoolean("p");out.add(s);}}catch(Exception ignored){}
  return out;
 }
 /** Returns the updated history after one valid observation of state (0 or 1) at time `when`. */
 public static String record(String json,int state,long when){
  if(state!=0&&state!=1)return json==null?"":json;
  JSONObject j;try{j=new JSONObject(json==null||json.isEmpty()?"{}":json);}catch(Exception e){j=new JSONObject();}
  int last=j.optInt("last",-1);long seen=j.optLong("seen",0);
  if(seen>0&&when<seen)return j.toString(); // clock moved back: ignore, never rewrite history
  List<Span> list=spans(j.toString());Span open=list.isEmpty()||!list.get(list.size()-1).open()?null:list.get(list.size()-1);
  boolean gap=seen==0||when-seen>GAP;
  if(state==1&&open==null){Span s=new Span();s.start=when;s.partial=last!=0||gap;list.add(s);}
  if(state==0&&open!=null)open.end=gap?seen:when; // after a long gap we only know it was still on at `seen`
  if(state==1&&open!=null&&gap){open.end=seen;Span s=new Span();s.start=when;s.partial=true;list.add(s);}
  JSONArray a=new JSONArray();
  try{
   if(!j.has("first"))j.put("first",seen==0?when:seen);
   if(seen>0&&gap){JSONArray g=j.optJSONArray("gaps"),k=new JSONArray();if(g!=null)for(int i=0;i<g.length();i++)if(g.getJSONArray(i).getLong(1)>=when-KEEP)k.put(g.getJSONArray(i));k.put(new JSONArray().put(seen).put(when));j.put("gaps",k);}
   for(Span s:list){if(!s.open()&&s.end<when-KEEP)continue;JSONObject o=new JSONObject().put("s",s.start).put("p",s.partial);if(!s.open())o.put("e",s.end);a.put(o);}
   j.put("spans",a).put("last",state).put("seen",when);
  }catch(JSONException ignored){}
  return j.toString();
 }
 /**
  * Official Kyiv history (kyiv.digital /air-alert/history, newest first, created_at in Kyiv time) converted to the same
  * stored format, with causes per span. Only the last 8 days are kept. `seen` is the fetch time.
  */
 public static String fromKyiv(String body,long now)throws JSONException{
  JSONArray items=new JSONObject(body).getJSONArray("items");List<long[]> marks=new ArrayList<>();List<String> causes=new ArrayList<>();
  long from=now-8L*24*3600_000L;
  for(int i=items.length()-1;i>=0;i--){JSONObject o=items.getJSONObject(i);long t=AlertData.since(o.optString("created_at",""),now);if(t==0)continue;
   Object st=o.opt("state");if(!(st instanceof Number))continue;int s=((Number)st).intValue();if(s!=0&&s!=1)continue;
   JSONArray ca=o.optJSONArray("causes");StringBuilder cs=new StringBuilder();if(ca!=null)for(int k=0;k<ca.length();k++){if(k>0)cs.append(", ");cs.append(ca.optString(k));}
   marks.add(new long[]{t,s});causes.add(cs.toString());}
  JSONArray spans=new JSONArray();long[] open=null;String openCause="";
  for(int i=0;i<marks.size();i++){long[] m=marks.get(i);
   if(m[1]==1&&open==null){open=m;openCause=causes.get(i);}
   else if(m[1]==1&&open!=null&&!causes.get(i).isEmpty())openCause=causes.get(i);
   else if(m[1]==0&&open!=null){if(m[0]>=from)spans.put(new JSONObject().put("s",open[0]).put("e",m[0]).put("p",false).put("c",openCause));open=null;}}
  if(open!=null)spans.put(new JSONObject().put("s",open[0]).put("p",false).put("c",openCause));
  return new JSONObject().put("spans",spans).put("seen",now).put("official",true).toString();
 }
 /** Parts of [from,now] when nobody was watching: silence there is not calm. The city's official list has no such parts while it is fresh. */
 public static List<long[]> unwatched(String json,long from,long now){
  List<long[]> out=new ArrayList<>();JSONObject j;try{j=new JSONObject(json==null||json.isEmpty()?"{}":json);}catch(Exception e){j=new JSONObject();}
  long seen=j.optLong("seen",0);if(seen==0){out.add(new long[]{from,now});return out;}
  if(!j.optBoolean("official")){
   long first=j.optLong("first",seen);if(first>from)out.add(new long[]{from,Math.min(first,now)});
   JSONArray g=j.optJSONArray("gaps");if(g!=null)for(int i=0;i<g.length();i++){JSONArray x=g.optJSONArray(i);if(x==null)continue;long a=Math.max(from,x.optLong(0)),b=Math.min(now,x.optLong(1));if(b>a)out.add(new long[]{a,b});}}
  if(now-seen>GAP)out.add(new long[]{Math.max(from,seen),now});
  return out;
 }
 public static long total(List<long[]> parts){long t=0;for(long[] x:parts)t+=Math.max(0,x[1]-x[0]);return t;}
 public static String cause(String json,long start){
  try{JSONArray a=new JSONObject(json).optJSONArray("spans");if(a!=null)for(int i=0;i<a.length();i++){JSONObject o=a.getJSONObject(i);if(o.getLong("s")==start)return o.optString("c","");}}catch(Exception ignored){}
  return "";
 }
 public static boolean official(String json){try{return new JSONObject(json==null||json.isEmpty()?"{}":json).optBoolean("official");}catch(Exception e){return false;}}
 public static long seen(String json){try{return new JSONObject(json==null||json.isEmpty()?"{}":json).optLong("seen",0);}catch(Exception e){return 0;}}
 /** An open span only extends to "now" while observations are recent; otherwise it stops at the last check. */
 public static long end(Span s,long seen,long now){return s.open()?(now-seen>GAP?seen:now):s.end;}
 public static Stats stats(List<Span> list,long seen,long from,long now){
  Stats st=new Stats();
  for(Span s:list){long end=end(s,seen,now);if(end<from||s.start>now)continue;st.count++;st.total+=Math.max(0,Math.min(end,now)-Math.max(s.start,from));if(s.open()&&now-seen<=GAP)st.active=true;}
  return st;
 }
}
