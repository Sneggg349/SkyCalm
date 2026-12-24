package ua.skycalm.app;
import android.content.*;import java.util.*;import org.junit.*;import static org.junit.Assert.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;
/** 6.4: arrows point where the post says, routes are never made up, different threats stay apart. */
@RunWith(RobolectricTestRunner.class) @Config(sdk=34,qualifiers="w411dp-h891dp-420dpi") @GraphicsMode(GraphicsMode.Mode.NATIVE) @LooperMode(LooperMode.Mode.PAUSED)
public class New64{
 static Context c(){return RuntimeEnvironment.getApplication();}
 static final long NOW=System.currentTimeMillis();
 static Engine.Post post(String ch,String t){return new Engine.Post(ch,"1",t,NOW-60_000L);}
 static List<Vectors.Item> read(String t){return Vectors.parse(Collections.singletonList(post("m",t)),NOW,Vectors.MAX_AGE_MS);}
 static void head(String t,int deg){List<Vectors.Item> l=read(t);assertEquals(t,1,l.size());assertEquals(t,deg,l.get(0).bearing);assertFalse(t+" / "+l.get(0).to,l.get(0).to.toLowerCase(Locale.ROOT).matches(".*(північн|південн|схід|захід|север|юго|запад).*"));}
 @Before public void map()throws Exception{AlertMap.load(c(),null);long d=System.currentTimeMillis()+5000;while(AlertMap.shapes()==null&&System.currentTimeMillis()<d)Thread.sleep(20);assertNotNull(AlertMap.shapes());}
 @Test public void courseIsWhereItGoes(){
  head("БпЛА курсом на північний схід",45);head("БпЛА курсом на северо-восток",45);head("Шахеды летят на юго-запад",225);head("БпЛА рухаються у напрямку північного сходу",45);
  head("БпЛА у північно-східному напрямку",45);head("Ракета курсом на південь",180);head("БпЛА в сторону запада",270);head("БпЛА змінив курс на захід",270);head("Шахед летить на схід",90);
  head("БпЛА з півночі курсом на південний захід",225);
 }
 @Test public void originIsReversed(){
  head("Ракета з півдня на Одесу",0);head("БпЛА зі сходу курсом на Київ",270);head("Ракета з південного сходу курсом на Київ",315);head("БпЛА с северо-востока курсом на Киев",225);
  head("БпЛА з північного напрямку на Чернігів",180);head("Загроза балістики з півдня",0);
 }
 @Test public void placeIsNotCourse(){
  assertTrue(read("БпЛА на півночі Чернігівщини").isEmpty());assertTrue(read("БпЛА на північ від Києва").isEmpty());
  List<Vectors.Item> l=read("БпЛА курсом на північ Чернігівщини");for(Vectors.Item i:l)assertEquals(-1,i.bearing);
  assertTrue("two opposite courses say nothing",read("Частина БпЛА летить на північ, частина на південь").isEmpty());
 }
 @Test public void sentencesStayApart(){
  List<Vectors.Item> l=read("БпЛА курсом на Київ.\nРакета з півдня курсом на Одесу");assertEquals(2,l.size());
  assertEquals("drone",l.get(0).target);assertEquals("Київ",l.get(0).to);assertEquals(-1,l.get(0).bearing);
  assertEquals("missile",l.get(1).target);assertEquals("Одесу",l.get(1).to);assertEquals(0,l.get(1).bearing);
 }
 static MapVectors.Mark mark(String t){List<MapVectors.Mark> m=MapVectors.resolve(read(t));assertEquals(t,1,m.size());return m.get(0);}
 @Test public void routesNeedWords(){
  assertFalse("a list is not a route",mark("2 БпЛА курсом на Київ, 3 на Харків").hasOrigin);
  assertFalse(mark("БпЛА курсом на Полтаву, також Суми та Харків").hasOrigin);
  MapVectors.Mark k=mark("БпЛА через Чернігівщину курсом на Київ");assertTrue(k.hasOrigin);assertEquals(51.49,k.fromLat,.01);assertEquals(50.45,k.toLat,.01);
  k=mark("БпЛА на Сумщині курсом на Полтаву");assertTrue(k.hasOrigin);assertEquals(50.91,k.fromLat,.01);
  k=mark("Сумщина: БпЛА курсом на Полтаву");assertTrue(k.hasOrigin);assertEquals(50.91,k.fromLat,.01);
  k=mark("БпЛА курсом на Київ з Чернігівщини");assertTrue(k.hasOrigin);assertEquals(51.49,k.fromLat,.01);
 }
 @Test public void courseLeavesThePlace(){
  MapVectors.Mark k=mark("БпЛА на Сумщині курсом на південний захід");assertTrue(k.hasOrigin);assertEquals(50.91,k.fromLat,.01);
  assertTrue(k.toLat<k.fromLat);assertTrue(k.toLon<k.fromLon);assertEquals(225,k.course);
  k=mark("Ракета з півдня курсом на Одесу");assertTrue(k.fromLat<k.toLat);assertEquals(46.48,k.toLat,.01);assertEquals(-1,k.course);
  assertTrue("no place inside another word",MapVectors.resolve(read("БпЛА курсом на південь, підсумок згодом")).isEmpty());
 }
 static int groups(String a,String b){return GeminiVectors.groupSmart(Arrays.asList(post("a",a),post("b",b))).size();}
 @Test public void differentThreatsStayApart(){
  assertEquals(2,groups("БпЛА курсом на Оболонь","БпЛА курсом на Троєщину"));assertEquals(2,groups("Київ, БпЛА курсом на Оболонь","Київ, БпЛА курсом на Теремки"));
  assertEquals(2,groups("Ракета курсом на Харків","Ракета курсом на Полтаву"));assertEquals(2,groups("Харків, чути сильні вибухи","Полтава, чути сильні вибухи"));
  assertEquals(2,groups("Загроза БпЛА для Києва","Відбій загрози БпЛА для Києва"));assertEquals(2,groups("БпЛА над містом курсом на північ","БпЛА над містом курсом на південь"));
  assertEquals("same event in other words",1,groups("БпЛА курсом на Київ","Шахед прямує на Київ"));assertEquals(1,groups("Дрон курсом на Оболонь","БпЛА летить на Оболонь"));
 }
 static List<Vectors.Item> ai(String text,String json){return GeminiVectors.parseAndVerify("["+json+"]",Collections.singletonList(post("m",text)),NOW);}
 @Test public void modelCannotInvent(){
  String t="БпЛА на Сумщині курсом на південь";
  List<Vectors.Item> l=ai(t,"{\"target\":\"drone\",\"to\":\"\",\"bearing\":0,\"quote\":\""+t+"\"}");assertEquals(1,l.size());assertEquals("the quote wins over the model",180,l.get(0).bearing);
  l=ai("БпЛА курсом на Київ","{\"target\":\"drone\",\"to\":\"Київ\",\"bearing\":90,\"quote\":\"БпЛА курсом на Київ\"}");assertEquals("unsupported heading dropped",-1,l.get(0).bearing);
  assertTrue("unnamed destination dropped",ai("БпЛА над Сумами","{\"target\":\"drone\",\"to\":\"Київ\",\"bearing\":240,\"quote\":\"БпЛА над Сумами\"}").isEmpty());
 }
 @Test public void nearNeedsProof(){
  Repo.prefs(c()).edit().clear().putString("place","{\"ids\":[\"31\"],\"names\":[\"м. Київ\"]}").putString("kyivDistrict","sviatoshyn").apply();Repo.reset(c());
  Vectors.Item far=new Vectors.Item("drone","","Троєщина","m","БпЛА курсом на Троєщину",NOW,-1,true),mine=new Vectors.Item("drone","","Борщагівка","m","БпЛА курсом на Борщагівку",NOW,-1,true);
  List<Vectors.Item> l=GeminiVectors.verifyNear(c(),Arrays.asList(far,mine));assertFalse(l.get(0).near);assertTrue(l.get(1).near);
 }
 /** Android 16 with target 36 always draws edge to edge: the page must step back from the bars and the keyboard. */
 @Test public void clearOfSystemBars()throws Exception{
  MainActivity a=new New37().start(null,"night","uk");New37.state(0,"",0,0,"");a.render();Shots.idle(400);
  android.view.View f=(android.view.View)a.root.getParent();
  android.view.WindowInsets w=new android.view.WindowInsets.Builder().setInsets(android.view.WindowInsets.Type.statusBars(),android.graphics.Insets.of(0,90,0,0)).setInsets(android.view.WindowInsets.Type.navigationBars(),android.graphics.Insets.of(0,0,0,60)).build();
  f.dispatchApplyWindowInsets(w);assertEquals(90,f.getPaddingTop());assertEquals(60,f.getPaddingBottom());
  f.dispatchApplyWindowInsets(w);assertEquals("padding does not add up",90,f.getPaddingTop());
  android.view.View d=a.getWindow().getDecorView();d.measure(android.view.View.MeasureSpec.makeMeasureSpec(d.getWidth(),1<<30),android.view.View.MeasureSpec.makeMeasureSpec(d.getHeight(),1<<30));d.layout(0,0,d.getWidth(),d.getHeight());Shots.idle(300);
  assertEquals(90,a.root.getTop());New37.shot(d,"e-edge");Repo.busy.set(false);a.finish();
 }
}
