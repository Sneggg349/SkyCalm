package ua.skycalm.app;
import android.content.*;import android.graphics.*;import java.io.*;import java.util.*;import org.junit.*;import static org.junit.Assert.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=34,qualifiers="w411dp-h891dp-420dpi") @GraphicsMode(GraphicsMode.Mode.NATIVE) @LooperMode(LooperMode.Mode.PAUSED)
public class New53{
 static Context c(){return RuntimeEnvironment.getApplication();}
 @Test public void hitTestAndThemeRenders()throws Exception{
  long now=System.currentTimeMillis();
  List<Vectors.Item> items=Arrays.asList(
   new Vectors.Item("drone","","Київ","kpszsu","БпЛА через Чернігівщину в бік Києва",now-60_000L,225,true),
   new Vectors.Item("missile","","Одеса","monitor","Ракета з півдня на Одесу",now-40_000L,0,false),
   new Vectors.Item("ballistic","","Харків","kpszsu","Балістика зі сходу на Харків",now-20_000L,270,false)
  );
  List<MapVectors.Mark> marks=MapVectors.resolve(items);
  AlertMap.load(c(),null);
  long deadline=System.currentTimeMillis()+5000;
  while(AlertMap.shapes()==null&&System.currentTimeMillis()<deadline)Thread.sleep(20);
  assertNotNull(AlertMap.shapes());
  Set<String> alerts=new HashSet<>(Arrays.asList("31","14","25","22","18"));
  int W=960,H=620;
  for(String theme:new String[]{"night","light","amoled"}){
   Glass.applyKey(theme);
   AlertMap map=new AlertMap(c(),alerts,Collections.singletonList("31"),true).marks(marks);
   map.measure(android.view.View.MeasureSpec.makeMeasureSpec(W,android.view.View.MeasureSpec.EXACTLY),android.view.View.MeasureSpec.makeMeasureSpec(H,android.view.View.MeasureSpec.EXACTLY));
   map.layout(0,0,W,H);
   Bitmap bmp=Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888);
   Canvas canvas=new Canvas(bmp);
   canvas.drawColor(Glass.SURFACE);
   map.draw(canvas);
   try(FileOutputStream out=new FileOutputStream(Shots.out+"/p-map-53-"+theme+".png")){
    bmp.compress(Bitmap.CompressFormat.PNG,100,out);
   }
   if(theme.equals("night")){
    assertNull("far corner must miss",map.hitMark(10,10));
    float mapW=(40.4f-AlertMap.LON0)*AlertMap.K,mapH=AlertMap.LAT1-44.1f;
    float sc=Math.min(W/mapW,H/mapH),ox=(W-mapW*sc)/2,oy=(H-mapH*sc)/2;
    float kx=ox+(float)((30.52-AlertMap.LON0)*AlertMap.K)*sc,ky=oy+(float)(AlertMap.LAT1-50.45)*sc;
    MapVectors.Mark hit=map.hitMark(kx,ky);
    assertNotNull("tap on Kyiv marker must hit",hit);
    assertEquals("Київ",hit.to);
    assertEquals("БпЛА через Чернігівщину в бік Києва",hit.quote);
   }
  }
 }
 @Config(qualifiers="w360dp-h740dp-xhdpi") @Test public void auditLightLargeFont()throws Exception{
  RuntimeEnvironment.setFontScale(1.3f);
  long now=System.currentTimeMillis();
  Repo.Source af=new Repo.Source("kpszsu");
  af.checked=now;af.lastPost=now-60_000L;af.posts=Collections.singletonList(new Engine.Post("kpszsu","1","БпЛА через Чернігівщину в бік Києва",now-60_000L));
  Repo.airforce=af;
  Repo.prefs(c()).edit().putString("language","uk").putString("place","{\"ids\":[\"31\"],\"names\":[\"м. Київ\"]}").apply();
  Repo.busy.set(true);
  try{
   MainActivity a=new New37().start(null,"light","uk");
   New37.state(1,"",now,0,"");a.render();Shots.idle(400);
   New37.shot(a.getWindow().getDecorView(),"p-audit-light-big-overview");
   a.finish();
  }finally{Repo.airforce=null;Repo.busy.set(false);}
 }
}
