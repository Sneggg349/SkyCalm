package ua.skycalm.app;
import android.content.*;
/** Fires shortly before a planned outage; re-reads the saved schedule, so a changed schedule is never announced from stale alarm data. */
public class PowerReminder extends BroadcastReceiver {
 @Override public void onReceive(Context c,Intent i){try{PowerInfo.remind(c);}catch(Exception ignored){}}
}
