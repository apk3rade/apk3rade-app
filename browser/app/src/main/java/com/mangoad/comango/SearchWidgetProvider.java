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
 * A search bar on the home screen. A widget cannot hold a text field on Android, so the tap opens the
 * browser with the address field focused and the keyboard up: one tap from the home screen to typing.
 */
public class SearchWidgetProvider extends AppWidgetProvider {

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        for (int id : ids) m.updateAppWidget(id, views(c));
    }

    static void refresh(Context c) {
        try {
            AppWidgetManager m = AppWidgetManager.getInstance(c);
            int[] ids = m.getAppWidgetIds(new ComponentName(c, SearchWidgetProvider.class));
            if (ids != null) for (int id : ids) m.updateAppWidget(id, views(c));
        } catch (Throwable ignored) {}
    }

    static RemoteViews views(Context c) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_search);
        boolean night = (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        v.setInt(R.id.ws_root, "setBackgroundResource", night ? R.drawable.widget_bg_night : R.drawable.widget_bg);
        v.setTextColor(R.id.ws_hint, night ? 0xFFB9C4D2 : 0xFF5B6B80);
        v.setInt(R.id.ws_icon, "setBackgroundResource", night ? R.drawable.widget_chip_night : R.drawable.widget_chip);
        v.setInt(R.id.ws_logo, "setColorFilter", night ? 0xFF8AA6C8 : 0xFF34597F);
        v.setInt(R.id.ws_icon, "setColorFilter", night ? 0xFFD6E4F7 : 0xFFFFFFFF);
        v.setOnClickPendingIntent(R.id.ws_root, open(c));
        return v;
    }

    static PendingIntent open(Context c) {
        Intent i = new Intent(c, MainActivity.class).setAction(Intent.ACTION_MAIN)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra("search", true);
        return PendingIntent.getActivity(c, 20, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
