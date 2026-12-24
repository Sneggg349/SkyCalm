package ua.skycalm.app;
import java.util.*;import java.io.*;import java.nio.file.*;
public class RegionalChecks {
 static int n;
 static void check(boolean ok,String message){n++;if(!ok)throw new AssertionError(message);}
 interface Attempt{void run()throws Exception;}
 static void rejects(Attempt a,String message)throws Exception{boolean rejected=false;try{a.run();}catch(Exception e){rejected=true;}check(rejected,message);}
 static String ids(List<GeoIndex.Region> r){List<String> a=new ArrayList<>();for(GeoIndex.Region x:r)a.add(x.id);return String.join(",",a);}
 static String json(String child,String type){return "{\"actionIndex\":{\"lastActionIndex\":123},\"alerts\":[{\"regionId\":\"14\",\"activeAlerts\":[{\"regionId\":\""+child+"\",\"type\":\""+type+"\"}]}]}";}
 static List<String> ids(Finder.Hit h){List<String> l=new ArrayList<>();for(GeoIndex.Region r:h.chain)l.add(r.id);return l;}
 public static void main(String[] args)throws Exception{
  GeoIndex geo=new GeoIndex(new FileInputStream(args[0]));
  check(ids(geo.locate(50.4501,30.5234,20)).equals("31"),"Kyiv city distinct from oblast");
  check(ids(geo.locate(50.34,30.42,20)).equals("14,77,698"),"Chabany / Fastiv / Kyiv oblast");
  check(ids(geo.locate(48.9226,24.7111,20)).equals("13,68,632"),"Ivano-Frankivsk hierarchy");
  check(ids(geo.locate(49.9935,36.2304,20)).equals("1293")&&ids(geo.locate(47.8388,35.1396,20)).equals("564"),"Kharkiv and Zaporizhzhia cities located by GPS");
  check(Regions.oblast("1293").equals("22")&&Regions.oblast("564").equals("12")&&Regions.oblast("27").equals("27")&&City.curfew("12",Arrays.asList("564"),new ArrayList<>()).rule[0]==0&&!City.curfew("22",Arrays.asList("1293"),new ArrayList<>()).varies,"separate cities use their oblast for everything except alerts");
  // 3.6: search by name, direction to a shelter, feed about one city
  String[][] q={{"Львів","м. Львів"},{"львов","м. Львів"},{"Lviv","м. Львів"},{"Харьков","м. Харків"},{"kharkiv","м. Харків"},{"одесса","м. Одеса"},{"Odesa","м. Одеса"},{"Днепр","м. Дніпро"},{"запорожье","м. Запоріжжя"},{"николаев","м. Миколаїв"},{"Ровно","м. Рівне"},{"киев","м. Київ"},{"Kyiv","м. Київ"},{"винница","м. Вінниця"},{"Мерефа","Мереф"},{"буча","Бучанська"},{"Лозова","Лозівська"},{"ирпень","Ірпінська"},{"кривой рог","Кривий Ріг"},{"біла церква","Білоцерківськ"},{"Кропивницкий","Кропивницький"},{"Ивано-Франковск","Івано-Франківськ"},{"Чернигов","Чернігів"},{"черновцы","Чернівці"},{"Ужгород","Ужгород"},{"Тернополь","Тернопіль"},{"Хмельницкий","Хмельницький"}};
  for(String[] x:q){List<Finder.Hit> r=Finder.search(geo,x[0],30);boolean ok=false;for(int i=0;i<Math.min(3,r.size());i++)ok|=r.get(i).last().name.contains(x[1]);if(!ok)System.out.println("SEARCH "+x[0]+" got "+(r.isEmpty()?"nothing":r.get(0).last().name));check(ok,"search "+x[0]);}
  check(Finder.search(geo,"я",30).isEmpty()&&Finder.search(geo,"zzzzqq",30).isEmpty(),"no invented places");
  int odd=0;for(GeoIndex.Region r:geo.all()){List<GeoIndex.Region> ch=geo.chain(r);if(ch.get(ch.size()-1)!=r||(ch.size()!=r.rank&&!Regions.separateCity(r.id)&&!r.id.equals("31"))){odd++;System.out.println("CHAIN "+r.name+" "+ch.size());}}check(odd==0,"every territory has its oblast and district, odd: "+odd);
  check(Math.abs(Bearing.to(50,30,51,30))<.01&&Math.abs(Bearing.to(50,30,50,30.01)-90)<.1&&Bearing.turn(350,10)==20&&Bearing.turn(10,350)==-20&&Bearing.side(-90)==3&&Bearing.side(170)==2&&Bearing.compass(359)==0&&Bearing.compass(225)==5&&Math.abs(Bearing.turn(0,Bearing.smooth(350,10,.5)))<.01,"bearing maths across north");
  if(args.length>2){Set<String> st=new HashSet<>();try(PrintWriter w=new PrintWriter(args[2],"UTF-8")){for(GeoIndex.Region r:geo.all()){if(r.rank==1&&!Regions.separateCity(r.id))continue;List<GeoIndex.Region> ch=geo.chain(r);w.print(r.id+"\t"+r.rank+"\t"+Regions.oblast(ch.get(0).id)+"\t"+(r.rank==3&&ch.size()==3?ch.get(1).id:"-")+"\t"+r.name+"\n");}}}
  Local lo=new Local(new FileInputStream(new File(new File(args[0]).getParentFile(),"towns.txt")));
  Map<String,List<String>> at=new HashMap<>();for(String c:new String[]{"Дніпро","Одеса","Харків","Львів","Запоріжжя","Київ","Суми","Рівне","Миколаїв"})at.put(c,ids(Finder.search(geo,c,1).get(0)));at.put("Ірпінь",ids(Finder.search(geo,"Ірпінь",1).get(0)));
  String[][] f={ // city, text, expected scope
   {"Дніпро","Бандеролі в напрямку Дніпра/області","1"},{"Дніпро","ещё баллистика на Днепр !","1"},{"Дніпро","Бандеролі в напрямку Запоріжжя.","3"},{"Дніпро","БпЛА з Кінбурнської коси в Дніпро-Бузький лиман","3"},{"Дніпро","Балістика на Дніпропетровщину!","2"},{"Дніпро","У Нікопольському районі Дніпропетровщини обстріл","3"},{"Дніпро","Відбій, відпочивайте","0"},{"Дніпро","Самарський район Дніпра","1"},{"Дніпро","Київ: реактивний БпЛА на Печерськ","3"},{"Дніпро","Павлоград Дніпро балістика","1"},{"Дніпро","Дніпровський район: відбій","1"},{"Дніпро","Шахед на лівому березі Дніпра біля Черкас","3"},
   {"Одеса","Ворог атакував Одесу","1"},{"Одеса","Прилет в центре Одессы","1"},{"Одеса","Одеський район — тривога","1"},{"Одеса","БпЛА на Ізмаїл","3"},{"Одеса","Миколаївщина: БпЛА курсом на Очаків","3"},{"Одеса","БпЛА на Одещині","2"},{"Одеса","Запоріжжя - вибухи","3"},
   {"Харків","ракета на Харків","1"},{"Харків","У Харкові затримали","1"},{"Харків","КАБи на південь Харківщини","2"},{"Харків","Харківщина: БпЛА повз Печеніги","3"},{"Харків","КАБи на Донеччину","3"},{"Харків","У Салтівському районі зафіксовано удар","1"},{"Харків","У Київському районі загинула людина","1"},{"Одеса","Слободка, Молдованка в укрытия","1"},{"Запоріжжя","Херсон: Дніпровський район, обстріл","3"},
   {"Львів","У Львові ремонтують проїзд","1"},{"Львів","Зонд курсом на Радехів.","3"},{"Запоріжжя","Бандеролі курсом на Запоріжжя","1"},{"Запоріжжя","перші бандеролі вже на Запоріжжі","1"},{"Запоріжжя","м. Вільнянськ в укриття!","3"},
   {"Київ","Реактив столиця уважно","1"},{"Київ","1х Жуляни","1"},{"Київ","ракета на Харків","3"},{"Київ","Павлоград Дніпро балістика","3"},{"Київ","ну як ти ?","0"},{"Київ","БпЛА на Бровари","3"},{"Київ","Київщина: балістика","2"},{"Київ","У Києві вибухи","1"},
   {"Суми","Вибухи в Сумах","1"},{"Суми","Сума збору 5000","0"},{"Суми","Охтирський р-н Повітряна тривога","3"},{"Рівне","У Рівному відбій","1"},{"Рівне","Рівні небезпеки","0"},{"Миколаїв","Баллистика на Николаев","1"},{"Ірпінь","БпЛА над Ірпенем","1"},{"Ірпінь","БпЛА на Ірпінь","1"},{"Ірпінь","БпЛА на Обухів","3"},{"Ірпінь","Київщина: →Київ","3"},{"Ірпінь","Київська область: балістика","2"}};
  int bad=0;for(String[] x:f){List<String> id=at.get(x[0]);int got=lo.scope(x[1],id,Regions.oblast(id.get(0)),false);if(got!=Integer.parseInt(x[2])){bad++;System.out.println("SCOPE "+x[0]+" | "+x[1]+" | "+got+" instead of "+x[2]);}}check(bad==0,"feed keeps only the chosen city, wrong: "+bad);
  String sum="Карта\n\n✈️ Одещина:\n→Сарата/Арциз.\n\n✈️ Запорізька обл.:\n→Запоріжжя/р-н (2х).\n→Вільнянськ.\n\n✈️ Сумщина:\n→Шостка.";String cut=lo.excerpt(sum,at.get("Запоріжжя"),"12");check(cut.contains("Запоріжжя/р-н")&&!cut.contains("Вільнянськ")&&!cut.contains("Одещина")&&!cut.contains("Сумщина"),"round-up cut to the city: "+cut.replace('\n','|'));
  check(lo.feed("suspilnemykolaiv",Arrays.asList(new Engine.Post("suspilnemykolaiv","1","Телеоператор Суспільне Миколаїв повернувся",1),new Engine.Post("suspilnemykolaiv","2","У Миколаєві відбій",1)),at.get("Миколаїв"),"17").size()==1,"a newsroom name is not a place");
  check(Local.channels(at.get("Дніпро"),"9")[0].equals("dnipromonitor")&&Local.channels(at.get("Київ"),"31")[0].equals("AerisRimor")&&Local.channels(Arrays.asList("11"),"11").length>=3,"channels picked by place");
  if(System.getProperty("live")!=null)for(String c:new String[]{"Київ","Дніпро","Одеса","Харків","Запоріжжя","Львів","Суми"}){List<String> id=at.get(c);String s=Regions.oblast(id.get(0));for(String ch:Local.channels(id,s)){List<Engine.Post> all;try{all=Engine.parse(ch,org.jsoup.Jsoup.connect("https://t.me/s/"+ch).userAgent("SkyCalm/1.0").execute().body());}catch(Exception e){System.out.println("ERR "+ch);continue;}List<Engine.Post> k=lo.feed(ch,all,id,s);System.out.println("\n=== "+c+" @"+ch+" kept "+k.size()+"/"+all.size());for(Engine.Post p:all){Engine.Post m=null;for(Engine.Post y:k)if(y.id.equals(p.id))m=y;String v=(m==null?p:m).text.replace('\n','|');System.out.println((m==null?"   - ":" +++ ")+v.substring(0,Math.min(110,v.length())));}}}
  rejects(()->geo.locate(51.5074,-0.1278,20),"outside");
  rejects(()->geo.locate(Double.NaN,30,20),"invalid coordinate");
  rejects(()->geo.locate(50.34,30.42,1501),"inaccurate fix");
  GeoIndex.Region region=geo.at(50.34,30.42).get(2);
  double[] edge=region.polygons[0][0];
  rejects(()->geo.locate(edge[1],edge[0],20),"boundary circle");
  GeoIndex.Region hole=new GeoIndex.Region();hole.minX=0;hole.maxX=10;hole.minY=0;hole.maxY=10;
  hole.polygons=new double[][][]{{{0,0,10,0,10,10,0,10,0,0},{4,4,6,4,6,6,4,6,4,4}}};
  check(hole.contains(2,2)&&!hole.contains(5,5),"polygon holes");
  long now=System.currentTimeMillis();List<String> selected=Arrays.asList("14","77","698");
  check(MapAlerts.state(json("999","AIR"),selected,now,0,now)==0,"neighbor not whole oblast");
  check(MapAlerts.state(json("14","AIR"),selected,now,0,now)==1,"oblast applies to community");
  check(MapAlerts.state(json("77","AIR"),selected,now,0,now)==1,"district applies");
  check(MapAlerts.state(json("698","AIR"),selected,now,0,now)==1,"community applies");
  check(MapAlerts.state(json("14","AIR"),Arrays.asList("31"),now,0,now)==0,"Kyiv oblast not Kyiv city");
  check(MapAlerts.state(json("14","ARTILLERY"),selected,now,0,now)==0,"non-air not air");
  Local tree=new Local(new java.io.FileInputStream("app/src/main/assets/towns.txt"));
  check(MapAlerts.look(json("14","ARTILLERY"),selected,tree,now,0,now).threats.equals("ARTILLERY"),"shelling threat kept");
  check(MapAlerts.look(json("351","AIR"),Arrays.asList("9"),tree,now,0,now).parts.equals(Arrays.asList("351"))&&MapAlerts.look(json("351","AIR"),Arrays.asList("9","47"),tree,now,0,now).parts.size()==1,"alert inside a selected oblast or district is not calm");
  check(MapAlerts.look(json("351","AIR"),Arrays.asList("9","47","353"),tree,now,0,now).parts.isEmpty()&&MapAlerts.look(json("351","AIR"),Arrays.asList("22"),tree,now,0,now).parts.isEmpty(),"neighbours stay out");
  check(MapAlerts.state(json("22","AIR"),Arrays.asList("1293"),now,0,now)==1&&MapAlerts.state(json("149","AIR"),Arrays.asList("564"),now,0,now)==1,"separate cities inherit their oblast and district");
  check(City.emergency("Екстрені відключення у Києві та Київській області","14")==1&&City.emergency("Екстрені відключення на Київщині скасовано","14")==-1&&City.emergency("Екстрені відключення на Львівщині","14")==0,"emergency outages by oblast");
  check(!City.utility("Реверсивний рух: світлофори тимчасово вимкнено"),"traffic lights are not a power cut");
  check(City.curfew("17",Arrays.asList("17","96","931"),new ArrayList<>()).rule[0]==22*60,"coastal Mykolaiv curfew");
  {GeoIndex g2=new GeoIndex(new java.io.FileInputStream("app/src/main/assets/regions.bin"));for(String n:new String[]{"Шептицький","Звягель","Берестин","Сіверськодонецьк","Червоноград"}){List<Finder.Hit> r=Finder.search(g2,n,5);check(!r.isEmpty(),"renamed place found: "+n);}}
  rejects(()->MapAlerts.state("{}",selected,now,0,now),"missing fields unknown");
  rejects(()->MapAlerts.state(json("14","AIR"),selected,now-121000,0,now),"stale response unknown");
  rejects(()->MapAlerts.state(json("14","AIR"),selected,now,121,now),"stale cache unknown");
  rejects(()->MapAlerts.state(json("14","AIR"),selected,now+120000,0,now),"future date unknown");
  rejects(()->MapAlerts.state("{\"actionIndex\":{\"lastActionIndex\":1},\"alerts\":[{\"regionId\":\"14\"}]}",selected,now,0,now),"incomplete alerts unknown");
  check(ImpactFilter.related("Унаслідок атаки дронів пошкоджено будинок. Дані попередні."),"preliminary original included");
  check(ImpactFilter.related("Після ракетної атаки пошкоджень не виявлено."),"negative aftermath report retained as original");
  check(!ImpactFilter.related("Повітряна тривога. Загроза ракетного удару."),"alert alone not aftermath");
  check(!ImpactFilter.related("Не публікуйте фото наслідків ракетної атаки."),"advice excluded");
  check(!ImpactFilter.related("Пожежу в гаражі ліквідовано."),"unrelated fire excluded");
  // 1.6: every oblast in the boundary snapshot resolves to an entry; channels only where gov.ua confirmed them
  for(String id:new String[]{"3","4","5","8","9","10","11","12","13","14","15","16","17","18","19","20","21","22","23","24","25","26","27","28","31","9999"})check(Regions.get(id)!=null,"region entry "+id);
  for(String id:new String[]{"28","9999"})check(Regions.channels(id).length==0,"no unconfirmed channel for "+id);
  check(Regions.UNCONFIRMED.contains(Regions.channels("17")[0]),"Mykolaiv channel flagged unconfirmed");
  check(Regions.channels("13").length==2&&Regions.channels("31")[0].equals("KyivCityOfficial"),"kept user-approved channels");
  check(Regions.mentions("22","Ворог атакував Харків уночі"),"Kharkiv mention");
  check(Regions.mentions("26","На Буковині пошкоджено лінію"),"Chernivtsi via Bukovyna");
  check(Regions.mentions("9","Атака на Дніпропетровщину"),"Dnipropetrovsk oblast mention");
  check(!Regions.mentions("9","Пошкоджено будинок у Дніпровському районі Києва"),"Kyiv Dniprovskyi district is not Dnipro oblast");
  check(!Regions.mentions("17","Олена Миколаївна розповіла"),"patronymic is not Mykolaiv");
  check(Regions.mentions("17","У Миколаєві пролунали вибухи"),"Mykolaiv locative");
  check(!Regions.mentions("20","Сумна новина"),"sad is not Sumy");
  check(Regions.mentions("20","Удар по Сумах"),"Sumy locative");
  check(Regions.mentions("28","Обстріл Словʼянська"),"apostrophe forms");
  check(ImpactFilter.security("Повітряна тривога! Пройдіть в укриття")&&!ImpactFilter.security("Відкрито новий ЦНАП")&&!ImpactFilter.security("Говорили про деталі зустрічі нашої Антибалістичної коаліції та ракети")&&ImpactFilter.security("Після зустрічі з мером: удар дрона, пошкоджено будинок"),"security topical filter");
  // national overview: inner ids of AIR alerts only, same freshness rules as the selected place
  long nowT=System.currentTimeMillis();
  String mixed="{\"actionIndex\":{\"lastActionIndex\":1},\"alerts\":[{\"regionId\":\"22\",\"activeAlerts\":[{\"regionId\":\"22\",\"type\":\"AIR\"}]},{\"regionId\":\"14\",\"activeAlerts\":[{\"regionId\":\"698\",\"type\":\"AIR\"},{\"regionId\":\"77\",\"type\":\"ARTILLERY\"}]}]}";
  Set<String> act=MapAlerts.active(mixed,nowT,0,nowT);
  check(act.contains("22")&&act.contains("698")&&!act.contains("77")&&!act.contains("14"),"overview keeps inner AIR ids only");
  rejects(()->MapAlerts.active(mixed,nowT-10*60_000L,0,nowT),"stale overview rejected");
  rejects(()->MapAlerts.active("{\"alerts\":[]}",nowT,0,nowT),"unknown overview format rejected");
  // official alert start (Kyiv created_at is Kyiv local time; checked live 01.12.2026)
  long kNow=java.time.LocalDateTime.parse("2026-12-01T09:27:05").atZone(java.time.ZoneId.of("Europe/Kyiv")).toInstant().toEpochMilli();
  AlertData kd=AlertData.parse("{\"current\":{\"state\":1,\"causes\":[\"drone\",\"ballistic\"],\"created_at\":\"2026-12-01 08:56:57\"}}",kNow,0,kNow);
  check(kd.since==kNow-(30*60+8)*1000L&&kd.causes.contains("ballistic"),"Kyiv alert start in Kyiv time");
  check(AlertData.parse("{\"current\":{\"state\":1,\"causes\":[],\"created_at\":\"2026-12-01 11:00:00\"}}",kNow,0,kNow).since==0,"future start ignored");
  check(AlertData.parse("{\"current\":{\"state\":1,\"causes\":[]}}",kNow,0,kNow).since==0,"missing start is unknown");
  String ms="{\"actionIndex\":{\"lastActionIndex\":1},\"alerts\":[{\"regionId\":\"14\",\"activeAlerts\":[{\"regionId\":\"14\",\"type\":\"AIR\",\"lastUpdate\":\"2026-12-01T07:10:00Z\",\"activeAlertLevels\":[{\"createdAt\":\"2026-12-01T07:05:30.5Z\"}]},{\"regionId\":\"698\",\"type\":\"AIR\",\"lastUpdate\":\"2026-12-01T06:59:00Z\"},{\"regionId\":\"77\",\"type\":\"ARTILLERY\",\"lastUpdate\":\"2026-12-01T05:00:00Z\"}]}]}";
  long mNow=java.time.Instant.parse("2026-12-01T07:27:00Z").toEpochMilli();
  check(MapAlerts.since(ms,Arrays.asList("14","77","698"),mNow,0,mNow)==java.time.Instant.parse("2026-12-01T06:59:00Z").toEpochMilli(),"earliest AIR start among selected ids");
  check(MapAlerts.since(ms,Arrays.asList("77"),mNow,0,mNow)==0,"non-AIR alerts give no start");
  // official Kyiv history (format checked live 02.12.2026: newest first, Kyiv local time)
  long hNow=java.time.LocalDateTime.parse("2026-12-01T17:00:00").atZone(java.time.ZoneId.of("Europe/Kyiv")).toInstant().toEpochMilli();
  String kh="{\"items\":[{\"state\":1,\"causes\":[\"ballistic\"],\"created_at\":\"2026-12-01 16:40:00\"},{\"state\":0,\"causes\":[],\"created_at\":\"2026-12-01 16:12:17\"},{\"state\":1,\"causes\":[\"drone\"],\"created_at\":\"2026-12-01 14:01:06\"},{\"state\":0,\"causes\":[],\"created_at\":\"2026-12-01 12:08:29\"},{\"state\":1,\"causes\":[\"drone\",\"missile\"],\"created_at\":\"2026-12-01 08:56:57\"},{\"state\":0,\"causes\":[],\"created_at\":\"2026-11-20 10:00:00\"},{\"state\":1,\"causes\":[],\"created_at\":\"2026-11-20 09:00:00\"}]}";
  String khj=AlertHistory.fromKyiv(kh,hNow);List<AlertHistory.Span> ks=AlertHistory.spans(khj);
  check(AlertHistory.official(khj)&&ks.size()==3,"official history keeps last 8 days only");
  check(ks.get(0).end-ks.get(0).start==(3*3600+11*60+32)*1000L&&!ks.get(0).partial,"official span duration");
  check(AlertHistory.cause(khj,ks.get(0).start).equals("drone, missile"),"causes kept per span");
  check(ks.get(2).open()&&AlertHistory.cause(khj,ks.get(2).start).equals("ballistic"),"ongoing official alert stays open");
  // weather (Open-Meteo format checked live 02.12.2026)
  String wj="{\"current\":{\"time\":\"2026-12-02T01:45\",\"temperature_2m\":-7.0,\"apparent_temperature\":-11.2},\"hourly\":{\"time\":[\"2026-12-02T00:00\",\"2026-12-02T01:00\",\"2026-12-02T02:00\",\"2026-12-02T03:00\"],\"temperature_2m\":[-6.7,-7.0,-8.4,-7.1]}}";
  Weather.Data wd=Weather.parse(wj);long w0=java.time.LocalDateTime.parse("2026-12-02T01:30:00").atZone(Weather.KYIV).toInstant().toEpochMilli();
  check(wd.now==-7.0&&wd.feels==-11.2&&wd.times.length==4,"weather parsed");
  check(Weather.min(wd,w0,w0+2*3600_000L)==-8.4,"minimum over a window");
  check(Weather.deg(-7.0).equals("−7°")&&Weather.deg(2.4).equals("+2°")&&Weather.deg(0.2).equals("0°"),"degree format");
  // 2.7: everyday city data (formats checked live 02.12.2026)
  int[] cf=City.curfew("31");check(cf!=null&&cf[0]==60&&cf[1]==300&&City.curfew("14")!=null&&City.curfew("16")==null&&City.curfew("9999")==null,"curfew known only where confirmed");
  List<String> no=new ArrayList<>();
  check(City.curfew("11",no,no).rule==null&&City.curfew("22")[1]==300&&City.curfew("22",no,no).varies&&City.curfew("26")[1]==240,"curfew by oblast, none in Zakarpattia");
  check(City.curfew("9",Arrays.asList("9","44","332"),no).rule[0]==0&&City.curfew("9",Arrays.asList("9","44","1"),no).rule[0]==23*60&&City.curfew("9",Arrays.asList("9","48"),no).rule[0]==21*60&&City.curfew("9",Arrays.asList("9"),no).varies,"Dnipropetrovsk curfew by district");
  check(City.curfew("12",Arrays.asList("12","149","564"),no).rule[0]==0&&City.curfew("12",Arrays.asList("12","149","566"),no).rule[0]==21*60&&City.curfew("12",Arrays.asList("12","147"),no)==null,"Zaporizhzhia curfew; occupied districts unknown");
  int[] dc=City.curfew("28",no,Arrays.asList("Донецька область","Краматорський район")).rule;check(dc[0]==16*60&&City.curfewIn(dc,10*60)==-60&&City.curfewIn(dc,15*60)==60&&City.curfewIn(dc,20*60)==-15*60,"Donetsk overnight curfew countdown");
  check(City.utilities("27",Arrays.asList("Львівська область","Львівський район","м. Львів та Львівська територіальна громада")).contains("lviv_adm")&&City.utilities("27",Arrays.asList("Львівська область","Стрийський район","Моршинська територіальна громада")).isEmpty()&&City.utilities("17",Arrays.asList("а","б","в")).size()==1,"city council channel only for its city");
  check(City.utility("Через аварійне відключення знеструмлено 12 вулиць")&&!City.utility("Показники лічильника: як оплатити рахунок за електропостачання")&&!City.utility("У місті відкрили новий сквер")&&City.utility("Обмежено водопостачання споживачам по вул. Соборній")&&!City.utility("Школу забезпечили генератором, системами опалення та вентиляції")&&!City.utility("Помешкання цілком готове, забезпечене гарячою водою. Роботи завершено"),"utility news filter");
  // 3.5: power schedules and shelters outside Kyiv (formats checked live 11.12.2026)
  for(String id:new String[]{"3","4","5","8","9","10","11","12","13","14","15","17","18","19","20","21","22","24","25","26","27","31"})check(!Power.feeds(id).isEmpty(),"power feed for "+id);
  for(String id:new String[]{"16","23","28","9999"})check(Power.feeds(id).isEmpty(),"no invented schedule for "+id);
  check(Power.feeds("9").size()==2&&Power.feed("kyiv").url.equals(Power.URL)&&Power.feed("kyiv").official&&!Power.feed("lvivska-oblast").official,"suppliers");
  String on="000000000000000000000000000000000000000000000000",wl="{\"version\":1,\"queues\":[\"1\",\"2\"],\"source\":\"a\",\"sources\":[{\"id\":\"a\",\"name\":\"A\",\"url\":\"https://a/\",\"ok\":true},{\"id\":\"b\",\"ok\":true,\"agreement\":0.6}],\"days\":{\"2026-12-12\":{\"1\":\""+on+"\",\"2\":\""+on+"\"},\"2026-12-11\":{\"1\":\"0111200000000000000000000000000000000000000000"+"11\",\"2\":\""+on+"\"}},\"updatedAt\":\"2026-12-11T10:00:00Z\",\"checkedAt\":\"2026-12-11T15:42:54Z\"}";
  Power.Schedule w1=Power.parse(wl,"1");check(Power.groups(wl).size()==2&&w1.today.date.equals("2026-12-11")&&w1.today.off.size()==2&&w1.today.off.get(0)[0]==30&&w1.today.off.get(0)[1]==150&&w1.today.off.get(1)[1]==1440&&w1.tomorrow.off.isEmpty()&&w1.tomorrow.applies(),"collected schedule parsed, switching half-hour counted as off");
  check(w1.agreement==0.6&&w1.source.equals("A")&&w1.checked>0&&Power.forDate(w1,"2026-12-13")==null,"collector source, agreement and dates");
  rejects(()->Power.parse(wl,"3"),"unknown queue rejected");rejects(()->Power.parse(wl.replace(on,"01"),"2"),"broken day rejected");
  check(Spots.dsns("22")==20&&Spots.dsns("16")==0&&Spots.dsns("9999")==0&&Spots.dsnsQuery(20,false).contains("\"rehionId\":[20]")&&Spots.dsnsQuery(20,false).contains("\"nebezpechniZonyId\":[]")&&Spots.dsnsQuery(20,true).contains("\"nebezpechniZonyId\":[8]"),"shelter register regions");
  List<Spots.Spot> dl=Spots.parseDsns("{\"data\":{\"items\":[{\"id\":58,\"shyrota\":\"50.03\",\"dovhota\":\"36.23\"},{\"id\":59,\"shyrota\":\"36.6\",\"dovhota\":\"50.0\"},{\"id\":60,\"shyrota\":\"\",\"dovhota\":\"\"}]}}");
  check(dl.size()==1&&Spots.unpack(Spots.pack(dl)).get(0).id==58,"register list: bad coordinates dropped, id kept");
  check(Spots.without(dl,dl).isEmpty()&&Spots.without(dl,new ArrayList<>()).size()==1,"occupied shelters removed from the list");
  String rec="{\"data\":{\"id\":58,\"shyrota\":\"50.03\",\"dovhota\":\"36.23\",\"nazvaVulytsi\":\"Сумська\",\"inshiRekvizytyAdresy\":\"6\",\"bezpereshkodnyyDostupId\":3,\"stanHotovnostiId\":4,\"VydVulytsi\":{\"imya\":\"Вулиця\"},\"VydSporudy\":{\"imya\":\"Сховище\"},\"NazvaNaselenohoPunktu\":{\"imya\":\"Харків\"},\"Vidhuks\":[{\"textVidhuku\":\"Зачинено\",\"yeOpratsovanyy\":false}]}}";
  Spots.Spot dr=Spots.dsnsRecord(rec);check(dr.address.equals("вулиця Сумська, 6, Харків")&&dr.title.equals("Сховище")&&(dr.flags&Spots.CLOSED)!=0,"register record: address and complaints");
  check(Spots.dsnsRecord(rec.replace("\"Сумська\"","\"Не застосовується\"")).address.equals("6, Харків"),"no-street placeholder hidden");
  check(Spots.dsnsRecord(rec.replace("DostupId\":3","DostupId\":1"))==null&&Spots.dsnsRecord(rec.replace("HotovnostiId\":4","HotovnostiId\":3"))==null&&Spots.dsnsRecord(rec.replace("\"stanHot","\"nebezpechniZonyId\":8,\"stanHot"))==null,"staff-only, not ready and occupied shelters hidden");
  check(City.curfewIn(cf,22*60)==180&&City.curfewIn(cf,90)==-210&&City.curfewIn(cf,300)==1200&&City.curfewIn(cf,0)==60,"curfew countdown");
  check(City.metroState("Метрополітен працює у звичайному режимі.")==City.METRO_NORMAL,"metro normal");
  check(City.metroState("Зміни в роботі метрополітену. Рух поїздів червоною лінією здійснюється до ст. Театральна")==City.METRO_CHANGED,"metro changes");
  check(City.metroState("Як в листопаді 1960 року відкривали київське метро")==City.METRO_UNKNOWN,"metro history post is not a status");
  String[] nd=new String[1];java.util.Map<String,City.Rate> rates=City.nbu("[{\"cc\":\"USD\",\"rate\":45.1173,\"exchangedate\":\"02.12.2026\"},{\"cc\":\"EUR\",\"rate\":49.2542,\"exchangedate\":\"02.12.2026\"},{\"cc\":\"GBP\",\"rate\":57.0,\"exchangedate\":\"02.12.2026\"}]",nd);
  City.mono("[{\"currencyCodeA\":840,\"currencyCodeB\":980,\"rateBuy\":45.04,\"rateSell\":45.4401},{\"currencyCodeA\":978,\"currencyCodeB\":840,\"rateBuy\":1.08,\"rateSell\":1.1},{\"currencyCodeA\":985,\"currencyCodeB\":980,\"rateCross\":11.2}]",rates);
  check(rates.get("USD").official==45.1173&&rates.get("USD").buy==45.04&&rates.get("USD").sell==45.4401&&"02.12.2026".equals(nd[0]),"NBU and Monobank rates");
  check(Double.isNaN(rates.get("EUR").buy)&&rates.get("PLN").sell==11.2&&!rates.containsKey("GBP"),"cross pairs ignored, cross rate kept, other codes skipped");
  check(City.money(45.1173).equals("45.12")&&City.money(Double.NaN).equals("—"),"money format");
  City.Air air=City.air("{\"current\":{\"time\":\"2026-12-02T02:00\",\"european_aqi\":41,\"pm2_5\":16.0,\"pm10\":19.2}}");
  check(air.aqi==41&&air.pm25==16.0&&City.airLevel(41)==2&&City.airLevel(15)==0&&City.airLevel(120)==5&&City.airLevel(-1)==-1,"air quality bands");
  Weather.Data w3=Weather.parse("{\"current\":{\"temperature_2m\":-7.0},\"hourly\":{\"time\":[],\"temperature_2m\":[]},\"daily\":{\"time\":[\"2026-12-02\",\"2026-12-03\"],\"temperature_2m_max\":[-3.6,-2.2],\"temperature_2m_min\":[-7.9,-6.2],\"precipitation_sum\":[0.0,0.5],\"wind_speed_10m_max\":[7.5,9.0],\"weather_code\":[3,71]}}");
  check(w3.days.size()==2&&w3.days.get(1).code==71&&City.sky(71)==5&&City.sky(3)==1&&w3.days.get(0).min==-7.9,"3-day forecast parsed");
  // 2.8: Kyiv shelters / points / pumps (format checked live 04.12.2026), national channels, route filter
  String sj="{\"type\":\"FeatureCollection\",\"features\":["
   +"{\"type\":\"Feature\",\"geometry\":{\"type\":\"Point\",\"coordinates\":[30.49801,50.52282]},\"properties\":{\"district\":\"Оболонський\",\"address\":\"вул. Героїв Дніпра\",\"type\":\"Подвійного призначення\",\"kind\":\"Підземний перехід\",\"invalid\":\"Відсутній\",\"working_time\":\"Цілодобово\",\"actual\":1}},"
   +"{\"type\":\"Feature\",\"geometry\":{\"type\":\"Point\",\"coordinates\":[30.48712,50.51455]},\"properties\":{\"district\":\"Оболонський\",\"address\":\"вул. Богатирська, 2-Б\",\"kind\":\"Підвал ОЗ\",\"working_time\":\"Укриття доступне лише для учасників освітнього процесу\",\"actual\":1}},"
   +"{\"type\":\"Feature\",\"geometry\":{\"type\":\"Point\",\"coordinates\":[30.40,50.45]},\"properties\":{\"address\":\"просп. Перемоги, 100\",\"kind\":\"Підвал\",\"invalid\":\"В наявності\",\"working_time\":\"Цілодобово\",\"actual\":1}},"
   +"{\"type\":\"Feature\",\"geometry\":{\"type\":\"Point\",\"coordinates\":[30.41,50.46]},\"properties\":{\"address\":\"старе\",\"kind\":\"Підвал\",\"actual\":0}}]}";
  List<Spots.Spot> sh=Spots.parse(sj,Spots.SHELTER);
  check(sh.size()==2&&sh.get(1).access&&!sh.get(0).access,"shelters: school-only and inactive left out, accessibility kept");
  String pj="{\"features\":[{\"geometry\":{\"coordinates\":[30.45552,50.4382]},\"properties\":{\"name_po\":\"Технічний ліцей КПІ\",\"address\":\"вул. Адама Міцкевича, 7\",\"working_time\":\"Цілодобово\",\"heater\":\"Ні\",\"generator\":\"Так\",\"charge\":\"Так\",\"water\":\"Ні\",\"internet\":\"Так\",\"cellular\":\"Ні\",\"first_aid\":\"Так\"}}]}";
  List<Spots.Spot> pts=Spots.parse(pj,Spots.POINT);check(pts.size()==1&&pts.get(0).flags==(2|4|16|64),"invincibility point amenities");
  List<Spots.Spot> all=new ArrayList<>(sh);all.addAll(pts);List<Spots.Spot> back=Spots.unpack(Spots.pack(all));
  check(back.size()==3&&back.get(2).flags==pts.get(0).flags&&back.get(0).address.equals(sh.get(0).address),"pack/unpack round trip");
  List<Spots.Spot> near=Spots.nearest(back,Spots.SHELTER,50.452,30.402,1);check(near.size()==1&&near.get(0).address.startsWith("просп. Перемоги"),"nearest shelter");
  check(Math.abs(Spots.meters(50.45,30.52,50.46,30.52)-1113)<5&&Spots.distance(1234,"m","km").equals("1.2 km")&&Spots.distance(340,"m","km").equals("340 m"),"distance");
  check(City.energy("Завтра в усіх регіонах застосовуватимуться графіки погодинних відключень")&&!City.energy("Вітаємо енергетиків з професійним святом"),"Ukrenergo filter");
  check(City.airforce("Група ударних БпЛА курсом на Київ з півночі","31")==2&&City.airforce("Загроза застосування балістики з півночі","31")==1&&City.airforce("Вітаємо з Днем Повітряних сил","31")==0,"Air Force threat filter");
  List<String> route=City.stations("Київ — Івано-Франківськ");
  check(City.rail("Поїзд №143 Київ – Івано-Франківськ затримується на 2 години",route)&&City.rail("Затримка поїздів через знеструмлення на Прикарпатті й у Франківську",City.stations("Франківськ"))&&!City.rail("Затримка поїзда до Одеси",City.stations("Львів")),"rail route filter");
  // 2.9: danger near you (unofficial channels)
  check(Danger.early("Балістика!",true,"31")&&Danger.early("БАЛІСТИКА на Київ",true,"31"),"early: ballistic for Kyiv");
  check(Danger.early("Ракети курсом на Київ з півночі",true,"31")&&!Danger.early("Ракети на Одесу",true,"31"),"early: missile needs Kyiv as the target");
  check(!Danger.early("Відбій загрози балістики",true,"31")&&!Danger.early("Ракету збито над Київщиною",true,"31"),"early: all-clear and shot-down posts ignored");
  check(Danger.early("Балістика на Харків",false,"22")&&!Danger.early("Балістика",false,"22"),"early: other regions need the region named");
  check(!Danger.early("Балістика на Харків",true,"31")&&Danger.early("Балістика на Київщину",true,"31"),"early: Kyiv ignores ballistic named for another region");
  check(Danger.near("Святошин — вибухи, працює ППО",true)&&!Danger.near("Святошин — відбій",true)&&!Danger.near("Вибухи на лівому березі",false),"near: danger words with your area");
  java.util.LinkedHashSet<String> seen=new java.util.LinkedHashSet<>();Danger.remember(seen,"a",2);Danger.remember(seen,"b",2);boolean again=Danger.remember(seen,"a",2);Danger.remember(seen,"c",2);
  check(!again&&seen.size()==2&&!seen.contains("a")&&seen.contains("c"),"seen ids are bounded");
  // heating and water filter
  check(Home.related("Через аварію на тепломережі без опалення будинки на Оболоні"),"heat outage related");
  check(Home.related("Тиск у мережах водопостачання правобережжя знижено"),"water related");
  check(!Home.related("Передайте показання лічильників гарячої води до 25 числа"),"billing reminders excluded");
  check(Home.district("Без опалення будинки на Оболоні","obolon")==1&&Home.district("Без опалення будинки на Оболоні","sviatoshyn")==-1&&Home.district("По всьому місту знижено тиск","sviatoshyn")==0,"district filter");
  check(Home.district("Солом'янський район: ремонт","solomianka")==1,"apostrophe in district name");
  // power schedule (Yasno format checked 01.12.2026)
  String pw="{\"1.1\":{\"today\":{\"slots\":[{\"start\":0,\"end\":120,\"type\":\"NotPlanned\"},{\"start\":120,\"end\":300,\"type\":\"Definite\"},{\"start\":300,\"end\":450,\"type\":\"Definite\"},{\"start\":450,\"end\":1200,\"type\":\"NotPlanned\"},{\"start\":1200,\"end\":1440,\"type\":\"Definite\"}],\"date\":\"2026-12-01T00:00:00+02:00\",\"status\":\"ScheduleApplies\"},\"tomorrow\":{\"slots\":[],\"date\":\"2026-12-02T00:00:00+02:00\",\"status\":\"WaitingForSchedule\"},\"updatedOn\":\"2026-11-30T22:30:00+00:00\"},\"10.1\":{\"today\":{\"slots\":[],\"date\":\"2026-12-01T00:00:00+02:00\",\"status\":\"ScheduleApplies\"}},\"2.1\":{\"today\":{\"slots\":[{\"start\":60,\"end\":30,\"type\":\"Definite\"}],\"date\":\"2026-12-01T00:00:00+02:00\",\"status\":\"ScheduleApplies\"}}}";
  Power.Schedule ps=Power.parse(pw,"1.1");
  check(ps.today.off.size()==2&&ps.today.off.get(0)[0]==120&&ps.today.off.get(0)[1]==450,"adjacent definite slots merged");
  check(Power.total(ps.today)==570,"total outage minutes");
  check(Power.at(ps.today,200).off&&Power.at(ps.today,200).change==450,"inside outage: next switch-on");
  check(!Power.at(ps.today,500).off&&Power.at(ps.today,500).change==1200,"power on: next outage");
  check(Power.at(ps.today,1300).off&&Power.at(ps.today,1300).change==1440,"outage to midnight");
  check(!ps.tomorrow.applies()&&ps.tomorrow.status.equals("WaitingForSchedule"),"tomorrow not published");
  check(Power.forDate(ps,"2026-12-01")==ps.today&&Power.forDate(ps,"2026-12-02")==ps.tomorrow&&Power.forDate(ps,"2026-12-03")==null,"yesterday's cache never shown as today");
  check(Power.at(Power.parse(pw,"10.1").today,600).change==-1,"no outages planned");
  check(Power.groups(pw).get(0).equals("1.1")&&Power.groups(pw).get(2).equals("10.1"),"groups sorted numerically");
  String em="{\"1.1\":{\"today\":{\"slots\":[],\"date\":\"2026-12-02T00:00:00+02:00\",\"status\":\"EmergencyShutdowns\"},\"tomorrow\":{\"slots\":[],\"date\":\"2026-12-03T00:00:00+02:00\",\"status\":\"EmergencyShutdowns\"},\"updatedOn\":\"2026-12-01T20:20:41+00:00\"}}";
  Power.Schedule es=Power.parse(em,"1.1");
  check(es.today.emergency()&&!es.today.applies()&&es.today.off.isEmpty()&&es.tomorrow.emergency(),"emergency shutdowns recognised (live format 02.12.2026)");
  check(!ps.today.emergency()&&ps.tomorrow.waiting(),"normal and waiting days are not emergency");
  rejects(()->Power.parse(pw,"99.1"),"unknown group rejected");
  rejects(()->Power.parse(pw,"2.1"),"broken slot rejected");
  if(args.length>2){String live=new String(Files.readAllBytes(Paths.get(args[2])),java.nio.charset.StandardCharsets.UTF_8);List<String> gs=Power.groups(live);check(gs.size()>=12,"live schedule has groups");for(String g:gs){Power.Schedule x=Power.parse(live,g);check(x.today!=null&&!x.today.date.isEmpty(),"live group "+g);}System.out.println("live power schedule: "+gs.size()+" groups parsed");}
  // alert history: only observed transitions, honest about unknown starts and gaps
  long t0=1_800_000_000_000L,m=60_000L;String h="";
  h=AlertHistory.record(h,0,t0);h=AlertHistory.record(h,1,t0+5*m);h=AlertHistory.record(h,1,t0+10*m);h=AlertHistory.record(h,0,t0+20*m);
  List<AlertHistory.Span> sp=AlertHistory.spans(h);
  check(sp.size()==1&&sp.get(0).start==t0+5*m&&sp.get(0).end==t0+20*m&&!sp.get(0).partial,"observed alert span");
  check(AlertHistory.stats(sp,AlertHistory.seen(h),t0,t0+30*m).total==15*m,"duration of observed span");
  String first=AlertHistory.record("",1,t0);check(AlertHistory.spans(first).get(0).partial,"alert on first observation has unknown start");
  String gap=AlertHistory.record(AlertHistory.record("",0,t0),1,t0+m);gap=AlertHistory.record(gap,0,t0+3*60*m);
  check(AlertHistory.spans(gap).get(0).end==t0+m,"after a long gap end stops at last observation");
  check(!AlertHistory.stats(AlertHistory.spans(first),AlertHistory.seen(first),t0,t0+2*60*m).active,"stale open span is not shown as ongoing");
  check(AlertHistory.record(h,1,t0).equals(h),"clock rollback ignored");
  check(AlertHistory.record(h,-1,t0+40*m).equals(h),"unknown status never recorded");
  String old=AlertHistory.record(AlertHistory.record(AlertHistory.record("",0,t0),1,t0+m),0,t0+2*m);old=AlertHistory.record(old,0,t0+8*24*60*m);
  check(AlertHistory.spans(old).isEmpty(),"history older than 7 days pruned");
  if(args.length>1)for(String channel:new String[]{"dsns_telegram","KyivCityOfficial","kyivoda","onyshchuksvitlana"}){String html=new String(Files.readAllBytes(Paths.get(args[1],"official-"+channel+".html")),java.nio.charset.StandardCharsets.UTF_8);List<Engine.Post> posts=Engine.parse(channel,html);check(!posts.isEmpty(),"official public feed "+channel);for(Engine.Post post:posts)check(post.source.equals(channel)&&post.url.startsWith("https://t.me/"+channel+"/"),"attribution "+channel);System.out.println(channel+": "+posts.size()+" original posts parsed");}System.out.println(n+" regional checks passed");
 }
}

