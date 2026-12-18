package ua.skycalm.app;
import android.Manifest;import android.app.*;import android.content.*;import android.content.pm.PackageManager;import android.graphics.*;import android.hardware.*;import android.location.*;import android.os.*;import android.view.*;import android.widget.*;
import java.util.*;

/**
 * Full-screen arrow to a shelter: works without internet from the phone's compass and position. It points straight at the
 * shelter, not along streets, and says so. The position is used in memory only.
 */
final class Pointer extends Dialog implements SensorEventListener,LocationListener {
 private final MainActivity a;private final Spots.Spot spot;private double lat,lon;private double heading=-1;private boolean weak;private float accuracy=-1;private long fixAt;
 private final SensorManager sm;private final Sensor sensor;private final LocationManager lm;private TextView distance,side,note;private Dial dial;private int lastSide=-1;private boolean arrived;
 static final int[] SIDES={R.string.feat_arrow_ahead,R.string.feat_arrow_right,R.string.feat_arrow_behind,R.string.feat_arrow_left};
 static final int[] POINTS={R.string.feat_dir_0,R.string.feat_dir_1,R.string.feat_dir_2,R.string.feat_dir_3,R.string.feat_dir_4,R.string.feat_dir_5,R.string.feat_dir_6,R.string.feat_dir_7};

 Pointer(MainActivity a,Spots.Spot spot,double lat,double lon){
  super(a,Glass.style(a));this.a=a;this.spot=spot;this.lat=lat;this.lon=lon;sm=a.getSystemService(SensorManager.class);sensor=sm==null?null:sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);lm=a.getSystemService(LocationManager.class);
  requestWindowFeature(Window.FEATURE_NO_TITLE);
 }
 @Override protected void onCreate(Bundle b){
  super.onCreate(b);LinearLayout box=a.column();box.setPadding(a.dp(20),a.dp(24),a.dp(20),a.dp(20));box.setBackgroundColor(Glass.BG);
  box.addView(a.text(s(R.string.feat_near_shelter_one),12,Glass.FAINT,true));
  box.addView(a.text(spot.address.isEmpty()?s(R.string.feat_near_noaddress):spot.address,20,Glass.INK,true));
  if(!spot.hours.isEmpty())box.addView(a.text(spot.hours,14,Glass.MUTED,false));
  dial=new Dial(a);box.addView(dial,new LinearLayout.LayoutParams(-1,0,1));
  distance=a.text("",40,Glass.INK,true);distance.setFontFeatureSettings("tnum");distance.setGravity(Gravity.CENTER);box.addView(distance,new LinearLayout.LayoutParams(-1,-2));
  side=a.text("",17,Glass.ACCENT,true);side.setGravity(Gravity.CENTER);side.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);box.addView(side,new LinearLayout.LayoutParams(-1,-2));
  note=a.text("",12,Glass.MUTED,false);note.setGravity(Gravity.CENTER);note.setMinLines(3);box.addView(note,new LinearLayout.LayoutParams(-1,-2));a.gap(box,12);
  LinearLayout row=a.row();row.addView(a.primary(a.button(s(R.string.feat_near_route),()->a.route(spot))),new LinearLayout.LayoutParams(0,-2,1));
  LinearLayout.LayoutParams right=new LinearLayout.LayoutParams(0,-2,1);right.leftMargin=a.dp(8);row.addView(a.button(s(R.string.feat_arrow_close),this::dismiss),right);box.addView(row,new LinearLayout.LayoutParams(-1,-2));
  setContentView(box);Window w=getWindow();if(w!=null){w.setLayout(-1,-1);w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Glass.BG));w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);if(Build.VERSION.SDK_INT>=35)box.setOnApplyWindowInsetsListener((v,i)->{Insets x=i.getInsets(WindowInsets.Type.systemBars());v.setPadding(a.dp(20),a.dp(24)+x.top,a.dp(20),a.dp(20)+x.bottom);return i;});}
  update();
 }
 private String s(int id){return L.s(a,id);}
 @Override protected void onStart(){super.onStart();if(sensor!=null)sm.registerListener(this,sensor,SensorManager.SENSOR_DELAY_UI);
  if(lm!=null&&(a.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED||a.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED))
   for(String p:new String[]{LocationManager.GPS_PROVIDER,LocationManager.NETWORK_PROVIDER})try{if(lm.isProviderEnabled(p))lm.requestLocationUpdates(p,1500,2,this,Looper.getMainLooper());}catch(Exception ignored){}}
 @Override protected void onStop(){if(sm!=null)sm.unregisterListener(this);try{if(lm!=null)lm.removeUpdates(this);}catch(Exception ignored){}super.onStop();}
 @Override public void onLocationChanged(Location x){
  // A coarse network fix must not replace a good recent GPS one.
  if(accuracy>0&&x.getAccuracy()>accuracy*2&&SystemClock.elapsedRealtime()-fixAt<15_000)return;accuracy=x.getAccuracy();fixAt=SystemClock.elapsedRealtime();lat=x.getLatitude();lon=x.getLongitude();update();}
 @Override public void onProviderEnabled(String p){}
 @Override public void onProviderDisabled(String p){}
 @Override public void onStatusChanged(String p,int s,Bundle b){}
 @Override public void onAccuracyChanged(Sensor s,int x){weak=x==SensorManager.SENSOR_STATUS_UNRELIABLE||x==SensorManager.SENSOR_STATUS_ACCURACY_LOW;update();}
 private final float[] m=new float[9],r=new float[9],o=new float[3];
 @SuppressWarnings("deprecation") @Override public void onSensorChanged(SensorEvent e){
  try{SensorManager.getRotationMatrixFromVector(m,e.values);}catch(IllegalArgumentException x){SensorManager.getRotationMatrixFromVector(m,Arrays.copyOf(e.values,4));}
  float[] use=m;if(Math.abs(m[8])<.6f){SensorManager.remapCoordinateSystem(m,SensorManager.AXIS_X,SensorManager.AXIS_Z,r);use=r;} // phone held upright: where its back looks
  SensorManager.getOrientation(use,o);double now=Math.toDegrees(o[0])+a.getWindowManager().getDefaultDisplay().getRotation()*90+new GeomagneticField((float)lat,(float)lon,0,System.currentTimeMillis()).getDeclination();
  turned(Bearing.norm(now));
 }
 void turned(double now){heading=heading<0?now:Bearing.smooth(heading,now,.25);update();}
 private void update(){
  if(distance==null)return;double far=Spots.meters(lat,lon,spot.lat,spot.lon),to=Bearing.to(lat,lon,spot.lat,spot.lon);
  distance.setText(Spots.distance(far,s(R.string.feat_unit_m),s(R.string.feat_unit_km)));boolean near=far<=Math.max(25,Math.min(60,accuracy));
  if(near&&!arrived)distance.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);arrived=near;
  String text;if(near)text=s(R.string.feat_arrow_here);else if(heading<0)text=s(POINTS[Bearing.compass(to)]);else{int k=Bearing.side(Bearing.turn(heading,to));if(k==0&&lastSide>0)dial.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);lastSide=k;text=s(SIDES[k]);}
  if(!text.contentEquals(side.getText()))side.setText(text);
  String n=heading<0?s(R.string.feat_arrow_nocompass):weak?s(R.string.feat_arrow_weak):s(R.string.feat_arrow_note);if(accuracy>50)n+=" "+String.format(Locale.ROOT,s(R.string.feat_arrow_accuracy),Math.round(accuracy));
  if(!n.contentEquals(note.getText()))note.setText(n);dial.set(heading,to,near);
 }
 /** Compass ring with the north mark and the arrow. Without a compass the ring stays north-up and the arrow shows the bearing on it. */
 static final class Dial extends View {
  private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);private final Path arrow=new Path();private double heading=-1,to;private boolean near;private final String north;
  Dial(Context c){super(c);north=L.s(c,R.string.feat_arrow_north);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
  void set(double h,double t,boolean n){heading=h;to=t;near=n;invalidate();}
  @Override protected void onDraw(Canvas c){
   float d=getResources().getDisplayMetrics().density,cx=getWidth()/2f,cy=getHeight()/2f,R=Math.min(cx,cy)-20*d;if(R<=0)return;double h=Math.max(0,heading);boolean ahead=heading>=0&&Bearing.side(Bearing.turn(heading,to))==0;
   p.setStyle(Paint.Style.FILL);p.setColor(Glass.SURFACE);c.drawCircle(cx,cy,R,p);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);
   for(int i=0;i<72;i++){boolean big=i%18==0,mid=i%6==0;p.setColor(big?Glass.INK:mid?Glass.MUTED:Glass.HAIR_STRONG);p.setStrokeWidth((big?2:1)*d);double q=Math.toRadians(i*5-h);float s=(float)Math.sin(q),k=(float)-Math.cos(q),in=R-(big?14:mid?10:6)*d;c.drawLine(cx+s*in,cy+k*in,cx+s*(R-2*d),cy+k*(R-2*d),p);}
   p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(15*d);p.setTypeface(Glass.medium(getContext()));p.setColor(Glass.RED_FILL);double q=Math.toRadians(-h);float nr=R-30*d;c.drawText(north,cx+(float)Math.sin(q)*nr,cy-(float)Math.cos(q)*nr+5*d,p);
   if(near){p.setColor(Glass.MINT);c.drawCircle(cx,cy,R*.22f,p);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3*d);c.drawCircle(cx,cy,R*.36f,p);p.setStyle(Paint.Style.FILL);return;}
   c.save();c.rotate((float)(to-h),cx,cy);float z=R*.58f;arrow.rewind();arrow.moveTo(cx,cy-z);arrow.lineTo(cx+z*.56f,cy+z*.62f);arrow.quadTo(cx,cy+z*.22f,cx-z*.56f,cy+z*.62f);arrow.close();
   p.setPathEffect(new CornerPathEffect(8*d));p.setColor(ahead?Glass.MINT:Glass.ACCENT);c.drawPath(arrow,p);p.setPathEffect(null);c.restore();
  }
 }
}
