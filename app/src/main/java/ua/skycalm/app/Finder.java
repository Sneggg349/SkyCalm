package ua.skycalm.app;
import java.util.*;

/**
 * Offline search over the official list of oblasts, districts and communities. Ukrainian, Russian and Latin spellings are folded
 * to one form, so "Харьков", "Харків" and "Kharkiv" find the same place. Villages are not in the list, only their communities.
 */
public final class Finder {
 public static final class Hit {public final List<GeoIndex.Region> chain=new ArrayList<>();
  public GeoIndex.Region last(){return chain.get(chain.size()-1);}
  public String title(){return brief(last().name);}
  public String parents(){List<String> l=new ArrayList<>();for(int i=0;i<chain.size()-1;i++)l.add(renamed(chain.get(i).name));return String.join(" · ",l);}}
 /** Official names changed after the boundary file was made; people search for and expect the new ones. */
 private static final String[] NEW={"м. Новоград-Волинський","м. Звягель","Новоград-Волинськ","Звягельськ","Червоноградськ","Шептицьк","Червоноград","Шептицький","Красноградськ","Берестинськ","Красноград","Берестин","Сєвєродонецьк","Сіверськодонецьк","м. Новомосковськ","м. Самар","Новомосковськ","Самарівськ","Володимир-Волинськ","Володимирськ"};
 public static String renamed(String name){for(int i=0;i<NEW.length;i+=2)name=name.replace(NEW[i],NEW[i+1]);return name;}
 /** "м. Львів та Львівська територіальна громада" -> "Львів". */
 public static String brief(String name){name=renamed(name);if(name.startsWith("м. ")){int i=name.indexOf(" та ");return i>0?name.substring(3,i):name.substring(3);}return name.replace("територіальна громада","громада");}
 private static final String[] LATIN={"shch","щ","zh","ж","kh","х","ts","ц","ch","ч","sh","ш","ya","а","ia","а","yu","у","iu","у","a","а","b","б","v","в","w","в","h","г","g","г","d","д","e","и","z","з","y","и","i","и","k","к","l","л","m","м","n","н","o","и","p","п","r","р","s","с","t","т","u","у","f","ф","c","к","j","и"};
 /** Vowels that alternate between the languages (і/о/е/и) become one letter, soft signs go, doubled letters collapse. */
 static String fold(String s){
  String t=s.toLowerCase(Locale.ROOT).trim();for(int i=0;i<LATIN.length;i+=2)t=t.replace(LATIN[i],LATIN[i+1]);
  StringBuilder b=new StringBuilder();for(char ch:t.toCharArray()){char x="іїыеєэёой".indexOf(ch)>=0?'и':ch=='я'?'а':ch=='ю'?'у':ch=='ґ'?'г':ch;if("ьъ'’ʼ`".indexOf(x)>=0)continue;if(!Character.isLetter(x))x=' ';if(b.length()>0&&b.charAt(b.length()-1)==x)continue;b.append(x);}
  return b.toString().trim();}
 /** Names that differ between the languages or were changed, as people still type them. */
 private static final Map<String,String> OTHER=new HashMap<>();
 static{String[] m={"николаев","миколаїв","каменское","кам'янське","днепропетровск","дніпро","днепродзержинск","кам'янське","кировоград","кропивницький","червоноград","шептицький","новомосковск","самар","новоград волинський","звягель","красноград","берестин","северодонецк","сіверськодонецьк"};for(int i=0;i<m.length;i+=2)OTHER.put(fold(m[i]),fold(m[i+1]));}
 private static String stem(String w){int n=w.length();while(n>3&&"аиу".indexOf(w.charAt(n-1))>=0)n--;return w.substring(0,n);}
 public static List<Hit> search(GeoIndex geo,String query,int limit){
  String q=fold(query);if(OTHER.containsKey(q))q=OTHER.get(q);List<Hit> out=new ArrayList<>();if(q.length()<2)return out;String[] words=q.split(" ");
  List<Object[]> found=new ArrayList<>();for(GeoIndex.Region r:geo.all()){
   String[] have=fold(renamed(r.name).replace("територіальна громада","").replace("м. ","")).split(" ");int score=0;boolean all=true;
   for(int i=0;i<words.length&&all;i++){int best=9;for(String h:have){if(h.equals(words[i]))best=Math.min(best,0);else if(h.startsWith(words[i]))best=Math.min(best,1);else if(words[i].length()>3&&h.startsWith(stem(words[i])))best=Math.min(best,2);}if(best==9)all=false;else score+=best;}
   if(all)found.add(new Object[]{score*10+Math.max(0,fold(brief(r.name).replace("громада","")).split(" ").length-words.length)*5+(r.name.startsWith("м. ")?0:r.rank==3?2:r.rank==1?3:4),r});}
  found.sort((a,b)->{int x=Integer.compare((Integer)a[0],(Integer)b[0]);return x!=0?x:((GeoIndex.Region)a[1]).name.compareTo(((GeoIndex.Region)b[1]).name);});
  for(Object[] f:found){if(out.size()==limit)break;Hit h=new Hit();h.chain.addAll(geo.chain((GeoIndex.Region)f[1]));out.add(h);}
  return out;
 }
}
