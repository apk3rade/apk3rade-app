package com.mangoad.comango;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.widget.RemoteViews;
import java.util.Locale;

/**
 * How much the shields caught this month, on the home screen. The number is the same one the browser's
 * dashboard shows, read from the same place, so the two can never disagree.
 */
public class ShieldsWidgetProvider extends AppWidgetProvider {

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        for (int id : ids) m.updateAppWidget(id, views(c));
    }

    static void refresh(Context c) {
        try {
            AppWidgetManager m = AppWidgetManager.getInstance(c);
            int[] ids = m.getAppWidgetIds(new ComponentName(c, ShieldsWidgetProvider.class));
            if (ids != null) for (int id : ids) m.updateAppWidget(id, views(c));
        } catch (Throwable ignored) {}
    }

    /** The count the browser dashboard reads: this month's, zeroed when the month rolls over. */
    static int thisMonth(Context c) {
        android.content.SharedPreferences sp = c.getSharedPreferences("mb", Context.MODE_PRIVATE);
        if (!MainActivity.monthKey().equals(sp.getString("blk_m", ""))) return 0;
        return sp.getInt("blk_n", 0);
    }

    static RemoteViews views(Context c) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_shields);
        boolean night = (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        int n = thisMonth(c);
        v.setInt(R.id.wh_root, "setBackgroundResource", night ? R.drawable.widget_bg_night : R.drawable.widget_bg);
        v.setTextViewText(R.id.wh_num, String.format(Locale.US, "%,d", n));
        v.setTextColor(R.id.wh_num, night ? 0xFFE6ECF4 : 0xFF34597F);
        v.setInt(R.id.wh_icon, "setBackgroundResource", night ? R.drawable.widget_chip_night : R.drawable.widget_chip);
        v.setInt(R.id.wh_icon, "setColorFilter", night ? 0xFFD6E4F7 : 0xFFFFFFFF);
        v.setTextColor(R.id.wh_sub, night ? 0xFFB9C4D2 : 0xFF5B6B80);
        v.setTextViewText(R.id.wh_sub, n == 0 ? c.getString(R.string.widget_shields_zero) : c.getString(R.string.widget_shields_sub));
        v.setOnClickPendingIntent(R.id.wh_root, open(c));
        return v;
    }

    static PendingIntent open(Context c) {
        Intent i = new Intent(c, MainActivity.class).setAction(Intent.ACTION_MAIN)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(c, 60, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
