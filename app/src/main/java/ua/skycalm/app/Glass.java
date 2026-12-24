package ua.skycalm.app;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.SystemClock;
import android.view.View;
import java.util.List;

/**
 * Visual system: a night "ink" ramp, three text roles, status colours that carry meaning, one sky-blue accent for links.
 * Quiet surfaces with hairlines everywhere; translucent glass is reserved for two places only — the status hero and the tab bar.
 */
final class Glass {
 // Palette: assigned by apply() from the chosen theme. Defaults are the "night" theme.
 static int BG=0xff0b0d14,DEEP=0xff07080d,SURFACE=0xff11141c,RAISED=0xff1a1e28,HAIR=0x14eef0f5,HAIR_STRONG=0x24eef0f5;
 static int INK=0xffeef0f5,MUTED=0xffa3a9b8,FAINT=0xff8790a4;
 static int POS=0xff4cc38a,GOLD=0xfff5b94b,RED=0xfff06a6e,RED_FILL=0xffe5484d,ACCENT=0xff8fb4ff;
 static int MINT=POS,ALERT_SURFACE=0xff2a1418,ON_FILL=0x3d4cc38a,OFF_TEXT=0xff1f1400,MAP_FILL=0x14eef0f5,MAP_LINE=0x33eef0f5;
 static boolean light;
 /** Outage blocks: a clear amber in both themes; GOLD stays the text colour. */
 static int GOLD_FILL=0xfff5b94b;
 static final int TINT_BUTTON=0;
 // TINT marks a "plain card" for callers and must stay constant.
 static final int TINT=0x0fffffff;
 static int TINT_ALERT=0x33e5484d,TINT_CALM=0x1f4cc38a,TINT_WARN=0x24f5b94b,TINT_SELECTED=RAISED;
 static final int GLOW_ALERT=0xffe5484d,GLOW_CALM=0xff2f9d6c,GLOW_WARN=0xffc8902e;
 static int TOP=BG,BOTTOM=DEEP;

 /** Theme keys: night (default), amoled, light, system. */
 static String theme(Context c){String t=Repo.prefs(c).getString("appTheme","night");if(t.equals("system"))return (c.getResources().getConfiguration().uiMode&android.content.res.Configuration.UI_MODE_NIGHT_MASK)==android.content.res.Configuration.UI_MODE_NIGHT_YES?"night":"light";return t.equals("amoled")||t.equals("light")?t:"night";}
 static int style(Context c){String t=theme(c);return t.equals("light")?R.style.AppThemeLight:t.equals("amoled")?R.style.AppThemeAmoled:R.style.AppTheme;}
 static void apply(Context c){applyKey(theme(c));}
 /** Switch the palette to "night", "amoled" or "light" (widgets draw their images in the widget theme). */
 static void applyKey(String t){
  light=t.equals("light");
  if(light){BG=0xfff5f7fa;DEEP=0xffeceff4;SURFACE=0xffffffff;RAISED=0xffeceff4;HAIR=0x14111827;HAIR_STRONG=0x24111827;INK=0xff111827;MUTED=0xff4b5565;FAINT=0xff5b6476;
   POS=0xff15803d;GOLD=0xff946200;RED=0xffc0262d;RED_FILL=0xffe5484d;ACCENT=0xff2563eb;ALERT_SURFACE=0xfffdecec;ON_FILL=0x2915803d;GOLD_FILL=0xffd98a14;OFF_TEXT=0xff1f1400;MAP_FILL=0x0f111827;MAP_LINE=0x33111827;
   TINT_ALERT=0x29e5484d;TINT_CALM=0x1f15803d;TINT_WARN=0x29f5b94b;}
  else{boolean amoled=t.equals("amoled");BG=amoled?0xff000000:0xff0b0d14;DEEP=amoled?0xff000000:0xff07080d;SURFACE=amoled?0xff111216:0xff141823;RAISED=amoled?0xff1d1f25:0xff1f2431;HAIR=0x14eef0f5;HAIR_STRONG=0x24eef0f5;INK=0xffeef0f5;MUTED=0xffa3a9b8;FAINT=0xff8790a4;
   POS=0xff4cc38a;GOLD=0xfff5b94b;RED=0xfff06a6e;RED_FILL=0xffe5484d;ACCENT=0xff8fb4ff;ALERT_SURFACE=amoled?0xff1f0d10:0xff2a1418;GOLD_FILL=0xfff5b94b;ON_FILL=0x3d4cc38a;OFF_TEXT=0xff1f1400;MAP_FILL=0x14eef0f5;MAP_LINE=0x33eef0f5;
   TINT_ALERT=0x33e5484d;TINT_CALM=0x1f4cc38a;TINT_WARN=0x24f5b94b;}
  MINT=POS;TINT_SELECTED=RAISED;TOP=BG;BOTTOM=DEEP;
 }
 /** Status and navigation bars follow the theme (needed for "system", which a static style cannot express). */
 static void bars(android.app.Activity a){
  android.view.Window w=a.getWindow();w.setStatusBarColor(BG);w.setNavigationBarColor(DEEP);tint(w,BG);
  int f=w.getDecorView().getSystemUiVisibility();
  if(light)f|=View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;else f&=~(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
  w.getDecorView().setSystemUiVisibility(f);
 }
 /** Over the open sky the status bar takes the sky's colour, then returns to the page as it scrolls. */
 static void bars(android.app.Activity a,int sky,float page){
  bars(a);android.view.Window w=a.getWindow();int top=Motion.mix(Motion.mix(sky,0xff000000,.18f),BG,page);w.setStatusBarColor(top);tint(w,top);
  if(page<.5f)w.getDecorView().setSystemUiVisibility(w.getDecorView().getSystemUiVisibility()&~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
 }
 /** Colours behind the transparent system bars when the app draws edge to edge (Android 16 ignores the opt-out for target 36). */
 static final class Bars extends android.graphics.drawable.Drawable {
  int top,bottom;final android.graphics.Paint p=new android.graphics.Paint();
  @Override public void draw(android.graphics.Canvas c){android.graphics.Rect b=getBounds();float m=b.exactCenterY();p.setColor(top);c.drawRect(b.left,b.top,b.right,m,p);p.setColor(bottom);c.drawRect(b.left,m,b.right,b.bottom,p);}
  @Override public void setAlpha(int a){} @Override public void setColorFilter(android.graphics.ColorFilter f){} @Override public int getOpacity(){return android.graphics.PixelFormat.OPAQUE;}
 }
 private static final java.util.WeakHashMap<android.view.Window,Bars> EDGE=new java.util.WeakHashMap<>();
 private static void tint(android.view.Window w,int top){Bars b=EDGE.get(w);if(b!=null&&(b.top!=top||b.bottom!=DEEP)){b.top=top;b.bottom=DEEP;b.invalidateSelf();}}
 /** Keeps the page clear of the system bars, the camera cutout and the keyboard. Does nothing while the system still reserves that space. */
 static void edge(android.app.Activity a,View page){
  if(android.os.Build.VERSION.SDK_INT<30)return;final int l=page.getPaddingLeft(),t=page.getPaddingTop(),r=page.getPaddingRight(),b=page.getPaddingBottom();
  page.setOnApplyWindowInsetsListener((v,x)->{
   android.graphics.Insets n=x.getInsets(android.view.WindowInsets.Type.systemBars()|android.view.WindowInsets.Type.displayCutout()|android.view.WindowInsets.Type.ime());
   if((n.top>0||n.bottom>0)&&!EDGE.containsKey(a.getWindow())){Bars k=new Bars();k.top=a.getWindow().getStatusBarColor();if(k.top==0)k.top=BG;k.bottom=DEEP;EDGE.put(a.getWindow(),k);a.getWindow().setBackgroundDrawable(k);}
   v.setPadding(l+n.left,t+n.top,r+n.right,b+n.bottom);return x;});
 }
 private Glass(){}
 private static Typeface medium;
 /** Onest, weight 550: titles, labels of controls, key figures. */
 static Typeface medium(Context c){if(medium==null)try{medium=c.getResources().getFont(R.font.onest_medium);}catch(Exception e){medium=Typeface.create("sans-serif-medium",Typeface.NORMAL);}return medium;}
 static float dp(Context c,float v){return v*c.getResources().getDisplayMetrics().density;}

 /** Translucent glass: status tint, faint top sheen and a single hairline that catches light at the top edge. */
 static final class Panel extends Drawable {
  final Paint fill=new Paint(Paint.ANTI_ALIAS_FLAG),sheen=new Paint(Paint.ANTI_ALIAS_FLAG),rim=new Paint(Paint.ANTI_ALIAS_FLAG);
  final float radius,stroke;final RectF r=new RectF();float rad;
  Panel(Context c,float radiusDp,int tint){radius=dp(c,radiusDp);stroke=Math.max(1f,dp(c,1));fill.setColor(light&&tint==TINT?0x99ffffff:tint);rim.setStyle(Paint.Style.STROKE);rim.setStrokeWidth(stroke);}
  @Override protected void onBoundsChange(Rect b){
   r.set(b.left+stroke/2,b.top+stroke/2,b.right-stroke/2,b.bottom-stroke/2);rad=Math.min(radius,r.height()/2);
   sheen.setShader(new LinearGradient(0,b.top,0,b.top+Math.max(1,b.height()*0.5f),light?0x80ffffff:0x12ffffff,0x00ffffff,Shader.TileMode.CLAMP));
   rim.setShader(new LinearGradient(0,b.top,0,b.bottom,light?0x1f111827:0x38ffffff,light?0x14111827:0x10ffffff,Shader.TileMode.CLAMP));
  }
  @Override public void draw(Canvas c){c.drawRoundRect(r,rad,rad,fill);c.drawRoundRect(r,rad,rad,sheen);c.drawRoundRect(r,rad,rad,rim);}
  @Override public void setAlpha(int a){fill.setAlpha(a);invalidateSelf();}
  @Override public void setColorFilter(ColorFilter f){fill.setColorFilter(f);invalidateSelf();}
  @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
  @Override public void getOutline(Outline o){o.setRoundRect(getBounds(),rad);}
 }
 static GradientDrawable solid(Context c,int color,int radiusDp,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(c,radiusDp));if(stroke!=0)d.setStroke(Math.max(1,Math.round(dp(c,1))),stroke);return d;}
 /** Card with a meaning: the plain surface tinted with a status colour. */
 static Drawable panel(Context c,int tint){return solid(c,Motion.mix(SURFACE,tint|0xff000000,(tint>>>24)/255f),20,0);}
 /** Plain card: one surface step above the page and a hairline. */
 static Drawable surface(Context c){return solid(c,SURFACE,20,light?HAIR:0);}
 static Drawable ripple(Context c,Drawable content,int radiusDp,int rippleColor){GradientDrawable mask=solid(c,0xffffffff,radiusDp,0);return new RippleDrawable(ColorStateList.valueOf(rippleColor),content,mask);}
 /** Secondary button: raised surface, hairline, radius 12. */
 static Drawable pill(Context c,int ignored){return ripple(c,solid(c,RAISED,12,HAIR_STRONG),12,light?0x1f111827:0x1fffffff);}
 /** Primary button: off-white from the ramp with dark text, radius 12. */
 static Drawable primary(Context c){return ripple(c,solid(c,INK,12,0),12,light?0x33ffffff:0x28000000);}
 /** The page under the open sky: rounded top, the status tint fades into the page colour. */
 static Drawable page(Context c,int tint){
  float r=dp(c,24);float[] top={r,r,r,r,0,0,0,0};GradientDrawable base=new GradientDrawable(),wash=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{tint,tint&0xffffff});
  base.setColor(BG);base.setCornerRadii(top);wash.setCornerRadii(top);return new LayerDrawable(new Drawable[]{base,wash});}
 static Drawable sheet(Context c){return solid(c,SURFACE,16,HAIR_STRONG);}

 /** The signature: a status dot. Still when calm or unknown; during an official alert a ring expands from it, because the state is live. */
 static final class Orb extends View {
  final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);final int color;final boolean pulse;
  Orb(Context c,int color,boolean pulse){super(c);this.color=color;this.pulse=pulse&&Motion.on();if(this.pulse)Motion.wake(this);}
  @Override protected void onDraw(Canvas c){
   float cx=getWidth()/2f,cy=getHeight()/2f,r=Math.min(cx,cy),dot=r*0.36f;int rgb=color&0x00ffffff;
   p.setStyle(Paint.Style.FILL);p.setColor(rgb|0x26000000);c.drawCircle(cx,cy,dot*1.9f,p);
   if(pulse){
    float k=(SystemClock.uptimeMillis()%1600)/1600f,e=Motion.ease(k);
    p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(getContext(),1.5f));
    p.setColor(rgb|((Math.round(0xa6*(1-k)*(1-k*.35f)))<<24));
    c.drawCircle(cx,cy,dot+(r-dot)*e,p);
    p.setStyle(Paint.Style.FILL);
   }
   p.setColor(color);c.drawCircle(cx,cy,dot,p);
   if(pulse&&Motion.seen(this))postInvalidateOnAnimation();
  }
 }

 /** 24-hour strip: observed alert spans in red; the part with no recent observations is hatched. */
 static final class Timeline extends Motion.Reveal {
  final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);final long from,now;final List<long[]> spans,unknown;
  Timeline(Context c,long from,long now,List<long[]> spans,List<long[]> unknown){super(c);this.from=from;this.now=now;this.spans=spans;this.unknown=unknown;}
  @Override protected void onDraw(Canvas c){
   float w=getWidth(),h=getHeight(),r=dp(getContext(),4);RectF all=new RectF(0,0,w,h);
   p.setColor(RAISED);c.drawRoundRect(all,r,r,p);
   c.save();Path clip=new Path();clip.addRoundRect(all,r,r,Path.Direction.CW);c.clipPath(clip);
   // Hatched like "schedule not in force": nobody was watching then.
   p.setColor(HAIR_STRONG);p.setStrokeWidth(dp(getContext(),1.5f));for(long[] u:unknown){float a=x(Math.max(u[0],from)),b=x(Math.min(u[1],now));c.save();c.clipRect(a,0,b,h);for(float s=a-h;s<b;s+=h*0.6f)c.drawLine(s,h,s+h,0,p);c.restore();}
   p.setColor(RED_FILL);float k=progress();if(k<1)c.clipRect(0,0,w*Motion.ease(k),h);
   for(long[] s:spans){float a=x(Math.max(s[0],from)),b=Math.max(a+dp(getContext(),3),x(Math.min(s[1],now)));c.drawRect(a,0,b,h,p);}
   c.restore();
   p.setColor(HAIR_STRONG);for(int i=1;i<4;i++){float x=w*i/4f;c.drawRect(x-0.5f,0,x+0.5f,h,p);}
  }
  float x(long t){return (float)((t-from)/(double)(now-from))*getWidth();}
 }

 /** One day 00:00–24:00: planned outages in amber on a quiet track, ticks every 6 h, a "now" marker for today. */
 static final class PowerBar extends View {
  final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);final List<int[]> off;final int now,color;
  PowerBar(Context c,List<int[]> off,int now,int color){super(c);this.off=off;this.now=now;this.color=color;}
  @Override protected void onDraw(Canvas c){
   float w=getWidth(),h=getHeight(),r=dp(getContext(),4);RectF all=new RectF(0,0,w,h);
   p.setColor(RAISED);c.drawRoundRect(all,r,r,p);
   c.save();Path clip=new Path();clip.addRoundRect(all,r,r,Path.Direction.CW);c.clipPath(clip);
   p.setColor(color);for(int[] o:off)c.drawRect(w*o[0]/1440f,0,w*o[1]/1440f,h,p);
   c.restore();
   p.setColor(HAIR_STRONG);for(int i=1;i<4;i++){float x=w*i/4f;c.drawRect(x-0.5f,0,x+0.5f,h,p);}
   if(now>=0){float x=w*now/1440f,d=dp(getContext(),2);p.setColor(INK);c.drawRect(x-d/2,-d,x+d/2,h+d,p);}
  }
 }


 /** Rail of the feed: a continuous line with a dot per post, filled for official sources. */
 static final class Rail extends View {
  final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);final boolean official,first,last;
  Rail(Context c,boolean official,boolean first,boolean last){super(c);this.official=official;this.first=first;this.last=last;}
  @Override protected void onDraw(Canvas c){
   float x=getWidth()/2f,y=dp(getContext(),20),r=dp(getContext(),4),w=dp(getContext(),1);p.setStyle(Paint.Style.FILL);p.setColor(HAIR_STRONG);
   c.drawRect(x-w/2,first?y:0,x+w/2,last?y:getHeight(),p);p.setColor(BG);c.drawCircle(x,y,r+dp(getContext(),3),p);
   if(official){p.setColor(POS);c.drawCircle(x,y,r,p);}else{p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(getContext(),1.5f));p.setColor(FAINT);c.drawCircle(x,y,r-w/2,p);}
  }
 }

 /**
  * The day at a glance: 24 hour cells in two rows (00-11, 12-23), each split in half-hours: amber = planned outage,
  * soft green = power by schedule. Past hours are dimmed, the current hour is outlined with a "now" tick.
  * In "unknown" mode (emergency shutdowns) every cell is hatched: the schedule predicts nothing.
  */
 /** A row of links that wraps to the next line instead of running off a narrow screen or large text. */
 static final class Flow extends android.view.ViewGroup {
  Flow(Context c){super(c);}
  private int place(int width,boolean set){int x=0,y=0,line=0;
   for(int i=0;i<getChildCount();i++){android.view.View v=getChildAt(i);if(v.getVisibility()==GONE)continue;int w=v.getMeasuredWidth(),hh=v.getMeasuredHeight();
    if(x>0&&x+w>width){x=0;y+=line;line=0;}if(set)v.layout(x,y,x+w,y+hh);x+=w;line=Math.max(line,hh);}return y+line;}
  @Override protected void onMeasure(int w,int h){int width=MeasureSpec.getSize(w);for(int i=0;i<getChildCount();i++)getChildAt(i).measure(MeasureSpec.makeMeasureSpec(width,MeasureSpec.AT_MOST),MeasureSpec.makeMeasureSpec(0,MeasureSpec.UNSPECIFIED));setMeasuredDimension(width,place(width,false));}
  @Override protected void onLayout(boolean c,int l,int t,int r,int b){place(r-l,true);}
 }
 static final class PowerGrid extends Motion.Reveal {
  final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG),t=new Paint(Paint.ANTI_ALIAS_FLAG);final List<int[]> off;final int now;final boolean unknown;
  final float gap,cellH,radius;
  PowerGrid(Context c,List<int[]> off,int now,boolean unknown){super(c);this.off=off;this.now=now;this.unknown=unknown;gap=dp(c,4);cellH=dp(c,36);radius=dp(c,6);
   t.setTextAlign(Paint.Align.CENTER);t.setTextSize(dp(c,12));t.setTypeface(medium(c));t.setFontFeatureSettings("tnum");}
  @Override protected void onMeasure(int w,int h){int width=MeasureSpec.getSize(w);setMeasuredDimension(width,Math.round(cellH*2+gap));}
  boolean offAt(int minute){for(int[] o:off)if(minute>=o[0]&&minute<o[1])return true;return false;}
  @Override protected void onDraw(Canvas c){
   float cw=(getWidth()-gap*11)/12f,d=dp(getContext(),1),k=progress()*duration;RectF r=new RectF();
   for(int h=0;h<24;h++){
    float x=(h%12)*(cw+gap),y=(h/12)*(cellH+gap);r.set(x,y,x+cw,y+cellH);
    boolean past=now>=0&&(h+1)*60<=now;
    c.save();Path clip=new Path();clip.addRoundRect(r,radius,radius,Path.Direction.CW);c.clipPath(clip);
    p.setStyle(Paint.Style.FILL);
    if(unknown){p.setColor(RAISED);c.drawRect(r,p);p.setColor(GOLD);p.setAlpha(past?40:90);p.setStrokeWidth(1.5f*d);
     for(float s=x-cellH;s<x+cw;s+=7*d)c.drawLine(s,y+cellH,s+cellH,y,p);}
    else for(int half=0;half<2;half++){boolean o=offAt(h*60+half*30+15);
     if(half==0&&o==offAt(h*60+45)){half=1;} // a whole hour is one block, without a seam
     int from=half==1&&o==offAt(h*60+15)?0:half;
     // Outage hours light up in order of time: the eye follows the day from 00 to 23.
     float lit=key==null?1:Motion.ease((k-h*18)/(duration-23*18f));
     if(o){p.setColor(RAISED);c.drawRect(x+from*cw/2,y,x+(half+1)*cw/2,y+cellH,p);p.setColor(GOLD_FILL);p.setAlpha(Math.round((past?110:255)*lit));}else{p.setColor(ON_FILL);if(past)p.setAlpha((ON_FILL>>>24)/2);}
     c.drawRect(x+from*cw/2,y,x+(half+1)*cw/2,y+cellH,p);}
    c.restore();
    String hh=String.format(java.util.Locale.ROOT,"%02d",h);float ty=y+cellH/2-(t.descent()+t.ascent())/2;boolean dawned=key==null||k>h*18+90;
    for(int half=0;half<2;half++){c.save();c.clipRect(x+half*cw/2,y,x+(half+1)*cw/2,y+cellH);t.setColor(!unknown&&dawned&&offAt(h*60+half*30+15)?OFF_TEXT:unknown?MUTED:INK);t.setAlpha(past?200:255);c.drawText(hh,x+cw/2,ty,t);c.restore();}
    if(now>=h*60&&now<(h+1)*60){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2*d);p.setColor(ACCENT);RectF o=new RectF(r);o.inset(d,d);c.drawRoundRect(o,radius,radius,p);}
   }
  }
 }
 /** Legend mark for hours the schedule does not predict, drawn like the cells themselves. */
 static final class Hatch extends Drawable {
  final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);final Context c;Hatch(Context c){this.c=c;}
  @Override public void draw(Canvas k){RectF b=new RectF(getBounds());float d=dp(c,1);k.save();Path r=new Path();r.addRoundRect(b,3*d,3*d,Path.Direction.CW);k.clipPath(r);p.setColor(RAISED);k.drawRect(b,p);p.setColor(GOLD);p.setAlpha(150);p.setStrokeWidth(1.2f*d);for(float s=b.left-b.height();s<b.right;s+=4*d)k.drawLine(s,b.bottom,s+b.height(),b.top,p);p.setAlpha(255);k.restore();}
  @Override public void setAlpha(int a){} @Override public void setColorFilter(ColorFilter f){} @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
 }
 /** First child is a picture as tall as the second one. */
 static final class Strip extends android.widget.FrameLayout {
  Strip(Context c){super(c);}
  @Override protected void onMeasure(int w,int h){View v=getChildAt(1);int W=MeasureSpec.getSize(w);v.measure(MeasureSpec.makeMeasureSpec(W,MeasureSpec.EXACTLY),h);int H=v.getMeasuredHeight();getChildAt(0).measure(MeasureSpec.makeMeasureSpec(W,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(H,MeasureSpec.EXACTLY));setMeasuredDimension(W,H);}
 }
 /** Small legend swatch. */
 static Drawable swatch(Context c,int color){GradientDrawable g=solid(c,color,3,0);g.setSize(Math.round(dp(c,10)),Math.round(dp(c,10)));return g;}
 /** Still background. Colour appears only during an official alert: a red field at the top that fades in with the state. */
 static final class Backdrop extends View {
  final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.DITHER_FLAG);
  /** Under the open sky the status tint belongs to the page itself. */
  boolean plain;
  Backdrop(Context c){super(c);}
  @Override protected void onDraw(Canvas c){
   int w=getWidth(),h=getHeight();if(w==0||h==0)return;
   p.setShader(null);p.setColor(BG);c.drawRect(0,0,w,h,p);float a=plain?0:SkyScene.part(SkyScene.ALERT);
   if(a>0){p.setColor(0xffffffff);p.setShader(new LinearGradient(0,0,0,h*0.42f,(Math.round(0x38*a)<<24)|0xe5484d,0x00e5484d,Shader.TileMode.CLAMP));c.drawRect(0,0,w,h*0.42f,p);}
   if(SkyScene.changing())postInvalidateOnAnimation();
  }
 }
 /** Bottom navigation: the selected pill slides to the new tab. Its position is static because the bar is rebuilt with the screen. */
 static final class Tabs extends android.widget.LinearLayout {
  private static float from=-1,to=-1;private static long at;
  final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);final boolean selected;
  Tabs(Context c,int index){super(c);setWillNotDraw(false);selected=index>=0;if(selected){if(to<0)from=to=index;else if(index!=to){from=pos();to=index;at=SystemClock.uptimeMillis();}}}
  private static float part(){return Motion.on()?Math.min(1,(SystemClock.uptimeMillis()-at)/320f):1;}
  private static float pos(){return from+(to-from)*Motion.ease(part());}
  @Override protected void onDraw(Canvas c){
   p.setColor(DEEP);c.drawRect(0,0,getWidth(),getHeight(),p);p.setColor(HAIR);c.drawRect(0,0,getWidth(),Math.max(1,dp(getContext(),1)),p);
   if(!selected||getChildCount()==0)return;float cell=(getWidth()-getPaddingLeft()-getPaddingRight())/(float)getChildCount(),x=getPaddingLeft()+cell*pos(),r=dp(getContext(),12),m=dp(getContext(),2);
   p.setColor(light?SURFACE:RAISED);c.drawRoundRect(x+m,getPaddingTop(),x+cell-m,getHeight()-getPaddingBottom(),r,r,p);if(part()<1)postInvalidateOnAnimation();}
 }
 /** One day's temperatures on the scale of all shown days: blue below zero, amber above, so frost is visible at a glance. */
 static final class Range extends Motion.Reveal {
  final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);final double lo,hi,min,max;
  Range(Context c,double lo,double hi,double min,double max){super(c);this.lo=lo;this.hi=Math.max(hi,lo+1);this.min=min;this.max=max;}
  float x(double t){return (float)((t-lo)/(hi-lo))*getWidth();}
  @Override protected void onDraw(Canvas c){
   float w=getWidth(),h=getHeight(),r=h/2,k=Motion.ease(progress());p.setColor(RAISED);c.drawRoundRect(0,0,w,h,r,r,p);
   float a=x(min),b=Math.max(a+h,a+(x(max)-a)*k);if(b>w){a-=b-w;b=w;}Path clip=new Path();clip.addRoundRect(a,0,b,h,r,r,Path.Direction.CW);c.save();c.clipPath(clip);
   float z=x(0);p.setColor(ACCENT);c.drawRect(0,0,Math.max(0,Math.min(w,z)),h,p);p.setColor(GOLD_FILL);c.drawRect(Math.max(0,Math.min(w,z)),0,w,h,p);c.restore();}
 }
 /** Thin bar that moves to its new value. */
 static final class Progress extends View {
  final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);float value;android.animation.ValueAnimator run;
  Progress(Context c,float value){super(c);this.value=value;}
  void set(float v){if(run!=null)run.cancel();if(!Motion.on()){value=v;invalidate();return;}run=android.animation.ValueAnimator.ofFloat(value,v);run.setDuration(320);run.setInterpolator(Motion.EASE);run.addUpdateListener(a->{value=(float)a.getAnimatedValue();invalidate();});run.start();}
  @Override protected void onDraw(Canvas c){float w=getWidth(),h=getHeight(),r=h/2;p.setColor(RAISED);c.drawRoundRect(0,0,w,h,r,r,p);if(value>0){p.setColor(value>=1?POS:ACCENT);c.drawRoundRect(0,0,Math.max(h,w*value),h,r,r,p);}}
 }
}
