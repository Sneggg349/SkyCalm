package ua.skycalm.app;
import android.Manifest;
import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
 static final int CARD=Glass.TINT;static int INK,MUTED,FAINT,MINT,GOLD,RED,ACCENT;
 /** Copies the active theme palette (Glass.apply) into the short names used across this screen. */
 static void palette(){INK=Glass.INK;MUTED=Glass.MUTED;FAINT=Glass.FAINT;MINT=Glass.MINT;GOLD=Glass.GOLD;RED=Glass.RED;ACCENT=Glass.ACCENT;}
 /** Six sizes only: 12 meta, 14 secondary, 15 body, 17 card title, 24 place, 32 status. */
 static int snap(int sp){return sp<=12?12:sp<=14?14:sp==15?15:sp<=21?17:sp<=26?24:32;}
 FrameLayout frame;Glass.Backdrop backdrop;int lastTab=-1,shownState=-2;Ppo game;boolean gameAlert;final Set<String> openMemos=new HashSet<>();boolean memoAuto;double[] fix;long fixAt,locateAt;boolean locating,quiet;TextView stamp;static boolean reopenSettings;Dialog settingsScreen;
 GeoPicker locationPicker; final Handler h=new Handler(); LinearLayout root,body;ScrollView scroll;TextView liveClock;int tab=0;boolean archive=false,localOnly=false,visible=false;long rendered=-1,lastPaint=0;
 final Runnable ticker=new Runnable(){public void run(){if(!visible)return;long now=System.currentTimeMillis();
  if(now-Repo.lastAttempt>=Repo.interval(MainActivity.this)*1000L&&!Repo.busy.get())Repo.refresh(MainActivity.this,null);
  if(tab==4&&game!=null){if(rendered!=Repo.revision){rendered=Repo.revision;Repo.Snapshot gs=Repo.get(MainActivity.this);boolean a=gs.valid()&&gs.state==1;if(a&&!gameAlert)game.alert(true);gameAlert=a;}}
  else if((rendered!=Repo.revision||now-lastPaint>10_000)&&!reading(now))render();
  clocks();
  if(tab==3&&fix!=null&&!locating&&SystemClock.elapsedRealtime()-fixAt>120_000&&SystemClock.elapsedRealtime()-locateAt>120_000){quiet=true;locate();}
  h.postDelayed(this,1000);
 }};
 /** Rebuilding the screen would drop a text selection or the TalkBack position, so it waits; a changed official state never waits. */
 boolean reading(long now){
  Repo.Snapshot s=Repo.get(this);if(shownState!=stateKey(s))return false;
  View f=scroll==null?null:scroll.findFocus();if(f instanceof TextView&&((TextView)f).hasSelection())return true;
  android.view.accessibility.AccessibilityManager am=getSystemService(android.view.accessibility.AccessibilityManager.class);return am!=null&&am.isTouchExplorationEnabled()&&now-lastPaint<60_000;
 }
 static int stateKey(Repo.Snapshot s){return lost(s)?3:!s.valid()?-1:StatusNotifications.ballistic(s)?2:s.caution()?4:s.state;}
 static boolean urgent(Repo.Snapshot s){return lost(s)||(s.valid()&&s.state==1);}
 /** The state in one line, for other tabs, sharing and screen readers. */
 String headline(Repo.Snapshot s){return StatusNotifications.ballistic(s)?L.s(this,R.string.feat_ballistic_title):lost(s)?String.format(Locale.ROOT,L.s(this,R.string.feat_lost_alert),moment(s.checked)):s.title(this);}
 /** Ages that change every second are updated in place. */
 void clocks(){
  Repo.Snapshot s=Repo.get(this);
  if(stamp!=null)stamp.setText(stampText(s));
  if(liveClock!=null&&tab==0&&lifted<.6f){String over=urgent(s)&&s.checked>0?L.age(this,s.checked,System.currentTimeMillis()):skyText;liveClock.setVisibility(over.isEmpty()?View.GONE:View.VISIBLE);liveClock.setText(over);liveClock.setTextColor(0xe6ffffff);}
  else if(liveClock!=null){liveClock.setVisibility(View.VISIBLE);liveClock.setText(headline(s)+(s.valid()?" · "+L.age(this,s.checked,System.currentTimeMillis()):""));liveClock.setTextColor(strip?(urgent(s)?0xffffffff:!s.valid()||s.caution()?0xfff5b94b:0xff4cc38a):lost(s)?RED:!s.valid()||s.caution()?GOLD:s.state==1?RED:MINT);}
 }
 /** Where the status comes from and how old it is. A failed check never looks like a fresh one. */
 String stampText(Repo.Snapshot s){
  String who=s.provider(this)+" · "+L.s(this,R.string.feat_official_word);if(s.checked<=0)return who;
  return who+" · "+(s.valid()?L.age(this,s.checked,System.currentTimeMillis()).replace(' ','\u00a0'):String.format(Locale.ROOT,L.s(this,R.string.feat_last_ok),moment(s.checked)));
 }
 /** Time today, date and time otherwise. */
 String moment(long t){return Engine.clock(t).substring(0,5).equals(Engine.clock(System.currentTimeMillis()).substring(0,5))?hhmm(t):Engine.clock(t).substring(0,11);}
 @Override public void onBackPressed(){if(tab!=0&&!Place.current(this).initial){tab=0;render();}else super.onBackPressed();}
 @Override public void onCreate(Bundle b){Glass.apply(this);palette();setTheme(Glass.style(this));super.onCreate(b);if(b!=null)tab=b.getInt("tab",0);Notify.init(this);Glass.bars(this);RefreshJob.schedule(this);AlertMap.load(this,()->{if(visible&&(tab==0||tab==6))render();});new Thread(()->Repo.spotsLocal(getApplicationContext())).start();render();if(reopenSettings){reopenSettings=false;h.post(this::settings);}}
 @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("tab",tab);}
 /** Rotation keeps the tab, the open dialogs and a running game; only the layout is rebuilt. */
 @Override public void onConfigurationChanged(android.content.res.Configuration n){super.onConfigurationChanged(n);if(frame!=null)render();}
 @Override public void onResume(){super.onResume();visible=true;Repo.uiVisible=true;MonitorService.ensure(this);if(MonitorService.enabled(this)&&Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED&&!Repo.prefs(this).getBoolean("autoAskedNotifications",false)){Repo.prefs(this).edit().putBoolean("autoAskedNotifications",true).apply();requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},8);}if(notifyBox!=null)fillNotifications(notifyBox);if(getIntent().getBooleanExtra("refresh",false)){getIntent().removeExtra("refresh");if(tab!=0){tab=0;render();}Repo.refresh(this,null);}handleAction(getIntent());try{PowerInfo.schedule(this);Digest.schedule(this);}catch(Exception ignored){}h.removeCallbacks(ticker);h.post(ticker);}
 @Override public void onPause(){super.onPause();stopLocating();if(game!=null)game.pause();visible=false;Repo.uiVisible=false;h.removeCallbacks(ticker);}
 int dp(float x){return Math.round(x*getResources().getDisplayMetrics().density);}
 GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
 TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(snap(size));t.setTextColor(color);t.setLineSpacing(dp(2),1);if(bold){t.setTypeface(Glass.medium(this));if(snap(size)>=17&&Build.VERSION.SDK_INT>=28)t.setAccessibilityHeading(true);}t.setPadding(0,dp(2),0,dp(2));return t;}
 LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
 void gap(LinearLayout box,int n){View v=new View(this);box.addView(v,new LinearLayout.LayoutParams(1,dp(n)));}
 LinearLayout card(int tint){LinearLayout c=column();c.setPadding(dp(20),dp(16),dp(20),dp(16));c.setBackground(tint==CARD?Glass.surface(this):Glass.panel(this,tint));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(12);body.addView(c,p);return c;}
 Button button(String label,Runnable run){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextSize(14);b.setTypeface(Glass.medium(this));b.setTextColor(INK);glass(b,Glass.TINT_BUTTON);b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));b.setPadding(dp(16),0,dp(16),0);b.setOnClickListener(v->{v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);run.run();});return b;}
 void glass(Button b,int tint){b.setBackground(Glass.pill(this,tint));b.setElevation(0);Motion.press(b);}
 Button primary(Button b){b.setBackground(Glass.primary(this));b.setTextColor(Glass.BG);b.setTypeface(Glass.medium(this));return b;}
 /** Text action in the accent colour: for secondary actions that do not deserve a button. */
 TextView link(String label,Runnable run){TextView t=text(label,14,ACCENT,true);t.setPadding(0,dp(10),dp(16),dp(10));t.setMinHeight(dp(48));t.setGravity(Gravity.CENTER_VERTICAL);t.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(Glass.light?0x1f2563eb:0x1f8fb4ff),null,null));t.setOnClickListener(v->{v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);run.run();});return t;}
 /** Line icon in a text role colour. */
 ImageView icon(int res,int color){ImageView v=new ImageView(this);v.setImageResource(res);v.setImageTintList(android.content.res.ColorStateList.valueOf(color));v.setScaleType(ImageView.ScaleType.CENTER_INSIDE);v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);return v;}
 android.graphics.drawable.Drawable touch(int radius){return Glass.ripple(this,null,radius,Glass.light?0x14111827:0x14ffffff);}
 ImageView iconButton(int res,int label,Runnable run){ImageView v=icon(res,INK);v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);v.setContentDescription(L.s(this,label));if(Build.VERSION.SDK_INT>=26)v.setTooltipText(L.s(this,label));v.setPadding(dp(12),dp(12),dp(12),dp(12));v.setBackground(touch(12));v.setOnClickListener(x->{x.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);run.run();});Motion.press(v);return v;}
 void line(LinearLayout box){View line=new View(this);line.setBackgroundColor(Glass.HAIR);box.addView(line,new LinearLayout.LayoutParams(-1,Math.max(1,dp(1)/2+1)));}
 /** A text action already carries 48dp of touch height, so a card that ends with one needs less padding below it. */
 void trim(LinearLayout c){int n=c.getChildCount();if(n==0||c.getPaddingBottom()!=dp(16))return;View v=c.getChildAt(n-1);if(v instanceof Glass.Flow||(v instanceof TextView&&!(v instanceof Button)&&v.isClickable()&&((TextView)v).getMinHeight()==dp(48)))c.setPadding(c.getPaddingLeft(),c.getPaddingTop(),c.getPaddingRight(),dp(4));}
 ViewGroup links(){return new Glass.Flow(this);}
 /** Rows of weighted buttons have 4dp side margins; this pulls the row out so the buttons align with the card text. */
 LinearLayout.LayoutParams bleed(int top){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(-dp(4),dp(top),-dp(4),0);return p;}
 final List<Dialog> dialogs=new ArrayList<>();
 void closeDialogs(){for(Dialog d:new ArrayList<>(dialogs))if(d.isShowing())d.dismiss();dialogs.clear();if(pointer!=null)pointer.dismiss();if(settingsScreen!=null)settingsScreen.dismiss();}
 void sheet(Dialog d){for(Iterator<Dialog> i=dialogs.iterator();i.hasNext();)if(!i.next().isShowing())i.remove();dialogs.add(d);if(d.getWindow()!=null)d.getWindow().setBackgroundDrawable(Glass.sheet(this));}
 /** Official status in the terms of the drawn sky. */
 static int sky(Repo.Snapshot s){return !s.valid()?SkyScene.UNKNOWN:s.state==1?SkyScene.ALERT:SkyScene.CALM;}
 LinearLayout row(){LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);return r;}
 void addWeighted(LinearLayout row,View v){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(dp(4),0,dp(4),0);row.addView(v,p);}
 void open(String url){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception e){Toast.makeText(this,L.s(MainActivity.this,R.string.ui_041),Toast.LENGTH_SHORT).show();}}
 /** Zoom and the picked territory are shared by the map on Overview, on Maps and the full-screen one. */
 final AlertMap.Cam cam=new AlertMap.Cam();Runnable mapFill;boolean renderLater;
 void render(){
  if(mapFill!=null)mapFill.run();
  // A periodic rebuild would break a gesture on the map. A changed official state is never delayed.
  if(AlertMap.held()&&lastTab==tab&&shownState==stateKey(Repo.get(this))){if(!renderLater){renderLater=true;h.postDelayed(()->{renderLater=false;if(visible)render();},300);}return;}
  palette();int oldY=scroll==null?0:scroll.getScrollY();rendered=Repo.revision;lastPaint=System.currentTimeMillis();Repo.Snapshot s=Repo.get(this);
  if(frame==null){frame=new FrameLayout(this);backdrop=new Glass.Backdrop(this);frame.addView(backdrop,new FrameLayout.LayoutParams(-1,-1));setContentView(frame);Glass.edge(this,frame);}
  if(root!=null)frame.removeView(root);
  Motion.check(this);SkyScene.state(sky(s));backdrop.invalidate();boolean switched=lastTab!=tab;if(switched)Motion.reset();
  if(Place.current(this).initial){welcome();return;}
  root=column();frame.addView(root,new FrameLayout.LayoutParams(-1,-1));
  Place place=Place.current(this);boolean open=tab==0;strip=!open;backdrop.plain=open;LinearLayout header=row();header.setPadding(dp(20),dp(8),dp(8),dp(8));
  LinearLayout who=column();TextView name=text(place.label(),24,INK,true);name.setPadding(0,0,0,0);who.addView(name);
  if(place.names.size()>1)who.addView(text(String.join(" · ",place.names.subList(0,place.names.size()-1)),12,MUTED,false));
  stamp=null;skyView=null;skyText=skyLine();lifted=open?0:1;liveClock=text("",14,MUTED,true);liveClock.setSingleLine(true);liveClock.setEllipsize(android.text.TextUtils.TruncateAt.END);liveClock.setPadding(0,0,0,0);if(!open||getResources().getConfiguration().fontScale>1.15f){liveClock.setSingleLine(false);liveClock.setMaxLines(2);}if(!open)liveClock.setOnClickListener(v->{tab=0;render();});who.addView(liveClock,new LinearLayout.LayoutParams(-1,-2));
  header.addView(who,new LinearLayout.LayoutParams(0,-2,1));ImageView pin=iconButton(R.drawable.ic_l_locate_fixed,R.string.geo_button,this::pickLocation),gear=iconButton(R.drawable.ic_l_settings,R.string.ui_038,this::settings);header.addView(pin,new LinearLayout.LayoutParams(dp(48),dp(48)));header.addView(gear,new LinearLayout.LayoutParams(dp(48),dp(48)));head=header;headName=name;headIcons=new ImageView[]{pin,gear};if(!open){ // the same sky over the same city, as a quiet strip behind the header
   SkyScene sky=SkyScene.now(this).strip();header.setPadding(dp(20),dp(8),dp(8),dp(36));name.setTextColor(0xffffffff);for(int i=1;i<who.getChildCount()-1;i++)((TextView)who.getChildAt(i)).setTextColor(0xccffffff);for(ImageView i:headIcons)i.setImageTintList(android.content.res.ColorStateList.valueOf(0xffffffff));
   Glass.Strip band=new Glass.Strip(this);band.addView(sky);band.addView(header);root.addView(band,new LinearLayout.LayoutParams(-1,-2));gap(root,12);Glass.bars(this,sky.top(),0);}clocks();
  FrameLayout content=new FrameLayout(this);root.addView(content,new LinearLayout.LayoutParams(-1,0,1));root.addView(tabBar(),new LinearLayout.LayoutParams(-1,dp(64)));
  if(tab==4){ // the game view is kept between renders so a running game is never reset by a periodic refresh
   if(game==null){game=new Ppo(this,this::toShelter,new String[]{L.s(this,R.string.feat_game_title),L.s(this,R.string.feat_game_hint),L.s(this,R.string.feat_game_over),L.s(this,R.string.feat_game_score),L.s(this,R.string.feat_game_best),L.s(this,R.string.feat_game_wave),L.s(this,R.string.feat_game_overheat),L.s(this,R.string.feat_game_alert_title),L.s(this,R.string.feat_game_alert_body),L.s(this,R.string.feat_shelter),L.s(this,R.string.feat_game_resume),L.s(this,R.string.feat_game_paused),L.s(this,R.string.feat_game_ew),L.s(this,R.string.feat_game_sam),L.s(this,R.string.feat_game_restart),L.s(this,R.string.feat_game_rate),L.s(this,R.string.feat_game_dmg),L.s(this,R.string.feat_game_tur),L.s(this,R.string.feat_game_asam),L.s(this,R.string.feat_game_ew_upg),L.s(this,R.string.feat_game_hp),L.s(this,R.string.feat_game_max),L.s(this,R.string.feat_game_od),L.s(this,R.string.feat_game_jammed),L.s(this,R.string.feat_game_shield_break),L.s(this,R.string.feat_game_ew_break),L.s(this,R.string.feat_game_crit),L.s(this,R.string.feat_game_gold),L.s(this,R.string.feat_game_deploy),L.s(this,R.string.feat_game_boss),L.s(this,R.string.feat_game_superboss),L.s(this,R.string.feat_game_rush),L.s(this,R.string.feat_game_drop)});
    game.setBackground(Glass.solid(this,Glass.SURFACE,16,0));game.setClipToOutline(true);}
   ViewGroup gp=(ViewGroup)game.getParent();if(gp!=null)gp.removeView(game);body=column();scroll=null;
   FrameLayout.LayoutParams gl=new FrameLayout.LayoutParams(-1,-1);gl.setMargins(dp(16),0,dp(16),dp(12));content.addView(game,gl);
   lastTab=tab;shownState=stateKey(s);gameAlert=s.valid()&&s.state==1;if(gameAlert)game.alert(true);return;
  }
  scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);body=column();body.setPadding(dp(16),0,dp(16),dp(12));body.setClipToPadding(false);scroll.addView(body);content.addView(scroll,new FrameLayout.LayoutParams(-1,-1));
  if(open){content.addView(header,new FrameLayout.LayoutParams(-1,-2));scroll.setOnScrollChangeListener((v,x,y,ox,oy)->lift(y));}
  if(tab==0)overview(s);else if(tab==1)feed(s);else if(tab==2)homeTab();else if(tab==3){safety(s);if(urgent(s)){reports();bag();}else{bag();reports();}}else if(tab==6)maps();else sources(s);
  for(int i=0;i<body.getChildCount();i++)if(body.getChildAt(i) instanceof LinearLayout)trim((LinearLayout)body.getChildAt(i));
  lastTab=tab;
  // When the official state flips (alert starts or ends) the order of cards changes, so show the top instead of an old scroll position.
  int stateKey=stateKey(s);boolean flipped=shownState!=-2&&shownState!=stateKey;shownState=stateKey;
  // Cards fade and rise once per opened tab or changed state. A periodic rebuild in the middle continues from the same moment.
  if(flipped)frame.announceForAccessibility(headline(s));
  if(switched||flipped){enterAt=SystemClock.uptimeMillis();enterFrom=(tab==0?1:0)+(flipped&&!switched?1:0);}
  if(Motion.on())for(int i=enterFrom;i<body.getChildCount();i++){long passed=SystemClock.uptimeMillis()-enterAt-Math.min(i,6)*45L;if(passed>=360)continue;View v=body.getChildAt(i);float k=Motion.ease(passed/360f);
   v.setAlpha(k);v.setTranslationY(dp(12)*(1-k));v.animate().alpha(1).translationY(0).setStartDelay(Math.max(0,-passed)).setDuration(360-Math.max(0,passed)).setInterpolator(Motion.EASE).start();}
  // Restore the scroll position before the first frame of the rebuilt screen is drawn; restoring it after the frame
  // (scroll.post) flashed the top of the screen for one frame on every periodic refresh.
  if(open){lift(switched||flipped?0:oldY);if(SkyScene.changing()){SkyScene was=skyView;h.postDelayed(()->{if(skyView==was&&scroll!=null)lift(scroll.getScrollY());},950);}}
  scroll.setFocusable(true);scroll.setFocusableInTouchMode(true);scroll.requestFocus(); // selectable texts must not steal focus and scroll the view
  if(!switched&&!flipped&&oldY>0){final ScrollView sv=scroll;final int y=oldY;
   sv.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener(){@Override public boolean onPreDraw(){
    sv.getViewTreeObserver().removeOnPreDrawListener(this);sv.scrollTo(0,y);return true;}});}
 }
 long enterAt;int enterFrom;
 static final int CALM_SKY=284,URGENT_SKY=196;
 SkyScene skyView;boolean strip;LinearLayout head;TextView headName;ImageView[] headIcons;float lifted=1;String skyText="";
 /** The place name floats over the sky; once the page is scrolled under it, it gets the page colour and shows the status. */
 void lift(int y){
  if(tab!=0||skyView==null||head==null)return;float edge=skyView.getLayoutParams().height-dp(24)-dp(72),was=lifted;
  lifted=Math.max(0,Math.min(1,(y-edge+dp(40))/dp(40)));int ink=Motion.mix(0xffffffff,INK,lifted);
  head.setBackgroundColor(Motion.mix(Glass.BG&0xffffff,Glass.BG,lifted));head.setClickable(lifted>0);headName.setTextColor(ink);for(ImageView i:headIcons)i.setImageTintList(android.content.res.ColorStateList.valueOf(ink));
  if(Motion.on())skyView.setTranslationY(y*.3f);Glass.bars(this,skyView.top(),lifted);if((was<.6f)!=(lifted<.6f))clocks();
 }
 /** One line about the weather for the open sky; nothing when there is no fresh data. */
 String skyLine(){
  android.content.SharedPreferences p=Repo.prefs(this);
  try{String b=p.getString("weatherBody","");if(!b.isEmpty()&&Place.current(this).key.equals(p.getString("weatherKey",""))&&System.currentTimeMillis()-p.getLong("weatherFetched",0)<3*3600_000L){Weather.Data w=Weather.parse(b);int sky=w.code>=0?City.sky(w.code):-1;return Weather.deg(w.now)+(sky>=0?", "+L.s(this,SKY[sky]):"");}}catch(Exception ignored){}
  return "";
 }
 /** The dot itself lines up with the text below it; its halo may hang outside. */
 LinearLayout.LayoutParams powerDot(){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(32),dp(32));p.leftMargin=-dp(5);return p;}
 LinearLayout.LayoutParams heroDot(){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(40),dp(40));p.leftMargin=-dp(6);return p;}
 static final int[] TABS={0,1,2,3,6,4},TAB_ICONS={R.drawable.ic_l_cloud_moon,R.drawable.ic_l_message_square_text,R.drawable.ic_l_house,R.drawable.ic_l_shield,R.drawable.ic_l_map,R.drawable.ic_l_gamepad_2},
  TAB_NAMES={R.string.ui_048,R.string.ui_034,R.string.feat_tab_home,R.string.feat_tab_safety,R.string.feat_tab_maps,R.string.feat_tab_game};
 View tabBar(){
  int index=-1;for(int i=0;i<TABS.length;i++)if(TABS[i]==tab)index=i;Glass.Tabs bar=new Glass.Tabs(this,index);bar.setPadding(dp(8),dp(6),dp(8),dp(6));
  for(int i=0;i<TABS.length;i++){int to=TABS[i];boolean on=i==index;LinearLayout item=column();item.setGravity(Gravity.CENTER);item.addView(icon(TAB_ICONS[i],on?INK:FAINT),new LinearLayout.LayoutParams(dp(22),dp(22)));
   TextView label=text(L.s(this,TAB_NAMES[i]),12,on?INK:MUTED,true);label.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,11*Math.min(1.15f,getResources().getConfiguration().fontScale)*getResources().getDisplayMetrics().density);label.setSingleLine(true);label.setPadding(0,dp(2),0,0);item.addView(label,new LinearLayout.LayoutParams(-2,-2));
   item.setContentDescription(L.s(this,TAB_NAMES[i]));item.setSelected(on);item.setBackground(touch(12));item.setOnClickListener(v->{if(tab==to){if(scroll!=null){if(Motion.on())scroll.smoothScrollTo(0,0);else scroll.scrollTo(0,0);}return;}v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);tab=to;render();});bar.addView(item,new LinearLayout.LayoutParams(0,-1,1));}
  return bar;
 }
 /** The last known state was an alert and the source has gone silent since: not shown as a live alert, but never softened either. */
 static boolean lost(Repo.Snapshot s){return !s.valid()&&s.state==1&&s.checked>0&&System.currentTimeMillis()-s.checked<12*3600_000L;}
 void overview(Repo.Snapshot s){
  boolean alert=s.valid()&&s.state==1,lost=lost(s),urgent=alert||lost,ballistic=StatusNotifications.ballistic(s);long now=System.currentTimeMillis();
  boolean caution=s.caution();int accent=s.valid()&&!caution?(alert?RED:MINT):GOLD;Runnable refresh=()->Repo.refresh(this,()->{if(visible)render();});
  skyView=SkyScene.now(this).open(dp(24));LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,dp(urgent?URGENT_SKY:CALM_SKY));sp.setMargins(-dp(16),0,-dp(16),0);body.addView(skyView,sp);
  LinearLayout c=column();c.setPadding(dp(20),dp(20),dp(20),dp(12));c.setClipToPadding(false);c.setClipChildren(false);c.setBackground(Glass.page(this,s.valid()?(alert?Glass.TINT_ALERT:caution?Glass.TINT_WARN:Glass.TINT_CALM):Glass.TINT_WARN));
  LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.setMargins(-dp(16),-dp(24),-dp(16),dp(4));body.addView(c,cp);
  LinearLayout hero=row();hero.setClipChildren(false);hero.addView(new Glass.Orb(this,accent,alert),heroDot());
  TextView title=text(ballistic?L.s(this,R.string.feat_ballistic_title):!s.valid()&&s.error.isEmpty()&&Repo.busy.get()?L.s(this,R.string.feat_checking):lost?L.s(this,R.string.feat_lost_title):s.title(this),32,INK,true);title.setTextSize(alert?28:26);title.setPadding(dp(4),0,0,0);hero.addView(title,new LinearLayout.LayoutParams(0,-2,1));c.addView(hero);
  if(alert){
   boolean[] official={false};long start=StatusNotifications.start(this,s,official);
   TextView lasts=text(String.format(Locale.ROOT,L.s(this,official[0]?R.string.feat_lasts:R.string.feat_lasts_seen),duration(now-start),hhmm(start)),17,accent,true);c.addView(lasts);
   c.addView(text(L.s(this,ballistic?R.string.feat_go_now:R.string.feat_go),15,INK,false));
   if(!ballistic&&!s.causes.isEmpty())c.addView(text(s.shortCause(this),15,INK,true));
   if(!s.threats.isEmpty())c.addView(text(String.format(Locale.ROOT,L.s(this,R.string.feat_caut_also),L.s(this,s.cautionTitle()).toLowerCase(Locale.ROOT)),15,INK,false));
  }else if(lost){c.addView(text(String.format(Locale.ROOT,L.s(this,R.string.feat_lost_alert),moment(s.checked)),17,RED,true));c.addView(text(L.s(this,R.string.feat_lost_help),15,INK,false));}
  else if(caution){
   if(!s.threats.isEmpty())c.addView(text(L.s(this,R.string.feat_caut_help),15,INK,false));
   else{List<String> names=new ArrayList<>();for(String id:s.parts.split(",")){String n=Place.towns(this).name(id);if(n!=null)names.add(n);}int more=names.size()-4;c.addView(text(String.join(", ",more>0?names.subList(0,4):names)+(more>0?" "+String.format(Locale.ROOT,L.s(this,R.string.feat_caut_more),more):""),17,GOLD,true));
    c.addView(text(L.s(this,R.string.feat_caut_choose),15,INK,false));c.addView(link(L.s(this,R.string.feat_caut_pick),this::findPlace));}
  }else c.addView(text(L.s(this,s.valid()?R.string.feat_not_guarantee:R.string.ui_077),15,s.valid()?MUTED:INK,false));
  gap(c,12);
  if(urgent){boolean near=closest(c);if(!near){Button go=primary(button(L.s(this,R.string.feat_shelter),this::toShelter));go.setTextSize(17);go.setMinHeight(dp(56));go.setMinimumHeight(dp(56));c.addView(go,new LinearLayout.LayoutParams(-1,-2));}
   ViewGroup l=links();if(near)l.addView(link(L.s(this,R.string.feat_shelter_all),this::toShelter));l.addView(link(L.s(this,R.string.ui_049),refresh));l.addView(link(L.s(this,R.string.feat_share),()->share(s)));c.addView(l);}
  else{Button a=button(L.s(this,R.string.feat_shelter),this::toShelter);a.setText(iconLabel(R.drawable.ic_l_warehouse,L.s(this,R.string.feat_shelter)));a.setContentDescription(L.s(this,R.string.feat_shelter));
   // Sharing "no alert" helps nobody and ages badly, so the link is offered only during an alert.
   if(s.valid())c.addView(a,new LinearLayout.LayoutParams(-1,-2));
   else{LinearLayout quick=row();addWeighted(quick,primary(button(L.s(this,R.string.ui_049),refresh)));addWeighted(quick,a);for(int i=0;i<2;i++)quick.getChildAt(i).setPadding(dp(8),0,dp(8),0);((LinearLayout.LayoutParams)quick.getChildAt(0).getLayoutParams()).weight=1.4f;c.addView(quick,bleed(0));}
   if(!s.valid())gap(c,8);}
  stamp=text(stampText(s),12,MUTED,false);
  if(!urgent&&s.valid()){gap(c,4);LinearLayout foot=row();foot.addView(stamp,new LinearLayout.LayoutParams(0,-2,1));TextView again=link(L.s(this,R.string.feat_refresh),refresh);again.setPadding(dp(12),dp(10),0,dp(10));foot.addView(again);c.addView(foot);}else c.addView(stamp);
  if(s.placeKey.equals("31")&&s.via.equals("map"))c.addView(text(L.s(this,R.string.feat_kyiv_fallback),12,GOLD,false));
  if(!s.error.isEmpty())c.addView(text(L.error(this,s.error),12,GOLD,false));
  if(Repo.skew!=0)c.addView(text(L.s(this,R.string.feat_clock_wrong),14,GOLD,false));
  gap(c,4);banner();
  // During an official alert the screen is about the alert: where it is flying (monitoring posts), what the region says,
  // the national map and the history. Power and statistics move down. When calm or unknown, the everyday order stays.
  if(urgent){vectorsCard(s);airforce(true);brief(s,5);official();ukraine();history();glance();}
  else{over(s);vectorsCard(s);airforce(false);glance();ukraine();history();official();brief(s,3);}
 }
 /** A button label with a line icon in front, centred together with the text. */
 CharSequence iconLabel(int icon,String label){android.text.SpannableString t=new android.text.SpannableString("\u00a0 \u00a0"+label);android.graphics.drawable.Drawable d=getDrawable(icon).mutate();d.setTint(INK);d.setBounds(0,0,dp(18),dp(18));
  t.setSpan(new android.text.style.ImageSpan(d,android.text.style.ImageSpan.ALIGN_BOTTOM){@Override public int getSize(android.graphics.Paint p,CharSequence x,int a,int b,android.graphics.Paint.FontMetricsInt f){return dp(18);}
   @Override public void draw(android.graphics.Canvas c,CharSequence x,int a,int b,float left,int top,int y,int bottom,android.graphics.Paint p){android.graphics.Paint.FontMetricsInt f=p.getFontMetricsInt();c.save();c.translate(left,y+(f.ascent+f.descent)/2f-dp(9));getDrawable().draw(c);c.restore();}},0,1,0);return t;}
 LinearLayout tile(){LinearLayout t=column();t.setPadding(dp(16),dp(12),dp(16),dp(16));t.setBackground(Glass.ripple(this,Glass.surface(this),20,Glass.light?0x14111827:0x14ffffff));Motion.press(t);return t;}
 void toHome(View v){v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);tab=2;render();}
 LinearLayout tileHead(LinearLayout t,int icon,int label){LinearLayout r=row();LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(dp(18),dp(18));ip.rightMargin=dp(8);r.addView(icon(icon,MUTED),ip);r.addView(text(L.s(this,label),14,MUTED,false),new LinearLayout.LayoutParams(0,-2,1));t.addView(r);gap(t,4);return r;}
 TextView figure(String s,int color){TextView t=text(s,17,color,true);t.setTextSize(20);return t;}
 /** The day in three tiles; details live on the Home tab. */
 void glance(){
  java.time.ZonedDateTime kyiv=java.time.ZonedDateTime.now(java.time.ZoneId.of("Europe/Kyiv"));int minute=kyiv.getHour()*60+kyiv.getMinute();Place place=Place.current(this);
  String group=PowerInfo.choice(this);
  if(!group.equals("-")&&PowerInfo.feed(this)!=null){
   LinearLayout t=tile();t.setPadding(dp(20),dp(12),dp(20),dp(16));LinearLayout hd=tileHead(t,R.drawable.ic_l_zap,R.string.feat_glance_power);
   if(group.isEmpty()){t.addView(figure(L.s(this,R.string.feat_power_choose),INK));t.setOnClickListener(v->chooseGroup());}
   else{
    t.setOnClickListener(this::toHome);hd.addView(text(String.format(Locale.ROOT,L.s(this,R.string.feat_set_group),group),14,FAINT,false));
    Power.Schedule sch=PowerInfo.plan(this);Power.Day d=Power.forDate(sch,kyiv.toLocalDate().toString()),next=Power.forDate(sch,kyiv.toLocalDate().plusDays(1).toString());
    if(d==null)t.addView(text(powerMissing(sch,kyiv.toLocalDate()),14,GOLD,false));
    else if(d.emergency()){t.addView(figure(L.s(this,R.string.feat_power_emergency_title),GOLD));t.addView(text(L.s(this,R.string.feat_power_emergency_help),14,MUTED,false));}
    else if(d.waiting())t.addView(text(L.s(this,R.string.feat_power_waiting),14,MUTED,false));
    else if(!d.applies())t.addView(text(String.format(Locale.ROOT,L.s(this,R.string.feat_power_status),d.status),14,MUTED,false));
    else{
     Power.Now n=Power.at(d,minute);int change=n.change;boolean nextDay=false;
     if(n.off&&change==1440&&next!=null&&next.applies()&&!next.off.isEmpty()&&next.off.get(0)[0]==0){change=next.off.get(0)[1];nextDay=true;}
     t.addView(figure(L.s(this,n.off?R.string.feat_power_off_now:R.string.feat_power_on_now),n.off?GOLD:INK));
     t.addView(text(change<0?L.s(this,R.string.feat_power_no_more):String.format(Locale.ROOT,L.s(this,n.off?R.string.feat_power_until_on:R.string.feat_power_until_off),(nextDay?L.s(this,R.string.feat_power_tomorrow).toLowerCase(Locale.ROOT)+" ":"")+Power.hm(change),duration((nextDay?1440-minute+change:change-minute)*60_000L)),14,MUTED,false));
     gap(t,12);t.setClipChildren(false);t.addView(new Glass.PowerBar(this,d.off,minute,Glass.GOLD_FILL),new LinearLayout.LayoutParams(-1,dp(12)));hours(t);
    }
    if(PowerInfo.emergencyNews(this)&&(d==null||!d.emergency()))t.addView(text(L.s(this,R.string.feat_power_maybe),14,GOLD,false));
    if(sch!=null&&sch.agreement<0.9)t.addView(text(L.s(this,R.string.feat_power_differs),12,GOLD,false));
    if(sch!=null&&sch.checked>0&&System.currentTimeMillis()-sch.checked>3*3600_000L)t.addView(text(String.format(Locale.ROOT,L.s(this,R.string.feat_power_stale),L.age(this,sch.checked,System.currentTimeMillis())),12,GOLD,false));
   }
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(12);body.addView(t,p);
  }
  if(!group.equals("-")&&PowerInfo.feed(this)==null){LinearLayout t=tile();t.setPadding(dp(20),dp(12),dp(20),dp(16));tileHead(t,R.drawable.ic_l_zap,R.string.feat_glance_power);t.addView(text(L.s(this,R.string.feat_power_nofeed_tile),14,MUTED,false));t.setOnClickListener(this::toHome);LinearLayout.LayoutParams q=new LinearLayout.LayoutParams(-1,-2);q.bottomMargin=dp(12);body.addView(t,q);}
  LinearLayout pair=row();pair.setGravity(Gravity.TOP);android.content.SharedPreferences p=Repo.prefs(this);
  try{String b=p.getString("weatherBody","");if(!b.isEmpty()&&place.key.equals(p.getString("weatherKey",""))&&System.currentTimeMillis()-p.getLong("weatherFetched",0)<3*3600_000L){Weather.Data w=Weather.parse(b);int sky=w.code>=0?City.sky(w.code):-1;long now=System.currentTimeMillis();double low=Weather.min(w,now,now+12*3600_000L);boolean night=skyView!=null&&skyView.night;
   LinearLayout t=tile();tileHead(t,sky<0?R.drawable.ic_l_cloud:night&&sky==0?R.drawable.ic_l_moon:night&&sky==1?R.drawable.ic_l_cloud_moon:SKY_ICONS[sky],R.string.feat_weather_title);t.addView(figure(Weather.deg(w.now)+(sky>=0?", "+L.s(this,SKY[sky]):""),INK));if(!Double.isNaN(low))t.addView(text(String.format(Locale.ROOT,L.s(this,R.string.feat_glance_low),Weather.deg(low)),14,MUTED,false));t.setOnClickListener(this::toHome);pair.addView(t,new LinearLayout.LayoutParams(0,-1,1));}}catch(Exception ignored){}
  City.Curfew cf=City.curfew(place.stateId,place.ids,place.names);
  if(cf!=null&&cf.rule!=null){int in=City.curfewIn(cf.rule,minute);LinearLayout t=tile();tileHead(t,R.drawable.ic_l_moon,R.string.feat_glance_curfew);t.addView(figure(Power.hm(cf.rule[0])+"–"+Power.hm(cf.rule[1]),in<=60?GOLD:INK));
   t.addView(text(String.format(Locale.ROOT,L.s(this,in<0?R.string.feat_glance_left:R.string.feat_glance_in),duration(Math.abs(in)*60_000L)),14,MUTED,false));if(cf.varies)t.addView(text(L.s(this,R.string.feat_curfew_check),12,GOLD,false));t.setOnClickListener(this::toHome);LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(0,-1,1);if(pair.getChildCount()>0)tp.leftMargin=dp(12);pair.addView(t,tp);}
  if(pair.getChildCount()==1)pair.getChildAt(0).setPadding(dp(20),dp(12),dp(20),dp(16));
  if(pair.getChildCount()>0){LinearLayout.LayoutParams q=new LinearLayout.LayoutParams(-1,-2);q.bottomMargin=dp(12);body.addView(pair,q);}
 }
 static String vectorKey(Vectors.Item it){return it.target+"|"+(it.to.isEmpty()?String.valueOf(it.bearing):it.to.toLowerCase(Locale.ROOT));}
 static final int[] COMPASS={R.string.feat_dir_0,R.string.feat_dir_1,R.string.feat_dir_2,R.string.feat_dir_3,R.string.feat_dir_4,R.string.feat_dir_5,R.string.feat_dir_6,R.string.feat_dir_7};
 /** Kind with its destination, or with its course, or just the kind when the post names neither. */
 String vectorTitle(String kind,String to,int course){return !to.isEmpty()?kind+" \u2192 "+to:course>=0?kind+" \u00b7 "+L.s(this,COMPASS[Bearing.compass(course)]):kind;}
 List<Vectors.Item> vectorItems(Repo.Snapshot s,boolean[] hasAiOut){
  long now=System.currentTimeMillis();
  List<Engine.Post> pool=new ArrayList<>(recent(s,false));
  if(Repo.airforce!=null&&Repo.airforce.posts!=null)pool.addAll(Repo.airforce.posts);
  List<Vectors.Item> base=Vectors.parse(pool,now,Vectors.MAX_AGE_MS);
  List<Vectors.Item> ai=GeminiVectors.cached(this,now);
  if(hasAiOut!=null&&hasAiOut.length>0)hasAiOut[0]=!ai.isEmpty();
  Map<String,Vectors.Item> merged=new LinkedHashMap<>();
  for(Vectors.Item it:ai)merged.put(vectorKey(it),it);
  for(Vectors.Item it:base){String k=vectorKey(it);if(!merged.containsKey(k))merged.put(k,it);}
  List<Vectors.Item> items=new ArrayList<>(merged.values());
  items.sort((a,b)->a.near==b.near?Long.compare(b.time,a.time):a.near?-1:1);
  return items.size()>4?new ArrayList<>(items.subList(0,4)):items;
 }
 /** Unofficial reported flight directions extracted strictly from fresh monitoring posts; never alters official status. */
 void vectorsCard(Repo.Snapshot s){
  long now=System.currentTimeMillis();
  boolean[] hasAi={false};
  List<Vectors.Item> items=vectorItems(s,hasAi);
  if(items.isEmpty())return;
  LinearLayout c=card(CARD);
  tileHead(c,R.drawable.ic_l_navigation,R.string.feat_vec_title);
  TextView sub=text(L.s(this,hasAi[0]?R.string.feat_vec_sub_ai:R.string.feat_vec_sub),12,FAINT,false);sub.setPadding(0,0,0,dp(8));c.addView(sub);
  for(int i=0;i<items.size();i++){
   Vectors.Item it=items.get(i);
   LinearLayout r=row();r.setGravity(Gravity.TOP);r.setPadding(0,dp(i==0?0:8),0,dp(i==items.size()-1?0:8));
   ImageView arrow=icon(it.bearing>=0?R.drawable.ic_l_navigation:R.drawable.ic_l_locate_fixed,it.near||it.target.equals("ballistic")?Glass.RED:GOLD);
   if(it.bearing>=0)arrow.setRotation(it.bearing);
   LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(dp(18),dp(18));ap.topMargin=dp(2);ap.rightMargin=dp(12);r.addView(arrow,ap);
   LinearLayout col=column();
   String kind=L.s(this,it.target.equals("ballistic")?R.string.feat_vec_ballistic:it.target.equals("kab")?R.string.feat_vec_kab:it.target.equals("drone")?R.string.feat_vec_drone:it.target.equals("missile")?R.string.feat_vec_missile:R.string.feat_vec_target);
   String head=vectorTitle(kind,it.to,it.course?it.bearing:-1);
   col.addView(text(head,15,INK,true));
   if(it.near)col.addView(text(L.s(this,R.string.feat_vec_near),12,Glass.RED,true));
   col.addView(text(it.quote,13,MUTED,false));
   col.addView(text("@"+it.source+" \u00b7 "+L.age(this,it.time,now),12,FAINT,false));
   r.addView(col,new LinearLayout.LayoutParams(0,-2,1));
   c.addView(r);
  }
 }
 /** 0, 6, 12, 18, 24 under a day line. */
 void hours(LinearLayout c){
  LinearLayout r=row();String[] m={"00","06","12","18","24"};for(int i=0;i<5;i++){TextView t=text(m[i],12,FAINT,false);t.setFontFeatureSettings("tnum");t.setGravity(i==0?Gravity.START:i==4?Gravity.END:Gravity.CENTER);r.addView(t,new LinearLayout.LayoutParams(0,-2,i==0||i==4?1:2));}c.addView(r);}
 boolean monitored(){String why=Repo.prefs(this).getString("autoReason","");return MonitorService.enabled(this)&&(MonitorService.running||!(why.equals("limit")||why.equals("blocked")));}
 /** One line when alerts may not reach the user. Each kind can be hidden for a week. */
 void banner(){
  boolean blocked=!mayNotify();if(!blocked&&monitored())return;String key=blocked?"bannerBlocked":"bannerSlow";if(System.currentTimeMillis()-Repo.prefs(this).getLong(key,0)<7L*24*3600_000L)return;
  int msg=blocked?(Voice.on(this)?R.string.feat_banner_blocked_voice:R.string.feat_banner_blocked):R.string.feat_banner_slow;
  boolean urgent=urgent(Repo.get(this));LinearLayout b=card(Glass.TINT_WARN);LinearLayout top=row();LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(dp(20),dp(20));ip.rightMargin=dp(12);top.addView(icon(R.drawable.ic_l_bell_off,GOLD),ip);
  top.addView(text(L.s(this,msg),15,INK,true),new LinearLayout.LayoutParams(0,-2,1));b.addView(top);
  Button on=button(L.s(this,R.string.feat_turn_on),()->{if(blocked)appNotificationSettings();else{MonitorService.enable(this);h.postDelayed(()->{if(visible)render();},300);}});
  LinearLayout acts=row();acts.setPadding(dp(32),dp(12),0,0);acts.addView(on,new LinearLayout.LayoutParams(-2,-2));
  if(!urgent){TextView hide=link(L.s(this,R.string.feat_hide),()->{Repo.prefs(this).edit().putLong(key,System.currentTimeMillis()).apply();render();});hide.setTextColor(MUTED);hide.setPadding(dp(16),dp(10),dp(16),dp(10));acts.addView(hide,new LinearLayout.LayoutParams(-2,-2));}
  b.addView(acts);
 }
 /** Half an hour after an all-clear this phone has seen: how long it was and what to mind outside. */
 void over(Repo.Snapshot s){
  if(!s.valid()||s.state!=0)return;List<AlertHistory.Span> spans=AlertHistory.spans(Repo.history(this));if(spans.isEmpty())return;AlertHistory.Span x=spans.get(spans.size()-1);
  if(x.open()||System.currentTimeMillis()-x.end>30*60_000L)return;
  LinearLayout c=card(CARD);c.addView(text(String.format(Locale.ROOT,L.s(this,R.string.feat_over_title),hhmm(x.end)),17,INK,true));
  if(!x.partial)c.addView(text(String.format(Locale.ROOT,L.s(this,R.string.feat_over_lasted),duration(x.end-x.start)),14,MUTED,false));
  c.addView(text(L.s(this,R.string.feat_over_help),15,INK,false));c.addView(link(L.s(this,R.string.feat_over_memo),()->{openMemos.add("debris");tab=3;render();View head=body.findViewWithTag("memo:debris");if(head!=null&&scroll!=null){ScrollView sv=scroll;sv.post(()->{Rect at=new Rect();try{head.getDrawingRect(at);sv.offsetDescendantRectToMyCoords(head,at);sv.scrollTo(0,Math.max(0,at.top-dp(12)));}catch(IllegalArgumentException ignored){}});}}));
 }
 /** Nearest shelter right in the alert card, only when the position is already allowed and recent. */
 boolean closest(LinearLayout c){
  Place place=Place.current(this);if(!Repo.hasSpots(place)||Repo.spotsFetched(this)==0)return false;
  if((fix==null||SystemClock.elapsedRealtime()-fixAt>120_000)&&!take(5))return false;
  List<Spots.Spot> all=Repo.spotsLocal(this),list=place.kyiv()?Spots.nearest(all,Spots.SHELTER,fix[0],fix[1],3):known(all);if(list.isEmpty())return false;Spots.Spot open=list.get(0);for(Spots.Spot y:list)if((y.flags&Spots.CLOSED)==0){open=y;break;}final Spots.Spot x=open;double far=Spots.meters(fix[0],fix[1],x.lat,x.lon);
  if(x.address.isEmpty()||far>5_000)return false;
  String far1=Spots.distance(far,L.s(this,R.string.feat_unit_m),L.s(this,R.string.feat_unit_km)),head=far1+" · "+L.s(this,R.string.feat_shelter_go);android.text.SpannableString label=new android.text.SpannableString(head+"\n"+x.address);
  label.setSpan(new android.text.style.RelativeSizeSpan(14/17f),head.length(),label.length(),0);
  Button go=primary(button("",()->pointer(x)));go.setText(label);go.setTextSize(17);go.setLineSpacing(dp(2),1);go.setMinHeight(dp(72));go.setMinimumHeight(dp(72));go.setPadding(dp(16),dp(12),dp(16),dp(12));c.addView(go,new LinearLayout.LayoutParams(-1,-2));
  if((x.flags&Spots.CLOSED)!=0)c.addView(text(L.s(this,R.string.feat_near_closed),12,GOLD,false));
  return true;
 }
 /** Offline list with distances and the arrow; the maps app only where there is no stored list. */
 void toShelter(){
  if(!Repo.hasSpots(Place.current(this))||Repo.spotsFetched(this)==0){shelter();return;}
  tab=3;render();if(scroll!=null)scroll.scrollTo(0,0);if(fix==null||SystemClock.elapsedRealtime()-fixAt>120_000)locate();
 }
 /** Says that a channel could not be checked or is still loading. True when its silence means nothing. */
 boolean trouble(LinearLayout c,Repo.Source s,String name,long ttl){
  if(s==null||(s.error.isEmpty()&&!Engine.fresh(s.checked,System.currentTimeMillis(),ttl))){c.addView(text(L.s(this,R.string.ui_050),14,MUTED,false));return true;}
  if(s.error.isEmpty())return false;
  c.addView(text(String.format(Locale.ROOT,L.s(this,R.string.feat_src_failed),name,s.checked>0?moment(s.checked):L.s(this,R.string.feat_never)),14,GOLD,false));return true;
 }
 /** The feed holds only posts about the chosen place. */
 String feedScope(){return String.format(Locale.ROOT,L.s(this,R.string.feat_feed_scope),Place.current(this).label());}
 boolean districtChosen(){return Place.current(this).kyiv()&&!Repo.prefs(this).getString("kyivDistrict","").isEmpty();}
 void brief(Repo.Snapshot s,int limit){
  List<Engine.Post> pp=recent(s,false);int local=0;for(Engine.Post p:pp)if(Place.local(this,p))local++;
  LinearLayout brief=card(CARD);brief.addView(text(L.s(MainActivity.this,R.string.ui_115),19,INK,true));
  boolean mine=districtChosen();brief.addView(text(mine?pp.size()+L.s(MainActivity.this,R.string.ui_007)+local+L.s(MainActivity.this,R.string.ui_004):String.format(Locale.ROOT,L.s(this,R.string.feat_feed_count),pp.size()),13,MUTED,false));
  if(pp.isEmpty())brief.addView(text(L.s(MainActivity.this,R.string.ui_082),14,GOLD,false));
  else{List<List<Engine.Post>> groups=Engine.group(pp);int n=0;for(List<Engine.Post> g:groups){if(n++==limit)break;Engine.Post p=g.get(0);gap(brief,8);brief.addView(text("@"+p.source+" · "+(mine&&Place.local(this,p)?L.s(MainActivity.this,R.string.ui_084):"")+L.age(MainActivity.this,p.time,System.currentTimeMillis()),12,FAINT,false));brief.addView(text(shorten(p.text,240),14,INK,false));}}
  brief.addView(link(L.s(MainActivity.this,R.string.ui_061),()->{tab=1;render();}));
 }
 String duration(long ms){long m=Math.max(0,ms/60_000);if(m>=60&&m%60==0)return String.format(Locale.ROOT,L.s(this,R.string.feat_hours),m/60);return m>=60?String.format(Locale.ROOT,L.s(this,R.string.feat_hours_minutes),m/60,m%60):String.format(Locale.ROOT,L.s(this,R.string.feat_minutes),m);}
 String hhmm(long t){return Engine.clock(t).substring(6,11);}
 void history(){
  long now=System.currentTimeMillis(),from=now-24*3600_000L;String off=Place.current(this).kyiv()?Repo.kyivHistory(this):"";boolean official=!off.isEmpty();
  String json=official?off:Repo.history(this);long seen=AlertHistory.seen(json);
  if(official){Repo.Snapshot cur=Repo.get(this);if(cur.valid()&&cur.state==1)seen=now;}
  List<AlertHistory.Span> spans=new ArrayList<>(AlertHistory.spans(json));Repo.Snapshot live=Repo.get(this);
  // The city's list is read now and then; an alert that has just started is added from the live status.
  if(official&&live.valid()&&live.state==1&&(spans.isEmpty()||!spans.get(spans.size()-1).open())){AlertHistory.Span open=new AlertHistory.Span();open.start=StatusNotifications.start(this,live,new boolean[1]);if(spans.isEmpty()||open.start>=spans.get(spans.size()-1).end)spans.add(open);}
  if(official&&live.valid()&&live.state==0&&!spans.isEmpty()&&spans.get(spans.size()-1).open()){AlertHistory.Span last=spans.get(spans.size()-1);last.end=Math.max(last.start+1,live.since>last.start?live.since:live.checked);}
  AlertHistory.Stats st=AlertHistory.stats(spans,seen,from,now);
  LinearLayout c=card(CARD);c.addView(text(L.s(this,R.string.feat_history_title),17,INK,true));
  if(official)c.addView(text(L.s(this,R.string.feat_history_official),12,FAINT,false));
  List<long[]> blind=AlertHistory.unwatched(json,from,now);long watched=now-from-AlertHistory.total(blind);boolean full=watched>=23*3600_000L;
  if(st.count==0&&!full)c.addView(text(watched<10*60_000L?L.s(this,R.string.feat_history_new):String.format(Locale.ROOT,L.s(this,R.string.feat_history_part),duration(watched)),14,MUTED,false));
  else c.addView(text(st.count==0?L.s(this,R.string.feat_history_none):String.format(Locale.ROOT,L.s(this,R.string.feat_history_summary),st.count,duration(st.total))+(st.active?" · "+L.s(this,R.string.feat_history_active):""),13,st.count==0?MINT:(st.active?RED:INK),false));
  List<long[]> bars=new ArrayList<>();for(AlertHistory.Span sp:spans)bars.add(new long[]{sp.start,AlertHistory.end(sp,seen,now)});
  gap(c,12);c.addView(new Glass.Timeline(this,from,now,bars,blind).reveal("history"),new LinearLayout.LayoutParams(-1,dp(12)));
  LinearLayout scale=row();String[] marks={hhmm(from),hhmm(from+6*3600_000L),hhmm(from+12*3600_000L),hhmm(from+18*3600_000L),L.s(this,R.string.feat_now)};
  for(int i=0;i<marks.length;i++){TextView t=text(marks[i],10,MUTED,false);t.setGravity(i==0?Gravity.START:i==marks.length-1?Gravity.END:Gravity.CENTER);scale.addView(t,new LinearLayout.LayoutParams(0,-2,i==0||i==marks.length-1?1:2));}c.addView(scale);
  int shown=0;for(int i=spans.size()-1;i>=0&&shown<4;i--){AlertHistory.Span sp=spans.get(i);long end=AlertHistory.end(sp,seen,now);if(end<from)break;shown++;
   c.addView(text((sp.partial?"≤ ":"")+hhmm(sp.start)+" – "+(sp.open()&&end==now?L.s(this,R.string.feat_now):hhmm(end))+" · "+duration(end-sp.start)+(sp.partial?" · "+L.s(this,R.string.feat_history_partial):"")+(official&&!AlertHistory.cause(json,sp.start).isEmpty()?" · "+L.causes(this,AlertHistory.cause(json,sp.start)):""),12,sp.open()?RED:MUTED,false));}
  c.addView(text(L.s(this,official?R.string.feat_history_official_note:R.string.feat_history_note),11,MUTED,false));
 }
 void official(){
  Place place=Place.current(this);String[] channels=Regions.channels(place.stateId);
  LinearLayout c=card(CARD);c.addView(text(L.s(this,R.string.feat_official_title),17,INK,true));c.addView(text(place.stateName,14,MUTED,false));
  if(channels.length==0){c.addView(text(L.s(this,R.string.feat_official_unavailable),12,GOLD,false));return;}
  c.addView(text(L.s(this,R.string.feat_official_help),11,MUTED,false));
  for(String ch:channels)if(Regions.UNCONFIRMED.contains(ch))c.addView(text("@"+ch+": "+L.s(this,R.string.feat_official_unconfirmed),11,GOLD,false));
  List<Engine.Post> posts=ImpactReports.official(place,6*3600_000L,3);
  if(posts.isEmpty()){boolean loaded=ImpactReports.latest.key.equals(place.key);c.addView(text(L.s(this,loaded?R.string.feat_official_none:R.string.ui_050),14,MUTED,false));}
  Repo.Snapshot live=Repo.get(this);long start=urgent(live)?StatusNotifications.start(this,live,new boolean[1]):0;boolean marked=false;
  for(Engine.Post p:posts){boolean before=p.time<start;if(before&&!marked){marked=true;gap(c,12);c.addView(text(L.s(this,R.string.feat_before_alert),14,MUTED,true));}
   gap(c,8);Repo.Source src=ImpactReports.source(p.source);boolean stale=src==null||!src.error.isEmpty()||!Engine.fresh(src.checked,System.currentTimeMillis(),Engine.STATUS_TTL);
   c.addView(text("@"+p.source+" · "+L.age(this,p.time,System.currentTimeMillis())+(stale?" · "+L.s(this,R.string.ui_013).trim():""),12,stale?GOLD:FAINT,false));
   String cut=tight(p.text);TextView body=text(cut.length()>320?cut.substring(0,320)+"…":cut,14,before?MUTED:INK,false);body.setTextIsSelectable(true);c.addView(body);
   c.addView(link(L.s(this,R.string.ui_054),()->open(p.url)));}
  ViewGroup chs=links();for(String ch:channels)chs.addView(link("@"+ch,()->open("https://t.me/"+ch)));c.addView(chs);
 }
 /** Why there is no schedule for today: our download, the supplier, or this queue. */
 String powerMissing(Power.Schedule sch,java.time.LocalDate day){
  if(Repo.prefs(this).getBoolean("powerError",false))return L.s(this,R.string.feat_power_failed);if(sch==null)return L.s(this,R.string.feat_power_loading);
  if(Power.covers(PowerInfo.body(this),day.toString()))return String.format(Locale.ROOT,L.s(this,R.string.feat_power_queue_none),PowerInfo.choice(this));
  return String.format(Locale.ROOT,L.s(this,R.string.feat_power_unpublished),String.format(Locale.ROOT,"%02d.%02d",day.getDayOfMonth(),day.getMonthValue()));}
 void power(){
  android.content.SharedPreferences p=Repo.prefs(this);Power.Feed feed=PowerInfo.feed(this);String group=PowerInfo.choice(this);
  if(group.equals("-"))return;
  LinearLayout c=card(CARD);c.addView(text(L.s(this,R.string.feat_power_title),17,INK,true));
  if(feed==null){c.addView(text(L.s(this,R.string.feat_power_nofeed),14,MUTED,false));return;}
  if(group.isEmpty()){c.addView(text(feed.operator,14,MUTED,false));c.addView(text(L.s(this,R.string.feat_power_choose_help),12,MUTED,false));
   gap(c,12);c.addView(primary(button(L.s(this,R.string.feat_power_choose),this::chooseGroup)),new LinearLayout.LayoutParams(-1,-2));
   ViewGroup l=links();if(Power.feeds(feed.state).size()>1)l.addView(link(L.s(this,R.string.feat_power_operator),this::chooseFeed));l.addView(link(L.s(this,R.string.feat_power_site),()->open(feed.site)));l.addView(link(L.s(this,R.string.feat_power_hide),()->{PowerInfo.choose(this,"-");render();}));c.addView(l);return;}
  c.addView(text(String.format(Locale.ROOT,L.s(this,R.string.feat_power_source),feed.operator,group),14,MUTED,false));
  if(PowerInfo.emergencyNews(this))c.addView(text(L.s(this,R.string.feat_power_maybe),14,GOLD,false));
  Power.Schedule sch=PowerInfo.plan(this);
  java.time.ZonedDateTime kyiv=java.time.ZonedDateTime.now(java.time.ZoneId.of("Europe/Kyiv"));String today=kyiv.toLocalDate().toString(),tomorrow=kyiv.toLocalDate().plusDays(1).toString();int minute=kyiv.getHour()*60+kyiv.getMinute();
  Power.Day d=Power.forDate(sch,today),next=Power.forDate(sch,tomorrow);
  if(d==null){c.addView(text(powerMissing(sch,kyiv.toLocalDate()),14,GOLD,false));}
  else{
   if(d.emergency()){gap(c,8);c.addView(text(L.s(this,R.string.feat_power_emergency_title),24,GOLD,true));c.addView(text(L.s(this,R.string.feat_power_emergency_help),14,MUTED,false));}
   else if(d.applies()){Power.Now n=Power.at(d,minute);int change=n.change;boolean nextDay=false;
    if(n.off&&change==1440&&next!=null&&next.applies()&&!next.off.isEmpty()&&next.off.get(0)[0]==0){change=next.off.get(0)[1];nextDay=true;}
    gap(c,8);LinearLayout big=row();big.addView(new Glass.Orb(this,n.off?GOLD:MINT,false),powerDot());
    TextView st=text(L.s(this,n.off?R.string.feat_power_off_now:R.string.feat_power_on_now),24,INK,true);st.setPadding(dp(8),0,0,0);big.addView(st,new LinearLayout.LayoutParams(0,-2,1));c.addView(big);
    if(change<0)c.addView(text(L.s(this,R.string.feat_power_no_more),14,MUTED,false));
    else{int mins=nextDay?1440-minute+change:change-minute;TextView when=text(String.format(Locale.ROOT,L.s(this,n.off?R.string.feat_power_until_on:R.string.feat_power_until_off),(nextDay?L.s(this,R.string.feat_power_tomorrow).toLowerCase(Locale.ROOT)+" ":"")+Power.hm(change),duration(mins*60_000L)),15,n.off?GOLD:INK,true);c.addView(when);}
   }
   dayBlock(c,L.s(this,R.string.feat_power_today),d,minute);
  }
  if(next!=null)dayBlock(c,L.s(this,R.string.feat_power_tomorrow),next,-1);
  if(d!=null){LinearLayout legend=row();legend.setPadding(0,dp(8),0,0);boolean em=d.emergency()||(next!=null&&next.emergency());
   if(d.applies()||(next!=null&&next.applies())){legendItem(legend,Glass.solid(this,Glass.ON_FILL,3,0),L.s(this,R.string.feat_power_legend_on));legendItem(legend,Glass.solid(this,Glass.GOLD_FILL,3,0),L.s(this,R.string.feat_power_legend_off));}
   if(em)legendItem(legend,new Glass.Hatch(this),L.s(this,R.string.feat_power_legend_unknown));c.addView(legend);}
  if(sch!=null&&sch.checked>0&&System.currentTimeMillis()-sch.checked>3*3600_000L)c.addView(text(String.format(Locale.ROOT,L.s(this,R.string.feat_power_stale),L.age(this,sch.checked,System.currentTimeMillis())),13,GOLD,false));
  else if(sch!=null&&sch.agreement<0.9)c.addView(text(L.s(this,R.string.feat_power_differs),13,GOLD,false));
  long fetched=p.getLong("powerFetched",0);
  if(sch!=null&&fetched>0){String upd=sch.updated;try{upd=Engine.clock(java.time.OffsetDateTime.parse(sch.updated).toInstant().toEpochMilli()).substring(0,11);}catch(Exception ignored){}
   TextView t=text(String.format(Locale.ROOT,L.s(this,R.string.feat_power_updated),upd,L.age(this,fetched,System.currentTimeMillis())),11,MUTED,false);c.addView(t);}
  c.addView(text(L.s(this,R.string.feat_power_note),11,MUTED,false));
  if(!feed.official){final Power.Schedule src=sch;boolean named=src!=null&&!src.source.isEmpty();c.addView(text(String.format(Locale.ROOT,L.s(this,R.string.feat_power_unofficial),named?src.source:"Wattlo"),12,FAINT,false));
   ViewGroup from=links();if(named&&src.sourceUrl.startsWith("https://"))from.addView(link(src.source,()->open(src.sourceUrl)));from.addView(link("Wattlo",()->open(Power.WATTLO)));c.addView(from);}
  ViewGroup l=links();l.addView(link(L.s(this,R.string.feat_power_change),this::chooseGroup));if(Power.feeds(feed.state).size()>1)l.addView(link(L.s(this,R.string.feat_power_operator),this::chooseFeed));l.addView(link(L.s(this,R.string.feat_power_site),()->open(feed.site)));c.addView(l);
 }
 void dayBlock(LinearLayout c,String label,Power.Day d,int now){
  gap(c,16);LinearLayout head=row();head.addView(text(label,14,INK,true),new LinearLayout.LayoutParams(0,-2,1));
  if(d.applies()&&!d.off.isEmpty()){TextView t=text(String.format(Locale.ROOT,L.s(this,R.string.feat_power_total),duration(Power.total(d)*60_000L)),12,GOLD,false);head.addView(t);}
  else if(d.emergency())head.addView(text(L.s(this,R.string.feat_power_emergency_day),12,GOLD,false));
  c.addView(head);
  if(d.waiting()){c.addView(text(L.s(this,R.string.feat_power_waiting),14,MUTED,false));return;}
  if(!d.applies()&&!d.emergency()){c.addView(text(String.format(Locale.ROOT,L.s(this,R.string.feat_power_status),d.status),14,MUTED,false));return;}
  gap(c,8);c.addView(new Glass.PowerGrid(this,d.off,now,d.emergency()).reveal("power"+now/1440+(now<0?"next":"")),new LinearLayout.LayoutParams(-1,-2));
  if(d.applies()){gap(c,4);if(d.off.isEmpty())c.addView(text(L.s(this,R.string.feat_power_none_day),14,MINT,false));
   else{List<String> parts=new ArrayList<>();for(int[] o:d.off)parts.add(Power.hm(o[0])+"–"+Power.hm(o[1]));TextView t=text(String.join("  ·  ",parts),14,MUTED,false);c.addView(t);}}
 }
 void legendItem(LinearLayout row,android.graphics.drawable.Drawable mark,String label){View sw=new View(this);sw.setBackground(mark);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(10),dp(10));lp.rightMargin=dp(4);row.addView(sw,lp);
  TextView t=text(label,12,FAINT,false);t.setPadding(0,0,dp(12),0);row.addView(t);}
 static final int[] DISTRICT_NAMES={R.string.feat_district_holosiiv,R.string.feat_district_darnytsia,R.string.feat_district_desna,R.string.feat_district_dnipro,R.string.feat_district_obolon,R.string.feat_district_pechersk,R.string.feat_district_podil,R.string.feat_district_sviatoshyn,R.string.feat_district_solomianka,R.string.feat_district_shevchenko};
 String districtName(String key){for(int i=0;i<Home.DISTRICTS.length;i++)if(Home.DISTRICTS[i].equals(key))return L.s(this,DISTRICT_NAMES[i]);return L.s(this,R.string.feat_home_district_all);}
 void chooseDistrict(){
  String cur=Repo.prefs(this).getString("kyivDistrict","");String[] items=new String[DISTRICT_NAMES.length+1];items[0]=L.s(this,R.string.feat_home_district_all);int sel=0;
  for(int i=0;i<DISTRICT_NAMES.length;i++){items[i+1]=L.s(this,DISTRICT_NAMES[i]);if(Home.DISTRICTS[i].equals(cur))sel=i+1;}
  sheet(new AlertDialog.Builder(this).setTitle(L.s(this,R.string.feat_district_dialog)).setSingleChoiceItems(items,sel,(d,w)->{Repo.prefs(this).edit().putString("kyivDistrict",w==0?"":Home.DISTRICTS[w-1]).apply();d.dismiss();render();}).setNegativeButton(L.s(this,R.string.ui_062),null).show());
 }
 /** Home card: weather (and frost during outages) everywhere; heating and water news for Kyiv. */
 void home(){
  utilityDigestCard();
  Place place=Place.current(this);android.content.SharedPreferences p=Repo.prefs(this);long now=System.currentTimeMillis();
  Weather.Data w=null;try{String b=p.getString("weatherBody","");if(!b.isEmpty()&&place.key.equals(p.getString("weatherKey","")))w=Weather.parse(b);}catch(Exception ignored){}
  List<String> channels=new ArrayList<>();if(!place.kyiv()){for(String ch:City.utilities(place.stateId,place.names))channels.add(ch);channels.addAll(Arrays.asList(Regions.channels(place.stateId)));}
  if(w==null&&!place.kyiv()&&channels.isEmpty())return;
  LinearLayout c=card(CARD);c.addView(text(L.s(this,channels.isEmpty()&&!place.kyiv()?R.string.feat_weather_title:R.string.feat_home_title),17,INK,true));
  if(w!=null){
   LinearLayout r=row();TextView big=text(Weather.deg(w.now),32,INK,true);r.addView(big);
   LinearLayout col=column();col.setPadding(dp(12),0,0,0);double low=Weather.min(w,now,now+12*3600_000L);
   if(!Double.isNaN(w.feels))col.addView(text(String.format(Locale.ROOT,L.s(this,R.string.feat_weather_feels),Weather.deg(w.feels)),14,MUTED,false));
   if(!Double.isNaN(low))col.addView(text(String.format(Locale.ROOT,L.s(this,R.string.feat_weather_low),Weather.deg(low)),14,MUTED,false));
   r.addView(col,new LinearLayout.LayoutParams(0,-2,1));c.addView(r);
   String frost=frostWarning(w,now);if(frost!=null){gap(c,8);c.addView(text(frost,14,GOLD,true));}
   forecast(c,w);
  }
  air(c);
  if(place.kyiv()){
   gap(c,12);LinearLayout dr=row();String dk=p.getString("kyivDistrict","");dr.addView(text(String.format(Locale.ROOT,L.s(this,R.string.feat_home_district),districtName(dk)),14,MUTED,false),new LinearLayout.LayoutParams(0,-2,1));dr.addView(link(L.s(this,R.string.feat_home_change),this::chooseDistrict));c.addView(dr);
   List<Engine.Post> posts=new ArrayList<>();List<Repo.Source> srcs=new ArrayList<>();if(Repo.heat!=null)srcs.add(Repo.heat);if(ImpactReports.latest.key.equals(place.key))for(Repo.Source x:ImpactReports.latest.sources)if(!x.name.equals(ImpactReports.DSNS))srcs.add(x);
   for(Repo.Source src:srcs)for(Engine.Post post:src.posts)if(Engine.fresh(post.time,now,48*3600_000L)&&Home.related(post.text)&&Home.district(post.text,dk)>=0)posts.add(post);
   posts.sort((a,b)->Long.compare(b.time,a.time));
   if(!trouble(c,Repo.heat,Home.HEAT,20*60_000L)&&posts.isEmpty())c.addView(text(L.s(this,R.string.feat_home_none),14,MUTED,false));
   int n=0;for(Engine.Post post:posts){if(n++==3)break;gap(c,8);boolean mine=Home.district(post.text,dk)==1;
    c.addView(text("@"+post.source+" · "+L.age(this,post.time,now)+(mine?" · "+L.s(this,R.string.feat_home_mine):""),12,mine?ACCENT:FAINT,false));
    TextView body=text(shorten(post.text,260),14,INK,false);body.setTextIsSelectable(true);c.addView(body);c.addView(link(L.s(this,R.string.ui_054),()->open(post.url)));}
   c.addView(text(L.s(this,R.string.feat_home_help),12,FAINT,false));
  }else if(!channels.isEmpty())utilities(c,place,channels,now);
  if(w!=null){long f=p.getLong("weatherFetched",0);c.addView(text(L.s(this,R.string.feat_weather_source)+(f>0?" · "+L.age(this,f,now):""),12,FAINT,false));}
 }
 /** Power, heating and water news outside Kyiv: official channels of the oblast, its power company and its main city. */
 void utilities(LinearLayout c,Place place,List<String> channels,long now){
  gap(c,12);c.addView(text(L.s(this,R.string.feat_util_title),15,INK,true));
  List<Repo.Source> srcs=new ArrayList<>(Repo.utility);if(ImpactReports.latest.key.equals(place.key))srcs.addAll(ImpactReports.latest.sources);
  List<Engine.Post> posts=new ArrayList<>();boolean read=false;for(Repo.Source src:srcs){if(!channels.contains(src.name))continue;read|=src.checked>0;for(Engine.Post post:src.posts)if(Engine.fresh(post.time,now,48*3600_000L)&&City.utility(post.text)&&place.scope(this,post.text)!=Local.OTHER)posts.add(post);}
  posts.sort((a,b)->Long.compare(b.time,a.time));
  if(posts.isEmpty())c.addView(text(L.s(this,read?R.string.feat_util_none:R.string.ui_050),14,MUTED,false));
  Map<String,Integer> seen=new HashMap<>();int n=0;for(Engine.Post post:posts){if(n==3)break;int used=seen.merge(post.source+(post.text.toLowerCase(Locale.ROOT).contains("\u0433\u0440\u0430\u0444\u0456\u043a")?"+":""),1,Integer::sum);if(used>1)continue;n++;gap(c,8);c.addView(text("@"+post.source+" · "+L.age(this,post.time,now),12,FAINT,false));
   TextView b=text(shorten(post.text,260),14,INK,false);b.setTextIsSelectable(true);c.addView(b);c.addView(link(L.s(this,R.string.ui_054),()->open(post.url)));}
  boolean unsure=false;for(String ch:channels)unsure|=Regions.UNCONFIRMED.contains(ch);
  c.addView(text(String.format(Locale.ROOT,L.s(this,unsure?R.string.feat_util_help_mixed:R.string.feat_util_help),"@"+String.join(", @",channels)),12,FAINT,false));
 }
 /** Frost warning only when the cold overlaps a planned outage in the next 24 h, or emergency outages are on. */
 String frostWarning(Weather.Data w,long now){
  PowerInfo.Info pi=null;try{pi=PowerInfo.get(this);}catch(Exception ignored){}
  if(pi!=null&&pi.emergency){double m=Weather.min(w,now,now+12*3600_000L);if(!Double.isNaN(m)&&m<=Weather.FROST)return String.format(Locale.ROOT,L.s(this,R.string.feat_frost_emergency),Weather.deg(m));return null;}
  long[] next=null;try{next=PowerInfo.nextOutageOrNow(this);}catch(Exception ignored){}
  if(next==null||next[0]>now+24*3600_000L)return null;double m=Weather.min(w,next[0],next[1]);
  return !Double.isNaN(m)&&m<=Weather.FROST?String.format(Locale.ROOT,L.s(this,R.string.feat_frost_outage),Weather.deg(m),hhmm(next[0])):null;
 }
 void homeTab(){
  curfew();power();energy();home();city();rail();rates();
  if(body.getChildCount()==0){LinearLayout c=card(CARD);c.addView(text(L.s(this,R.string.feat_tab_home),17,INK,true));c.addView(text(L.s(this,R.string.feat_home_empty),14,MUTED,false));
   c.addView(link(L.s(this,R.string.feat_power_dialog),this::chooseGroup));}
 }
 String dayName(String iso,int index){
  if(index==0)return L.s(this,R.string.feat_forecast_today);if(index==1)return L.s(this,R.string.feat_power_tomorrow);
  try{java.time.DayOfWeek dw=java.time.LocalDate.parse(iso).getDayOfWeek();String n=dw.getDisplayName(java.time.format.TextStyle.FULL_STANDALONE,Locale.forLanguageTag(L.code(this)));return n.substring(0,1).toUpperCase(Locale.ROOT)+n.substring(1);}catch(Exception e){return iso;}
 }
 static final int[] SKY={R.string.feat_sky_0,R.string.feat_sky_1,R.string.feat_sky_2,R.string.feat_sky_3,R.string.feat_sky_4,R.string.feat_sky_5,R.string.feat_sky_6};
 static final int[] AIR={R.string.feat_air_0,R.string.feat_air_1,R.string.feat_air_2,R.string.feat_air_3,R.string.feat_air_4,R.string.feat_air_5};
 /** Three-day forecast rows and the air-quality line, appended to the home card. */
 void forecast(LinearLayout c,Weather.Data w){
  if(w==null||w.days.isEmpty())return;gap(c,12);double lo=Double.MAX_VALUE,hi=-Double.MAX_VALUE;for(Weather.Day d:w.days){if(!Double.isNaN(d.min))lo=Math.min(lo,d.min);if(!Double.isNaN(d.max))hi=Math.max(hi,d.max);}
  for(int i=0;i<w.days.size();i++){Weather.Day day=w.days.get(i);LinearLayout r=row();r.setPadding(0,dp(8),0,0);int sky=day.code>=0?City.sky(day.code):-1;
   r.addView(text(dayName(day.date,i),14,INK,true),new LinearLayout.LayoutParams(dp(84),-2));
   View ic=sky<0?new View(this):icon(SKY_ICONS[sky],MUTED);LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(dp(20),dp(20));ip.rightMargin=dp(8);r.addView(ic,ip);
   boolean range=!Double.isNaN(day.min)&&!Double.isNaN(day.max);TextView a=text(range?Weather.deg(day.min):"",14,MUTED,false),b=text(range?Weather.deg(day.max):"",14,INK,true);
   for(TextView x:new TextView[]{a,b}){x.setGravity(Gravity.END);x.setFontFeatureSettings("tnum");}r.addView(a,new LinearLayout.LayoutParams(dp(40),-2));
   LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,dp(4),1);bp.setMargins(dp(12),0,0,0);r.addView(range?new Glass.Range(this,lo,hi,day.min,day.max).reveal("range"+i):new View(this),bp);r.addView(b,new LinearLayout.LayoutParams(dp(40),-2));c.addView(r);
   StringBuilder sb=new StringBuilder();if(sky>=0)sb.append(L.s(this,SKY[sky]));
   if(!Double.isNaN(day.wind))sb.append(sb.length()>0?" · ":"").append(String.format(Locale.ROOT,L.s(this,R.string.feat_wind),Math.round(day.wind)));
   if(!Double.isNaN(day.rain)&&day.rain>=0.5)sb.append(sb.length()>0?" · ":"").append(String.format(Locale.ROOT,L.s(this,R.string.feat_rain),String.format(Locale.ROOT,"%.1f",day.rain)));
   TextView meta=text(sb.toString(),12,FAINT,false);meta.setPadding(dp(84),0,0,0);c.addView(meta);}
 }
 static final int[] SKY_ICONS={R.drawable.ic_l_sun,R.drawable.ic_l_cloud,R.drawable.ic_l_cloud_fog,R.drawable.ic_l_cloud_drizzle,R.drawable.ic_l_cloud_rain,R.drawable.ic_l_cloud_snow,R.drawable.ic_l_cloud_lightning};
 void air(LinearLayout c){
  android.content.SharedPreferences p=Repo.prefs(this);Place place=Place.current(this);City.Air a=null;
  try{String b=p.getString("airBody","");if(!b.isEmpty()&&place.key.equals(p.getString("airKey","")))a=City.air(b);}catch(Exception ignored){}
  if(a==null||a.aqi<0)return;int lvl=City.airLevel(a.aqi);gap(c,12);
  LinearLayout r=row();r.addView(text(L.s(this,R.string.feat_air_title),14,INK,true),new LinearLayout.LayoutParams(dp(84),-2));
  TextView t=text(String.format(Locale.ROOT,L.s(this,R.string.feat_air_line),L.s(this,AIR[lvl]),a.aqi,City.money(a.pm25).replace(".00","")),14,lvl<=1?MINT:lvl==2?INK:lvl==3?GOLD:RED,false);r.addView(t,new LinearLayout.LayoutParams(0,-2,1));c.addView(r);
  if(lvl>=3)c.addView(text(L.s(this,R.string.feat_air_advice),14,GOLD,false));
  c.addView(text(L.s(this,R.string.feat_air_source),12,FAINT,false));
 }
 void curfew(){
  Place place=Place.current(this);City.Curfew cf=City.curfew(place.stateId,place.ids,place.names);if(cf==null)return;int[] rule=cf.rule;
  if(rule==null){LinearLayout none=card(CARD);none.addView(text(L.s(this,R.string.feat_curfew_title),17,INK,true));none.addView(text(L.s(this,R.string.feat_curfew_none),15,MINT,true));none.addView(text(L.s(this,R.string.feat_curfew_source_ua),12,FAINT,false));return;}
  java.time.ZonedDateTime k=java.time.ZonedDateTime.now(java.time.ZoneId.of("Europe/Kyiv"));int in=City.curfewIn(rule,k.getHour()*60+k.getMinute());
  LinearLayout c=card(CARD);LinearLayout head=row();head.addView(text(L.s(this,R.string.feat_curfew_title),17,INK,true),new LinearLayout.LayoutParams(0,-2,1));
  TextView hours=text(Power.hm(rule[0])+"–"+Power.hm(rule[1]),14,MUTED,false);head.addView(hours);c.addView(head);
  TextView st=text(String.format(Locale.ROOT,L.s(this,in<0?R.string.feat_curfew_on:R.string.feat_curfew_until),duration(Math.abs(in)*60_000L)),15,in<0?GOLD:(in<=60?GOLD:INK),true);c.addView(st);
  List<int[]> span=new ArrayList<>();if(rule[0]<rule[1])span.add(rule);else{span.add(new int[]{rule[0],1440});span.add(new int[]{0,rule[1]});}
  gap(c,12);c.setClipChildren(false);c.addView(new Glass.PowerBar(this,span,k.getHour()*60+k.getMinute(),ACCENT),new LinearLayout.LayoutParams(-1,dp(12)));hours(c);
  if(cf.varies)c.addView(text(L.s(this,R.string.feat_curfew_varies),13,GOLD,false));
  c.addView(text(L.s(this,place.stateId.equals("31")||place.stateId.equals("14")?R.string.feat_curfew_source:R.string.feat_curfew_source_ua),12,FAINT,false));
 }
 /** Kyiv metro and surface transport changes from their official channels. */
 void city(){
  Place place=Place.current(this);if(!place.kyiv())return;long now=System.currentTimeMillis();
  LinearLayout c=card(CARD);c.addView(text(L.s(this,R.string.feat_city_title),17,INK,true));
  Repo.Source m=Repo.metro;Engine.Post newest=m==null||m.posts.isEmpty()?null:m.posts.get(0);
  for(Engine.Post x:m==null?new ArrayList<Engine.Post>():m.posts)if(newest==null||x.time>newest.time)newest=x;
  boolean quietMetro=trouble(c,m,City.METRO,20*60_000L);
  if(newest==null||!Engine.fresh(newest.time,now,24*3600_000L)){if(!quietMetro)c.addView(text(L.s(this,R.string.feat_metro_none),14,MUTED,false));}
  else{int st=City.metroState(newest.text);gap(c,4);
   c.addView(text(L.s(this,st==City.METRO_NORMAL?R.string.feat_metro_normal:st==City.METRO_CHANGED?R.string.feat_metro_changed:R.string.feat_metro_unknown),15,st==City.METRO_NORMAL?MINT:st==City.METRO_CHANGED?GOLD:INK,true));
   c.addView(text("@"+City.METRO+" · "+L.age(this,newest.time,now),12,FAINT,false));
   if(st!=City.METRO_NORMAL){TextView b=text(shorten(newest.text,260),14,INK,false);b.setTextIsSelectable(true);c.addView(b);}
   final Engine.Post np=newest;c.addView(link(L.s(this,R.string.ui_054),()->open(np.url)));}
  gap(c,8);c.addView(text(L.s(this,R.string.feat_transit_title),15,INK,true));
  Repo.Source tr=Repo.transit;List<Engine.Post> tp=new ArrayList<>();if(tr!=null)for(Engine.Post x:tr.posts)if(Engine.fresh(x.time,now,12*3600_000L))tp.add(x);
  tp.sort((a,b)->Long.compare(b.time,a.time));
  if(!trouble(c,tr,City.TRANSIT,20*60_000L)&&tp.isEmpty())c.addView(text(L.s(this,R.string.feat_transit_none),14,MUTED,false));
  int n=0;for(Engine.Post x:tp){if(n++==2)break;gap(c,4);c.addView(text("@"+City.TRANSIT+" · "+L.age(this,x.time,now),12,FAINT,false));TextView b=text(shorten(x.text,220),14,INK,false);b.setTextIsSelectable(true);c.addView(b);}
  ViewGroup l=links();l.addView(link("@"+City.METRO,()->open("https://t.me/"+City.METRO)));l.addView(link("@"+City.TRANSIT,()->open("https://t.me/"+City.TRANSIT)));c.addView(l);
  c.addView(text(L.s(this,R.string.feat_city_help),12,FAINT,false));
 }
 void rates(){
  android.content.SharedPreferences p=Repo.prefs(this);String body=p.getString("ratesBody","");
  LinearLayout c=card(CARD);c.addView(text(L.s(this,R.string.feat_rates_title),17,INK,true));
  if(body.isEmpty()){c.addView(text(L.s(this,R.string.feat_rates_loading),14,MUTED,false));return;}
  Map<String,City.Rate> rates;String[] date=new String[1];try{rates=City.nbu(body,date);}catch(Exception e){c.addView(text(L.s(this,R.string.feat_rates_loading),14,MUTED,false));return;}
  String mono=p.getString("monoBody","");if(!mono.isEmpty())try{City.mono(mono,rates);}catch(Exception ignored){}
  LinearLayout head=row();head.setPadding(0,dp(8),0,dp(4));head.addView(text("",12,FAINT,false),new LinearLayout.LayoutParams(dp(56),-2));head.addView(text(L.s(this,R.string.feat_rates_nbu),12,FAINT,false),new LinearLayout.LayoutParams(dp(88),-2));head.addView(text(L.s(this,R.string.feat_rates_bank),12,FAINT,false),new LinearLayout.LayoutParams(0,-2,1));c.addView(head);
  for(City.Rate r:rates.values()){if(Double.isNaN(r.official))continue;LinearLayout row=row();row.setPadding(0,dp(4),0,dp(4));
   row.addView(text(r.code,15,INK,true),new LinearLayout.LayoutParams(dp(56),-2));TextView of=text(City.money(r.official),15,INK,false);of.setFontFeatureSettings("tnum");row.addView(of,new LinearLayout.LayoutParams(dp(88),-2));
   String bank=!Double.isNaN(r.buy)?String.format(Locale.ROOT,L.s(this,R.string.feat_rates_buy_sell),City.money(r.buy),City.money(r.sell)):!Double.isNaN(r.sell)?String.format(Locale.ROOT,L.s(this,R.string.feat_rates_cross),City.money(r.sell)):"—";
   TextView bk=text(bank,14,MUTED,false);bk.setFontFeatureSettings("tnum");row.addView(bk,new LinearLayout.LayoutParams(0,-2,1));c.addView(row);}
  long mf=p.getLong("monoFetched",0);c.addView(text(String.format(Locale.ROOT,L.s(this,R.string.feat_rates_note),date[0]==null?"—":date[0],mf>0?L.age(this,mf,System.currentTimeMillis()):"—"),12,FAINT,false));
 }
 /** Recent last-known position if location is already allowed; never asks, never stored. */
 double[] lastFix(){return lastKnown(30);}
 double[] lastKnown(int minutes){android.location.Location x=lastLocation(minutes);return x==null?null:new double[]{x.getLatitude(),x.getLongitude()};}
 /** Uses a position the phone already has, with its real age. */
 boolean take(int minutes){android.location.Location x=lastLocation(minutes);if(x==null)return false;use(x);return true;}
 void use(android.location.Location x){fix=new double[]{x.getLatitude(),x.getLongitude()};fixAt=x.getElapsedRealtimeNanos()>0?x.getElapsedRealtimeNanos()/1_000_000:SystemClock.elapsedRealtime();}
 boolean locateSilent;android.location.LocationListener listener;final Runnable locateTimeout=()->{boolean silent=locateSilent;stopLocating();if(!silent)Toast.makeText(this,L.s(this,R.string.geo_unavailable),Toast.LENGTH_LONG).show();if(visible)render();};
 void stopLocating(){h.removeCallbacks(locateTimeout);if(listener!=null)try{getSystemService(android.location.LocationManager.class).removeUpdates(listener);}catch(Exception ignored){}listener=null;locating=false;}
 android.location.Location lastLocation(int minutes){
  if(checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED&&checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED)return null;
  android.location.LocationManager lm=getSystemService(android.location.LocationManager.class);android.location.Location best=null;
  for(String pr:new String[]{android.location.LocationManager.GPS_PROVIDER,android.location.LocationManager.NETWORK_PROVIDER})try{android.location.Location x=lm.getLastKnownLocation(pr);
   if(x!=null&&(SystemClock.elapsedRealtimeNanos()-x.getElapsedRealtimeNanos())<minutes*60_000_000_000L&&(best==null||x.getAccuracy()<best.getAccuracy()))best=x;}catch(Exception ignored){}
  return best;
 }
 /** One-shot position for the "nearest" search: used in memory only, never stored. */
 void locate(){
  final boolean silent=quiet;quiet=false;locateAt=SystemClock.elapsedRealtime();
  if(checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED&&checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},18);return;}
  android.location.LocationManager lm=getSystemService(android.location.LocationManager.class);stopLocating();
  if(take(2)){render();return;}
  locating=true;locateSilent=silent;render();
  listener=new android.location.LocationListener(){@Override public void onLocationChanged(android.location.Location x){stopLocating();use(x);if(visible)render();}
   @Override public void onProviderEnabled(String p){} @Override public void onProviderDisabled(String p){} @Override public void onStatusChanged(String p,int s2,Bundle b){}};
  boolean asked=false;for(String pr:new String[]{android.location.LocationManager.GPS_PROVIDER,android.location.LocationManager.NETWORK_PROVIDER})try{if(lm.isProviderEnabled(pr)){lm.requestLocationUpdates(pr,1000,0,listener,Looper.getMainLooper());asked=true;}}catch(Exception ignored){}
  if(!asked){stopLocating();if(!silent)Toast.makeText(this,L.s(this,R.string.geo_unavailable),Toast.LENGTH_LONG).show();render();return;}
  h.postDelayed(locateTimeout,30_000);
 }
 void route(Spots.Spot x){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(String.format(Locale.ROOT,"geo:%.5f,%.5f?q=%.5f,%.5f(%s)",x.lat,x.lon,x.lat,x.lon,Uri.encode(x.address)))));}catch(Exception e){open(String.format(Locale.ROOT,"https://www.google.com/maps/search/?api=1&query=%.5f,%.5f",x.lat,x.lon));}}
 static final int[] AMENITY={R.string.feat_am_heat,R.string.feat_am_generator,R.string.feat_am_charge,R.string.feat_am_water,R.string.feat_am_internet,R.string.feat_am_mobile,R.string.feat_am_aid};
 /** Nearest shelters, invincibility points and water pumps from the city's open data, stored on the phone. */
 void nearest(){
  Place place=Place.current(this);boolean kyiv=place.kyiv();
  LinearLayout c=card(CARD);c.addView(text(L.s(this,kyiv?R.string.feat_near_title:R.string.feat_near_title_ua),17,INK,true));
  if(!Repo.hasSpots(place)){c.addView(text(L.s(this,R.string.feat_near_nodata),14,MUTED,false));gap(c,8);c.addView(primary(button(L.s(this,R.string.feat_search_maps),this::shelter)),new LinearLayout.LayoutParams(-1,-2));return;}
  long got=Repo.spotsFetched(this);
  if(got==0){long bad=Repo.spotsError(this);c.addView(text(bad>0&&!Repo.extraBusy.get()?String.format(Locale.ROOT,L.s(this,R.string.feat_near_failed),moment(bad)):L.s(this,kyiv?R.string.feat_near_loading:R.string.feat_near_loading_ua),14,bad>0?GOLD:MUTED,false));
   if(bad>0)c.addView(link(L.s(this,R.string.feat_near_retry),()->{Repo.spotsRetry(this);Repo.refresh(this,()->{if(visible)render();});}));gap(c,8);c.addView(primary(button(L.s(this,R.string.feat_search_maps),this::shelter)),new LinearLayout.LayoutParams(-1,-2));return;}
  if(fix==null){c.addView(text(L.s(this,kyiv?R.string.feat_near_help:R.string.feat_near_help_ua),14,MUTED,false));gap(c,8);
   c.addView(primary(button(L.s(this,locating?R.string.geo_wait:R.string.feat_near_find),this::locate)),new LinearLayout.LayoutParams(-1,-2));c.addView(link(L.s(this,R.string.feat_search_maps),this::shelter));}
  else{
   c.addView(text(String.format(Locale.ROOT,L.s(this,R.string.feat_fix_age),L.age(this,System.currentTimeMillis()-(SystemClock.elapsedRealtime()-fixAt),System.currentTimeMillis())),12,MUTED,false));
   List<Spots.Spot> all=Repo.spotsLocal(this);String mU=L.s(this,R.string.feat_unit_m),kU=L.s(this,R.string.feat_unit_km);
   int[][] groups={{Spots.SHELTER,3,R.string.feat_near_shelters},{Spots.POINT,2,R.string.feat_near_points},{Spots.PUMP,1,R.string.feat_near_pumps}};
   for(int[] g:groups){List<Spots.Spot> list=kyiv?Spots.nearest(all,g[0],fix[0],fix[1],g[1]):g[0]==Spots.SHELTER?known(all):new ArrayList<>();if(list.isEmpty()){if(!kyiv&&g[0]==Spots.SHELTER){c.addView(text(L.s(this,R.string.feat_near_none),14,GOLD,false));c.addView(link("shelters.dsns.gov.ua",()->open(Spots.DSNS)));}continue;}
    if(!kyiv&&Spots.meters(fix[0],fix[1],list.get(0).lat,list.get(0).lon)>20_000){gap(c,8);c.addView(text(L.s(this,R.string.feat_near_far),13,GOLD,false));}
    gap(c,12);c.addView(text(L.s(this,g[2]),15,INK,true));
    for(Spots.Spot x:list){gap(c,4);LinearLayout r=row();TextView d=text(Spots.distance(Spots.meters(fix[0],fix[1],x.lat,x.lon),mU,kU),14,ACCENT,true);d.setFontFeatureSettings("tnum");r.addView(d,new LinearLayout.LayoutParams(dp(64),-2));
     LinearLayout col=column();col.addView(text(x.address.isEmpty()?L.s(this,Repo.detailsBusy()?R.string.feat_near_address_wait:R.string.feat_near_noaddress):x.address,15,x.address.isEmpty()?MUTED:INK,false));
     StringBuilder meta=new StringBuilder();if(!x.title.isEmpty())meta.append(x.title);if(!x.hours.isEmpty()){if(meta.length()>0)meta.append(" · ");meta.append(x.hours);}
     if(x.kind==Spots.SHELTER&&x.access){if(meta.length()>0)meta.append(" · ");meta.append(L.s(this,R.string.feat_near_access));}
     if(x.kind==Spots.POINT){List<String> am=new ArrayList<>();for(int k=0;k<AMENITY.length;k++)if((x.flags&(1<<k))!=0)am.add(L.s(this,AMENITY[k]));if(!am.isEmpty()){if(meta.length()>0)meta.append(" · ");meta.append(String.join(", ",am));}}
     if(meta.length()>0)col.addView(text(meta.toString(),12,MUTED,false));if(x.kind==Spots.SHELTER&&(x.flags&Spots.CLOSED)!=0)col.addView(text(L.s(this,R.string.feat_near_closed),12,GOLD,false));r.addView(col,new LinearLayout.LayoutParams(0,-2,1));
     ViewGroup acts=links();if(x.kind==Spots.SHELTER)acts.addView(link(L.s(this,R.string.feat_arrow),()->pointer(x)));acts.addView(link(L.s(this,R.string.feat_near_route),()->route(x)));col.addView(acts);r.setGravity(Gravity.TOP);c.addView(r);}}
   ViewGroup l=links();l.addView(link(L.s(this,R.string.feat_near_again),()->{fix=null;locate();}));l.addView(link(L.s(this,R.string.feat_search_maps),this::shelter));c.addView(l);
  }
  gap(c,8);c.addView(text(String.format(Locale.ROOT,L.s(this,kyiv?R.string.feat_near_source:R.string.feat_near_source_ua),Repo.spotsCount(this),L.age(this,got,System.currentTimeMillis())),12,FAINT,false));
 }
 Pointer pointer;
 void pointer(Spots.Spot x){if(fix==null)return;pointer=new Pointer(this,x,fix[0],fix[1]);pointer.show();}
 /** The nearest shelters of the DSNS register people can actually enter; records are read from the internet once and then kept. */
 List<Spots.Spot> known(List<Spots.Spot> all){
  // Records are asked for only until four open shelters are known; closed ones make room for the next nearest.
  List<Spots.Spot> out=new ArrayList<>(),ask=new ArrayList<>();
  for(Spots.Spot x:Spots.nearest(all,Spots.SHELTER,fix[0],fix[1],60)){if(out.size()==4||(!out.isEmpty()&&Spots.meters(fix[0],fix[1],x.lat,x.lon)>10_000))break;Spots.Spot[] full=Repo.spotCached(this,x.id);if(full==null){out.add(x);ask.add(x);}else if(full[0]!=null)out.add(full[0]);}
  Repo.spotDetails(this,ask,()->{if(visible)render();});return out;
 }
 /** Official Air Force threat posts; during an alert always shown, otherwise only when something concerns the region. */
 void airforce(boolean alert){
  Repo.Source af=Repo.airforce;if(af==null){if(!alert)return;af=new Repo.Source(City.AIRFORCE);}Place place=Place.current(this);long now=System.currentTimeMillis();
  List<Engine.Post> mine=new ArrayList<>(),general=new ArrayList<>();
  for(Engine.Post x:af.posts){if(!Engine.fresh(x.time,now,(alert?90:60)*60_000L))continue;int scope=place.scope(this,x.text);if(scope==Local.OTHER)continue;int k=scope==Local.MINE?2:City.airforce(x.text,place.stateId);if(k==2)mine.add(x);else if(k==1)general.add(x);}
  if(!alert&&mine.isEmpty())return;
  mine.sort((a,b)->Long.compare(b.time,a.time));general.sort((a,b)->Long.compare(b.time,a.time));List<Engine.Post> show=new ArrayList<>(mine);for(Engine.Post x:general)if(show.size()<3)show.add(x);
  LinearLayout c=card(CARD);c.addView(text(L.s(this,R.string.feat_af_title),17,INK,true));c.addView(text(L.s(this,R.string.feat_af_help),12,FAINT,false));
  if(!trouble(c,Repo.airforce,City.AIRFORCE,5*60_000L)&&show.isEmpty())c.addView(text(L.s(this,R.string.feat_af_none),14,MUTED,false));
  int n=0;for(Engine.Post x:show){if(n++==3)break;boolean m=mine.contains(x);gap(c,8);c.addView(text("@"+City.AIRFORCE+" · "+L.age(this,x.time,now)+(m?" · "+L.s(this,R.string.feat_af_mine):""),12,m?GOLD:FAINT,m));
   TextView b=text(shorten(x.text,260),15,INK,false);b.setTextIsSelectable(true);c.addView(b);}
  c.addView(link("@"+City.AIRFORCE,()->open("https://t.me/"+City.AIRFORCE)));
 }
 /** Ukrenergo writes for the whole country, so its posts are shown everywhere, whichever oblasts they name. */
 void energy(){
  Repo.Source e=Repo.energy;if(e==null)return;long now=System.currentTimeMillis();List<Engine.Post> list=new ArrayList<>();
  for(Engine.Post x:e.posts)if(Engine.fresh(x.time,now,36*3600_000L)&&City.energy(x.text))list.add(x);list.sort((a,b)->Long.compare(b.time,a.time));
  LinearLayout c=card(CARD);c.addView(text(L.s(this,R.string.feat_energy_title),17,INK,true));
  if(!trouble(c,e,City.ENERGY,25*60_000L)&&list.isEmpty())c.addView(text(L.s(this,R.string.feat_energy_none),14,MUTED,false));
  int n=0;for(Engine.Post x:list){if(n++==2)break;gap(c,8);c.addView(text("@"+City.ENERGY+" · "+L.age(this,x.time,now)+(Regions.mentions(Place.current(this).stateId,x.text)?" · "+L.s(this,R.string.feat_energy_mine):""),12,FAINT,false));TextView b=text(shorten(x.text,n==1?900:300),14,INK,false);b.setTextIsSelectable(true);c.addView(b);c.addView(link(L.s(this,R.string.ui_054),()->open(x.url)));}
  c.addView(text(L.s(this,R.string.feat_energy_help),12,FAINT,false));
 }
 void editRoute(){
  EditText f=new EditText(this);f.setSingleLine(true);f.setText(Repo.prefs(this).getString("railRoute",""));f.setHint(L.s(this,R.string.feat_rail_hint));f.setTextColor(INK);
  LinearLayout box=column();box.setPadding(dp(20),dp(8),dp(20),0);box.addView(f);
  sheet(new AlertDialog.Builder(this).setTitle(L.s(this,R.string.feat_rail_title)).setView(box).setPositiveButton(L.s(this,R.string.ui_075),(d,w)->{Repo.prefs(this).edit().putString("railRoute",f.getText().toString().trim()).remove("energyAt").apply();Repo.refresh(this,()->{if(visible)render();});render();}).setNegativeButton(L.s(this,R.string.ui_062),null).show());
 }
 void rail(){
  String route=Repo.prefs(this).getString("railRoute","").trim();LinearLayout c=card(CARD);c.addView(text(L.s(this,R.string.feat_rail_title),17,INK,true));
  if(route.isEmpty()){c.addView(text(L.s(this,R.string.feat_rail_help),14,MUTED,false));c.addView(link(L.s(this,R.string.feat_rail_set),this::editRoute));return;}
  LinearLayout r=row();r.addView(text(route,14,MUTED,false),new LinearLayout.LayoutParams(0,-2,1));r.addView(link(L.s(this,R.string.feat_home_change),this::editRoute));c.addView(r);
  Repo.Source rs=Repo.rail;long now=System.currentTimeMillis();List<String> st=City.stations(route);List<Engine.Post> list=new ArrayList<>();
  if(rs!=null)for(Engine.Post x:rs.posts)if(Engine.fresh(x.time,now,24*3600_000L)&&City.rail(x.text,st))list.add(x);list.sort((a,b)->Long.compare(b.time,a.time));
  if(!trouble(c,rs,City.RAIL,25*60_000L)&&list.isEmpty())c.addView(text(L.s(this,R.string.feat_rail_none),14,MUTED,false));
  int n=0;for(Engine.Post x:list){if(n++==3)break;gap(c,8);c.addView(text("@"+City.RAIL+" · "+L.age(this,x.time,now),12,FAINT,false));TextView b=text(shorten(x.text,260),14,INK,false);b.setTextIsSelectable(true);c.addView(b);c.addView(link(L.s(this,R.string.ui_054),()->open(x.url)));}
 }
 void dial(String n){try{startActivity(new Intent(Intent.ACTION_DIAL,Uri.parse("tel:"+n)));}catch(Exception ignored){}}
 static final String DSNS_ALERT="https://bezpeka.dsns.gov.ua/materials/pravyla-povedinky-pid-chas-povitryanoyi-tryvohy",DSNS_SHELTER="https://bezpeka.dsns.gov.ua/materials/yak-obraty-ukryttya-u-razi-povitryanoyi-tryvohy",
  DSNS_DEBRIS="https://bezpeka.dsns.gov.ua/materials/minna-bezpeka-pislya-obstrilu-shcho-potribno-znaty",DSNS_RUBBLE="https://bezpeka.dsns.gov.ua/materials/yak-diyaty-yakshcho-opynylysya-pid-zavalamy",
  DSNS_BAG="https://bezpeka.dsns.gov.ua/materials/shcho-varto-poklasty-u-tryvozhnu-valizu",MOZ_AID="https://moz.gov.ua/uploads/7/36235-dn_488_15_03_2022_dod.pdf";
 /** Safety tab: emergency numbers, shelters, offline memos paraphrased from DSNS/MOZ (with sources), emergency bag checklist. */
 /** Maps tab: the official alert map first, then useful unofficial maps, each opened in the in-app map screen. */
 void openMap(View v,Maps.Entry m){v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);Intent i=new Intent(this,MapActivity.class).putExtra(MapActivity.EXTRA_MAP,m.key);double[] at=Maps.local(m)?(fix!=null?fix:lastFix()):null;if(at!=null)i.putExtra("lat",at[0]).putExtra("lon",at[1]);startActivity(i);}
 void maps(){
  boolean kyiv=Place.current(this).kyiv();Repo.Overview o=Repo.overview;LinearLayout hero=card(CARD);hero.setPadding(0,dp(12),0,dp(4));
  List<MapVectors.Mark> marks=mapMarks();LinearLayout live=column();live.setPadding(dp(12),0,dp(12),0);liveMap(live,marks,256);hero.addView(live);
  if(!marks.isEmpty()){TextView mn=text(L.s(this,R.string.feat_vec_map_note),12,FAINT,false);mn.setPadding(dp(20),dp(4),dp(20),0);hero.addView(mn);}
  if(!o.valid()){TextView old=text(L.s(this,R.string.feat_ukraine_stale),12,GOLD,false);old.setPadding(dp(20),dp(4),dp(20),0);hero.addView(old);}mapRow(hero,Maps.ALERTS);
  LinearLayout c=card(CARD);c.setPadding(0,dp(8),0,dp(8));
  for(Maps.Entry m:Maps.ALL){if(m==Maps.ALERTS||Maps.local(m)&&(m==Maps.SHELTERS_UA?kyiv||!Repo.hasSpots(Place.current(this)):!kyiv))continue;mapRow(c,m);}
  TextView note=text(L.s(this,R.string.feat_maps_help),12,FAINT,false);note.setPadding(dp(4),0,dp(4),dp(8));body.addView(note);
 }
 void mapRow(LinearLayout c,Maps.Entry m){
  LinearLayout r=row();r.setPadding(dp(20),dp(12),dp(16),dp(12));r.setBackground(touch(16));ImageView ic=icon(mapIcon(m.key),INK);ic.setBackground(Glass.solid(this,Glass.RAISED,12,0));ic.setPadding(dp(10),dp(10),dp(10),dp(10));r.addView(ic,new LinearLayout.LayoutParams(dp(40),dp(40)));
  LinearLayout col=column();col.setPadding(dp(16),0,dp(8),0);col.addView(text(L.s(this,m.title),15,INK,true));col.addView(text(L.s(this,m.help),14,MUTED,false));
  col.addView(text(L.s(this,m.official?R.string.feat_map_official:R.string.feat_map_unofficial)+" · "+m.host,12,m.official?Glass.POS:FAINT,false));
  r.addView(col,new LinearLayout.LayoutParams(0,-2,1));r.addView(icon(R.drawable.ic_l_chevron_right,FAINT),new LinearLayout.LayoutParams(dp(20),dp(20)));r.setOnClickListener(v->openMap(v,m));Motion.press(r);c.addView(r,new LinearLayout.LayoutParams(-1,-2));
 }
 static int mapIcon(String key){switch(key){case "shelters":case "shelters_ua":return R.drawable.ic_l_warehouse;case "power":return R.drawable.ic_l_zap;case "front":return R.drawable.ic_l_flag;case "air":return R.drawable.ic_l_leaf;case "radiation":return R.drawable.ic_l_radiation;case "fire":return R.drawable.ic_l_flame;case "wind":return R.drawable.ic_l_wind;default:return R.drawable.ic_l_siren;}}
 void safety(Repo.Snapshot s){
  boolean alert=urgent(s);nearest();if(alert){memos(true);numbers();}else{numbers();memos(false);}
 }
 void numbers(){
  Place place=Place.current(this);LinearLayout c=card(CARD);c.addView(text(L.s(this,R.string.feat_safety_title),17,INK,true));
  int[][] nums={{101,R.string.feat_num_101},{102,R.string.feat_num_102},{103,R.string.feat_num_103},{112,R.string.feat_num_112}};android.content.res.Configuration cfg=getResources().getConfiguration();int per=cfg.fontScale>1.15f||cfg.screenWidthDp<360?2:4;
  for(int i=0;i<4;i+=per){LinearLayout row=row();for(int k=i;k<i+per;k++){String n=""+nums[k][0];LinearLayout b=column();b.setGravity(Gravity.CENTER);b.setPadding(0,dp(12),0,dp(12));b.setBackground(Glass.pill(this,0));Motion.press(b);
    b.addView(figure(n,INK),new LinearLayout.LayoutParams(-2,-2));TextView small=text(L.s(this,nums[k][1]),12,MUTED,false);small.setSingleLine(true);b.addView(small,new LinearLayout.LayoutParams(-2,-2));
    b.setContentDescription(n+", "+L.s(this,nums[k][1]));b.setOnClickListener(v->{v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);dial(n);});addWeighted(row,b);}c.addView(row,bleed(i==0?12:8));}
  ViewGroup l=links();if(place.kyiv())l.addView(link(L.s(this,R.string.feat_shelter_map),()->open("https://kyivcity.gov.ua/news/shelters_map/")));else if(Repo.hasSpots(place))l.addView(link(L.s(this,R.string.feat_map_shelter_title_ua),()->open(Spots.DSNS)));l.addView(link(L.s(this,R.string.feat_nezlamnist),()->open("https://nezlamnist.gov.ua/")));c.addView(l);
  if(!place.kyiv())c.addView(text(L.s(this,R.string.feat_points_help),12,FAINT,false));
 }
 void memos(boolean alert){
  // Open the two most urgent memos once when an alert starts; the user can still close them.
  if(alert&&!memoAuto){openMemos.add("alert");openMemos.add("nocover");memoAuto=true;}else if(!alert)memoAuto=false;
  Object[][] memos={{"alert",R.string.feat_memo_alert_t,R.string.feat_memo_alert_b,DSNS_ALERT},{"nocover",R.string.feat_memo_nocover_t,R.string.feat_memo_nocover_b,DSNS_SHELTER},
   {"outside",R.string.feat_memo_outside_t,R.string.feat_memo_outside_b,DSNS_ALERT},{"hit",R.string.feat_memo_hit_t,R.string.feat_memo_hit_b,DSNS_RUBBLE},
   {"debris",R.string.feat_memo_debris_t,R.string.feat_memo_debris_b,DSNS_DEBRIS},{"bleed",R.string.feat_memo_bleed_t,R.string.feat_memo_bleed_b,MOZ_AID}};
  LinearLayout m=card(CARD);m.addView(text(L.s(this,R.string.feat_memo_title),17,INK,true));m.addView(text(L.s(this,R.string.feat_memo_help),12,FAINT,false));
  for(Object[] memo:memos){String key=(String)memo[0];boolean open=openMemos.contains(key);gap(m,8);
   LinearLayout head=row();head.setPadding(0,dp(8),0,dp(8));head.addView(text(L.s(this,(Integer)memo[1]),15,INK,true),new LinearLayout.LayoutParams(0,-2,1));
   ImageView arrow=icon(R.drawable.ic_l_chevron_down,MUTED);arrow.setRotation(open?180:0);head.addView(arrow,new LinearLayout.LayoutParams(dp(20),dp(20)));head.setTag("memo:"+key);head.setMinimumHeight(dp(48));head.setBackground(touch(8));m.addView(head);if(Build.VERSION.SDK_INT>=30)head.setStateDescription(L.s(this,open?R.string.feat_open_state:R.string.feat_closed_state));
   LinearLayout more=column();more.setVisibility(open?View.VISIBLE:View.GONE);TextView b=text(L.s(this,(Integer)memo[2]),15,INK,false);b.setLineSpacing(dp(4),1);more.addView(b);String url=(String)memo[3];more.addView(link(L.s(this,url.contains("moz")?R.string.feat_memo_source_moz:R.string.feat_memo_source_dsns),()->open(url)));m.addView(more);
   head.setOnClickListener(v->{boolean now=!openMemos.remove(key);if(now)openMemos.add(key);if(Build.VERSION.SDK_INT>=30)head.setStateDescription(L.s(this,now?R.string.feat_open_state:R.string.feat_closed_state));Motion.layout(body);more.setVisibility(now?View.VISIBLE:View.GONE);if(Motion.on())arrow.animate().rotation(now?180:0).setDuration(280).setInterpolator(Motion.EASE).start();else arrow.setRotation(now?180:0);});
   line(m);
  }
 }
 static final String[] BAG={"docs","money","power","radio","light","aid","meds","water","food","clothes","hygiene","tools","contacts"};
 static final int[] BAG_TEXT={R.string.feat_bag_docs,R.string.feat_bag_money,R.string.feat_bag_power,R.string.feat_bag_radio,R.string.feat_bag_light,R.string.feat_bag_aid,R.string.feat_bag_meds,R.string.feat_bag_water,R.string.feat_bag_food,R.string.feat_bag_clothes,R.string.feat_bag_hygiene,R.string.feat_bag_tools,R.string.feat_bag_contacts};
 void bag(){
  android.content.SharedPreferences p=Repo.prefs(this);LinearLayout c=card(CARD);int done=0;for(String k:BAG)if(p.getBoolean("bag_"+k,false))done++;
  LinearLayout head=row();head.addView(text(L.s(this,R.string.feat_bag_title),17,INK,true),new LinearLayout.LayoutParams(0,-2,1));TextView cnt=text(done+" / "+BAG.length,14,done==BAG.length?MINT:MUTED,true);cnt.setFontFeatureSettings("tnum");head.addView(cnt);c.addView(head);
  Glass.Progress bar=new Glass.Progress(this,done/(float)BAG.length);LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-1,dp(4));bl.setMargins(0,dp(8),0,dp(8));c.addView(bar,bl);
  for(int i=0;i<BAG.length;i++){String k=BAG[i];CheckBox cb=new CheckBox(this);cb.setText(L.s(this,BAG_TEXT[i]));cb.setTextColor(INK);cb.setTextSize(15);cb.setButtonTintList(android.content.res.ColorStateList.valueOf(ACCENT));cb.setChecked(p.getBoolean("bag_"+k,false));cb.setPadding(dp(8),dp(8),0,dp(8));
   cb.setOnCheckedChangeListener((b,on)->{p.edit().putBoolean("bag_"+k,on).apply();int n=0;for(String x:BAG)if(p.getBoolean("bag_"+x,false))n++;cnt.setText(n+" / "+BAG.length);cnt.setTextColor(n==BAG.length?MINT:MUTED);bar.set(n/(float)BAG.length);});LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.leftMargin=-dp(7);c.addView(cb,cp);}
  long checked=p.getLong("bagChecked",0),now=System.currentTimeMillis();boolean stale=checked==0||now-checked>30L*24*3600_000L;
  gap(c,8);c.addView(text(checked==0?L.s(this,R.string.feat_bag_never):String.format(Locale.ROOT,L.s(this,R.string.feat_bag_checked),Engine.clock(checked).substring(0,5)),14,stale?GOLD:MUTED,false));
  ViewGroup l=links();l.addView(link(L.s(this,R.string.feat_bag_mark),()->{p.edit().putLong("bagChecked",System.currentTimeMillis()).apply();render();}));l.addView(link(L.s(this,R.string.feat_memo_source_dsns),()->open(DSNS_BAG)));c.addView(l);
 }
 void chooseGroup(){
  List<String> groups=new ArrayList<>();try{groups=Power.groups(PowerInfo.body(this));}catch(Exception ignored){}
  Power.Feed feed=PowerInfo.feed(this);if(feed==null)return;
  if(groups.isEmpty()&&feed.id.equals("kyiv"))for(int i=1;i<=60;i++)groups.add(i+".1");
  if(groups.isEmpty()){Toast.makeText(this,L.s(this,R.string.feat_power_loading),Toast.LENGTH_SHORT).show();Repo.powerNow(this);Repo.refresh(this,()->{if(visible)render();});return;}
  int sel=groups.indexOf(PowerInfo.choice(this));String[] items=groups.toArray(new String[0]);
  sheet(new AlertDialog.Builder(this).setTitle(L.s(this,R.string.feat_power_dialog)).setSingleChoiceItems(items,sel,(dlg,w)->{
   PowerInfo.choose(this,items[w]);dlg.dismiss();powerChanged();
  }).setNeutralButton(L.s(this,R.string.feat_power_hide),(dlg,w)->{PowerInfo.choose(this,"-");PowerInfo.schedule(this);render();}).setNegativeButton(L.s(this,R.string.ui_062),null).show());
 }
 /** Dnipropetrovsk oblast has two suppliers with different groups. */
 void chooseFeed(){
  Power.Feed cur=PowerInfo.feed(this);if(cur==null)return;List<Power.Feed> feeds=Power.feeds(cur.state);String[] items=new String[feeds.size()];for(int i=0;i<items.length;i++)items[i]=feeds.get(i).operator;
  sheet(new AlertDialog.Builder(this).setTitle(L.s(this,R.string.feat_power_operator)).setSingleChoiceItems(items,feeds.indexOf(cur),(dlg,w)->{
   Repo.prefs(this).edit().putString("powerFeed:"+Place.current(this).stateId,feeds.get(w).id).apply();dlg.dismiss();powerChanged();}).setNegativeButton(L.s(this,R.string.ui_062),null).show());
 }
 void powerChanged(){PowerInfo.schedule(this);Repo.powerNow(this);render();Repo.refresh(this,()->{if(visible)render();});}
 List<MapVectors.Mark> mapMarks(){return MapVectors.resolve(vectorItems(Repo.get(this),null));}
 /** The app's own map: pinch, drag, tap a territory. It never leaves the app. */
 AlertMap liveMap(LinearLayout c,List<MapVectors.Mark> marks,int height){
  Repo.Overview o=Repo.overview;AlertMap[] ref={null};LinearLayout bar=row();TextView say=text("",13,MUTED,false);say.setPadding(0,0,dp(8),0);
  AlertMap map=new AlertMap(this,o.ids,Place.current(this).ids,o.valid()).marks(marks).onMark(this::showMark).animated().interactive(cam,()->{sayPick(say,ref[0]);say.announceForAccessibility(say.getText());});ref[0]=map;map.setTag("map");
  map.setContentDescription(L.s(this,R.string.feat_ukraine_title));if(height>0)map.setOnClickListener(v->bigMap());
  c.addView(map,new LinearLayout.LayoutParams(-1,height>0?dp(height):0,height>0?0:1));
  ImageView minus=iconButton(R.drawable.ic_l_minus,R.string.feat_map_out,()->map.zoom(.4f)),plus=iconButton(R.drawable.ic_l_plus,R.string.feat_map_in,()->map.zoom(2.5f));
  map.onMove(()->{minus.setAlpha(cam.z>1.01f?1:.38f);plus.setAlpha(cam.z<AlertMap.Cam.MAX-.01f?1:.38f);sayPick(say,map);});
  bar.setMinimumHeight(dp(48));bar.addView(say,new LinearLayout.LayoutParams(0,-2,1));bar.addView(minus,new LinearLayout.LayoutParams(dp(48),dp(48)));bar.addView(plus,new LinearLayout.LayoutParams(dp(48),dp(48)));
  if(height>0)bar.addView(iconButton(R.drawable.ic_l_maximize,R.string.feat_map_full,this::bigMap),new LinearLayout.LayoutParams(dp(48),dp(48)));
  LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-1,-2);if(height>0)bl.rightMargin=-dp(12);c.addView(bar,bl);sayPick(say,map);return map;
 }
 /** State of the picked territory in words. Old data never reads as "no alert". */
 void sayPick(TextView t,AlertMap map){
  AlertMap.Shape s=map.picked();String v;int col=MUTED;
  if(s==null)v=L.s(this,R.string.feat_map_hint);
  else{List<AlertMap.Shape> l=AlertMap.at(cam.px,cam.py);String n=s.rank==1?s.name:s.name+", "+l.get(0).name;int st;
   if(!map.live){st=R.string.feat_map_pick_old;col=GOLD;}else if(map.alerts.contains(s.id)){st=R.string.feat_map_pick_alert;col=RED;}
   else{boolean part=false;for(String id:map.alerts){AlertMap.Shape x=AlertMap.shapes().get(id);if(x!=null&&x.rank>s.rank&&s.contains(x.insideX(),x.insideY())){part=true;break;}}st=part?R.string.feat_map_pick_part:R.string.feat_map_pick_none;col=part?GOLD:MINT;}
   v=String.format(Locale.ROOT,L.s(this,st),n);}
  if(!v.contentEquals(t.getText()))t.setText(v);t.setTextColor(col);
 }
 /** The same map on the whole screen, refreshed in place. */
 void bigMap(){
  if(mapFill!=null)return;LinearLayout page=column();page.setBackgroundColor(Glass.BG);LinearLayout bar=row();bar.setPadding(dp(20),dp(12),dp(8),dp(4));
  LinearLayout names=column();names.addView(text(L.s(this,R.string.feat_ukraine_title),20,INK,true));TextView age=text("",12,MUTED,false);names.addView(age);bar.addView(names,new LinearLayout.LayoutParams(0,-2,1));page.addView(bar);
  LinearLayout box=column();box.setPadding(dp(12),0,dp(12),dp(8));page.addView(box,new LinearLayout.LayoutParams(-1,0,1));AlertMap map=liveMap(box,mapMarks(),0);
  Dialog d=new Dialog(this,Glass.style(this));d.requestWindowFeature(Window.FEATURE_NO_TITLE);bar.addView(link(L.s(this,R.string.feat_arrow_close),d::dismiss));d.setContentView(page);Window w=d.getWindow();
  if(w!=null){w.setLayout(-1,-1);w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Glass.BG));if(Build.VERSION.SDK_INT>=35)page.setOnApplyWindowInsetsListener((v,x)->{android.graphics.Insets in=x.getInsets(WindowInsets.Type.systemBars());v.setPadding(in.left,in.top,in.right,in.bottom);return x;});}
  TextView note=text(L.s(this,R.string.feat_vec_map_note),12,FAINT,false);box.addView(note);
  Runnable fill=()->{Repo.Overview o=Repo.overview;boolean live=o.valid();List<MapVectors.Mark> marks=mapMarks();map.update(o.ids,live,marks);note.setVisibility(marks.isEmpty()?View.GONE:View.VISIBLE);
   age.setText(!live?L.s(this,R.string.feat_ukraine_stale):L.age(this,o.checked,System.currentTimeMillis()));age.setTextColor(live?MUTED:GOLD);sayPick((TextView)((LinearLayout)box.getChildAt(1)).getChildAt(0),map);};
  fill.run();mapFill=fill;dialogs.add(d);d.setOnDismissListener(x->{if(mapFill==fill)mapFill=null;if(visible)render();});d.show();
 }
 void ukraine(){
  Repo.Overview o=Repo.overview;boolean live=o.valid();
  LinearLayout c=card(CARD);LinearLayout head=row();head.addView(text(L.s(this,R.string.feat_ukraine_title),17,INK,true),new LinearLayout.LayoutParams(0,-2,1));
  if(o.checked>0){TextView age=text(L.age(this,o.checked,System.currentTimeMillis()),11,live?MUTED:GOLD,false);head.addView(age);}c.addView(head);
  List<MapVectors.Mark> marks=mapMarks();gap(c,8);liveMap(c,marks,236);
  if(!marks.isEmpty())c.addView(text(L.s(this,R.string.feat_vec_map_note),12,FAINT,false));
  if(!live){c.addView(text(L.s(this,R.string.feat_ukraine_stale),13,GOLD,false));}
  else{
   List<String> states=new ArrayList<>();int partial=0;for(String id:o.ids){int r=AlertMap.rank(id);if(r==1){String n=AlertMap.shortName(id);if(n!=null)states.add(n);}else partial++;}
   Collections.sort(states);
   if(o.ids.isEmpty())c.addView(text(L.s(this,R.string.feat_ukraine_none),13,MINT,false));
   else{c.addView(text(String.format(Locale.ROOT,L.s(this,R.string.feat_ukraine_summary),states.size(),partial),13,RED,true));if(!states.isEmpty())c.addView(text(String.join(" · ",states),12,INK,false));}
  }
  c.addView(text(L.s(this,R.string.feat_ukraine_note),11,MUTED,false));
  c.addView(link(L.s(this,R.string.feat_map_site),()->startActivity(new Intent(this,MapActivity.class))));
 }
 void shelter(){
  try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("geo:0,0?q="+Uri.encode(L.s(this,R.string.feat_shelter_query)))));}
  catch(Exception e){open("https://www.google.com/maps/search/"+Uri.encode(L.s(this,R.string.feat_shelter_query)));}
 }
 void share(Repo.Snapshot s){
  String msg=Place.current(this).label()+": "+headline(s)+"\n"+s.provider(this)+(s.checked>0?" · "+L.s(this,R.string.feat_checked).trim()+" "+hhmm(s.checked):"");
  try{startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,msg),L.s(this,R.string.feat_share)));}catch(Exception ignored){}
 }
 void handleAction(Intent i){
  String a=i==null?null:i.getAction();if(a==null)return;
  if(a.equals("ua.skycalm.app.MAP")){i.setAction(null);startActivity(new Intent(this,MapActivity.class));}
  else if(a.equals("ua.skycalm.app.REPORTS")){i.setAction(null);tab=3;render();}
  else if(a.equals("ua.skycalm.app.SHELTER")){i.setAction(null);toShelter();}
  else if(a.equals("ua.skycalm.app.LOCATE")){i.setAction(null);pickLocation();}
 }
 @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);if(i.getAction()!=null&&i.getAction().startsWith("ua.skycalm.app.")||i.getBooleanExtra("refresh",false))closeDialogs();}
 List<Engine.Post> recent(Repo.Snapshot s,boolean includeArchive){
  List<Engine.Post> all=new ArrayList<>();long now=System.currentTimeMillis();
  for(Repo.Source src:s.sources)for(Engine.Post p:src.posts){boolean current=src.error.isEmpty()&&Engine.fresh(src.checked,now,Engine.STATUS_TTL)&&Engine.fresh(p.time,now,Engine.RECENT);if(includeArchive||current)if(tab!=1||!localOnly||!districtChosen()||Place.local(this,p))all.add(p);}
  all.sort((a,b)->Long.compare(b.time,a.time));return all;
 }
 /** Filter switch drawn as a button: the chosen one has the accent outline. */
 Button chip(String label,boolean on,Runnable run){Button b=button(label,run);b.setTextColor(on?INK:MUTED);b.setBackground(on?Glass.solid(this,Glass.RAISED,10,Glass.ACCENT):Glass.ripple(this,Glass.solid(this,0,10,Glass.HAIR_STRONG),10,0x1fffffff));b.setSelected(on);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,-2);p.rightMargin=dp(8);b.setLayoutParams(p);return b;}
 void info(int title,int text){LinearLayout box=column();box.setPadding(dp(24),dp(8),dp(24),0);box.addView(text(L.s(this,text),15,INK,false));sheet(new AlertDialog.Builder(this).setTitle(L.s(this,title)).setView(box).setPositiveButton(android.R.string.ok,null).show());}
 void feed(Repo.Snapshot s){
  LinearLayout top=column();top.setPadding(dp(4),0,dp(4),0);body.addView(top);LinearLayout head=row();head.addView(text(feedScope(),14,MUTED,false),new LinearLayout.LayoutParams(0,-2,1));TextView how=link(L.s(this,R.string.feat_how),()->info(R.string.feat_how,R.string.ui_074));how.setPadding(dp(12),dp(10),0,dp(10));head.addView(how);top.addView(head);
  LinearLayout chips=row();if(districtChosen())chips.addView(chip(L.s(this,R.string.feat_chip_mine),localOnly,()->{localOnly=!localOnly;render();}));chips.addView(chip(L.s(this,R.string.feat_chip_archive),archive,()->{archive=!archive;render();}));top.addView(chips);gap(top,12);
  if(!archive)vectorsCard(s);
  List<List<Engine.Post>> groups=GeminiVectors.groupSmart(recent(s,archive));
  if(groups.isEmpty()){LinearLayout empty=card(CARD);empty.addView(text(L.s(this,localOnly||archive?R.string.feat_feed_filtered:R.string.ui_044),17,INK,true));empty.addView(text(L.s(this,R.string.ui_063),14,MUTED,false));empty.addView(link(L.s(this,R.string.feat_sources_state),()->{tab=5;render();}));}
  feedCards(s,groups,60);
  // Monitoring channels are silent for hours when it is calm: show what they wrote before, marked as old.
  if(groups.isEmpty()&&!archive){List<List<Engine.Post>> before=GeminiVectors.groupSmart(recent(s,true));if(!before.isEmpty()){TextView t=text(L.s(this,R.string.feat_feed_before),17,INK,true);t.setPadding(dp(4),dp(12),dp(4),dp(12));body.addView(t);feedCards(s,before,10);}}
 }
 /** Previews lose empty lines; the feed keeps the original text. */
 static String tight(String t){return t.replaceAll("\\s*\n\\s*\n\\s*","\n").trim();}
 static String shorten(String t,int max){t=tight(t);return t.length()>max?t.substring(0,max).trim()+"…":t;}
 /** Lines that only advertise a channel are dropped from the end of a post on screen; the original stays one tap away. */
 static String clean(String t){
  String[] l=tight(t).split("\n");int n=l.length;
  while(n>1){String x=l[n-1].toLowerCase(Locale.ROOT).trim();boolean ad=x.length()<90&&x.matches(Engine.PROMO);if(!ad&&x.matches(".*[\\p{L}\\p{N}].*"))break;n--;}
  return String.join("\n",Arrays.copyOf(l,n));}
 final Set<String> openPosts=new HashSet<>();
 String day(long t){return java.time.Instant.ofEpochMilli(t).atZone(java.time.ZoneId.of("Europe/Kyiv")).format(java.time.format.DateTimeFormatter.ofPattern("d MMMM",Locale.forLanguageTag(L.code(this))));}
 void feedCards(Repo.Snapshot s,List<List<Engine.Post>> groups,int limit){
  long now=System.currentTimeMillis();int count=0,total=Math.min(limit,groups.size());String shownDay=day(now);
  for(List<Engine.Post> group:groups){if(count++>=limit)break;int k=0;
   for(Engine.Post p:group){Repo.Source src=findSource(s,p.source);boolean broken=src==null||!src.error.isEmpty()||!Engine.fresh(src.checked,now,Engine.STATUS_TTL),stale=broken||!Engine.fresh(p.time,now,Engine.RECENT);
    boolean first=count==1&&k==0,last=count==total&&k==group.size()-1;String day=day(p.time);
    if(!day.equals(shownDay)){shownDay=day;TextView t=text(day,14,MUTED,true);t.setPadding(dp(4),dp(first?0:8),dp(4),dp(8));body.addView(t);first=true;}
    LinearLayout r=row();r.setGravity(Gravity.TOP);
    TextView when=text(hhmm(p.time),14,stale?MUTED:INK,true);when.setFontFeatureSettings("tnum");when.setPadding(0,dp(10),0,0);r.addView(when,new LinearLayout.LayoutParams(dp(48),-2));
    r.addView(new Glass.Rail(this,kind(p.source)!=R.string.ui_039,first,last),new LinearLayout.LayoutParams(dp(24),-1));
    LinearLayout c=column();c.setPadding(dp(8),0,0,dp(12));LinearLayout h=row();TextView who=text("@"+p.source,14,INK,true);who.setSingleLine(true);who.setEllipsize(android.text.TextUtils.TruncateAt.END);h.addView(who,new LinearLayout.LayoutParams(0,-2,1));
    TextView original=link(L.s(this,R.string.ui_054),()->open(p.url));original.setTextColor(MUTED);original.setPadding(dp(12),0,0,0);h.addView(original,new LinearLayout.LayoutParams(-2,dp(40)));original.setMinHeight(dp(40));c.addView(h);
    TextView meta=text(L.s(this,kind(p.source))+" · "+L.age(this,p.time,now)+(districtChosen()&&Place.local(this,p)?L.s(this,R.string.ui_002):""),12,broken?GOLD:FAINT,false);meta.setPadding(0,0,0,dp(4));c.addView(meta);
    if(group.size()>1&&k==0)c.addView(text(L.s(this,R.string.ui_073)+group.size()+L.s(this,R.string.ui_003)+" · "+L.s(this,R.string.ui_027),12,GOLD,false));
    String full=clean(p.text);boolean cut=full.length()>420&&!openPosts.contains(p.url);
    TextView quote=text(cut?shorten(full,300):full,15,INK,false);quote.setTextIsSelectable(true);quote.setLineSpacing(dp(4),1);c.addView(quote);
    if(cut)c.addView(link(L.s(this,R.string.feat_show_all),()->{openPosts.add(p.url);render();}));
    r.addView(c,new LinearLayout.LayoutParams(0,-2,1));LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);rp.setMargins(dp(4),0,dp(4),0);body.addView(r,rp);k++;}
  }
 }
 /** What kind of source a channel is; unofficial ones are always called so. */
 static int kind(String name){return City.AIRFORCE.equals(name)?R.string.feat_src_airforce:name.startsWith("suspilne")?R.string.feat_src_public:Regions.official(name)?R.string.feat_src_official:R.string.ui_039;}
 Repo.Source findSource(Repo.Snapshot s,String name){for(Repo.Source a:s.sources)if(a.name.equals(name))return a;return null;}
 void sources(Repo.Snapshot s){
  LinearLayout official=card(CARD);official.addView(text(s.provider(this),21,INK,true));official.addView(text(Place.current(this).area(),13,MUTED,false));official.addView(text(s.title(MainActivity.this)+L.s(MainActivity.this,R.string.ui_009)+L.clock(MainActivity.this,s.checked),14,s.valid()?MINT:GOLD,false));official.addView(link(L.s(MainActivity.this,R.string.ui_020),()->open(Place.current(this).kyiv()?"https://kyiv.digital/open-api/docs/air-alert.html":"https://map.ukrainealarm.com/")));
  for(String name:Repo.channels(this)){Repo.Source src=findSource(s,name);boolean extra=Repo.isExtraChannel(this,name);LinearLayout c=card(CARD);c.addView(text("@"+name,18,INK,true));c.addView(text(L.s(MainActivity.this,kind(name))+(extra?" \u00b7 "+L.s(MainActivity.this,R.string.feat_ch_custom):""),11,extra?MINT:MUTED,false));
   if(src==null)c.addView(text(L.s(MainActivity.this,R.string.ui_021),13,GOLD,false));else{
    c.addView(text(src.error.isEmpty()?L.s(MainActivity.this,R.string.ui_096)+L.clock(MainActivity.this,src.checked):L.error(this,src.error),12,src.error.isEmpty()?MUTED:GOLD,false));
    c.addView(text(L.s(MainActivity.this,R.string.ui_071)+L.clock(MainActivity.this,src.lastPost),12,MUTED,false));
    c.addView(text(L.age(MainActivity.this,src.lastPost,System.currentTimeMillis()),12,MUTED,false));
   }
   ViewGroup row=links();row.addView(link(L.s(MainActivity.this,R.string.ui_060),()->open("https://t.me/"+name)));
   if(extra)row.addView(link(L.s(MainActivity.this,R.string.feat_ch_remove),()->{Repo.removeExtraChannel(this,name);Repo.refresh(this,()->{if(visible)render();});}));
   c.addView(row);
  }
  LinearLayout addCard=card(CARD);addCard.addView(button("+ "+L.s(this,R.string.feat_ch_add),this::addChannelDialog));
  if(Repo.hasCustomChannels(this))addCard.addView(link(L.s(this,R.string.feat_ch_reset),()->{Repo.resetChannels(this);Repo.refresh(this,()->{if(visible)render();});}));
  LinearLayout google=card(CARD);google.addView(text(L.s(MainActivity.this,R.string.ui_053),18,INK,true));google.addView(text(L.s(MainActivity.this,R.string.ui_079),13,MUTED,false));google.addView(button(L.s(MainActivity.this,R.string.ui_037),()->{try{startActivity(new Intent("android.settings.SAFETY_EMERGENCY_SETTINGS"));}catch(Exception e){startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));}}));
  google.addView(link(L.s(MainActivity.this,R.string.ui_047),()->open("https://blog.google/company-news/inside-google/company-announcements/helping-ukraine/")));
  LinearLayout note=card(CARD);note.addView(text(L.s(this,R.string.ui_095),16,INK,true));note.addView(text(L.s(this,R.string.ui_072),14,MUTED,false));note.addView(text(L.s(this,R.string.ui_017),14,MUTED,false));
  LinearLayout privacy=card(CARD);privacy.addView(text(L.s(MainActivity.this,R.string.ui_014),16,INK,true));privacy.addView(text(L.s(MainActivity.this,R.string.ui_023),12,MUTED,false));
 }

 Spinner choice(LinearLayout box,String label,String[] labels,int selected){
  box.addView(text(label,14,INK,true));Spinner spinner=new Spinner(this);
  ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,labels);
  adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);spinner.setAdapter(adapter);spinner.setSelection(selected);box.addView(spinner,new LinearLayout.LayoutParams(-1,dp(52)));return spinner;
 }
 void widgetSettings(){
  android.content.SharedPreferences p=Repo.prefs(this);LinearLayout box=column();box.setPadding(dp(20),dp(8),dp(20),dp(12));
  String theme=p.getString("widgetTheme","dark"),content=p.getString("widgetContent","latest");
  Spinner themes=choice(box,L.s(MainActivity.this,R.string.ui_098),new String[]{L.s(MainActivity.this,R.string.ui_099),L.s(MainActivity.this,R.string.ui_083),L.s(MainActivity.this,R.string.ui_026)},theme.equals("light")?1:theme.equals("system")?2:0);
  Spinner fonts=choice(box,L.s(MainActivity.this,R.string.ui_080),new String[]{L.s(MainActivity.this,R.string.ui_051),L.s(MainActivity.this,R.string.ui_033),L.s(MainActivity.this,R.string.ui_067)},Math.max(0,Math.min(2,p.getInt("widgetFont",0))));
  Spinner contents=choice(box,L.s(MainActivity.this,R.string.ui_091),new String[]{L.s(MainActivity.this,R.string.ui_102),L.s(MainActivity.this,R.string.ui_093),L.s(MainActivity.this,R.string.ui_094)},content.equals("status")?0:content.equals("local")?2:1);
  Spinner glassChoice=choice(box,L.s(this,R.string.feat_widget_glass),new String[]{L.s(this,R.string.feat_glass_0),L.s(this,R.string.feat_glass_1),L.s(this,R.string.feat_glass_2)},Math.max(0,Math.min(2,p.getInt("widgetGlass",0))));
  box.addView(text(L.s(MainActivity.this,R.string.ui_076),12,MUTED,false));
  box.addView(text(L.s(MainActivity.this,R.string.ui_097),12,MUTED,false));
  ScrollView sc=new ScrollView(this);sc.addView(box);
  sheet(new AlertDialog.Builder(this).setTitle(L.s(MainActivity.this,R.string.ui_066)).setView(sc).setNegativeButton(L.s(MainActivity.this,R.string.ui_062),null).setPositiveButton(L.s(MainActivity.this,R.string.ui_075),(d,w)->{
   p.edit().putString("widgetTheme",new String[]{"dark","light","system"}[themes.getSelectedItemPosition()])
    .putInt("widgetFont",fonts.getSelectedItemPosition()).putInt("widgetGlass",glassChoice.getSelectedItemPosition()).putString("widgetContent",new String[]{"status","latest","local"}[contents.getSelectedItemPosition()]).apply();
   SkyWidget.render(this);Toast.makeText(this,L.s(MainActivity.this,R.string.ui_016),Toast.LENGTH_SHORT).show();
  }).show());
 }
 @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
  super.onRequestPermissionsResult(code,permissions,results);if(code==17){boolean granted=false;for(int result:results)if(result==PackageManager.PERMISSION_GRANTED)granted=true;if(granted)gpsLocation();else Toast.makeText(this,L.s(this,R.string.geo_permission_denied),Toast.LENGTH_LONG).show();return;}
  if(code==18){boolean granted=false;for(int result:results)if(result==PackageManager.PERMISSION_GRANTED)granted=true;if(granted)locate();else Toast.makeText(this,L.s(this,R.string.geo_permission_denied),Toast.LENGTH_LONG).show();return;}
  if(code==9&&(results.length==0||results[0]!=PackageManager.PERMISSION_GRANTED)){
   Toast.makeText(this,L.s(MainActivity.this,R.string.ui_109),Toast.LENGTH_LONG).show();
  }
 }

 @Override protected void attachBaseContext(Context base){super.attachBaseContext(L.context(base));}
 static final String[] THEMES={"night","amoled","light","system"};
 String themeLabel(){String t=Repo.prefs(this).getString("appTheme","night");int[] ids={R.string.feat_theme_night,R.string.feat_theme_amoled,R.string.feat_theme_light,R.string.feat_theme_system};for(int i=0;i<THEMES.length;i++)if(THEMES[i].equals(t))return L.s(this,ids[i]);return L.s(this,ids[0]);}
 void themeSettings(){
  String t=Repo.prefs(this).getString("appTheme","night");int sel=0;for(int i=0;i<THEMES.length;i++)if(THEMES[i].equals(t))sel=i;
  String[] labels={L.s(this,R.string.feat_theme_night),L.s(this,R.string.feat_theme_amoled),L.s(this,R.string.feat_theme_light),L.s(this,R.string.feat_theme_system)};
  sheet(new AlertDialog.Builder(this).setTitle(L.s(this,R.string.feat_theme_title)).setSingleChoiceItems(labels,sel,(d,which)->{
   Repo.prefs(this).edit().putString("appTheme",THEMES[which]).apply();d.dismiss();reopenSettings=settingsScreen!=null;recreate();
  }).setNegativeButton(L.s(this,R.string.ui_062),null).show());
 }
 void languageSettings(){
  String code=L.code(this);int selected=code.equals("ru")?1:code.equals("en")?2:0;
  sheet(new AlertDialog.Builder(this).setTitle(L.s(this,R.string.ui_155)).setSingleChoiceItems(new String[]{"Українська","Русский","English"},selected,(d,which)->{
   Repo.prefs(this).edit().putString("language",new String[]{"uk","ru","en"}[which]).apply();
   d.dismiss();SkyWidget.render(this);getSystemService(NotificationManager.class).cancel(42);StatusNotifications.cancelOngoing(this);
   if(MonitorService.running)startService(new Intent(this,MonitorService.class).setAction("language"));
   reopenSettings=settingsScreen!=null;recreate();
  }).setNegativeButton(L.s(this,R.string.ui_062),null).show());
 }


 /** Place in the header: by GPS or by name. */
 void pickLocation(){
  sheet(new AlertDialog.Builder(this).setTitle(L.s(this,R.string.feat_place_title)).setItems(new String[]{L.s(this,R.string.feat_place_gps),L.s(this,R.string.feat_place_search)},(d,w)->{if(w==0)gpsLocation();else findPlace();}).setNegativeButton(L.s(this,R.string.ui_062),null).show());
 }
 void gpsLocation(){if(locationPicker!=null)locationPicker.cancel();locationPicker=new GeoPicker(this,()->render());locationPicker.start();}
 /** First launch: nothing is shown as a status until the place is known. */
 void welcome(){
  root=column();frame.addView(root,new FrameLayout.LayoutParams(-1,-1));ScrollView sc=new ScrollView(this);sc.setFillViewport(true);root.addView(sc,new LinearLayout.LayoutParams(-1,-1));LinearLayout box=column();box.setGravity(Gravity.CENTER_VERTICAL);box.setPadding(dp(16),dp(24),dp(16),dp(24));sc.addView(box);
  LinearLayout c=column();c.setBackground(Glass.surface(this));c.setClipToOutline(true);box.addView(c,new LinearLayout.LayoutParams(-1,-2));c.addView(new SkyScene(this,"",null,0,false),new LinearLayout.LayoutParams(-1,dp(152)));
  LinearLayout in=column();in.setPadding(dp(20),dp(20),dp(20),dp(20));c.addView(in);in.addView(text(L.s(this,R.string.feat_place_where),24,INK,true));gap(in,4);in.addView(text(L.s(this,R.string.feat_place_why),15,MUTED,false));gap(in,16);
  in.addView(primary(button(L.s(this,R.string.feat_place_gps),this::gpsLocation)),new LinearLayout.LayoutParams(-1,-2));gap(in,8);in.addView(button(L.s(this,R.string.feat_place_search),this::findPlace),new LinearLayout.LayoutParams(-1,-2));
  lastTab=-1;scroll=null;
 }
 Dialog finder;EditText finderInput;LinearLayout finderList;
 /** Search by name over the official list of territories; works offline. */
 void findPlace(){
  LinearLayout box=column();box.setPadding(dp(20),dp(12),dp(20),dp(4));EditText in=new EditText(this);in.setHint(L.s(this,R.string.feat_place_hint));in.setHintTextColor(FAINT);in.setTextColor(INK);in.setSingleLine(true);in.setTextSize(17);in.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);in.setBackground(Glass.solid(this,Glass.RAISED,10,Glass.HAIR_STRONG));in.setPadding(dp(14),dp(12),dp(14),dp(12));box.addView(in,new LinearLayout.LayoutParams(-1,-2));gap(box,8);
  LinearLayout list=column();ScrollView sc=new ScrollView(this);sc.addView(list);box.addView(sc,new LinearLayout.LayoutParams(-1,dp(300)));list.addView(text(L.s(this,R.string.feat_place_help),14,MUTED,false));
  AlertDialog dlg=new AlertDialog.Builder(this).setTitle(L.s(this,R.string.feat_place_title)).setView(box).setNegativeButton(L.s(this,R.string.ui_062),null).create();finder=dlg;finderInput=in;finderList=list;
  in.addTextChangedListener(new android.text.TextWatcher(){@Override public void beforeTextChanged(CharSequence s,int a,int b,int c){} @Override public void onTextChanged(CharSequence s,int a,int b,int c){}
   @Override public void afterTextChanged(android.text.Editable e){String q=e.toString().trim();if(q.length()<2){list.removeAllViews();list.addView(text(L.s(MainActivity.this,R.string.feat_place_help),14,MUTED,false));return;}
    GeoPicker.search(MainActivity.this,q,hits->{if(isFinishing()||!in.getText().toString().trim().equals(q))return;list.removeAllViews();sc.scrollTo(0,0);
     if(hits==null||hits.isEmpty()){list.addView(text(L.s(MainActivity.this,R.string.feat_place_none),14,MUTED,false));return;}
     for(Finder.Hit h:hits){LinearLayout r=column();r.setPadding(0,dp(10),0,dp(10));r.setBackground(touch(8));r.addView(text(h.title(),16,INK,true));if(h.chain.size()>1)r.addView(text(h.parents(),12,MUTED,false));
      r.setOnClickListener(v->{dlg.dismiss();try{Place.save(MainActivity.this,h.chain);}catch(Exception ignored){}render();Repo.refresh(MainActivity.this,()->{if(visible)render();});});list.addView(r,new LinearLayout.LayoutParams(-1,-2));line(list);}});}});
  if(dlg.getWindow()!=null)dlg.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE|WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);dlg.show();sheet(dlg);in.requestFocus();
 }
 @Override public void onDestroy(){if(game!=null)game.release();if(locationPicker!=null)locationPicker.cancel();stopLocating();visible=false;closeDialogs();super.onDestroy();}
 void reports(){
  Place place=Place.current(this);LinearLayout intro=card(CARD);
  intro.addView(text(L.s(this,R.string.geo_reports_title),20,INK,true));
  intro.addView(text(place.stateName,14,MUTED,false));
  intro.addView(text(L.s(this,R.string.geo_reports_help),13,MUTED,false));
  ImpactReports.Batch batch=ImpactReports.latest;
  if(batch.key.equals(place.key))for(Repo.Source source:batch.sources){
   intro.addView(link("@"+source.name,()->open("https://t.me/"+source.name)));
   intro.addView(text(source.error.isEmpty()?L.s(this,R.string.ui_096)+L.clock(this,source.checked):L.error(this,source.error),11,source.error.isEmpty()?MUTED:GOLD,false));
  }
  List<Engine.Post> posts=ImpactReports.posts(place);
  if(posts.isEmpty())intro.addView(text(L.s(this,R.string.geo_reports_empty),14,GOLD,false));
  for(Engine.Post post:posts){LinearLayout item=card(CARD);
   item.addView(text("@"+post.source,14,MUTED,true));if(Regions.UNCONFIRMED.contains(post.source))item.addView(text(L.s(this,R.string.feat_official_unconfirmed),11,GOLD,false));
   item.addView(text(L.s(this,R.string.geo_published)+L.clock(this,post.time),11,MUTED,false));
   for(Repo.Source source:batch.sources)if(source.name.equals(post.source)&&(!source.error.isEmpty()||!Engine.fresh(source.checked,System.currentTimeMillis(),Engine.STATUS_TTL)))item.addView(text(L.s(this,R.string.ui_013),11,GOLD,true));
   TextView quote=text(post.text,15,INK,false);quote.setTextIsSelectable(true);item.addView(quote);
   item.addView(link(L.s(this,R.string.ui_054),()->open(post.url)));
  }
 }
 LinearLayout notifyBox; // open notification screen, refilled when the user comes back from Android settings
 boolean mayNotify(){return (Build.VERSION.SDK_INT<33||checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED)&&getSystemService(NotificationManager.class).areNotificationsEnabled();}
 void appNotificationSettings(){startActivity(new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName()));}
 Switch toggle(String label,int size,int color,boolean checked){Switch s=new Switch(this);s.setText(label);s.setTextSize(size);s.setTextColor(color);s.setMinHeight(dp(48));s.setChecked(checked);return s;}
 void notificationSettings(){
  LinearLayout box=column();box.setPadding(dp(20),dp(10),dp(20),dp(20));fillNotifications(box);notifyBox=box;
  ScrollView sc=new ScrollView(this);sc.addView(box);
  AlertDialog d=new AlertDialog.Builder(this).setTitle(L.s(this,R.string.feat_n_title)).setView(sc).setPositiveButton(android.R.string.ok,null).create();
  d.setOnDismissListener(x->notifyBox=null);sheet(d);d.show();
 }
 /** One block per notification type: show it or not, with sound or not. Saved at once. */
 void fillNotifications(LinearLayout box){
  box.removeAllViews();box.addView(text(L.s(this,R.string.feat_n_help),13,MUTED,false));
  if(!mayNotify()){gap(box,8);box.addView(text(L.s(this,R.string.feat_n_all_blocked),14,Glass.RED,true));box.addView(button(L.s(this,R.string.ui_081),this::appNotificationSettings));}
  for(Notify.Kind k:Notify.ALL){
   gap(box,16);boolean on=Notify.on(this,k);
   Switch show=toggle(L.s(this,k.title),16,INK,on);box.addView(show,new LinearLayout.LayoutParams(-1,-2));
   box.addView(text(L.s(this,k.help),12,MUTED,false));
   LinearLayout more=column();more.setVisibility(on?View.VISIBLE:View.GONE);box.addView(more,new LinearLayout.LayoutParams(-1,-2));
   TextView system=text("",12,Glass.RED,false);system.setPadding(0,dp(8),0,dp(8));
   Runnable check=()->{int st=Notify.system(this,k);system.setVisibility(st==Notify.OK?View.GONE:View.VISIBLE);if(st!=Notify.OK)system.setText(L.s(this,st==Notify.BLOCKED?R.string.feat_n_blocked:R.string.feat_n_muted));};
   system.setOnClickListener(v->startActivity(new Intent(android.provider.Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName()).putExtra(android.provider.Settings.EXTRA_CHANNEL_ID,Notify.channelId(this,k))));
   if(k.hasSound()){Switch sound=toggle(L.s(this,R.string.feat_n_sound),14,INK,Notify.sound(this,k));sound.setContentDescription(L.s(this,k.title)+": "+L.s(this,R.string.feat_n_sound));
    sound.setOnCheckedChangeListener((v,x)->{Notify.setSound(this,k,x);check.run();});more.addView(sound,new LinearLayout.LayoutParams(-1,-2));}
   more.addView(system);check.run();
   if(k==Notify.EARLY){
    more.addView(button(L.s(this,R.string.feat_early_test),()->Alarms.notifyEarly(this,null,null,true)));gap(more,8);
    more.addView(button(L.s(this,getSystemService(NotificationManager.class).isNotificationPolicyAccessGranted()?R.string.feat_dnd_granted:R.string.feat_dnd_grant),()->{try{startActivity(new Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));}catch(Exception e){startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));}}));
    more.addView(text(L.s(this,R.string.feat_dnd_help),12,MUTED,false));}
   if(k==Notify.POWER){int lead=on?Notify.lead(this):Repo.prefs(this).getInt("powerLead",30);
    pick(more,R.string.feat_n_power_lead,new int[]{15,30,60},m->String.format(Locale.ROOT,L.s(this,R.string.feat_minutes),m),lead,m->{Repo.prefs(this).edit().putInt("powerRemind",m).apply();PowerInfo.schedule(this);});}
   if(k==Notify.DIGEST)pick(more,R.string.feat_n_digest_time,new int[]{360,390,420,450,480,510,540},Power::hm,Digest.time(this),m->{Repo.prefs(this).edit().putInt("digestTime",m).apply();Digest.schedule(this);});
   show.setOnCheckedChangeListener((v,x)->{Notify.setOn(this,k,x);Motion.layout(box);more.setVisibility(x?View.VISIBLE:View.GONE);
    if(x&&Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},9);});
  }
  gap(box,16);box.addView(text(L.s(this,R.string.feat_n_monitor),12,FAINT,false));
 }
 /** Spinner that saves only when the user picks a different value. */
 void pick(LinearLayout box,int label,int[] values,java.util.function.IntFunction<String> name,int current,java.util.function.IntConsumer save){
  String[] labels=new String[values.length];int sel=0;for(int i=0;i<values.length;i++){labels[i]=name.apply(values[i]);if(values[i]==current)sel=i;}
  Spinner s=choice(box,L.s(this,label),labels,sel);int[] last={sel};
  s.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
   @Override public void onItemSelected(AdapterView<?> a,View v,int i,long id){if(i!=last[0]){last[0]=i;save.accept(values[i]);}}
   @Override public void onNothingSelected(AdapterView<?> a){}});
 }
 /** Full-screen list: each row shows its current value and is saved at once. */
 void settings(){
  if(settingsScreen!=null)settingsScreen.dismiss();
  LinearLayout page=column();page.setBackgroundColor(Glass.BG);LinearLayout bar=row();bar.setPadding(dp(20),dp(12),dp(8),dp(8));bar.addView(text(L.s(this,R.string.ui_038),24,INK,true),new LinearLayout.LayoutParams(0,-2,1));page.addView(bar);
  LinearLayout list=column();list.setPadding(dp(20),0,dp(20),dp(20));ScrollView sc=new ScrollView(this);sc.addView(list);page.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
  Dialog d=new Dialog(this,Glass.style(this)){@Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(focus)fillSettings(list,this);}};
  d.requestWindowFeature(Window.FEATURE_NO_TITLE);bar.addView(link(L.s(this,R.string.feat_arrow_close),d::dismiss));d.setContentView(page);Window w=d.getWindow();
  if(w!=null){w.setLayout(-1,-1);w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Glass.BG));if(Build.VERSION.SDK_INT>=35)page.setOnApplyWindowInsetsListener((v,x)->{android.graphics.Insets in=x.getInsets(WindowInsets.Type.systemBars());v.setPadding(0,in.top,0,in.bottom);return x;});}
  fillSettings(list,d);settingsScreen=d;d.setOnDismissListener(x->{if(settingsScreen==d)settingsScreen=null;if(visible)render();});d.show();
 }
 void setting(LinearLayout list,int label,String value,int color,Runnable run){
  LinearLayout r=row();r.setMinimumHeight(dp(64));r.setPadding(dp(8),dp(8),0,dp(8));r.setBackground(touch(12));LinearLayout col=column();TextView name=text(L.s(this,label),15,INK,true);col.addView(name);col.addView(text(value,14,color,false));r.addView(col,new LinearLayout.LayoutParams(0,-2,1));
  r.addView(icon(R.drawable.ic_l_chevron_right,FAINT),new LinearLayout.LayoutParams(dp(20),dp(20)));r.setOnClickListener(v->{v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);run.run();});LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(-dp(8),0,0,0);list.addView(r,p);line(list);
 }
 void fillSettings(LinearLayout list,Dialog d){
  list.removeAllViews();Place place=Place.current(this);int on=0,all=0;for(Notify.Kind k:Notify.ALL){all++;if(Notify.on(this,k))on++;}
  setting(list,R.string.feat_set_place,place.label(),MUTED,this::pickLocation);
  setting(list,R.string.feat_n_title,mayNotify()?String.format(Locale.ROOT,L.s(this,R.string.feat_set_notify),on,all):L.s(this,R.string.feat_set_blocked),mayNotify()?MUTED:GOLD,this::notificationSettings);
  setting(list,R.string.feat_voice_title,L.s(this,Voice.on(this)?R.string.feat_voice_on:R.string.feat_set_off),MUTED,this::voiceSettings);
  String aiSt=GeminiVectors.lastStatus(this);
  boolean aiOn=GeminiVectors.on(this),aiHasKey=!GeminiVectors.key(this).isEmpty();
  String aiState=!aiOn?L.s(this,R.string.feat_set_off):!aiHasKey?L.s(this,R.string.feat_ai_key_need):aiSt.equals("ok")?String.format(Locale.ROOT,L.s(this,R.string.feat_ai_ok_at),hhmm(GeminiVectors.lastOkAt(this))):aiSt.equals("error")?String.format(Locale.ROOT,L.s(this,R.string.feat_ai_err),GeminiVectors.lastErr(this)):L.s(this,R.string.feat_ai_on);
  int aiColor=aiOn&&(!aiHasKey||aiSt.equals("error"))?GOLD:aiOn&&aiSt.equals("ok")?MINT:MUTED;
  setting(list,R.string.feat_ai_title,aiState,aiColor,this::aiSettings);
  String updRepo=Updater.repo(this);
  setting(list,R.string.feat_upd_title,"v"+Updater.currentVersion(this)+(updRepo.isEmpty()?"":" \u00b7 "+updRepo),MUTED,this::updateSettings);
  String group=PowerInfo.choice(this);if(PowerInfo.feed(this)!=null)setting(list,R.string.feat_set_power,group.equals("-")?L.s(this,R.string.feat_set_off):group.isEmpty()?L.s(this,R.string.feat_set_none):String.format(Locale.ROOT,L.s(this,R.string.feat_set_group),group),MUTED,this::chooseGroup);
  setting(list,R.string.feat_set_look,themeLabel(),MUTED,this::themeSettings);
  setting(list,R.string.ui_154,new String[]{"Українська","Русский","English"}[L.code(this).equals("ru")?1:L.code(this).equals("en")?2:0],MUTED,this::languageSettings);
  setting(list,R.string.feat_set_widget,L.s(this,R.string.ui_066),MUTED,this::widgetSettings);
  setting(list,R.string.feat_set_background,monitored()?String.format(Locale.ROOT,L.s(this,R.string.feat_set_every),every(Repo.prefs(this).getInt("interval",30))):MonitorService.enabled(this)?MonitorService.mode(this):L.s(this,R.string.feat_set_rare),monitored()?MUTED:GOLD,this::backgroundSettings);
  setting(list,R.string.feat_set_channels,L.s(this,Repo.hasCustomChannels(this)?R.string.feat_set_own:R.string.feat_set_auto),MUTED,this::channelSettings);
  setting(list,R.string.feat_sources_open,L.s(this,R.string.feat_sources_state),MUTED,()->{tab=5;d.dismiss();});
 }
 String every(int sec){return sec==60?L.s(this,R.string.ui_011):sec+L.s(this,R.string.ui_006);}
 void backgroundSettings(){
  LinearLayout box=column();box.setPadding(dp(20),dp(8),dp(20),dp(20));ScrollView sc=new ScrollView(this);sc.addView(box);fillBackground(box);
  AlertDialog d=new AlertDialog.Builder(this).setTitle(L.s(this,R.string.feat_set_background)).setView(sc).setPositiveButton(android.R.string.ok,null).create();sheet(d);d.show();
 }
 void fillBackground(LinearLayout box){
  box.removeAllViews();boolean on=MonitorService.enabled(this);
  box.addView(button(L.s(this,on?R.string.auto_stop:R.string.auto_start),()->{if(on)MonitorService.disable(this);else MonitorService.enable(this);h.postDelayed(()->fillBackground(box),300);}),new LinearLayout.LayoutParams(-1,-2));
  box.addView(text(L.s(this,MonitorService.running?R.string.auto_active:R.string.auto_fallback),14,MonitorService.running?MUTED:GOLD,false));
  gap(box,12);box.addView(text(L.s(this,R.string.ui_114),15,INK,true));LinearLayout choices=row();int now=Repo.prefs(this).getInt("interval",30);
  for(int sec:new int[]{5,10,30,60}){Button b=chip(every(sec),now==sec,()->{Repo.prefs(this).edit().putInt("interval",sec).apply();fillBackground(box);});b.setPadding(0,0,0,0);addWeighted(choices,b);}box.addView(choices,bleed(8));
  Switch turbo=toggle(L.s(this,R.string.ui_012),14,INK,Repo.prefs(this).getBoolean("turbo",true));turbo.setOnCheckedChangeListener((v,x)->Repo.prefs(this).edit().putBoolean("turbo",x).apply());box.addView(turbo,new LinearLayout.LayoutParams(-1,-2));
  box.addView(text(L.s(this,R.string.ui_116),12,MUTED,false));box.addView(text(L.s(this,R.string.auto_limits),12,MUTED,false));
  box.addView(link(L.s(this,R.string.auto_battery),()->{try{startActivity(new Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));}catch(Exception e){startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));}}));
 }
 void voiceSettings(){
  LinearLayout box=column();box.setPadding(dp(20),dp(8),dp(20),dp(20));ScrollView sc=new ScrollView(this);sc.addView(box);
  box.addView(text(L.s(this,R.string.feat_voice_help),14,MUTED,false));gap(box,8);
  Switch on=toggle(L.s(this,R.string.feat_voice_switch),16,INK,Voice.on(this));box.addView(on,new LinearLayout.LayoutParams(-1,-2));
  LinearLayout more=column();more.setVisibility(Voice.on(this)?View.VISIBLE:View.GONE);
  Switch loud=toggle(L.s(this,R.string.feat_voice_loud),14,INK,Voice.loud(this));loud.setOnCheckedChangeListener((v,x)->Repo.prefs(this).edit().putBoolean("voiceLoud",x).apply());more.addView(loud,new LinearLayout.LayoutParams(-1,-2));
  more.addView(text(L.s(this,R.string.feat_voice_loud_help),12,MUTED,false));
  Switch clear=toggle(L.s(this,R.string.feat_voice_clear),14,INK,Voice.clear(this));clear.setOnCheckedChangeListener((v,x)->Repo.prefs(this).edit().putBoolean("voiceClear",x).apply());more.addView(clear,new LinearLayout.LayoutParams(-1,-2));box.addView(more,new LinearLayout.LayoutParams(-1,-2));
  on.setOnCheckedChangeListener((v,x)->{Repo.prefs(this).edit().putBoolean("voiceOn",x).apply();Motion.layout(box);more.setVisibility(x?View.VISIBLE:View.GONE);});
  gap(box,16);box.addView(text(L.s(this,R.string.feat_voice_try),15,INK,true));gap(box,8);
  int[][] tries={{R.string.feat_voice_try_alert,Voice.ALERT},{R.string.feat_voice_try_ballistic,Voice.BALLISTIC},{R.string.feat_voice_try_clear,Voice.CLEAR}};
  for(int[] x:tries){Button b=button(L.s(this,x[0]),()->Voice.speak(this,x[1]));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(8);box.addView(b,p);}
  TextView state=text(L.s(this,R.string.feat_voice_checking),14,MUTED,false);box.addView(state);
  box.addView(link(L.s(this,R.string.feat_voice_install),()->{try{startActivity(new Intent("com.android.settings.TTS_SETTINGS"));}catch(Exception e){startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));}}));
  Voice.check(this,st->{state.setTextColor(st==Voice.READY?MINT:GOLD);state.setText(L.s(this,st==Voice.READY?R.string.feat_voice_ready:st==Voice.ONLINE?R.string.feat_voice_online:st==Voice.MISSING?R.string.feat_voice_missing:R.string.feat_voice_noengine));});
  AlertDialog d=new AlertDialog.Builder(this).setTitle(L.s(this,R.string.feat_voice_title)).setView(sc).setPositiveButton(android.R.string.ok,null).create();sheet(d);d.show();
 }
 void showMark(MapVectors.Mark mk){
  LinearLayout box=column();box.setPadding(dp(22),dp(10),dp(22),dp(8));
  String kind=L.s(this,mk.target.equals("ballistic")?R.string.feat_vec_ballistic:mk.target.equals("kab")?R.string.feat_vec_kab:mk.target.equals("drone")?R.string.feat_vec_drone:mk.target.equals("missile")?R.string.feat_vec_missile:R.string.feat_vec_target);
  String title=vectorTitle(kind,mk.to,mk.course);
  if(mk.near){TextView nr=text(L.s(this,R.string.feat_vec_near),13,Glass.RED,true);nr.setPadding(0,0,0,dp(6));box.addView(nr);}
  if(!mk.quote.isEmpty()){TextView q=text(mk.quote,15,INK,false);q.setLineSpacing(dp(3),1);box.addView(q);gap(box,8);}
  box.addView(text("@"+mk.source+" \u00b7 "+L.age(this,mk.time,System.currentTimeMillis()),13,MUTED,false));
  gap(box,6);box.addView(text(L.s(this,R.string.feat_vec_map_note),12,FAINT,false));
  AlertDialog d=new AlertDialog.Builder(this).setTitle(title).setView(box).setPositiveButton(android.R.string.ok,null).create();
  sheet(d);d.show();
 }
 void utilityDigestCard(){
  long now=System.currentTimeMillis();
  List<GeminiVectors.UtilityNote> notes=GeminiVectors.cachedUtility(this,now);
  if(notes.isEmpty())return;
  LinearLayout c=card(CARD);
  tileHead(c,R.drawable.ic_l_zap,R.string.feat_uid_title);
  TextView sub=text(L.s(this,R.string.feat_uid_sub),12,FAINT,false);sub.setPadding(0,0,0,dp(8));c.addView(sub);
  for(int i=0;i<notes.size();i++){
   GeminiVectors.UtilityNote n=notes.get(i);
   LinearLayout col=column();col.setPadding(0,dp(i==0?0:8),0,dp(i==notes.size()-1?0:8));
   int label=n.topic.equals("power")?R.string.feat_uid_power:n.topic.equals("water")?R.string.feat_uid_water:n.topic.equals("heat")?R.string.feat_uid_heat:R.string.feat_uid_other;
   col.addView(text(L.s(this,label)+" \u00b7 "+n.summary,14,INK,true));
   col.addView(text("@"+n.source+" \u00b7 "+L.age(this,n.time,now),12,FAINT,false));
   c.addView(col);
  }
 }
 void updateSettings(){
  LinearLayout box=column();box.setPadding(dp(20),dp(8),dp(20),dp(8));ScrollView sc=new ScrollView(this);sc.addView(box);
  box.addView(text(L.s(this,R.string.feat_upd_help),14,MUTED,false));gap(box,8);
  EditText field=new EditText(this);field.setSingleLine(true);field.setHint(L.s(this,R.string.feat_upd_repo_hint));field.setHintTextColor(FAINT);
  field.setText(Updater.repo(this));field.setTextColor(INK);field.setTextSize(15);field.setMinHeight(dp(48));
  field.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
  box.addView(field,new LinearLayout.LayoutParams(-1,-2));
  TextView status=text("",13,MUTED,false);status.setPadding(0,dp(6),0,dp(6));box.addView(status);
  Button installBtn=primary(button(L.s(this,R.string.feat_upd_install),()->{}));
  installBtn.setVisibility(View.GONE);
  Updater.Release[] found={null};
  installBtn.setOnClickListener(v->{
   if(found[0]==null)return;
   if(Build.VERSION.SDK_INT>=26&&!getPackageManager().canRequestPackageInstalls()){
    status.setTextColor(GOLD);status.setText(L.s(this,R.string.feat_upd_allow));
    try{startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())));}catch(Exception ignored){}
    return;
   }
   status.setTextColor(MUTED);status.setText(L.s(this,R.string.feat_upd_downloading));installBtn.setEnabled(false);
   Updater.downloadAndInstall(this,found[0],(apk,err)->{
    installBtn.setEnabled(true);
    if(apk==null){status.setTextColor(GOLD);status.setText(String.format(Locale.ROOT,L.s(this,R.string.feat_ai_err),err));}
    else{try{Updater.install(this,apk);}catch(Exception ex){status.setTextColor(GOLD);status.setText(String.format(Locale.ROOT,L.s(this,R.string.feat_ai_err),ex.getClass().getSimpleName()));}}
   });
  });
  Button checkBtn=button(L.s(this,R.string.feat_upd_check),()->{
   String raw=field.getText().toString().trim();
   String norm=Updater.normalizeRepo(raw);
   if(norm.isEmpty()){status.setTextColor(GOLD);status.setText(L.s(this,R.string.feat_upd_bad_repo));return;}
   Updater.saveRepo(this,norm);field.setText(norm);found[0]=null;installBtn.setVisibility(View.GONE);
   status.setTextColor(MUTED);status.setText(L.s(this,R.string.feat_upd_checking));
   Updater.check(this,norm,(rel,err)->{
    if(rel==null){status.setTextColor(GOLD);status.setText(String.format(Locale.ROOT,L.s(this,R.string.feat_ai_err),err));return;}
    String cur=Updater.currentVersion(this);
    if(Updater.compareVersions(rel.version,cur)>0){
     found[0]=rel;
     status.setTextColor(MINT);status.setText(String.format(Locale.ROOT,L.s(this,R.string.feat_upd_found),rel.version,cur));
     installBtn.setVisibility(View.VISIBLE);
    }else{
     status.setTextColor(MINT);status.setText(String.format(Locale.ROOT,L.s(this,R.string.feat_upd_none),cur));
    }
   });
  });
  LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2);bp.topMargin=dp(6);box.addView(checkBtn,bp);
  LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-1,-2);ip.topMargin=dp(8);box.addView(installBtn,ip);
  AlertDialog d=new AlertDialog.Builder(this).setTitle(L.s(this,R.string.feat_upd_title)).setView(sc)
   .setPositiveButton(L.s(this,R.string.ui_092),(x,w)->{String n=Updater.normalizeRepo(field.getText().toString());if(!n.isEmpty()||field.getText().toString().trim().isEmpty())Updater.saveRepo(this,n);})
   .setNegativeButton(L.s(this,R.string.ui_062),null).create();
  sheet(d);d.show();
 }
 void aiSettings(){
  LinearLayout box=column();box.setPadding(dp(20),dp(8),dp(20),dp(8));ScrollView sc=new ScrollView(this);sc.addView(box);
  box.addView(text(L.s(this,R.string.feat_ai_help),14,MUTED,false));gap(box,8);
  Switch on=toggle(L.s(this,R.string.feat_ai_switch),16,INK,GeminiVectors.on(this));box.addView(on,new LinearLayout.LayoutParams(-1,-2));
  gap(box,8);
  // The steps matter only until a key is entered; the link stays for replacing it.
  if(GeminiVectors.key(this).isEmpty())box.addView(text(L.s(this,R.string.feat_ai_steps),14,INK,false));
  box.addView(link(L.s(this,R.string.feat_ai_get),()->open("https://aistudio.google.com/apikey")));
  EditText keyField=new EditText(this);keyField.setSingleLine(true);keyField.setHint(L.s(this,R.string.feat_ai_key));keyField.setHintTextColor(FAINT);
  keyField.setText(GeminiVectors.key(this));keyField.setTextColor(INK);keyField.setTextSize(15);keyField.setMinHeight(dp(48));
  keyField.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
  box.addView(keyField,new LinearLayout.LayoutParams(-1,-2));
  TextView status=text("",13,MUTED,false);status.setPadding(0,dp(4),0,dp(4));box.addView(status);
  String st=GeminiVectors.lastStatus(this);
  if(st.equals("ok")){status.setTextColor(MINT);status.setText(String.format(Locale.ROOT,L.s(this,R.string.feat_ai_ok_at),hhmm(GeminiVectors.lastOkAt(this))));}
  else if(st.equals("error")){status.setTextColor(GOLD);status.setText(String.format(Locale.ROOT,L.s(this,R.string.feat_ai_err),GeminiVectors.lastErr(this)));}
  ViewGroup act=links();
  act.addView(link(L.s(this,R.string.feat_ai_test),()->{
   String k=keyField.getText().toString().trim();
   if(k.isEmpty()){status.setTextColor(GOLD);status.setText(L.s(this,R.string.feat_ai_key_need));return;}
   status.setTextColor(MUTED);status.setText(L.s(this,R.string.feat_ai_testing));
   GeminiVectors.testKey(this,k,(ok,http,err)->{
    if(ok){status.setTextColor(MINT);status.setText(L.s(this,R.string.feat_ai_ok));}
    else{status.setTextColor(GOLD);status.setText(String.format(Locale.ROOT,L.s(this,R.string.feat_ai_err),err.isEmpty()?"HTTP "+http:err));}
   });
  }));
  act.addView(link(L.s(this,R.string.feat_ai_clear),()->{keyField.setText("");status.setText("");GeminiVectors.clearCache(this);}));
  box.addView(act);
  AlertDialog d=new AlertDialog.Builder(this).setTitle(L.s(this,R.string.feat_ai_title)).setView(sc)
   .setPositiveButton(L.s(this,R.string.ui_092),(x,w)->GeminiVectors.save(this,on.isChecked(),keyField.getText().toString()))
   .setNegativeButton(L.s(this,R.string.ui_062),null).create();
  sheet(d);d.show();
 }
 void addChannelDialog(){
  LinearLayout box=column();box.setPadding(dp(20),dp(8),dp(20),dp(8));
  box.addView(text(L.s(this,R.string.feat_ch_add_help),13,MUTED,false));
  EditText input=new EditText(this);input.setSingleLine(true);input.setHint(L.s(this,R.string.feat_ch_hint));
  input.setTextColor(INK);input.setHintTextColor(FAINT);input.setTextSize(15);input.setMinHeight(dp(48));
  input.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
  box.addView(input);
  TextView status=text("",12,MUTED,false);box.addView(status);
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle(L.s(this,R.string.feat_ch_add)).setView(box).setPositiveButton(L.s(this,R.string.feat_ch_check_add),null).setNegativeButton(L.s(this,R.string.ui_062),null).create();
  dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
   final String name;
   try{name=Engine.channel(input.getText().toString());
    for(String cur:Repo.channels(this))if(cur.equalsIgnoreCase(name))throw new IllegalArgumentException(L.s(this,R.string.feat_ch_dup));
    if(Repo.channels(this).length>=Repo.MAX_CHANNELS)throw new IllegalArgumentException(L.s(this,R.string.feat_ch_limit));
   }catch(Exception e){status.setTextColor(GOLD);status.setText(L.error(this,e.getMessage()));return;}
   v.setEnabled(false);status.setTextColor(MUTED);status.setText(L.s(this,R.string.feat_ch_checking));
   new Thread(()->{
    String err=Repo.testChannel(name);
    runOnUiThread(()->{
     if(isFinishing()||!dialog.isShowing())return;
     v.setEnabled(true);
     if(err!=null){status.setTextColor(GOLD);status.setText(L.error(this,err));return;}
     try{Repo.addExtraChannel(this,name);Toast.makeText(this,L.s(this,R.string.feat_ch_added)+": @"+name,Toast.LENGTH_SHORT).show();dialog.dismiss();Repo.refresh(this,()->{if(visible)render();});}
     catch(Exception e){status.setTextColor(GOLD);status.setText(L.error(this,e.getMessage()));}
    });
   }).start();
  }));
  sheet(dialog);dialog.show();
 }
 void channelSettings(){
  LinearLayout box=column();box.setPadding(dp(20),dp(8),dp(20),dp(8));box.addView(text(L.s(this,R.string.feat_channels_help),14,MUTED,false));EditText[] fields=new EditText[4];String[] names=Repo.baseChannels(this);
  for(int i=0;i<4;i++){fields[i]=new EditText(this);fields[i].setSingleLine(true);fields[i].setText(i<names.length?names[i]:"");fields[i].setTextColor(INK);fields[i].setTextSize(15);fields[i].setMinHeight(dp(48));fields[i].setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);box.addView(fields[i]);}
  List<String> extras=Repo.extraChannels(this);
  if(!extras.isEmpty()){
   box.addView(text(L.s(this,R.string.feat_ch_custom)+": @"+String.join(", @",extras),12,MINT,false));
  }
  box.addView(button("+ "+L.s(this,R.string.feat_ch_add),this::addChannelDialog));
  ScrollView sc=new ScrollView(this);sc.addView(box);
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle(L.s(this,R.string.feat_set_channels)).setView(sc).setPositiveButton(L.s(this,R.string.ui_092),null).setNeutralButton(L.s(this,R.string.feat_ch_reset),(d,w)->{Repo.resetChannels(this);Repo.refresh(this,()->{if(visible)render();});}).setNegativeButton(L.s(this,R.string.ui_062),null).create();
  dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{try{
   List<String> updated=new ArrayList<>();Set<String> unique=new HashSet<>();for(int i=0;i<4;i++){if(fields[i].getText().toString().trim().isEmpty())continue;updated.add(Engine.channel(fields[i].getText().toString()));if(!unique.add(updated.get(updated.size()-1).toLowerCase(Locale.ROOT)))throw new IllegalArgumentException(L.s(this,R.string.ui_110));}
   Repo.prefs(this).edit().putString("channels",updated.equals(Arrays.asList(Local.channels(Place.current(this).ids,Place.current(this).stateId)))?"":String.join(",",updated)).apply();
   dialog.dismiss();Repo.refresh(this,()->{if(visible)render();});
  }catch(Exception e){Toast.makeText(this,L.error(this,e.getMessage()),Toast.LENGTH_LONG).show();}}));sheet(dialog);dialog.show();
 }
}
