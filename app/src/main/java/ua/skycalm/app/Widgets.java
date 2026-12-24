package ua.skycalm.app;
import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;
import java.util.*;

/**
 * Extra home-screen widgets. Each draws a picture from the same views the app uses (hour grid, map) into a bitmap,
 * in the widget theme, so the widget looks like the app. Unknown or stale data is said in words, never shown as calm.
 */
public final class Widgets {
 public static class PowerWidget extends AppWidgetProvider {
  @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){RefreshJob.schedule(c);SkyWidget.render(c);RefreshJob.once(c);}
  @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle o){SkyWidget.render(c);}
 }
 public static class MapWidget extends AppWidgetProvider {
  @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){RefreshJob.schedule(c);SkyWidget.render(c);RefreshJob.once(c);}
  @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle o){SkyWidget.render(c);}
 }
 public static class HomeWidget extends AppWidgetProvider {
  @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle o){SkyWidget.render(c);}
  @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){RefreshJob.schedule(c);SkyWidget.render(c);RefreshJob.once(c);}
 }
 public static class ComboWidget extends AppWidgetProvider {
  @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){RefreshJob.schedule(c);SkyWidget.render(c);RefreshJob.once(c);}
  @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle o){SkyWidget.render(c);}
 }
 private static final android.util.LruCache<String,Bitmap> skies=new android.util.LruCache<>(6);
 /**
  * The sky over the chosen city as a still picture. `cut` shows the right part of a wide view, for tall panels.
  * Corners: 1 top, 2 left. Kept for ten minutes, because widgets are redrawn on every status check.
  */
 static Bitmap sky(Context c,int state,int wDp,int hDp,int corners,boolean cut){
  float d=c.getResources().getDisplayMetrics().density,k=Math.min(1,1000/(wDp*d));int w=Math.max(1,Math.round(wDp*d*k)),h=Math.max(1,Math.round(hDp*d*k));SkyScene s=SkyScene.now(c);
  String key=s.region+"/"+s.weather+"/"+s.dark+"/"+state+"/"+w+"/"+h+"/"+corners+"/"+System.currentTimeMillis()/600_000L;Bitmap was=skies.get(key);if(was!=null)return was;
  int full=cut?Math.max(w,Math.round(h*1.6f)):w,from=Math.round((full-w)*.82f);if(cut)s.crop(from,w);s.still(state);Bitmap raw=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888),out=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
  s.measure(View.MeasureSpec.makeMeasureSpec(full,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));s.layout(0,0,full,h);Canvas g=new Canvas(raw);g.translate(-from,0);s.draw(g);
  Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setShader(new BitmapShader(raw,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP));float r=24*d*k;Path path=new Path();path.addRoundRect(0,0,w,h,corners==1?new float[]{r,r,r,r,0,0,0,0}:new float[]{r,r,0,0,0,0,r,r},Path.Direction.CW);new Canvas(out).drawPath(path,p);raw.recycle();
  skies.put(key,out);return out;
 }
 static int skyState(Repo.Snapshot s){return !s.valid()?SkyScene.UNKNOWN:s.state==1?SkyScene.ALERT:SkyScene.CALM;}
 /** Today's outages as one thin day line, or null when there is no schedule to draw. Call with the widget palette applied. */
 static Bitmap bar(Context c,int width){
  java.time.ZonedDateTime k=PowerInfo.now();Power.Day d=Power.forDate(PowerInfo.plan(c),k.toLocalDate().toString());if(d==null||!d.applies())return null;
  return draw(new Glass.PowerBar(c,d.off,k.getHour()*60+k.getMinute(),Glass.GOLD_FILL),width,Math.round(10*c.getResources().getDisplayMetrics().density));
 }
 /** The day line with hour marks below. */
 static Bitmap hours(Context c,List<int[]> off,int minute,int width){
  float d=c.getResources().getDisplayMetrics().density;Bitmap b=Bitmap.createBitmap(width,Math.round(30*d),Bitmap.Config.ARGB_8888);Canvas g=new Canvas(b);g.drawBitmap(draw(new Glass.PowerBar(c,off,minute,Glass.GOLD),width,Math.round(12*d)),0,0,null);
  Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setTextSize(11*d);p.setColor(Glass.MUTED);for(int i=0;i<5;i++){p.setTextAlign(i==0?Paint.Align.LEFT:i==4?Paint.Align.RIGHT:Paint.Align.CENTER);g.drawText(i*6+":00",width*i/4f,27*d,p);}return b;
 }
 static int[] ids(Context c,Class<?> k){try{return AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c,k));}catch(Exception e){return new int[0];}}
 public static boolean mapShown(Context c){return ids(c,MapWidget.class).length>0;}
 public static boolean weatherShown(Context c){return homeShown(c)||ids(c,ComboWidget.class).length+ids(c,SkyWidget.class).length>0;}
 public static boolean homeShown(Context c){return ids(c,HomeWidget.class).length>0;}
 public static boolean any(Context c){return ids(c,PowerWidget.class).length+ids(c,MapWidget.class).length+ids(c,ComboWidget.class).length+ids(c,HomeWidget.class).length>0;}

 static Bitmap draw(View v,int width){
  v.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
  int h=Math.max(1,v.getMeasuredHeight());v.layout(0,0,width,h);Bitmap b=Bitmap.createBitmap(width,h,Bitmap.Config.ARGB_8888);v.draw(new Canvas(b));return b;
 }
 static Bitmap draw(View v,int width,int height){
  v.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY));
  v.layout(0,0,width,height);Bitmap b=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);v.draw(new Canvas(b));return b;
 }
 /** Inner width in pixels for a widget, from its reported size; capped to keep RemoteViews bitmaps small. */
 static int width(Context c,AppWidgetManager m,int id,int fallbackDp){
  Bundle o=m.getAppWidgetOptions(id);int dp=o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,fallbackDp);if(dp<=0)dp=fallbackDp;
  float d=c.getResources().getDisplayMetrics().density;return Math.max(120,Math.min(1000,Math.round((dp-32)*d)));
 }
 static int height(Context c,AppWidgetManager m,int id,int fallbackDp){
  Bundle o=m.getAppWidgetOptions(id);int dp=o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,fallbackDp);if(dp<=0)dp=fallbackDp;return dp;
 }
 static PendingIntent open(Context c,int code){return PendingIntent.getActivity(c,code,new Intent(c,MainActivity.class).putExtra("refresh",true),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}

 /** Called from SkyWidget.render on every refresh. */
 static void render(Context c,AppWidgetManager m,Repo.Snapshot s,long now){
  int[] power=ids(c,PowerWidget.class),map=ids(c,MapWidget.class),combo=ids(c,ComboWidget.class),home=ids(c,HomeWidget.class);if(power.length+map.length+combo.length+home.length==0)return;
  boolean light=SkyWidget.light(c);Context lc=L.context(c);
  try{
   Glass.applyKey(light?"light":"night");
   for(int id:power)m.updateAppWidget(id,power(lc,c,m,id,light,now));
   for(int id:combo)m.updateAppWidget(id,combo(lc,c,m,id,s,light,now));
   for(int id:home)m.updateAppWidget(id,home(lc,c,m,id,s,light,now));
   if(map.length>0){if(AlertMap.shapes()==null)AlertMap.load(c,()->SkyWidget.render(c));for(int id:map)m.updateAppWidget(id,map(lc,c,m,id,light,now));}
  }finally{Glass.apply(c);}
 }
 /** Real size in dp, portrait. */
 static int widthDp(AppWidgetManager m,int id,int fallback){int dp=m.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,fallback);return dp<=0?fallback:Math.min(dp,900);}
 static int heightDp(AppWidgetManager m,int id,int fallback){int dp=m.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,fallback);return dp<=0?fallback:Math.min(dp,900);}
 /** What the status rests on, in one line: cause and start during an alert, the last known alert when the source is silent. */
 static String under(Context lc,Context c,Repo.Snapshot s,boolean brief){
  if(s.valid())return s.state!=1?s.provider(lc):String.format(Locale.ROOT,L.s(lc,R.string.feat_w_since),Engine.clock(StatusNotifications.start(c,s,new boolean[1])).substring(6,11))+(s.causes.isEmpty()||s.causes.equals("ballistic")?"":" · "+L.causes(lc,s.causes));
  if(MainActivity.lost(s))return String.format(Locale.ROOT,L.s(lc,brief?R.string.feat_w_was:R.string.feat_lost_alert),Engine.clock(s.checked).substring(6,11));
  return L.s(lc,R.string.ui_078);
 }
 static int accent(Repo.Snapshot s,boolean light){return s.valid()&&s.state==1||MainActivity.lost(s)?(light?0xffc0262d:0xfff06a6e):s.valid()&&!s.caution()?(light?0xff15803d:0xff4cc38a):gold(light);}
 /** The dot is amber while the source is silent, as in the app; the text says what was last known. */
 static int dot(Repo.Snapshot s,boolean light){return MainActivity.lost(s)?gold(light):accent(s,light);}
 static PendingIntent shelter(Context c){return PendingIntent.getActivity(c,66,new Intent(c,MainActivity.class).setAction("ua.skycalm.app.SHELTER"),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 static void age(Context lc,RemoteViews v,int id,Repo.Snapshot s,long now,int color){
  boolean age=s.checked>0&&now>=s.checked;v.setViewVisibility(id,age?View.VISIBLE:View.GONE);v.setTextColor(id,color);if(age){v.setChronometer(id,SystemClock.elapsedRealtime(),null,false);v.setTextViewText(id,String.format(Locale.ROOT,L.s(lc,R.string.feat_w_at),Engine.clock(s.checked).substring(6,11)));}}
 static int ink(boolean light){return light?0xff111827:0xffeef0f5;}
 static int muted(boolean light){return light?0xff4b5565:0xffa3a9b8;}
 static int gold(boolean light){return light?0xff8a5a00:0xfff5b94b;}

 /** Power: state line, next change and the 24-hour grid. */
 static RemoteViews power(Context lc,Context c,AppWidgetManager m,int id,boolean light,long now){
  RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget_power);
  v.setInt(R.id.pw_root,"setBackgroundResource",SkyWidget.background(c,false,light));v.setOnClickPendingIntent(R.id.pw_root,open(c,61));
  String group=PowerInfo.group(c);v.setTextColor(R.id.pw_title,muted(light));v.setInt(R.id.pw_icon,"setColorFilter",muted(light));v.setTextColor(R.id.pw_state,ink(light));v.setTextColor(R.id.pw_sub,muted(light));
  if(group==null){v.setTextViewText(R.id.pw_title,L.s(lc,R.string.feat_power_title));v.setTextViewText(R.id.pw_state,L.s(lc,R.string.feat_w_power_none));v.setTextViewText(R.id.pw_sub,"");v.setViewVisibility(R.id.pw_grid,View.GONE);return v;}
  v.setTextViewText(R.id.pw_title,String.format(Locale.ROOT,L.s(lc,R.string.feat_w_power_title),group));
  Power.Schedule sch=PowerInfo.plan(c);java.time.ZonedDateTime k=PowerInfo.now();Power.Day d=Power.forDate(sch,k.toLocalDate().toString());int minute=k.getHour()*60+k.getMinute();
  if(d==null){v.setTextViewText(R.id.pw_state,L.s(lc,R.string.ui_040));v.setTextColor(R.id.pw_state,gold(light));v.setTextViewText(R.id.pw_sub,L.s(lc,R.string.feat_power_failed));v.setViewVisibility(R.id.pw_grid,View.GONE);return v;}
  PowerInfo.Info info=PowerInfo.get(c);
  if(d.emergency()){v.setTextViewText(R.id.pw_state,L.s(lc,R.string.feat_power_emergency_title));v.setTextColor(R.id.pw_state,gold(light));v.setTextViewText(R.id.pw_sub,L.s(lc,R.string.feat_power_emergency_day));}
  else if(info!=null){v.setTextViewText(R.id.pw_state,L.s(lc,info.off?R.string.feat_power_off_now:R.string.feat_power_on_now));v.setTextColor(R.id.pw_state,info.off?gold(light):ink(light));v.setTextViewText(R.id.pw_sub,info.change<0?PowerInfo.line(lc,info):String.format(Locale.ROOT,L.s(lc,info.off?R.string.feat_w_next_on:R.string.feat_w_next_off),(info.nextDay?L.s(lc,R.string.feat_power_tomorrow).toLowerCase(Locale.ROOT)+", ":"")+Power.hm(info.change)));}
  else{v.setTextViewText(R.id.pw_state,d.waiting()?L.s(lc,R.string.feat_power_waiting):String.format(Locale.ROOT,L.s(lc,R.string.feat_power_status),d.status));v.setTextViewText(R.id.pw_sub,"");}
  if(d.applies()||d.emergency()){v.setViewVisibility(R.id.pw_grid,View.VISIBLE);Bitmap grid=draw(new Glass.PowerGrid(c,d.off,minute,d.emergency()),width(c,m,id,250));float den=c.getResources().getDisplayMetrics().density,fs=c.getResources().getConfiguration().fontScale;
   // A cut grid would hide the evening, so a low widget gets the day line with hours instead.
   if(grid.getHeight()/den>heightDp(m,id,160)-94-17*fs&&d.applies())grid=hours(c,d.off,minute,width(c,m,id,250));v.setImageViewBitmap(R.id.pw_grid,grid);}
  else v.setViewVisibility(R.id.pw_grid,View.GONE);
  return v;
 }

 /** Alert + power in one: the sky over the city on the left, status and the day line on the right. */
 static RemoteViews combo(Context lc,Context c,AppWidgetManager m,int id,Repo.Snapshot s,boolean light,long now){
  RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget_combo);boolean valid=s.valid(),alert=valid&&s.state==1,urgent=alert||MainActivity.lost(s);int w=widthDp(m,id,250),h=heightDp(m,id,160),accent=accent(s,light);boolean panel=w>=230;
  v.setInt(R.id.cw_root,"setBackgroundResource",SkyWidget.background(c,alert,light));v.setOnClickPendingIntent(R.id.cw_root,open(c,62));
  v.setViewVisibility(R.id.cw_panel,panel?View.VISIBLE:View.GONE);if(panel)v.setImageViewBitmap(R.id.cw_sky,sky(c,skyState(s),104,h,2,true));
  String place=Place.current(c).label();v.setTextViewText(R.id.cw_place,place);v.setInt(R.id.cw_dot,"setColorFilter",dot(s,light));v.setTextColor(R.id.cw_status,ink(light));v.setTextColor(R.id.cw_sub,urgent?accent:muted(light));
  v.setTextViewText(R.id.cw_status,SkyWidget.word(lc,s,now));v.setTextViewText(R.id.cw_sub,(panel||MainActivity.lost(s)?"":place+" · ")+under(lc,c,s,!panel));age(lc,v,R.id.cw_age,s,now,muted(light));
  v.setViewVisibility(R.id.cw_shelter,urgent&&h>=130?View.VISIBLE:View.GONE);SkyWidget.shelter(lc,c,v,R.id.cw_shelter,light);
  PowerInfo.Info info=PowerInfo.get(c);String line=urgent?null:PowerInfo.line(lc,info);v.setViewVisibility(R.id.cw_power,line==null?View.GONE:View.VISIBLE);
  if(line!=null){v.setTextViewText(R.id.cw_power,line);v.setTextColor(R.id.cw_power,info.off||info.emergency?gold(light):ink(light));}
  Bitmap bar=urgent?null:bar(c,Math.max(120,Math.round((w-(panel?104:0)-32)*c.getResources().getDisplayMetrics().density)));v.setViewVisibility(R.id.cw_grid,bar==null?View.GONE:View.VISIBLE);if(bar!=null)v.setImageViewBitmap(R.id.cw_grid,bar);
  return v;
 }

 /** Home: the temperature in the real sky, then power today, curfew and official rates. */
 static RemoteViews home(Context lc,Context c,AppWidgetManager m,int id,Repo.Snapshot s,boolean light,long now){
  RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget_home);Place place=Place.current(c);android.content.SharedPreferences p=Repo.prefs(c);
  v.setInt(R.id.hw_root,"setBackgroundResource",SkyWidget.background(c,false,light));v.setOnClickPendingIntent(R.id.hw_root,open(c,64));
  v.setImageViewBitmap(R.id.hw_picture,sky(c,skyState(s),120,heightDp(m,id,160),2,true));v.setTextViewText(R.id.hw_place,place.label());
  Weather.Data w=null;try{String b=p.getString("weatherBody","");if(!b.isEmpty()&&place.key.equals(p.getString("weatherKey","")))w=Weather.parse(b);}catch(Exception ignored){}
  if(now-p.getLong("weatherFetched",0)>=3*3600_000L)w=null;
  v.setTextViewText(R.id.hw_temp,w==null?"—":Weather.deg(w.now));int code=w==null||w.code<0?-1:City.sky(w.code);v.setTextViewText(R.id.hw_sky,s.valid()&&s.state==1?SkyWidget.word(lc,s,now):MainActivity.lost(s)?under(lc,c,s,true):!s.valid()?L.s(lc,R.string.feat_w_unknown):code<0?"":L.s(lc,MainActivity.SKY[code]));
  for(int x:new int[]{R.id.hw_range,R.id.hw_curfew,R.id.hw_rate})v.setTextColor(x,ink(light));for(int x:new int[]{R.id.hw_i_range,R.id.hw_i_power,R.id.hw_i_curfew,R.id.hw_i_rate})v.setInt(x,"setColorFilter",muted(light));
  Weather.Day day=w==null||w.days.isEmpty()?null:w.days.get(0);boolean range=heightDp(m,id,160)>=150&&day!=null&&!Double.isNaN(day.min)&&!Double.isNaN(day.max);v.setViewVisibility(R.id.hw_r_range,range?View.VISIBLE:View.GONE);
  if(range)v.setTextViewText(R.id.hw_range,String.format(Locale.ROOT,L.s(lc,R.string.feat_w_range),Weather.deg(day.min),Weather.deg(day.max)));
  PowerInfo.Info pi=null;try{pi=PowerInfo.get(c);}catch(Exception ignored){}String pl=PowerInfo.line(lc,pi);
  v.setViewVisibility(R.id.hw_r_power,pl==null?View.GONE:View.VISIBLE);if(pl!=null){v.setTextViewText(R.id.hw_power,pl);v.setTextColor(R.id.hw_power,pi.off||pi.emergency?gold(light):ink(light));}
  City.Curfew cf=City.curfew(place.stateId,place.ids,place.names);int[] rule=cf==null?null:cf.rule;v.setViewVisibility(R.id.hw_r_curfew,rule==null?View.GONE:View.VISIBLE);
  if(rule!=null){java.time.ZonedDateTime k=PowerInfo.now();int in=City.curfewIn(rule,k.getHour()*60+k.getMinute());v.setTextViewText(R.id.hw_curfew,L.s(lc,R.string.feat_glance_curfew)+" "+Power.hm(rule[0])+"–"+Power.hm(rule[1])+(cf.varies?" · "+L.s(lc,R.string.feat_curfew_check):in<0?" · "+L.s(lc,R.string.feat_w_curfew_now):""));if(in<0)v.setTextColor(R.id.hw_curfew,gold(light));}
  String rate="";try{String b=p.getString("ratesBody","");if(!b.isEmpty()){Map<String,City.Rate> r=City.nbu(b,null);rate="$ "+City.money(r.get("USD").official)+"   € "+City.money(r.get("EUR").official);}}catch(Exception ignored){}
  v.setTextViewText(R.id.hw_rate,rate);v.setViewVisibility(R.id.hw_r_rate,rate.isEmpty()?View.GONE:View.VISIBLE);
  return v;
 }
 /** Ukraine now: the alert map with the selected place outlined, and how many regions are under alert. */
 static RemoteViews map(Context lc,Context c,AppWidgetManager m,int id,boolean light,long now){
  RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget_map);Repo.Overview o=Repo.overview;boolean live=o.valid();
  v.setInt(R.id.mw_root,"setBackgroundResource",SkyWidget.background(c,false,light));
  v.setOnClickPendingIntent(R.id.mw_root,PendingIntent.getActivity(c,63,new Intent(c,MainActivity.class).setAction("ua.skycalm.app.MAP"),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
  v.setTextViewText(R.id.mw_title,L.s(lc,R.string.feat_ukraine_title));v.setTextColor(R.id.mw_title,ink(light));v.setTextColor(R.id.mw_age,muted(light));
  v.setTextViewText(R.id.mw_age,o.checked>0?Engine.clock(o.checked).substring(6,11):"");
  String summary;int color=muted(light);
  if(!live){summary=L.s(lc,o.checked>0?R.string.feat_ukraine_stale:R.string.feat_w_map_loading);color=gold(light);}
  else if(o.ids.isEmpty()){summary=L.s(lc,R.string.feat_ukraine_none);}
  else{int states=0,partial=0;for(String x:o.ids){if(AlertMap.rank(x)==1)states++;else partial++;}summary=String.format(Locale.ROOT,L.s(lc,R.string.feat_ukraine_summary),states,partial);color=light?0xffc0262d:0xfff06a6e;}
  v.setTextViewText(R.id.mw_summary,summary);v.setTextColor(R.id.mw_summary,color);
  if(AlertMap.shapes()!=null){int w=width(c,m,id,250);int hdp=height(c,m,id,180);float d=c.getResources().getDisplayMetrics().density;int h=Math.max(Math.round(80*d),Math.min(Math.round(w*0.62f),Math.round((hdp-84)*d)));
   v.setViewVisibility(R.id.mw_map,View.VISIBLE);v.setImageViewBitmap(R.id.mw_map,draw(new AlertMap(c,live?o.ids:new HashSet<>(),Place.current(c).ids,live),w,h));}
  else v.setViewVisibility(R.id.mw_map,View.GONE);
  return v;
 }
}
