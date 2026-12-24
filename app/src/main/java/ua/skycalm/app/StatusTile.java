package ua.skycalm.app;
import android.app.PendingIntent;import android.content.*;import android.graphics.drawable.Icon;import android.os.Build;import android.service.quicksettings.*;

/** Quick Settings tile: official status of the selected place. Unknown or stale data is shown as unavailable, never as all-clear. */
public class StatusTile extends TileService {
 public static void update(Context c){try{TileService.requestListeningState(c,new ComponentName(c,StatusTile.class));}catch(Exception ignored){}}
 @Override public void onStartListening(){
  Tile t=getQsTile();if(t==null)return;Context c=L.context(this);Repo.Snapshot s=Repo.get(this);boolean valid=s.valid();
  t.setIcon(Icon.createWithResource(this,R.drawable.ic_tile));
  t.setLabel(valid?(s.state==1?L.s(c,R.string.feat_tile_alert):s.caution()?s.title(c):L.s(c,R.string.feat_tile_clear)):L.s(c,R.string.feat_tile_unknown));
  if(Build.VERSION.SDK_INT>=29)t.setSubtitle(Place.current(this).label()+(s.checked>0?" · "+Engine.clock(s.checked).substring(6,11):""));
  t.setState(valid?(s.state==1||s.caution()?Tile.STATE_ACTIVE:Tile.STATE_INACTIVE):Tile.STATE_INACTIVE);
  t.setContentDescription(Place.current(this).label()+". "+s.title(c));
  t.updateTile();
  if(!Repo.busy.get()&&System.currentTimeMillis()-Repo.lastAttempt>15_000)Repo.refresh(this,null);
 }
 @Override public void onClick(){
  Intent open=new Intent(this,MainActivity.class).putExtra("refresh",true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
  if(Build.VERSION.SDK_INT>=34)startActivityAndCollapse(PendingIntent.getActivity(this,77,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
  else startActivityAndCollapse(open);
 }
}
