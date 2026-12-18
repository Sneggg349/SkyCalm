package ua.skycalm.app;
import android.app.*;import android.content.*;import android.graphics.*;import android.os.*;import android.view.*;import android.widget.*;
import org.junit.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.android.controller.ActivityController;import org.robolectric.annotation.*;
import java.io.*;import java.time.Duration;import java.util.*;
@RunWith(RobolectricTestRunner.class)
@Config(sdk=34,qualifiers="w411dp-h891dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE) @LooperMode(LooperMode.Mode.PAUSED)
public class Shots{
 static String out=System.getProperty("shots");
 static void idle(long ms){Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms));}
 static Bitmap shot(View v,String name,int h)throws Exception{
  Bitmap b=Bitmap.createBitmap(v.getWidth(),h,Bitmap.Config.ARGB_8888);v.draw(new Canvas(b));
  if(name!=null)try(FileOutputStream o=new FileOutputStream(out+"/"+name+".png")){b.compress(Bitmap.CompressFormat.PNG,100,o);}return b;}
 static void full(MainActivity a,String name)throws Exception{ // whole scroll content, laid out at its natural height
  View root=a.getWindow().getDecorView();shot(root,name,root.getHeight());
  android.provider.Settings.Global.putFloat(a.getContentResolver(),"animator_duration_scale",0f);a.render();idle(300);
  if(a.scroll!=null&&a.body.getHeight()>a.scroll.getHeight()){Bitmap b=Bitmap.createBitmap(a.body.getWidth(),Math.min(a.body.getHeight(),7000),Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);c.drawColor(Glass.BG);a.body.draw(c);
   try(FileOutputStream o=new FileOutputStream(out+"/"+name+"-full.png")){b.compress(Bitmap.CompressFormat.PNG,100,o);}}
  android.provider.Settings.Global.putFloat(a.getContentResolver(),"animator_duration_scale",1f);
 }
 @Test public void run()throws Exception{
  Context c=RuntimeEnvironment.getApplication();String tag=System.getProperty("tag","x"),theme=System.getProperty("theme","night");
  Repo.prefs(c).edit().putString("appTheme",theme).putString("language",System.getProperty("lang","uk")).putString("powerGroup","1.1").putBoolean("autoEnabled",false).putBoolean("autoAskedNotifications",true).putString("place","{\"ids\":[\"31\"],\"names\":[\"м. Київ\"]}").putString("kyivDistrict","sviatoshyn").apply();
  Repo.uiVisible=true;boolean[] ready={false};AlertMap.load(c,()->ready[0]=true);
  Repo.refresh(c,null);long t=System.currentTimeMillis();
  while(System.currentTimeMillis()-t<45000&&(Repo.busy.get()||System.currentTimeMillis()-t<20000)){Thread.sleep(200);idle(50);}
  Repo.lastAttempt=System.currentTimeMillis();
  System.out.println("state="+Repo.get(c).state+" valid="+Repo.get(c).valid()+" err="+Repo.get(c).error+" map="+ready[0]);
  if(System.getProperty("q")!=null)RuntimeEnvironment.setQualifiers(System.getProperty("q"));
  ActivityController<MainActivity> ac=Robolectric.buildActivity(MainActivity.class).setup();MainActivity a=ac.get();idle(1500);
  if(System.getProperty("state")!=null){long w=System.currentTimeMillis();while(Repo.busy.get()&&System.currentTimeMillis()-w<40000){Thread.sleep(100);idle(50);}Repo.busy.set(true);Repo.Snapshot s=Repo.get(c);s.state=Integer.parseInt(System.getProperty("state"));if(s.state==1&&s.causes.isEmpty())s.causes="ballistic";s.serverTime=System.currentTimeMillis();s.checked=System.currentTimeMillis();s.error=s.state<0?"HTTP 500":"";Repo.revision++;a.render();idle(1500);}
  String[] names={"overview","feed","home","safety","game","sources","maps"};String only=System.getProperty("only","0,2,6,3,1");
  if(System.getProperty("frames")!=null){a.tab=6;a.render();idle(900);a.tab=2;long u0=SystemClock.uptimeMillis();a.render();for(int f=0;f<6;f++){System.out.println("t="+(SystemClock.uptimeMillis()-u0)+" alpha="+a.body.getChildAt(1).getAlpha());idle(f==0?30:90);shot(a.getWindow().getDecorView(),tag+"-f"+f,a.getWindow().getDecorView().getHeight());}a.settings();idle(800);android.app.Dialog dl=org.robolectric.shadows.ShadowDialog.getLatestDialog();shot(dl.getWindow().getDecorView(),tag+"-settings",dl.getWindow().getDecorView().getHeight());return;}
  for(String x:only.split(",")){int i=Integer.parseInt(x);a.tab=i;a.render();idle(60);idle(1800);full(a,tag+"-"+names[i]);}
 }
}
