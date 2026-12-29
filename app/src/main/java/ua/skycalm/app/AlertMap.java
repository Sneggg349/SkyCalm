package ua.skycalm.app;
import android.content.Context;
import android.graphics.*;
import android.os.Handler;import android.os.Looper;
import android.view.View;
import java.util.*;
import java.util.concurrent.*;

/** Small glass map of Ukraine drawn offline from the bundled boundary snapshot: alerted territories in red, the selected place outlined. */
final class AlertMap extends View {
 static final class Shape {String id,name;int rank;float[][] rings;float minX,minY,maxX,maxY;
  /** Middle and width of the widest horizontal run inside the territory: where its name fits. */
  float labelX,labelY,labelW;
  /** Even-odd, so Kyiv is not inside Kyiv oblast. */
  boolean contains(float x,float y){if(x<minX||x>maxX||y<minY||y>maxY)return false;boolean in=false;for(float[] r:rings)for(int i=0,j=r.length-2;i<r.length;j=i,i+=2)if((r[i+1]>y)!=(r[j+1]>y)&&x<(r[j]-r[i])*(y-r[i+1])/(r[j+1]-r[i+1])+r[i])in=!in;return in;}
  /** A point inside, for "is this part of that oblast". */
  float insideX(){if(labelW==0)label();return labelX;}float insideY(){if(labelW==0)label();return labelY;}
  void label(){labelX=(minX+maxX)/2;labelY=(minY+maxY)/2;float best=0;
   for(int k=3;k<=9;k++){float y=minY+(maxY-minY)*(k+.013f)/12;List<Float> xs=new ArrayList<>();for(float[] r:rings)for(int i=0,j=r.length-2;i<r.length;j=i,i+=2)if((r[i+1]>y)!=(r[j+1]>y))xs.add((r[j]-r[i])*(y-r[i+1])/(r[j+1]-r[i+1])+r[i]);
    Collections.sort(xs);for(int i=0;i+1<xs.size();i+=2){float w=xs.get(i+1)-xs.get(i),score=w*(1-Math.abs(k-6)*.04f);if(score>best){best=score;labelW=w;labelX=(xs.get(i)+xs.get(i+1))/2;labelY=y;}}}}
 }
 /** Position of an interactive map: kept by the screen, because the views are rebuilt on every refresh. */
 static final class Cam {static final float MAX=14;float z=1,x=W/2,y=H/2;boolean picked;float px,py;}
 static final float W=(40.4f-22f)*(float)Math.cos(Math.toRadians(48.5)),H=52.5f-44.1f;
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
     s.rings=rings.toArray(new float[0][]);if(s.rank<=2)s.label();out.put(s.id,s);}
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

 Set<String> alerts;final List<String> place;boolean live;
 final Paint fill=new Paint(Paint.ANTI_ALIAS_FLAG),line=new Paint(Paint.ANTI_ALIAS_FLAG),badge=new Paint(Paint.ANTI_ALIAS_FLAG),labelP=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final Map<String,Path> cache=new HashMap<>();private float base,scale,ox,oy;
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
 private Cam cam=new Cam();private boolean interactive;private Runnable onPick,onMove;
 /** Pinch, drag and double tap; a tap picks a territory. */
 AlertMap interactive(Cam cam,Runnable pick){this.cam=cam;interactive=true;onPick=pick;setClickable(true);return this;}
 AlertMap onMove(Runnable r){onMove=r;return this;}
 void update(Set<String> alerts,boolean live,List<MapVectors.Mark> marks){this.alerts=alerts;this.live=live;marks(marks);invalidate();}
 /** True while a finger moves a map: a rebuild of the screen would break the gesture. */
 private static AlertMap held;static boolean held(){return held!=null;}
 private void release(){if(held==this)held=null;}
 @Override protected void onDetachedFromWindow(){super.onDetachedFromWindow();release();}
 private float downX,downY,lastX,lastY,span,tapX,tapY;private long tapAt;private boolean moved,multi;
 @Override public boolean onTouchEvent(android.view.MotionEvent e){
  if(!interactive)return super.onTouchEvent(e);
  float slop=android.view.ViewConfiguration.get(getContext()).getScaledTouchSlop();int n=e.getPointerCount(),act=e.getActionMasked();
  int up=act==android.view.MotionEvent.ACTION_POINTER_UP?e.getActionIndex():-1;float fx=0,fy=0,sp=0;int live=0;
  for(int i=0;i<n;i++)if(i!=up){fx+=e.getX(i);fy+=e.getY(i);live++;}fx/=live;fy/=live;for(int i=0;i<n;i++)if(i!=up)sp+=Math.hypot(e.getX(i)-fx,e.getY(i)-fy)/live;
  switch(act){
   case android.view.MotionEvent.ACTION_DOWN:held=this;moved=multi=false;downX=lastX=fx;downY=lastY=fy;span=0;if(cam.z>1.01f)hold(true);return true;
   case android.view.MotionEvent.ACTION_POINTER_DOWN:multi=true;hold(true);lastX=fx;lastY=fy;span=sp;return true;
   case android.view.MotionEvent.ACTION_POINTER_UP:lastX=fx;lastY=fy;span=live>1?sp:0;return true;
   case android.view.MotionEvent.ACTION_MOVE:
    if(!multi&&!moved&&Math.hypot(fx-downX,fy-downY)<slop)return true;
    if(!moved){moved=true;if(!multi){lastX=fx;lastY=fy;}}
    // On the whole country one finger scrolls the page; the map moves only when it is enlarged.
    if(live>1&&span>slop/2&&sp>slop/2)zoomAt(cam.z*sp/span,fx,fy);if(live>1)span=sp;
    move(lastX-fx,lastY-fy);lastX=fx;lastY=fy;return true;
   case android.view.MotionEvent.ACTION_UP:release();hold(false);if(!moved&&!multi)tap(e.getX(),e.getY(),e.getEventTime(),slop);return true;
   case android.view.MotionEvent.ACTION_CANCEL:release();hold(false);return true;
  }
  return true;
 }
 private void hold(boolean on){if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(on);}
 private void tap(float x,float y,long at,float slop){
  if(at-tapAt<android.view.ViewConfiguration.getDoubleTapTimeout()+60&&Math.hypot(x-tapX,y-tapY)<slop*6){tapAt=0;if(cam.z>=Cam.MAX/2)glide(1,W/2,H/2);else{float k=cam.z*2.5f,ax=(x-ox)/scale,ay=(y-oy)/scale;glide(k,ax-(x-getWidth()/2f)/(base*k),ay-(y-getHeight()/2f)/(base*k));}return;}
  tapAt=at;tapX=x;tapY=y;MapVectors.Mark hit=markListener==null?null:hitMark(x,y);if(hit!=null){tapAt=0;playSoundEffect(android.view.SoundEffectConstants.CLICK);markListener.onMark(hit);return;}
  cam.px=(x-ox)/scale;cam.py=(y-oy)/scale;cam.picked=!at(cam.px,cam.py).isEmpty();playSoundEffect(android.view.SoundEffectConstants.CLICK);invalidate();if(onPick!=null)onPick.run();
 }
 /** Territories under a point, the oblast first. */
 static List<Shape> at(float x,float y){List<Shape> out=new ArrayList<>();Map<String,Shape> m=shapes;if(m!=null)for(Shape s:m.values())if(s.contains(x,y))out.add(s);out.sort((a,b)->Integer.compare(a.rank,b.rank));return out;}
 private void zoomAt(float z,float x,float y){float ax=(x-ox)/scale,ay=(y-oy)/scale;cam.z=Math.max(1,Math.min(Cam.MAX,z));cam.x=ax-(x-getWidth()/2f)/(base*cam.z);cam.y=ay-(y-getHeight()/2f)/(base*cam.z);place();}
 private void move(float dx,float dy){cam.x+=dx/scale;cam.y+=dy/scale;place();}
 /** Buttons: zoom around the picked point, or around the selected place when the whole country is shown. */
 void zoom(float k){float x=cam.x,y=cam.y;if(k>1&&cam.z<1.01f){Shape s=cam.picked||place.isEmpty()||shapes==null?null:shapes.get(place.get(place.size()-1));if(cam.picked){x=cam.px;y=cam.py;}else if(s!=null){x=(s.minX+s.maxX)/2;y=(s.minY+s.maxY)/2;}}glide(cam.z*k,x,y);}
 private android.animation.ValueAnimator glide;
 private void glide(float z,float x,float y){
  if(glide!=null)glide.cancel();float z0=cam.z,x0=cam.x,y0=cam.y,z1=Math.max(1,Math.min(Cam.MAX,z));
  if(!Motion.on()||getWidth()==0){cam.z=z1;cam.x=x;cam.y=y;place();return;}
  held=this;glide=android.animation.ValueAnimator.ofFloat(0,1);glide.setDuration(240);glide.setInterpolator(Motion.EASE);glide.addUpdateListener(v->{float k=(Float)v.getAnimatedValue();cam.z=z0*(float)Math.pow(z1/z0,k);cam.x=x0+(x-x0)*k;cam.y=y0+(y-y0)*k;place();});
  glide.addListener(new android.animation.AnimatorListenerAdapter(){@Override public void onAnimationEnd(android.animation.Animator a){release();}});glide.start();}
 /** Keeps the country on screen: an axis that fits stays centred, the other one stops at the edge. */
 private void place(){scale=base*cam.z;int w=getWidth(),h=getHeight();if(base<=0)return;float hw=w/2f/scale,hh=h/2f/scale;cam.x=hw*2>=W?W/2:Math.max(hw,Math.min(W-hw,cam.x));cam.y=hh*2>=H?H/2:Math.max(hh,Math.min(H-hh,cam.y));ox=w/2f-cam.x*scale;oy=h/2f-cam.y*scale;invalidate();if(onMove!=null)onMove.run();}
 @Override protected void onSizeChanged(int w,int h,int ow,int oh){cache.clear();base=Math.min(w/W,h/H);place();}
 private boolean animated;
 /** Alerted territories brighten from west to east when first seen, but are red from the first frame; a new alert fades in when it appears. Widgets stay static. */
 AlertMap animated(){animated=true;Motion.keep("map:",alerts);Motion.wake(this);return this;}
 private float shown(Shape s){if(!animated||!Motion.on())return 1;if(!Motion.seen(this))return .6f;float k=Motion.raw("map:"+s.id,1000);if(k<1)postInvalidateOnAnimation();return .6f+.4f*Motion.ease((k*1000-Math.max(0,Math.min(1,s.minX/12f))*400)/600);}
 Path path(Shape s){Path p=cache.get(s.id);if(p!=null)return p;p=new Path();p.setFillType(Path.FillType.EVEN_ODD);for(float[] r:s.rings){p.moveTo(r[0]*base,r[1]*base);for(int i=2;i<r.length;i+=2)p.lineTo(r[i]*base,r[i+1]*base);p.close();}cache.put(s.id,p);return p;}
 private boolean onScreen(Shape s){return ox+s.maxX*scale>=0&&ox+s.minX*scale<=getWidth()&&oy+s.maxY*scale>=0&&oy+s.minY*scale<=getHeight();}
 @Override protected void onDraw(Canvas c){
  Map<String,Shape> m=shapes;if(m==null)return;float d=getResources().getDisplayMetrics().density,z=cam.z;
  c.save();if(interactive)c.clipRect(0,0,getWidth(),getHeight());c.save();c.translate(ox,oy);c.scale(z,z);
  fill.setColor(Glass.MAP_FILL);for(Shape s:m.values())if(s.rank==1&&onScreen(s))c.drawPath(path(s),fill);
  if(live){fill.setColor(0xc0e5484d);for(String id:alerts){Shape s=m.get(id);if(s!=null&&s.rank!=1&&onScreen(s)){fill.setAlpha(Math.round(0xc0*shown(s)));c.drawPath(path(s),fill);}}
   fill.setColor(0xe0e5484d);for(String id:alerts){Shape s=m.get(id);if(s!=null&&s.rank==1&&onScreen(s)){fill.setAlpha(Math.round(0xe0*shown(s)));c.drawPath(path(s),fill);}}}
  if(z>=2){line.setStrokeWidth(Math.max(1,.6f*d)/z);line.setColor(Glass.MAP_FILL);for(Shape s:m.values())if(s.rank==2&&onScreen(s))c.drawPath(path(s),line);}
  line.setStrokeWidth(Math.max(1,0.8f*d)/z);line.setColor(Glass.MAP_LINE);for(Shape s:m.values())if(s.rank==1&&onScreen(s))c.drawPath(path(s),line);
  for(int i=0;i<place.size();i++){Shape s=m.get(place.get(i));if(s==null)continue;boolean last=i==place.size()-1;line.setStrokeWidth((last?2.2f:1.4f)*d/z);line.setColor(last?Glass.ACCENT:0x998fb4ff);c.drawPath(path(s),line);}
  if(interactive&&cam.picked){Shape s=picked();if(s!=null){line.setStrokeWidth(2*d/z);line.setColor(Glass.INK);c.drawPath(path(s),line);}}
  c.restore();
  Shape own=place.isEmpty()?null:m.get(place.get(place.size()-1));float cx=0,cy=0;
  if(own!=null){cx=ox+(own.minX+own.maxX)/2*scale;cy=oy+(own.minY+own.maxY)/2*scale;fill.setColor(Glass.ACCENT);c.drawCircle(cx,cy,3.2f*d,fill);fill.setColor(0x558fb4ff);c.drawCircle(cx,cy,7*d,fill);}
  if(interactive){taken.clear();names(c,m,1,11,d,own,cx,cy);if(z>=3)names(c,m,2,10,d,own,cx,cy);}
  if(!marks.isEmpty())drawMarks(c,d);
  c.restore();
 }
 /** The territory whose state is shown for the picked point: the widest one under alert, otherwise the oblast, or the district once the map is enlarged. */
 Shape picked(){if(!cam.picked)return null;List<Shape> l=at(cam.px,cam.py);if(l.isEmpty())return null;if(live)for(Shape s:l)if(alerts.contains(s.id))return s;return cam.z>=3&&l.size()>1&&l.get(1).rank==2?l.get(1):l.get(0);}
 /** Official names, drawn only where they fit inside their territory. */
 private final List<RectF> taken=new ArrayList<>();
 private void names(Canvas c,Map<String,Shape> m,int rank,int size,float d,Shape own,float cx,float cy){
  labelP.setTextSize(size*d*Math.min(1.3f,getResources().getConfiguration().fontScale));
  for(Shape s:m.values()){if(s.rank!=rank||!onScreen(s))continue;String t=s.name.replace(" область","").replace(" район","");if(labelP.measureText(t)+6*d>s.labelW*scale)continue;
   float x=ox+s.labelX*scale,y=oy+s.labelY*scale+(rank==2?14*d:0);if(own!=null&&Math.abs(x-cx)<labelP.measureText(t)/2+8*d&&Math.abs(y-cy)<14*d)y=cy+22*d;
   float half=labelP.measureText(t)/2+3*d,high=labelP.getTextSize();RectF at=new RectF(x-half,y-high,x+half,y+high*.35f);boolean busy=false;for(RectF r:taken)if(RectF.intersects(r,at)){busy=true;break;}if(busy)continue;taken.add(at);
   labelP.setStyle(Paint.Style.STROKE);labelP.setStrokeWidth(3*d);labelP.setStrokeJoin(Paint.Join.ROUND);labelP.setColor(Glass.light?0xb3ffffff:0x990b0d14);c.drawText(t,x,y,labelP);labelP.setStyle(Paint.Style.FILL);labelP.setColor(rank==1?Glass.INK:Glass.light?0xcc111827:0xccffffff);c.drawText(t,x,y,labelP);}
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
