package ua.skycalm.app;
public final class MonitorPolicy {
 public static boolean canStartAtBoot(int sdk,boolean enabled){return enabled&&sdk<35;}
 public static boolean due(boolean busy,long last,long now,int seconds){return !busy&&(now<last||now-last>=seconds*1000L);}
}
