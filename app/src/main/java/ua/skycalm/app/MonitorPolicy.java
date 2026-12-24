package ua.skycalm.app;
public final class MonitorPolicy {
 /** A specialUse service may start after a reboot on every Android version (dataSync may not from Android 15). */
 public static boolean canStartAtBoot(int sdk,boolean enabled){return enabled;}
 public static boolean due(boolean busy,long last,long now,int seconds){return !busy&&(now<last||now-last>=seconds*1000L);}
}
