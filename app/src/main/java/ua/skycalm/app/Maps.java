package ua.skycalm.app;
import android.content.Context;
import java.util.Locale;

/** Web maps shown in the in-app map screen. Each one stays on its own site; links elsewhere open in the browser. */
public final class Maps {
 public static final class Entry {
  public final String key,host;public final int title,help,note;public final boolean official;
  Entry(String key,String host,int title,int help,int note,boolean official){this.key=key;this.host=host;this.title=title;this.help=help;this.note=note;this.official=official;}
  /** Page to open; language and, where the site supports it, your city's coordinates. */
  public String url(Context c){
   String lang=L.code(c);
   switch(key){
    case "shelters":return "https://www.google.com/maps/d/u/0/viewer?mid=1nv3QreO1QS5_AmRRNLHXu7u99sKJ6JRR&ll=50.4395,30.5027&z=11";
    case "shelters_ua":return Spots.DSNS;
    case "power":return "https://miyinvertor.com.ua/map";
    case "front":return "https://deepstatemap.live/"+("en".equals(lang)?"en":"");
    case "air":return "https://www.saveecobot.com/"+("en".equals(lang)?"en/":"")+"maps";
    case "radiation":return "https://www.saveecobot.com/"+("en".equals(lang)?"en/":"")+"radiation-maps";
    case "fire":return "https://www.saveecobot.com/"+("en".equals(lang)?"en/":"")+"fire-maps";
    case "wind":{double[] ll=Repo.center(Place.current(c));if(ll==null)ll=new double[]{50.45,30.52};return String.format(Locale.ROOT,"https://www.windy.com/?%.3f,%.3f,8",ll[0],ll[1]);}
    default:return "https://map.ukrainealarm.com/";
   }
  }
  /** Same site (with or without www) stays inside the screen. */
  public boolean allows(String h){return h!=null&&(h.equals(host)||h.equals("www."+host));}
 }
 public static final Entry ALERTS=new Entry("alerts","map.ukrainealarm.com",R.string.ui_158,R.string.feat_map_alert_help,R.string.ui_162,true);
 public static final Entry SHELTERS_UA=new Entry("shelters_ua","shelters.dsns.gov.ua",R.string.feat_map_shelter_title_ua,R.string.feat_map_shelter_help_ua,R.string.feat_map_shelter_note_ua,true);
 public static final Entry[] ALL={
  ALERTS,SHELTERS_UA,
  new Entry("shelters","gis.kyivcity.gov.ua",R.string.feat_map_shelter_title,R.string.feat_map_shelter_help,R.string.feat_map_shelter_note,true),
  new Entry("power","miyinvertor.com.ua",R.string.feat_map_power_title,R.string.feat_map_power_help,R.string.feat_map_power_note,false),
  new Entry("front","deepstatemap.live",R.string.feat_ds_title,R.string.feat_ds_help,R.string.feat_ds_note,false),
  new Entry("air","saveecobot.com",R.string.feat_map_air_title,R.string.feat_map_air_help,R.string.feat_map_air_note,false),
  new Entry("radiation","saveecobot.com",R.string.feat_map_rad_title,R.string.feat_map_rad_help,R.string.feat_map_rad_note,false),
  new Entry("fire","saveecobot.com",R.string.feat_map_fire_title,R.string.feat_map_fire_help,R.string.feat_map_fire_note,false),
  new Entry("wind","windy.com",R.string.feat_map_wind_title,R.string.feat_map_wind_help,R.string.feat_map_wind_note,false),
 };
 /** Drawn in the app from stored official data rather than opened as a site. */
 public static boolean local(Entry e){return "shelters".equals(e.key)||e==SHELTERS_UA;}
 public static Entry get(String key){if(key!=null)for(Entry e:ALL)if(e.key.equals(key))return e;return ALERTS;}
}
