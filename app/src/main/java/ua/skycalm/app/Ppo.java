package ua.skycalm.app;
import android.content.Context;
import android.graphics.*;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import java.util.*;

/**
 * "ППО · Нічна зміна": dynamic day/night tower defense & grinder mini game.
 * Hold to fire tracers, farm scrap/coins each run, upgrade RATE (Lv10), DMG (Lv10: twin/flak/triple),
 * autonomous rooftop TUR (Lv5, snapped flush to real building roofs), homing A-SAM (Lv5), EW+ (Lv3),
 * and city REPAIR/shield. Detailed Patriot/NASAMS launcher, heavy bombers & carrier superbosses.
 * EW (РЭБ) shatters boss armor shields! Overdrive removes heat and boosts fire rate.
 * Automatically pauses and offers the shelter when an official alert starts.
 */
final class Ppo extends View {
 interface Host {void shelter();}
 static final int READY=0,PLAY=1,PAUSED=2,OVER=3,ALERT=4;
 // type: 0 shahed, 1 cruise missile, 2 heavy armored, 3 swarm mini-drone, 4 ballistic diver, 5 EW jammer, 6 golden bonus
 static final class Drone {float x,y,vx,vy,t,spawnT,baseX,dir,bayGlow;int hp,maxHp,shield,maxShield,type;boolean jammed,boss,superBoss;}
 static final class Sam {float x,y,vx,vy,life;Drone target;boolean auto;}
 static final class Bullet {float x,y,vx,vy,life;int dmg;boolean flak,player;}
 static final class Spark {float x,y,vx,vy,life,max;int color;}
 static final class Building {float x,w,h;boolean[] lit;int cols,rows;}
 static final class Blast {float x,y,age,max,size;int color;}
 static final class Smoke {float x,y,r,vx,vy,life,max;}
 static final class Popup {float x,y,life,max;String text;int color;}

 final Host host;final String[] txt; // title, hint, gameOver, score, best, wave, overheat, alertTitle, alertBody, shelter, resume, pausedHint, ew, sam, restart
 final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG),t=new Paint(Paint.ANTI_ALIAS_FLAG);
 final Random rnd=new Random();
 final List<Drone> drones=new ArrayList<>();final List<Bullet> bullets=new ArrayList<>();final List<Spark> sparks=new ArrayList<>();
 final List<Building> city=new ArrayList<>();final List<Blast> blasts=new ArrayList<>();final List<Smoke> smokes=new ArrayList<>();final List<Popup> popups=new ArrayList<>();
 final int[] turretBld={-1,-1,-1};
 final List<float[]> stars=new ArrayList<>();
 final List<float[]> clouds=new ArrayList<>();
 int state=READY,score,best,wave,lives,maxLives=5,toSpawn,coins,repairsBought;
 int lvRate=1,lvDmg=1,lvAuto=0,lvSam=0,lvEw=0;
 float spawnIn,heat,fireIn,autoIn,autoSamIn,autoAngle=-1.2f,aimX,aimY,flash,muzzle,shake,recoil,clock,waveBanner,goldIn;
 float ew,samCharge,odCharge,overdrive,beam=-1.2f,samRecoil;
 float skyTopR=6,skyTopG=8,skyTopB=18,skyBotR=23,skyBotG=34,skyBotB=56,nightAmt=1f;
 boolean firing,cooling,bossWave,rushWave,jammedByEnemy;long last;
 final float d;RectF btnShelter=new RectF(),btnResume=new RectF(),btnRestart=new RectF();
 final android.content.SharedPreferences prefs;
 Sfx sfx;boolean sound;int ewCharges=1,combo;final List<Sam> sams=new ArrayList<>();
 final RectF btnEw=new RectF(),btnSam=new RectF(),btnOd=new RectF(),btnSound=new RectF(),btnPause=new RectF();
 final RectF btnRate=new RectF(),btnDmg=new RectF(),btnAuto=new RectF(),btnAutoSam=new RectF(),btnEwUpg=new RectF(),btnRepair=new RectF();

 // Sky palettes: 0 night, 1 dawn, 2 day, 3 dusk
 static final int[][] SKY_TOP={{6,8,18},{28,36,74},{62,114,174},{34,30,64}};
 static final int[][] SKY_BOT={{23,34,56},{216,124,92},{160,198,232},{196,98,74}};
 static final float[] NIGHT_TGT={1f,0.45f,0f,0.55f};

 Ppo(Context c,Host host,String[] txt){
  super(c);this.host=host;this.txt=txt;d=c.getResources().getDisplayMetrics().density;
  prefs=Repo.prefs(c);
  best=prefs.getInt("ppoBest",0);
  sound=prefs.getBoolean("ppoSound",true);
  t.setTypeface(Glass.medium(c));t.setFontFeatureSettings("tnum");
 }

 @Override protected void onSizeChanged(int w,int h,int ow,int oh){
  buildCity(w,h);stars.clear();clouds.clear();
  for(int i=0;i<88;i++)stars.add(new float[]{rnd.nextFloat()*w,rnd.nextFloat()*h*0.60f,0.6f+rnd.nextFloat()*1.25f,0.22f+rnd.nextFloat()*0.65f,rnd.nextFloat()*6.28f});
  for(int i=0;i<6;i++)clouds.add(new float[]{rnd.nextFloat()*w,h*(0.13f+rnd.nextFloat()*0.33f),(42+rnd.nextFloat()*56)*d,(14+rnd.nextFloat()*12)*d,(6+rnd.nextFloat()*10)*d});
 }
 float road(){return 10*d;}
 float cityTop(){return getHeight()-road()-cityH();}
 float cityH(){return Math.min(getHeight()*0.22f,140*d);}
 void buildCity(int w,int h){
  city.clear();float x=0,ch=Math.min(h*0.22f,140*d);
  while(x<w){Building b=new Building();b.w=(26+rnd.nextInt(38))*d;b.h=ch*(0.38f+rnd.nextFloat()*0.62f);b.h=Math.min(b.h,ch);b.x=x;b.cols=Math.max(1,(int)(b.w/(9*d)));b.rows=Math.max(1,(int)(b.h/(12*d)));
   b.lit=new boolean[b.cols*b.rows];for(int i=0;i<b.lit.length;i++)b.lit[i]=rnd.nextFloat()<0.55f;city.add(b);x+=b.w+2*d;}
  pickTurretBuildings(w);
 }
 void pickTurretBuildings(int w){
  float[] targets={w*0.22f,w*0.76f,w*0.38f};
  for(int i=0;i<3;i++){
   int bestIdx=-1;float bestScore=Float.MAX_VALUE;
   for(int j=0;j<city.size();j++){
    boolean used=false;for(int k=0;k<i;k++)if(turretBld[k]==j)used=true;
    if(used)continue;
    Building b=city.get(j);
    float cx=b.x+b.w/2f;
    // Avoid overlapping the SAM launcher at 0.86w or searchlight at 0.12w
    if(cx<36*d||cx>w-36*d)continue;
    float dist=Math.abs(cx-targets[i])+(b.w<28*d?40*d:0);
    if(dist<bestScore){bestScore=dist;bestIdx=j;}
   }
   turretBld[i]=bestIdx;
  }
 }
 float turretX(int i){
  int idx=i>=0&&i<3?turretBld[i]:-1;
  if(idx>=0&&idx<city.size()){Building b=city.get(idx);return b.x+b.w/2f;}
  return getWidth()*(i==0?0.22f:i==1?0.76f:0.38f);
 }
 float turretY(int i){
  int idx=i>=0&&i<3?turretBld[i]:-1;
  float ground=getHeight()-road();
  if(idx>=0&&idx<city.size()){return ground-city.get(idx).h;}
  return cityTop()+cityH()*0.35f;
 }

 int skyPhase(){return ((Math.max(1,wave)-1)/2)%4;}
 int rateCost(){return lvRate>=10?0:20+lvRate*lvRate*12;}
 int dmgCost(){return lvDmg>=10?0:25+lvDmg*lvDmg*16;}
 int autoCost(){return lvAuto>=5?0:45*(lvAuto+1)*(lvAuto+1);}
 int autoSamCost(){return lvSam>=5?0:70*(lvSam+1)*(lvSam+1);}
 int ewUpgCost(){return lvEw>=3?0:65*(lvEw+1)*(lvEw+1);}
 int repairCost(){return lives>=8?0:40+repairsBought*20;}
 int maxEwCharges(){return 2+lvEw;}

 void start(){
  if(sfx==null)sfx=new Sfx(getContext());sfx.resume();
  sams.clear();ew=0;ewCharges=1;samCharge=0;odCharge=0;overdrive=0;combo=0;shake=0;recoil=0;samRecoil=0;jammedByEnemy=false;
  coins=0; // fresh run always starts with 0 gold!
  lvRate=1;lvDmg=1;lvAuto=0;lvSam=0;lvEw=0;repairsBought=0;autoIn=0;autoSamIn=2.5f;goldIn=18f;
  skyTopR=SKY_TOP[0][0];skyTopG=SKY_TOP[0][1];skyTopB=SKY_TOP[0][2];
  skyBotR=SKY_BOT[0][0];skyBotG=SKY_BOT[0][1];skyBotB=SKY_BOT[0][2];nightAmt=1f;
  drones.clear();bullets.clear();sparks.clear();blasts.clear();smokes.clear();popups.clear();
  score=0;wave=0;lives=5;maxLives=5;heat=0;cooling=false;bossWave=false;rushWave=false;
  buildCity(getWidth(),getHeight());nextWave();state=PLAY;last=System.nanoTime();invalidate();
 }
 void nextWave(){
  if(wave>=1){
   ewCharges=Math.min(maxEwCharges(),ewCharges+1);
   int bonus=14+wave*6;coins+=bonus;
   popup(getWidth()/2f,getHeight()*0.30f,"+"+bonus+" \u25c6",0xff4cc38a);
  }
  wave++;
  bossWave=wave%5==0;
  rushWave=!bossWave&&wave>=7&&wave%6==1;
  toSpawn=rushWave?11+wave*2:bossWave?5+wave*2:5+wave*2;
  spawnIn=rushWave?0.55f:1.0f;waveBanner=2.3f;
  if(sound&&sfx!=null)sfx.wave(bossWave||rushWave);
  if(bossWave)spawnBoss();
 }
 void pause(){if(state==PLAY){state=PAUSED;firing=false;invalidate();}if(sfx!=null)sfx.stopAll();}
 void alert(boolean on){if(on&&state!=OVER&&state!=ALERT){state=ALERT;firing=false;if(sfx!=null)sfx.stopAll();invalidate();}}

 void spawnBoss(){
  float w=getWidth();
  if(wave%10==0){
   Drone dr=new Drone();dr.type=2;dr.boss=true;dr.superBoss=true;
   dr.maxHp=dr.hp=55+wave*10;
   dr.maxShield=dr.shield=26+wave*4;
   dr.x=w*0.5f;dr.baseX=w*0.5f;dr.y=-58*d;dr.dir=1f;dr.spawnT=3.2f;
   dr.vx=38*d;dr.vy=14*d;
   drones.add(dr);
   return;
  }
  int count=wave>=15?2:1;
  for(int i=0;i<count;i++){
   Drone dr=new Drone();
   dr.type=2;dr.boss=true;dr.maxHp=dr.hp=22+wave*6;
   dr.maxShield=dr.shield=10+wave*2;
   dr.x=w*(count==1?0.5f:(i==0?0.32f:0.68f))+(rnd.nextFloat()-0.5f)*40*d;dr.y=-42*d;
   float tx=w*(0.25f+rnd.nextFloat()*0.5f),ty=cityTop()+6*d;
   float dx=tx-dr.x,dy=ty-dr.y,len=Math.max(1,(float)Math.hypot(dx,dy));
   float sp=(22+Math.min(24,wave*1.9f))*d;dr.vx=dx/len*sp;dr.vy=dy/len*sp;
   drones.add(dr);
  }
 }
 void spawnGold(){
  float w=getWidth(),h=getHeight();
  Drone dr=new Drone();dr.type=6;dr.maxHp=dr.hp=3+wave/6;
  boolean fromLeft=rnd.nextBoolean();
  dr.x=fromLeft?-24*d:w+24*d;dr.y=h*(0.21f+rnd.nextFloat()*0.15f);
  dr.vx=(fromLeft?1:-1)*(118+Math.min(60,wave*2.2f))*d;dr.vy=(rnd.nextFloat()-0.5f)*10*d;
  drones.add(dr);
 }
 void spawn(){
  float w=getWidth();
  float r=rnd.nextFloat();
  int extra=Math.max(0,wave-12);
  if(wave>=8&&r<0.11f){
   Drone dr=new Drone();dr.type=5;dr.maxHp=dr.hp=4+wave/4+extra/3;
   dr.x=w*(0.18f+rnd.nextFloat()*0.64f);dr.y=-28*d;
   float tx=w*(0.22f+rnd.nextFloat()*0.56f),ty=cityTop()+8*d;
   float dx=tx-dr.x,dy=ty-dr.y,len=Math.max(1,(float)Math.hypot(dx,dy));
   float sp=(26+Math.min(34,wave*1.5f))*d;dr.vx=dx/len*sp;dr.vy=dy/len*sp;drones.add(dr);return;
  }
  if(wave>=7&&r<0.22f){
   Drone dr=new Drone();dr.type=4;dr.maxHp=dr.hp=2+wave/7+extra/4;
   dr.x=w*(0.12f+rnd.nextFloat()*0.76f);dr.y=-28*d;
   float tx=w*(0.12f+rnd.nextFloat()*0.76f),ty=cityTop()+6*d;
   float dx=tx-dr.x,dy=ty-dr.y,len=Math.max(1,(float)Math.hypot(dx,dy));
   float sp=(118+Math.min(115,wave*4.8f))*d;dr.vx=dx/len*sp;dr.vy=dy/len*sp;drones.add(dr);return;
  }
  if(wave>=6&&r<0.39f){
   int pack=3+(wave>=10?1:0)+(rushWave?1:0);float cx=w*(0.15f+rnd.nextFloat()*0.7f);
   for(int i=0;i<pack;i++){
    Drone dr=new Drone();dr.type=3;dr.maxHp=dr.hp=1+extra/6;
    dr.x=cx+(rnd.nextFloat()-0.5f)*52*d;dr.y=-18*d-i*14*d;
    float tx=w*(0.1f+rnd.nextFloat()*0.8f),ty=cityTop()+8*d;
    float dx=tx-dr.x,dy=ty-dr.y,len=Math.max(1,(float)Math.hypot(dx,dy));
    float sp=(60+Math.min(82,wave*3.5f))*d;dr.vx=dx/len*sp;dr.vy=dy/len*sp;drones.add(dr);
   }
   return;
  }
  Drone dr=new Drone();
  boolean jet=wave>=3&&rnd.nextFloat()<0.15f+Math.min(0.22f,wave*0.012f);
  boolean heavy=!jet&&wave>=4&&rnd.nextFloat()<0.24f;
  dr.type=jet?1:heavy?2:0;
  dr.maxHp=dr.hp=jet?(1+wave/9+extra/5):heavy?(6+wave/2+wave/4+extra/2):(2+wave/4+extra/4);
  int side=rnd.nextInt(rushWave?3:4);
  if(side==0){dr.x=-24*d;dr.y=rnd.nextFloat()*getHeight()*0.28f;}
  else if(side==1){dr.x=w+24*d;dr.y=rnd.nextFloat()*getHeight()*0.28f;}
  else{dr.x=rnd.nextFloat()*w;dr.y=-24*d;}
  float tx=w*(0.1f+rnd.nextFloat()*0.8f),ty=cityTop()+8*d;
  float dx=tx-dr.x,dy=ty-dr.y,len=Math.max(1,(float)Math.hypot(dx,dy));
  float speed=(36+Math.min(85,wave*4.4f))*d*(jet?2.4f:heavy?0.72f:1f);
  dr.vx=dx/len*speed;dr.vy=dy/len*speed;drones.add(dr);
 }
 float pivotX(){return getWidth()/2f-15*d;}
 float pivotY(){return getHeight()-4*d-30*d;}
 float samX(){return getWidth()*0.86f;}
 float samY(){return getHeight()-road();}
 float aim(){
  float a=(float)Math.atan2(aimY-pivotY(),aimX-pivotX());
  float min=(float)Math.toRadians(-172),max=(float)Math.toRadians(-8);
  if(a>0)a=a>Math.PI/2?min:max;
  return Math.max(min,Math.min(max,a));
 }
 void fire(){
  float base=aim();float v=(640+lvRate*32)*d;
  float gx=pivotX()+(float)Math.cos(base)*34*d,gy=pivotY()+(float)Math.sin(base)*34*d;
  muzzle=0.055f;recoil=Math.min(5*d,recoil+3.0f*d);
  boolean twin=lvDmg>=3,triple=lvDmg>=8,flak=lvDmg>=5;
  int streams=triple?3:twin?2:1;
  for(int i=0;i<streams;i++){
   float fan=triple?(i-1)*0.055f:twin?(i==0?-0.035f:0.035f):0;
   float ang=base+fan+(rnd.nextFloat()-0.5f)*0.04f;
   Bullet b=new Bullet();b.x=gx;b.y=gy;b.vx=(float)Math.cos(ang)*v;b.vy=(float)Math.sin(ang)*v;b.life=1.4f;
   b.dmg=1+(lvDmg-1)/2+(flak?1:0);b.flak=flak;b.player=true;
   bullets.add(b);
  }
  if(sound&&sfx!=null)sfx.shot();
  if(overdrive<=0){heat+=Math.max(2.6f,7.0f-lvRate*0.48f);if(heat>=100){heat=100;cooling=true;}}
  if(rnd.nextFloat()<0.35f)smoke(gx,gy,3*d,0.5f);
 }
 void fireAuto(float dt){
  if(lvAuto<=0||drones.isEmpty())return;
  autoIn-=dt;if(autoIn>0)return;
  float baseCd=Math.max(0.18f,0.60f-lvAuto*0.082f);
  autoIn=jammedByEnemy?baseCd*2.1f:baseCd;
  int count=Math.min(3,(lvAuto+1)/2);
  boolean flak=lvAuto>=4;
  for(int i=0;i<count;i++){
   float tx=turretX(i),ty=turretY(i)-6*d;
   Drone target=null;float bestD=Float.MAX_VALUE;
   for(Drone dr:drones){if(dr.type==6)continue;float dist=(float)Math.hypot(dr.x-tx,dr.y-ty);if(dist<bestD){bestD=dist;target=dr;}}
   if(target==null)return;
   float a=(float)Math.atan2(target.y-ty,target.x-tx);autoAngle=a;
   float v=600*d;
   int streams=lvAuto>=5?2:1;
   for(int s=0;s<streams;s++){
    float ang=a+(streams==2?(s==0?-0.04f:0.04f):0);
    Bullet b=new Bullet();b.x=tx+(float)Math.cos(a)*12*d;b.y=ty+(float)Math.sin(a)*12*d;
    b.vx=(float)Math.cos(ang)*v;b.vy=(float)Math.sin(ang)*v;b.life=1.2f;b.dmg=1+lvAuto/2;b.flak=flak;b.player=false;
    bullets.add(b);
   }
   if(sound&&sfx!=null&&i==0)sfx.shot();
  }
 }
 void fireAutoSam(float dt){
  if(lvSam<=0||drones.isEmpty())return;
  autoSamIn-=dt;if(autoSamIn>0)return;
  Drone target=null;
  for(Drone dr:drones){
   if(dr.type==6)continue;
   int prio=dr.superBoss?6:dr.boss?5:dr.type==5?5:dr.type==4?4:dr.type==1?3:dr.type==2?2:1;
   int curP=target==null?-1:(target.superBoss?6:target.boss?5:target.type==5?5:target.type==4?4:target.type==1?3:target.type==2?2:1);
   if(target==null||prio>curP||(prio==curP&&dr.y>target.y))target=dr;
  }
  if(target==null)return;
  float baseCd=Math.max(1.5f,4.8f-lvSam*0.64f);
  autoSamIn=jammedByEnemy?baseCd*2.0f:baseCd;
  int salvo=lvSam>=4?2:1;
  float lx=samX(),ly=samY();
  for(int i=0;i<salvo;i++){
   Sam m=new Sam();m.x=lx-8*d+(i==0?0:-10*d);m.y=ly-34*d;
   m.vx=(i==0?-26:26)*d;m.vy=-310*d;m.life=4f;m.target=target;m.auto=true;sams.add(m);
   blast(m.x,m.y,11*d,0xfff5b94b);
  }
  samRecoil=4*d;
  if(sound&&sfx!=null)sfx.sam();
 }
 void burst(float x,float y,int color,int n,float speed){
  for(int i=0;i<n;i++){Spark s=new Spark();s.x=x;s.y=y;double a=rnd.nextDouble()*Math.PI*2;float v=(0.3f+rnd.nextFloat())*speed*d;s.vx=(float)Math.cos(a)*v;s.vy=(float)Math.sin(a)*v;s.max=s.life=0.4f+rnd.nextFloat()*0.5f;s.color=color;sparks.add(s);}
 }
 void blast(float x,float y,float size,int color){
  Blast b=new Blast();b.x=x;b.y=y;b.size=size;b.max=0.55f;b.color=color;blasts.add(b);
  for(int i=0;i<5;i++)smoke(x+(rnd.nextFloat()-0.5f)*size*0.6f,y+(rnd.nextFloat()-0.5f)*size*0.6f,size*0.35f,1.5f);
 }
 void smoke(float x,float y,float r,float life){
  Smoke m=new Smoke();m.x=x;m.y=y;m.r=r;m.vx=(rnd.nextFloat()-0.5f)*10*d;m.vy=-(6+rnd.nextFloat()*10)*d;m.max=m.life=life;smokes.add(m);
 }
 void popup(float x,float y,String s,int color){Popup q=new Popup();q.x=x;q.y=y;q.text=s;q.color=color;q.max=q.life=0.95f;popups.add(q);}
 boolean damageDrone(Drone dr,int dmg,boolean isPlayer,boolean isManualSam,float hx,float hy){
  if(dr.shield>0){
   int sDmg=isManualSam?dmg:isPlayer?dmg:Math.max(1,(int)(dmg*0.3f));
   dr.shield=Math.max(0,dr.shield-sDmg);
   burst(hx,hy,0xff56b4ff,isPlayer?6:3,75);
   if(dr.shield==0){
    shake=Math.max(shake,10*d);blast(dr.x,dr.y,dr.superBoss?82*d:58*d,0xff56b4ff);
    popup(dr.x,dr.y-28*d,"SHIELD BREAK!",0xff56b4ff);
    if(sound&&sfx!=null)sfx.boom(0.8f);
   }
   return false;
  }
  boolean crit=false;
  if(dr.superBoss&&isPlayer){
   float wingOff=38*d;
   if(Math.hypot(hx-(dr.x-wingOff),hy-(dr.y+2*d))<18*d||Math.hypot(hx-(dr.x+wingOff),hy-(dr.y+2*d))<18*d){
    dmg*=2;crit=true;burst(hx,hy,0xfffff3c4,10,120);popup(hx,hy-12*d,"CRIT \u00d72",0xfffff3c4);
   }
  }
  dr.hp-=dmg;
  burst(hx,hy,crit?0xffffffff:0xfff5b94b,isPlayer?5:3,65);
  return dr.hp<=0;
 }
 void killed(Drone dr){
  boolean inBeam=lit(dr);
  combo++;
  int waveMult=1+wave/10;
  if(dr.type==6){
   int loot=35*waveMult;coins+=loot;score+=100;
   samCharge=Math.min(1,samCharge+0.5f);odCharge=Math.min(1,odCharge+0.35f);
   blast(dr.x,dr.y,42*d,0xffffd700);burst(dr.x,dr.y,0xffffd700,28,160);
   popup(dr.x,dr.y-12*d,"GOLD +"+loot+"\u25c6",0xffffd700);
   if(sound&&sfx!=null){sfx.coin();sfx.upgrade();}
   return;
  }
  int pts=(dr.superBoss?500:dr.boss?160:dr.type==5?70:dr.type==4?55:dr.type==2?45:dr.type==1?25:dr.type==3?8:10)+(inBeam?5:0)+(combo>=10?15:combo>=6?10:combo>=3?5:0);
  int loot=((dr.superBoss?180:dr.boss?80:dr.type==5?26:dr.type==4?20:dr.type==2?16:dr.type==1?12:dr.type==3?3:5)+(inBeam?3:0))*waveMult;
  score+=pts;coins+=loot;
  samCharge=Math.min(1,samCharge+(dr.superBoss?1f:dr.boss?0.6f:combo>=10?1/6f:1/8f));
  odCharge=Math.min(1,odCharge+(dr.superBoss?0.6f:dr.boss?0.35f:0.06f));
  if(dr.boss||dr.type==4||dr.type==1||dr.type==5)shake=Math.max(shake,dr.superBoss?18*d:dr.boss?14*d:7*d);
  blast(dr.x,dr.y,dr.superBoss?92*d:dr.boss?58*d:dr.type==5?40*d:dr.type==2?36*d:dr.type==4?34*d:dr.type==1?30*d:dr.type==3?18*d:24*d,dr.type==5?0xffb57cff:0xfff5b94b);
  burst(dr.x,dr.y,dr.type==5?0xffb57cff:dr.boss||dr.type==4?0xfff06a6e:0xfff5b94b,dr.superBoss?52:dr.boss?34:16,dr.superBoss?230:dr.boss?190:120);
  popup(dr.x,dr.y-10*d,"+"+loot+"\u25c6"+(combo>=3?" \u00d7"+combo:""),dr.boss||inBeam||combo>=10?0xff4cc38a:0xfff5b94b);
  if(sound&&sfx!=null){sfx.boom(dr.boss?1f:dr.type==3?0.3f:0.5f);if(dr.boss||dr.type==2||dr.type==4||dr.type==5||rnd.nextFloat()<0.3f)sfx.coin();}
 }
 float beamX(){return getWidth()*0.12f;}
 float beamY(){return getHeight()-road();}
 boolean lit(Drone dr){if(nightAmt<0.25f)return false;float a=(float)Math.atan2(dr.y-beamY(),dr.x-beamX());return Math.abs(a-beam)<0.14f;}
 void jam(){
  if(ewCharges<=0||ew>0)return;
  ewCharges--;ew=3f+lvEw*1.1f;performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
  int broken=0;
  for(Drone dr:drones){
   if(dr.boss&&dr.shield>0){
    dr.shield=0;broken++;
    dr.hp-=4+lvEw*4;
    blast(dr.x,dr.y,dr.superBoss?88*d:62*d,0xff56b4ff);
    burst(dr.x,dr.y,0xff56b4ff,30,180);
    popup(dr.x,dr.y-28*d,"EW BREAK!",0xff56b4ff);
   }else if(!dr.boss&&dr.type!=1&&dr.type!=4&&dr.type!=6&&!dr.jammed){
    dr.jammed=true;double turn=Math.toRadians((rnd.nextBoolean()?1:-1)*(40+rnd.nextInt(40)));
    float vx=dr.vx,vy=dr.vy;dr.vx=(float)(vx*Math.cos(turn)-vy*Math.sin(turn))*0.6f;dr.vy=(float)(vx*Math.sin(turn)+vy*Math.cos(turn))*0.6f;
   }
  }
  if(broken>0){shake=Math.max(shake,12*d);if(sound&&sfx!=null)sfx.boom(0.85f);}
 }
 void launchSam(){
  if(samCharge<1)return;Drone target=null;
  for(Drone dr:drones){if(dr.type==6)continue;if(target==null||dr.superBoss||dr.boss||dr.type==5||dr.type==4||(dr.type>target.type&&!target.boss&&target.type!=4&&target.type!=5)||(dr.type==target.type&&dr.y>target.y))target=dr;}
  if(target==null)return;
  samCharge=0;float lx=samX(),ly=samY();
  Sam m=new Sam();m.x=lx-8*d;m.y=ly-34*d;m.vx=-16*d;m.vy=-310*d;m.life=4f;m.target=target;sams.add(m);
  samRecoil=5*d;
  if(sound&&sfx!=null)sfx.sam();blast(m.x,m.y,15*d,0xfff5b94b);
 }
 void startOverdrive(){
  if(odCharge<1||overdrive>0)return;
  odCharge=0;overdrive=5.5f;heat=0;cooling=false;
  performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
  if(sound&&sfx!=null)sfx.upgrade();
  popup(getWidth()/2f,getHeight()*0.36f,"OVERDRIVE!",0xff4cc38a);
 }
 void tryBuy(int kind){
  int cost=kind==0?rateCost():kind==1?dmgCost():kind==2?autoCost():kind==3?autoSamCost():kind==4?ewUpgCost():repairCost();
  if(cost<=0||coins<cost)return;
  coins-=cost;
  String msg;
  if(kind==0){lvRate++;msg="RATE LV"+lvRate;}
  else if(kind==1){lvDmg++;msg="DMG LV"+lvDmg;}
  else if(kind==2){lvAuto++;msg="TUR LV"+lvAuto;}
  else if(kind==3){lvSam++;msg="A-SAM LV"+lvSam;}
  else if(kind==4){lvEw++;ewCharges=Math.min(maxEwCharges(),ewCharges+1);msg="EW+ LV"+lvEw;}
  else{repairsBought++;lives=Math.min(8,lives+1);maxLives=Math.max(maxLives,lives);for(Building b:city)for(int i=0;i<b.lit.length;i++)if(!b.lit[i]&&rnd.nextFloat()<0.35f)b.lit[i]=true;msg="+1 HP";}
  performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
  if(sound&&sfx!=null)sfx.upgrade();
  popup(getWidth()/2f,getHeight()*0.58f,msg,0xff4cc38a);
 }
 void stepExtras(float dt){
  if(ew>0)ew=Math.max(0,ew-dt);
  if(overdrive>0)overdrive=Math.max(0,overdrive-dt);
  if(waveBanner>0)waveBanner=Math.max(0,waveBanner-dt);
  samRecoil=Math.max(0,samRecoil-14*d*dt);
  int sp=skyPhase();float k=Math.min(1,dt*0.75f);
  skyTopR+=(SKY_TOP[sp][0]-skyTopR)*k;skyTopG+=(SKY_TOP[sp][1]-skyTopG)*k;skyTopB+=(SKY_TOP[sp][2]-skyTopB)*k;
  skyBotR+=(SKY_BOT[sp][0]-skyBotR)*k;skyBotG+=(SKY_BOT[sp][1]-skyBotG)*k;skyBotB+=(SKY_BOT[sp][2]-skyBotB)*k;
  nightAmt+=(NIGHT_TGT[sp]-nightAmt)*k;
  for(float[] cl:clouds){cl[0]+=cl[4]*dt;if(cl[0]-cl[2]>getWidth()+20*d)cl[0]=-cl[2]-20*d;}
  jammedByEnemy=false;for(Drone dr:drones)if(dr.type==5&&!dr.jammed){jammedByEnemy=true;break;}
  float target=(float)Math.atan2(aimY-beamY(),aimX-beamX());
  if(!firing&&!drones.isEmpty()){
   Drone prio=null;for(Drone dr:drones)if(dr.type!=6&&(prio==null||dr.boss||dr.type==4||(dr.y>prio.y&&!prio.boss&&prio.type!=4)))prio=dr;
   if(prio!=null)target=(float)Math.atan2(prio.y-beamY(),prio.x-beamX());
  }
  if(aimY==0&&aimX==0&&drones.isEmpty())target=-1.1f;
  target=Math.max(-3.0f,Math.min(-0.15f,target));beam+=(target-beam)*Math.min(1,dt*2.8f);
  for(Iterator<Sam> it=sams.iterator();it.hasNext();){Sam m=it.next();m.life-=dt;
   if(m.target!=null&&!drones.contains(m.target)){m.target=null;for(Drone dr:drones)if(dr.type!=6&&(m.target==null||dr.y>m.target.y))m.target=dr;}
   float spM=(m.auto?410:450)*d;if(m.target!=null){float dx=m.target.x-m.x,dy=m.target.y-m.y,len=Math.max(1,(float)Math.hypot(dx,dy));float ks=Math.min(1,dt*6f);m.vx+=(dx/len*spM-m.vx)*ks;m.vy+=(dy/len*spM-m.vy)*ks;}
   m.x+=m.vx*dt;m.y+=m.vy*dt;if(rnd.nextFloat()<0.8f)smoke(m.x,m.y,2.5f*d,0.9f);
   boolean hit=m.target!=null&&Math.hypot(m.target.x-m.x,m.target.y-m.y)<(m.target.superBoss?38:22)*d;
   if(hit||m.life<=0||m.y<-40*d){it.remove();if(hit){shake=Math.max(shake,m.auto?7*d:12*d);blast(m.x,m.y,m.auto?52*d:68*d,0xfff5b94b);if(sound&&sfx!=null)sfx.boom(m.auto?0.75f:1f);
     float rad=(m.auto?48:68)*d;
     for(Iterator<Drone> di=drones.iterator();di.hasNext();){Drone dr=di.next();if(dr.type==6)continue;if(Math.hypot(dr.x-m.x,dr.y-m.y)<rad+(dr.superBoss?28*d:0)){
      if(dr.boss){if(damageDrone(dr,m.auto?6+lvSam*2:16+lvEw*4,!m.auto,!m.auto,m.x,m.y)){di.remove();killed(dr);}}
      else{di.remove();killed(dr);}}}}}
  }
  if(sound&&sfx!=null){int n=0;for(Drone dr:drones)if(dr.type!=1&&dr.type!=4&&dr.type!=6&&!dr.jammed)n++;sfx.buzz(Math.min(0.45f,n*0.075f));}
 }
 void drawSamLauncher(Canvas c,float x,float y){
  c.save();c.translate(x,y);p.setStyle(Paint.Style.FILL);
  // Stabilizing outriggers
  p.setColor(0xff2b3142);c.drawRect(-26*d,-3*d,-18*d,0,p);c.drawRect(18*d,-3*d,26*d,0,p);
  // Armored chassis bed
  p.setColor(0xff4a5336);c.drawRoundRect(-22*d,-12*d,22*d,-4*d,2*d,2*d,p);
  p.setColor(0xff56603f);c.drawRoundRect(-19*d,-14*d,19*d,-10*d,1.5f*d,1.5f*d,p);
  // Dual wheels
  for(float wx:new float[]{-13,13}){p.setColor(0xff0d0f14);c.drawCircle(wx*d,-4*d,6*d,p);p.setColor(0xff3b4252);c.drawCircle(wx*d,-4*d,2.5f*d,p);}
  // Radar mast + dish at rear right
  p.setColor(0xff3b4252);c.drawRect(12*d,-26*d,15*d,-12*d,p);
  p.setColor(0xff6b7487);c.drawRoundRect(9*d,-30*d,19*d,-23*d,2*d,2*d,p);
  p.setColor(jammedByEnemy?0xffb57cff:(lvSam>0||samCharge>=1)?0xff4cc38a:0xff8790a4);
  c.drawCircle(14*d,-32*d,2.2f*d,p);
  // Turret ring & pedestal
  p.setColor(0xff2e3444);c.drawRoundRect(-9*d,-18*d,5*d,-12*d,2*d,2*d,p);
  // Tilted 4-tube Patriot/NASAMS canister pod
  c.save();c.translate(-2*d,-18*d);c.rotate(-62);c.translate(-samRecoil,0);
  p.setColor(0xff555e43);c.drawRoundRect(-10*d,-7*d,22*d,7*d,2*d,2*d,p);
  p.setColor(0xff3a4230);c.drawRect(-10*d,-2*d,22*d,2*d,p); // tube divider
  p.setColor(0xff232833);c.drawRect(20*d,-6.2f*d,23*d,-0.8f*d,p);c.drawRect(20*d,0.8f*d,23*d,6.2f*d,p); // dark muzzle caps
  p.setColor(0xff8a9470);c.drawRect(-4*d,-7*d,-2*d,7*d,p);c.drawRect(10*d,-7*d,12*d,7*d,p); // metal straps
  if(samCharge>=1){p.setColor(0xfff5b94b);c.drawCircle(21*d,-3.5f*d,1.8f*d,p);c.drawCircle(21*d,3.5f*d,1.8f*d,p);}
  c.restore();
  c.restore();
 }
 void drawExtras(Canvas c,float w,float h){
  if(nightAmt>0.12f){
   float bx=beamX(),by=beamY(),len=Math.max(w,h)*1.3f,hw=0.13f;Path beamPath=new Path();beamPath.moveTo(bx,by);
   beamPath.lineTo(bx+(float)Math.cos(beam-hw)*len,by+(float)Math.sin(beam-hw)*len);beamPath.lineTo(bx+(float)Math.cos(beam+hw)*len,by+(float)Math.sin(beam+hw)*len);beamPath.close();
   int a1=(int)(72*nightAmt),a2=(int)(22*nightAmt);
   p.setShader(new RadialGradient(bx,by,len,new int[]{Color.argb(a1,238,240,245),Color.argb(a2,238,240,245),0x00eef0f5},new float[]{0,0.45f,1},Shader.TileMode.CLAMP));c.drawPath(beamPath,p);p.setShader(null);
   p.setColor(0xff3b4252);c.drawRoundRect(bx-7*d,by-9*d,bx+7*d,by,2*d,2*d,p);
   p.setColor(0xfffff3c4);p.setAlpha((int)(255*nightAmt));c.drawCircle(bx+(float)Math.cos(beam)*5*d,by-6*d+(float)Math.sin(beam)*3*d,3*d,p);p.setAlpha(255);
  }else{
   float bx=beamX(),by=beamY();p.setColor(0xff3b4252);c.drawRoundRect(bx-7*d,by-9*d,bx+7*d,by,2*d,2*d,p);
  }
  if(ew>0){float k=(3f+lvEw*1.1f-ew)%0.6f/0.6f;p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.2f*d);p.setColor(0xff56b4ff);for(int i=0;i<3;i++){float r=(k+i/3f)%1f;p.setAlpha((int)(140*(1-r)));c.drawCircle(pivotX(),pivotY(),r*Math.max(w,h)*0.85f,p);}p.setStyle(Paint.Style.FILL);p.setAlpha(255);}
 }
 void drawTurrets(Canvas c){
  int count=Math.min(3,(lvAuto+1)/2);
  for(int i=0;i<count;i++){
   float tx=turretX(i),ty=turretY(i);
   // Anchored roof pedestal & legs seated flush into building roof
   p.setColor(0xff1b202c);c.drawRect(tx-10*d,ty-2*d,tx+10*d,ty+3*d,p);
   p.setColor(0xff2b3142);c.drawRoundRect(tx-7.5f*d,ty-9*d,tx+7.5f*d,ty-1*d,3*d,3*d,p);
   p.setColor(jammedByEnemy?0xffb57cff:lvAuto>=4?0xfff5b94b:0xff4cc38a);c.drawCircle(tx,ty-6*d,3.2f*d,p);
   c.save();c.translate(tx,ty-6*d);c.rotate((float)Math.toDegrees(autoAngle));
   p.setColor(0xffc3c9d4);
   if(lvAuto>=5){c.drawRect(0,-2.6f*d,14*d,-0.6f*d,p);c.drawRect(0,0.6f*d,14*d,2.6f*d,p);}
   else{c.drawRect(0,-1.5f*d,13*d,1.5f*d,p);}
   c.restore();
  }
 }
 void drawSams(Canvas c){
  for(Sam m:sams){float a=(float)Math.atan2(m.vy,m.vx);c.save();c.translate(m.x,m.y);c.rotate((float)Math.toDegrees(a));
   p.setColor(m.auto?0xff4cc38a:0xfff5b94b);c.drawPath(poly(d,-8,-1.5f,-16,0,-8,1.5f),p);p.setColor(0xffeef0f5);c.drawRoundRect(-8*d,-1.6f*d,8*d,1.6f*d,1.6f*d,1.6f*d,p);p.setColor(0xffc3c9d4);c.drawPath(poly(d,-8,-1.6f,-11,-5,-6,-1.6f),p);c.drawPath(poly(d,-8,1.6f,-11,5,-6,1.6f),p);c.restore();}
 }
 void drawButtons(Canvas c,float w,float h){
  float bw=70*d,bh=36*d,y=h-road()-bh-46*d;
  btnEw.set(12*d,y,12*d+bw,y+bh);btnSam.set(w-12*d-bw,y,w-12*d,y+bh);
  // Top control strip (Row 3, safely below Score/Best/Lives/Heat!)
  float cy=64*d,ch=25*d,sW=32*d,pW=32*d,odW=76*d,g=6*d,total=sW+pW+odW+g*2,sxC=(w-total)/2f;
  btnSound.set(sxC,cy,sxC+sW,cy+ch);
  btnPause.set(sxC+sW+g,cy,sxC+sW+g+pW,cy+ch);
  btnOd.set(sxC+sW+pW+g*2,cy,sxC+sW+pW+g*2+odW,cy+ch);
  p.setColor(0xb81a1e28);c.drawRoundRect(btnSound,9*d,9*d,p);c.drawRoundRect(btnPause,9*d,9*d,p);
  p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.1f*d);p.setColor(0x33eef0f5);c.drawRoundRect(btnSound,9*d,9*d,p);c.drawRoundRect(btnPause,9*d,9*d,p);p.setStyle(Paint.Style.FILL);
  // speaker glyph
  float sxI=btnSound.centerX()-4*d,syI=btnSound.centerY();p.setColor(sound?0xffeef0f5:0xff8790a4);
  c.drawPath(poly(1,sxI-3.5f*d,syI-2.5f*d,sxI,syI-2.5f*d,sxI+4*d,syI-6*d,sxI+4*d,syI+6*d,sxI,syI+2.5f*d,sxI-3.5f*d,syI+2.5f*d),p);
  p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.5f*d);if(sound){c.drawArc(sxI+2.5f*d,syI-5*d,sxI+9.5f*d,syI+5*d,-50,100,false,p);}else{c.drawLine(sxI+6.5f*d,syI-3.5f*d,sxI+12.5f*d,syI+3.5f*d,p);c.drawLine(sxI+12.5f*d,syI-3.5f*d,sxI+6.5f*d,syI+3.5f*d,p);}p.setStyle(Paint.Style.FILL);
  // pause glyph
  float pxI=btnPause.centerX(),pyI=btnPause.centerY();p.setColor(0xffeef0f5);
  c.drawRoundRect(pxI-4.2f*d,pyI-5.2f*d,pxI-1.3f*d,pyI+5.2f*d,1*d,1*d,p);
  c.drawRoundRect(pxI+1.3f*d,pyI-5.2f*d,pxI+4.2f*d,pyI+5.2f*d,1*d,1*d,p);
  // Overdrive pill
  boolean odOk=odCharge>=1&&overdrive<=0;
  p.setColor(overdrive>0?0xe61c3d2d:odOk?0xe61a1e28:0xb81a1e28);c.drawRoundRect(btnOd,9*d,9*d,p);
  p.setColor(0x444cc38a);c.drawRoundRect(btnOd.left,btnOd.top,btnOd.left+btnOd.width()*(overdrive>0?overdrive/5.5f:odCharge),btnOd.bottom,9*d,9*d,p);
  p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.2f*d);p.setColor(overdrive>0||odOk?0xff4cc38a:0x33eef0f5);c.drawRoundRect(btnOd,9*d,9*d,p);p.setStyle(Paint.Style.FILL);
  t.setTextAlign(Paint.Align.CENTER);t.setTextSize(10f*d);t.setColor(overdrive>0||odOk?0xffeef0f5:0xff9aa3b5);c.drawText(overdrive>0?"OD "+(int)Math.ceil(overdrive)+"s":"OD "+(int)(odCharge*100)+"%",btnOd.centerX(),btnOd.centerY()+3.5f*d,t);
  // Bottom EW & SAM buttons
  boolean ewOk=ewCharges>0&&ew<=0;p.setColor(ewOk?0xe61a1e28:0xaa1a1e28);c.drawRoundRect(btnEw,12*d,12*d,p);
  p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.5f*d);p.setColor(ewOk?0xff56b4ff:0x33eef0f5);c.drawRoundRect(btnEw,12*d,12*d,p);p.setStyle(Paint.Style.FILL);
  t.setTextSize(12*d);t.setColor(ewOk?0xffeef0f5:0xff8790a4);c.drawText(txt[12]+(ewCharges>0?" \u00d7"+ewCharges:""),btnEw.centerX(),btnEw.centerY()+4.5f*d,t);
  if(ew>0){p.setColor(0xff56b4ff);c.drawRect(btnEw.left+8*d,btnEw.bottom-5*d,btnEw.left+8*d+(bw-16*d)*ew/(3f+lvEw*1.1f),btnEw.bottom-3*d,p);}
  boolean samOk=samCharge>=1;p.setColor(samOk?0xe61a1e28:0xaa1a1e28);c.drawRoundRect(btnSam,12*d,12*d,p);
  p.setColor(0x33f5b94b);c.drawRoundRect(btnSam.left,btnSam.top,btnSam.left+bw*samCharge,btnSam.bottom,12*d,12*d,p);
  p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.5f*d);p.setColor(samOk?0xfff5b94b:0x33eef0f5);c.drawRoundRect(btnSam,12*d,12*d,p);p.setStyle(Paint.Style.FILL);
  t.setColor(samOk?0xffeef0f5:0xff8790a4);c.drawText(txt[13],btnSam.centerX(),btnSam.centerY()+4.5f*d,t);
  // 3x2 compact upgrade dock above EW/SAM
  float gap=6*d,uh=30*d,uw=Math.min(108*d,(w-36*d)/3f),uy1=y-uh*2-gap-8*d,uy2=y-uh-6*d,sx=(w-(uw*3+gap*2))/2f;
  btnRate.set(sx,uy1,sx+uw,uy1+uh);
  btnDmg.set(sx+uw+gap,uy1,sx+uw*2+gap,uy1+uh);
  btnAuto.set(sx+(uw+gap)*2,uy1,sx+uw*3+gap*2,uy1+uh);
  btnAutoSam.set(sx,uy2,sx+uw,uy2+uh);
  btnEwUpg.set(sx+uw+gap,uy2,sx+uw*2+gap,uy2+uh);
  btnRepair.set(sx+(uw+gap)*2,uy2,sx+uw*3+gap*2,uy2+uh);
  drawUpg(c,btnRate,"RATE "+lvRate,rateCost());
  drawUpg(c,btnDmg,"DMG "+lvDmg,dmgCost());
  drawUpg(c,btnAuto,"TUR "+lvAuto,autoCost());
  drawUpg(c,btnAutoSam,"A-SAM "+lvSam,autoSamCost());
  drawUpg(c,btnEwUpg,"EW+ "+lvEw,ewUpgCost());
  drawUpg(c,btnRepair,"+1 HP",repairCost());
 }
 void drawUpg(Canvas c,RectF r,String label,int cost){
  boolean can=cost>0&&coins>=cost;
  p.setColor(can?0xe61f2937:0xb811141c);c.drawRoundRect(r,9*d,9*d,p);
  p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.2f*d);p.setColor(can?0xff4cc38a:0x33eef0f5);c.drawRoundRect(r,9*d,9*d,p);p.setStyle(Paint.Style.FILL);
  t.setTextAlign(Paint.Align.CENTER);t.setTextSize(9.8f*d);t.setColor(cost==0?0xff4cc38a:can?0xffeef0f5:0xff9aa3b5);
  c.drawText(label+(cost==0?" MAX":" · "+cost+"\u25c6"),r.centerX(),r.centerY()+3.5f*d,t);
 }
 void hitCity(float x){
  if(sound&&sfx!=null)sfx.boom(0.9f);combo=0;shake=Math.max(shake,13*d);
  lives--;flash=1f;blast(x,cityTop()+12*d,46*d,0xfff5b94b);burst(x,cityTop()+10*d,0xfff5b94b,26,160);performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
  for(Building b:city)if(Math.abs(b.x+b.w/2-x)<70*d)for(int i=0;i<b.lit.length;i++)if(rnd.nextFloat()<0.7f)b.lit[i]=false;
  if(lives<=0){if(sfx!=null)sfx.stopAll();state=OVER;if(score>best){best=score;prefs.edit().putInt("ppoBest",best).apply();}}
 }

 void step(float dt){
  clock+=dt;
  float coolRate=(45+lvRate*6)*dt;
  if(cooling){heat-=coolRate;if(heat<=35){cooling=false;}}else if(!firing)heat=Math.max(0,heat-(30+lvRate*4)*dt);
  if(firing&&!cooling){fireIn-=dt;if(fireIn<=0){fire();float cd=Math.max(0.036f,0.095f-lvRate*0.006f);fireIn=overdrive>0?cd*0.55f:cd;}}
  fireAuto(dt);
  fireAutoSam(dt);
  goldIn-=dt;if(goldIn<=0){spawnGold();goldIn=22f+rnd.nextFloat()*12f;}
  if(toSpawn>0){spawnIn-=dt;if(spawnIn<=0){spawn();toSpawn--;float base=Math.max(0.26f,1.45f-wave*0.07f)*(rushWave?0.58f:1f);spawnIn=base*(0.6f+rnd.nextFloat()*0.8f);}}
  else if(drones.isEmpty())nextWave();
  for(Iterator<Bullet> it=bullets.iterator();it.hasNext();){Bullet b=it.next();b.x+=b.vx*dt;b.y+=b.vy*dt;b.life-=dt;if(b.life<=0||b.y<-10||b.x<-10||b.x>getWidth()+10)it.remove();}
  for(Iterator<Drone> it=drones.iterator();it.hasNext();){Drone dr=it.next();dr.t+=dt;dr.bayGlow=Math.max(0,dr.bayGlow-dt*2f);
   if(dr.superBoss){
    float targetY=Math.min(cityTop()-120*d,getHeight()*0.25f);
    if(dr.y<targetY)dr.y+=dr.vy*dt;else dr.y+=(float)Math.sin(dr.t*0.7f)*7*d*dt;
    dr.x+=dr.vx*dt;float margin=62*d;if(dr.x<margin){dr.x=margin;dr.vx=Math.abs(dr.vx);}else if(dr.x>getWidth()-margin){dr.x=getWidth()-margin;dr.vx=-Math.abs(dr.vx);}
    dr.spawnT-=dt;
    if(dr.spawnT<=0){
     dr.spawnT=Math.max(3.2f,5.2f-wave*0.05f);dr.bayGlow=1f;
     int pack=2+(wave>=20?1:0);
     for(int i=0;i<pack;i++){
      Drone m=new Drone();m.type=i==0&&wave>=20?4:3;m.maxHp=m.hp=m.type==4?2+wave/8:1;
      m.x=dr.x+(i-(pack-1)/2f)*24*d;m.y=dr.y+26*d;
      float tx=getWidth()*(0.15f+rnd.nextFloat()*0.7f),ty=cityTop()+8*d;
      float dx=tx-m.x,dy=ty-m.y,len=Math.max(1,(float)Math.hypot(dx,dy));
      float sp=(m.type==4?125:68)*d;m.vx=dx/len*sp;m.vy=dy/len*sp;drones.add(m);
     }
     popup(dr.x,dr.y+36*d,"DEPLOY!",0xfff06a6e);
    }
   }else{
    dr.x+=dr.vx*dt;dr.y+=dr.vy*dt;
   }
   float r=(dr.superBoss?52:dr.boss?28:dr.type==5?16:dr.type==6?15:dr.type==2?17:dr.type==4?12:dr.type==3?10:dr.type==1?10:13)*d;
   for(Iterator<Bullet> bi=bullets.iterator();bi.hasNext();){Bullet b=bi.next();if(Math.hypot(b.x-dr.x,b.y-dr.y)<r){bi.remove();boolean dead=damageDrone(dr,b.dmg,b.player,false,b.x,b.y);if(b.flak)blast(b.x,b.y,14*d,0xfff5b94b);if(dead)break;}}
   if(dr.hp<=0){it.remove();killed(dr);continue;}
   if(dr.type==6){if(dr.x<-48*d||dr.x>getWidth()+48*d)it.remove();continue;}
   if(dr.jammed){dr.vy+=30*d*dt;dr.vx+=(float)Math.sin(dr.t*7)*20*d*dt;}
   if((dr.type==1||dr.type==4)&&rnd.nextFloat()<0.75f){float a=(float)Math.atan2(dr.vy,dr.vx);smoke(dr.x-(float)Math.cos(a)*20*d,dr.y-(float)Math.sin(a)*20*d,2.5f*d,0.8f);}
   if(!dr.superBoss&&dr.y>=cityTop()+4*d){it.remove();if(dr.jammed){score+=5;coins+=2;blast(dr.x,cityTop()+10*d,18*d,0xfff5b94b);if(sound&&sfx!=null)sfx.boom(0.3f);}else{hitCity(dr.x);if(state==OVER)return;}}
  }
  stepExtras(dt);
  for(Iterator<Spark> it=sparks.iterator();it.hasNext();){Spark s=it.next();s.x+=s.vx*dt;s.y+=s.vy*dt;s.vy+=120*d*dt;s.life-=dt;if(s.life<=0)it.remove();}
  for(Iterator<Blast> it=blasts.iterator();it.hasNext();){Blast b=it.next();b.age+=dt;if(b.age>=b.max)it.remove();}
  for(Iterator<Smoke> it=smokes.iterator();it.hasNext();){Smoke m=it.next();m.x+=m.vx*dt;m.y+=m.vy*dt;m.r+=6*d*dt;m.life-=dt;if(m.life<=0)it.remove();}
  for(Iterator<Popup> it=popups.iterator();it.hasNext();){Popup q=it.next();q.y-=26*d*dt;q.life-=dt;if(q.life<=0)it.remove();}
  muzzle=Math.max(0,muzzle-dt);flash=Math.max(0,flash-dt*2.5f);shake=Math.max(0,shake-28*d*dt);recoil=Math.max(0,recoil-18*d*dt);
 }

 @Override protected void onDraw(Canvas c){
  long nowN=System.nanoTime();if(state==PLAY){float dt=Math.min(0.05f,(nowN-last)/1e9f);step(dt);}last=nowN;
  float w=getWidth(),h=getHeight();
  c.save();
  if(shake>0.2f)c.translate((rnd.nextFloat()-0.5f)*shake,(rnd.nextFloat()-0.5f)*shake);
  int topCol=Color.rgb((int)skyTopR,(int)skyTopG,(int)skyTopB);
  int botCol=Color.rgb((int)skyBotR,(int)skyBotG,(int)skyBotB);
  p.setShader(new LinearGradient(0,0,0,h,topCol,botCol,Shader.TileMode.CLAMP));c.drawRect(-14*d,-14*d,w+14*d,h+14*d,p);p.setShader(null);
  float mx=w*0.80f,my=h*0.17f;
  if(nightAmt>0.1f){
   p.setColor(0xfff4efdf);p.setAlpha((int)(18*nightAmt));c.drawCircle(mx,my,32*d,p);p.setAlpha((int)(32*nightAmt));c.drawCircle(mx,my,18*d,p);p.setAlpha((int)(210*nightAmt));c.drawCircle(mx,my,10*d,p);p.setAlpha(255);
   for(float[] s:stars){float tw=0.65f+0.35f*(float)Math.sin(clock*1.8f+s[4]);p.setColor(0xffeef0f5);p.setAlpha((int)(255*s[3]*tw*nightAmt));c.drawCircle(s[0],s[1],s[2]*d*0.65f,p);}p.setAlpha(255);
  }
  if(nightAmt<0.85f){
   float dayK=1f-nightAmt;
   p.setColor(0xffffefc2);p.setAlpha((int)(40*dayK));c.drawCircle(w*0.22f,h*0.18f,36*d,p);p.setAlpha((int)(180*dayK));c.drawCircle(w*0.22f,h*0.18f,14*d,p);
   p.setColor(0xffeef4fb);p.setAlpha((int)(85*dayK));
   for(float[] cl:clouds){c.drawOval(cl[0]-cl[2]/2,cl[1]-cl[3]/2,cl[0]+cl[2]/2,cl[1]+cl[3]/2,p);}
   p.setAlpha(255);
  }
  if(flash>0){p.setColor(0xffe5484d);p.setAlpha((int)(75*flash));c.drawRect(0,0,w,h,p);p.setAlpha(255);}
  for(Smoke m:smokes){p.setColor(0xff8a93a6);p.setAlpha((int)(88*Math.max(0,m.life/m.max)));c.drawCircle(m.x,m.y,m.r,p);}p.setAlpha(255);
  drawExtras(c,w,h);
  float ground=h-road();
  for(Building b:city){float bt=ground-b.h;p.setColor(nightAmt>0.4f?0xff0b0f1a:0xff1c2434);c.drawRect(b.x,bt,b.x+b.w,ground,p);
   if(nightAmt>0.25f){float cw=b.w/b.cols,rh=b.h/b.rows;for(int r=0;r<b.rows;r++)for(int k=0;k<b.cols;k++)if(b.lit[r*b.cols+k]){p.setColor(0xfff5b94b);p.setAlpha((int)(175*nightAmt));c.drawRect(b.x+k*cw+cw*0.3f,bt+r*rh+rh*0.3f,b.x+k*cw+cw*0.7f,bt+r*rh+rh*0.65f,p);}p.setAlpha(255);}}
  drawTurrets(c);
  p.setColor(0xff141a26);c.drawRect(0,ground,w,h,p);p.setColor(0xff2a2f3b);c.drawRect(0,ground,w,ground+1.5f*d,p);
  drawSamLauncher(c,samX(),samY());
  drawTruck(c,w/2f,h-4*d);
  p.setStrokeCap(Paint.Cap.ROUND);
  for(Bullet b:bullets){
   p.setStrokeWidth((b.flak?3:2)*d);p.setColor(overdrive>0||b.flak||combo>=10?0xff4cc38a:0xfff5b94b);p.setAlpha(155);c.drawLine(b.x,b.y,b.x-b.vx*0.036f,b.y-b.vy*0.036f,p);
   p.setAlpha(255);p.setStrokeWidth(2.4f*d);p.setColor(0xfffff3c4);c.drawLine(b.x,b.y,b.x-b.vx*0.008f,b.y-b.vy*0.008f,p);
  }
  Drone topBoss=null;
  for(Drone dr:drones){
   if(dr.boss&&(topBoss==null||dr.superBoss))topBoss=dr;
   boolean l=lit(dr)||nightAmt<0.25f||dr.type==6||dr.superBoss;
   if(!l)c.saveLayerAlpha(dr.x-64*d,dr.y-64*d,dr.x+64*d,dr.y+64*d,dr.jammed?115:185);
   drawDrone(c,dr);
   if(!l)c.restore();
   if(dr.shield>0){
    float sr=(dr.superBoss?58:33)*d;
    p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.6f*d);p.setColor(0xff56b4ff);p.setAlpha(170+(int)(60*Math.sin(clock*8)));
    c.drawCircle(dr.x,dr.y,sr,p);p.setStyle(Paint.Style.FILL);p.setAlpha(26);c.drawCircle(dr.x,dr.y,sr,p);p.setAlpha(255);
   }
   if(((dr.maxHp>2&&dr.hp<dr.maxHp)||dr.boss)&&!dr.superBoss){
    float bw2=(dr.boss?48:28)*d,bx2=dr.x-bw2/2,by2=dr.y-(dr.boss?34:20)*d;
    p.setColor(0xaa0b0d14);c.drawRoundRect(bx2,by2,bx2+bw2,by2+4*d,2*d,2*d,p);
    p.setColor(dr.boss?0xfff06a6e:0xfff5b94b);c.drawRoundRect(bx2,by2,bx2+bw2*Math.max(0,dr.hp)/(float)dr.maxHp,by2+4*d,2*d,2*d,p);
    if(dr.shield>0){p.setColor(0xff56b4ff);c.drawRoundRect(bx2,by2-4*d,bx2+bw2*dr.shield/(float)dr.maxShield,by2-1*d,1.5f*d,1.5f*d,p);}
   }
  }
  drawSams(c);
  for(Blast b:blasts){float k=b.age/b.max,r=b.size*(0.35f+0.9f*k);int a=(int)(255*(1-k));
   int col=b.color==0?0xfff5b94b:b.color;
   p.setShader(new RadialGradient(b.x,b.y,Math.max(1,r),new int[]{0xfffff3c4,col,0x00e5484d},new float[]{0,0.45f,1},Shader.TileMode.CLAMP));p.setAlpha(a);c.drawCircle(b.x,b.y,r,p);p.setShader(null);
   p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2*d);p.setColor(col);p.setAlpha((int)(160*(1-k)));c.drawCircle(b.x,b.y,b.size*(0.5f+1.4f*k),p);p.setStyle(Paint.Style.FILL);}
  p.setAlpha(255);
  for(Spark s:sparks){p.setColor(s.color);p.setAlpha((int)(255*Math.max(0,s.life/s.max)));c.drawCircle(s.x,s.y,1.9f*d,p);}p.setAlpha(255);
  t.setTextAlign(Paint.Align.CENTER);t.setTextSize(13*d);
  for(Popup q:popups){t.setColor(q.color);t.setAlpha((int)(255*Math.max(0,q.life/q.max)));c.drawText(q.text,q.x,q.y,t);}t.setAlpha(255);
  if(waveBanner>0&&state==PLAY){float a=Math.min(1,waveBanner*1.2f);t.setTextAlign(Paint.Align.CENTER);t.setTextSize(22*d);
   String wb=bossWave?(wave%10==0?"SUPERBOSS \u00b7 W"+wave:"BOSS \u00b7 W"+wave):rushWave?"RUSH \u00b7 W"+wave:"W"+wave;
   t.setColor(bossWave?0xfff06a6e:rushWave?0xfff5b94b:0xffeef0f5);t.setAlpha((int)(235*a));c.drawText(wb,w/2f,h*0.32f,t);t.setAlpha(255);}
  c.restore();
  // Clean non-overlapping HUD (Row 1: Score/Coins left, Lives right; Row 2: Best/Wave left, Heat bar right; Row 3: Control strip centered)
  int hudFg=nightAmt<0.3f?0xff0f172a:0xffeef0f5;
  int hudSub=nightAmt<0.3f?0xff334155:0xffa3a9b8;
  t.setTextAlign(Paint.Align.LEFT);t.setTextSize(13.5f*d);t.setColor(hudFg);c.drawText(txt[3]+" "+score+"   \u25c6 "+coins,14*d,24*d,t);
  t.setTextSize(11.5f*d);t.setColor(hudSub);c.drawText(txt[4]+" "+best+"   "+txt[5]+" "+Math.max(1,wave),14*d,41*d,t);
  int shownLives=Math.max(5,maxLives);
  float dotPitch=shownLives>6?9.5f*d:11.5f*d;
  for(int i=0;i<shownLives;i++){p.setColor(i<lives?(i>=5?0xff8fb4ff:0xff4cc38a):0xff2a2f3b);c.drawCircle(w-16*d-i*dotPitch,20*d,3.8f*d,p);}
  float bw=86*d,bx=w-14*d-bw,by=32*d;p.setColor(0xaa1a1e28);c.drawRoundRect(bx,by,bx+bw,by+6*d,3*d,3*d,p);p.setColor(overdrive>0?0xff4cc38a:cooling?0xffe5484d:0xfff5b94b);c.drawRoundRect(bx,by,bx+bw*heat/100f,by+6*d,3*d,3*d,p);
  if(cooling){t.setTextAlign(Paint.Align.RIGHT);t.setTextSize(10.5f*d);t.setColor(0xfff06a6e);c.drawText(txt[6],w-14*d,53*d,t);}
  else if(jammedByEnemy){t.setTextAlign(Paint.Align.RIGHT);t.setTextSize(10.5f*d);t.setColor(0xffb57cff);c.drawText("AUTO JAMMED",w-14*d,53*d,t);}
  // Top Boss HP / Shield Bar (safely below control strip at y = 95dp)
  if(topBoss!=null&&state==PLAY){
   float bbW=Math.min(240*d,w-32*d),bbX=(w-bbW)/2f,bbY=95*d;
   p.setColor(0xcc0b0d14);c.drawRoundRect(bbX,bbY,bbX+bbW,bbY+8*d,4*d,4*d,p);
   p.setColor(0xfff06a6e);c.drawRoundRect(bbX,bbY,bbX+bbW*Math.max(0,topBoss.hp)/(float)topBoss.maxHp,bbY+8*d,4*d,4*d,p);
   if(topBoss.shield>0){p.setColor(0xff56b4ff);c.drawRoundRect(bbX,bbY+10*d,bbX+bbW*topBoss.shield/(float)topBoss.maxShield,bbY+15*d,2.5f*d,2.5f*d,p);}
  }
  if(state==PLAY||state==PAUSED)drawButtons(c,w,h);
  if(state!=PLAY)overlay(c,w,h);
  if(state==PLAY)postInvalidateOnAnimation();
 }
 static Path poly(float d,float...xy){Path p=new Path();p.moveTo(xy[0]*d,xy[1]*d);for(int i=2;i<xy.length;i+=2)p.lineTo(xy[i]*d,xy[i+1]*d);p.close();return p;}
 void drawShahed(Canvas c,float t,boolean heavy){
  if(heavy){c.scale(1.28f,1.28f);}
  p.setStyle(Paint.Style.FILL);p.setColor(heavy?0xff2e3444:0xff3b4252);
  c.drawPath(poly(d,17,0,10,-2.6f,-4,-15,-9,-15.5f,-7,-3.2f,-12,-3,-12,3,-7,3.2f,-9,15.5f,-4,15,10,2.6f),p);
  p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(0.9f*d);p.setColor(heavy?0xfff5b94b:0xff5b6476);
  c.drawPath(poly(d,17,0,10,-2.6f,-4,-15,-9,-15.5f,-7,-3.2f,-12,-3,-12,3,-7,3.2f,-9,15.5f,-4,15,10,2.6f),p);p.setStyle(Paint.Style.FILL);
  p.setColor(0xff4a5265);c.drawRoundRect(-12*d,-2.4f*d,14*d,2.4f*d,2.4f*d,2.4f*d,p);
  p.setColor(0xff2d3340);c.drawRoundRect(-10*d,-17*d,-5*d,-14*d,d,d,p);c.drawRoundRect(-10*d,14*d,-5*d,17*d,d,d,p);
  p.setColor(0xffa3a9b8);p.setAlpha(70+(int)(40*Math.sin(t*90)));c.drawOval(-15*d,-6*d,-12*d,6*d,p);p.setAlpha(255);
 }
 void drawBossBomber(Canvas c,float t){
  // Detailed heavy strategic bomber (multi-layered delta hull, panel lines, twin jet engines, pylons, beacons)
  float fl=(float)Math.sin(t*55)*3.5f;
  // Twin exhaust plumes
  p.setStyle(Paint.Style.FILL);
  p.setColor(0xffff6b35);
  c.drawPath(poly(d,-22,-9.5f,-36-fl,-7.5f,-22,-5.5f),p);
  c.drawPath(poly(d,-22,5.5f,-36-fl,7.5f,-22,9.5f),p);
  p.setColor(0xfffff3c4);
  c.drawPath(poly(d,-22,-8.5f,-29-fl*0.5f,-7.5f,-22,-6.5f),p);
  c.drawPath(poly(d,-22,6.5f,-29-fl*0.5f,7.5f,-22,8.5f),p);
  // Swept delta armored wings
  p.setColor(0xff2c121b);
  c.drawPath(poly(d,24,0,12,-6,-6,-28,-16,-29,-14,-11,-24,-10,-24,10,-14,11,-16,29,-6,28,12,6),p);
  p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.4f*d);p.setColor(0xfff06a6e);
  c.drawPath(poly(d,24,0,12,-6,-6,-28,-16,-29,-14,-11,-24,-10,-24,10,-14,11,-16,29,-6,28,12,6),p);
  // Armor panel seam lines
  p.setStrokeWidth(0.9f*d);p.setColor(0x66f06a6e);
  c.drawLine(-10*d,-16*d,4*d,-7*d,p);c.drawLine(-10*d,16*d,4*d,7*d,p);
  c.drawLine(-16*d,-12*d,-16*d,12*d,p);
  p.setStyle(Paint.Style.FILL);
  // Under-wing weapon pylons
  p.setColor(0xff525a6c);
  c.drawRoundRect(-11*d,-21*d,-1*d,-17*d,1.5f*d,1.5f*d,p);
  c.drawRoundRect(-11*d,17*d,-1*d,21*d,1.5f*d,1.5f*d,p);
  // Central armored fuselage spine
  p.setColor(0xff4a1b28);c.drawRoundRect(-22*d,-6.5f*d,22*d,6.5f*d,5*d,5*d,p);
  p.setColor(0xff6b2335);c.drawRoundRect(-16*d,-4.2f*d,16*d,4.2f*d,3*d,3*d,p);
  // Engine nacelles
  p.setColor(0xff384052);
  c.drawRoundRect(-23*d,-10.5f*d,-8*d,-4.5f*d,2*d,2*d,p);
  c.drawRoundRect(-23*d,4.5f*d,-8*d,10.5f*d,2*d,2*d,p);
  // Glowing visor cockpit
  p.setColor(0xfff06a6e);c.drawOval(11*d,-3.2f*d,19*d,3.2f*d,p);
  p.setColor(0xfffff3c4);c.drawOval(13*d,-1.6f*d,17.5f*d,1.6f*d,p);
  // Wingtip strobe beacons
  if(Math.sin(t*14)>0){p.setColor(0xfff06a6e);c.drawCircle(-11*d,-28*d,2.4f*d,p);c.drawCircle(-11*d,28*d,2.4f*d,p);}
 }
 void drawSuperBoss(Canvas c,Drone dr){
  float t=dr.t;
  // Massive airborne carrier mothership with hangar bay, central core & 2 targetable turbine nacelles!
  // Rear thruster plumes (vertical downward hover jets)
  float jet=(float)Math.sin(t*48)*4f;
  p.setStyle(Paint.Style.FILL);
  for(float ex:new float[]{-38,38}){
   p.setColor(0xffff6b35);c.drawPath(poly(d,ex-5,10,ex,26+jet,ex+5,10),p);
   p.setColor(0xfffff3c4);c.drawPath(poly(d,ex-2.5f,10,ex,19+jet*0.5f,ex+2.5f,10),p);
  }
  // Outer armored wing hull
  p.setColor(0xff23111c);
  c.drawPath(poly(d,-58,-4,-48,-16,-22,-20,0,-24,22,-20,48,-16,58,-4,54,10,32,16,18,22,-18,22,-32,16,-54,10),p);
  // Upper armor deck plating
  p.setColor(0xff3c1828);
  c.drawPath(poly(d,-44,-6,-24,-15,0,-19,24,-15,44,-6,38,8,20,14,-20,14,-38,8),p);
  // Hull rim & panel seams
  p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.6f*d);p.setColor(0xfff06a6e);
  c.drawPath(poly(d,-58,-4,-48,-16,-22,-20,0,-24,22,-20,48,-16,58,-4,54,10,32,16,18,22,-18,22,-32,16,-54,10),p);
  p.setStrokeWidth(1.0f*d);p.setColor(0x66f06a6e);
  c.drawLine(-24*d,-14*d,-20*d,14*d,p);c.drawLine(24*d,-14*d,20*d,14*d,p);
  c.drawLine(-42*d,-4*d,42*d,-4*d,p);
  p.setStyle(Paint.Style.FILL);
  // Hangar bay door on belly (glows red when deploying drones!)
  p.setColor(dr.bayGlow>0.1f?0xfff06a6e:0xff140a10);
  c.drawRoundRect(-14*d,11*d,14*d,20*d,2*d,2*d,p);
  if(dr.bayGlow>0.1f){p.setColor(0xfffff3c4);p.setAlpha((int)(200*dr.bayGlow));c.drawRoundRect(-10*d,13*d,10*d,18*d,1.5f*d,1.5f*d,p);p.setAlpha(255);}
  // Central command reactor core with rotating reticle
  p.setColor(0x44f06a6e);c.drawCircle(0,-2*d,14*d,p);
  p.setColor(0xff591a2e);c.drawCircle(0,-2*d,10*d,p);
  p.setColor(0xfff06a6e);c.drawCircle(0,-2*d,6.5f*d,p);
  p.setColor(0xfffff3c4);c.drawCircle(0,-2*d,3.0f*d,p);
  // Dorsal spine lights
  for(float lx:new float[]{-20,-10,10,20}){p.setColor(Math.sin(t*8+lx)>0?0xfff5b94b:0xfff06a6e);c.drawCircle(lx*d,-13*d,1.8f*d,p);}
  // 2 glowing weak-spot wing turbine nacelles (CRIT x2!)
  float pulse=0.72f+0.28f*(float)Math.sin(t*12);
  for(float wx:new float[]{-38,38}){
   p.setColor(0xff2c3342);c.drawRoundRect((wx-9)*d,-7*d,(wx+9)*d,11*d,4*d,4*d,p);
   p.setColor(0xfffff3c4);p.setAlpha((int)(255*pulse));c.drawCircle(wx*d,2*d,6.8f*d,p);p.setAlpha(255);
   p.setColor(0xffff9b3d);c.drawCircle(wx*d,2*d,4.0f*d,p);
   // Subtle target bracket indicating weak spot
   p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.2f*d);p.setColor(0xfffff3c4);p.setAlpha((int)(190*pulse));
   c.drawCircle(wx*d,2*d,10.5f*d,p);p.setStyle(Paint.Style.FILL);p.setAlpha(255);
  }
 }
 void drawJammer(Canvas c,float t){
  float r=18*d+(float)Math.sin(t*7)*4*d;
  p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.8f*d);p.setColor(0xffb57cff);p.setAlpha(155);c.drawCircle(0,0,r,p);
  p.setStrokeWidth(1.1f*d);p.setAlpha(90);c.drawCircle(0,0,r+7*d,p);p.setAlpha(255);p.setStyle(Paint.Style.FILL);
  p.setColor(0xff3e235e);c.drawPath(poly(d,16,0,-10,-13,-6,0,-10,13),p);
  p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.1f*d);p.setColor(0xffb57cff);c.drawPath(poly(d,16,0,-10,-13,-6,0,-10,13),p);p.setStyle(Paint.Style.FILL);
  p.setColor(0xffb57cff);c.drawCircle(2*d,0,4*d,p);
  p.setColor(0xfff3e8ff);c.drawCircle(2*d,0,1.6f*d,p);
 }
 void drawGold(Canvas c,float t){
  p.setStyle(Paint.Style.FILL);p.setColor(0xffffd700);p.setAlpha(85);c.drawCircle(0,0,16*d,p);p.setAlpha(255);
  c.drawPath(poly(d,16,0,-8,-10,-4,0,-8,10),p);
  p.setColor(0xfffff8d6);c.drawCircle(2*d,0,3.5f*d,p);
 }
 void drawSwarm(Canvas c,float t){
  p.setStyle(Paint.Style.FILL);p.setColor(0xff4a5265);c.drawCircle(0,0,5.5f*d,p);
  p.setColor(Math.sin(t*18)>0?0xfff06a6e:0xfff5b94b);c.drawCircle(3*d,0,2.0f*d,p);
 }
 void drawBallistic(Canvas c,float t){
  p.setStyle(Paint.Style.FILL);
  p.setColor(0xffff6b35);c.drawPath(poly(d,-18,-2.2f,-34-(float)Math.sin(t*70)*4,0,-18,2.2f),p);
  p.setColor(0xfffff3c4);c.drawPath(poly(d,-16,-1,-24,0,-16,1),p);
  p.setColor(0xfff06a6e);c.drawPath(poly(d,-16,-2.4f,12,-2.4f,22,0,12,2.4f,-16,2.4f),p);
 }
 void drawMissile(Canvas c,float t){
  p.setStyle(Paint.Style.FILL);
  Path flame=poly(d,-24,-1.8f,-36-(float)Math.sin(t*60)*3,0,-24,1.8f);p.setColor(0xfff5b94b);c.drawPath(flame,p);p.setColor(0xfffff3c4);c.drawPath(poly(d,-24,-1,-30,0,-24,1),p);
  p.setColor(0xffaeb5c2);c.drawPath(poly(d,4,-2.6f,-2,-12,-6,-12,-4,-2.6f),p);c.drawPath(poly(d,-18,-2.6f,-23,-7,-25,-7,-24,-2.6f),p);
  p.setColor(0xff9aa1ae);c.drawPath(poly(d,4,2.6f,-2,12,-6,12,-4,2.6f),p);c.drawPath(poly(d,-18,2.6f,-23,7,-25,7,-24,2.6f),p);
  Path body=new Path();body.moveTo(-24*d,-2.6f*d);body.lineTo(14*d,-2.6f*d);body.quadTo(24*d,-2*d,28*d,0);body.quadTo(24*d,2*d,14*d,2.6f*d);body.lineTo(-24*d,2.6f*d);body.close();
  p.setColor(0xffc3c9d4);c.drawPath(body,p);p.setColor(0xff9aa1ae);c.drawRect(-24*d,0.6f*d,14*d,2.6f*d,p);
 }
 void drawDrone(Canvas c,Drone dr){
  c.save();c.translate(dr.x,dr.y);
  if(dr.superBoss){drawSuperBoss(c,dr);c.restore();return;}
  float a=(float)Math.atan2(dr.vy,dr.vx);c.rotate((float)Math.toDegrees(a));
  if(dr.boss)drawBossBomber(c,dr.t);
  else if(dr.type==1){c.scale(0.92f,0.92f);drawMissile(c,dr.t);}
  else if(dr.type==3)drawSwarm(c,dr.t);
  else if(dr.type==4)drawBallistic(c,dr.t);
  else if(dr.type==5)drawJammer(c,dr.t);
  else if(dr.type==6)drawGold(c,dr.t);
  else drawShahed(c,dr.t,dr.type==2);
  c.restore();
 }
 void drawTruck(Canvas c,float x,float y){
  c.save();c.translate(x,y);p.setStyle(Paint.Style.FILL);
  p.setColor(0xff2b3142);c.drawCircle(-26*d,-34*d,3.6f*d,p);c.drawPath(poly(d,-29,-30,-23,-30,-21,-16,-31,-16),p);
  p.setColor(0xff3b4252);c.drawRect(-17*d,-29*d,-13*d,-15*d,p);
  float a=aim();c.save();c.translate(-15*d,-30*d);c.rotate((float)Math.toDegrees(a));c.translate(-recoil,0);
  p.setColor(0xff4b5263);c.drawRoundRect(-6*d,-3*d,6*d,3*d,1.5f*d,1.5f*d,p);p.setColor(overdrive>0||lvDmg>=8?0xff4cc38a:lvDmg>=3?0xff9aa5b8:0xff6b7280);c.drawRect(0,-1.4f*d,28*d,1.4f*d,p);p.setColor(0xff4b5263);c.drawRect(24*d,-2*d,30*d,2*d,p);
  p.setColor(0xff3b4252);c.drawRect(-3*d,-8*d,3*d,-3*d,p);
  if(muzzle>0){p.setColor(0xfffff3c4);c.drawPath(poly(d,30,0,38,-5,35,0,44,0,35,1,38,5),p);}
  c.restore();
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
   p.setColor(0xffeef0f5);c.drawRoundRect(btnShelter,12*d,12*d,p);p.setColor(0xff1a1e28);c.drawRoundRect(btnResume,12*d,12*d,p);
   t.setTextSize(14*d);t.setColor(0xff0b0d14);c.drawText(txt[9],btnShelter.centerX(),btnShelter.centerY()+5*d,t);t.setColor(0xffeef0f5);c.drawText(txt[10],btnResume.centerX(),btnResume.centerY()+5*d,t);return;}
  if(state==PAUSED){
   t.setTextSize(26*d);t.setColor(0xffeef0f5);c.drawText(txt[0],w/2,cy-10*d,t);
   t.setTextSize(14*d);t.setColor(0xfff5b94b);c.drawText(txt[3]+" "+score+"   "+txt[5]+" "+Math.max(1,wave)+"   \u25c6 "+coins,w/2,cy+22*d,t);
   float bw=Math.min(150*d,w*0.4f),bh=44*d,gap=12*d;
   btnResume.set(w/2-bw-gap/2,cy+46*d,w/2-gap/2,cy+46*d+bh);
   btnRestart.set(w/2+gap/2,cy+46*d,w/2+bw+gap/2,cy+46*d+bh);
   p.setColor(0xffeef0f5);c.drawRoundRect(btnResume,12*d,12*d,p);
   p.setColor(0xff1a1e28);c.drawRoundRect(btnRestart,12*d,12*d,p);
   p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.2f*d);p.setColor(0x44eef0f5);c.drawRoundRect(btnRestart,12*d,12*d,p);p.setStyle(Paint.Style.FILL);
   t.setTextSize(14*d);t.setColor(0xff0b0d14);c.drawText(txt[10],btnResume.centerX(),btnResume.centerY()+5*d,t);
   t.setColor(0xffeef0f5);c.drawText(txt.length>14?txt[14]:"NEW",btnRestart.centerX(),btnRestart.centerY()+5*d,t);
   return;
  }
  t.setTextSize(26*d);t.setColor(0xffeef0f5);c.drawText(state==OVER?txt[2]:txt[0],w/2,cy,t);
  t.setTextSize(14*d);t.setColor(0xffa3a9b8);
  if(state==OVER){t.setColor(0xfff5b94b);c.drawText(txt[3]+" "+score+"   "+txt[4]+" "+best+"   \u25c6 "+coins,w/2,cy+30*d,t);t.setColor(0xffa3a9b8);fit(c,txt[1],cy+56*d);}
  else fit(c,txt[1],cy+30*d);
 }
 @Override public boolean onTouchEvent(MotionEvent e){
  float x=e.getX(),y=e.getY();
  switch(e.getActionMasked()){
   case MotionEvent.ACTION_DOWN:
    if(state==ALERT){if(btnShelter.contains(x,y)){host.shelter();}else if(btnResume.contains(x,y)){if(wave==0)start();else{state=PLAY;if(sfx!=null)sfx.resume();last=System.nanoTime();invalidate();}}return true;}
    if(state==READY||state==OVER){start();return true;}
    if(btnSound.contains(x,y)){sound=!sound;prefs.edit().putBoolean("ppoSound",sound).apply();if(!sound&&sfx!=null)sfx.buzz(0);invalidate();return true;}
    if(state==PAUSED){
     if(btnResume.contains(x,y)){state=PLAY;if(sfx!=null)sfx.resume();last=System.nanoTime();invalidate();}
     else if(btnRestart.contains(x,y)){start();}
     return true;
    }
    if(btnPause.contains(x,y)){pause();return true;}
    if(btnOd.contains(x,y)){startOverdrive();return true;}
    if(btnRate.contains(x,y)){tryBuy(0);return true;}
    if(btnDmg.contains(x,y)){tryBuy(1);return true;}
    if(btnAuto.contains(x,y)){tryBuy(2);return true;}
    if(btnAutoSam.contains(x,y)){tryBuy(3);return true;}
    if(btnEwUpg.contains(x,y)){tryBuy(4);return true;}
    if(btnRepair.contains(x,y)){tryBuy(5);return true;}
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
 private void fit(Canvas c,String s,float y){
  float max=getWidth()-32*d,size=t.getTextSize();int cut=s.indexOf(" \u00b7 ");
  if(t.measureText(s)>max&&cut>0){fit(c,s.substring(0,cut),y);fit(c,s.substring(cut+3),y+20*d);return;}
  if(t.measureText(s)>max)t.setTextSize(size*max/t.measureText(s));c.drawText(s,getWidth()/2f,y,t);t.setTextSize(size);}
}
