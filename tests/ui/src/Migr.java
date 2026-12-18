package ua.skycalm.app;
import android.content.*;import org.junit.*;import static org.junit.Assert.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=34) @LooperMode(LooperMode.Mode.PAUSED)
public class Migr{
 static final String LVIV="{\"ids\":[\"27\",\"90\",\"845\"],\"names\":[\"Львівська область\",\"а\",\"б\"]}";
 Context c=RuntimeEnvironment.getApplication();
 void old(String g,String place){SharedPreferences.Editor e=Repo.prefs(c).edit().putString("powerGroup",g).putString("powerBody","{\"7.1\":{}}");if(place!=null)e.putString("place",place);e.commit();}
 @Test public void kyiv(){old("7.1",null);assertEquals("kyiv",PowerInfo.feed(c).id);assertEquals("7.1",PowerInfo.group(c));assertFalse(PowerInfo.body(c).isEmpty());}
 @Test public void hidden(){old("-",null);assertEquals("-",PowerInfo.choice(c));assertNull(PowerInfo.group(c));}
 @Test public void elsewhere(){old("7.1",LVIV);assertEquals("kyiv",PowerInfo.feed(c).id);assertEquals("7.1",PowerInfo.group(c));}
 @Test public void fresh(){Repo.prefs(c).edit().putString("place",LVIV).commit();assertEquals("lvivska-oblast",PowerInfo.feed(c).id);assertEquals("",PowerInfo.choice(c));assertEquals("",PowerInfo.body(c));}
 @Test public void none(){Repo.prefs(c).edit().putString("place",LVIV.replace("27","28")).commit();assertNull(PowerInfo.feed(c));PowerInfo.schedule(c);PowerInfo.choose(c,"1");assertNull(PowerInfo.plan(c));}
}
