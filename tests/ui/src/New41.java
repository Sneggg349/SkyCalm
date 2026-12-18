package ua.skycalm.app;
import android.content.*;import org.junit.*;import static org.junit.Assert.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=34,qualifiers="w411dp-h891dp-420dpi") @GraphicsMode(GraphicsMode.Mode.NATIVE) @LooperMode(LooperMode.Mode.PAUSED)
public class New41{
 static Context c(){return RuntimeEnvironment.getApplication();}
 @Test public void smoothTransitionWeights(){
  SkyScene.state(SkyScene.CALM);
  Shots.idle(1000);
  SkyScene.state(SkyScene.UNKNOWN);
  Shots.idle(250);
  SkyScene.state(SkyScene.ALERT);
  Shots.idle(100);
  float u=SkyScene.part(SkyScene.UNKNOWN),calm=SkyScene.part(SkyScene.CALM),a=SkyScene.part(SkyScene.ALERT);
  assertTrue("weights in range",u>=0&&u<=1&&calm>=0&&calm<=1&&a>=0&&a<=1);
  assertEquals("weights sum to 1",1f,u+calm+a,0.02f);
  Shots.idle(1100);
  assertEquals(1f,SkyScene.part(SkyScene.ALERT),0.01f);
  assertEquals(0f,SkyScene.part(SkyScene.CALM),0.01f);
  assertEquals(0f,SkyScene.part(SkyScene.UNKNOWN),0.01f);
 }
}
