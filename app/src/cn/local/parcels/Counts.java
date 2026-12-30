package cn.local.parcels;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

public final class Counts extends AppWidgetProvider {
  @Override
  public void onUpdate(Context c, AppWidgetManager manager, int[] ids) {
    update(c, new Local(c).book);
  }

  // Never scan SMS from a widget callback. Only publish aggregate counts.
  static void update(Context c, Book book) {
    AppWidgetManager manager = AppWidgetManager.getInstance(c);
    if (manager == null) return;
    ComponentName name = new ComponentName(c, Counts.class);
    if (manager.getAppWidgetIds(name).length == 0) return;
    int total = 0, lockers = 0;
    for (Book.Item i : book.items)
      if (i.done == 0) {
        total++;
        if (i.locker()) lockers++;
      }
    RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.counts);
    v.setTextViewText(R.id.count, "待取 " + total + " 件");
    v.setTextViewText(R.id.breakdown, "驿站 " + (total - lockers) + "  ·  近邻宝 " + lockers);
    Intent launch =
        new Intent(c, MainActivity.class)
            .setAction("cn.local.parcels.SHOW_PENDING")
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
    v.setOnClickPendingIntent(
        R.id.panel,
        PendingIntent.getActivity(
            c, 0, launch, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
    manager.updateAppWidget(name, v);
  }
}
