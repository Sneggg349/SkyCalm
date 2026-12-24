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
 final Paint fill=new Paint(Paint.ANTI_ALIAS_FLAG),line=new Paint(Paint.ANTI_ALIAS_FLAG),badge=new Paint(Paint.ANTI_ALIAS_FLAG),labelP=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final Map<String,Path> cache=new HashMap<>();private float scale,ox,oy;
 private List<MapVectors.Mark> marks=Collections.emptyList();
 interface MarkListener { void onMark(MapVectors.Mark mark); }
 private MarkListener markListener;
 private float[][] hitBoxes=new float[0][];
 private DashPathEffect dash;private final Path arrow=new Path();private final RectF pill=new RectF();
 AlertMap(Context c,Set<String> alerts,List<String> place,boolean live){super(c);this.alerts=alerts;this.place=place;this.live=live;line.setStyle(Paint.Style.STROKE);line.setStrokeJoin(Paint.Join.ROUND);
  labelP.setTextAlign(Paint.Align.CENTER);labelP.setTypeface(Glass.medium(c));
  if(shapes==null)load(c,this::invalidate);}
 /** Optional unofficial trajectory markers overlaid on the map (widgets never call this). */
 AlertMap marks(List<MapVectors.Mark> list){marks=list==null?Collections.emptyList():list;hitBoxes=new float[marks.size()][4];return this;}
 AlertMap onMark(MarkListener l){markListener=l;return this;}
 /** Returns the marker closest to (x, y) within a comfortable 28dp touch target, or null. */
 MapVectors.Mark hitMark(float x,float y){
  if(marks.isEmpty())return null;
  float d=getResources().getDisplayMetrics().density,max=28*d;
  int best=-1;float bestD=max;
  for(int i=0;i<marks.size();i++){
   MapVectors.Mark mk=marks.get(i);
   float tx=mx(mk.toLon),ty=my(mk.toLat);
   float dt=(float)Math.hypot(x-tx,y-ty);
   if(dt<bestD){bestD=dt;best=i;}
   if(mk.hasOrigin){
    float fx=mx(mk.fromLon),fy=my(mk.fromLat);
    float ds=distToSeg(x,y,fx,fy,tx,ty);
    if(ds<bestD){bestD=ds;best=i;}
   }
  }
  return best>=0?marks.get(best):null;
 }
 private static float distToSeg(float px,float py,float ax,float ay,float bx,float by){
  float dx=bx-ax,dy=by-ay,l2=dx*dx+dy*dy;
  if(l2<=0.01f)return (float)Math.hypot(px-ax,py-ay);
  float t=Math.max(0,Math.min(1,((px-ax)*dx+(py-ay)*dy)/l2));
  return (float)Math.hypot(px-(ax+t*dx),py-(ay+t*dy));
 }
 @Override public boolean onTouchEvent(android.view.MotionEvent e){
  if(markListener!=null&&!marks.isEmpty()){
   if(e.getAction()==android.view.MotionEvent.ACTION_DOWN)return true;
   if(e.getAction()==android.view.MotionEvent.ACTION_UP){
    MapVectors.Mark hit=hitMark(e.getX(),e.getY());
    if(hit!=null){performClick();markListener.onMark(hit);return true;}
    performClick();return true;
   }
  }
  return super.onTouchEvent(e);
 }
 @Override public boolean performClick(){return super.performClick();}
 @Override protected void onSizeChanged(int w,int h,int ow,int oh){cache.clear();float mapW=(40.4f-LON0)*K,mapH=LAT1-44.1f;scale=Math.min(w/mapW,h/mapH);ox=(w-mapW*scale)/2;oy=(h-mapH*scale)/2;}
 private boolean animated;
 /** Alerted territories brighten from west to east when first seen, but are red from the first frame; a new alert fades in when it appears. Widgets stay static. */
 AlertMap animated(){animated=true;Motion.keep("map:",alerts);Motion.wake(this);return this;}
 private float shown(Shape s){if(!animated||!Motion.on())return 1;if(!Motion.seen(this))return .6f;float k=Motion.raw("map:"+s.id,1000);if(k<1)postInvalidateOnAnimation();return .6f+.4f*Motion.ease((k*1000-Math.max(0,Math.min(1,s.minX/12f))*400)/600);}
 Path path(Shape s){Path p=cache.get(s.id);if(p!=null)return p;p=new Path();p.setFillType(Path.FillType.EVEN_ODD);for(float[] r:s.rings){p.moveTo(ox+r[0]*scale,oy+r[1]*scale);for(int i=2;i<r.length;i+=2)p.lineTo(ox+r[i]*scale,oy+r[i+1]*scale);p.close();}cache.put(s.id,p);return p;}
 @Override protected void onDraw(Canvas c){
  Map<String,Shape> m=shapes;if(m==null)return;float d=getResources().getDisplayMetrics().density;
  fill.setColor(Glass.MAP_FILL);for(Shape s:m.values())if(s.rank==1)c.drawPath(path(s),fill);
  if(live){fill.setColor(0xc0e5484d);for(String id:alerts){Shape s=m.get(id);if(s!=null&&s.rank!=1){fill.setAlpha(Math.round(0xc0*shown(s)));c.drawPath(path(s),fill);}}
   fill.setColor(0xe0e5484d);for(String id:alerts){Shape s=m.get(id);if(s!=null&&s.rank==1){fill.setAlpha(Math.round(0xe0*shown(s)));c.drawPath(path(s),fill);}}}
  line.setStrokeWidth(Math.max(1,0.8f*d));line.setColor(Glass.MAP_LINE);for(Shape s:m.values())if(s.rank==1)c.drawPath(path(s),line);
  for(int i=0;i<place.size();i++){Shape s=m.get(place.get(i));if(s==null)continue;boolean last=i==place.size()-1;line.setStrokeWidth((last?2.2f:1.4f)*d);line.setColor(last?Glass.ACCENT:0x998fb4ff);c.drawPath(path(s),line);
   if(last){float cx=ox+(s.minX+s.maxX)/2*scale,cy=oy+(s.minY+s.maxY)/2*scale;fill.setColor(Glass.ACCENT);c.drawCircle(cx,cy,3.2f*d,fill);fill.setColor(0x558fb4ff);c.drawCircle(cx,cy,7*d,fill);}}
  if(!marks.isEmpty())drawMarks(c,d);
 }
 private float mx(double lon){return ox+(float)((lon-LON0)*K)*scale;}
 private float my(double lat){return oy+(float)(LAT1-lat)*scale;}
 private void drawMarks(Canvas c,float d){
  if(dash==null)dash=new DashPathEffect(new float[]{5*d,3.5f*d},0);
  boolean pulse=animated&&Motion.on();
  float k=pulse?(android.os.SystemClock.uptimeMillis()%1600)/1600f:0.35f;
  labelP.setTextSize(9.5f*d);
  // Pass 1: trajectories, origin dots, arrowheads and pulsing destination markers.
  for(MapVectors.Mark mk:marks){
   float tx=mx(mk.toLon),ty=my(mk.toLat);
   boolean urgent="ballistic".equals(mk.target)||mk.near;
   int col=Glass.light?(urgent?0xffc0262d:0xffb45309):(urgent?0xffff6b6e:0xffffc247);
   int backing=Glass.light?0xccffffff:0x990b0d14;
   int rgb=col&0x00ffffff;
   if(mk.hasOrigin){
    float fx=mx(mk.fromLon),fy=my(mk.fromLat);
    float dx=tx-fx,dy=ty-fy,len=(float)Math.hypot(dx,dy);
    if(len>10*d){
     line.setPathEffect(dash);line.setStrokeWidth(3.2f*d);line.setColor(backing);
     c.drawLine(fx,fy,tx,ty,line);
     line.setStrokeWidth(1.9f*d);line.setColor(col);
     c.drawLine(fx,fy,tx,ty,line);line.setPathEffect(null);
     fill.setColor(backing);c.drawCircle(fx,fy,3.8f*d,fill);
     fill.setColor(col);c.drawCircle(fx,fy,2.5f*d,fill);
     float ux=dx/len,uy=dy/len,ah=7.5f*d,aw=4.2f*d;
     float bx=tx-ux*ah,by=ty-uy*ah;
     arrow.rewind();arrow.moveTo(tx,ty);arrow.lineTo(bx-uy*aw,by+ux*aw);arrow.lineTo(bx+uy*aw,by-ux*aw);arrow.close();
     fill.setColor(col);c.drawPath(arrow,fill);
    }
   }
   fill.setColor(rgb|((Math.round(0x88*(1-k)))<<24));
   c.drawCircle(tx,ty,(4+9*Motion.ease(k))*d,fill);
   fill.setColor(col);c.drawCircle(tx,ty,3.2f*d,fill);
  }
  // Pass 2: crisp pill badges on top so pulsing rings never cover labels.
  for(MapVectors.Mark mk:marks){
   if(mk.label.isEmpty()||!mk.hasOrigin)continue;
   float tx=mx(mk.toLon),ty=my(mk.toLat),fx=mx(mk.fromLon),fy=my(mk.fromLat);
   float dx=tx-fx,dy=ty-fy,len=(float)Math.hypot(dx,dy);
   if(len<=18*d)continue;
   boolean urgent="ballistic".equals(mk.target)||mk.near;
   int col=Glass.light?(urgent?0xffc0262d:0xffb45309):(urgent?0xffff6b6e:0xffffc247);
   int pillBg=Glass.light?0xf2ffffff:0xcc0b0d14;
   int rgb=col&0x00ffffff;
   float tw=labelP.measureText(mk.label);
   boolean vertical=Math.abs(dy)>Math.abs(dx)*1.5f;
   float midX=(fx+tx)/2f+(vertical?tw/2+11*d:0);
   float midY=(fy+ty)/2f+(vertical?2*d:-9*d);
   pill.set(midX-tw/2-5*d,midY-8*d,midX+tw/2+5*d,midY+4.5f*d);
   badge.setColor(pillBg);c.drawRoundRect(pill,6*d,6*d,badge);
   badge.setStyle(Paint.Style.STROKE);badge.setStrokeWidth(Math.max(1f,.9f*d));badge.setColor(rgb|0xaa000000);c.drawRoundRect(pill,6*d,6*d,badge);badge.setStyle(Paint.Style.FILL);
   labelP.setColor(col);c.drawText(mk.label,midX,midY+1.5f*d,labelP);
  }
  if(pulse&&Motion.seen(this))postInvalidateOnAnimation();
 }
}
