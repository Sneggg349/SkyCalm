package ua.skycalm.app;
import android.graphics.*;import android.content.*;import android.view.*;import org.junit.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;import java.io.*;import java.time.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=34,qualifiers="w411dp-h891dp-420dpi") @GraphicsMode(GraphicsMode.Mode.NATIVE)
public class Skies{ @Test public void run()throws Exception{Context c=RuntimeEnvironment.getApplication();android.provider.Settings.Global.putFloat(c.getContentResolver(),"animator_duration_scale",0f);Motion.check(c);
 int W=994,H=399;Bitmap b=Bitmap.createBitmap(W*2+20,(H+20)*5,Bitmap.Config.ARGB_8888);Canvas k=new Canvas(b);
 String[] at={"2026-12-11T00:40","2026-12-11T07:40","2026-12-11T13:00","2026-06-20T20:50","2026-12-24T22:00","2026-12-11T18:00","2026-12-11T13:00","2026-06-20T15:00","2026-12-11T21:00","2026-12-11T13:00"};
 int[] w={-1,0,1,0,5,1,5,4,0,-1},st={1,0,0,0,0,0,0,0,-1,1};boolean[] off={false,false,false,false,false,true,false,false,false,false};
 for(int i=0;i<10;i++){SkyScene.state(st[i]);SkyScene s=new SkyScene(c,"31",null,w[i],off[i],LocalDateTime.parse(at[i]).atZone(Weather.KYIV));s.measure(View.MeasureSpec.makeMeasureSpec(W,1<<30),View.MeasureSpec.makeMeasureSpec(H,1<<30));s.layout(0,0,W,H);k.save();k.translate((i%2)*(W+20),(i/2)*(H+20));s.draw(k);k.restore();}

 String[] r={"31","27","22","18","9","12","13","26","4","8","3","25","19","17","23","11","10","0"};Bitmap m=Bitmap.createBitmap(W*3+40,(H+20)*6,Bitmap.Config.ARGB_8888);Canvas q=new Canvas(m);for(int i=0;i<r.length;i++){SkyScene.state(0);SkyScene s=new SkyScene(c,r[i],null,0,false,LocalDateTime.parse(i%2==0?"2026-12-11T16:20":"2026-12-11T13:00").atZone(Weather.KYIV));s.measure(View.MeasureSpec.makeMeasureSpec(W,1<<30),View.MeasureSpec.makeMeasureSpec(H,1<<30));s.layout(0,0,W,H);q.save();q.translate((i%3)*(W+20),(i/3)*(H+20));s.draw(q);q.restore();}
 try(FileOutputStream o=new FileOutputStream(System.getProperty("shots")+"/cities.png")){m.compress(Bitmap.CompressFormat.PNG,100,o);}
 try(FileOutputStream o=new FileOutputStream(System.getProperty("shots")+"/skies.png")){b.compress(Bitmap.CompressFormat.PNG,100,o);}}}
