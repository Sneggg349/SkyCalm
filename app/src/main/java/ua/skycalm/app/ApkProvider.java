package ua.skycalm.app;
import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import java.io.*;

/** Minimal read-only ContentProvider serving downloaded update APKs from cache/updates (no AndroidX needed). */
public final class ApkProvider extends ContentProvider {
 public static final String AUTHORITY = "ua.skycalm.app.updates";
 @Override public boolean onCreate(){return true;}
 private File fileFor(Uri uri){
  String name=uri.getLastPathSegment();
  if(name==null||name.contains("/")||name.contains("..")||!name.endsWith(".apk"))return null;
  File dir=new File(getContext().getCacheDir(),"updates");
  File f=new File(dir,name);
  try{return f.getCanonicalPath().startsWith(dir.getCanonicalPath()+File.separator)&&f.isFile()?f:null;}catch(IOException e){return null;}
 }
 @Override public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
  File f=fileFor(uri);if(f==null)throw new FileNotFoundException(String.valueOf(uri));
  return ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_READ_ONLY);
 }
 @Override public String getType(Uri uri){return "application/vnd.android.package-archive";}
 @Override public Cursor query(Uri uri,String[] p,String s,String[] a,String o){return null;}
 @Override public Uri insert(Uri uri,ContentValues v){return null;}
 @Override public int delete(Uri uri,String s,String[] a){return 0;}
 @Override public int update(Uri uri,ContentValues v,String s,String[] a){return 0;}
}
