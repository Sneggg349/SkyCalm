package ua.skycalm.app;
import android.content.*;import java.util.*;import org.junit.*;import static org.junit.Assert.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=34,qualifiers="w411dp-h891dp-420dpi") @GraphicsMode(GraphicsMode.Mode.NATIVE) @LooperMode(LooperMode.Mode.PAUSED)
public class New45{
 static Context c(){return RuntimeEnvironment.getApplication();}
 @Before public void setup(){Repo.prefs(c()).edit().clear().apply();}
 @Test public void settingsOffByDefault(){
  assertFalse(GeminiVectors.on(c()));
  assertFalse(GeminiVectors.enabled(c()));
  GeminiVectors.save(c(),true,"");
  assertFalse("enabled requires non-empty key",GeminiVectors.enabled(c()));
  GeminiVectors.save(c(),true,"test-key-123");
  assertTrue(GeminiVectors.enabled(c()));
  assertEquals("test-key-123",GeminiVectors.key(c()));
  GeminiVectors.save(c(),false,"test-key-123");
  assertFalse(GeminiVectors.enabled(c()));
 }
 @Test public void verifiesQuotesAndRejectsHallucinations(){
  long now=System.currentTimeMillis();
  List<Engine.Post> posts=Arrays.asList(
   new Engine.Post("kpszsu","1","Група ударних БпЛА рухається через Чернігівщину в бік Києва",now-60_000L)
  );
  String raw="```json\n[\n"
   +"{\"target\":\"drone\",\"to\":\"Київ\",\"bearing\":225,\"source\":\"kpszsu\",\"quote\":\"ударних БпЛА рухається через Чернігівщину в бік Києва\"},\n"
   +"{\"target\":\"missile\",\"to\":\"Львів\",\"bearing\":999,\"source\":\"kpszsu\",\"quote\":\"ракета летить на Львів\"}\n"
   +"]\n```";
  List<Vectors.Item> out=GeminiVectors.parseAndVerify(raw,posts,now);
  assertEquals("hallucinated quote must be rejected",1,out.size());
  assertEquals("drone",out.get(0).target);
  assertEquals("Київ",out.get(0).to);
  assertEquals(225,out.get(0).bearing);
  assertEquals("kpszsu",out.get(0).source);
 }
 @Test public void clampsInvalidBearing(){
  long now=System.currentTimeMillis();
  List<Engine.Post> posts=Arrays.asList(new Engine.Post("m","1","КАБ летить на Харків",now-10_000L));
  String raw="[{\"target\":\"kab\",\"to\":\"Харків\",\"bearing\":420,\"source\":\"m\",\"quote\":\"КАБ летить на Харків\"}]";
  List<Vectors.Item> out=GeminiVectors.parseAndVerify(raw,posts,now);
  assertEquals(1,out.size());
  assertEquals(-1,out.get(0).bearing);
 }
}
