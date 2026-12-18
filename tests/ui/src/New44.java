package ua.skycalm.app;
import android.content.*;import java.util.*;import org.junit.*;import static org.junit.Assert.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=34,qualifiers="w411dp-h891dp-420dpi") @GraphicsMode(GraphicsMode.Mode.NATIVE) @LooperMode(LooperMode.Mode.PAUSED)
public class New44{
 static Context c(){return RuntimeEnvironment.getApplication();}
 @Test public void parseVectors(){
  long now=System.currentTimeMillis();
  List<Engine.Post> posts=Arrays.asList(
   new Engine.Post("kpszsu","1","БпЛА зі сходу курсом на Київ!",now-60_000L),
   new Engine.Post("kpszsu","2","Відбій загрози БпЛА курсом на Київ",now-30_000L),
   new Engine.Post("monitor","3","Старий шахед курсом на Бровари",now-20*60_000L),
   new Engine.Post("monitor","4","Ракета в напрямку Вишгород",now-120_000L),
   new Engine.Post("kpszsu","5","БпЛА зі сходу курсом на Київ",now-10_000L)
  );
  List<Vectors.Item> items=Vectors.parse(posts,now,Vectors.MAX_AGE_MS);
  assertEquals("deduplicated and filtered",2,items.size());
  assertEquals("drone",items.get(0).target);
  assertEquals("Київ",items.get(0).to);
  assertEquals(270,items.get(0).bearing);
  assertEquals("missile",items.get(1).target);
  assertEquals("Вишгород",items.get(1).to);
  assertEquals(-1,items.get(1).bearing);
 }
 @Test public void rendersCard()throws Exception{
  long now=System.currentTimeMillis();
  Repo.Source af=new Repo.Source("kpszsu");
  af.checked=now;af.lastPost=now-60_000L;af.posts=Arrays.asList(new Engine.Post("kpszsu","1","БпЛА зі сходу курсом на Київ",now-60_000L));
  Repo.airforce=af;
  Repo.prefs(c()).edit().putString("language","uk").putString("place","{\"ids\":[\"31\"],\"names\":[\"м. Київ\"]}").apply();
  Repo.busy.set(true);
  try{
   MainActivity a=new New37().start(null,"night","uk");New37.state(1,"",now,0,"");a.render();Shots.idle(400);
   assertTrue("overview shows unofficial vectors title",New37.has(a.body,L.s(a,R.string.feat_vec_title)));
   assertTrue("overview shows parsed destination",New37.has(a.body,"Київ"));
   New37.shot(a.getWindow().getDecorView(),"p-vectors-overview");
   a.finish();
  }finally{Repo.airforce=null;Repo.busy.set(false);}
 }
}
