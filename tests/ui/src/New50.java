package ua.skycalm.app;
import android.content.*;import android.graphics.*;import java.io.*;import java.util.*;import org.junit.*;import static org.junit.Assert.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=34,qualifiers="w411dp-h891dp-420dpi") @GraphicsMode(GraphicsMode.Mode.NATIVE) @LooperMode(LooperMode.Mode.PAUSED)
public class New50{
 static Context c(){return RuntimeEnvironment.getApplication();}
 @Test public void resolvesAndRendersMapMarkers()throws Exception{
  long now=System.currentTimeMillis();
  List<Vectors.Item> items=Arrays.asList(
   new Vectors.Item("drone","","Київ","kpszsu","БпЛА через Чернігівщину в бік Києва",now-60_000L,225,true),
   new Vectors.Item("missile","","Одеса","monitor","Ракета з півдня на Одесу",now-40_000L,0,false),
   new Vectors.Item("ballistic","","Харків","kpszsu","Балістика зі сходу на Харків",now-20_000L,270,false)
  );
  List<MapVectors.Mark> marks=MapVectors.resolve(items);
  assertEquals(3,marks.size());
  assertTrue(marks.get(0).hasOrigin);
  assertTrue("origin from Chernihiv is north of Kyiv",marks.get(0).fromLat>marks.get(0).toLat);
  assertTrue("origin from south is south of Odesa",marks.get(1).fromLat<marks.get(1).toLat);
  assertTrue("origin from east is east of Kharkiv",marks.get(2).fromLon>marks.get(2).toLon);

  // Render AlertMap with live marks on the real Ukraine outline.
  AlertMap.load(c(),null);
  long deadline=System.currentTimeMillis()+5000;
  while(AlertMap.shapes()==null&&System.currentTimeMillis()<deadline)Thread.sleep(20);
  assertNotNull(AlertMap.shapes());
  Glass.applyKey("night");
  Set<String> alerts=new HashSet<>(Arrays.asList("31","14","25","22","18"));
  AlertMap map=new AlertMap(c(),alerts,Arrays.asList("31"),true).marks(marks);
  int W=960,H=620;
  map.measure(android.view.View.MeasureSpec.makeMeasureSpec(W,android.view.View.MeasureSpec.EXACTLY),android.view.View.MeasureSpec.makeMeasureSpec(H,android.view.View.MeasureSpec.EXACTLY));
  map.layout(0,0,W,H);
  Bitmap bmp=Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888);
  Canvas canvas=new Canvas(bmp);
  canvas.drawColor(Glass.SURFACE);
  map.draw(canvas);
  try(FileOutputStream out=new FileOutputStream(Shots.out+"/p-map-vectors.png")){
   bmp.compress(Bitmap.CompressFormat.PNG,100,out);
  }
 }
}
