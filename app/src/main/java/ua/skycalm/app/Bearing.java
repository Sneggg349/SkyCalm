package ua.skycalm.app;

/** Direction maths for the shelter arrow. Angles are degrees clockwise from true north. */
public final class Bearing {
 public static double to(double lat1,double lon1,double lat2,double lon2){
  double a=Math.toRadians(lat1),b=Math.toRadians(lat2),d=Math.toRadians(lon2-lon1);
  return norm(Math.toDegrees(Math.atan2(Math.sin(d)*Math.cos(b),Math.cos(a)*Math.sin(b)-Math.sin(a)*Math.cos(b)*Math.cos(d))));}
 public static double norm(double a){return ((a%360)+360)%360;}
 /** Shortest signed turn from one heading to another, -180..180: negative is to the left. */
 public static double turn(double from,double to){double d=norm(to-from);return d>180?d-360:d;}
 /** 0 ahead, 1 right, 2 behind, 3 left. */
 public static int side(double turn){double a=Math.abs(turn);return a<=25?0:a>=135?2:turn>0?1:3;}
 /** 0 north, 1 north-east ... 7 north-west. */
 public static int compass(double bearing){return (int)Math.round(norm(bearing)/45)%8;}
 /** Moves a smoothed heading towards a new reading along the shorter way. */
 public static double smooth(double old,double now,double k){return norm(old+turn(old,now)*k);}
}
