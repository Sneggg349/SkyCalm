package ua.skycalm.app;
import android.view.*;import android.widget.*;import org.junit.*;import static org.junit.Assert.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;import java.util.*;
/** The alert map is explored inside the app: pinch, drag, double tap, buttons, full screen, state of a tapped territory. */
@RunWith(RobolectricTestRunner.class) @Config(sdk=34,qualifiers="w411dp-h891dp-420dpi") @GraphicsMode(GraphicsMode.Mode.NATIVE) @LooperMode(LooperMode.Mode.PAUSED)
public class New68{
 static final String KYIV="{\"ids\":[\"31\"],\"names\":[\"м. Київ\"]}";
 long t=android.os.SystemClock.uptimeMillis();
 @After public void free(){Repo.busy.set(false);Repo.overview=new Repo.Overview();}
 static AlertMap map(View v){return (AlertMap)v.findViewWithTag("map");}
 static void data(String... ids){Repo.Overview o=new Repo.Overview();o.ids=new HashSet<>(Arrays.asList(ids));o.checked=System.currentTimeMillis();Repo.overview=o;}
 MainActivity open()throws Exception{
  boolean[] ready={false};AlertMap.load(New66.c(),()->ready[0]=true);long end=System.currentTimeMillis()+15000;while(AlertMap.shapes()==null&&System.currentTimeMillis()<end){Thread.sleep(50);Shots.idle(20);}assertNotNull(AlertMap.shapes());
  MainActivity a=new New66().start(KYIV);New66.state(0,"","","");data("16","9","351","37","39");a.render();Shots.idle(1200);return a;}
 void send(View v,int action,float... p){t+=16;MotionEvent.PointerProperties[] pp=new MotionEvent.PointerProperties[p.length/2];MotionEvent.PointerCoords[] pc=new MotionEvent.PointerCoords[p.length/2];
  for(int i=0;i<pp.length;i++){pp[i]=new MotionEvent.PointerProperties();pp[i].id=i;pp[i].toolType=MotionEvent.TOOL_TYPE_FINGER;pc[i]=new MotionEvent.PointerCoords();pc[i].x=p[2*i];pc[i].y=p[2*i+1];pc[i].pressure=1;pc[i].size=1;}
  MotionEvent e=MotionEvent.obtain(t,t,action,pp.length,pp,pc,0,0,1,1,0,0,InputDevice.SOURCE_TOUCHSCREEN,0);v.dispatchTouchEvent(e);e.recycle();}
 void pinch(View v,float x,float y,float from,float to){
  send(v,MotionEvent.ACTION_DOWN,x-from,y);send(v,MotionEvent.ACTION_POINTER_DOWN|1<<8,x-from,y,x+from,y);
  for(int i=1;i<=10;i++){float s=from+(to-from)*i/10;send(v,MotionEvent.ACTION_MOVE,x-s,y,x+s,y);}
  send(v,MotionEvent.ACTION_POINTER_UP|1<<8,x-to,y,x+to,y);send(v,MotionEvent.ACTION_UP,x-to,y);}
 void tap(View v,float x,float y){t+=1000;send(v,MotionEvent.ACTION_DOWN,x,y);send(v,MotionEvent.ACTION_UP,x,y);Shots.idle(50);}
 static float[] at(AlertMap m,double lat,double lon){float b=Math.min(m.getWidth()/AlertMap.W,m.getHeight()/AlertMap.H);return new float[]{m.getWidth()/2f+((float)((lon-22)*AlertMap.K)-AlertMap.W/2)*b,m.getHeight()/2f+((float)(52.5-lat)-AlertMap.H/2)*b};}
 @Test public void gestures()throws Exception{
  MainActivity a=open();AlertMap m=map(a.body);assertEquals(1f,a.cam.z,0);Shots.shot(a.body,"m-inline",a.body.getHeight());
  float[] k=at(m,50.45,30.52);pinch(m,k[0],k[1],60,240);assertEquals("pinch follows the fingers",4f,a.cam.z,.15f);
  // the point under the fingers stays there
  assertEquals((30.52-22)*AlertMap.K,a.cam.x+(k[0]-m.getWidth()/2f)/(Math.min(m.getWidth()/AlertMap.W,m.getHeight()/AlertMap.H)*a.cam.z),.05);
  float x=a.cam.x;send(m,MotionEvent.ACTION_DOWN,500,300);for(int i=1;i<=5;i++)send(m,MotionEvent.ACTION_MOVE,500-i*30,300);assertTrue("drag moves",a.cam.x>x+.2f);
  assertTrue(AlertMap.held());View body=a.body;a.render();assertSame("a refresh waits for the finger",body,a.body);
  New66.state(1,"","","");a.render();assertNotSame("a new alert does not wait",body,a.body);assertFalse(AlertMap.held());Shots.idle(900);
  float z=a.cam.z;AlertMap n=map(a.body);assertNotSame(m,n);assertEquals("zoom survives a refresh",z,a.cam.z,0);Shots.shot(a.body,"m-zoomed",a.body.getHeight());
  // no edge of the country can be dragged into the middle
  send(n,MotionEvent.ACTION_DOWN,500,300);for(int i=1;i<=40;i++)send(n,MotionEvent.ACTION_MOVE,500+i*200,300);send(n,MotionEvent.ACTION_UP,8500,300);assertTrue(a.cam.x>0&&a.cam.x<AlertMap.W/2);
  pinch(n,400,300,240,20);assertEquals(1f,a.cam.z,0);assertEquals(AlertMap.W/2,a.cam.x,.001f);
  assertNull("nothing opens another screen",Shadows.shadowOf(a).getNextStartedActivity());}
 @Test public void states()throws Exception{
  MainActivity a=open();AlertMap m=map(a.body);float[] p=at(m,49.0,38.9);tap(m,p[0],p[1]);assertTrue("whole oblast",New66.has(a.body,"Луганська область: повітряна тривога"));
  p=at(m,48.6,34.6);tap(m,p[0],p[1]);
  assertTrue(New66.has(a.body,AlertMap.name("9")+": повітряна тривога"));
  p=at(m,50.75,25.3);tap(m,p[0],p[1]);assertTrue("district under alert",New66.has(a.body,"Луцький район, Волинська область: повітряна тривога"));
  p=at(m,51.6,24.6);tap(m,p[0],p[1]);assertTrue("rest of that oblast",New66.has(a.body,"Волинська область: тривога в частині території"));
  p=at(m,50.0,24.0);tap(m,p[0],p[1]);assertTrue(New66.has(a.body,"Львівська область: повітряну тривогу не оголошено"));
  Repo.overview.checked-=3600_000L;a.render();Shots.idle(300);assertTrue("old data is not calm",New66.has(a.body,"Львівська область: немає свіжих даних"));assertFalse(New66.has(a.body,"Львівська область: повітряну тривогу не оголошено"));
  tap(map(a.body),2,2);assertTrue(New66.has(a.body,"Торкніться області"));
 }
 @Test public void full()throws Exception{
  MainActivity a=open();a.bigMap();Shots.idle(900);View root=org.robolectric.shadows.ShadowDialog.getLatestDialog().getWindow().getDecorView();AlertMap m=map(root);assertTrue(m.getHeight()>a.dp(500));Shots.shot(root,"m-full",root.getHeight());
  assertTrue(m.alerts.contains("16"));data("9");a.render();Shots.idle(200);assertSame("refreshed in place",m,map(root));assertFalse(m.alerts.contains("16"));
  List<View> v=new ArrayList<>();Taps.all(root,v);View plus=null;for(View x:v)if("Збільшити мапу".contentEquals(x.getContentDescription()==null?"":x.getContentDescription()))plus=x;plus.performClick();Shots.idle(500);assertEquals(2.5f,a.cam.z,.01f);assertFalse(AlertMap.held());Shots.shot(root,"m-full2",root.getHeight());
  float[] k={m.getWidth()/2f,m.getHeight()/2f};tap(m,k[0],k[1]);t+=60;send(m,MotionEvent.ACTION_DOWN,k[0],k[1]);send(m,MotionEvent.ACTION_UP,k[0],k[1]);Shots.idle(500);assertEquals("double tap",6.25f,a.cam.z,.05f);Shots.shot(root,"m-full6",root.getHeight());
  org.robolectric.shadows.ShadowDialog.getLatestDialog().dismiss();Shots.idle(200);assertNull(a.mapFill);
  a.tab=6;a.render();Shots.idle(900);assertNotNull(map(a.body));Shots.shot(a.getWindow().getDecorView(),"m-maps",a.getWindow().getDecorView().getHeight());}
}
