package ua.skycalm.app;
import android.app.*;import android.content.*;import android.os.*;import android.view.*;import android.widget.*;import org.junit.*;import static org.junit.Assert.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;import java.util.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=34,qualifiers="w411dp-h891dp-420dpi") @GraphicsMode(GraphicsMode.Mode.NATIVE) @LooperMode(LooperMode.Mode.PAUSED)
public class New37{
 static Context c(){return RuntimeEnvironment.getApplication();}
 static void shot(View v,String n)throws Exception{Shots.shot(v,n,v.getHeight());}
 static boolean has(View v,String s){return New36.has(v,s);}
 static Dialog top(){return org.robolectric.shadows.ShadowDialog.getLatestDialog();}
 MainActivity start(Intent i,String theme,String lang)throws Exception{
  Repo.prefs(c()).edit().putString("appTheme",theme).putString("language",lang).putString("place","{\"ids\":[\"31\"],\"names\":[\"м. Київ\"]}").putBoolean("autoEnabled",false).putBoolean("autoAskedNotifications",true).apply();
  Repo.reset(c());Repo.busy.set(true);Repo.lastAttempt=System.currentTimeMillis()+6000000;
  List<Spots.Spot> l=new ArrayList<>();for(int k=0;k<5;k++){Spots.Spot x=new Spots.Spot();x.kind=Spots.SHELTER;x.lat=50.4530+k*.002;x.lon=30.3650;x.address="вулиця Академіка Єфремова, "+(21+k);l.add(x);}
  try(java.io.FileOutputStream o=new java.io.FileOutputStream(Repo.spotsFile(c(),Place.current(c())))){o.write(Spots.pack(l).getBytes("UTF-8"));}
  Repo.prefs(c()).edit().putLong("spotsFetched",System.currentTimeMillis()).putInt("spotsCount",5).apply();
  MainActivity a=(i==null?Robolectric.buildActivity(MainActivity.class):Robolectric.buildActivity(MainActivity.class,i)).setup().get();Shots.idle(600);return a;}
 static void state(int st,String causes,long since,long age,String err){Repo.Snapshot s=Repo.get(c());s.placeKey="31";s.via="kyiv";s.state=st;s.causes=causes;s.since=since;s.checked=s.serverTime=System.currentTimeMillis()-age;s.error=err;Repo.revision++;}
 @After public void free(){Repo.busy.set(false);}
 @Test public void alert()throws Exception{
  MainActivity a=start(null,"night","uk");a.fix=new double[]{50.4510,30.3620};a.fixAt=SystemClock.elapsedRealtime();long now=System.currentTimeMillis();
  state(1,"ballistic",now-12*60000,0,"");a.render();Shots.idle(900);assertTrue(has(a.body,"Балістична загроза"));assertTrue(has(a.body,"Триває 12 хв"));assertTrue(has(a.body,"Єфремова, 21"));assertTrue(has(a.body,"офіційно"));shot(a.getWindow().getDecorView(),"m-alert");
  a.tab=1;a.render();assertTrue(has(a.root,"Балістична загроза · "));
  state(1,"",now-12*60000,5000,"HTTP 500");a.tab=0;a.render();Shots.idle(900);assertTrue(has(a.body,"Остання відома: тривога"));assertTrue(has(a.body,"остання вдала перевірка"));assertTrue(has(a.body,"Джерело не відповідає"));assertFalse(has(a.body,"HTTP 500"));assertFalse(has(a.body,"Тривогу не оголошено"));shot(a.getWindow().getDecorView(),"m-lost");
  state(0,"",0,5000,"HTTP 500");a.render();Shots.idle(900);assertFalse(has(a.body,"Тривогу не оголошено"));assertFalse(has(a.body,"Остання відома"));shot(a.getWindow().getDecorView(),"m-unknown");
  state(1,"",now-60000,0,"");a.toShelter();Shots.idle(900);assertEquals(3,a.tab);assertTrue(has(a.body,"Єфремова, 22"));assertTrue(has(a.body,"Ваше місце визначено"));assertNull(Shadows.shadowOf(a).getNextStartedActivity());shot(a.getWindow().getDecorView(),"m-shelter");
  a.onBackPressed();assertEquals(0,a.tab);assertFalse(a.isFinishing());a.onBackPressed();assertTrue(a.isFinishing());
 }
 @Test public void over()throws Exception{
  MainActivity a=start(null,"night","uk");long now=System.currentTimeMillis();Repo.prefs(c()).edit().putString("history:31","{\"spans\":[{\"s\":"+(now-45*60000)+",\"p\":false,\"e\":"+(now-10*60000)+"}],\"last\":0,\"seen\":"+now+"}").apply();state(0,"",0,0,"");a.render();Shots.idle(900);
  assertTrue(has(a.body,"Відбій помічено о"));assertTrue(has(a.body,"35 хв"));shot(a.getWindow().getDecorView(),"m-over");
  Repo.airforce=new Repo.Source(City.AIRFORCE);Repo.airforce.error="Источник недоступен";Repo.airforce.checked=now-3600000;state(1,"",now,0,"");a.render();assertTrue(has(a.body,"Не вдалося перевірити @kpszsu"));assertFalse(has(a.body,"Свіжих повідомлень про загрози немає"));Repo.airforce=null;
 }
 @Test public void settings()throws Exception{
  for(String[] x:new String[][]{{"night","uk"},{"light","ru"}}){MainActivity a=start(null,x[0],x[1]);state(0,"",0,0,"");a.render();a.settings();Shots.idle(600);shot(top().getWindow().getDecorView(),"m-settings-"+x[0]);
   a.backgroundSettings();Shots.idle(400);shot(top().getWindow().getDecorView(),"m-background-"+x[0]);top().dismiss();a.channelSettings();Shots.idle(400);shot(top().getWindow().getDecorView(),"m-channels-"+x[0]);top().dismiss();a.settingsScreen.dismiss();Shots.idle(300);assertNull(a.settingsScreen);a.finish();}
 }
 @Test public void action()throws Exception{
  MainActivity a=start(new Intent(c(),MainActivity.class).setAction("ua.skycalm.app.SHELTER"),"night","uk");assertEquals(3,a.tab);
  a.onNewIntent(new Intent(c(),MainActivity.class).putExtra("refresh",true));a.onResume();assertEquals(0,a.tab);
  a.settings();a.backgroundSettings();Dialog d=top();Shots.idle(300);a.onNewIntent(new Intent(c(),MainActivity.class).setAction("ua.skycalm.app.SHELTER"));a.onResume();Shots.idle(300);assertFalse(d.isShowing());assertNull(a.settingsScreen);assertEquals(3,a.tab);
  long now=System.currentTimeMillis();state(1,"",now-60000,0,"");a.render();assertEquals(1,a.shownState);state(1,"ballistic",now-60000,0,"");assertFalse(a.reading(now));a.render();assertEquals(2,a.shownState);
  Repo.prefs(c()).edit().putString("kyivHistory","{\"spans\":[{\"s\":"+(now-3600000)+",\"p\":false}],\"last\":1,\"seen\":"+(now-1800000)+"}").apply();state(0,"",now-600000,0,"");a.tab=0;a.render();assertFalse(has(a.body,"триває зараз"));assertTrue(has(a.body,"50 хв"));
 }
 @Test public void gps()throws Exception{
  Shadows.shadowOf((Application)c()).grantPermissions(android.Manifest.permission.ACCESS_FINE_LOCATION,android.Manifest.permission.ACCESS_COARSE_LOCATION);android.location.LocationManager lm=c().getSystemService(android.location.LocationManager.class);org.robolectric.shadows.ShadowLocationManager sl=Shadows.shadowOf(lm);sl.setProviderEnabled("gps",true);
  MainActivity a=start(null,"night","uk");lm=a.getSystemService(android.location.LocationManager.class);sl=Shadows.shadowOf(lm);sl.setProviderEnabled("gps",true);a.quiet=true;a.locate();a.locate();assertTrue(a.locating);assertEquals(1,sl.getLocationRequests("gps").size());
  a.stopLocating();assertEquals(0,sl.getLocationRequests("gps").size());a.locate();a.onPause();assertEquals(0,sl.getLocationRequests("gps").size());assertFalse(a.locating);
 }
 @Config(qualifiers="w360dp-h640dp-xhdpi") @Test public void big()throws Exception{
  RuntimeEnvironment.setFontScale(1.3f);MainActivity a=start(null,"night","uk");a.fix=new double[]{50.4510,30.3620};a.fixAt=SystemClock.elapsedRealtime();state(1,"ballistic",System.currentTimeMillis()-720000,0,"");a.render();Shots.idle(900);shot(a.getWindow().getDecorView(),"m-big");a.tab=3;a.render();Shots.idle(900);shot(a.getWindow().getDecorView(),"m-big-safety");a.settings();Shots.idle(400);shot(top().getWindow().getDecorView(),"m-big-settings");
 }
}
