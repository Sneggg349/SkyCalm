package ua.skycalm.app;
import org.junit.*;import static org.junit.Assert.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=34)
public class New51{
 @Test public void normalizeRepo(){
  assertEquals("owner/skycalm",Updater.normalizeRepo("owner/skycalm"));
  assertEquals("owner/skycalm",Updater.normalizeRepo("https://github.com/owner/skycalm/"));
  assertEquals("owner/skycalm",Updater.normalizeRepo("https://github.com/owner/skycalm.git"));
  assertEquals("owner/skycalm",Updater.normalizeRepo("github.com/owner/skycalm"));
  assertEquals("",Updater.normalizeRepo("not-a-repo"));
  assertEquals("",Updater.normalizeRepo(""));
 }
 @Test public void compareVersions(){
  assertTrue(Updater.compareVersions("4.10","4.9")>0);
  assertTrue(Updater.compareVersions("5.1.1","5.1")>0);
  assertTrue(Updater.compareVersions("v5.2","5.1")>0);
  assertEquals(0,Updater.compareVersions("v5.1","5.1"));
  assertTrue(Updater.compareVersions("5.0","5.1")<0);
 }
 @Test public void parseRelease()throws Exception{
  String json="{\"tag_name\":\"v5.2\",\"assets\":["
   +"{\"name\":\"notes.txt\",\"browser_download_url\":\"https://github.com/o/r/releases/download/v5.2/notes.txt\",\"size\":100},"
   +"{\"name\":\"SkyCalm-5.2.apk\",\"browser_download_url\":\"https://github.com/o/r/releases/download/v5.2/SkyCalm-5.2.apk\",\"size\":5000000}"
   +"]}";
  Updater.Release r=Updater.parseRelease(json);
  assertNotNull(r);
  assertEquals("5.2",r.version);
  assertEquals("SkyCalm-5.2.apk",r.name);
  assertEquals("https://github.com/o/r/releases/download/v5.2/SkyCalm-5.2.apk",r.apkUrl);
  assertNull(Updater.parseRelease("{\"tag_name\":\"v5.2\",\"assets\":[]}"));
 }
}
