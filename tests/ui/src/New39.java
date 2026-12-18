package ua.skycalm.app;
import android.appwidget.*;import android.content.*;import android.graphics.*;import android.os.*;import android.view.*;import android.widget.*;import org.junit.*;import static org.junit.Assert.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;import java.util.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=34,qualifiers="w411dp-h891dp-420dpi") @GraphicsMode(GraphicsMode.Mode.NATIVE) @LooperMode(LooperMode.Mode.PAUSED)
public class New39{
 static Context c(){return RuntimeEnvironment.getApplication();}
 static final float D=2.625f;
 static final Object[][] KINDS={{SkyWidget.class,R.layout.widget,360,230,"main"},{SkyWidget.class,R.layout.widget,360,380,"tall"},{SkyWidget.class,R.layout.widget,250,220,"small"},{Widgets.ComboWidget.class,R.layout.widget_combo,360,170,"combo"},{Widgets.ComboWidget.class,R.layout.widget_combo,200,140,"combonarrow"},{Widgets.HomeWidget.class,R.layout.widget_home,360,170,"home"},{Widgets.PowerWidget.class,R.layout.widget_power,360,180,"power"},{Widgets.MapWidget.class,R.layout.widget_map,360,270,"map"},{SkyMiniWidget.class,R.layout.widget_mini,170,74,"mini"}};
 static Map<String,Integer> ids=new LinkedHashMap<>();
 static void create(){
  AppWidgetManager m=AppWidgetManager.getInstance(c());org.robolectric.shadows.ShadowAppWidgetManager sh=Shadows.shadowOf(m);ids.clear();
  for(Object[] k:KINDS){int id=sh.createWidget((Class<? extends AppWidgetProvider>)k[0],(Integer)k[1]);Bundle b=new Bundle();b.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,(Integer)k[2]);b.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,(Integer)k[3]);b.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,(Integer)k[3]);m.updateAppWidgetOptions(id,b);ids.put((String)k[4],id);}
 }
 static View view(String n){return Shadows.shadowOf(AppWidgetManager.getInstance(c())).getViewFor(ids.get(n));}
 static Bitmap pic(String n){Object[] k=null;for(Object[] x:KINDS)if(x[4].equals(n))k=x;int w=Math.round((Integer)k[2]*D),h=Math.round((Integer)k[3]*D);View v=view(n);
  for(int i=0;i<2;i++){v.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));v.layout(0,0,w,h);Shots.idle(50);}
  Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);v.draw(new Canvas(b));return b;}
 static void save(Bitmap b,String n)throws Exception{try(java.io.FileOutputStream o=new java.io.FileOutputStream(Shots.out+"/"+n+".png")){b.compress(Bitmap.CompressFormat.PNG,100,o);}}
 static void sheet(String name,boolean light)throws Exception{
  int W=Math.round(760*D),H=Math.round(1010*D);Bitmap b=Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888);Canvas g=new Canvas(b);g.drawColor(light?0xffb9c7d6:0xff47556b);
  Object[][] at={{"main",10,10},{"tall",10,250},{"small",10,640},{"combonarrow",10,866},{"combo",390,10},{"home",390,190},{"power",390,370},{"map",390,560},{"mini",390,840}};
  for(Object[] a:at)g.drawBitmap(pic((String)a[0]),(Integer)a[1]*D,(Integer)a[2]*D,null);save(Bitmap.createScaledBitmap(b,W*6/10,H*6/10,true),name);}
 void ready()throws Exception{
  Repo.prefs(c()).edit().putString("language",System.getProperty("lang","uk")).putString("powerGroup","1.1").putBoolean("autoEnabled",false).putString("place","{\"ids\":[\"31\"],\"names\":[\"м. Київ\"]}").apply();create();
  Repo.uiVisible=true;AlertMap.load(c(),()->{});Repo.refresh(c(),null);long t=System.currentTimeMillis();while(System.currentTimeMillis()-t<45000&&(Repo.busy.get()||System.currentTimeMillis()-t<20000)){Thread.sleep(200);Shots.idle(50);}Repo.uiVisible=false;Repo.busy.set(true);}
 static void set(int st,String causes,long age){long now=System.currentTimeMillis();New37.state(st,causes,st==1?now-12*60000:0,age,"");SkyWidget.render(c());Shots.idle(50);}
 static boolean has(String n,String s){for(View x:shown(view(n)))if(x instanceof TextView&&((TextView)x).getText().toString().contains(s))return true;return false;}
 static List<View> shown(View v){List<View> l=new ArrayList<>();if(v.getVisibility()!=View.VISIBLE)return l;l.add(v);if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++)l.addAll(shown(((ViewGroup)v).getChildAt(i)));return l;}
 @After public void free(){Repo.busy.set(false);}
 @Test public void all()throws Exception{
  ready();set(0,"",4000);sheet("w-calm",false);for(String n:new String[]{"main","combo","home","power","map","mini"})save(Bitmap.createScaledBitmap(pic(n),pic(n).getWidth()*2/3,pic(n).getHeight()*2/3,true),"widget_preview_"+n);
  assertTrue(has("main","Тривогу не оголошено"));assertFalse(has("main","Укриття поруч"));
  set(1,"ballistic",4000);sheet("w-alert",false);assertTrue(has("main","Балістична загроза"));assertTrue(has("main","Укриття поруч"));assertTrue(has("main","Триває з "));assertTrue(has("combo","Укриття поруч"));
  set(1,"",10*60000);sheet("w-lost",false);assertTrue(has("main","Остання відома: тривога"));assertTrue(has("mini","Була тривога"));assertFalse(has("main","Відбій"));assertTrue(has("home","Була тривога"));
  set(0,"",10*60000);assertTrue(has("main","Дані")||has("main","Застаріло"));assertFalse(has("main","не оголошено"));assertFalse(has("mini","Відбій"));
  Repo.prefs(c()).edit().putString("widgetTheme","light").putInt("widgetFont",2).apply();set(0,"",4000);sheet("w-light-big",true);
 }
 @Test public void otherCity()throws Exception{
  Repo.prefs(c()).edit().putString("language","uk").putBoolean("autoEnabled",false).putString("place","{\"ids\":[\"18\"],\"names\":[\"Одеська область\"]}").apply();Repo.reset(c());create();Repo.busy.set(true);long now=System.currentTimeMillis();
  Repo.Snapshot s=Repo.get(c());s.placeKey=Place.current(c()).key;s.state=1;s.causes="";s.checked=s.serverTime=now;s.error="";SkyWidget.render(c());Shots.idle(50);
  assertTrue(s.valid());for(String n:ids.keySet())assertFalse(n,has(n,"Києв"));assertTrue(has("main","ривога"));
  for(String n:ids.keySet())assertNotNull(view(n));
 }
 @Test public void cost()throws Exception{
  Repo.prefs(c()).edit().putString("language","uk").putString("place","{\"ids\":[\"31\"],\"names\":[\"м. Київ\"]}").apply();create();Repo.busy.set(true);set(0,"",0);Bitmap a=Widgets.sky(c(),0,360,100,1,false),b=Widgets.sky(c(),0,360,100,1,false);assertSame("kept between checks",a,b);assertNotSame(a,Widgets.sky(c(),1,360,100,1,false));assertTrue(a.getWidth()<=1000);
 }
}
