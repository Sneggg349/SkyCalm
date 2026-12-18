package ua.skycalm.app;
import android.content.*;import android.media.*;import android.os.*;import android.speech.tts.*;
import java.util.*;

/**
 * Speaks alerts aloud with the phone's own speech engine. Off until the user turns it on and independent of the
 * notification switches. If the phone has no voice for the app's language nothing is read with a wrong one.
 */
public final class Voice {
 static final int ALERT=1,BALLISTIC=2,CLEAR=3,EARLY=4;
 static final int READY=1,ONLINE=2,MISSING=3,NO_ENGINE=4;
 private static final Handler main=new Handler(Looper.getMainLooper());
 private static TextToSpeech tts;private static PowerManager.WakeLock awake;private static AudioFocusRequest focus;private static int session;private static long lastEarly;
 /** The latest words handed to the engine (read by tests). */
 static String last="";

 public static boolean on(Context c){return Repo.prefs(c).getBoolean("voiceOn",false);}
 static boolean clear(Context c){return Repo.prefs(c).getBoolean("voiceClear",true);}
 static boolean loud(Context c){return Repo.prefs(c).getBoolean("voiceLoud",true);}

 static void say(Context c,int what){
  if(!on(c)||what==CLEAR&&!clear(c))return;
  if(what==EARLY){long now=SystemClock.elapsedRealtime();if(lastEarly>0&&now-lastEarly<5*60_000L)return;lastEarly=now;}
  speak(c,what);
 }
 static String words(Context c,int what){
  Context lc=L.context(c);return String.format(Locale.ROOT,L.s(lc,what==ALERT?R.string.feat_voice_say_alert:what==BALLISTIC?R.string.feat_voice_say_ballistic:what==CLEAR?R.string.feat_voice_say_clear:R.string.feat_voice_say_early),Place.current(c).label());}
 static void speak(Context context,int what){Context c=context.getApplicationContext();String words=words(c,what);main.post(()->start(c,what,words));}
 /** A newer official message replaces the one being read; an unofficial one never interrupts. */
 private static void start(Context c,int what,String words){
  if(what==EARLY&&tts!=null)return;
  AudioManager am=c.getSystemService(AudioManager.class);int mode=am.getMode();if(mode==AudioManager.MODE_IN_CALL||mode==AudioManager.MODE_IN_COMMUNICATION)return; // never talk into a call
  stop(c);last=words;int mine=++session;
  try{awake=c.getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"skycalm:voice");awake.setReferenceCounted(false);awake.acquire(45_000);}catch(Exception ignored){}
  main.postDelayed(()->end(c,mine),40_000); // an engine that never answers must not hold anything
  tts=new TextToSpeech(c,status->main.post(()->{
   if(mine!=session)return;if(status!=TextToSpeech.SUCCESS||tts==null){end(c,mine);return;}
   try{
    int st=voice(c,tts);if(st!=READY&&st!=ONLINE){end(c,mine);return;}
    AudioAttributes a=new AudioAttributes.Builder().setUsage(what!=CLEAR&&loud(c)?AudioAttributes.USAGE_ALARM:AudioAttributes.USAGE_NOTIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build();
    tts.setAudioAttributes(a);tts.setSpeechRate(0.95f);
    tts.setOnUtteranceProgressListener(new UtteranceProgressListener(){
     @Override public void onStart(String id){}
     @Override public void onDone(String id){if("end".equals(id))main.post(()->end(c,mine));}
     @Override public void onError(String id){main.post(()->end(c,mine));}});
    focus=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK).setAudioAttributes(a).build();am.requestAudioFocus(focus);
    // The short pause lets the notification sound start first. Urgent words are said twice.
    tts.playSilentUtterance(900,TextToSpeech.QUEUE_FLUSH,"pause");
    if(what!=CLEAR){tts.speak(words,TextToSpeech.QUEUE_ADD,null,"first");tts.playSilentUtterance(700,TextToSpeech.QUEUE_ADD,"gap");}
    if(tts.speak(words,TextToSpeech.QUEUE_ADD,null,"end")!=TextToSpeech.SUCCESS)end(c,mine);
   }catch(Exception e){end(c,mine);}
  }));
 }
 private static void end(Context c,int mine){if(mine==session)stop(c);}
 private static void stop(Context c){
  session++;if(tts!=null){try{tts.stop();tts.shutdown();}catch(Exception ignored){}tts=null;}
  if(focus!=null){try{c.getSystemService(AudioManager.class).abandonAudioFocusRequest(focus);}catch(Exception ignored){}focus=null;}
  if(awake!=null){try{if(awake.isHeld())awake.release();}catch(Exception ignored){}awake=null;}
 }
 /** Prefers a voice stored on the phone: an alert must not depend on the network. */
 private static int voice(Context c,TextToSpeech t){
  String code=L.code(c);Locale want=new Locale(code,code.equals("uk")?"UA":code.equals("ru")?"RU":"US");int ok=t.isLanguageAvailable(want);
  if(ok==TextToSpeech.LANG_MISSING_DATA||ok==TextToSpeech.LANG_NOT_SUPPORTED)return MISSING;
  t.setLanguage(want);
  try{
   android.speech.tts.Voice cur=t.getVoice();if(cur!=null&&lang(cur.getLocale()).equals(code)&&!cur.isNetworkConnectionRequired()&&installed(cur))return READY;
   boolean online=false;Set<android.speech.tts.Voice> all=t.getVoices();
   if(all!=null)for(android.speech.tts.Voice v:all){if(v==null||v.getLocale()==null||!lang(v.getLocale()).equals(code)||!installed(v))continue;if(!v.isNetworkConnectionRequired()){t.setVoice(v);return READY;}online=true;}
   if(online)return ONLINE;if(all!=null&&!all.isEmpty()&&cur!=null&&!installed(cur))return MISSING;
  }catch(Exception ignored){}
  return READY;
 }
 private static boolean installed(android.speech.tts.Voice v){return v.getFeatures()==null||!v.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED);}
 /** Engines use both "uk" and "ukr". */
 private static String lang(Locale l){String x=l.getLanguage();return x.equals("ukr")?"uk":x.equals("rus")?"ru":x.equals("eng")?"en":x;}
 interface Answer{void is(int status);}
 /** Looks for a voice without saying anything; answers once on the main thread. */
 static void check(Context context,Answer a){
  Context c=context.getApplicationContext();TextToSpeech[] t={null};boolean[] done={false};
  Runnable late=()->{if(done[0])return;done[0]=true;if(t[0]!=null)t[0].shutdown();a.is(NO_ENGINE);};main.postDelayed(late,10_000);
  t[0]=new TextToSpeech(c,status->main.post(()->{if(done[0])return;done[0]=true;main.removeCallbacks(late);int st=NO_ENGINE;try{if(status==TextToSpeech.SUCCESS)st=voice(c,t[0]);t[0].shutdown();}catch(Exception ignored){}a.is(st);}));
 }
 private Voice(){}
}
