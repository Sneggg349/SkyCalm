package ua.skycalm.app;
import android.app.*;import android.content.*;import android.graphics.Color;import android.net.Uri;import android.os.*;import android.view.*;import android.webkit.*;import android.widget.*;
public class MapActivity extends Activity {
 public static final String EXTRA_MAP="map";
 private String URL="https://map.ukrainealarm.com/";private Maps.Entry map=Maps.ALERTS;
 static final String ASSETS="https://appassets.androidplatform.net/assets/";private WebView web;private String counts="";private TextView state;private boolean failed;
 private final Handler clock=new Handler();private final Runnable poll=new Runnable(){public void run(){if(!Repo.busy.get()&&System.currentTimeMillis()-Repo.lastAttempt>=Repo.interval(MapActivity.this)*1000L)Repo.refresh(MapActivity.this,null);clock.postDelayed(this,1000);}};
 @Override protected void attachBaseContext(Context base){super.attachBaseContext(L.context(base));}
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 TextView text(String value,int size){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(Glass.INK);t.setPadding(dp(12),dp(4),dp(12),dp(4));return t;}
 Button button(String value,Runnable action){Button b=new Button(this);b.setText(value);b.setAllCaps(false);b.setTextSize(14);b.setTextColor(Glass.INK);b.setBackground(Glass.pill(this,Glass.TINT_BUTTON));b.setStateListAnimator(null);b.setPadding(dp(4),0,dp(4),0);b.setOnClickListener(v->action.run());return b;}
 LinearLayout.LayoutParams slot(){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(44),1);p.setMargins(dp(4),0,dp(4),0);return p;}
 void external(String url){try{Uri u=Uri.parse(url);if("https".equals(u.getScheme())||"http".equals(u.getScheme()))startActivity(new Intent(Intent.ACTION_VIEW,u));}catch(Exception e){state.setText(L.s(MapActivity.this,R.string.ui_041));}}
 void error(){failed=true;state.setText(L.s(MapActivity.this,R.string.ui_165));if(web!=null)web.setVisibility(View.INVISIBLE);}
 void load(){if(web==null){external(URL);return;}failed=false;state.setText(L.s(MapActivity.this,R.string.ui_164));web.setVisibility(View.VISIBLE);if(Maps.local(map)){shelters();return;}web.loadUrl(URL);}
 /** Shelter map: stored official KMDA records drawn with the bundled Leaflet; only base tiles need the internet. */
 void shelters(){
  java.util.List<Spots.Spot> all=Repo.spotsLocal(this);if(!all.isEmpty()){page(all);return;}
  state.setText(L.s(this,map==Maps.SHELTERS_UA?R.string.ui_164:R.string.feat_map_shelter_loading));Context app=getApplicationContext();
  new Thread(()->{Repo.spots(app);java.util.List<Spots.Spot> got=Repo.spotsLocal(app);runOnUiThread(()->{if(web==null||isFinishing())return;if(got.isEmpty()){failed=true;state.setText(L.s(this,R.string.feat_map_shelter_empty));}else page(got);});}).start();
 }
 /** The page asks for the full record of a tapped shelter; runs on the WebView's background thread. */
 WebResourceResponse spot(String id){
  String json;try{Spots.Spot x=Repo.spotDetail(getApplicationContext(),Integer.parseInt(id))[0];json=x==null?"{\"hidden\":1}":new org.json.JSONObject().put("t",x.title).put("a",x.address).put("h",x.hours).put("w",x.access).put("c",(x.flags&Spots.CLOSED)!=0).toString();}catch(Exception e){json="{\"error\":1}";}
  return new WebResourceResponse("application/json","utf-8",new java.io.ByteArrayInputStream(json.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
 }
 void page(java.util.List<Spots.Spot> all){
  int[] n=new int[3];org.json.JSONArray d=new org.json.JSONArray();
  try{for(Spots.Spot x:all){if(x.kind<0||x.kind>2)continue;n[x.kind]++;d.put(new org.json.JSONArray().put(x.kind).put(x.lat).put(x.lon).put(x.title).put(x.address).put(x.hours).put(x.access?1:0).put(x.flags).put(x.id));}
   org.json.JSONArray am=new org.json.JSONArray();for(int id:MainActivity.AMENITY)am.put(L.s(this,id));
   org.json.JSONObject tx=new org.json.JSONObject().put("layers",new org.json.JSONArray().put(L.s(this,R.string.feat_near_shelters)).put(L.s(this,R.string.feat_near_points)).put(L.s(this,R.string.feat_near_pumps)))
    .put("route",L.s(this,R.string.feat_near_route)).put("access",L.s(this,R.string.feat_near_access)).put("you",L.s(this,R.string.feat_map_you)).put("am",am).put("wait",L.s(this,R.string.feat_near_address_wait)).put("closed",L.s(this,R.string.feat_near_closed)).put("hidden",L.s(this,R.string.feat_map_shelter_hidden)).put("offline",L.s(this,R.string.feat_near_noaddress));
   double lat=getIntent().getDoubleExtra("lat",Double.NaN),lon=getIntent().getDoubleExtra("lon",Double.NaN);
   String center=Double.isNaN(lat)||Double.isNaN(lon)?"null":String.format(java.util.Locale.ROOT,"[%.5f,%.5f]",lat,lon);
   Place place=Place.current(this);double[] mid=Repo.center(place);if(mid==null)mid=new double[]{49,31.4};int zoom=place.kyiv()?11:place.wholeState()?8:place.ids.size()==2?9:12;
   int bg=Glass.BG;boolean dark=((bg>>16&255)*299+(bg>>8&255)*587+(bg&255)*114)/1000<128;
   String html=ShelterPage.html(d.toString(),tx.toString(),center,String.format(java.util.Locale.ROOT,"[%.4f,%.4f],%d",mid[0],mid[1],zoom),place.kyiv(),dark,String.format(java.util.Locale.ROOT,"#%06x",bg&0xffffff));
   String age=L.age(this,Repo.spotsFetched(this),System.currentTimeMillis());
   counts=place.kyiv()?String.format(java.util.Locale.ROOT,L.s(this,R.string.feat_map_shelter_count),n[0],n[1],n[2],age):String.format(java.util.Locale.ROOT,L.s(this,R.string.feat_near_source_ua),n[0],age);
   web.loadDataWithBaseURL(ASSETS,html,"text/html","utf-8",null);
  }catch(org.json.JSONException e){error();}
 }
 @Override public void onCreate(Bundle b){Glass.apply(this);setTheme(Glass.style(this));super.onCreate(b);Glass.bars(this);
  map=Maps.get(getIntent().getStringExtra(EXTRA_MAP));URL=map.url(this);
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(Glass.BG);root.setPadding(dp(4),dp(8),dp(4),0);setContentView(root);Glass.edge(this,root);
  TextView title=text(L.s(MapActivity.this,map.title),24);title.setTypeface(Glass.medium(this));root.addView(title);
  LinearLayout toolbar=new LinearLayout(this);toolbar.setPadding(dp(8),dp(4),dp(8),dp(4));
  toolbar.addView(button(L.s(MapActivity.this,R.string.ui_159),()->finish()),slot());
  toolbar.addView(button(L.s(MapActivity.this,R.string.ui_161),()->load()),slot());
  toolbar.addView(button(L.s(MapActivity.this,R.string.ui_160),()->external(URL)),slot());root.addView(toolbar);
  root.addView(text(L.s(MapActivity.this,map.note),12));
  state=text(L.s(MapActivity.this,R.string.ui_164),11);root.addView(state);
  try{
   web=new WebView(this);WebSettings settings=web.getSettings();settings.setJavaScriptEnabled(true);settings.setDomStorageEnabled(true);settings.setGeolocationEnabled(false);settings.setAllowFileAccess(false);settings.setAllowContentAccess(false);settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);settings.setCacheMode(Maps.local(map)?WebSettings.LOAD_DEFAULT:WebSettings.LOAD_NO_CACHE);settings.setBuiltInZoomControls(true);settings.setDisplayZoomControls(false);
   CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
   web.setWebChromeClient(new WebChromeClient(){@Override public void onPermissionRequest(PermissionRequest request){request.deny();}});
   web.setWebViewClient(new WebViewClient(){
    @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){Uri u=r.getUrl();if("https".equals(u.getScheme())&&map.allows(u.getHost()))return false;if(r.isForMainFrame()&&r.hasGesture())external(u.toString());return true;}
    // Bundled Leaflet is served under an https origin so the page has a proper origin and referrer for map tiles.
    @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){String u=r.getUrl().toString();if(!u.startsWith(ASSETS))return null;
     String name=r.getUrl().getLastPathSegment();if(u.startsWith(ASSETS+"spot/"))return spot(name);if(name==null||!(name.equals("leaflet.js")||name.equals("leaflet.css")))return new WebResourceResponse("text/plain","utf-8",404,"Not Found",null,null);
     try{return new WebResourceResponse(name.endsWith(".js")?"application/javascript":"text/css","utf-8",getAssets().open(name));}catch(java.io.IOException e){return null;}}
    @Override public void onPageFinished(WebView v,String url){if(!failed)state.setText((Maps.local(map)?counts:map==Maps.ALERTS?L.s(MapActivity.this,R.string.ui_163):String.format(java.util.Locale.ROOT,L.s(MapActivity.this,R.string.feat_map_loaded),map.host)));}
    @Override public void onReceivedError(WebView v,WebResourceRequest r,WebResourceError e){if(r.isForMainFrame())error();}
    @Override public void onReceivedHttpError(WebView v,WebResourceRequest r,WebResourceResponse response){if(r.isForMainFrame()&&response.getStatusCode()>=400)error();}
    // On a phone short of memory Android may kill the page; without this it would take the alert checks down too.
    @Override public boolean onRenderProcessGone(WebView v,RenderProcessGoneDetail d){if(v.getParent() instanceof android.view.ViewGroup)((android.view.ViewGroup)v.getParent()).removeView(v);v.destroy();web=null;error();return true;}
    @Override public void onReceivedSslError(WebView v,SslErrorHandler handler,android.net.http.SslError e){handler.cancel();error();}
   });
   root.addView(web,new LinearLayout.LayoutParams(-1,0,1));load();
  }catch(Exception e){state.setText(L.s(MapActivity.this,R.string.ui_166));}
 }
 @Override protected void onResume(){super.onResume();MonitorService.ensure(this);if(web!=null){web.onResume();}clock.removeCallbacks(poll);clock.post(poll);}
 @Override protected void onPause(){clock.removeCallbacks(poll);if(web!=null){web.onPause();}super.onPause();}
 @Override protected void onDestroy(){if(web!=null){web.stopLoading();if(web.getParent() instanceof android.view.ViewGroup)((android.view.ViewGroup)web.getParent()).removeView(web);web.destroy();web=null;}super.onDestroy();}
}



