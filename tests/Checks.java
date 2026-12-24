package ua.skycalm.app;
import java.util.*;import java.nio.file.*;
public class Checks {
 static int n=0;static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);n++;System.out.println("PASS "+name);}
 interface Task{void run()throws Exception;}static void rejects(Task t,String name){try{t.run();throw new AssertionError(name);}catch(AssertionError e){throw e;}catch(Exception good){n++;System.out.println("PASS "+name);}}
 public static void main(String[] args)throws Exception{
  long now=1793058000000L;
  check(Engine.channel("https://t.me/AerisRimor").equals("AerisRimor"),"public link");
  rejects(()->Engine.channel("https://evil.example/a"),"reject foreign host");
  rejects(()->Engine.channel("https://t.me/+private"),"reject private invite");
  check(!Engine.fresh(now-121000,now,120000),"stale status");
  check(!Engine.fresh(now+60000,now,120000),"future clock");
  check(Engine.clock(java.time.Instant.parse("2026-10-26T22:05:00Z").toEpochMilli()).equals("27.10 00:05:00"),"Kyiv midnight and winter offset");
  check(Engine.clock(java.time.Instant.parse("2026-07-01T21:05:00Z").toEpochMilli()).equals("02.07 00:05:00"),"Kyiv daylight saving");
  Engine.Post a=new Engine.Post("a","1","Балістика на Київ",now),b=new Engine.Post("b","2","Балістика на Київ",now-30000);
  check(Engine.group(Arrays.asList(a,b)).size()==1,"merge identical separate sources");
  check(!Engine.similar(a,new Engine.Post("a","3",a.text,now)),"same source is not independent");
  check(!Engine.similar(a,new Engine.Post("b","4","По балістиці відбій",now)),"all-clear does not merge with threat");
  check(!Engine.similar(a,new Engine.Post("b","4",a.text,now-181000)),"separate time windows");
  check(!Engine.similar(a,new Engine.Post("b","4","Балістика на Бровари",now)),"distinct places");
  check(Engine.local(new Engine.Post("a","1","Святошин уважно",now)),"local mention");
  check(!Engine.fresh(now-16*60000,now,Engine.RECENT),"archive is not current");
  String clear="{\"current\":{\"state\":0,\"causes\":[],\"created_at\":\"2000-01-01 00:00:00\"}}";
  check(AlertData.parse(clear,now,0,now).state==0,"fresh response with old change date is legitimate");
  check(AlertData.parse("{\"current\":{\"state\":1,\"causes\":[\"ballistic\",\"drone\"]}}",now,0,now).causes.contains("ballistic"),"official ballistic cause");
  rejects(()->AlertData.parse("{}",now,0,now),"missing state is unknown");
  rejects(()->AlertData.parse("{\"current\":{\"state\":0.5,\"causes\":[]}}",now,0,now),"invalid numeric state");
  rejects(()->AlertData.parse("{\"current\":{\"state\":\"0\",\"causes\":[]}}",now,0,now),"string state is not accepted");
  rejects(()->AlertData.parse("{\"current\":{\"state\":0,\"causes\":[\"ballistic\"]}}",now,0,now),"contradictory all-clear rejected");
  rejects(()->AlertData.parse(clear,now-121000,0,now),"stale HTTP date rejected");
  rejects(()->AlertData.parse(clear,now,121,now),"old cache rejected");
  rejects(()->AlertData.parse(clear,0,0,now),"missing date rejected");
  String sample="<div class='tgme_widget_message' data-post='AerisRimor/12'><div class='tgme_widget_message_text'>Святошин<br>уважно &amp; обережно</div><a class='tgme_widget_message_date'><time datetime='2026-10-26T22:05:00+00:00'></time></a></div>";
  List<Engine.Post> parsed=Engine.parse("AerisRimor",sample);check(parsed.size()==1&&parsed.get(0).text.contains("&")&&parsed.get(0).text.contains("\n"),"HTML text and line breaks");
  check(Engine.parse("Other",sample).isEmpty(),"reject wrong channel message");
  check(Engine.parse("AerisRimor",sample.replace("2026-10-26T22:05:00+00:00","bad")).isEmpty(),"malformed timestamp skipped");
  String[] names={"AerisRimor","kyiv_nebo","SK_DM_SK"};String[] paths={"aeris.html","nebo.html","sk.html"};
  for(int i=0;i<3;i++){List<Engine.Post> posts=Engine.parse(names[i],Files.readString(Path.of(args[0],paths[i])));check(posts.size()>0,"live Telegram fixture "+names[i]);System.out.println("  "+posts.size()+" posts; latest "+Engine.clock(posts.get(0).time));}
  check(!NoticePolicy.changed(true,-1,1,true),"first observation is not a change notification");
  check(NoticePolicy.changed(true,0,1,true),"notify official alert start");
  check(NoticePolicy.changed(true,1,0,true),"notify official all-clear");
  check(!NoticePolicy.changed(true,1,1,true),"do not repeat unchanged status");
  check(!NoticePolicy.changed(true,1,0,false),"network or stale state cannot announce all-clear");
  check(!NoticePolicy.changed(true,1,-1,true),"unknown status cannot notify");
  check(!NoticePolicy.changed(false,0,1,true),"notifications can be disabled");
  int last=-1,notifications=0;for(int state:new int[]{0,0,-1,0,1,1,-1,1,0}){boolean valid=state>=0;if(NoticePolicy.changed(true,last,state,valid))notifications++;if(valid)last=state;}
  check(notifications==2,"retries and outages produce only two observed transitions");
  check(!NoticePolicy.changed(true,1,1,true),"persisted baseline prevents duplicate after restart");
  int none=NoticePolicy.NONE,al=NoticePolicy.ALERT,ba=NoticePolicy.BALLISTIC;
  check(NoticePolicy.pick(true,false,true,true,true,true)==al,"plain alert start uses the alert choice");
  check(NoticePolicy.pick(true,false,false,true,true,true)==none,"alert start turned off stays off");
  check(NoticePolicy.pick(true,true,false,false,true,true)==ba,"ballistic start is announced when only ballistic is on");
  check(NoticePolicy.pick(false,true,true,true,false,true)==none,"ballistic added later stays off when turned off");
  check(NoticePolicy.pick(false,true,true,true,true,false)==ba,"ballistic added later uses its own silent choice");
  check(NoticePolicy.pick(true,true,true,true,true,false)==al,"silent ballistic does not swallow a loud alert start");
  check(NoticePolicy.pick(true,true,true,true,false,false)==al,"ballistic off still announces the alert start");
  check(Engine.fresh(now-120000,now,Engine.STATUS_TTL),"freshness boundary included");
  check(!Engine.fresh(now-120001,now,Engine.STATUS_TTL),"freshness expiry after two minutes");
  check(MonitorPolicy.canStartAtBoot(34,true),"permitted boot auto-start on Android 14");
  check(MonitorPolicy.canStartAtBoot(35,true),"specialUse service may start at boot on Android 15");
  check(!MonitorPolicy.canStartAtBoot(26,false),"manual pause survives reboot");
  check(!MonitorPolicy.due(true,0,now,5),"do not overlap requests");
  check(!MonitorPolicy.due(false,now-4999,now,5),"respect configured check interval");
  check(MonitorPolicy.due(false,now-5000,now,5),"refresh automatically when interval expires");
  check(MonitorPolicy.due(false,now+60000,now,5),"clock rollback does not stall polling");
  System.out.println(n+" checks passed");
 }
}


