package com.mangoad.comango;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.widget.RemoteViews;

/**
 * The home-screen tile: one tap opens the downloader and takes whatever video link is on the
 * clipboard. A widget cannot hold a text field, so the link comes from the clipboard - copy a video
 * link anywhere, tap the tile, the screen opens with the link in it and starts looking at it.
 *
 * It carries the app's own colours, light or dark to match the phone, and nothing else: no
 * background work, no updates on a timer (updatePeriodMillis is 0), no network.
 */
public class WidgetProvider extends AppWidgetProvider {

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        for (int id : ids) m.updateAppWidget(id, views(c));
    }

    /** Rebuilds every placed tile, for when the phone switches between light and dark. */
    static void refresh(Context c) {
        try {
            AppWidgetManager m = AppWidgetManager.getInstance(c);
            int[] ids = m.getAppWidgetIds(new ComponentName(c, WidgetProvider.class));
            if (ids != null && ids.length > 0) for (int id : ids) m.updateAppWidget(id, views(c));
        } catch (Throwable ignored) {}
    }

    static RemoteViews views(Context c) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_download);
        boolean night = (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        v.setInt(R.id.w_root, "setBackgroundResource", night ? R.drawable.widget_bg_night : R.drawable.widget_bg);
        int fg = night ? 0xFFE6ECF4 : 0xFF1B2B40;
        v.setInt(R.id.w_icon, "setBackgroundResource", night ? R.drawable.widget_chip_night : R.drawable.widget_chip);
        v.setTextColor(R.id.w_title, fg);
        v.setTextColor(R.id.w_sub, night ? 0xFFB9C4D2 : 0xFF5B6B80);
        v.setInt(R.id.w_icon, "setColorFilter", night ? 0xFFD6E4F7 : 0xFFFFFFFF);
        v.setOnClickPendingIntent(R.id.w_root, open(c));
        return v;
    }

    /** The tap: the downloader, told to take the clipboard link and start on it. */
    static PendingIntent open(Context c) {
        Intent i = new Intent(c, DownloaderActivity.class)
            .setAction(Intent.ACTION_MAIN)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(DownloaderActivity.EXTRA_FROM_WIDGET, true);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getActivity(c, 0, i, flags);
    }
}
