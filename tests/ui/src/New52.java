package ua.skycalm.app;
import android.content.*;import java.util.*;import org.junit.*;import static org.junit.Assert.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=34) @GraphicsMode(GraphicsMode.Mode.NATIVE) @LooperMode(LooperMode.Mode.PAUSED)
public class New52{
 static Context c(){return RuntimeEnvironment.getApplication();}
 @Test public void resolvesAnyBundledRegion()throws Exception{
  AlertMap.load(c(),null);
  long deadline=System.currentTimeMillis()+5000;
  while(AlertMap.shapes()==null&&System.currentTimeMillis()<deadline)Thread.sleep(20);
  assertNotNull(AlertMap.shapes());
  // "Дрогобич" is not in the hardcoded PLACES list, must resolve from bundled regions.bin!
  List<Vectors.Item> items=Collections.singletonList(
   new Vectors.Item("drone","","Дрогобич","kpszsu","БпЛА курсом на Дрогобич",System.currentTimeMillis(),270,false)
  );
  List<MapVectors.Mark> marks=MapVectors.resolve(items);
  assertEquals("resolves bundled town/raion outside hardcoded list",1,marks.size());
  assertTrue("Lviv oblast area is west of longitude 25",marks.get(0).toLon<25.0);
 }
 @Test public void defaultUpdaterRepo(){
  Repo.prefs(c()).edit().remove("updateRepo").apply();
  assertEquals("Sneggg349/SkyCalm",Updater.repo(c()));
 }
}
