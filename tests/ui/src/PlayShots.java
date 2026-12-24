package ua.skycalm.app;
import android.content.*;import android.graphics.*;import java.io.*;import java.util.*;import org.junit.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=34,qualifiers="w411dp-h891dp-420dpi") @GraphicsMode(GraphicsMode.Mode.NATIVE) @LooperMode(LooperMode.Mode.PAUSED)
public class PlayShots {
 static Context c(){return RuntimeEnvironment.getApplication();}
 @Test public void lightShots()throws Exception{
  long now=System.currentTimeMillis();
  AlertMap.load(c(),null);
  long deadline=System.currentTimeMillis()+5000;
  while(AlertMap.shapes()==null&&System.currentTimeMillis()<deadline)Thread.sleep(20);
  Repo.Source af=new Repo.Source("kpszsu");
  af.checked=now;af.lastPost=now-90_000L;
  af.posts=Arrays.asList(
   new Engine.Post("kpszsu","1","БпЛА через Чернігівщину в бік Києва",now-90_000L),
   new Engine.Post("kpszsu","2","Ракета з півдня на Одесу",now-180_000L)
  );
  Repo.airforce=af;
  Repo.prefs(c()).edit().putString("language","uk").putString("appTheme","light").putString("powerGroup","1.1").putString("place","{\"ids\":[\"31\"],\"names\":[\"м. Київ\"]}").putString("kyivDistrict","sviatoshyn").apply();
  Repo.busy.set(true);
  try{
   MainActivity a=new New37().start(null,"light","uk");
   New37.state(1,"ballistic",now,now-18*60_000L,"");
   a.tab=0;a.render();Shots.idle(350);New37.shot(a.getWindow().getDecorView(),"play-light-overview");
   a.tab=6;a.render();Shots.idle(350);New37.shot(a.getWindow().getDecorView(),"play-light-maps");
   a.tab=2;a.render();Shots.idle(350);New37.shot(a.getWindow().getDecorView(),"play-light-home");
   a.tab=3;a.render();Shots.idle(350);New37.shot(a.getWindow().getDecorView(),"play-light-safety");
   a.finish();
  }finally{Repo.airforce=null;Repo.busy.set(false);}
 }
}
