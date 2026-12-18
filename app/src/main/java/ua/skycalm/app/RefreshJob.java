package ua.skycalm.app;
import android.app.job.*;import android.content.*;
public class RefreshJob extends JobService {
 public static void schedule(Context c){
  JobScheduler js=c.getSystemService(JobScheduler.class);
  if(js.getPendingJob(31)==null)js.schedule(new JobInfo.Builder(31,new ComponentName(c,RefreshJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(15*60_000L).setPersisted(true).build());
 }
 public static void once(Context c){
  c.getSystemService(JobScheduler.class).schedule(new JobInfo.Builder(32,new ComponentName(c,RefreshJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).build());
 }
 @Override public boolean onStartJob(JobParameters p){if(Repo.busy.get())return false;Repo.refresh(this,()->jobFinished(p,false));return true;}
 @Override public boolean onStopJob(JobParameters p){return true;}
}

