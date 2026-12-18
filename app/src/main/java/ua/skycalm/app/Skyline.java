package ua.skycalm.app;
import android.graphics.*;
import java.util.*;

/**
 * Landmarks on the far bank, one set per oblast (of its main city, or the fortress people know it by). Silhouettes are simplified
 * drawings, not exact models. Oblasts without a set of their own get a quiet neutral town. Unit `u` is 1/148 of the picture height.
 */
final class Skyline {
 final List<Path> parts=new ArrayList<>();final Path hills=new Path();
 /** Light on top of the skyline: x, y, colour, 1 if it is a lighthouse (slow flash) or 0 for an obstruction light. */
 float lightX=-1,lightY;int lightColor=0xffff5a5f;boolean lighthouse;
 private final float w,g,u;

 Skyline(String state,float w,float h){this(state,w,h,h/148f);}
 Skyline(String state,float w,float h,float unit){
  this.w=w;g=h;u=unit;
  switch(state==null?"":state){
   case "31":land(34,52,30,44,58,50,30);tower(w*.12f,g-42*u);lavra(w*.60f,g-50*u);mother(w*.74f,g-50*u);break;
   case "27":lviv();break; case "22":kharkiv();break; case "18":odesa();break; case "9":dnipro();break; case "12":zaporizhzhia();break;
   case "13":frankivsk();break; case "26":chernivtsi();break; case "4":vinnytsia();break; case "8":lutsk();break; case "3":kamianets();break;
   case "25":chernihiv();break; case "19":poltava();break; case "17":mykolaiv();break; case "23":kherson();break; case "11":uzhhorod();break;
   default:town();
  }
 }
 void draw(Canvas c,Paint p){c.drawPath(hills,p);for(Path x:parts)c.drawPath(x,p);}

 // ---- drawing helpers: x and y are absolute, sizes are in units ----
 private void land(float a,float b,float c,float d,float e,float f,float z){hills.moveTo(0,g);hills.lineTo(0,g-a*u);hills.cubicTo(w*.16f,g-b*u,w*.3f,g-c*u,w*.46f,g-d*u);hills.cubicTo(w*.62f,g-e*u,w*.78f,g-f*u,w,g-z*u);hills.lineTo(w,g);hills.close();}
 private void flat(float y){hills.addRect(0,g-y*u,w,g,Path.Direction.CW);}
 private void ridge(float...xy){hills.moveTo(0,g);for(int i=0;i<xy.length;i+=2)hills.lineTo(w*xy[i],g-xy[i+1]*u);hills.lineTo(w,g);hills.close();}
 private Path add(){Path p=new Path();parts.add(p);return p;}
 /** Rectangle centred on x, from bottom b to top t (units above y). */
 private void box(float x,float y,float half,float b,float t){add().addRect(x-half*u,y-t*u,x+half*u,y-b*u,Path.Direction.CW);}
 private void poly(float x,float y,float...xy){Path p=add();for(int i=0;i<xy.length;i+=2)if(i==0)p.moveTo(x+xy[i]*u,y-xy[i+1]*u);else p.lineTo(x+xy[i]*u,y-xy[i+1]*u);p.close();}
 private void spire(float x,float y,float half,float b,float t){poly(x,y,-half,b,0,t,half,b);}
 private void half(float x,float y,float r,float b,float height){Path p=add();p.addArc(new RectF(x-r*u,y-(b+height)*u,x+r*u,y-(b-height)*u),180,180);p.close();}
 private void ball(float x,float y,float r,float at){add().addCircle(x,y-at*u,r*u,Path.Direction.CW);}
 private void cross(float x,float y,float b){box(x,y,.45f,b,b+7);box(x,y,1.9f,b+4,b+4.9f);}
 /** Ukrainian pear-shaped dome on a drum. */
 private void pear(float x,float y,float r,float b){Path t=add();float k=r/5;t.moveTo(x-r*u,y-b*u);t.cubicTo(x-r*1.32f*u,y-(b+8*k)*u,x-2*k*u,y-(b+9*k)*u,x-1.4f*k*u,y-(b+13*k)*u);t.lineTo(x+1.4f*k*u,y-(b+13*k)*u);t.cubicTo(x+2*k*u,y-(b+9*k)*u,x+r*1.32f*u,y-(b+8*k)*u,x+r*u,y-b*u);t.close();cross(x,y,b+12*k);}
 /** Cuts an arched opening out of the last part. */
 private void arch(Path from,float x,float y,float half,float b,float t){Path q=new Path();q.addRect(x-half*u,y-(t-half)*u,x+half*u,y-b*u,Path.Direction.CW);Path o=new Path();o.addCircle(x,y-(t-half)*u,half*u,Path.Direction.CW);q.op(o,Path.Op.UNION);from.op(q,Path.Op.DIFFERENCE);}
 private void crenels(float x,float y,float half,float t,int n){float s=half*2/(2*n-1);for(int i=0;i<n;i++)box(x+(-half+s/2+i*2*s)*u,y,s/2,t-.2f,t+2.6f);}
 private void light(float x,float y,int color,boolean house){lightX=x;lightY=y;lightColor=color;lighthouse=house;}
 private void mast(float x,float y,float t){poly(x,y,-5,-6,-1,t*.6f,-.5f,t,.5f,t,1,t*.6f,5,-6);light(x,y-t*u,0xffff5a5f,false);}

 // ---- Kyiv ----
 /** TV tower on Syrets: a lattice cone and a mast. */
 private void tower(float x,float y){poly(x,y,-8,-8,-2,26,-1,58,0,70,1,58,2,26,8,-8);box(x,y,3.4f,24,28);light(x,y-70*u,0xffff5a5f,false);}
 /** Great Lavra bell tower: stepped tiers and a pear-shaped dome with a cross. */
 private void lavra(float x,float y){box(x,y,8,-6,12);box(x,y,6.4f,12,24);box(x,y,5,24,34);pear(x,y,5,34);box(x-15*u,y,7,-8,2);half(x-15*u,y,4,2,6);}
 /** Motherland monument: pedestal, figure, raised sword and shield. */
 private void mother(float x,float y){poly(x,y,-10,-10,-5,8,5,8,10,-10);poly(x,y,-4,8,-1.8f,27,1.8f,27,4,8);ball(x,y,2,29.4f);
  poly(x,y,-1.6f,26,-6.6f,35,-5.4f,35.6f,.4f,27);add().addRect(x-6.5f*u,y-48*u,x-5.5f*u,y-34*u,Path.Direction.CW);add().addRect(x-7.8f*u,y-37*u,x-4.2f*u,y-36*u,Path.Direction.CW);
  poly(x,y,1.6f,26,6,34,7,33.4f,1.6f,23);add().addRoundRect(x+4.6f*u,y-41*u,x+9.4f*u,y-33*u,1.4f*u,1.4f*u,Path.Direction.CW);}

 // ---- others ----
 /** High Castle mound with the flag, the town hall, the Dominican dome, Saints Olha and Elizabeth. */
 private void lviv(){
  ridge(0,38,.06f,46,.13f,66,.17f,67,.24f,48,.4f,42,.7f,44,1,36);float f=g-66*u,fx=w*.15f;box(fx,f,.5f,0,20);poly(fx,f,.5f,20,9,18.5f,.5f,13);
  float y=g-42*u,x=w*.43f;box(x,y,7,-6,40);box(x,y,8,38,40);box(x,y,5.4f,40,46);box(x,y,.5f,46,58);poly(x,y,.5f,58,7,56,.5f,52);
  x=w*.60f;box(x,y,12,-6,15);box(x,y,9,15,21);half(x,y,9,21,12);box(x,y,2,32,37);half(x,y,2,37,2);cross(x,y,38);
  x=w*.82f;poly(x,y,-13,-6,-13,18,0,30,13,18,13,-6);box(x-11*u,y,2.6f,-6,28);spire(x-11*u,y,3,28,45);box(x+11*u,y,2.6f,-6,28);spire(x+11*u,y,3,28,45);box(x+20*u,y,3.2f,-6,36);spire(x+20*u,y,3.6f,36,60);cross(x+20*u,y,58);
 }
 /** Derzhprom with its bridges, and the striped Annunciation Cathedral. */
 private void kharkiv(){
  land(40,42,41,42,43,42,38);float y=g-42*u,x=w*.33f;
  float[][] b={{-47,8,17},{-34,6,27},{-22,5,36},{-11,5,27},{0,5.5f,42},{11,5,27},{22,5,36},{34,6,27},{47,8,17}};for(float[] q:b)box(x+q[0]*u,y,q[1],-6,q[2]);
  for(float[] q:new float[][]{{-28,10,13},{-28,20,22.5f},{-16,13,16},{-16,23,25.5f},{-5,19,22},{5,19,22},{16,13,16},{16,23,25.5f},{28,10,13},{28,20,22.5f}})box(x+q[0]*u,y,7,q[1],q[2]);
  box(x,y,.5f,42,56);light(x,y-56*u,0xffff5a5f,false);
  x=w*.79f;box(x,y,17,-6,15);box(x,y,6,15,25);pear(x,y,6,25);for(int s:new int[]{-1,1}){box(x+s*12*u,y,3.2f,15,20);pear(x+s*12*u,y,3.2f,20);}
  x+=25*u;box(x,y,5,-6,24);box(x,y,4.2f,24,34);box(x,y,3.4f,34,42);pear(x,y,3.4f,42);
 }
 /** Opera house, port cranes and the Vorontsov lighthouse by the sea. */
 private void odesa(){
  flat(40);float y=g-40*u,x=w*.27f;box(x,y,26,-4,13);half(x,y,24,13,7);box(x,y,15,13,24);half(x,y,13,24,11);box(x,y,1.2f,34,38);for(int s:new int[]{-1,1}){box(x+s*25*u,y,4.5f,-4,17);half(x+s*25*u,y,4.5f,17,4);}
  crane(w*.53f,y,1);crane(w*.63f,y,1);
  x=w*.87f;poly(x,y,-5,0,-3.2f,38,3.2f,38,5,0);box(x,y,4.6f,38,40);box(x,y,2.6f,40,46);half(x,y,3.2f,46,4);box(x+9*u,y,28,-2,3);light(x,y-43*u,0xffffe2a0,true);
 }
 /** Harbour portal crane with a raised boom. */
 private void crane(float x,float y,int s){poly(x,y,-7,-4,-5.6f,-4,-2,16,-3.4f,16);poly(x,y,7,-4,5.6f,-4,2,16,3.4f,16);box(x,y,5,15,18);box(x,y,3.6f,18,25);poly(x,y,s*1,24,s*25,50,s*26,49,s*4,22);poly(x,y,-s*2,24,-s*1,35,s*1,35,s*2,24);poly(x,y,s*0,35,s*25,50,s*25,49.2f,s*0,34);box(x+s*25.4f*u,y,.35f,26,49);}
 /** The Menorah centre's seven stepped towers and the arched Merefa–Kherson bridge. */
 private void dnipro(){
  land(40,46,42,38,38,38,38);float y=g-42*u,x=w*.24f;float[] h={22,30,38,46,38,30,22};for(int i=0;i<7;i++){float cx=x+(i-3)*10.4f*u;box(cx,y,4.7f,-6,h[i]);spire(cx,y,4.7f,h[i],h[i]+4);}box(x,y,36,-6,13);light(x,y-50*u,0xffff5a5f,false);
  float a=w*.47f,b=w*1.02f;Path deck=add();deck.addRect(a,y-21*u,b,y+6*u,Path.Direction.CW);float step=(b-a)/5;for(int i=0;i<5;i++){float cx=a+step*(i+.5f),r=step*.44f;Path q=new Path();q.addOval(new RectF(cx-r,y-17.5f*u,cx+r,y+22*u),Path.Direction.CW);deck.op(q,Path.Op.DIFFERENCE);}
 }
 /** The curved DniproHES dam with its piers, and the Preobrazhenskyi bridge arch. */
 private void zaporizhzhia(){
  land(44,48,40,38,38,42,46);float y=g-40*u,a=w*.05f,b=w*.62f;add().addRect(a,y-17*u,b,y+6*u,Path.Direction.CW);int n=17;for(int i=0;i<=n;i++){float cx=a+(b-a)*i/n;box(cx,y,1.5f,17,24);}add().addRect(a,y-24.5f*u,b,y-22.6f*u,Path.Direction.CW);
  box(w*.09f,y,11,0,34);box(w*.09f,y,12,32,34);crane(w*.2f,y-18*u,1);
  float x=w*.82f;Path arc=add();arc.addOval(new RectF(x-44*u,y-40*u,x+44*u,y+44*u),Path.Direction.CW);Path in=new Path();in.addOval(new RectF(x-40*u,y-36*u,x+40*u,y+44*u),Path.Direction.CW);arc.op(in,Path.Op.DIFFERENCE);Path cut=new Path();cut.addRect(0,y+4*u,w*2,y+60*u,Path.Direction.CW);arc.op(cut,Path.Op.DIFFERENCE);
  add().addRect(x-62*u,y-20*u,w*1.02f,y-17*u,Path.Direction.CW);for(int i=-4;i<=4;i++){float dx=i*9;float top=(float)(40*Math.sqrt(Math.max(0,1-(dx*dx)/(44*44))));box(x+dx*u,y,.5f,Math.min(top,18),Math.max(top,18));}
 }
 /** The star-shaped town hall with its dome, under the Carpathians. */
 private void frankivsk(){
  ridge(0,56,.08f,66,.16f,58,.27f,74,.38f,60,.5f,66,.62f,56,.74f,70,.87f,58,1,64);float y=g-44*u,x=w*.46f;
  box(x,y,17,-6,14);box(x,y,12,14,22);box(x,y,7,22,48);box(x,y,8,46,48);half(x,y,6.4f,48,10);box(x,y,1.6f,57,62);box(x,y,.5f,62,70);
  x=w*.72f;box(x,y,11,-6,24);poly(x,y,-11,24,0,35,11,24);for(int s:new int[]{-1,1}){box(x+s*10*u,y,3.4f,-6,32);pear(x+s*10*u,y,3.2f,32);}
 }
 /** Residence of the metropolitans, now the university: gabled wings, clock tower, the seminary church. */
 private void chernivtsi(){
  land(40,50,46,44,46,50,44);float y=g-46*u,x=w*.5f;box(x,y,60,-8,12);
  for(int s:new int[]{-1,1}){float cx=x+s*46*u;poly(cx,y,-15,12,-15,20,-9,20,-9,24,-4,24,0,32,4,24,9,24,9,20,15,20,15,12);for(int k:new int[]{-1,1}){box(cx+k*11*u,y,1.2f,20,30);}}
  box(x-13*u,y,6,12,34);crenels(x-13*u,y,6,34,4);box(x-13*u,y,4,34,40);half(x-13*u,y,4,40,8);box(x-13*u,y,.5f,47,55);
  box(x+14*u,y,10,12,20);box(x+14*u,y,6,20,28);half(x+14*u,y,6.4f,28,9);cross(x+14*u,y,36);for(int k:new int[]{-1,1}){box(x+(14+k*9)*u,y,2.4f,20,26);half(x+(14+k*9)*u,y,2.8f,26,5);}
 }
 /** The old water tower and the twin-towered Dominican church. */
 private void vinnytsia(){
  land(40,46,42,44,44,42,38);float y=g-44*u,x=w*.34f;poly(x,y,-7,-6,-5.6f,28,5.6f,28,7,-6);poly(x,y,-5.6f,28,-8.4f,32,-8.4f,44,8.4f,44,8.4f,32,5.6f,28);poly(x,y,-9.2f,44,-4,52,4,52,9.2f,44);box(x,y,3,52,56);spire(x,y,3.6f,56,63);
  x=w*.7f;box(x,y,15,-6,18);poly(x,y,-7,18,0,27,7,18);for(int s:new int[]{-1,1}){box(x+s*12*u,y,4.4f,-6,30);pear(x+s*12*u,y,4,30);}
 }
 /** Lubart's Castle: the entrance, Styrnyk and Bishop towers with battlements. */
 private void lutsk(){
  land(40,44,44,46,46,44,38);float y=g-44*u;Path wall=add();wall.addRect(w*.26f,y-16*u,w*.76f,y+8*u,Path.Direction.CW);for(int i=0;i<24;i++){float cx=w*.26f+(w*.5f)*(i+.5f)/24;box(cx,y,1.8f,16,18.4f);}
  float x=w*.5f;Path t=add();t.addRect(x-13*u,y-40*u,x+13*u,y+8*u,Path.Direction.CW);arch(t,x,y,4.4f,-8,13);crenels(x,y,13,40,6);
  x=w*.27f;box(x,y,9,-6,36);crenels(x,y,9,36,5);x=w*.76f;box(x,y,8,-6,28);poly(x,y,-9.4f,28,-5,38,5,38,9.4f,28);
 }
 /** Kamianets-Podilskyi fortress: round towers under conical roofs on the rock. */
 private void kamianets(){
  ridge(0,34,.14f,38,.22f,52,.5f,56,.76f,54,.84f,40,1,32);float y=g-52*u;add().addRect(w*.23f,y-10*u,w*.77f,y+8*u,Path.Direction.CW);
  float[][] t={{.23f,6.5f,20,38},{.34f,5,17,31},{.45f,7.5f,25,47},{.56f,5.4f,18,34},{.67f,7,23,43},{.77f,5.6f,17,33}};for(float[] q:t){box(w*q[0],y,q[1],-8,q[2]);spire(w*q[0],y,q[1]+1.6f,q[2],q[3]);box(w*q[0],y,.4f,q[3]-1,q[3]+4);}
 }
 /** Saint Catherine's Church: five Cossack-baroque domes; the Transfiguration Cathedral's round towers. */
 private void chernihiv(){
  land(42,52,46,42,42,40,36);float y=g-46*u,x=w*.3f;box(x,y,9,-8,22);box(x,y,6,22,30);pear(x,y,6,30);for(int s:new int[]{-1,1}){box(x+s*16*u,y,7,-8,17);box(x+s*16*u,y,4.4f,17,24);pear(x+s*16*u,y,4.4f,24);}
  x=w*.7f;y=g-42*u;box(x,y,15,-6,17);box(x,y,4,17,25);half(x,y,4.6f,25,6);cross(x,y,30);for(int s:new int[]{-1,1}){box(x+s*17*u,y,4.6f,-6,24);spire(x+s*17*u,y,5.6f,24,46);}
 }
 /** The White Rotunda above the valley and the column of Glory with its eagle. */
 private void poltava(){
  land(46,56,48,40,38,42,36);float y=g-50*u,x=w*.22f;box(x,y,30,-8,2);for(int i=0;i<8;i++)box(x+(-26+i*52f/7)*u,y,1.5f,2,20);add().addRoundRect(x-30*u,y-25*u,x+30*u,y-20*u,2*u,2*u,Path.Direction.CW);box(x,y,28,25,27);
  x=w*.66f;y=g-40*u;box(x,y,9,-6,12);box(x,y,6.4f,12,16);poly(x,y,-2.6f,16,-2.1f,50,2.1f,50,2.6f,16);box(x,y,3.6f,50,52.5f);half(x,y,2.4f,52.5f,3);poly(x,y,-8,62,-2,57,0,60,2,57,8,62,2,55,-2,55);
 }
 /** Shipyard gantries and the Varvarivskyi bridge over the estuary. */
 private void mykolaiv(){
  flat(38);float y=g-38*u,x=w*.24f;for(int s:new int[]{-1,1}){poly(x,y,s*34,-4,s*31,-4,s*29,42,s*32,42);}box(x,y,42,42,47);box(x-12*u,y,4,47,51);box(x+10*u,y,.4f,20,42);box(x+10*u,y,3,18,20);light(x-12*u,y-51*u,0xffff5a5f,false);
  crane(w*.47f,y,1);add().addRect(w*.6f,y-20*u,w*1.02f,y-17*u,Path.Direction.CW);for(int i=0;i<6;i++)box(w*(.62f+.076f*i),y,1.5f,-4,18);poly(w*.81f,y,-30,20,0,29,30,20,28,20,0,27,-28,20);
 }
 /** Shukhov's lattice Adzhyhol lighthouse on the estuary. */
 private void kherson(){
  flat(38);float y=g-38*u,x=w*.68f;Path o=add();o.moveTo(x-12*u,y);o.cubicTo(x-5*u,y-22*u,x-2.4f*u,y-42*u,x-2.8f*u,y-58*u);o.lineTo(x+2.8f*u,y-58*u);o.cubicTo(x+2.4f*u,y-42*u,x+5*u,y-22*u,x+12*u,y);o.close();
  for(int i=0;i<6;i++){float b=2+i*8.6f,m=b+4;float half=Math.max(1.1f,9.4f*(float)Math.pow(1-m/64f,1.5f));Path q=new Path();q.moveTo(x-half*.82f*u,y-m*u);q.lineTo(x,y-(m+3.2f)*u);q.lineTo(x+half*.82f*u,y-m*u);q.lineTo(x,y-(m-3.2f)*u);q.close();o.op(q,Path.Op.DIFFERENCE);}
  box(x,y,4.2f,58,60);box(x,y,2.6f,60,65);half(x,y,3.2f,65,4);box(x,y,17,-3,2);light(x,y-62.5f*u,0xffffe2a0,true);
  crane(w*.2f,y,1);crane(w*.31f,y,1);
 }
 /** Uzhhorod castle under the Carpathian ridge. */
 private void uzhhorod(){
  ridge(0,58,.1f,76,.2f,62,.32f,84,.45f,64,.56f,74,.68f,58,.8f,78,.92f,62,1,70);float y=g-52*u,x=w*.5f;
  Path hill=add();hill.moveTo(x-80*u,g);hill.lineTo(x-56*u,y);hill.lineTo(x+56*u,y);hill.lineTo(x+80*u,g);hill.close();
  box(x,y,30,-4,18);poly(x,y,-32,18,-24,28,24,28,32,18);for(float s:new float[]{-34,34}){box(x+s*u,y,7,-4,22);poly(x+s*u,y,-8.4f,22,-3,31,3,31,8.4f,22);}box(x+12*u,y,4.6f,18,36);spire(x+12*u,y,5.8f,36,48);
 }
 /** A neutral town: church, water tower, TV mast. */
 private void town(){
  land(38,48,40,42,48,46,36);float y=g-44*u,x=w*.3f;box(x,y,12,-6,14);box(x,y,5,14,22);pear(x,y,5,22);box(x+17*u,y,4,-6,26);pear(x+17*u,y,3.6f,26);
  x=w*.6f;poly(x,y,-3,-6,-2.4f,22,2.4f,22,3,-6);poly(x,y,-6,26,-6,36,0,40,6,36,6,26,2.4f,21,-2.4f,21);mast(w*.84f,y,52);
 }
}
