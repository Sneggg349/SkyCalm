package ua.skycalm.app;
import android.app.*;import android.content.*;import android.os.*;import android.view.*;import android.widget.*;import org.junit.*;import static org.junit.Assert.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;import java.util.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=34,qualifiers="w411dp-h891dp-420dpi") @GraphicsMode(GraphicsMode.Mode.NATIVE) @LooperMode(LooperMode.Mode.PAUSED)
public class New36{
 static Context c(){return RuntimeEnvironment.getApplication();}
 static void shot(View v,String n)throws Exception{Shots.shot(v,n,v.getHeight());}
 static void wait(java.util.function.BooleanSupplier ok,long ms)throws Exception{long t=System.currentTimeMillis();while(!ok.getAsBoolean()&&System.currentTimeMillis()-t<ms){Thread.sleep(100);Shots.idle(50);}}
 static boolean has(View v,String s){List<View> l=new ArrayList<>();Taps.all(v,l);for(View x:l)if(x instanceof TextView&&((TextView)x).getText().toString().contains(s))return true;return false;}
 @Test public void fresh()throws Exception{
  Repo.prefs(c()).edit().putString("appTheme",System.getProperty("theme","night")).putString("language",System.getProperty("lang","uk")).putBoolean("autoEnabled",false).putBoolean("autoAskedNotifications",true).apply();
  Repo.refresh(c(),null);assertFalse(Repo.busy.get());assertTrue(Place.current(c()).initial);assertFalse(Repo.get(c()).valid());
  MainActivity a=Robolectric.buildActivity(MainActivity.class).setup().get();Shots.idle(900);shot(a.getWindow().getDecorView(),"n-welcome");SkyWidget.render(a);
  a.findPlace();Shots.idle(500);shot(a.finder.getWindow().getDecorView(),"n-find0");a.finderInput.setText("одесса");wait(()->has(a.finderList,"Одеса"),20000);Shots.idle(300);assertTrue(has(a.finderList,"Одеський район"));shot(a.finder.getWindow().getDecorView(),"n-find");
  View row=Taps.parentOf(a.finderList,"Одеса");row.performClick();Shots.idle(300);Place p=Place.current(c());assertEquals("18",p.stateId);assertEquals("Одеса",p.label());assertFalse(p.initial);
  long t=System.currentTimeMillis();wait(()->!Repo.busy.get()&&System.currentTimeMillis()-t>15000,60000);System.out.println("odesa valid="+Repo.get(c()).valid()+" channels="+String.join(",",Repo.channels(c())));
  for(Repo.Source s:Repo.get(c()).sources)System.out.println(s.name+" "+s.posts.size()+" "+s.error);
  a.render();Shots.idle(1800);Shots.full(a,"n-od");a.tab=1;a.archive=true;a.render();Shots.idle(1800);Shots.full(a,"n-od-feed");a.settings();Shots.idle(500);Dialog d=org.robolectric.shadows.ShadowDialog.getLatestDialog();shot(d.getWindow().getDecorView(),"n-settings");a.pickLocation();Shots.idle(500);d=org.robolectric.shadows.ShadowDialog.getLatestDialog();shot(d.getWindow().getDecorView(),"n-pick");
 }
 @Test public void old(){ // an install from 3.5 that never chose a place stays in Kyiv, Sviatoshyn
  Repo.prefs(c()).edit().putString("snapshot","{}").putString("channels","AerisRimor,kyiv_nebo,SK_DM_SK").apply();Place p=Place.current(c());assertFalse(p.initial);assertTrue(p.kyiv());assertEquals("31",p.key);assertEquals("Київ",p.label());
  assertTrue(Place.local(c(),new Engine.Post("a","1","Борщагівка уважно",1)));assertFalse(Place.local(c(),new Engine.Post("a","1","Троєщина",1)));assertEquals(4,Repo.channels(c()).length);
 }
 @Test public void own(){Repo.prefs(c()).edit().putString("snapshot","{}").putString("channels","abcde,fghij").putString("kyivDistrict","obolon").apply();Place.current(c());assertEquals("obolon",Repo.prefs(c()).getString("kyivDistrict",""));assertEquals(2,Repo.channels(c()).length);}
 @Test public void arrow()throws Exception{
  Repo.prefs(c()).edit().putString("appTheme",System.getProperty("theme","night")).putString("language",System.getProperty("lang","uk")).putString("place","{\"ids\":[\"31\"],\"names\":[\"м. Київ\"]}").putBoolean("autoEnabled",false).putBoolean("autoAskedNotifications",true).apply();Repo.lastAttempt=System.currentTimeMillis()+600000;
  MainActivity a=Robolectric.buildActivity(MainActivity.class).setup().get();Shots.idle(500);Spots.Spot x=Spots.parseDsns("{\"data\":{\"items\":[{\"id\":58,\"shyrota\":\"50.4530\",\"dovhota\":\"30.3650\"}]}}").get(0);x.address="вулиця Академіка Єфремова, 21";
  a.fix=new double[]{50.4510,30.3620};a.pointer(x);Shots.idle(500);View v=a.pointer.getWindow().getDecorView();shot(v,"n-arrow0");for(int i=0;i<40;i++)a.pointer.turned(300);shot(v,"n-arrow1");for(int i=0;i<40;i++)a.pointer.turned(45);shot(v,"n-arrow2");
  android.location.Location l=new android.location.Location("gps");l.setLatitude(50.4529);l.setLongitude(30.3649);l.setAccuracy(8);a.pointer.onLocationChanged(l);shot(v,"n-arrow3");a.pointer.dismiss();Shots.idle(200);
 }
}
