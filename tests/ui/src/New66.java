package ua.skycalm.app;
import android.app.*;import android.content.*;import android.view.*;import org.junit.*;import static org.junit.Assert.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;import java.util.*;
/** Whole-Ukraine clarity: partial alerts, shelling threats, levels, notification defaults. */
@RunWith(RobolectricTestRunner.class) @Config(sdk=34,qualifiers="w411dp-h891dp-420dpi") @GraphicsMode(GraphicsMode.Mode.NATIVE) @LooperMode(LooperMode.Mode.PAUSED)
public class New66{
 static Context c(){return RuntimeEnvironment.getApplication();}
 static boolean has(View v,String s){return New36.has(v,s);}
 MainActivity start(String place)throws Exception{Repo.prefs(c()).edit().putString("appTheme","night").putString("language","uk").putString("place",place).putBoolean("autoEnabled",false).putBoolean("autoAskedNotifications",true).apply();Repo.reset(c());Repo.busy.set(true);Repo.lastAttempt=System.currentTimeMillis()+6000000;MainActivity a=Robolectric.buildActivity(MainActivity.class).setup().get();Shots.idle(600);return a;}
 static Repo.Snapshot state(int st,String causes,String threats,String parts){Repo.Snapshot s=Repo.get(c());s.via="map";s.state=st;s.causes=causes;s.threats=threats;s.parts=parts;s.since=st==1?System.currentTimeMillis()-600000:0;s.checked=s.serverTime=System.currentTimeMillis();s.error="";Repo.revision++;return s;}
 @After public void free(){Repo.busy.set(false);}
 static final String NIK="{\"ids\":[\"9\",\"47\",\"351\"],\"names\":[\"Дніпропетровська область\",\"Нікопольський район\",\"м. Нікополь та Нікопольська територіальна громада\"]}";
 @Test public void partial()throws Exception{
  MainActivity a=start("{\"ids\":[\"9\"],\"names\":[\"Дніпропетровська область\"]}");state(0,"","","351,353");a.render();Shots.idle(900);
  assertTrue(has(a.body,"Тривога в частині області"));assertTrue(has(a.body,"Нікополь"));assertTrue(has(a.body,"Вибрати громаду"));assertFalse(has(a.body,"Тривогу не оголошено"));assertEquals(4,a.shownState);Shots.shot(a.getWindow().getDecorView(),"p-part",a.getWindow().getDecorView().getHeight());
  assertEquals(0xfff5b94b,Widgets.accent(Repo.get(c()),false));assertEquals("Тривога в частині",SkyWidget.word(L.context(c()),Repo.get(c()),System.currentTimeMillis()));
 }
 @Test public void shelling()throws Exception{
  MainActivity a=start(NIK);state(0,"","ARTILLERY","");a.render();Shots.idle(900);assertTrue(has(a.body,"Загроза артобстрілу"));assertFalse(has(a.body,"Тривогу не оголошено"));Shots.shot(a.getWindow().getDecorView(),"p-shell",a.getWindow().getDecorView().getHeight());
  state(1,"level-yellow","ARTILLERY","");a.render();Shots.idle(900);assertTrue(has(a.body,"Жовтий рівень"));assertTrue(has(a.body,"Також діє: загроза артобстрілу"));Shots.shot(a.getWindow().getDecorView(),"p-level",a.getWindow().getDecorView().getHeight());
 }
 @Test public void notices()throws Exception{
  Shadows.shadowOf((Application)c()).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS);Repo.prefs(c()).edit().clear().apply();Notify.init(c());start(NIK);NotificationManager nm=c().getSystemService(NotificationManager.class);
  assertTrue("new installs hear alerts",Notify.on(c(),Notify.ALERT));
  StatusNotifications.observe(c(),state(0,"","",""));assertNull(Shadows.shadowOf(nm).getNotification(42));
  StatusNotifications.observe(c(),state(0,"","ARTILLERY",""));assertNotNull(Shadows.shadowOf(nm).getNotification(42));nm.cancel(42);
  StatusNotifications.observe(c(),state(0,"","ARTILLERY",""));assertNull("not repeated",Shadows.shadowOf(nm).getNotification(42));
  StatusNotifications.observe(c(),state(1,"level-yellow","ARTILLERY",""));assertNotNull(Shadows.shadowOf(nm).getNotification(42));nm.cancel(42);
  StatusNotifications.observe(c(),state(1,"level-yellow","ARTILLERY",""));assertNull(Shadows.shadowOf(nm).getNotification(42));
  StatusNotifications.observe(c(),state(1,"level-red","ARTILLERY",""));assertNotNull("yellow to red",Shadows.shadowOf(nm).getNotification(42));
 }
 @Test public void keepsChoice()throws Exception{
  Repo.prefs(c()).edit().clear().putString("place",NIK).putBoolean("notifySplit",true).apply();assertFalse("existing silent install stays silent",Notify.on(c(),Notify.ALERT));
  Repo.prefs(c()).edit().clear().putString("place",NIK).putBoolean("notifySplit",true).putBoolean("statusNotices",true).apply();assertTrue(Notify.on(c(),Notify.ALERT));
 }
}
