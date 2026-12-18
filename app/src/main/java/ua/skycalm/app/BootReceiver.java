package ua.skycalm.app;
import android.content.*;import android.os.Build;
public class BootReceiver extends BroadcastReceiver {
 @Override public void onReceive(Context c,Intent i){
  if(Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())||Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction())){
   Repo.prefs(c).edit().remove("widgetExpiry").putString("autoReason","boot").apply();
   RefreshJob.schedule(c);RefreshJob.once(c);
   if(MonitorPolicy.canStartAtBoot(Build.VERSION.SDK_INT,MonitorService.enabled(c)))MonitorService.ensure(c);
   SkyWidget.render(c);try{PowerInfo.schedule(c);}catch(Exception ignored){}try{Digest.schedule(c);}catch(Exception ignored){}
  }
 }
}
