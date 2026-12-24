package ua.skycalm.app;
import android.content.*;import android.app.NotificationManager;import org.json.*;import java.util.*;
public final class Place {
 public String name,stateName,stateId,key;public List<String> ids=new ArrayList<>(),names=new ArrayList<>();public boolean initial;
 public static Place current(Context c){
  String raw=Repo.prefs(c).getString("place",null);Place p=new Place();
  if(raw==null&&existing(c))raw=Repo.prefs(c).getString("place",null);
  if(raw==null){p.ids.add("31");p.names.add("м. Київ");p.stateId="31";p.stateName="м. Київ";p.name=L.s(c,R.string.feat_place_choose);p.key="31";p.initial=true;return p;}
  try{JSONObject j=new JSONObject(raw);JSONArray ids=j.getJSONArray("ids"),names=j.getJSONArray("names");if(ids.length()<1||ids.length()!=names.length())throw new Exception();
   for(int i=0;i<ids.length();i++){p.ids.add(ids.getString(i));p.names.add(Finder.renamed(names.getString(i)));}
   p.stateId=Regions.oblast(p.ids.get(0));p.stateName=p.names.get(0);p.name=p.names.get(p.names.size()-1);List<String> sorted=new ArrayList<>(p.ids);Collections.sort(sorted);p.key=String.join(".",sorted);
  }catch(Exception e){p.ids.clear();p.names.clear();p.key="unknown";p.stateId="";p.name=L.s(c,R.string.geo_unknown);p.stateName=p.name;}
  return p;
 }
 /** Up to 3.5 an install without a chosen place meant Kyiv, Sviatoshyn. Keeps that for people who used it; new installs are asked. */
 private static synchronized boolean existing(Context c){SharedPreferences p=Repo.prefs(c);if(p.contains("place"))return true;if(!p.contains("snapshot")&&!p.contains("placeGeneration")&&!p.contains("dangerInit")&&!p.contains("history:31"))return false;
  SharedPreferences.Editor e=p.edit().putString("place","{\"ids\":[\"31\"],\"names\":[\"\u043c. \u041a\u0438\u0457\u0432\"]}");if(!p.contains("kyivDistrict"))e.putString("kyivDistrict","sviatoshyn");e.apply();return true;}
 private static volatile Local towns;
 static Local towns(Context c){Local t=towns;if(t==null)synchronized(Place.class){t=towns;if(t==null)try{t=towns=new Local(c.getApplicationContext().getAssets().open("towns.txt"));}catch(Exception e){throw new IllegalStateException(e);}}return t;}
 /** Posts of a channel about this place only. */
 public List<Engine.Post> feed(Context c,String channel,List<Engine.Post> posts){return towns(c).feed(channel,posts,ids,stateId);}
 public int scope(Context c,String text){return towns(c).scope(text,ids,stateId,false);}
 public String label(){return Finder.brief(name);}
 public String area(){return String.join(" / ",names);}
 /** The whole oblast is selected, not a district or a city. */
 public boolean wholeState(){return ids.size()==1&&!kyiv()&&!Regions.separateCity(ids.get(0));}
 public boolean kyiv(){return stateId.equals("31");}
 public static void save(Context c,List<GeoIndex.Region> regions)throws Exception {
  JSONArray ids=new JSONArray(),names=new JSONArray();for(GeoIndex.Region r:regions){ids.put(r.id);names.put(r.name);}
  JSONObject j=new JSONObject().put("ids",ids).put("names",names);
  synchronized(Repo.class){Repo.prefs(c).edit().putString("place",j.toString()).putLong("placeGeneration",Repo.prefs(c).getLong("placeGeneration",0)+1).apply();
  Repo.reset(c);Repo.prefs(c).edit().remove("noticeState:"+current(c).key).apply();c.getSystemService(NotificationManager.class).cancel(42);StatusNotifications.cancelOngoing(c);Repo.prefs(c).edit().remove("powerRemindKey").remove("powerAttempt").remove("powerError").remove("weatherAt").apply();
  ImpactReports.clear();}PowerInfo.schedule(c);SkyWidget.render(c);Repo.refresh(c,null);
 }
 static String normalized(String s){return s.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+"," ").trim();}
 static boolean mentions(String text,String name){
  String t=normalized(text);String n=normalized(name);String[] skip={"територіальна","громада","район","область","міська","сільська","селищна","місто"};
  for(String word:n.split(" ")){if(word.length()<4||Arrays.asList(skip).contains(word))continue;
   String stem=word.replaceFirst("(івська|івський|ська|ський|ське|ська)$","");
   if(stem.length()>=4&&t.contains(stem))return true;
  }return false;
 }
 public boolean inState(String text){
  String t=normalized(text);
  if(stateId.equals("13")&&(t.contains("прикарпат")||t.contains("івано франків")))return true;
  if(stateId.equals("14")&&(mentions(text,name)||(names.size()>1&&mentions(text,names.get(1)))))return true;
  if(stateId.equals("31"))return t.matches("(?s).*\\b(київ|києві|києва|киев|киеве)\\b.*");
  return Regions.mentions(stateId,text)||mentions(text,stateName);
 }
 /** Names my community; in Kyiv, my district when one is chosen. */
 public static boolean local(Context c,Engine.Post post){Place p=current(c);String dk=p.kyiv()?Repo.prefs(c).getString("kyivDistrict",""):"";
  if(!dk.isEmpty())return Home.district(post.text,dk)==1||(dk.equals("sviatoshyn")&&Engine.local(post));return p.scope(c,post.text)==Local.MINE;}
}

