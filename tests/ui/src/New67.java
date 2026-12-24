package ua.skycalm.app;
import android.app.*;import android.content.*;import android.view.*;import org.junit.*;import static org.junit.Assert.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;import java.util.*;
/** Gemini settings explain where the key comes from. */
@RunWith(RobolectricTestRunner.class) @Config(sdk=34,qualifiers="w411dp-h891dp-420dpi") @GraphicsMode(GraphicsMode.Mode.NATIVE) @LooperMode(LooperMode.Mode.PAUSED)
public class New67{
 static View find(View v,String s){if(v instanceof android.widget.TextView&&((android.widget.TextView)v).getText().toString().equals(s))return v;if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){View r=find(((ViewGroup)v).getChildAt(i),s);if(r!=null)return r;}return null;}
 @After public void free(){Repo.busy.set(false);}
 @Test public void keyHint()throws Exception{
  New66 h=new New66();MainActivity a=h.start(New66.NIK);
  a.aiSettings();Shots.idle(700);View root=org.robolectric.shadows.ShadowDialog.getLatestDialog().getWindow().getDecorView();
  assertTrue(New36.has(root,"Create API key"));Shots.shot(root,"g-key",root.getHeight());
  View get=find(root,"Отримати ключ");assertNotNull(get);while(Shadows.shadowOf(a).getNextStartedActivity()!=null);get.performClick();
  assertEquals("https://aistudio.google.com/apikey",Shadows.shadowOf(a).getNextStartedActivity().getDataString());
  org.robolectric.shadows.ShadowDialog.getLatestDialog().dismiss();GeminiVectors.save(a,true,"test");a.aiSettings();Shots.idle(700);root=org.robolectric.shadows.ShadowDialog.getLatestDialog().getWindow().getDecorView();
  assertFalse("steps are hidden once a key is set",New36.has(root,"Create API key"));assertNotNull(find(root,"Отримати ключ"));
 }
}
