package ua.skycalm.app;
import android.app.job.*;import android.content.*;
public class RefreshJob extends JobService {
 /** High numbers: WorkManager inside the ads library hands out job ids from zero and would replace ours. */
 static final int PERIODIC=2_000_000_031,ONCE=2_000_000_032;
 public static void schedule(Context c){
  JobScheduler js=c.getSystemService(JobScheduler.class);
  for(int old=31;old<=32;old++){JobInfo j=js.getPendingJob(old);if(j!=null&&j.getService().getClassName().equals(RefreshJob.class.getName()))js.cancel(old);}
  if(js.getPendingJob(PERIODIC)==null)js.schedule(new JobInfo.Builder(PERIODIC,new ComponentName(c,RefreshJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(15*60_000L).setPersisted(true).build());
 }
 public static void once(Context c){
  c.getSystemService(JobScheduler.class).schedule(new JobInfo.Builder(ONCE,new ComponentName(c,RefreshJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).build());
 }
 @Override public boolean onStartJob(JobParameters p){if(Repo.busy.get())return false;Repo.refresh(this,()->jobFinished(p,false));return true;}
 @Override public boolean onStopJob(JobParameters p){return true;}
}

