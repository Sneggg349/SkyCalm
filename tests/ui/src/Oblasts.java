package ua.skycalm.app;
import android.content.*;import android.os.*;import android.view.*;import org.junit.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;import org.json.*;import java.util.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=34,qualifiers="w411dp-h891dp-420dpi") @GraphicsMode(GraphicsMode.Mode.NATIVE) @LooperMode(LooperMode.Mode.PAUSED)
public class Oblasts{
 @Test public void run()throws Exception{
  Context c=RuntimeEnvironment.getApplication();Repo.uiVisible=true;
  Repo.prefs(c).edit().putString("language",System.getProperty("lang","uk")).putBoolean("autoEnabled",false).putBoolean("autoAskedNotifications",true).putBoolean("early",true).putString("appTheme",System.getProperty("theme","night")).apply();
  // tag;lat,lon;group;tabs;depth
  boolean[] ready={false};AlertMap.load(c,()->ready[0]=true);while(!ready[0]){Thread.sleep(100);Shots.idle(50);}GeoIndex geo=new GeoIndex(c.getAssets().open("regions.bin"));
  for(String line:new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(System.getProperty("places"))),"UTF-8").split("\n")){if(line.trim().isEmpty())continue;String[] f=line.trim().split(";",-1);
   String[] ll=f[1].split(",");List<GeoIndex.Region> at=geo.at(Double.parseDouble(ll[0]),Double.parseDouble(ll[1]));at=at.subList(0,Math.min(at.size(),Integer.parseInt(f[4])));List<String> ids=new ArrayList<>(),names=new ArrayList<>();for(GeoIndex.Region r:at){ids.add(r.id);names.add(r.name);}
   Repo.prefs(c).edit().putString("place",new JSONObject().put("ids",new JSONArray(ids)).put("names",new JSONArray(names)).toString()).remove("powerAttempt").remove("powerError").remove("weatherAt").remove("utilityAt").apply();
   Repo.reset(c);ImpactReports.clear();Place p=Place.current(c);if(!f[2].isEmpty())PowerInfo.choose(c,f[2]);
   for(int n=0;n<2;n++){Repo.lastAttempt=0;Repo.refresh(c,null);long t=System.currentTimeMillis();while(System.currentTimeMillis()-t<50000&&(Repo.loading()||System.currentTimeMillis()-t<6000)){Thread.sleep(100);Shots.idle(50);}}
   Repo.lastAttempt=System.currentTimeMillis()+600000;
   MainActivity a=Robolectric.buildActivity(MainActivity.class).setup().get();Shots.idle(800);
   a.fix=new double[]{Double.parseDouble(ll[0]),Double.parseDouble(ll[1])};a.tab=3;a.render();long t=System.currentTimeMillis();Thread.sleep(1500);while(Repo.detailsBusy()&&System.currentTimeMillis()-t<20000)Thread.sleep(100);Shots.idle(500);
   Power.Feed pf=PowerInfo.feed(c);Power.Schedule s=PowerInfo.plan(c);String g="";try{g=Power.groups(PowerInfo.body(c)).toString();}catch(Exception e){g="-";}
   System.out.println(f[0]+" "+p.ids+" "+p.name+" curfew="+(City.curfew(p.stateId,p.ids,p.names)==null?null:Arrays.toString(City.curfew(p.stateId,p.ids,p.names).rule))+" feed="+(pf==null?null:pf.id)+" groups="+g+" today="+(s==null||s.today==null?null:s.today.date+" off="+s.today.off.size())+" spots="+Repo.spotsCount(c)+" local="+Repo.spotsLocal(c).size()+" util="+Repo.utility.size()+" af="+(Repo.airforce!=null)+" state="+Repo.get(c).state+" "+Repo.get(c).error+" center="+Arrays.toString(Repo.center(p)));
   if(!f[3].isEmpty())for(String x:f[3].split(",")){int i=Integer.parseInt(x);a.tab=i;a.render();Shots.idle(1800);Shots.full(a,f[0]+"-"+i);}
  }
  SkyWidget.render(c);
 }}
