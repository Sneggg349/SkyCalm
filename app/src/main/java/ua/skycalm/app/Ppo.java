package ua.skycalm.app;
import android.content.Context;
import android.graphics.*;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import java.util.*;

/**
 * "ППО · Нічна зміна": an original mini game. You are a mobile fire team under the night sky; hold to fire tracers at
 * drones before they reach the city. The gun overheats, drones come in waves, every drone that gets through darkens
 * part of the city. Drawn with the app palette. When an official alert starts the game pauses and offers the shelter.
 */
final class Ppo extends View {
 interface Host {void shelter();}
 static final int READY=0,PLAY=1,PAUSED=2,OVER=3,ALERT=4;
 static final class Drone {float x,y,vx,vy;int hp,type;float t;boolean jammed;}
 static final class Sam {float x,y,vx,vy,life;Drone target;}
 static final class Bullet {float x,y,vx,vy,life;}
 static final class Spark {float x,y,vx,vy,life,max;int color;}
 static final class Building {float x,w,h;boolean[] lit;int cols,rows;}
 static final class Blast {float x,y,age,max,size;}
 static final class Smoke {float x,y,r,vx,vy,life,max;}

 final Host host;final String[] txt; // title, hint, gameOver, score, best, wave, overheat, alertTitle, alertBody, shelter, resume, pausedHint, ew, sam
 final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG),t=new Paint(Paint.ANTI_ALIAS_FLAG);
 final Random rnd=new Random();
 final List<Drone> drones=new ArrayList<>();final List<Bullet> bullets=new ArrayList<>();final List<Spark> sparks=new ArrayList<>();
 final List<Building> city=new ArrayList<>();final List<Blast> blasts=new ArrayList<>();final List<Smoke> smokes=new ArrayList<>();float muzzle;final List<float[]> stars=new ArrayList<>();
 int state=READY,score,best,wave,lives,toSpawn;float spawnIn,heat,fireIn,aimX,aimY,flash;boolean firing,cooling;long last;
 final float d;RectF btnShelter=new RectF(),btnResume=new RectF();
 final android.content.SharedPreferences prefs;
 // Extras: searchlight, electronic warfare (EW) charges, a SAM that charges from kill streaks, sound.
 Sfx sfx;boolean sound;float ew,samCharge,beam=-1.2f;int ewCharges=1,combo;final List<Sam> sams=new ArrayList<>();
 final RectF btnEw=new RectF(),btnSam=new RectF(),btnSound=new RectF();

 Ppo(Context c,Host host,String[] txt){super(c);this.host=host;this.txt=txt;d=c.getResources().getDisplayMetrics().density;prefs=Repo.prefs(c);best=prefs.getInt("ppoBest",0);sound=prefs.getBoolean("ppoSound",true);
  t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));t.setFontFeatureSettings("tnum");}

 @Override protected void onSizeChanged(int w,int h,int ow,int oh){buildCity(w,h);stars.clear();for(int i=0;i<70;i++)stars.add(new float[]{rnd.nextFloat()*w,rnd.nextFloat()*h*0.6f,0.6f+rnd.nextFloat()*1.2f,0.25f+rnd.nextFloat()*0.6f});}
 float road(){return 10*d;}
 float cityTop(){return getHeight()-road()-cityH();}
 float cityH(){return Math.min(getHeight()*0.24f,150*d);}
 void buildCity(int w,int h){
  city.clear();float x=0,ch=Math.min(h*0.24f,150*d);
  while(x<w){Building b=new Building();b.w=(24+rnd.nextInt(40))*d;b.h=ch*(0.35f+rnd.nextFloat()*0.65f);b.h=Math.min(b.h,ch);b.x=x;b.cols=Math.max(1,(int)(b.w/(9*d)));b.rows=Math.max(1,(int)(b.h/(12*d)));
   b.lit=new boolean[b.cols*b.rows];for(int i=0;i<b.lit.length;i++)b.lit[i]=rnd.nextFloat()<0.55f;city.add(b);x+=b.w+2*d;}
 }
 void start(){if(sfx==null)sfx=new Sfx(getContext());sfx.resume();sams.clear();ew=0;ewCharges=1;samCharge=0;combo=0;drones.clear();bullets.clear();sparks.clear();blasts.clear();smokes.clear();score=0;wave=0;lives=5;heat=0;cooling=false;buildCity(getWidth(),getHeight());nextWave();state=PLAY;last=System.nanoTime();invalidate();}
 void nextWave(){if(wave>=1)ewCharges=Math.min(2,ewCharges+1);wave++;toSpawn=4+wave*2;spawnIn=1.2f;}
 void pause(){if(state==PLAY){state=PAUSED;firing=false;invalidate();}if(sfx!=null)sfx.stopAll();}
 /** Official alert started: pause and offer the shelter. */
 void alert(boolean on){if(on&&state!=OVER&&state!=ALERT){state=ALERT;firing=false;if(sfx!=null)sfx.stopAll();invalidate();}}

 void spawn(){
  Drone dr=new Drone();float w=getWidth();boolean jet=wave>=3&&rnd.nextFloat()<0.12f+wave*0.01f;dr.type=jet?1:0;dr.hp=jet?1:2;
  int side=rnd.nextInt(4);if(side==0){dr.x=-20*d;dr.y=rnd.nextFloat()*getHeight()*0.3f;}else if(side==1){dr.x=w+20*d;dr.y=rnd.nextFloat()*getHeight()*0.3f;}else{dr.x=rnd.nextFloat()*w;dr.y=-20*d;}
  float tx=w*(0.1f+rnd.nextFloat()*0.8f),ty=cityTop()+8*d;float dx=tx-dr.x,dy=ty-dr.y,len=(float)Math.hypot(dx,dy);
  float speed=(34+wave*5)*d*(jet?2.6f:1f);dr.vx=dx/len*speed;dr.vy=dy/len*speed;drones.add(dr);
 }
 float pivotX(){return getWidth()/2f-15*d;}
 float pivotY(){return getHeight()-4*d-30*d;}
 /** Barrel angle towards the aim point, kept above the horizon. */
 float aim(){float a=(float)Math.atan2(aimY-pivotY(),aimX-pivotX());float min=(float)Math.toRadians(-172),max=(float)Math.toRadians(-8);if(a>0)a=a>Math.PI/2?min:max;return Math.max(min,Math.min(max,a));}
 void fire(){
  float base=aim();float spread=(rnd.nextFloat()-0.5f)*0.05f;float ang=base+spread;float v=640*d;
  float gx=pivotX()+(float)Math.cos(base)*34*d,gy=pivotY()+(float)Math.sin(base)*34*d;muzzle=0.05f;
  Bullet b=new Bullet();b.x=gx;b.y=gy;b.vx=(float)Math.cos(ang)*v;b.vy=(float)Math.sin(ang)*v;b.life=1.4f;bullets.add(b);
  if(sound&&sfx!=null)sfx.shot();
  heat+=7;if(heat>=100){heat=100;cooling=true;}
  if(rnd.nextFloat()<0.3f)smoke(gx,gy,3*d,0.5f);
 }
 void burst(float x,float y,int color,int n,float speed){for(int i=0;i<n;i++){Spark s=new Spark();s.x=x;s.y=y;double a=rnd.nextDouble()*Math.PI*2;float v=(0.3f+rnd.nextFloat())*speed*d;s.vx=(float)Math.cos(a)*v;s.vy=(float)Math.sin(a)*v;s.max=s.life=0.4f+rnd.nextFloat()*0.5f;s.color=color;sparks.add(s);}}
 void blast(float x,float y,float size){Blast b=new Blast();b.x=x;b.y=y;b.size=size;b.max=0.55f;blasts.add(b);for(int i=0;i<5;i++)smoke(x+(rnd.nextFloat()-0.5f)*size*0.6f,y+(rnd.nextFloat()-0.5f)*size*0.6f,size*0.35f,1.6f);}
 void smoke(float x,float y,float r,float life){Smoke m=new Smoke();m.x=x;m.y=y;m.r=r;m.vx=(rnd.nextFloat()-0.5f)*10*d;m.vy=-(6+rnd.nextFloat()*10)*d;m.max=m.life=life;smokes.add(m);}
 /** Score, effects and SAM charge for a destroyed target; lit targets (in the searchlight) give a bonus. */
 void killed(Drone dr){
  score+=(dr.type==1?25:10)+(lit(dr)?5:0);combo++;samCharge=Math.min(1,samCharge+1/8f);
  blast(dr.x,dr.y,dr.type==1?30*d:24*d);burst(dr.x,dr.y,0xfff5b94b,16,120);if(sound&&sfx!=null)sfx.boom(0.5f);
 }
 float beamX(){return getWidth()*0.12f;}
 float beamY(){return getHeight()-road();}
 boolean lit(Drone dr){float a=(float)Math.atan2(dr.y-beamY(),dr.x-beamX());float diff=Math.abs(a-beam);return diff<0.13f;}
 /** Electronic warfare: shaheds lose their course and start to fall; missiles are not affected. */
 void jam(){if(ewCharges<=0||ew>0)return;ewCharges--;ew=3f;performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
  for(Drone dr:drones)if(dr.type==0&&!dr.jammed){dr.jammed=true;double turn=Math.toRadians((rnd.nextBoolean()?1:-1)*(40+rnd.nextInt(40)));float vx=dr.vx,vy=dr.vy;dr.vx=(float)(vx*Math.cos(turn)-vy*Math.sin(turn))*0.6f;dr.vy=(float)(vx*Math.sin(turn)+vy*Math.cos(turn))*0.6f;}}
 /** SAM: picks the most dangerous target (missiles first, then the lowest) and homes on it. */
 void launchSam(){if(samCharge<1)return;Drone target=null;for(Drone dr:drones)if(target==null||(dr.type>target.type)||(dr.type==target.type&&dr.y>target.y))target=dr;if(target==null)return;
  samCharge=0;Sam m=new Sam();m.x=getWidth()*0.86f;m.y=getHeight()-road()-6*d;m.vx=0;m.vy=-300*d;m.life=4f;m.target=target;sams.add(m);if(sound&&sfx!=null)sfx.sam();blast(m.x,m.y,14*d);}
 void stepExtras(float dt){
  if(ew>0)ew=Math.max(0,ew-dt);
  float target=(float)Math.atan2(aimY-beamY(),aimX-beamX());if(aimY==0&&aimX==0)target=-1.1f;target=Math.max(-3.0f,Math.min(-0.15f,target));beam+=(target-beam)*Math.min(1,dt*2.5f);
  for(Iterator<Sam> it=sams.iterator();it.hasNext();){Sam m=it.next();m.life-=dt;
   if(m.target!=null&&!drones.contains(m.target)){m.target=null;for(Drone dr:drones)if(m.target==null||dr.y>m.target.y)m.target=dr;}
   float sp=420*d;if(m.target!=null){float dx=m.target.x-m.x,dy=m.target.y-m.y,len=Math.max(1,(float)Math.hypot(dx,dy));float k=Math.min(1,dt*5);m.vx+=(dx/len*sp-m.vx)*k;m.vy+=(dy/len*sp-m.vy)*k;}
   m.x+=m.vx*dt;m.y+=m.vy*dt;if(rnd.nextFloat()<0.8f)smoke(m.x,m.y,2.5f*d,1.1f);
   boolean hit=m.target!=null&&Math.hypot(m.target.x-m.x,m.target.y-m.y)<16*d;
   if(hit||m.life<=0||m.y<-40*d){it.remove();if(hit){blast(m.x,m.y,64*d);if(sound&&sfx!=null)sfx.boom(1f);
     for(Iterator<Drone> di=drones.iterator();di.hasNext();){Drone dr=di.next();if(Math.hypot(dr.x-m.x,dr.y-m.y)<56*d){di.remove();killed(dr);}}}}
  }
  if(sound&&sfx!=null){int n=0;for(Drone dr:drones)if(dr.type==0&&!dr.jammed)n++;sfx.buzz(Math.min(0.45f,n*0.09f));}
 }
 void drawExtras(Canvas c,float w,float h){
  // searchlight beam
  float bx=beamX(),by=beamY(),len=Math.max(w,h)*1.3f,hw=0.12f;Path beamPath=new Path();beamPath.moveTo(bx,by);
  beamPath.lineTo(bx+(float)Math.cos(beam-hw)*len,by+(float)Math.sin(beam-hw)*len);beamPath.lineTo(bx+(float)Math.cos(beam+hw)*len,by+(float)Math.sin(beam+hw)*len);beamPath.close();
  p.setShader(new RadialGradient(bx,by,len,new int[]{0x40eef0f5,0x14eef0f5,0x00eef0f5},new float[]{0,0.45f,1},Shader.TileMode.CLAMP));c.drawPath(beamPath,p);p.setShader(null);
  p.setColor(0xff3b4252);c.drawRoundRect(bx-7*d,by-9*d,bx+7*d,by,2*d,2*d,p);p.setColor(0xfffff3c4);c.drawCircle(bx+(float)Math.cos(beam)*5*d,by-6*d+(float)Math.sin(beam)*3*d,3*d,p);
  // SAM launcher
  float lx=w*0.86f,ly=by;p.setColor(0xff3b4252);c.drawRect(lx-10*d,ly-5*d,lx+10*d,ly,p);c.save();c.translate(lx,ly-5*d);c.rotate(-70);p.setColor(samCharge>=1?0xffc3c9d4:0xff4b5263);c.drawRoundRect(-2*d,-3*d,16*d,3*d,2*d,2*d,p);c.restore();
  // EW waves
  if(ew>0){float k=(3f-ew)%0.6f/0.6f;p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2*d);p.setColor(0xff4cc38a);for(int i=0;i<3;i++){float r=(k+i/3f)%1f;p.setAlpha((int)(120*(1-r)));c.drawCircle(pivotX(),pivotY(),r*Math.max(w,h)*0.8f,p);}p.setStyle(Paint.Style.FILL);p.setAlpha(255);}
 }
 void drawSams(Canvas c){
  for(Sam m:sams){float a=(float)Math.atan2(m.vy,m.vx);c.save();c.translate(m.x,m.y);c.rotate((float)Math.toDegrees(a));
   p.setColor(0xfff5b94b);c.drawPath(poly(d,-8,-1.5f,-16,0,-8,1.5f),p);p.setColor(0xffeef0f5);c.drawRoundRect(-8*d,-1.6f*d,8*d,1.6f*d,1.6f*d,1.6f*d,p);p.setColor(0xffc3c9d4);c.drawPath(poly(d,-8,-1.6f,-11,-5,-6,-1.6f),p);c.drawPath(poly(d,-8,1.6f,-11,5,-6,1.6f),p);c.restore();}
 }
 /** Bottom-corner buttons: EW (left, charges per wave) and SAM (right, fills from kill streaks); sound toggle at the top. */
 void drawButtons(Canvas c,float w,float h){
  float bw=72*d,bh=40*d,y=h-road()-bh-48*d;btnEw.set(16*d,y,16*d+bw,y+bh);btnSam.set(w-16*d-bw,y,w-16*d,y+bh);btnSound.set(w/2-18*d,12*d,w/2+18*d,40*d);
  boolean ewOk=ewCharges>0&&ew<=0;p.setColor(ewOk?0xe61a1e28:0x991a1e28);c.drawRoundRect(btnEw,10*d,10*d,p);
  p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.5f*d);p.setColor(ewOk?0xff4cc38a:0x33eef0f5);c.drawRoundRect(btnEw,10*d,10*d,p);p.setStyle(Paint.Style.FILL);
  t.setTextAlign(Paint.Align.CENTER);t.setTextSize(13*d);t.setColor(ewOk?0xffeef0f5:0xff7a8296);c.drawText(txt[12]+(ewCharges>0?" ×"+ewCharges:""),btnEw.centerX(),btnEw.centerY()+5*d,t);
  if(ew>0){p.setColor(0xff4cc38a);c.drawRect(btnEw.left+8*d,btnEw.bottom-5*d,btnEw.left+8*d+(bw-16*d)*ew/3f,btnEw.bottom-3*d,p);}
  boolean samOk=samCharge>=1;p.setColor(samOk?0xe61a1e28:0x991a1e28);c.drawRoundRect(btnSam,10*d,10*d,p);
  p.setColor(0x33f5b94b);c.drawRoundRect(btnSam.left,btnSam.top,btnSam.left+bw*samCharge,btnSam.bottom,10*d,10*d,p);
  p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.5f*d);p.setColor(samOk?0xfff5b94b:0x33eef0f5);c.drawRoundRect(btnSam,10*d,10*d,p);p.setStyle(Paint.Style.FILL);
  t.setColor(samOk?0xffeef0f5:0xff7a8296);c.drawText(txt[13],btnSam.centerX(),btnSam.centerY()+5*d,t);
  // speaker glyph
  float sx=btnSound.centerX()-6*d,sy=btnSound.centerY();p.setColor(sound?0xffa3a9b8:0xff4b5263);c.drawPath(poly(1,sx-4*d,sy-3*d,sx,sy-3*d,sx+5*d,sy-7*d,sx+5*d,sy+7*d,sx,sy+3*d,sx-4*d,sy+3*d),p);
  p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.6f*d);if(sound){c.drawArc(sx+3*d,sy-6*d,sx+11*d,sy+6*d,-50,100,false,p);}else{c.drawLine(sx+8*d,sy-4*d,sx+15*d,sy+4*d,p);c.drawLine(sx+15*d,sy-4*d,sx+8*d,sy+4*d,p);}p.setStyle(Paint.Style.FILL);
 }
 void hitCity(float x){
  if(sound&&sfx!=null)sfx.boom(0.9f);combo=0;
  lives--;flash=1f;blast(x,cityTop()+12*d,46*d);burst(x,cityTop()+10*d,0xfff5b94b,26,160);performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
  for(Building b:city)if(Math.abs(b.x+b.w/2-x)<70*d)for(int i=0;i<b.lit.length;i++)if(rnd.nextFloat()<0.7f)b.lit[i]=false;
  if(lives<=0){if(sfx!=null)sfx.stopAll();state=OVER;if(score>best){best=score;prefs.edit().putInt("ppoBest",best).apply();}}
 }

 void step(float dt){
  if(cooling){heat-=45*dt;if(heat<=35){cooling=false;}}else if(!firing)heat=Math.max(0,heat-30*dt);
  if(firing&&!cooling){fireIn-=dt;if(fireIn<=0){fire();fireIn=0.085f;}}
  if(toSpawn>0){spawnIn-=dt;if(spawnIn<=0){spawn();toSpawn--;spawnIn=Math.max(0.35f,1.5f-wave*0.08f)*(0.6f+rnd.nextFloat()*0.8f);}}
  else if(drones.isEmpty())nextWave();
  for(Iterator<Bullet> it=bullets.iterator();it.hasNext();){Bullet b=it.next();b.x+=b.vx*dt;b.y+=b.vy*dt;b.life-=dt;if(b.life<=0||b.y<-10||b.x<-10||b.x>getWidth()+10)it.remove();}
  for(Iterator<Drone> it=drones.iterator();it.hasNext();){Drone dr=it.next();dr.x+=dr.vx*dt;dr.y+=dr.vy*dt;dr.t+=dt;
   float r=(dr.type==1?10:13)*d;
   for(Iterator<Bullet> bi=bullets.iterator();bi.hasNext();){Bullet b=bi.next();if(Math.hypot(b.x-dr.x,b.y-dr.y)<r){bi.remove();dr.hp--;burst(b.x,b.y,0xfff5b94b,4,60);if(dr.hp<=0)break;}}
   if(dr.hp<=0){it.remove();killed(dr);continue;}
   if(dr.jammed){dr.vy+=30*d*dt;dr.vx+=(float)Math.sin(dr.t*7)*20*d*dt;}
   if(dr.type==1&&rnd.nextFloat()<0.7f){float a=(float)Math.atan2(dr.vy,dr.vx);smoke(dr.x-(float)Math.cos(a)*26*d,dr.y-(float)Math.sin(a)*26*d,2.5f*d,0.9f);}
   if(dr.y>=cityTop()+4*d){it.remove();if(dr.jammed){score+=5;blast(dr.x,cityTop()+10*d,18*d);if(sound&&sfx!=null)sfx.boom(0.3f);}else{hitCity(dr.x);if(state==OVER)return;}}
  }
  stepExtras(dt);
  for(Iterator<Spark> it=sparks.iterator();it.hasNext();){Spark s=it.next();s.x+=s.vx*dt;s.y+=s.vy*dt;s.vy+=120*d*dt;s.life-=dt;if(s.life<=0)it.remove();}
  for(Iterator<Blast> it=blasts.iterator();it.hasNext();){Blast b=it.next();b.age+=dt;if(b.age>=b.max)it.remove();}
  for(Iterator<Smoke> it=smokes.iterator();it.hasNext();){Smoke m=it.next();m.x+=m.vx*dt;m.y+=m.vy*dt;m.r+=6*d*dt;m.life-=dt;if(m.life<=0)it.remove();}
  muzzle=Math.max(0,muzzle-dt);flash=Math.max(0,flash-dt*2.5f);
 }

 @Override protected void onDraw(Canvas c){
  long nowN=System.nanoTime();if(state==PLAY){float dt=Math.min(0.05f,(nowN-last)/1e9f);step(dt);}last=nowN;
  float w=getWidth(),h=getHeight();
  p.setShader(new LinearGradient(0,0,0,h,0xff070912,0xff121a2c,Shader.TileMode.CLAMP));c.drawRect(0,0,w,h,p);p.setShader(null);
  for(float[] s:stars){p.setColor(0xffeef0f5);p.setAlpha((int)(255*s[3]));c.drawCircle(s[0],s[1],s[2]*d*0.6f,p);}p.setAlpha(255);
  if(flash>0){p.setColor(0xffe5484d);p.setAlpha((int)(70*flash));c.drawRect(0,0,w,h,p);p.setAlpha(255);}
  // smoke behind everything in the sky
  for(Smoke m:smokes){p.setColor(0xff8a93a6);p.setAlpha((int)(90*Math.max(0,m.life/m.max)));c.drawCircle(m.x,m.y,m.r,p);}p.setAlpha(255);
  drawExtras(c,w,h);
  // city on top of the road
  float ground=h-road();
  for(Building b:city){float bt=ground-b.h;p.setColor(0xff0b0f1a);c.drawRect(b.x,bt,b.x+b.w,ground,p);
   float cw=b.w/b.cols,rh=b.h/b.rows;for(int r=0;r<b.rows;r++)for(int k=0;k<b.cols;k++)if(b.lit[r*b.cols+k]){p.setColor(0xfff5b94b);p.setAlpha(170);c.drawRect(b.x+k*cw+cw*0.3f,bt+r*rh+rh*0.3f,b.x+k*cw+cw*0.7f,bt+r*rh+rh*0.65f,p);}
   p.setAlpha(255);}
  p.setColor(0xff141a26);c.drawRect(0,ground,w,h,p);p.setColor(0xff2a2f3b);c.drawRect(0,ground,w,ground+1.5f*d,p);
  drawTruck(c,w/2f,h-4*d);
  // bullets (tracers)
  p.setStrokeCap(Paint.Cap.ROUND);for(Bullet b:bullets){p.setStrokeWidth(2*d);p.setColor(0xfff5b94b);p.setAlpha(150);c.drawLine(b.x,b.y,b.x-b.vx*0.035f,b.y-b.vy*0.035f,p);p.setAlpha(255);p.setStrokeWidth(2.4f*d);p.setColor(0xfffff3c4);c.drawLine(b.x,b.y,b.x-b.vx*0.008f,b.y-b.vy*0.008f,p);}
  // drones: outside the searchlight they are harder to see
  for(Drone dr:drones){boolean l=lit(dr);if(!l)c.saveLayerAlpha(dr.x-34*d,dr.y-34*d,dr.x+34*d,dr.y+34*d,dr.jammed?110:150);drawDrone(c,dr);if(!l)c.restore();}
  drawSams(c);
  for(Blast b:blasts){float k=b.age/b.max,r=b.size*(0.35f+0.9f*k);int a=(int)(255*(1-k));
   p.setShader(new RadialGradient(b.x,b.y,Math.max(1,r),new int[]{0xfffff3c4,0xfff5b94b,0x00e5484d},new float[]{0,0.45f,1},Shader.TileMode.CLAMP));p.setAlpha(a);c.drawCircle(b.x,b.y,r,p);p.setShader(null);
   p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2*d);p.setColor(0xfff5d58f);p.setAlpha((int)(160*(1-k)));c.drawCircle(b.x,b.y,b.size*(0.5f+1.4f*k),p);p.setStyle(Paint.Style.FILL);}
  p.setAlpha(255);
  for(Spark s:sparks){p.setColor(s.color);p.setAlpha((int)(255*Math.max(0,s.life/s.max)));c.drawCircle(s.x,s.y,1.8f*d,p);}p.setAlpha(255);
  // HUD
  t.setTextAlign(Paint.Align.LEFT);t.setTextSize(14*d);t.setColor(0xffeef0f5);c.drawText(txt[3]+" "+score,16*d,28*d,t);
  t.setTextSize(12*d);t.setColor(0xffa3a9b8);c.drawText(txt[4]+" "+best+"   "+txt[5]+" "+Math.max(1,wave),16*d,46*d,t);
  for(int i=0;i<5;i++){p.setColor(i<lives?0xff4cc38a:0xff2a2f3b);c.drawCircle(w-20*d-i*14*d,24*d,4.5f*d,p);}
  float bw=96*d,bx=w-16*d-bw,by=38*d;p.setColor(0xff1a1e28);c.drawRoundRect(bx,by,bx+bw,by+6*d,3*d,3*d,p);p.setColor(cooling?0xffe5484d:0xfff5b94b);c.drawRoundRect(bx,by,bx+bw*heat/100f,by+6*d,3*d,3*d,p);
  if(cooling){t.setTextAlign(Paint.Align.RIGHT);t.setColor(0xfff06a6e);c.drawText(txt[6],w-16*d,62*d,t);}
  if(state==PLAY||state==PAUSED)drawButtons(c,w,h);
  if(state!=PLAY)overlay(c,w,h);
  if(state==PLAY)postInvalidateOnAnimation();
 }
 static Path poly(float d,float...xy){Path p=new Path();p.moveTo(xy[0]*d,xy[1]*d);for(int i=2;i<xy.length;i+=2)p.lineTo(xy[i]*d,xy[i+1]*d);p.close();return p;}
 /** Shahed planform: cropped delta wing with fins at the tips and a pusher propeller. */
 void drawShahed(Canvas c,float t){
  p.setStyle(Paint.Style.FILL);p.setColor(0xff3b4252);c.drawPath(poly(d,17,0,10,-2.6f,-4,-15,-9,-15.5f,-7,-3.2f,-12,-3,-12,3,-7,3.2f,-9,15.5f,-4,15,10,2.6f),p);
  p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(0.8f*d);p.setColor(0xff5b6476);c.drawPath(poly(d,17,0,10,-2.6f,-4,-15,-9,-15.5f,-7,-3.2f,-12,-3,-12,3,-7,3.2f,-9,15.5f,-4,15,10,2.6f),p);p.setStyle(Paint.Style.FILL);
  p.setColor(0xff4a5265);c.drawRoundRect(-12*d,-2.4f*d,14*d,2.4f*d,2.4f*d,2.4f*d,p);
  p.setColor(0xff2d3340);c.drawRoundRect(-10*d,-17*d,-5*d,-14*d,d,d,p);c.drawRoundRect(-10*d,14*d,-5*d,17*d,d,d,p);
  p.setColor(0xffa3a9b8);p.setAlpha(70+(int)(40*Math.sin(t*90)));c.drawOval(-15*d,-6*d,-12*d,6*d,p);p.setAlpha(255);
 }
 /** Cruise missile: long body, ogive nose, swept wings, tail fins and an exhaust flame. */
 void drawMissile(Canvas c,float t){
  p.setStyle(Paint.Style.FILL);
  Path flame=poly(d,-24,-1.8f,-36-(float)Math.sin(t*60)*3,0,-24,1.8f);p.setColor(0xfff5b94b);c.drawPath(flame,p);p.setColor(0xfffff3c4);c.drawPath(poly(d,-24,-1,-30,0,-24,1),p);
  p.setColor(0xffaeb5c2);c.drawPath(poly(d,4,-2.6f,-2,-12,-6,-12,-4,-2.6f),p);c.drawPath(poly(d,-18,-2.6f,-23,-7,-25,-7,-24,-2.6f),p);
  p.setColor(0xff9aa1ae);c.drawPath(poly(d,4,2.6f,-2,12,-6,12,-4,2.6f),p);c.drawPath(poly(d,-18,2.6f,-23,7,-25,7,-24,2.6f),p);
  Path body=new Path();body.moveTo(-24*d,-2.6f*d);body.lineTo(14*d,-2.6f*d);body.quadTo(24*d,-2*d,28*d,0);body.quadTo(24*d,2*d,14*d,2.6f*d);body.lineTo(-24*d,2.6f*d);body.close();
  p.setColor(0xffc3c9d4);c.drawPath(body,p);p.setColor(0xff9aa1ae);c.drawRect(-24*d,0.6f*d,14*d,2.6f*d,p);
 }
 void drawDrone(Canvas c,Drone dr){
  float a=(float)Math.atan2(dr.vy,dr.vx);c.save();c.translate(dr.x,dr.y);c.rotate((float)Math.toDegrees(a));
  if(dr.type==0)drawShahed(c,dr.t);else{c.scale(0.9f,0.9f);drawMissile(c,dr.t);}
  c.restore();
 }
 /** Pickup "technical" with a heavy machine gun on the bed and a gunner; side view, ground at y. */
 void drawTruck(Canvas c,float x,float y){
  c.save();c.translate(x,y);p.setStyle(Paint.Style.FILL);
  // gunner and pedestal behind the gun
  p.setColor(0xff2b3142);c.drawCircle(-26*d,-34*d,3.6f*d,p);c.drawPath(poly(d,-29,-30,-23,-30,-21,-16,-31,-16),p);
  p.setColor(0xff3b4252);c.drawRect(-17*d,-29*d,-13*d,-15*d,p);
  // gun (rotates around the pivot)
  float a=aim();c.save();c.translate(-15*d,-30*d);c.rotate((float)Math.toDegrees(a));
  p.setColor(0xff4b5263);c.drawRoundRect(-6*d,-3*d,6*d,3*d,1.5f*d,1.5f*d,p);p.setColor(0xff6b7280);c.drawRect(0,-1.3f*d,28*d,1.3f*d,p);p.setColor(0xff4b5263);c.drawRect(24*d,-2*d,30*d,2*d,p);
  p.setColor(0xff3b4252);c.drawRect(-3*d,-8*d,3*d,-3*d,p);
  if(muzzle>0){p.setColor(0xfffff3c4);c.drawPath(poly(d,30,0,37,-4,35,0,42,0,35,1,37,4),p);}
  c.restore();
  // bed, cab, windows, lower body, headlight
  p.setColor(0xff56603f);c.drawRoundRect(-37*d,-15*d,7*d,-8*d,1.5f*d,1.5f*d,p);
  Path cab=new Path();cab.moveTo(6*d,-8*d);cab.lineTo(6*d,-25*d);cab.quadTo(6*d,-27*d,8*d,-27*d);cab.lineTo(19*d,-27*d);cab.lineTo(27*d,-16*d);cab.lineTo(33*d,-15*d);cab.quadTo(35*d,-15*d,35*d,-13*d);cab.lineTo(35*d,-8*d);cab.close();
  p.setColor(0xff5f6a46);c.drawPath(cab,p);p.setColor(0xff1b2433);c.drawPath(poly(d,9,-24,18,-24,24,-16,9,-16),p);
  p.setColor(0xff4a5336);c.drawRoundRect(-38*d,-10*d,36*d,-4*d,2*d,2*d,p);p.setColor(0xfff5d58f);c.drawRect(33*d,-9*d,37*d,-6*d,p);
  for(float wx:new float[]{-24,22}){p.setColor(0xff0d0f14);c.drawCircle(wx*d,-4*d,7*d,p);p.setColor(0xff3b4252);c.drawCircle(wx*d,-4*d,3*d,p);}
  c.restore();
 }
 void overlay(Canvas c,float w,float h){
  p.setColor(0xb8070912);c.drawRect(0,0,w,h,p);t.setTextAlign(Paint.Align.CENTER);float cy=h*0.4f;
  if(state==ALERT){t.setTextSize(24*d);t.setColor(0xfff06a6e);c.drawText(txt[7],w/2,cy,t);t.setTextSize(14*d);t.setColor(0xffeef0f5);fit(c,txt[8],cy+28*d);
   float bw=Math.min(150*d,w*0.4f),bh=44*d,gap=12*d;btnShelter.set(w/2-bw-gap/2,cy+52*d,w/2-gap/2,cy+52*d+bh);btnResume.set(w/2+gap/2,cy+52*d,w/2+bw+gap/2,cy+52*d+bh);
   p.setColor(0xffeef0f5);c.drawRoundRect(btnShelter,10*d,10*d,p);p.setColor(0xff1a1e28);c.drawRoundRect(btnResume,10*d,10*d,p);
   t.setTextSize(14*d);t.setColor(0xff0b0d14);c.drawText(txt[9],btnShelter.centerX(),btnShelter.centerY()+5*d,t);t.setColor(0xffeef0f5);c.drawText(txt[10],btnResume.centerX(),btnResume.centerY()+5*d,t);return;}
  t.setTextSize(26*d);t.setColor(0xffeef0f5);c.drawText(state==OVER?txt[2]:txt[0],w/2,cy,t);
  t.setTextSize(14*d);t.setColor(0xffa3a9b8);
  if(state==OVER){t.setColor(0xfff5b94b);c.drawText(txt[3]+" "+score+"   "+txt[4]+" "+best,w/2,cy+30*d,t);t.setColor(0xffa3a9b8);fit(c,txt[1],cy+56*d);}
  else fit(c,state==PAUSED?txt[11]:txt[1],cy+30*d);
 }
 @Override public boolean onTouchEvent(MotionEvent e){
  float x=e.getX(),y=e.getY();
  switch(e.getActionMasked()){
   case MotionEvent.ACTION_DOWN:
    if(state==ALERT){if(btnShelter.contains(x,y)){host.shelter();}else if(btnResume.contains(x,y)){if(wave==0)start();else{state=PLAY;if(sfx!=null)sfx.resume();last=System.nanoTime();invalidate();}}return true;}
    if(state==READY||state==OVER){start();return true;}
    if(btnSound.contains(x,y)){sound=!sound;prefs.edit().putBoolean("ppoSound",sound).apply();if(!sound&&sfx!=null)sfx.buzz(0);invalidate();return true;}
    if(state==PAUSED){state=PLAY;if(sfx!=null)sfx.resume();last=System.nanoTime();invalidate();return true;}
    if(btnEw.contains(x,y)){jam();return true;}
    if(btnSam.contains(x,y)){launchSam();return true;}
    aimX=x;aimY=y;firing=true;fireIn=0;return true;
   case MotionEvent.ACTION_MOVE:aimX=x;aimY=y;return true;
   case MotionEvent.ACTION_UP:case MotionEvent.ACTION_CANCEL:firing=false;return true;
  }
  return super.onTouchEvent(e);
 }
 @Override protected void onDetachedFromWindow(){pause();super.onDetachedFromWindow();}
 void release(){if(sfx!=null){sfx.release();sfx=null;}}
 /** Centred hint; on a narrow screen it breaks at the middle dot or shrinks instead of running past the edges. */
 private void fit(Canvas c,String s,float y){
  float max=getWidth()-32*d,size=t.getTextSize();int cut=s.indexOf(" \u00b7 ");
  if(t.measureText(s)>max&&cut>0){fit(c,s.substring(0,cut),y);fit(c,s.substring(cut+3),y+20*d);return;}
  if(t.measureText(s)>max)t.setTextSize(size*max/t.measureText(s));c.drawText(s,getWidth()/2f,y,t);t.setTextSize(size);}
}
