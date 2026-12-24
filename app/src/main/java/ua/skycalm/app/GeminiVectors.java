package ua.skycalm.app;
import android.content.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

/**
 * Optional Gemini-assisted analysis of monitoring posts (disabled by default; user's own API key):
 * 1) Flight vectors with optional district/suburb proximity flag (`near`).
 * 2) Short utility digests (power / heat / water) from long official utility posts.
 * 3) Smart duplicate grouping across channels (with deterministic token similarity even without Gemini).
 *
 * Every Gemini-returned item is verified against a real substring quote from the source post so nothing is invented.
 */
public final class GeminiVectors {
 private static final String BASE = "https://generativelanguage.googleapis.com/v1beta/models";
 private static final String[] MODELS = {"gemini-2.5-flash-lite","gemini-2.5-flash","gemini-flash-latest","gemini-3.8-flash","gemini-3.6-flash"};
 private static final long MIN_INTERVAL_MS = 60_000L;
 private static final long UTIL_INTERVAL_MS = 5 * 60_000L;
 private static final long UTIL_MAX_AGE_MS = 6 * 3600_000L;
 private static final long DUP_WINDOW_MS = 10 * 60_000L;
 private static final ExecutorService WORK = Executors.newSingleThreadExecutor();
 private static volatile boolean running, runningUtil;

 public static final class UtilityNote {
  public final String topic, summary, source, quote;
  public final long time;
  UtilityNote(String topic,String summary,String source,String quote,long time){
   this.topic=topic;this.summary=summary;this.source=source;this.quote=quote;this.time=time;
  }
 }

 public static boolean on(Context c){return Repo.prefs(c).getBoolean("aiOn",false);}
 public static String key(Context c){return Repo.prefs(c).getString("aiKey","").trim();}
 public static boolean enabled(Context c){return on(c)&&!key(c).isEmpty();}

 public static void save(Context c,boolean enabled,String apiKey){
  String k=apiKey==null?"":apiKey.trim();
  String old=key(c);
  SharedPreferences.Editor e=Repo.prefs(c).edit().putBoolean("aiOn",enabled).putString("aiKey",k);
  if(!enabled||k.isEmpty()||!k.equals(old)){
   e.remove("aiCache").remove("aiCacheAt").remove("aiHash").remove("aiUtilCache").remove("aiUtilAt").remove("aiUtilHash").remove("aiLastStatus").remove("aiLastHttp").remove("aiLastErr").remove("aiLastOkAt");
  }
  e.apply();
 }

 public static void clearCache(Context c){
  Repo.prefs(c).edit().remove("aiCache").remove("aiCacheAt").remove("aiHash").remove("aiUtilCache").remove("aiUtilAt").remove("aiUtilHash").remove("aiLastStatus").remove("aiLastHttp").remove("aiLastErr").remove("aiLastOkAt").apply();
 }

 public static String lastStatus(Context c){return Repo.prefs(c).getString("aiLastStatus","");}
 public static int lastHttp(Context c){return Repo.prefs(c).getInt("aiLastHttp",0);}
 public static String lastErr(Context c){return Repo.prefs(c).getString("aiLastErr","");}
 public static long lastOkAt(Context c){return Repo.prefs(c).getLong("aiLastOkAt",0);}

 static void recordOk(Context c){
  Repo.prefs(c).edit().putString("aiLastStatus","ok").putInt("aiLastHttp",200).putString("aiLastErr","").putLong("aiLastOkAt",System.currentTimeMillis()).apply();
 }
 static void recordErr(Context c,int http,String err){
  Repo.prefs(c).edit().putString("aiLastStatus","error").putInt("aiLastHttp",http).putString("aiLastErr",err==null?"":err).apply();
 }

 /** Live one-tap key check from Settings; runs off the main thread and calls `onDone(ok, http, err)` on the main thread. */
 public static void testKey(Context context,String apiKey,Result cb){
  final Context c=context.getApplicationContext();
  final String k=apiKey==null?"":apiKey.trim();
  if(k.isEmpty()){cb.done(false,0,"empty");return;}
  final android.os.Handler main=new android.os.Handler(android.os.Looper.getMainLooper());
  WORK.execute(()->{
   int[] code={0};String[] err={""};
   // Step 1: fast metadata check (proves network + valid key without waiting for model inference).
   String live=discoverModel(k,code,err);
   if(live==null){
    recordErr(c,code[0],err[0]);
    main.post(()->cb.done(false,code[0],err[0]));
    return;
   }
   Repo.prefs(c).edit().putString("aiModel",live).apply();
   // Step 2: light generateContent ping on the discovered live model.
   String text=callGemini(c,k,"Reply with exactly []",code,err);
   if(text!=null){recordOk(c);main.post(()->cb.done(true,200,""));}
   else{recordErr(c,code[0],err[0]);main.post(()->cb.done(false,code[0],err[0]));}
  });
 }
 public interface Result { void done(boolean ok,int http,String err); }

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
    out.add(new Vectors.Item(o.optString("target",""),"",o.optString("to",""),o.optString("source",""),o.optString("quote",""),time,o.optInt("bearing",-1),o.optBoolean("near",false),o.optBoolean("course",false)));
   }
  }catch(Exception ignored){}
  return out;
 }

 public static List<UtilityNote> cachedUtility(Context c,long now){
  SharedPreferences p=Repo.prefs(c);
  long at=p.getLong("aiUtilAt",0);
  if(!enabled(c)||at<=0||now-at>UTIL_MAX_AGE_MS)return Collections.emptyList();
  String raw=p.getString("aiUtilCache","");
  if(raw.isEmpty())return Collections.emptyList();
  List<UtilityNote> out=new ArrayList<>();
  try{
   JSONArray arr=new JSONArray(raw);
   for(int i=0;i<arr.length();i++){
    JSONObject o=arr.getJSONObject(i);
    long time=o.optLong("time",at);
    if(now-time>UTIL_MAX_AGE_MS)continue;
    out.add(new UtilityNote(o.optString("topic","other"),o.optString("summary",""),o.optString("source",""),o.optString("quote",""),time));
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
  final Place place=Place.current(c);
  final String district=prefs.getString("district","").trim();
  final String area=place.label()+(district.isEmpty()?"":", "+district);
  running=true;
  prefs.edit().putLong("aiLastTry",now).apply();
  WORK.execute(()->{
   try{
    int[] code={0};String[] err={""};
    String text=callGemini(c,apiKey,buildPrompt(fresh,area),code,err);
    if(text==null){recordErr(c,code[0],err[0]);return;}
    recordOk(c);
    List<Vectors.Item> items=verifyNear(c,parseAndVerify(text,fresh,now));
    JSONArray saveArr=new JSONArray();
    for(Vectors.Item it:items)saveArr.put(new JSONObject().put("target",it.target).put("to",it.to).put("source",it.source).put("quote",it.quote).put("time",it.time).put("bearing",it.bearing).put("near",it.near).put("course",it.course));
    Repo.prefs(c).edit().putString("aiCache",saveArr.toString()).putLong("aiCacheAt",System.currentTimeMillis()).putInt("aiHash",hash).apply();
   }catch(Exception ex){recordErr(c,0,ex.getClass().getSimpleName());
   }finally{running=false;}
  });
 }

 /** Optional short summary of recent power / heat / water posts (max 6h old, cooldown 5 min). */
 public static void analyzeUtilityIfNeeded(Context context,List<Engine.Post> posts){
  if(!enabled(context)||posts==null||posts.isEmpty()||runningUtil)return;
  final Context c=context.getApplicationContext();
  final long now=System.currentTimeMillis();
  List<Engine.Post> fresh=new ArrayList<>();
  StringBuilder sig=new StringBuilder();
  for(Engine.Post p:posts){
   if(p==null||p.text==null||p.text.trim().length()<25)continue;
   if(p.time<=0||now-p.time>UTIL_MAX_AGE_MS)continue;
   if(!isUtility(p.text))continue;
   fresh.add(p);
   sig.append(p.source).append(':').append(p.id).append(';');
   if(fresh.size()>=6)break;
  }
  if(fresh.isEmpty())return;
  final int hash=sig.toString().hashCode();
  SharedPreferences prefs=Repo.prefs(c);
  if(hash==prefs.getInt("aiUtilHash",0)&&now-prefs.getLong("aiUtilAt",0)<UTIL_MAX_AGE_MS)return;
  if(now-prefs.getLong("aiUtilLastTry",0)<UTIL_INTERVAL_MS)return;
  final String apiKey=key(c);
  final String area=Place.current(c).label();
  runningUtil=true;
  prefs.edit().putLong("aiUtilLastTry",now).apply();
  WORK.execute(()->{
   try{
    int[] code={0};String[] err={""};
    String text=callGemini(c,apiKey,buildUtilityPrompt(fresh,area),code,err);
    if(text==null){recordErr(c,code[0],err[0]);return;}
    recordOk(c);
    List<UtilityNote> notes=parseUtilityAndVerify(text,fresh,now);
    JSONArray arr=new JSONArray();
    for(UtilityNote n:notes)arr.put(new JSONObject().put("topic",n.topic).put("summary",n.summary).put("source",n.source).put("quote",n.quote).put("time",n.time));
    Repo.prefs(c).edit().putString("aiUtilCache",arr.toString()).putLong("aiUtilAt",System.currentTimeMillis()).putInt("aiUtilHash",hash).apply();
   }catch(Exception ex){recordErr(c,0,ex.getClass().getSimpleName());
   }finally{runningUtil=false;}
  });
 }

 private static boolean isUtility(String s){
  String x=s.toLowerCase(Locale.ROOT);
  return x.contains("світл")||x.contains("свет")||x.contains("відключ")||x.contains("отключ")||x.contains("графік")||x.contains("график")
   ||x.contains("електро")||x.contains("электро")||x.contains("водо")||x.contains("воду")||x.contains("тепл")||x.contains("опален")||x.contains("отоплен");
 }

 private static String callGemini(Context c,String apiKey,String prompt,int[] outCode,String[] outErr){
  List<String> order=new ArrayList<>();
  String saved=Repo.prefs(c).getString("aiModel","");
  if(!saved.isEmpty())order.add(saved);
  for(String m:MODELS)if(!order.contains(m))order.add(m);
  String body;
  try{
   body=new JSONObject()
    .put("contents",new JSONArray().put(new JSONObject().put("parts",new JSONArray().put(new JSONObject().put("text",prompt)))))
    .put("generationConfig",new JSONObject().put("temperature",0).put("maxOutputTokens",512).put("responseMimeType","application/json")).toString();
  }catch(Exception ex){outErr[0]=ex.getClass().getSimpleName();return null;}
  for(String model:order){
   String res=callModel(apiKey,model,body,outCode,outErr);
   if(res!=null){Repo.prefs(c).edit().putString("aiModel",model).apply();return res;}
   if(outCode[0]!=404)return null;
  }
  // All known aliases returned 404: ask Google's /v1beta/models list for a live generateContent flash model.
  int[] dc={0};String[] de={""};
  String live=discoverModel(apiKey,dc,de);
  if(live!=null&&!order.contains(live)){
   String res=callModel(apiKey,live,body,outCode,outErr);
   if(res!=null){Repo.prefs(c).edit().putString("aiModel",live).apply();return res;}
  }
  return null;
 }

 private static String callModel(String apiKey,String model,String body,int[] outCode,String[] outErr){
  HttpURLConnection conn=null;
  try{
   conn=(HttpURLConnection)new URL(BASE+"/"+model+":generateContent").openConnection();
   conn.setRequestMethod("POST");conn.setConnectTimeout(10000);conn.setReadTimeout(20000);
   conn.setDoOutput(true);conn.setUseCaches(false);
   conn.setRequestProperty("Content-Type","application/json");
   conn.setRequestProperty("x-goog-api-key",apiKey);
   try(OutputStream out=conn.getOutputStream()){out.write(body.getBytes(StandardCharsets.UTF_8));}
   int code=conn.getResponseCode();
   outCode[0]=code;
   if(code!=200){outErr[0]="HTTP "+code+" ("+model+")";return null;}
   ByteArrayOutputStream bytes=new ByteArrayOutputStream();
   try(InputStream in=conn.getInputStream()){byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1){bytes.write(buf,0,n);if(bytes.size()>200_000){outErr[0]="too large";return null;}}}
   JSONObject resp=new JSONObject(bytes.toString("UTF-8"));
   return resp.getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text");
  }catch(Exception ex){outCode[0]=0;outErr[0]=ex.getClass().getSimpleName()+" ("+model+")";return null;
  }finally{if(conn!=null)conn.disconnect();}
 }

 private static String discoverModel(String apiKey,int[] outCode,String[] outErr){
  HttpURLConnection conn=null;
  try{
   conn=(HttpURLConnection)new URL(BASE).openConnection();
   conn.setRequestMethod("GET");conn.setConnectTimeout(8000);conn.setReadTimeout(10000);
   conn.setUseCaches(false);conn.setRequestProperty("x-goog-api-key",apiKey);
   int code=conn.getResponseCode();
   outCode[0]=code;
   if(code!=200){outErr[0]="HTTP "+code+" (models)";return null;}
   ByteArrayOutputStream bytes=new ByteArrayOutputStream();
   try(InputStream in=conn.getInputStream()){byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1){bytes.write(buf,0,n);if(bytes.size()>500_000){outErr[0]="too large (models)";return null;}}}
   JSONArray models=new JSONObject(bytes.toString("UTF-8")).optJSONArray("models");
   if(models==null){outErr[0]="no models list";return null;}
   String fallback=null;
   for(int i=0;i<models.length();i++){
    JSONObject m=models.optJSONObject(i);if(m==null)continue;
    String name=m.optString("name","");
    if(name.startsWith("models/"))name=name.substring(7);
    JSONArray methods=m.optJSONArray("supportedGenerationMethods");
    boolean ok=false;if(methods!=null)for(int j=0;j<methods.length();j++)if("generateContent".equals(methods.optString(j)))ok=true;
    if(!ok||name.isEmpty())continue;
    if(name.contains("flash-lite")&&!name.contains("image")&&!name.contains("tts")&&!name.contains("audio"))return name;
    if(fallback==null&&name.contains("flash")&&!name.contains("image")&&!name.contains("tts")&&!name.contains("audio"))fallback=name;
    if(fallback==null&&name.startsWith("gemini-"))fallback=name;
   }
   if(fallback==null)outErr[0]="no flash model";
   return fallback;
  }catch(Exception ex){outCode[0]=0;outErr[0]=ex.getClass().getSimpleName()+" (models)";return null;
  }finally{if(conn!=null)conn.disconnect();}
 }

 private static String buildPrompt(List<Engine.Post> posts,String area){
  StringBuilder b=new StringBuilder();
  b.append("Extract ONLY explicitly stated active aerial threat flight vectors from these Ukrainian monitoring posts. ");
  b.append("Ignore all-clear/shot-down/no-threat posts. Do NOT guess or invent anything. ");
  b.append("User location: ").append(area).append(". Set \"near\":true ONLY if the post mentions this city, district, bank, highway, or adjacent suburb. ");
  b.append("Return a JSON array (max 3 items) where each object has: ");
  b.append("{\"target\":\"drone|missile|ballistic|kab\",\"to\":\"city/place\",\"bearing\":compass direction of travel 0-359 or -1,\"near\":true|false,\"source\":\"channel\",\"quote\":\"exact short substring from the post\"}. ");
  b.append("If there are no active vectors, return []. Posts:\n");
  for(Engine.Post p:posts){
   String txt=p.text.replaceAll("\\s+"," ").trim();
   if(txt.length()>400)txt=txt.substring(0,400);
   b.append("[@").append(p.source).append("] ").append(txt).append("\n");
  }
  return b.toString();
 }

 private static String buildUtilityPrompt(List<Engine.Post> posts,String area){
  StringBuilder b=new StringBuilder();
  b.append("Summarize ONLY key facts (when, who, how long) about power, heat, or water outages/schedules from these posts. ");
  b.append("Do NOT invent numbers or times. User location: ").append(area).append(". ");
  b.append("Return a JSON array (max 3 items): {\"topic\":\"power|water|heat|other\",\"summary\":\"1 short sentence in Ukrainian\",\"quote\":\"exact short substring from the post\"}. ");
  b.append("If nothing concrete is stated, return []. Posts:\n");
  for(Engine.Post p:posts){
   String txt=p.text.replaceAll("\\s+"," ").trim();
   if(txt.length()>500)txt=txt.substring(0,500);
   b.append("[@").append(p.source).append("] ").append(txt).append("\n");
  }
  return b.toString();
 }

 private static String unwrapJsonArray(String rawText){
  if(rawText==null)return null;
  String clean=rawText.trim();
  if(clean.startsWith("```")){
   int nl=clean.indexOf('\n');if(nl>=0)clean=clean.substring(nl+1);
   if(clean.endsWith("```"))clean=clean.substring(0,clean.length()-3).trim();
  }
  int start=clean.indexOf('['),end=clean.lastIndexOf(']');
  if(start<0||end<=start)return null;
  return clean.substring(start,end+1);
 }

 /** Parses Gemini vector JSON and rejects any entry whose quote does not appear in a real input post. */
 public static List<Vectors.Item> parseAndVerify(String rawText,List<Engine.Post> posts,long now){
  if(posts==null||posts.isEmpty())return Collections.emptyList();
  String json=unwrapJsonArray(rawText);if(json==null)return Collections.emptyList();
  List<Vectors.Item> out=new ArrayList<>();
  try{
   JSONArray arr=new JSONArray(json);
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
    // The quote decides, not the model: a stated direction wins, an unsupported one or an unnamed destination is dropped.
    String said=o.optString("quote","");Vectors.Heading h=Vectors.heading(said);
    if(h!=null)bearing=h.degrees;else if(!MapVectors.route(said))bearing=-1;
    if(Vectors.isDirection(to)||!to.isEmpty()&&!MapVectors.names(match.text,to))to="";
    if(to.isEmpty()&&bearing<0)continue;
    String src=match.source==null?"":match.source;
    String shown=o.optString("quote","").trim();
    if(shown.length()>110)shown=shown.substring(0,107).trim()+"…";
    out.add(new Vectors.Item(target,"",to,src,shown,match.time>0?match.time:now,bearing,o.optBoolean("near",false),h!=null&&h.course));
   }
  }catch(Exception ignored){}
  return out;
 }

 /** "Near you" stays only when the quote itself names the chosen community (in Kyiv, the chosen district). */
 static List<Vectors.Item> verifyNear(Context c,List<Vectors.Item> items){
  List<Vectors.Item> out=new ArrayList<>();
  for(Vectors.Item it:items)out.add(!it.near||Place.local(c,new Engine.Post(it.source,"0",it.quote,it.time))?it:new Vectors.Item(it.target,it.from,it.to,it.source,it.quote,it.time,it.bearing,false,it.course));
  return out;
 }

 /** Parses Gemini utility summaries and rejects any entry whose quote does not appear in a real input post. */
 public static List<UtilityNote> parseUtilityAndVerify(String rawText,List<Engine.Post> posts,long now){
  if(posts==null||posts.isEmpty())return Collections.emptyList();
  String json=unwrapJsonArray(rawText);if(json==null)return Collections.emptyList();
  List<UtilityNote> out=new ArrayList<>();
  try{
   JSONArray arr=new JSONArray(json);
   for(int i=0;i<arr.length()&&out.size()<3;i++){
    JSONObject o=arr.optJSONObject(i);if(o==null)continue;
    String quote=norm(o.optString("quote",""));
    String summary=o.optString("summary","").trim();
    if(quote.length()<4||summary.length()<4)continue;
    Engine.Post match=findMatch(quote,posts);
    if(match==null)continue; // Reject hallucinated summaries.
    String topic=o.optString("topic","other").trim().toLowerCase(Locale.ROOT);
    if(!topic.equals("power")&&!topic.equals("water")&&!topic.equals("heat"))topic="other";
    if(summary.length()>160)summary=summary.substring(0,157).trim()+"…";
    String shown=o.optString("quote","").trim();
    if(shown.length()>100)shown=shown.substring(0,97).trim()+"…";
    out.add(new UtilityNote(topic,summary,match.source==null?"":match.source,shown,match.time>0?match.time:now));
   }
  }catch(Exception ignored){}
  return out;
 }

 /** Groups exact duplicates via Engine.group, then merges paraphrased duplicates across different channels within 10 minutes. */
 public static List<List<Engine.Post>> groupSmart(List<Engine.Post> posts){
  List<List<Engine.Post>> base=Engine.group(posts);
  if(base.size()<=1)return base;
  List<List<Engine.Post>> out=new ArrayList<>();
  List<Set<String>> toks=new ArrayList<>();
  for(List<Engine.Post> g:base){
   if(g.isEmpty())continue;
   Engine.Post lead=g.get(0);
   Set<String> t=tokens(lead.text);
   int mergeIdx=-1;
   if(t.size()>=3){
    for(int i=0;i<out.size();i++){
     Engine.Post other=out.get(i).get(0);
     if(other.source.equals(lead.source))continue;
     if(Math.abs(other.time-lead.time)>DUP_WINDOW_MS)continue;
     if(jaccard(t,toks.get(i))<0.48)continue;
     boolean same=true;for(Engine.Post p:out.get(i))if(!sameEvent(p.text,lead.text)){same=false;break;}
     if(same){mergeIdx=i;break;}
    }
   }
   if(mergeIdx>=0){
    out.get(mergeIdx).addAll(g);
   }else{
    out.add(new ArrayList<>(g));
    toks.add(t);
   }
  }
  return out;
 }

 /** Similar wording is not enough: the places, threat, direction, numbers and "all clear" must agree too. */
 static boolean sameEvent(String a,String b){
  if(!places(a).equals(places(b)))return false;
  if(Vectors.NEGATION.matcher(a).find()!=Vectors.NEGATION.matcher(b).find())return false;
  String ta=Vectors.targetOf(a),tb=Vectors.targetOf(b);if(!ta.isEmpty()&&!tb.isEmpty()&&!ta.equals(tb))return false;
  Vectors.Heading ha=Vectors.heading(a),hb=Vectors.heading(b);if(ha!=null&&hb!=null&&ha.degrees!=hb.degrees)return false;
  Set<String> na=numbers(a),nb=numbers(b);return na.isEmpty()||nb.isEmpty()||na.equals(nb);
 }
 private static Set<String> numbers(String s){Set<String> out=new HashSet<>();java.util.regex.Matcher m=java.util.regex.Pattern.compile("\\d+").matcher(s);while(m.find())out.add(m.group());return out;}
 /** Known places plus other proper names (a capitalised word that does not open the text or a sentence). */
 private static Set<String> places(String s){
  Set<String> out=MapVectors.keys(s);
  java.util.regex.Matcher m=java.util.regex.Pattern.compile("\\p{Lu}[\\p{Ll}'’]{2,}").matcher(s);
  while(m.find()){int i=m.start()-1;while(i>=0&&!Character.isLetterOrDigit(s.charAt(i))&&".!?\n".indexOf(s.charAt(i))<0&&s.charAt(i)!=',')i--;
   if(i<0||".!?\n".indexOf(s.charAt(i))>=0)continue;
   String w=m.group().toLowerCase(Locale.ROOT);if(!Vectors.targetOf(w).isEmpty()||!MapVectors.keys(w).isEmpty())continue;
   out.add(w.substring(0,Math.min(4,w.length())));}
  return out;
 }

 private static Set<String> tokens(String s){
  Set<String> out=new HashSet<>();
  if(s==null)return out;
  for(String w:norm(s).split("[^\\p{L}\\p{Nd}]+")){
   if(w.length()<3)continue;
   if(w.equals("бпла")||w.equals("шахед")||w.equals("шахеди")||w.equals("shahed")||w.equals("дрон")||w.equals("дрони"))w="drone";
   else if(w.equals("курсом")||w.equals("курс")||w.equals("напрямку")||w.equals("направлении")||w.equals("прямує")||w.equals("летить")||w.equals("летит"))w="dir";
   else if(w.equals("київ")||w.equals("киев")||w.equals("києва")||w.equals("киева")||w.equals("київу"))w="kyiv";
   out.add(w);
  }
  return out;
 }

 private static double jaccard(Set<String> a,Set<String> b){
  if(a.isEmpty()||b.isEmpty())return 0;
  int inter=0;
  for(String x:a)if(b.contains(x))inter++;
  return inter/(double)(a.size()+b.size()-inter);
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
