package ua.skycalm.app;
import android.content.*;import java.util.*;import org.junit.*;import static org.junit.Assert.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=34,qualifiers="w360dp-h740dp-xhdpi") @LooperMode(LooperMode.Mode.PAUSED)
public class New61 {
 static Context c(){return RuntimeEnvironment.getApplication();}
 @Test public void perPlaceExtraChannels(){
  Repo.prefs(c()).edit().clear().putString("place","{\"ids\":[\"31\"],\"names\":[\"м. Київ\"],\"name\":\"м. Київ\",\"stateId\":\"31\",\"stateName\":\"м. Київ\",\"key\":\"31\"}").apply();
  Repo.reset(c());
  int baseLen=Repo.baseChannels(c()).length;
  assertFalse(Repo.hasCustomChannels(c()));
  Repo.addExtraChannel(c(),"my_local_radar");
  assertTrue(Repo.isExtraChannel(c(),"my_local_radar"));
  assertTrue(Repo.hasCustomChannels(c()));
  assertEquals(baseLen+1,Repo.channels(c()).length);
  // Duplicate rejected
  try{Repo.addExtraChannel(c(),"MY_LOCAL_RADAR");fail("duplicate must throw");}catch(IllegalArgumentException expected){}
  // Changing place isolates extra channels per place!
  Repo.prefs(c()).edit().putString("place","{\"ids\":[\"14\"],\"names\":[\"Одеська область\"],\"name\":\"Одеська область\",\"stateId\":\"14\",\"stateName\":\"Одеська область\",\"key\":\"14\"}").apply();
  Repo.reset(c());
  assertFalse(Repo.isExtraChannel(c(),"my_local_radar"));
  // Switch back to Kyiv -> still there!
  Repo.prefs(c()).edit().putString("place","{\"ids\":[\"31\"],\"names\":[\"м. Київ\"],\"name\":\"м. Київ\",\"stateId\":\"31\",\"stateName\":\"м. Київ\",\"key\":\"31\"}").apply();
  Repo.reset(c());
  assertTrue(Repo.isExtraChannel(c(),"my_local_radar"));
  // Remove & reset
  Repo.removeExtraChannel(c(),"my_local_radar");
  assertFalse(Repo.hasCustomChannels(c()));
  Repo.addExtraChannel(c(),"test_chan_two");
  Repo.resetChannels(c());
  assertFalse(Repo.hasCustomChannels(c()));
  assertEquals(baseLen,Repo.channels(c()).length);
 }
}
