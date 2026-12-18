package ua.skycalm.app;
import android.Manifest;import android.app.*;import android.content.*;import android.content.pm.PackageManager;import android.location.*;import android.os.*;import android.widget.Toast;import java.util.*;import java.util.concurrent.*;
public final class GeoPicker {
 private final Activity owner;private final Runnable applied;private LocationManager manager;private LocationListener listener;private ProgressDialog progress;private final Handler h=new Handler();private boolean closed,resolving;private AlertDialog confirmation;
 private static volatile GeoIndex index;private static final ExecutorService executor=Executors.newSingleThreadExecutor();
 /** Runs a search off the main thread; the boundary file is read once and shared with the GPS lookup. */
 static void search(Context c,String query,java.util.function.Consumer<List<Finder.Hit>> done){Context app=c.getApplicationContext();executor.execute(()->{List<Finder.Hit> r;try{if(index==null)index=new GeoIndex(app.getAssets().open("regions.bin"));r=Finder.search(index,query,30);}catch(Exception e){r=null;}final List<Finder.Hit> out=r;new Handler(Looper.getMainLooper()).post(()->done.accept(out));});}
 public GeoPicker(Activity owner,Runnable applied){this.owner=owner;this.applied=applied;}
 public void start(){
  cancel();closed=false;resolving=false;
  if(owner.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED&&owner.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
   owner.requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},17);return;
  }
  manager=owner.getSystemService(LocationManager.class);progress=new ProgressDialog(owner);progress.setMessage(L.s(owner,R.string.geo_wait));progress.setCancelable(true);progress.setOnCancelListener(d->cancel());progress.show();
  Location best=null;
  for(String provider:new String[]{LocationManager.GPS_PROVIDER,LocationManager.NETWORK_PROVIDER})try{
   Location x=manager.getLastKnownLocation(provider);if(fresh(x)&&(best==null||x.getAccuracy()<best.getAccuracy()))best=x;
  }catch(Exception ignored){}
  if(best!=null&&best.getAccuracy()<=1500){resolve(best);return;}
  listener=new LocationListener(){
   @Override public void onLocationChanged(Location fix){if(fresh(fix)&&fix.getAccuracy()<=1500)resolve(fix);}
   @Override public void onProviderEnabled(String p){}
   @Override public void onProviderDisabled(String p){}
   @Override public void onStatusChanged(String p,int status,Bundle extras){}
  };
  boolean requested=false;for(String provider:new String[]{LocationManager.GPS_PROVIDER,LocationManager.NETWORK_PROVIDER})try{
   if(manager.isProviderEnabled(provider)){manager.requestLocationUpdates(provider,1000,0,listener,Looper.getMainLooper());requested=true;}
  }catch(Exception ignored){}
  if(!requested){fail("geo_unavailable");return;}
  h.postDelayed(()->fail("geo_timeout"),30_000);
 }
 private boolean fresh(Location x){if(x==null||!x.hasAccuracy())return false;long age=SystemClock.elapsedRealtimeNanos()-x.getElapsedRealtimeNanos();return age>=0&&age<=120_000_000_000L;}
 private void stopUpdates(){h.removeCallbacksAndMessages(null);if(manager!=null&&listener!=null)try{manager.removeUpdates(listener);}catch(Exception ignored){}listener=null;}
 private void resolve(Location fix){
  if(closed||resolving)return;resolving=true;stopUpdates();final double lat=fix.getLatitude(),lon=fix.getLongitude();final float accuracy=fix.getAccuracy();
  executor.execute(()->{
   try{
    if(index==null)index=new GeoIndex(owner.getApplicationContext().getAssets().open("regions.bin"));
    List<GeoIndex.Region> found=index.locate(lat,lon,accuracy);
    h.post(()->{if(closed||owner.isFinishing()||owner.isDestroyed())return;if(progress!=null)progress.dismiss();progress=null;
     List<String> labels=new ArrayList<>();for(GeoIndex.Region r:found)labels.add(r.name);
     confirmation=new AlertDialog.Builder(owner).setTitle(L.s(owner,R.string.geo_found))
      .setMessage(String.join("\n",labels)+"\n\n"+L.s(owner,R.string.geo_confirm))
      .setNegativeButton(L.s(owner,R.string.ui_062),null).setPositiveButton(L.s(owner,R.string.geo_use),(d,w)->{try{Place.save(owner,found);applied.run();}catch(Exception e){fail("geo_unavailable");}}).show();
     if(confirmation.getWindow()!=null)confirmation.getWindow().setBackgroundDrawable(Glass.sheet(owner));
    });
   }catch(Exception e){String why=e.getMessage();h.post(()->fail(why));}
  });
 }
 private void fail(String code){
  if(closed||owner.isFinishing()||owner.isDestroyed())return;stopUpdates();if(progress!=null)progress.dismiss();progress=null;
  int message="geo_boundary".equals(code)?R.string.geo_boundary:"geo_outside".equals(code)?R.string.geo_outside:"geo_accuracy".equals(code)?R.string.geo_accuracy:R.string.geo_unavailable;
  AlertDialog d=new AlertDialog.Builder(owner).setMessage(L.s(owner,message)).setPositiveButton(android.R.string.ok,null).show();
  if(d.getWindow()!=null)d.getWindow().setBackgroundDrawable(Glass.sheet(owner));
 }
 public void cancel(){closed=true;if(confirmation!=null){confirmation.dismiss();confirmation=null;}stopUpdates();if(progress!=null){progress.dismiss();progress=null;}}
}


