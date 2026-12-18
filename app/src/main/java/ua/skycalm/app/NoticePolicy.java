package ua.skycalm.app;
/** A valid observation is not an event on first launch; errors never mean all-clear. */
public final class NoticePolicy {
 public static final int NONE=0,ALERT=1,BALLISTIC=2;
 public static boolean changed(boolean enabled,int previous,int current,boolean valid){
  return enabled && valid && (previous==0||previous==1) && (current==0||current==1) && previous!=current;
 }
 /**
  * One notification for an alert start and/or a ballistic cause, following each type's own choice. If an alert starts
  * as ballistic, a silent ballistic choice must not swallow the sound the user wants for alert starts.
  */
 public static int pick(boolean started,boolean ballisticNow,boolean alertOn,boolean alertSound,boolean ballisticOn,boolean ballisticSound){
  boolean alert=started&&alertOn,ballistic=ballisticNow&&ballisticOn;
  if(ballistic&&!(alert&&alertSound&&!ballisticSound))return BALLISTIC;
  return alert?ALERT:NONE;
 }
}
