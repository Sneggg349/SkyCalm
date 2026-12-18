package ua.skycalm.app;
import android.content.Context;
import android.graphics.*;
import android.os.Handler;import android.os.Looper;
import android.view.View;
import java.util.*;
import java.util.concurrent.*;

/** Small glass map of Ukraine drawn offline from the bundled boundary snapshot: alerted territories in red, the selected place outlined. */
final class AlertMap extends View {
 static final class Shape {String id,name;int rank;float[][] rings;float minX,minY,maxX,maxY;}
 private static volatile Map<String,Shape> shapes;private static volatile boolean loading;
 private static final ExecutorService LOAD=Executors.newSingleThreadExecutor();
 static final float LON0=22f,LAT1=52.5f,K=(float)Math.cos(Math.toRadians(48.5));

 /** Reads regions.bin once in the background and keeps simplified outlines, holes included (Kyiv city inside Kyiv oblast) (~1 km tolerance for oblasts). */
 static void load(Context c,Runnable ready){
  if(shapes!=null){if(ready!=null)ready.run();return;}if(loading)return;loading=true;Context app=c.getApplicationContext();
  LOAD.execute(()->{
   Map<String,Shape> out=new HashMap<>();
   try{GeoIndex geo=new GeoIndex(app.getAssets().open("regions.bin"));
    for(GeoIndex.Region r:geo.all()){Shape s=new Shape();s.id=r.id;s.name=r.name;s.rank=r.rank;float tol=r.rank==1?0.012f:0.004f;
     List<float[]> rings=new ArrayList<>();s.minX=s.minY=Float.MAX_VALUE;s.maxX=s.maxY=-Float.MAX_VALUE;
     for(double[][] poly:r.polygons)for(double[] ring:poly){float[] buf=new float[ring.length];int n=0;double lx=1e9,ly=1e9;
      for(int i=0;i<ring.length;i+=2){double x=(ring[i]-LON0)*K,y=LAT1-ring[i+1];if(Math.abs(x-lx)+Math.abs(y-ly)<tol&&i<ring.length-2)continue;buf[n++]=(float)x;buf[n++]=(float)y;lx=x;ly=y;
       s.minX=Math.min(s.minX,(float)x);s.maxX=Math.max(s.maxX,(float)x);s.minY=Math.min(s.minY,(float)y);s.maxY=Math.max(s.maxY,(float)y);}
      if(n>=6)rings.add(Arrays.copyOf(buf,n));}
     s.rings=rings.toArray(new float[0][]);out.put(s.id,s);}
   }catch(Exception ignored){}
   shapes=out.isEmpty()?null:out;loading=false;
   if(ready!=null)new Handler(Looper.getMainLooper()).post(ready);
  });
 }
 static Map<String,Shape> shapes(){return shapes;}
 static String name(String id){Map<String,Shape> m=shapes;Shape s=m==null?null:m.get(id);return s==null?null:s.name;}
 /** Official administrative name without the word "область"; names are never translated. */
 static String shortName(String id){String n=name(id);return n==null?null:n.replace(" область","");}
 /** Centre of a territory's bounding box as {lat, lon}, or null before the outlines are loaded. */
 static double[] center(String id){Map<String,Shape> m=shapes;Shape s=m==null?null:m.get(id);if(s==null)return null;return new double[]{LAT1-(s.minY+s.maxY)/2,(s.minX+s.maxX)/2/K+LON0};}
 static int rank(String id){Map<String,Shape> m=shapes;Shape s=m==null?null:m.get(id);return s==null?0:s.rank;}

 final Set<String> alerts;final List<String> place;final boolean live;
 final Paint fill=new Paint(Paint.ANTI_ALIAS_FLAG),line=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final Map<String,Path> cache=new HashMap<>();private float scale,ox,oy;
 AlertMap(Context c,Set<String> alerts,List<String> place,boolean live){super(c);this.alerts=alerts;this.place=place;this.live=live;line.setStyle(Paint.Style.STROKE);line.setStrokeJoin(Paint.Join.ROUND);
  if(shapes==null)load(c,this::invalidate);}
 @Override protected void onSizeChanged(int w,int h,int ow,int oh){cache.clear();float mapW=(40.4f-LON0)*K,mapH=LAT1-44.1f;scale=Math.min(w/mapW,h/mapH);ox=(w-mapW*scale)/2;oy=(h-mapH*scale)/2;}
 private boolean animated;
 /** Alerted territories fade in from west to east when first seen; a new alert fades in when it appears. Widgets stay static. */
 AlertMap animated(){animated=true;Motion.keep("map:",alerts);Motion.wake(this);return this;}
 private float shown(Shape s){if(!animated||!Motion.on())return 1;if(!Motion.seen(this))return 0;float k=Motion.raw("map:"+s.id,1000);if(k<1)postInvalidateOnAnimation();return Motion.ease((k*1000-Math.max(0,Math.min(1,s.minX/12f))*400)/600);}
 Path path(Shape s){Path p=cache.get(s.id);if(p!=null)return p;p=new Path();p.setFillType(Path.FillType.EVEN_ODD);for(float[] r:s.rings){p.moveTo(ox+r[0]*scale,oy+r[1]*scale);for(int i=2;i<r.length;i+=2)p.lineTo(ox+r[i]*scale,oy+r[i+1]*scale);p.close();}cache.put(s.id,p);return p;}
 @Override protected void onDraw(Canvas c){
  Map<String,Shape> m=shapes;if(m==null)return;float d=getResources().getDisplayMetrics().density;
  fill.setColor(Glass.MAP_FILL);for(Shape s:m.values())if(s.rank==1)c.drawPath(path(s),fill);
  if(live){fill.setColor(0xc0e5484d);for(String id:alerts){Shape s=m.get(id);if(s!=null&&s.rank!=1){fill.setAlpha(Math.round(0xc0*shown(s)));c.drawPath(path(s),fill);}}
   fill.setColor(0xe0e5484d);for(String id:alerts){Shape s=m.get(id);if(s!=null&&s.rank==1){fill.setAlpha(Math.round(0xe0*shown(s)));c.drawPath(path(s),fill);}}}
  line.setStrokeWidth(Math.max(1,0.8f*d));line.setColor(Glass.MAP_LINE);for(Shape s:m.values())if(s.rank==1)c.drawPath(path(s),line);
  for(int i=0;i<place.size();i++){Shape s=m.get(place.get(i));if(s==null)continue;boolean last=i==place.size()-1;line.setStrokeWidth((last?2.2f:1.4f)*d);line.setColor(last?Glass.ACCENT:0x998fb4ff);c.drawPath(path(s),line);
   if(last){float cx=ox+(s.minX+s.maxX)/2*scale,cy=oy+(s.minY+s.maxY)/2*scale;fill.setColor(Glass.ACCENT);c.drawCircle(cx,cy,3.2f*d,fill);fill.setColor(0x558fb4ff);c.drawCircle(cx,cy,7*d,fill);}}
 }
}
