package ua.skycalm.app;
import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import java.time.ZonedDateTime;

/**
 * The sky over the city, drawn from facts: the sun's real height for the place and minute, today's moon phase, current
 * weather from the model, the official status, and the windows follow the planned outage schedule of the chosen group.
 * During an official alert searchlights cross a red sky. Without fresh status the view is closed by fog.
 */
final class SkyScene extends View {
 static final int UNKNOWN=-1,CALM=0,ALERT=1;
 // Status weights shared by rebuilt views, so even rapid changes cross over smoothly.
 private static int cur=-9;private static long at;
 private static final float[] fromW=new float[3],toW=new float[3];
 static void state(int s){
  if(s==cur)return;int idx=s+1;
  if(cur==-9||idx<0||idx>2){for(int i=0;i<3;i++)fromW[i]=toW[i]=(i==idx?1f:0f);}
  else{for(int i=0;i<3;i++){fromW[i]=part(i-1);toW[i]=(i==idx?1f:0f);}}
  cur=s;at=SystemClock.uptimeMillis();
 }
 /** How much of the picture belongs to state `s`, 0..1. */
 static float part(int s){
  int idx=s+1;if(idx<0||idx>2||cur==-9)return 0;
  float k=Motion.on()?Motion.ease((SystemClock.uptimeMillis()-at)/900f):1;
  return fromW[idx]+(toW[idx]-fromW[idx])*k;
 }
 static boolean changing(){return Motion.on()&&SystemClock.uptimeMillis()-at<900;}

 final boolean dark;final String region;private Skyline line;final int weather;final double lat,lon;final float d;
 final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.DITHER_FLAG);final Path near=new Path(),beam=new Path();
 final RectF rectA=new RectF(),rectB=new RectF();
 private LinearGradient skyGrad,scrimGrad;private int skyH,skyTop,skyMid,skyLow;private float scrimH;
 final float[] win=new float[3*220];int wins;
 final Path round=new Path();final double sun,sunX,moonPhase;final boolean night;

 SkyScene(Context c,String region,double[] ll,int weather,boolean powerOff){this(c,region,ll,weather,powerOff,ZonedDateTime.now(Weather.KYIV));}
 SkyScene(Context c,String region,double[] ll,int weather,boolean powerOff,ZonedDateTime now){
  super(c);this.region=region;this.weather=weather;dark=powerOff;lat=ll==null?50.45:ll[0];lon=ll==null?30.52:ll[1];d=getResources().getDisplayMetrics().density;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  ZonedDateTime u=now.withZoneSameInstant(java.time.ZoneOffset.UTC);double day=u.getDayOfYear()-1+(u.getHour()+u.getMinute()/60.0)/24,b=2*Math.PI*(day-81)/365;
  double decl=Math.toRadians(23.44)*Math.sin(b),eot=9.87*Math.sin(2*b)-7.53*Math.cos(b)-1.5*Math.sin(b);
  double solar=u.getHour()+u.getMinute()/60.0+lon/15+eot/60,ha=Math.toRadians(15*(solar-12)),f=Math.toRadians(lat);
  sun=Math.toDegrees(Math.asin(Math.sin(f)*Math.sin(decl)+Math.cos(f)*Math.cos(decl)*Math.cos(ha)));
  double half=Math.acos(Math.max(-1,Math.min(1,-Math.tan(f)*Math.tan(decl))))*12/Math.PI,h=((solar%24)+24)%24;
  night=sun<-1;sunX=night?(((h-(12+half))+24)%24)/(24-2*half):(h-(12-half))/(2*half);
  double age=((now.toEpochSecond()-947182440L)/86400.0)%29.530588;moonPhase=age/29.530588;
  Motion.wake(this);
 }
 /** Open sky: from edge to edge behind the place name, no rounded corners; `sheet` is the part covered by the page. */
 boolean open;int sheet;float cropFrom,cropWidth;
 SkyScene open(int sheet){open=true;this.sheet=sheet;return this;}
 /** A low band behind the header of the other tabs: the same sky and city, without the moon, which would sit behind the text. */
 private boolean band;
 SkyScene strip(){open=true;band=true;return this;}
 /** Keeps the sun and moon inside a cropped widget slice so they are never half-cut on an edge. */
 SkyScene crop(float from,float width){cropFrom=from;cropWidth=width;return this;}
 private float unit(int w,int h){return band?h/190f:open?Math.min(h/148f,w/310f):h/148f;}
 /** Colour at the very top, so the status bar continues the sky. */
 int top(){sky();return colors[0];}
 private final int[] colors=new int[3];
 private static float rnd(int n){int x=n*374761393+668265263;x=(x^(x>>>13))*1274126177;return ((x^(x>>>16))&0xffff)/65535f;}

 @Override protected void onSizeChanged(int w,int h,int ow,int oh){
  int all=h;h-=sheet;float un=unit(w,h);line=new Skyline(region,w,h,un);near.reset();wins=0;float cr=open?0:20*d;round.reset();round.addRoundRect(0,0,w,all,new float[]{cr,cr,cr,cr,0,0,0,0},Path.Direction.CW);float g=h,u=un;
  // Near bank: apartment blocks with windows.
  float x=-6*u;int i=0;while(x<w){float bw=(20+rnd(i*7+1)*26)*u,bh=(16+rnd(i*7+2)*24)*u;if(i%5==3)bh+=12*u;near.addRect(x,g-bh,x+bw,g,Path.Direction.CW);
   if(i%4==1)near.addRect(x+bw*.6f,g-bh-5*u,x+bw*.6f+1.2f*u,g-bh,Path.Direction.CW);
   float sx=4.6f*u,sy=5.4f*u;int cols=(int)((bw-5*u)/sx),rows=(int)((bh-5*u)/sy);float px=x+(bw-(cols-1)*sx-2*u)/2;
   for(int r=0;r<rows;r++)for(int q=0;q<cols&&wins<220;q++)if(rnd(i*991+r*37+q)<.42f){win[wins*3]=px+q*sx;win[wins*3+1]=g-bh+4*u+r*sy;win[wins*3+2]=rnd(i*313+r*17+q*5);wins++;}
   x+=bw+(rnd(i*7+3)<.3f?5*u:1.5f*u);i++;}
 }
 private static float span(double v,double a,double b){return (float)Math.max(0,Math.min(1,(v-a)/(b-a)));}
 /** Frame delay: synced to display refresh while moving fast, resting on a clear calm day. */
 private void next(float alert,float mist){
  if(still!=-9||!Motion.on()||!Motion.seen(this))return;
  if(changing()||alert>0||weather==3||weather==4||weather==5||weather==6)postInvalidateOnAnimation();
  else if(night||weather>=1||mist>0)postInvalidateDelayed(66);
 }

 /** A still picture for widgets: the state is given, nothing moves. */
 private int still=-9;
 SkyScene still(int state){still=state;open=true;return this;}
 private float share(int s){return still==-9?part(s):still==s?1:0;}
 /** Current weather only while the model data is recent, dark windows only during a planned outage of the chosen group. */
 static SkyScene now(Context c){
  Place place=Place.current(c);int code=-1;boolean off=false;android.content.SharedPreferences p=Repo.prefs(c);
  try{String b=p.getString("weatherBody","");if(!b.isEmpty()&&place.key.equals(p.getString("weatherKey",""))&&System.currentTimeMillis()-p.getLong("weatherFetched",0)<3*3600_000L){int w=Weather.parse(b).code;if(w>=0)code=City.sky(w);}}catch(Exception ignored){}
  try{PowerInfo.Info i=PowerInfo.get(c);off=i!=null&&i.off;}catch(Exception ignored){}
  return new SkyScene(c,place.stateId,Repo.center(place),code,off);
 }
 private void sky(){
  float alert=share(ALERT),fog=share(UNKNOWN);
  float dayK=span(sun,-2,12),dusk=span(sun,-10,-1)*(1-span(sun,2,14)),nightK=1-span(sun,-10,-1);boolean overcast=weather>=2;
  int top=Motion.mix(Motion.mix(0xff0b1230,0xff3f6fa8,dayK),0xff2c3264,dusk*.7f),mid=Motion.mix(Motion.mix(0xff16224a,0xff6f9cc8,dayK),0xff6f5577,dusk*.8f),low=Motion.mix(Motion.mix(0xff2a3968,0xffa9c6dc,dayK),0xffd98e63,dusk*.9f);
  if(overcast){int g1=Motion.mix(0xff141a2b,0xff6d7f93,dayK),g2=Motion.mix(0xff39435a,0xffa4b1bf,dayK);top=Motion.mix(top,g1,.65f);mid=Motion.mix(mid,Motion.mix(g1,g2,.5f),.65f);low=Motion.mix(low,g2,.65f);}
  int f1=Motion.mix(0xff171a22,0xff7b8591,dayK),f2=Motion.mix(0xff343a48,0xffa3acb6,dayK);top=Motion.mix(top,f1,fog*.9f);mid=Motion.mix(mid,Motion.mix(f1,f2,.5f),fog*.9f);low=Motion.mix(low,f2,fog*.9f);
  top=Motion.mix(top,Motion.mix(0xff16070f,0xff4a1d2c,dayK),alert);mid=Motion.mix(mid,Motion.mix(0xff430f1c,0xff7d2f38,dayK),alert);low=Motion.mix(low,Motion.mix(0xffa83232,0xffc9625a,dayK),alert);
  colors[0]=top;colors[1]=mid;colors[2]=low;
 }
 @Override protected void onDraw(Canvas c){
  int w=getWidth(),h=getHeight()-sheet;if(w==0||h<=0)return;float u=unit(w,h),t=still==-9&&Motion.on()?SystemClock.uptimeMillis()/1000f%86400:40;
  c.save();c.clipPath(round);
  float alert=share(ALERT),fog=share(UNKNOWN);
  sky();float dayK=span(sun,-2,12),dusk=span(sun,-10,-1)*(1-span(sun,2,14)),nightK=1-span(sun,-10,-1);boolean overcast=weather>=2;int top=colors[0],mid=colors[1],low=colors[2];
  int f1=Motion.mix(0xff171a22,0xff7b8591,dayK),f2=Motion.mix(0xff343a48,0xffa3acb6,dayK);
  if(skyGrad==null||skyH!=h||skyTop!=top||skyMid!=mid||skyLow!=low){skyH=h;skyTop=top;skyMid=mid;skyLow=low;skyGrad=new LinearGradient(0,0,0,h*.86f,new int[]{top,mid,low},new float[]{0,.55f,1},Shader.TileMode.CLAMP);}
  p.setStyle(Paint.Style.FILL);p.setAlpha(255);p.setShader(skyGrad);c.drawRect(0,0,w,h,p);p.setShader(null);

  float clear=(overcast?.18f:1)*(1-fog)*(1-alert*.55f);
  if(nightK>0)for(int i=0;i<54;i++){float tw=i%6==0?.62f+.38f*(float)Math.sin(t*(.7f+rnd(i+900)*.9f)+i):1;float a=(.25f+.65f*rnd(i+300))*tw*nightK*clear;p.setColor(0xffffffff);p.setAlpha(Math.round(255*a));c.drawCircle(rnd(i+100)*w,rnd(i+200)*h*.62f,(.45f+.75f*rnd(i+400)*rnd(i+500))*d,p);}
  float ox=w*(.1f+.8f*(float)Math.max(0,Math.min(1,sunX))),arc=(float)Math.sin(Math.PI*Math.max(0,Math.min(1,sunX))),oy=open?Math.max(h*(.5f-.3f*arc),92*d):h*(.5f-.3f*arc);
  if(cropWidth>0){ox=cropFrom+cropWidth*.68f;oy=Math.min(oy,h*.36f);}
  if(band){} // no sun or moon behind the text
  else if(night)moon(c,ox,oy,9*u,mid,clear*Math.max(.35f,nightK));
  else{float a=(overcast?.3f:1)*(1-fog*.8f)*(1-alert);p.setColor(0xfffff3d6);p.setAlpha(Math.round(22*a));c.drawCircle(ox,oy,26*u,p);p.setAlpha(Math.round(48*a));c.drawCircle(ox,oy,16*u,p);p.setAlpha(Math.round(240*a));c.drawCircle(ox,oy,9*u,p);}

  if(alert>0)for(int i=0;i<3;i++){ // searchlights: slow, out of step, from fixed posts behind the far bank
   float bx=w*(.2f+.31f*i),by=h-34*u,ang=(float)Math.toRadians((i==1?12:i==0?22:-20)+24*Math.sin(t*(.23f+.05f*i)+i*2.1f)),len=h*1.5f,ex=bx+(float)Math.sin(ang)*len,ey=by-(float)Math.cos(ang)*len,nx=(float)Math.cos(ang),ny=(float)Math.sin(ang),r=15*u;
   beam.rewind();beam.moveTo(bx-nx*1.2f*u,by-ny*1.2f*u);beam.lineTo(ex-nx*r,ey-ny*r);beam.lineTo(ex+nx*r,ey+ny*r);beam.lineTo(bx+nx*1.2f*u,by+ny*1.2f*u);beam.close();
   int a=Math.round((cropWidth>0?74:96)*alert);p.setColor(0xffffffff);p.setShader(new LinearGradient(bx,by,ex,ey,(a<<24)|0xfff0e0,0x00fff0e0,Shader.TileMode.CLAMP));c.drawPath(beam,p);p.setShader(null);}

  if(weather>=1&&weather!=2){int cloud=Motion.mix(Motion.mix(Motion.mix(mid,0xff5a678a,.38f),0xfff2f6fa,dayK),0xff4d1a26,alert);for(int i=0;i<4;i++){float sp=(2.2f+i)*u,cw=(64+26*i)*u,x=((rnd(i+40)*(w+cw)+t*sp)%(w+cw))-cw;cloud(c,x,h*(.14f+.11f*i),cw,u,cloud,(dayK>.5f?.5f:.55f)*(1-fog),ox,oy);}}

  int farC=Motion.mix(Motion.mix(Motion.mix(0xff0e1530,0xff4f7092,dayK),0xff5a4a6b,dusk*.5f),0xff35101b,alert),nearC=Motion.mix(Motion.mix(0xff070b18,0xff2c4460,dayK),0xff17080e,alert);farC=Motion.mix(farC,f2,fog*.35f);nearC=Motion.mix(nearC,f1,fog*.5f);
  p.setColor(farC);line.draw(c,p);p.setColor(nearC);c.drawPath(near,p);if(sheet>0)c.drawRect(0,h-1,w,getHeight(),p);
  // Lit windows need dusk and electricity: during a planned outage only a few battery lights remain, and they are cold.
  float evening=1-span(sun,0,8);java.time.LocalTime lt=java.time.LocalTime.now(Weather.KYIV);float awake=lt.getHour()<6&&lt.getHour()>=1?.35f:1;
  if(evening>0)for(int i=0;i<wins;i++){float r=win[i*3+2];boolean battery=r<.07f;if(dark?!battery:r>awake*(1-alert*.45f))continue;p.setColor(dark?0xffbcd0ff:r<.5f?0xffffd58a:0xffffc163);p.setAlpha(Math.round((dark?150:225)*evening*(1-fog*.7f)));c.drawRect(win[i*3],win[i*3+1],win[i*3]+2*u,win[i*3+1]+2.8f*u,p);}
  if(line.lightX>=0&&night&&!band){double wave=line.lighthouse?Math.pow(Math.max(0,Math.sin(t*.9)),6):Math.max(0,Math.sin(t*2));float a=(Motion.on()?.35f+.65f*(float)wave:1)*(1-fog*.6f);p.setColor(line.lightColor);
   if(line.lighthouse){p.setAlpha(Math.round(60*a));c.drawCircle(line.lightX,line.lightY,7*u,p);}p.setAlpha(Math.round(255*a));c.drawCircle(line.lightX,line.lightY,(line.lighthouse?1.8f:1.3f)*u,p);} // obstruction light or a lighthouse

  if(weather==3||weather==4||weather==6){p.setColor(0xffcfe0f5);p.setStrokeWidth(.8f*d);p.setAlpha(Math.round((weather==3?60:95)*(1-fog)));for(int i=0;i<(weather==3?26:52);i++){float sp=(150+90*rnd(i+70))*u,y=(rnd(i+80)*h+t*sp)%(h+12*u)-12*u,x=rnd(i+90)*(w+20*u)-y*.12f;c.drawLine(x,y,x-1.1f*u,y+9*u,p);}}
  if(weather==5){p.setColor(0xffffffff);for(int i=0;i<58;i++){float z=.4f+.6f*rnd(i+60),y=(rnd(i+80)*h+t*(9+13*z)*u)%(h+6*u)-3*u,x=((rnd(i+90)*w+(float)Math.sin(t*.5f+i)*7*u-t*3*z*u)%w+w)%w;p.setAlpha(Math.round(200*z*(1-fog)));c.drawCircle(x,y,(.6f+1.1f*z)*u,p);}}
  float mist=Math.max(fog,weather==2?.55f:0);
  if(mist>0)for(int i=0;i<5;i++){float bw=w*(.9f+.3f*rnd(i+11)),x=(i%2==0?-1:1)*(float)Math.sin(t*.07f+i)*w*.12f+w*(rnd(i+21)-.5f)*.5f+w/2,y=h*(.36f+.14f*i),rr=bw/2;int col=Motion.mix(0xff8b94a6,0xffe4e9ee,dayK)&0xffffff;
   c.save();c.translate(x,y);c.scale(1,.16f);p.setColor(0xffffffff);p.setShader(new RadialGradient(0,0,rr,new int[]{(Math.round(120*mist)<<24)|col,col},null,Shader.TileMode.CLAMP));c.drawCircle(0,0,rr,p);p.setShader(null);c.restore();}
  if(open){float sh=104*d;if(scrimGrad==null||scrimH!=sh){scrimH=sh;scrimGrad=new LinearGradient(0,0,0,sh,0x2e000000,0,Shader.TileMode.CLAMP);}p.setColor(0xffffffff);p.setAlpha(255);p.setShader(scrimGrad);c.drawRect(0,0,w,sh,p);p.setShader(null);} // keeps the place name readable
  c.restore();next(alert,mist);
 }
 /** Long flat banks with soft edges, the same material as the fog; they thin out in front of the sun or moon. */
 private static final float[][] BANK={{.5f,0,.5f},{.34f,-.09f,.33f},{.66f,.07f,.25f}};
 private void cloud(Canvas c,float x,float y,float cw,float u,int color,float a,float ox,float oy){
  for(float[] b:BANK){float cx=x+cw*b[0],cy=y+cw*b[1]*.55f,rr=cw*b[2],dx=Math.max(0,Math.abs(ox-cx)-rr),dy=Math.abs(oy-cy)-rr*.17f,far=(float)Math.hypot(dx,Math.max(0,dy))/(14*u),k=a*(.35f+.65f*Math.min(1,far));int col=color&0xffffff,full=(Math.round(255*k)<<24)|col;
   c.save();c.translate(cx,cy);c.scale(1,.17f);p.setColor(0xffffffff);p.setShader(new RadialGradient(0,0,rr,new int[]{full,full,col},new float[]{0,.35f,1},Shader.TileMode.CLAMP));c.drawCircle(0,0,rr,p);p.setShader(null);c.restore();}
 }
 /** Moon disc with today's lit part and a soft atmospheric halo. */
 private void moon(Canvas c,float x,float y,float r,int sky,float a){
  if(a<=0)return;double ph=moonPhase;p.setColor(0xfff4efdf);p.setAlpha(Math.round(22*a));c.drawCircle(x,y,r*1.85f,p);p.setAlpha(Math.round(14*a));c.drawCircle(x,y,r,p);
  boolean wax=ph<.5;float k=(float)Math.cos(2*Math.PI*ph);Path q=beam;q.rewind();rectA.set(x-r,y-r,x+r,y+r);
  q.arcTo(rectA,-90,wax?180:-180,true);float e=Math.abs(k)*r;rectB.set(x-e,y-r,x+e,y+r);boolean crescent=k>0;
  q.arcTo(rectB,90,(wax==crescent)?-180:180,false);q.close();p.setAlpha(Math.round(240*a));c.drawPath(q,p);}
}
