package ua.skycalm.app;
import android.app.*;import android.appwidget.*;import android.content.*;import android.content.res.Configuration;import android.graphics.Bitmap;import android.os.*;import android.util.TypedValue;import android.view.View;import android.widget.*;
public class SkyWidget extends AppWidgetProvider {
 private static final String EXPIRE="ua.skycalm.app.WIDGET_EXPIRE";
 @Override public void onEnabled(Context c){RefreshJob.schedule(c);RefreshJob.once(c);MonitorService.ensure(c);}
 @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){RefreshJob.schedule(c);render(c);RefreshJob.once(c);}
 @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle options){render(c);}
 @Override public void onReceive(Context c,Intent i){super.onReceive(c,i);if(EXPIRE.equals(i.getAction())){Repo.prefs(c).edit().remove("widgetExpiry").apply();render(c);try{StatusNotifications.ongoing(c,Repo.get(c));}catch(Exception ignored){}}}
 @Override public void onDisabled(Context c){c.getSystemService(AlarmManager.class).cancel(expiryIntent(c));Repo.prefs(c).edit().remove("widgetExpiry").apply();}
 private static PendingIntent expiryIntent(Context c){return PendingIntent.getBroadcast(c,75,new Intent(c,SkyWidget.class).setAction(EXPIRE),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 private static void scheduleExpiry(Context c,Repo.Snapshot s){
  if(!s.valid())return;
  long expiry=Math.min(s.checked,s.serverTime)+Engine.STATUS_TTL+1000;
  if(Repo.prefs(c).getLong("widgetExpiry",0)==expiry)return;
  // Deliberately inexact: the host Chronometer keeps age visible even when Android delays this alarm.
  c.getSystemService(AlarmManager.class).set(AlarmManager.ELAPSED_REALTIME,SystemClock.elapsedRealtime()+Math.max(1000,expiry-System.currentTimeMillis()),expiryIntent(c));
  Repo.prefs(c).edit().putLong("widgetExpiry",expiry).apply();
 }
 public static void render(Context c){
  AppWidgetManager m=AppWidgetManager.getInstance(c);int[] ids=m.getAppWidgetIds(new ComponentName(c,SkyWidget.class)),mini=m.getAppWidgetIds(new ComponentName(c,SkyMiniWidget.class));if(ids.length==0&&mini.length==0&&!Widgets.any(c))return;
  Repo.Snapshot s=Repo.get(c);long now=System.currentTimeMillis();boolean valid=s.valid();
  renderMini(c,m,mini,s,now);
  try{Widgets.render(c,m,s,now);}catch(Exception ignored){}
  PowerInfo.Info power=null;try{power=PowerInfo.get(c);}catch(Exception ignored){}final String powerLine=PowerInfo.line(c,power);
  android.content.SharedPreferences prefs=Repo.prefs(c);String theme=prefs.getString("widgetTheme","dark");
  boolean light=theme.equals("light")||(theme.equals("system")&&(c.getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)!=Configuration.UI_MODE_NIGHT_YES);
  int font=Math.max(0,Math.min(2,prefs.getInt("widgetFont",0)));String content=prefs.getString("widgetContent","latest");
  int ink=light?0xff111827:0xffeef0f5,muted=light?0xff4b5565:0xffa3a9b8;
  int accent;
  Engine.Post newest=null;
  for(Repo.Source src:s.sources)if(src.error.isEmpty()&&Engine.fresh(src.checked,now,Engine.STATUS_TTL))
   for(Engine.Post p:src.posts)if(Engine.fresh(p.time,now,Engine.RECENT)&&(!content.equals("local")||Place.local(c,p))&&(newest==null||p.time>newest.time))newest=p;
  PendingIntent open=PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class).putExtra("refresh",true),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  boolean alert=valid&&s.state==1,urgent=alert||MainActivity.lost(s);Context lc=L.context(c);float fs=c.getResources().getConfiguration().fontScale;accent=Widgets.accent(s,light);
  try{
   Glass.applyKey(light?"light":"night");
   for(int id:ids){
    int w=Widgets.widthDp(m,id,250),h=Widgets.heightDp(m,id,220);boolean expanded=!content.equals("status")&&h>=300+font*24;
    RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget);v.setInt(R.id.widget_root,"setBackgroundResource",background(c,alert,light));
    Bitmap bar=urgent?null:Widgets.bar(c,Math.round((w-32)*c.getResources().getDisplayMetrics().density));String power1=urgent?null:powerLine;
    // The sky takes what the text leaves.
    boolean mode=!valid&&!MonitorService.running&&(!urgent||h>=230);
    float text=28+32+(13+font)*1.35f*fs*(mode?2:1)+(12+font)*1.35f*fs+8+(urgent?58:0)+(power1==null?0:12+(13+font)*1.35f*fs)+(bar==null?0:18)+(expanded?92+font*12:0);
    v.setImageViewBitmap(R.id.widget_sky,Widgets.sky(c,Widgets.skyState(s),w,Math.round(Math.max(44,Math.min(h*.55f,h-text))),1,false));
    v.setTextViewText(R.id.widget_header,Place.current(c).label());v.setTextViewTextSize(R.id.widget_header,TypedValue.COMPLEX_UNIT_SP,14+font);
    v.setInt(R.id.widget_dot,"setColorFilter",Widgets.dot(s,light));v.setTextColor(R.id.widget_status,ink);
    v.setTextViewText(R.id.widget_status,valid?(StatusNotifications.ballistic(s)?L.s(lc,R.string.feat_ballistic_title):s.title(lc)):MainActivity.lost(s)?L.s(lc,R.string.feat_lost_title):word(lc,s,now));
    String under=Widgets.under(lc,c,s,false);if(mode&&!urgent)under+=" · "+MonitorService.mode(c);
    v.setTextViewText(R.id.widget_cause,under);v.setTextColor(R.id.widget_cause,urgent?accent:muted);v.setTextViewTextSize(R.id.widget_cause,TypedValue.COMPLEX_UNIT_SP,13+font);
    Widgets.age(lc,v,R.id.widget_age,s,now,muted);v.setTextViewTextSize(R.id.widget_age,TypedValue.COMPLEX_UNIT_SP,12+font);
    v.setViewVisibility(R.id.widget_shelter,urgent?View.VISIBLE:View.GONE);shelter(lc,c,v,R.id.widget_shelter,light);
    v.setViewVisibility(R.id.widget_power_row,power1==null?View.GONE:View.VISIBLE);
    if(power1!=null){int col=power.off||power.emergency?Widgets.gold(light):ink;v.setTextViewText(R.id.widget_power,power1);v.setTextViewTextSize(R.id.widget_power,TypedValue.COMPLEX_UNIT_SP,13+(w<300?0:font));v.setTextColor(R.id.widget_power,col);v.setInt(R.id.widget_zap,"setColorFilter",muted);}
    v.setViewVisibility(R.id.widget_bar,bar==null?View.GONE:View.VISIBLE);if(bar!=null)v.setImageViewBitmap(R.id.widget_bar,bar);
    v.setViewVisibility(R.id.widget_message,expanded?View.VISIBLE:View.GONE);
    if(expanded){
     v.setInt(R.id.widget_message,"setBackgroundResource",light?R.drawable.widget_message_light:R.drawable.widget_message_bg);
     v.setTextColor(R.id.widget_source,muted);v.setTextColor(R.id.widget_detail,ink);
     v.setTextViewTextSize(R.id.widget_source,TypedValue.COMPLEX_UNIT_SP,12+font);v.setTextViewTextSize(R.id.widget_detail,TypedValue.COMPLEX_UNIT_SP,14+font*2);
     v.setTextViewText(R.id.widget_source,newest==null?(content.equals("local")?L.s(c,R.string.ui_085):L.s(c,R.string.ui_036)):"@"+newest.source+" · "+L.clock(c,newest.time).substring(6,11));
     v.setTextViewText(R.id.widget_detail,newest==null?(content.equals("local")?L.s(c,R.string.ui_043):L.s(c,R.string.ui_042)):newest.text);
    }
    v.setOnClickPendingIntent(R.id.widget_root,open);m.updateAppWidget(id,v);
   }
  }finally{Glass.apply(c);}
  scheduleExpiry(c,s);
 }
 /** The status in one or two words, for small widgets. */
 static String word(Context lc,Repo.Snapshot s,long now){return s.valid()?(s.state==1?L.s(lc,StatusNotifications.ballistic(s)?R.string.feat_ballistic_short:R.string.ui_107):s.caution()?L.s(lc,s.threats.isEmpty()?R.string.feat_caut_part_w:s.cautionTitle()):L.s(lc,R.string.feat_w_calm)):s.checked>0&&now-s.checked>Engine.STATUS_TTL?L.s(lc,R.string.ui_112):L.s(lc,R.string.ui_040);}
 /** Opens the offline shelter list. */
 static void shelter(Context lc,Context c,RemoteViews v,int id,boolean light){v.setTextViewText(id,L.s(lc,R.string.feat_shelter));v.setInt(id,"setBackgroundResource",light?R.drawable.widget_primary_light:R.drawable.widget_primary);v.setTextColor(id,light?0xffffffff:0xff0b0d14);v.setOnClickPendingIntent(id,Widgets.shelter(c));}
 /** widgetGlass: 0 glass (wallpaper shows through), 1 denser, 2 opaque. */
 static int background(Context c,boolean alert,boolean light){
  int g=Math.max(0,Math.min(2,Repo.prefs(c).getInt("widgetGlass",0)));
  int[][] table=alert?(light?new int[][]{{R.drawable.widget_bg_alert_light,R.drawable.widget_bg_alert_light_dense,R.drawable.widget_bg_alert_light_solid}}:new int[][]{{R.drawable.widget_bg_alert,R.drawable.widget_bg_alert_dense,R.drawable.widget_bg_alert_solid}})
   :(light?new int[][]{{R.drawable.widget_bg_light,R.drawable.widget_bg_light_dense,R.drawable.widget_bg_light_solid}}:new int[][]{{R.drawable.widget_bg,R.drawable.widget_bg_dense,R.drawable.widget_bg_solid}});
  return table[0][g];
 }
 static boolean light(Context c){String theme=Repo.prefs(c).getString("widgetTheme","dark");return theme.equals("light")||(theme.equals("system")&&(c.getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)!=Configuration.UI_MODE_NIGHT_YES);}
 private static void renderMini(Context c,AppWidgetManager m,int[] ids,Repo.Snapshot s,long now){
  if(ids.length==0)return;boolean valid=s.valid(),alert=valid&&s.state==1,light=light(c);
  int accent=Widgets.accent(s,light),muted=light?0xff4b5565:0xffa3a9b8;Context lc=L.context(c);
  PendingIntent open=PendingIntent.getActivity(c,1,new Intent(c,MainActivity.class).putExtra("refresh",true),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  for(int id:ids){
   RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget_mini);
   v.setInt(R.id.mini_root,"setBackgroundResource",background(c,alert,light));
   v.setInt(R.id.mini_dot,"setColorFilter",Widgets.dot(s,light));v.setTextColor(R.id.mini_status,light?0xff111827:0xffeef0f5);v.setTextColor(R.id.mini_place,muted);
   v.setTextViewText(R.id.mini_status,word(lc,s,now));v.setTextViewText(R.id.mini_place,MainActivity.lost(s)?Widgets.under(lc,c,s,true):Place.current(c).label());v.setViewVisibility(R.id.mini_place,Widgets.heightDp(m,id,74)>=60||MainActivity.lost(s)?View.VISIBLE:View.GONE);Widgets.age(lc,v,R.id.mini_age,s,now,muted);
   v.setOnClickPendingIntent(R.id.mini_root,open);m.updateAppWidget(id,v);
  }
 }
}






