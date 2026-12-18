package ua.skycalm.app;
import android.content.Context;
import android.graphics.Rect;
import android.os.*;
import android.provider.Settings;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.animation.PathInterpolator;
import java.util.*;

/**
 * One easing curve and one clock for everything that moves. The screen is rebuilt every few seconds, so progress is
 * computed from a start time kept here, not from an animator inside a view: a rebuilt view continues where it was.
 */
final class Motion {
 static final PathInterpolator EASE=new PathInterpolator(0.22f,1,0.36f,1);
 private static final Map<String,Long> starts=new HashMap<>();
 private static boolean on=true;
 /** Follows Android's "remove animations" and battery saver. */
 static boolean check(Context c){
  try{on=Settings.Global.getFloat(c.getContentResolver(),Settings.Global.ANIMATOR_DURATION_SCALE,1f)>0&&!c.getSystemService(PowerManager.class).isPowerSaveMode();}catch(Exception e){on=true;}
  return on;}
 static boolean on(){return on;}
 static void reset(){starts.clear();}
 static void keep(String prefix,Set<String> ids){for(Iterator<String> i=starts.keySet().iterator();i.hasNext();){String k=i.next();if(k.startsWith(prefix)&&!ids.contains(k.substring(prefix.length())))i.remove();}}
 /** Linear 0..1 since `key` started; starts it on first call. No key (widgets) or no motion = finished. */
 static float raw(String key,long duration){
  if(key==null||!on)return 1;long now=SystemClock.uptimeMillis();Long s=starts.get(key);if(s==null){starts.put(key,now);return 0;}return Math.min(1,(now-s)/(float)duration);}
 static float ease(float k){return EASE.getInterpolation(Math.max(0,Math.min(1,k)));}
 static int mix(int a,int b,float k){int r=0;for(int s=0;s<32;s+=8){int x=a>>>s&255,y=b>>>s&255;r|=Math.round(x+(y-x)*k)<<s;}return r;}
 static boolean seen(View v){return v.isShown()&&v.getGlobalVisibleRect(new Rect());}
 /** Redraws `v` when scrolling brings it on screen, so reveals start when seen and living views rest when hidden. */
 static void wake(View v){
  v.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
   boolean was;final ViewTreeObserver.OnScrollChangedListener l=()->{boolean now=seen(v);if(now&&!was)v.invalidate();was=now;};
   @Override public void onViewAttachedToWindow(View x){v.getViewTreeObserver().addOnScrollChangedListener(l);v.post(l::onScrollChanged);}
   @Override public void onViewDetachedFromWindow(View x){v.getViewTreeObserver().removeOnScrollChangedListener(l);}});
 }
 /** A press is a tiny scale down; release returns a little slower. */
 static void press(View v){
  if(!on){v.setStateListAnimator(null);return;}android.animation.StateListAnimator s=new android.animation.StateListAnimator();
  s.addState(new int[]{android.R.attr.state_pressed,android.R.attr.state_enabled},scale(v,0.97f,100));s.addState(new int[0],scale(v,1,200));v.setStateListAnimator(s);}
 private static android.animation.Animator scale(View v,float to,int ms){android.animation.ObjectAnimator a=android.animation.ObjectAnimator.ofPropertyValuesHolder(v,android.animation.PropertyValuesHolder.ofFloat(View.SCALE_X,to),android.animation.PropertyValuesHolder.ofFloat(View.SCALE_Y,to));a.setDuration(ms);a.setInterpolator(EASE);return a;}
 /** The next layout change inside `root` (a section opening or closing) is animated. */
 static void layout(android.view.ViewGroup root){
  if(!on)return;android.transition.TransitionSet t=new android.transition.TransitionSet();t.addTransition(new android.transition.ChangeBounds()).addTransition(new android.transition.Fade());t.setOrdering(android.transition.TransitionSet.ORDERING_TOGETHER);t.setDuration(280);t.setInterpolator(EASE);android.transition.TransitionManager.beginDelayedTransition(root,t);}
 /** A drawing that reveals itself once, when first seen. */
 static abstract class Reveal extends View {
  String key;long duration=700;
  Reveal(Context c){super(c);}
  Reveal reveal(String key){this.key=key;wake(this);return this;}
  /** Linear progress; schedules the next frame itself. */
  float progress(){if(key==null)return 1;if(!starts.containsKey(key)&&on&&!seen(this))return 0;float k=raw(key,duration);if(k<1)postInvalidateOnAnimation();return k;}
 }
}
