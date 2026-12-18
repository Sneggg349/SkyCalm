package ua.skycalm.app;
import android.content.*;import android.os.*;import android.view.*;import android.widget.*;import org.junit.*;import static org.junit.Assert.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;import java.time.*;import java.util.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk={26,34,35},qualifiers="w411dp-h891dp-420dpi") @GraphicsMode(GraphicsMode.Mode.NATIVE) @LooperMode(LooperMode.Mode.PAUSED)
public class Taps{
 static void idle(long ms){Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms));}
 static void all(View v,List<View> out){out.add(v);if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++)all(((ViewGroup)v).getChildAt(i),out);}
 static View parentOf(View root,String s){List<View> l=new ArrayList<>();all(root,l);for(View v:l)if(v instanceof TextView&&((TextView)v).getText().toString().contains(s))return (View)v.getParent();throw new AssertionError(s);}
 @Test public void run()throws Exception{
  Context c=RuntimeEnvironment.getApplication();Repo.prefs(c).edit().putBoolean("autoEnabled",false).putBoolean("autoAskedNotifications",true).putString("place","{\"ids\":[\"31\"],\"names\":[\"м. Київ\"]}").putString("kyivDistrict","sviatoshyn").apply();Repo.lastAttempt=System.currentTimeMillis()+600000;
  MainActivity a=Robolectric.buildActivity(MainActivity.class).setup().get();idle(500);
  assertTrue("font",Glass.medium(a)!=null&&!Glass.medium(a).equals(android.graphics.Typeface.create("sans-serif-medium",0)));
  List<View> v=new ArrayList<>();all(a.root,v);Glass.Tabs bar=null;for(View x:v)if(x instanceof Glass.Tabs)bar=(Glass.Tabs)x;assertEquals(6,bar.getChildCount());
  for(int i=0;i<6;i++){v.clear();all(a.root,v);for(View x:v)if(x instanceof Glass.Tabs)bar=(Glass.Tabs)x;bar.getChildAt(i).performClick();idle(700);assertEquals(MainActivity.TABS[i],a.tab);if(a.body.getChildCount()>0)assertEquals(1f,a.body.getChildAt(0).getAlpha(),0.01f);}
  a.tab=3;a.render();idle(700);String t=c.getString(R.string.feat_memo_bleed_t);View head=parentOf(a.body,L.s(a,R.string.feat_memo_bleed_t));ViewGroup m=(ViewGroup)head.getParent();View more=m.getChildAt(m.indexOfChild(head)+1);
  assertEquals(View.GONE,more.getVisibility());head.performClick();idle(600);assertEquals(View.VISIBLE,more.getVisibility());assertTrue(a.openMemos.contains("bleed"));head.performClick();idle(600);assertEquals(View.GONE,more.getVisibility());
  v.clear();all(a.body,v);for(View x:v)if(x instanceof CheckBox){((CheckBox)x).setChecked(true);break;}idle(500);boolean seen=false;v.clear();all(a.body,v);for(View x:v)if(x instanceof TextView&&((TextView)x).getText().toString().equals("1 / 13"))seen=true;assertTrue("bag counter",seen);
  a.notificationSettings();idle(500);v.clear();all(a.notifyBox,v);int n=0;for(View x:v)if(x instanceof Switch&&n++<3)((Switch)x).toggle();idle(500);
  a.settings();idle(300);a.themeSettings();idle(300);a.languageSettings();idle(300);a.widgetSettings();idle(300);a.chooseGroup();idle(300);
  a.tab=6;a.render();idle(700);parentOf(a.body,"deepstatemap").getClass();((View)parentOf(a.body,"deepstatemap").getParent()).performClick();Intent i=Shadows.shadowOf(a).getNextStartedActivity();assertEquals("front",i.getStringExtra(MapActivity.EXTRA_MAP));
  Robolectric.buildActivity(MapActivity.class,i).setup();idle(300);
  android.provider.Settings.Global.putFloat(a.getContentResolver(),"animator_duration_scale",0f);a.tab=0;a.render();assertEquals(1f,a.body.getChildAt(0).getAlpha(),0f);assertFalse(Motion.on());
  SkyWidget.render(a);System.out.println("ok sdk "+Build.VERSION.SDK_INT);
 }}
