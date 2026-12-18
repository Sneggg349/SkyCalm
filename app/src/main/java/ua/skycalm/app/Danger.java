package ua.skycalm.app;
import java.util.*;

/**
 * Reading monitoring-channel posts for danger close to you. These channels are unofficial: everything found here is
 * labelled as such and never changes the official alert status.
 *  - early(): a fast threat (ballistic, hypersonic) or a missile heading for your city/region, usually seen 30–90 s
 *    before the official alert;
 *  - near(): explosions, air defence, debris or hits mentioned together with your district or community.
 */
public final class Danger {
 static final String[] FAST={"балістик","баллистик","кинджал","кинжал","іскандер","искандер","циркон","гіперзвук","гиперзвук","швидкісн","скоростн"};
 static final String[] MISSILE={"ракет","крилат","калібр","калибр","х-101","х-22","пуск"};
 static final String[] DANGER={"вибух","взрыв","ппо","пво","уламк","обломк","влучан","попадан","приліт","прильот","прилет","збит","сбит","пожеж","пожар","горить","горит","детонац","падін","падени"};
 static final String[] DONE={"відбій","отбой","загроза минула","загрозу знято","угроза миновала","спокійно","чисто"};
 static String norm(String s){return s==null?"":s.toLowerCase(Locale.ROOT).replaceAll("['’ʼ`]","");}
 static boolean has(String t,String...p){for(String x:p)if(t.contains(x))return true;return false;}
 static boolean kyiv(String t){return t.matches("(?s).*(київ|києв|киев|столиц|kyiv).*");}
 /**
  * Early warning. Default monitoring channels are Kyiv-focused, so for Kyiv a bare "ballistic!" counts;
  * a missile needs Kyiv (or the region) to be named. Elsewhere the region must always be named.
  */
 public static boolean early(String text,boolean placeIsKyiv,String stateId){
  String t=norm(text);if(t.isEmpty()||has(t,DONE))return false;
  return early(text,placeIsKyiv,placeIsKyiv?kyiv(t)||Regions.mentions("14",text):Regions.mentions(stateId,text));
 }
 /** The same when the caller already knows whether the text names the place. */
 public static boolean early(String text,boolean placeIsKyiv,boolean target){
  String t=norm(text);if(t.isEmpty()||has(t,DONE))return false;
  if(has(t,FAST))return target||(placeIsKyiv&&!otherRegion(text));
  return has(t,MISSILE)&&target&&!has(t,"збит","сбит","знищен","уничтож");
 }
 /** Names some oblast other than Kyiv city/oblast (then a bare "ballistic" in a Kyiv channel is about elsewhere). */
 static boolean otherRegion(String text){for(String id:new String[]{"3","4","5","8","9","10","11","12","13","15","16","17","18","19","20","21","22","23","24","25","26","27","28"})if(Regions.mentions(id,text))return true;return false;}
 /** Something dangerous reported in your area (the caller decides what "your area" matches). */
 public static boolean near(String text,boolean mentionsMyArea){String t=norm(text);return mentionsMyArea&&has(t,DANGER)&&!has(t,DONE);}
 /** Keeps the last `max` seen ids, newest last; returns true if `id` was new. */
 public static boolean remember(LinkedHashSet<String> seen,String id,int max){if(!seen.add(id))return false;while(seen.size()>max){Iterator<String> it=seen.iterator();it.next();it.remove();}return true;}
}
