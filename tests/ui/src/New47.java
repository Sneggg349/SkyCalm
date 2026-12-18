package ua.skycalm.app;
import android.content.*;import org.junit.*;import static org.junit.Assert.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=34,qualifiers="w411dp-h891dp-420dpi") @GraphicsMode(GraphicsMode.Mode.NATIVE) @LooperMode(LooperMode.Mode.PAUSED)
public class New47{
 static Context c(){return RuntimeEnvironment.getApplication();}
 @Before public void setup(){Repo.prefs(c()).edit().clear().apply();}
 @Test public void statusSavedAndClearedOnKeyChange(){
  GeminiVectors.save(c(),true,"key-1");
  GeminiVectors.recordOk(c());
  assertEquals("ok",GeminiVectors.lastStatus(c()));
  assertEquals(200,GeminiVectors.lastHttp(c()));
  assertTrue(GeminiVectors.lastOkAt(c())>0);
  GeminiVectors.recordErr(c(),403,"HTTP 403");
  assertEquals("error",GeminiVectors.lastStatus(c()));
  assertEquals("HTTP 403",GeminiVectors.lastErr(c()));
  GeminiVectors.save(c(),true,"key-2");
  assertEquals("changing key clears stale status","",GeminiVectors.lastStatus(c()));
 }
 @Test public void emptyKeyRejectedImmediately(){
  boolean[] called={false},ok={true};String[] err={""};
  GeminiVectors.testKey(c(),"   ",(res,http,e)->{called[0]=true;ok[0]=res;err[0]=e;});
  assertTrue(called[0]);
  assertFalse(ok[0]);
  assertEquals("empty",err[0]);
 }
}
