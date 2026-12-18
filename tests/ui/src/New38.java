package ua.skycalm.app;
import android.content.*;import android.os.*;import android.view.*;import org.junit.*;import static org.junit.Assert.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=34,qualifiers="w411dp-h891dp-420dpi") @GraphicsMode(GraphicsMode.Mode.NATIVE) @LooperMode(LooperMode.Mode.PAUSED)
public class New38{
 static Context c(){return RuntimeEnvironment.getApplication();}
 static void seen(int st,String causes){New37.state(st,causes,System.currentTimeMillis(),0,"");StatusNotifications.observe(c(),Repo.get(c()));Shots.idle(100);}
 static String said(){String x=Voice.last;Voice.last="";return x;}
 @Before public void place(){Repo.prefs(c()).edit().putString("language","uk").putString("place","{\"ids\":[\"31\"],\"names\":[\"м. Київ\"]}").apply();Repo.reset(c());Repo.busy.set(true);said();}
 @After public void free(){Repo.busy.set(false);}
 @Test public void voice()throws Exception{
  seen(0,"");seen(1,"");assertEquals("off by default","",said());seen(0,"");said();
  Repo.prefs(c()).edit().putBoolean("voiceOn",true).apply();seen(0,"");assertEquals("no change, no words","",said());
  seen(1,"");assertTrue(said().startsWith("Київ. Повітряна тривога"));seen(1,"");assertEquals("",said());seen(1,"ballistic");assertTrue(said().contains("Загроза балістики"));
  New37.state(1,"ballistic",0,6*3600000L,"HTTP 500");StatusNotifications.observe(c(),Repo.get(c()));Shots.idle(100);assertEquals("stale is not all-clear","",said());
  Voice.say(c(),Voice.EARLY);Shots.idle(100);seen(0,"");assertEquals("Київ. Відбій тривоги.",said());
  Repo.prefs(c()).edit().putBoolean("voiceClear",false).apply();seen(1,"ballistic");assertTrue(said().contains("балістики"));seen(0,"");assertEquals("",said());
  Shots.idle(60000);Repo.prefs(c()).edit().putString("language","en").apply();seen(1,"");assertTrue(said().contains("Air raid alert"));
  c().getSystemService(android.media.AudioManager.class).setMode(android.media.AudioManager.MODE_IN_CALL);seen(0,"");Repo.prefs(c()).edit().putBoolean("voiceClear",true).apply();seen(1,"");assertEquals("silent during a call","",said());
 }
 @Test public void screens()throws Exception{
  for(String th:new String[]{"night","light"}){MainActivity a=new New37().start(null,th,"uk");New37.state(0,"",0,0,"");a.render();Shots.idle(1200);New37.shot(a.getWindow().getDecorView(),"p-top-"+th);
   float before=a.lifted;a.scroll.scrollTo(0,a.dp(420));Shots.idle(100);assertEquals(0f,before,0f);assertEquals(1f,a.lifted,0f);assertTrue(New37.has(a.head,"Тривогу не оголошено"));New37.shot(a.getWindow().getDecorView(),"p-scrolled-"+th);
   a.render();Shots.idle(100);assertEquals("kept after rebuild",a.dp(420),a.scroll.getScrollY());assertEquals(1f,a.lifted,0f);a.scroll.scrollTo(0,0);assertEquals(0f,a.lifted,0f);
   a.voiceSettings();Shots.idle(12000);New37.shot(New37.top().getWindow().getDecorView(),"p-voice-"+th);New37.top().dismiss();a.finish();}
 }
 @Config(qualifiers="w360dp-h640dp-xhdpi") @Test public void big()throws Exception{
  RuntimeEnvironment.setFontScale(1.3f);MainActivity a=new New37().start(null,"night","ru");New37.state(0,"",0,0,"");a.render();Shots.idle(900);New37.shot(a.getWindow().getDecorView(),"p-big");a.scroll.scrollTo(0,a.dp(420));Shots.idle(100);New37.shot(a.getWindow().getDecorView(),"p-big2");a.tab=3;a.render();Shots.idle(900);a.scroll.scrollTo(0,a.dp(200));New37.shot(a.getWindow().getDecorView(),"p-big3");a.tab=6;a.render();Shots.idle(900);New37.shot(a.getWindow().getDecorView(),"p-big4");
 }
 @Test public void day()throws Exception{
  Glass.applyKey("light");int W=1080,H=745,n=0;android.graphics.Bitmap b=android.graphics.Bitmap.createBitmap(W*4,H,android.graphics.Bitmap.Config.ARGB_8888);android.graphics.Canvas k=new android.graphics.Canvas(b);
  Object[][] v={{"2026-06-20T13:00",0,"31"},{"2026-12-16T12:00",1,"18"},{"2026-12-16T16:05",0,"27"},{"2026-12-16T12:00",2,"9"}};
  for(Object[] x:v){SkyScene.state(0);Shots.idle(1500);SkyScene s=new SkyScene(c(),(String)x[2],null,(Integer)x[1],false,java.time.LocalDateTime.parse((String)x[0]).atZone(Weather.KYIV)).open(63);s.layout(0,0,W,H);k.save();k.translate(W*n++,0);s.draw(k);android.graphics.Paint p=new android.graphics.Paint(1);p.setColor(-1);p.setTextSize(63);p.setTypeface(Glass.medium(c()));k.drawText("\u041a\u0438\u0457\u0432",52,90,p);p.setTextSize(37);p.setColor(0xe6ffffff);k.drawText("+21\u00b0, clear",52,150,p);k.restore();
   int top=s.top();double l=(.2126*Math.pow(android.graphics.Color.red(top)/255.0,2.2)+.7152*Math.pow(android.graphics.Color.green(top)/255.0,2.2)+.0722*Math.pow(android.graphics.Color.blue(top)/255.0,2.2))*Math.pow(.82,2.2);System.out.println(x[0]+" contrast "+1.05/(l+.05));}
  try(java.io.FileOutputStream o=new java.io.FileOutputStream(Shots.out+"/day.png")){android.graphics.Bitmap.createScaledBitmap(b,W*2,H/2,true).compress(android.graphics.Bitmap.CompressFormat.PNG,100,o);}Glass.applyKey("night");
 }
}
