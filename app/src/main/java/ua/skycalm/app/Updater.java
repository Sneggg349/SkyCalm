package ua.skycalm.app;
import android.content.*;
import android.net.Uri;
import android.os.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

/**
 * Optional manual in-app updater backed by GitHub Releases.
 * Never downloads or installs automatically; Android enforces matching signing key on every update.
 */
public final class Updater {
 private static final ExecutorService WORK = Executors.newSingleThreadExecutor();
 public static final class Release {
  public final String version, apkUrl, name;
  public final long size;
  Release(String version,String apkUrl,String name,long size){
   this.version=version;this.apkUrl=apkUrl;this.name=name;this.size=size;
  }
 }
 public interface CheckCallback { void done(Release release,String err); }
 public interface DownloadCallback { void done(File apk,String err); }

 public static final String DEFAULT_REPO = "Sneggg349/SkyCalm";
 public static String repo(Context c){String r=Repo.prefs(c).getString("updateRepo","").trim();return r.isEmpty()?DEFAULT_REPO:r;}
 public static void saveRepo(Context c,String raw){Repo.prefs(c).edit().putString("updateRepo",normalizeRepo(raw)).apply();}

 /** Accepts "owner/repo" or "https://github.com/owner/repo(.git)/" and returns "owner/repo", or "". */
 public static String normalizeRepo(String raw){
  if(raw==null)return "";
  String s=raw.trim();
  if(s.startsWith("https://github.com/"))s=s.substring(19);
  else if(s.startsWith("http://github.com/"))s=s.substring(18);
  else if(s.startsWith("github.com/"))s=s.substring(11);
  if(s.endsWith(".git"))s=s.substring(0,s.length()-4);
  while(s.startsWith("/"))s=s.substring(1);
  while(s.endsWith("/"))s=s.substring(0,s.length()-1);
  String[] parts=s.split("/");
  if(parts.length<2)return "";
  String owner=parts[0].trim(),name=parts[1].trim();
  if(!owner.matches("[A-Za-z0-9._-]+")||!name.matches("[A-Za-z0-9._-]+"))return "";
  return owner+"/"+name;
 }

 public static String currentVersion(Context c){
  try{return c.getPackageManager().getPackageInfo(c.getPackageName(),0).versionName;}catch(Exception e){return "0";}
 }

 /** Compares dot-separated versions such as "4.10" > "4.9" and "v5.1.1" > "5.1". */
 public static int compareVersions(String a,String b){
  String[] pa=stripV(a).split("\\."),pb=stripV(b).split("\\.");
  int n=Math.max(pa.length,pb.length);
  for(int i=0;i<n;i++){
   int va=i<pa.length?parseInt(pa[i]):0;
   int vb=i<pb.length?parseInt(pb[i]):0;
   if(va!=vb)return Integer.compare(va,vb);
  }
  return 0;
 }
 private static String stripV(String s){
  if(s==null)return "0";
  s=s.trim();
  if(s.startsWith("v")||s.startsWith("V"))s=s.substring(1);
  int dash=s.indexOf('-');if(dash>=0)s=s.substring(0,dash);
  return s;
 }
 private static int parseInt(String s){try{return Integer.parseInt(s.replaceAll("[^0-9]",""));}catch(Exception e){return 0;}}

 public static Release parseRelease(String json)throws Exception{
  JSONObject o=new JSONObject(json);
  String tag=stripV(o.optString("tag_name",""));
  if(tag.isEmpty())return null;
  JSONArray assets=o.optJSONArray("assets");
  if(assets==null)return null;
  for(int i=0;i<assets.length();i++){
   JSONObject a=assets.optJSONObject(i);if(a==null)continue;
   String name=a.optString("name","");
   String url=a.optString("browser_download_url","");
   if(name.toLowerCase(Locale.ROOT).endsWith(".apk")&&url.startsWith("https://")){
    return new Release(tag,url,name,a.optLong("size",0));
   }
  }
  return null;
 }

 public static void check(Context context,String rawRepo,CheckCallback cb){
  final String repo=normalizeRepo(rawRepo);
  final Handler main=new Handler(Looper.getMainLooper());
  if(repo.isEmpty()){cb.done(null,"bad_repo");return;}
  WORK.execute(()->{
   HttpURLConnection conn=null;
   try{
    conn=(HttpURLConnection)new URL("https://api.github.com/repos/"+repo+"/releases/latest").openConnection();
    conn.setConnectTimeout(7000);conn.setReadTimeout(10000);conn.setUseCaches(false);
    conn.setRequestProperty("Accept","application/vnd.github+json");
    conn.setRequestProperty("User-Agent","SkyCalm-Updater");
    int code=conn.getResponseCode();
    if(code!=200){main.post(()->cb.done(null,"HTTP "+code));return;}
    ByteArrayOutputStream out=new ByteArrayOutputStream();
    try(InputStream in=conn.getInputStream()){byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1){out.write(buf,0,n);if(out.size()>500_000)break;}}
    Release r=parseRelease(out.toString("UTF-8"));
    if(r==null)main.post(()->cb.done(null,"no_apk"));
    else main.post(()->cb.done(r,""));
   }catch(Exception ex){
    main.post(()->cb.done(null,ex.getClass().getSimpleName()));
   }finally{if(conn!=null)conn.disconnect();}
  });
 }

 public static void downloadAndInstall(Context context,Release rel,DownloadCallback cb){
  final Context c=context.getApplicationContext();
  final Handler main=new Handler(Looper.getMainLooper());
  WORK.execute(()->{
   HttpURLConnection conn=null;
   try{
    File dir=new File(c.getCacheDir(),"updates");
    if(!dir.exists()&&!dir.mkdirs()){main.post(()->cb.done(null,"mkdir"));return;}
    File[] old=dir.listFiles();if(old!=null)for(File f:old)f.delete();
    String safeName="SkyCalm-"+rel.version.replaceAll("[^0-9A-Za-z._-]","")+".apk";
    File target=new File(dir,safeName);
    conn=(HttpURLConnection)new URL(rel.apkUrl).openConnection();
    conn.setInstanceFollowRedirects(true);
    conn.setConnectTimeout(10000);conn.setReadTimeout(30000);conn.setUseCaches(false);
    conn.setRequestProperty("User-Agent","SkyCalm-Updater");
    int code=conn.getResponseCode();
    if(code!=200){main.post(()->cb.done(null,"HTTP "+code));return;}
    try(InputStream in=conn.getInputStream();OutputStream out=new FileOutputStream(target)){
     byte[] buf=new byte[8192];long total=0;int n;
     while((n=in.read(buf))!=-1){out.write(buf,0,n);total+=n;if(total>80_000_000L)throw new IOException("too large");}
    }
    if(target.length()<50_000L){target.delete();main.post(()->cb.done(null,"bad_apk"));return;}
    main.post(()->cb.done(target,""));
   }catch(Exception ex){
    main.post(()->cb.done(null,ex.getClass().getSimpleName()));
   }finally{if(conn!=null)conn.disconnect();}
  });
 }

 public static void install(Context c,File apk){
  Uri uri=Uri.parse("content://"+ApkProvider.AUTHORITY+"/"+Uri.encode(apk.getName()));
  Intent i=new Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive")
   .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_ACTIVITY_NEW_TASK);
  c.startActivity(i);
 }
}
