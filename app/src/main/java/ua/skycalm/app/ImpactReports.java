package ua.skycalm.app;
import android.content.*;import java.util.*;
public final class ImpactReports {
 public static class Batch {public String key="";public long attempted;public List<Repo.Source> sources=new ArrayList<>();}
 public static volatile Batch latest=new Batch();
 public static final String DSNS="dsns_telegram";
 public static void clear(){latest=new Batch();}
 /** Official regional channels for the selected oblast (verified list in Regions) plus the national DSNS feed. */
 public static String[] sources(Place p){
  String[] regional=Regions.channels(p.stateId);String[] all=Arrays.copyOf(regional,regional.length+1);all[regional.length]=DSNS;return all;
 }
 public static Batch fetch(Place p){
  Batch old=latest;if(old.key.equals(p.key)&&System.currentTimeMillis()-old.attempted<60_000)return old;
  Batch result=new Batch();result.key=p.key;result.attempted=System.currentTimeMillis();
  for(String channel:sources(p)){Repo.Source previous=null;if(old.key.equals(p.key))for(Repo.Source a:old.sources)if(a.name.equals(channel))previous=a;result.sources.add(Repo.fetchSource(channel,previous));}
  return result;
 }
 public static List<Engine.Post> posts(Place p){
  List<Engine.Post> all=new ArrayList<>();Batch b=latest;if(!b.key.equals(p.key))return all;
  long now=System.currentTimeMillis();for(Repo.Source source:b.sources)for(Engine.Post post:source.posts)
   if(Engine.fresh(post.time,now,24*60*60_000L)&&ImpactFilter.related(post.text)&&(!source.name.equals(DSNS)||p.inState(post.text)))all.add(post);
  all.sort((a,z)->Long.compare(z.time,a.time));return all;
 }
 /** Recent safety-related posts from the oblast's own official channels (not DSNS), newest first. */
 public static List<Engine.Post> official(Place p,long window,int limit){
  List<Engine.Post> all=new ArrayList<>();Batch b=latest;if(!b.key.equals(p.key))return all;
  long now=System.currentTimeMillis();for(Repo.Source source:b.sources)if(!source.name.equals(DSNS))for(Engine.Post post:source.posts)
   if(Engine.fresh(post.time,now,window)&&ImpactFilter.security(post.text))all.add(post);
  all.sort((a,z)->Long.compare(z.time,a.time));return all.size()>limit?new ArrayList<>(all.subList(0,limit)):all;
 }
 public static Repo.Source source(String name){for(Repo.Source s:latest.sources)if(s.name.equals(name))return s;return null;}
}
