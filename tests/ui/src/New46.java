package ua.skycalm.app;
import android.content.*;import java.util.*;import org.junit.*;import static org.junit.Assert.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=34,qualifiers="w411dp-h891dp-420dpi") @GraphicsMode(GraphicsMode.Mode.NATIVE) @LooperMode(LooperMode.Mode.PAUSED)
public class New46{
 static Context c(){return RuntimeEnvironment.getApplication();}
 @Test public void parsesNearFlag(){
  long now=System.currentTimeMillis();
  List<Engine.Post> posts=Arrays.asList(new Engine.Post("kpszsu","1","БпЛА прямує на правий берег Києва",now-30_000L));
  String raw="[{\"target\":\"drone\",\"to\":\"Київ\",\"bearing\":270,\"near\":true,\"source\":\"kpszsu\",\"quote\":\"правий берег Києва\"}]";
  List<Vectors.Item> out=GeminiVectors.parseAndVerify(raw,posts,now);
  assertEquals(1,out.size());
  assertTrue("near flag preserved",out.get(0).near);
 }
 @Test public void verifiesUtilityDigestAndRejectsHallucinations(){
  long now=System.currentTimeMillis();
  List<Engine.Post> posts=Arrays.asList(
   new Engine.Post("Ukrenergo","1","Завтра з 08:00 до 20:00 діятимуть дві черги відключень у Києві",now-60_000L)
  );
  String raw="[\n"
   +"{\"topic\":\"power\",\"summary\":\"Завтра з 08:00 до 20:00 діятимуть дві черги.\",\"quote\":\"08:00 до 20:00 діятимуть дві черги\"},\n"
   +"{\"topic\":\"water\",\"summary\":\"Воду вимкнуть в усьому місті.\",\"quote\":\"води не буде три дні\"}\n"
   +"]";
  List<GeminiVectors.UtilityNote> notes=GeminiVectors.parseUtilityAndVerify(raw,posts,now);
  assertEquals("hallucinated utility quote rejected",1,notes.size());
  assertEquals("power",notes.get(0).topic);
  assertEquals("Ukrenergo",notes.get(0).source);
 }
 @Test public void smartGroupsParaphrasedDuplicates(){
  long now=System.currentTimeMillis();
  List<Engine.Post> posts=Arrays.asList(
   new Engine.Post("chanA","1","БпЛА курсом на Київ",now-60_000L),
   new Engine.Post("chanB","2","Шахед прямує на Київ",now-90_000L),
   new Engine.Post("chanC","3","Аварійні відключення світла у Львові",now-100_000L),
   new Engine.Post("chanD","4","БпЛА курсом на Київ",now-30*60_000L)
  );
  List<List<Engine.Post>> groups=GeminiVectors.groupSmart(posts);
  assertEquals("two paraphrased Kyiv drone posts merge, unrelated and old stay separate",3,groups.size());
  assertEquals(2,groups.get(0).size());
 }
}
