package ua.skycalm.app;
import android.content.*;import android.graphics.*;import org.junit.*;import static org.junit.Assert.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=34,qualifiers="w411dp-h891dp-420dpi") @GraphicsMode(GraphicsMode.Mode.NATIVE) @LooperMode(LooperMode.Mode.PAUSED)
public class New40{
 static Context c(){return RuntimeEnvironment.getApplication();}
 @Before public void setup(){
  Repo.prefs(c()).edit().putString("language","uk").putString("place","{\"ids\":[\"31\"],\"names\":[\"м. Київ\"]}").remove("bannerBlocked").remove("bannerSlow").apply();
  Repo.reset(c());Repo.busy.set(true);
 }
 @After public void free(){Repo.busy.set(false);}
 @Test public void voiceBanner()throws Exception{
  Repo.prefs(c()).edit().putBoolean("voiceOn",false).apply();
  MainActivity a=new New37().start(null,"night","uk");New37.state(0,"",0,0,"");a.render();Shots.idle(200);
  assertTrue("voice off shows standard blocked banner",New37.has(a.body,L.s(a,R.string.feat_banner_blocked)));
  assertFalse(New37.has(a.body,L.s(a,R.string.feat_banner_blocked_voice)));
  Repo.prefs(c()).edit().putBoolean("voiceOn",true).apply();
  a.render();Shots.idle(200);
  assertTrue("voice on shows voice-aware blocked banner",New37.has(a.body,L.s(a,R.string.feat_banner_blocked_voice)));
  assertFalse(New37.has(a.body,L.s(a,R.string.feat_banner_blocked)));
  a.finish();
 }
 @Test public void croppedSkyFraming(){
  SkyScene s=new SkyScene(c(),"31",null,0,false,java.time.LocalDateTime.parse("2026-12-18T23:17").atZone(Weather.KYIV));
  s.crop(160,120).still(SkyScene.CALM);
  assertEquals(160f,s.cropFrom,0f);
  assertEquals(120f,s.cropWidth,0f);
  Bitmap b=Bitmap.createBitmap(120,160,Bitmap.Config.ARGB_8888);
  s.measure(android.view.View.MeasureSpec.makeMeasureSpec(280,android.view.View.MeasureSpec.EXACTLY),android.view.View.MeasureSpec.makeMeasureSpec(160,android.view.View.MeasureSpec.EXACTLY));
  s.layout(0,0,280,160);
  Canvas g=new Canvas(b);g.translate(-160,0);s.draw(g);
  assertNotNull(Widgets.sky(c(),SkyScene.CALM,120,160,2,true));
 }
}
