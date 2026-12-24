package ua.skycalm.app;
import android.app.*;import android.content.*;import android.media.*;
import java.util.*;

/**
 * Every notification type with its own "show" and "sound" choice. Android fixes a channel's sound when the channel is
 * created, so each type has a loud and a quiet channel and the choice picks between them.
 */
public final class Notify {
 public static final class Kind {
  final String onKey,soundKey,loud,quiet;final boolean onDef,soundDef;final int id,title,help,loudImportance,quietImportance;
  Kind(int id,String onKey,boolean onDef,String soundKey,boolean soundDef,String loud,int loudImportance,String quiet,int quietImportance,int title,int help){
   this.id=id;this.onKey=onKey;this.onDef=onDef;this.soundKey=soundKey;this.soundDef=soundDef;this.loud=loud;this.loudImportance=loudImportance;this.quiet=quiet;this.quietImportance=quietImportance;this.title=title;this.help=help;}
  boolean hasSound(){return soundKey!=null;}
 }
 private static final int LOW=NotificationManager.IMPORTANCE_LOW,MID=NotificationManager.IMPORTANCE_DEFAULT,HIGH=NotificationManager.IMPORTANCE_HIGH;
 public static final Kind
  ALERT=new Kind(42,"statusNotices",true,"alarmSound",true,"alert_loud",HIGH,"official_changes",LOW,R.string.feat_n_alert,R.string.feat_n_alert_help),
  BALLISTIC=new Kind(42,"ballisticOn",true,"ballisticSound",true,"ballistic_loud",HIGH,"ballistic_quiet",LOW,R.string.feat_n_ballistic,R.string.feat_n_ballistic_help),
  EARLY=new Kind(48,"earlyOn",true,"earlySound",true,"early_alarm",HIGH,"early_quiet",HIGH,R.string.feat_n_early,R.string.feat_n_early_help),
  NEAR=new Kind(49,"nearOn",true,"nearSound",true,"near_me",HIGH,"near_quiet",HIGH,R.string.feat_n_near,R.string.feat_near_switch_help),
  CLEAR=new Kind(50,"allClearOn",true,"allClearSound",true,"all_clear",MID,"all_clear_quiet",LOW,R.string.feat_n_clear,R.string.feat_n_clear_help),
  ONGOING=new Kind(43,"alertOngoing",true,null,false,null,LOW,"alert_ongoing",LOW,R.string.feat_n_ongoing,R.string.feat_n_ongoing_help),
  POWER=new Kind(45,"powerRemind",true,"powerSound",true,"power_remind",MID,"power_quiet",LOW,R.string.feat_n_power,R.string.feat_n_power_help),
  DIGEST=new Kind(46,"digestOn",true,"digestSound",false,"digest_sound",MID,"digest",LOW,R.string.feat_n_digest,R.string.feat_n_digest_help);
 public static final Kind[] ALL={ALERT,BALLISTIC,EARLY,NEAR,CLEAR,ONGOING,POWER,DIGEST};

 /** Once: gives the types split out of the old "status change" switch the behaviour that switch had. */
 private static synchronized SharedPreferences prefs(Context c){
  SharedPreferences p=Repo.prefs(c);
  // Up to 6.5 the official alert was silent until switched on. New installs start with it on; whoever already uses the app keeps the old choice.
  if(!p.getBoolean("noticeDefaults",false)){SharedPreferences.Editor d=p.edit().putBoolean("noticeDefaults",true);
   if(p.contains("place")||p.contains("notifySplit"))for(String k:new String[]{"statusNotices","alarmSound"})if(!p.contains(k))d.putBoolean(k,false);
   if(p.contains("notifySplit"))for(String k:new String[]{"ballisticOn","ballisticSound"})if(!p.contains(k))d.putBoolean(k,false);d.apply();}
  if(p.getBoolean("notifySplit",false))return p;
  boolean status=p.getBoolean("statusNotices",true);
  SharedPreferences.Editor e=p.edit().putBoolean("notifySplit",true).putBoolean("ballisticOn",status).putBoolean("ballisticSound",p.getBoolean("alarmSound",true));
  if(status&&!p.getBoolean("allClearOn",true))e.putBoolean("allClearOn",true).putBoolean("allClearSound",false); // it did announce the all-clear, silently
  e.apply();return p;
 }
 /** Called at the first start, before a place is chosen. */
 public static void init(Context c){prefs(c);}
 public static int lead(Context c){return Repo.prefs(c).getInt("powerRemind",30);}
 public static boolean on(Context c,Kind k){return k==POWER?lead(c)>0:prefs(c).getBoolean(k.onKey,k.onDef);}
 public static boolean sound(Context c,Kind k){return k.hasSound()&&prefs(c).getBoolean(k.soundKey,k.soundDef);}
 public static void setOn(Context c,Kind k,boolean v){
  SharedPreferences p=prefs(c);
  if(k==POWER){int lead=lead(c);SharedPreferences.Editor e=p.edit();if(lead>0)e.putInt("powerLead",lead);e.putInt("powerRemind",v?(lead>0?lead:p.getInt("powerLead",30)):0).apply();}
  else p.edit().putBoolean(k.onKey,v).apply();
  if(!v){if(k==ONGOING)StatusNotifications.cancelOngoing(c);else c.getSystemService(NotificationManager.class).cancel(k.id);}
  if(k==POWER)PowerInfo.schedule(c);if(k==DIGEST)Digest.schedule(c);
 }
 public static void setSound(Context c,Kind k,boolean v){prefs(c).edit().putBoolean(k.soundKey,v).apply();}

 static String channelId(Context c,Kind k){
  if(!sound(c,k))return k.quiet;
  return k==EARLY&&c.getSystemService(NotificationManager.class).isNotificationPolicyAccessGranted()?"early_dnd":k.loud;
 }
 /** Creates the channel for the current choice if needed and returns its id. */
 public static String channel(Context c,Kind k){
  NotificationManager nm=c.getSystemService(NotificationManager.class);Context lc=L.context(c);boolean sound=sound(c,k);String id=channelId(c,k);
  String name=lc.getString(k.title)+(k.hasSound()&&!sound?" · "+lc.getString(R.string.feat_n_silent_suffix):"");
  NotificationChannel ch=new NotificationChannel(id,name,sound?k.loudImportance:k.quietImportance);ch.setDescription(lc.getString(k.help));ch.setShowBadge(false);
  if(k==ALERT||k==BALLISTIC||k==EARLY||k==NEAR||k==ONGOING)ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
  if(!sound){ch.setSound(null,null);ch.enableVibration(false);}
  else if(k==EARLY){
   ch.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
   ch.enableVibration(true);ch.setVibrationPattern(new long[]{0,700,300,700,300,1200});ch.setBypassDnd(id.equals("early_dnd"));
  }else if(k==ALERT||k==BALLISTIC){
   ch.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
   ch.enableVibration(true);ch.setVibrationPattern(new long[]{0,400,200,400,200,700});
  }
  nm.createNotificationChannel(ch);return id;
 }
 public static final int OK=0,BLOCKED=1,MUTED=2;
 /** What the user set for this type in Android itself: that always wins over the switches here. */
 public static int system(Context c,Kind k){
  NotificationChannel ch=c.getSystemService(NotificationManager.class).getNotificationChannel(channelId(c,k));if(ch==null)return OK;
  if(ch.getImportance()==NotificationManager.IMPORTANCE_NONE)return BLOCKED;
  return sound(c,k)&&(ch.getImportance()<MID||ch.getSound()==null)?MUTED:OK;
 }
}
