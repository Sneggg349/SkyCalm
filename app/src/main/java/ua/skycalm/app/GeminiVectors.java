package ua.skycalm.app;
import android.content.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

/**
 * Optional Gemini-assisted extraction of unofficial flight vectors from recent monitoring posts.
 * Disabled by default; requires the user's own API key from Settings. Every returned item is checked
 * against the real source post text (exact quote substring) so Gemini cannot invent targets or routes.
 */
public final class GeminiVectors {
 private static final String ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent";
 private static final long MIN_INTERVAL_MS = 60_000L;
 private static final ExecutorService WORK = Executors.newSingleThreadExecutor();
 private static volatile boolean running;

 public static boolean on(Context c){return Repo.prefs(c).getBoolean("aiOn",false);}
 public static String key(Context c){return Repo.prefs(c).getString("aiKey","").trim();}
 public static boolean enabled(Context c){return on(c)&&!key(c).isEmpty();}

 public static void save(Context c,boolean enabled,String apiKey){
  SharedPreferences.Editor e=Repo.prefs(c).edit().putBoolean("aiOn",enabled).putString("aiKey",apiKey==null?"":apiKey.trim());
  if(!enabled||apiKey==null||apiKey.trim().isEmpty()){e.remove("aiCache").remove("aiCacheAt").remove("aiHash");}
  e.apply();
 }

 public static void clearCache(Context c){
  Repo.prefs(c).edit().remove("aiCache").remove("aiCacheAt").remove("aiHash").apply();
 }

 public static List<Vectors.Item> cached(Context c,long now){
  SharedPreferences p=Repo.prefs(c);
  long at=p.getLong("aiCacheAt",0);
  if(!enabled(c)||at<=0||now-at>Vectors.MAX_AGE_MS)return Collections.emptyList();
  String raw=p.getString("aiCache","");
  if(raw.isEmpty())return Collections.emptyList();
  List<Vectors.Item> out=new ArrayList<>();
  try{
   JSONArray arr=new JSONArray(raw);
   for(int i=0;i<arr.length();i++){
    JSONObject o=arr.getJSONObject(i);
    long time=o.optLong("time",at);
    if(now-time>Vectors.MAX_AGE_MS)continue;
    out.add(new Vectors.Item(o.optString("target",""),"",o.optString("to",""),o.optString("source",""),o.optString("quote",""),time,o.optInt("bearing",-1)));
   }
  }catch(Exception ignored){}
  return out;
 }

 /** Runs asynchronously only when enabled, key is set, fresh posts changed, and cooldown passed. */
 public static void analyzeIfNeeded(Context context,List<Engine.Post> posts){
  if(!enabled(context)||posts==null||posts.isEmpty()||running)return;
  final Context c=context.getApplicationContext();
  final long now=System.currentTimeMillis();
  List<Engine.Post> fresh=new ArrayList<>();
  StringBuilder sig=new StringBuilder();
  for(Engine.Post p:posts){
   if(p==null||p.text==null||p.text.trim().isEmpty())continue;
   if(p.time<=0||now-p.time>Vectors.MAX_AGE_MS)continue;
   fresh.add(p);
   sig.append(p.source).append(':').append(p.id).append(';');
   if(fresh.size()>=8)break;
  }
  if(fresh.isEmpty())return;
  final int hash=sig.toString().hashCode();
  SharedPreferences prefs=Repo.prefs(c);
  if(hash==prefs.getInt("aiHash",0)&&now-prefs.getLong("aiCacheAt",0)<Vectors.MAX_AGE_MS)return;
  if(now-prefs.getLong("aiLastTry",0)<MIN_INTERVAL_MS)return;
  final String apiKey=key(c);
  running=true;
  prefs.edit().putLong("aiLastTry",now).apply();
  WORK.execute(()->{
   HttpURLConnection conn=null;
   try{
    String prompt=buildPrompt(fresh);
    JSONObject body=new JSONObject()
     .put("contents",new JSONArray().put(new JSONObject().put("parts",new JSONArray().put(new JSONObject().put("text",prompt)))))
     .put("generationConfig",new JSONObject().put("temperature",0).put("responseMimeType","application/json"));
    conn=(HttpURLConnection)new URL(ENDPOINT).openConnection();
    conn.setRequestMethod("POST");conn.setConnectTimeout(5000);conn.setReadTimeout(9000);
    conn.setDoOutput(true);conn.setUseCaches(false);
    conn.setRequestProperty("Content-Type","application/json");
    conn.setRequestProperty("x-goog-api-key",apiKey);
    try(OutputStream out=conn.getOutputStream()){out.write(body.toString().getBytes(StandardCharsets.UTF_8));}
    if(conn.getResponseCode()!=200)return;
    ByteArrayOutputStream bytes=new ByteArrayOutputStream();
    try(InputStream in=conn.getInputStream()){byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1){bytes.write(buf,0,n);if(bytes.size()>200_000)return;}}
    JSONObject resp=new JSONObject(bytes.toString("UTF-8"));
    String text=resp.getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text");
    List<Vectors.Item> items=parseAndVerify(text,fresh,now);
    JSONArray saveArr=new JSONArray();
    for(Vectors.Item it:items)saveArr.put(new JSONObject().put("target",it.target).put("to",it.to).put("source",it.source).put("quote",it.quote).put("time",it.time).put("bearing",it.bearing));
    Repo.prefs(c).edit().putString("aiCache",saveArr.toString()).putLong("aiCacheAt",System.currentTimeMillis()).putInt("aiHash",hash).apply();
   }catch(Exception ignored){
   }finally{if(conn!=null)conn.disconnect();running=false;}
  });
 }

 private static String buildPrompt(List<Engine.Post> posts){
  StringBuilder b=new StringBuilder();
  b.append("Extract ONLY explicitly stated active aerial threat flight vectors from these Ukrainian monitoring posts. ");
  b.append("Ignore all-clear/shot-down/no-threat posts. Do NOT guess or invent anything. ");
  b.append("Return a JSON array (max 3 items) where each object has: ");
  b.append("{\"target\":\"drone|missile|ballistic|kab\",\"to\":\"city/place\",\"bearing\":0-359 or -1,\"source\":\"channel\",\"quote\":\"exact short substring from the post\"}. ");
  b.append("If there are no active vectors, return []. Posts:\n");
  for(Engine.Post p:posts){
   String txt=p.text.replaceAll("\\s+"," ").trim();
   if(txt.length()>400)txt=txt.substring(0,400);
   b.append("[@").append(p.source).append("] ").append(txt).append("\n");
  }
  return b.toString();
 }

 /** Parses Gemini JSON output and rejects any entry whose quote does not appear in a real input post. */
 public static List<Vectors.Item> parseAndVerify(String rawText,List<Engine.Post> posts,long now){
  if(rawText==null||posts==null||posts.isEmpty())return Collections.emptyList();
  String clean=rawText.trim();
  if(clean.startsWith("```")){
   int nl=clean.indexOf('\n');if(nl>=0)clean=clean.substring(nl+1);
   if(clean.endsWith("```"))clean=clean.substring(0,clean.length()-3).trim();
  }
  int start=clean.indexOf('['),end=clean.lastIndexOf(']');
  if(start<0||end<=start)return Collections.emptyList();
  List<Vectors.Item> out=new ArrayList<>();
  try{
   JSONArray arr=new JSONArray(clean.substring(start,end+1));
   for(int i=0;i<arr.length()&&out.size()<Vectors.MAX_ITEMS;i++){
    JSONObject o=arr.optJSONObject(i);if(o==null)continue;
    String quote=norm(o.optString("quote",""));
    if(quote.length()<4)continue;
    Engine.Post match=findMatch(quote,posts);
    if(match==null)continue; // Reject hallucinated or unsupported entries.
    String target=o.optString("target","").trim().toLowerCase(Locale.ROOT);
    if(!target.equals("drone")&&!target.equals("missile")&&!target.equals("ballistic")&&!target.equals("kab"))target="";
    String to=o.optString("to","").trim();
    int bearing=o.optInt("bearing",-1);
    if(bearing<0||bearing>=360)bearing=-1;
    if(to.isEmpty()&&bearing<0)continue;
    String src=match.source==null?"":match.source;
    String shown=o.optString("quote","").trim();
    if(shown.length()>110)shown=shown.substring(0,107).trim()+"…";
    out.add(new Vectors.Item(target,"",to,src,shown,match.time>0?match.time:now,bearing));
   }
  }catch(Exception ignored){}
  return out;
 }

 private static Engine.Post findMatch(String normQuote,List<Engine.Post> posts){
  for(Engine.Post p:posts){
   if(p!=null&&p.text!=null&&norm(p.text).contains(normQuote))return p;
  }
  return null;
 }

 private static String norm(String s){
  return s==null?"":s.toLowerCase(Locale.ROOT).replaceAll("\\s+"," ").trim();
 }
}
