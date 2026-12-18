package ua.skycalm.app;
import android.appwidget.*;import android.content.*;
/** 2x1 widget: status dot, status word, place and snapshot age. Rendering lives in SkyWidget so both stay consistent. */
public class SkyMiniWidget extends AppWidgetProvider {
 @Override public void onEnabled(Context c){RefreshJob.schedule(c);RefreshJob.once(c);MonitorService.ensure(c);}
 @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){RefreshJob.schedule(c);SkyWidget.render(c);RefreshJob.once(c);}
}
