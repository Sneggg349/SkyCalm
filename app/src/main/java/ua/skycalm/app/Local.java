package ua.skycalm.app;
import java.io.*;import java.nio.charset.StandardCharsets;import java.util.*;

/**
 * Keeps the feed about the chosen place only. A post is compared with the official list of districts and communities
 * (towns.txt, made from the same boundaries file as GPS) in all word forms. Text filter, not verification: a post that names
 * no place is hidden unless the channel writes about this very city.
 */
public final class Local {
 public static final int NONE=0,MINE=1,REGION=2,OTHER=3;
 static final class Town {String name,id,raion,oblast;int rank;String[][] words;}
 private final List<Town> towns=new ArrayList<>();private final Map<String,List<Town>> index=new HashMap<>();private final Map<String,Town> byId=new HashMap<>();

 public Local(InputStream in)throws IOException {
  try(BufferedReader r=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8))){for(String s;(s=r.readLine())!=null;){String[] f=s.split("\t");if(f.length!=5)continue;
   Town t=new Town();t.id=f[0];t.rank=Integer.parseInt(f[1]);t.oblast=f[2];t.raion=f[3];t.name=Finder.renamed(f[4]);t.words=stems(t.name);towns.add(t);byId.put(t.id,t);
   for(String x:t.words[0]){String k=x.substring(0,Math.min(3,x.length()));List<Town> l=index.get(k);if(l==null)index.put(k,l=new ArrayList<>());if(!l.contains(t))l.add(t);}}}
 }
 /** The territory lies within the selected oblast or district, and nothing smaller was selected. */
 public boolean inside(String id,List<String> selected){if(selected.isEmpty())return false;String last=selected.get(selected.size()-1);Town t=byId.get(id);if(t==null||id.equals(last))return false;return t.oblast.equals(last)||t.raion.equals(last)||("1293".equals(id)&&last.equals("124"))||("564".equals(id)&&last.equals("149"));}
 public String name(String id){Town t=byId.get(id);return t==null?null:Finder.brief(t.name);}
 private static String bare(String s){int n=s.length();while(n>3&&"аиу".indexOf(s.charAt(n-1))>=0)n--;return s.substring(0,n);}
 /** Possible stems of every word of a name. "Ірпінська територіальна громада" also gives the noun "Ірпін(ь)". */
 static String[][] stems(String name){
  boolean noun=name.startsWith("м. ");String[] parts=Finder.fold(noun?Finder.brief(name):name.replace("територіальна громада","").replace("район","")).split(" ");String[][] out=new String[parts.length][];
  for(int i=0;i<parts.length;i++){Set<String> l=new LinkedHashSet<>();String b=bare(parts[i]);
   if(!noun&&i==parts.length-1&&b.length()>5&&b.endsWith("к")&&"сцз".indexOf(b.charAt(b.length()-2))>=0){char c=b.charAt(b.length()-2);String a=b.substring(0,b.length()-2);
    if(c=='с'){l.add(a);if(a.endsWith("д")||a.endsWith("т")||a.endsWith("с"))l.add(a+"с");if(a.length()>4&&(a.endsWith("ин")||a.endsWith("ив")||a.endsWith("ан")))if(a.length()>5||a.equals("бучан"))l.add(a.substring(0,a.length()-2));}
    else if(c=='ц'){l.add(a+"ц");l.add(a+"к");}else{l.add(a+"з");l.add(a+"г");l.add(a+"ж");}}
   else{l.add(b);char c=b.charAt(b.length()-1);String a=b.substring(0,b.length()-1);if(a.length()>1){if(c=='г')l.add(a+"з");if(c=='к')l.add(a+"ц");}}
   out[i]=l.toArray(new String[0]);}
  return out;
 }
 /** Case endings after folding (see Finder.fold). */
 private static final Set<String> ENDS=new HashSet<>(Arrays.asList("","а","у","и","им","ам","ах","ами","иви","иу","иму","иги","их","ими","ий","ка","ку","ки","ци","киу","к"));
 /** Ordinary words that look like place names at the start of a sentence. */
 private static final Set<String> STOP=new HashSet<>(Arrays.asList("рівні","рівний","рівних","ровные","ровный","сума","суму","південний","південна","південного","південному","південної","південну","центральна","центральний","нова","нові","новий","новая","новые","новый","вільна","вільно","вільні","мирна","мирний","велика","великий","великі","мала","малий","червона","червоний","зелена","зелений","біла","білий","перша","перший","висока","високий","слава","перемога","воля","степова","крива","кривий","красна","береза","калина","ягідне"));
 private static final class Word {String raw,fold;boolean cap;int at,end;}
 private static List<Word> words(String text){
  List<Word> out=new ArrayList<>();int n=text.length();for(int i=0;i<n;){if(!Character.isLetter(text.charAt(i))){i++;continue;}int b=i;while(i<n&&(Character.isLetter(text.charAt(i))||("'’ʼ`".indexOf(text.charAt(i))>=0&&i+1<n&&Character.isLetter(text.charAt(i+1)))))i++;
   Word w=new Word();w.at=b;w.end=i;String s=text.substring(b,i);w.raw=s.toLowerCase(Locale.ROOT);w.fold=Finder.fold(s);if(w.fold.startsWith("никилаив"))w.fold="м"+w.fold.substring(1);else if(w.fold.startsWith("каминск"))w.fold="кам"+w.fold.substring(4); // Russian spelling
   w.cap=Character.isUpperCase(s.charAt(0));if(!w.fold.isEmpty())out.add(w);}
  return out;
 }
 private static boolean fits(String[] stems,String w){
  for(String s:stems)if(w.startsWith(s)){String r=w.substring(s.length());if(ENDS.contains(r)||r.startsWith("ск")||(s.endsWith("с")&&r.startsWith("к")))return true;}
  return false;
 }
 private static boolean at(Town t,String text,List<Word> l,int i){
  if(i+t.words.length>l.size())return false;for(int k=0;k<t.words.length;k++)if(!fits(t.words[k],l.get(i+k).fold))return false;
  if(t.rank==2&&!l.get(i+t.words.length-1).raw.matches(".*[\u0441\u0446\u0437]\u044c?\u043a.*"))return false; // a district is named by its adjective
  if(t.words.length==1){Word w=l.get(i);if(STOP.contains(w.raw))return false;
   if(t.id.equals("332")){ // the city, not the river
    if(w.raw.equals("дніпром")||w.raw.equals("днепром"))return false;if(i>0&&(l.get(i-1).raw.startsWith("берег")||l.get(i-1).raw.startsWith("берез")))return false;
    if(w.end<text.length()&&text.charAt(w.end)=='-'&&i+1<l.size()&&l.get(i+1).raw.startsWith("буз"))return false;}}
  return true;
 }
 /** Districts, neighbourhoods and the nearest suburbs people name when something flies at Kyiv. */
 private static final String[] KYIV={"київ","києв","киев","киів","столиц","kyiv","святошин","нивк","борщаг","академміст","академгород","білич","белич","оболон","троєщ","троещ","позняк","осокорк","нижні сад","печерськ","печерск","подол","подiл","поділ","голосіїв","голосеев","дарниц","соломянк","соломенк","шулявк","лукянів","лукьянов","сирец","сирц","виноградар","теремк","видубич","выдубич","жулян","русанів","русанов","лівобереж","левобереж","воскресен","березняк","корчуват","пирогов","конча","феофан","деміїв","демеев","куренів","куренев","пуща","бортнич","караваєв","караваев","телич","батиєв","мінський масив","лісовий масив","харківський масив","чапаєвк","житомирськ","хрещатик","крещатик","хотів","чабан","коцюбин","софіївськ","крюківщ","гатн"};
 static boolean kyiv(String text){String t=(" "+String.join(" ",Regions.words(text))).replaceAll(" (київщ|киевщ)\\p{L}*| (київськ|киевск)\\p{L}* обл"," ");for(String s:KYIV)if(t.contains(" "+s))return true;return false;}

 /** Parts of other large cities, by community id: monitors and authorities often name only the district. */
 private static final Map<String,String[]> PARTS=new HashMap<>();
 static{
  PARTS.put("1293",new String[]{"салтівк","салтівськ","салтовк","салтовск","холодногірськ","холодногорск","холодна гора","холодная гора","немишлян","немышлян","індустріальн район","індустріальному район","індустріальний район","основянськ","основянск","новобаварськ","новобаварск","шевченківському район","шевченківський район","слобідський район","слобідському район","київському район","київський район","киевском район","алексіївк","олексіївк","алексеевк","рогань","пятихатк","журавлівк","павлове поле","павлово поле","хтз","сортувальн"});
  PARTS.put("964",new String[]{"молдаванк","молдованк","слободк","слобідк","пересип","поскот","хаджибе","черемушк","черьомушк","таїров","таиров","аркаді","аркади","фонтан","малиновськ","малиновск","ланжерон","київському район","київський район","киевский район","приморський район","приморському район","приморский район","лузанівк","лузановк","куяльник"});
  PARTS.put("332",new String[]{"самарськ","самарск","придніпровськ","приднепровск","придніпр","тополь","тополі","парус","ігрен","игрень","чечелівськ","чечеловск","амур","індустріальний район","індустріальному район","новокодацьк","новокодацк","соборний район","соборному район","шевченківський район","шевченківському район","центральному район","лівобережн","нижньодніпровськ","красний камінь","сокіл","таромськ"});
  PARTS.put("564",new String[]{"шевченківський район","шевченківському район","бабурк","хортиц","космічн","космическ","заводський район","заводському район","комунарськ","олександрівський район","олександрівському район","вознесенівськ","дніпровський район","дніпровському район","бородінськ","павло кічкас","осипенківськ","правий берег","південний мкр","піски"});
  PARTS.put("845",new String[]{"личаків","сихів","сихов","франківський район","франківському район","залізничний район","залізничному район","шевченківський район","шевченківському район","галицький район","рясне","левандівк","винник","брюхович","рудне","збоїщ","замарстин"});
 }
 private static boolean part(String text,String id){String[] l=PARTS.get(id);if(l==null)return false;String t=" "+String.join(" ",Regions.words(text));for(String s:l)if(t.contains(" "+s))return true;return false;}
 /** What a text is about, seen from the place with these ids (oblast, district, community) in this oblast. */
 public int scope(String text,List<String> ids,String state,boolean suburbs){
  String last=ids.isEmpty()?"":ids.get(ids.size()-1);boolean cap=state.equals("31"),city=cap&&kyiv(text),part=part(text,last),raion=false,other=false;List<Word> l=words(text);
  for(int i=0;i<l.size();i++){Word w=l.get(i);List<Town> found=index.get(w.fold.substring(0,Math.min(3,w.fold.length())));if(found==null)continue;
   for(Town t:found){if(!at(t,text,l,i))continue;
    if(t.id.equals(last)||t.raion.equals(last)||t.oblast.equals(last)){city=true;continue;}
    if(t.rank==2&&ids.contains(t.id)){raion=true;continue;}
    if(!w.cap||(cap&&suburbs&&t.oblast.equals("14")))continue;other=true;}}
  if(city)return MINE;boolean far=false;for(String id:Regions.ids())if(!id.equals(state)&&!(id.equals("14")&&cap)&&!(id.equals("31")&&state.equals("14"))&&Regions.mentions(id,text))far=true;
  if(part){boolean foreign=false;for(String id:Regions.ids())if(!id.equals(state)&&!id.equals("14")&&!id.equals("31")&&Regions.mentions(id,text))foreign=true;if(!foreign||Regions.mentions(state,text))return MINE;}
  if(state.equals("14"))for(Word w:l)if(w.raw.matches("київ|києв[іау]|києвом|киев|киеве|киева"))far=true; // the capital is another place for its oblast
  if(raion&&!far)return MINE;if(other||far)return OTHER;return Regions.mentions(state,text)||(cap&&Regions.mentions("14",text))?REGION:NONE;
 }
 /** Long round-ups cover the whole country: leaves only the parts that are not about somewhere else. */
 public String excerpt(String text,List<String> ids,String state){
  String[] lines=text.split("\n");if(lines.length<3)return text;List<List<String>> blocks=new ArrayList<>();List<String> now=new ArrayList<>();blocks.add(now);
  boolean gap=false;for(String raw:lines){String s=raw.trim();if(s.isEmpty()){gap=true;continue;}boolean item=s.startsWith("\u2192"),head=s.endsWith(":")&&!item;
   if((head||(gap&&!item))&&!now.isEmpty())blocks.add(now=new ArrayList<>());gap=false;now.add(s);}
  List<String> out=new ArrayList<>();boolean cut=false;
  for(List<String> b:blocks){if(b.isEmpty())continue;boolean list=false;for(String s:b)list|=s.startsWith("\u2192");
   if(!list){if(scope(String.join("\n",b),ids,state,false)==OTHER)cut=true;else out.add(String.join("\n",b));continue;}
   // Round-up: a heading with the oblast and one line per town. "Р-н" after a town keeps its meaning only under its heading.
   List<String> head=new ArrayList<>(),keep=new ArrayList<>();for(String s:b)(s.startsWith("\u2192")?keep:head).add(s);int h=scope(String.join("\n",head),ids,state,false),all=keep.size();
   for(Iterator<String> it=keep.iterator();it.hasNext();){int x=scope(it.next(),ids,state,false);if(x!=MINE&&(h==OTHER||x==OTHER))it.remove();}
   if(keep.size()<all)cut=true;if(keep.isEmpty())continue;out.add((head.isEmpty()?"":String.join("\n",head)+"\n")+String.join("\n",keep));}
  if(!cut)return text;boolean words=false;for(Iterator<String> it=out.iterator();it.hasNext();){String s=it.next();if(!s.matches("(?s).*\\p{L}.*"))it.remove();else words=true;}
  return words?String.join("\n",out)+"\n\u2026":"";
 }
 /** Channels that write about one city only, so a post without any place name is about it too. */
 private static final Map<String,String> OWN=new HashMap<>();
 static{String[] m={"kyiv_nebo","31","dnipromonitor","332","radar_zp","564","lvivradar","845","odessa_infonews","964"};for(int i=0;i<m.length;i+=2)OWN.put(m[i],m[i+1]);}
 static boolean news(String channel){return channel.toLowerCase(Locale.ROOT).startsWith("suspilne")||Regions.official(channel);}
 /** The posts of a channel that concern the place, long round-ups cut down to it. */
 public List<Engine.Post> feed(String channel,List<Engine.Post> posts,List<String> ids,String state){
  List<Engine.Post> out=new ArrayList<>();boolean own=ids.contains(OWN.get(channel.toLowerCase(Locale.ROOT)));
  for(Engine.Post p:posts){String t=excerpt(p.text.replaceAll("\\s*\u00ab\u041d\u0430\u0433\u043b\u044f\u0434\u0430\u0447[^\n]*",""),ids,state).replaceAll("\\n[^\\n|]*\\|[^\\n|]*\\|[^\\n]*$","").trim();if(t.isEmpty())continue;int s=scope(t.replaceAll("\u0421\u0443\u0441\u043f\u0456\u043b\u044c\u043d\\p{L}* \\p{Lu}\\p{L}+","\u0421\u0443\u0441\u043f\u0456\u043b\u044c\u043d\u0435"),ids,state,own);if(s==MINE||(s==REGION&&!news(channel))||(s==NONE&&own&&!p.text.contains("monobank")))out.add(t.equals(p.text)?p:new Engine.Post(p.source,p.id,t,p.time));}
  return out;
 }
 private static final Map<String,String> RADAR=new HashMap<>(),PRESS=new HashMap<>();
 static{
  String[] r={"332","dnipromonitor","564","radar_zp","845","lvivradar","22","kharkivlife","18","odessa_infonews","20","sumy_radar","24","cherkasy_radar","23","kherson_monitoring","19","poltava_monitor","14","monitorwarr"};for(int i=0;i<r.length;i+=2)RADAR.put(r[i],r[i+1]);
  String[] p={"18","suspilneodesa","12","suspilnezaporizhzhya","27","suspilnelviv","19","suspilnepoltava","20","suspilnesumy","25","suspilnechernihiv","10","suspilnezhytomyr","5","suspilnerivne","3","suspilnekhmelnytskyi","21","suspilneternopil","24","suspilnecherkasy","15","suspilnekropyvnytskyi","17","suspilnemykolaiv","23","suspilnekherson","9","dneproperatyv","28","suspilnedonbas","11","suspilne_uzhhorod"};for(int i=0;i<p.length;i+=2)PRESS.put(p[i],p[i+1]);
 }
 /** Default channels for a place: local radar if there is one, local news, a nationwide monitor sorted by oblast, the Air Force. Checked live on 16.12.2026. */
 public static String[] channels(List<String> ids,String state){
  if(state.equals("31")){return new String[]{Engine.DEFAULT_CHANNELS[0],Engine.DEFAULT_CHANNELS[1],"monitorwarr"};}List<String> l=new ArrayList<>();String radar=ids.isEmpty()?null:RADAR.get(ids.get(ids.size()-1));if(radar==null)radar=RADAR.get(state);if(radar!=null)l.add(radar);
  String press=PRESS.get(state);if(press==null&&Regions.channels(state).length>0)press=Regions.channels(state)[0];if(press!=null)l.add(press);l.add("povitryanatrivogaaa");l.add(City.AIRFORCE);return l.toArray(new String[0]);
 }
}
