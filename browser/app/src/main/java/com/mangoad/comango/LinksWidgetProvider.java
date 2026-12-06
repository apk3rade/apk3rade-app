package com.mangoad.comango;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.net.Uri;
import android.widget.RemoteViews;
import java.util.List;

/**
 * The sites he keeps. Four rows straight from the bookmarks list, each one opening in the browser, so
 * the places he actually uses are one tap from the home screen instead of two.
 */
public class LinksWidgetProvider extends AppWidgetProvider {
    static final int ROWS = 4;
    static final int[] ROW_IDS = {R.id.wl_1, R.id.wl_2, R.id.wl_3, R.id.wl_4};

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        for (int id : ids) m.updateAppWidget(id, views(c));
    }

    static void refresh(Context c) {
        try {
            AppWidgetManager m = AppWidgetManager.getInstance(c);
            int[] ids = m.getAppWidgetIds(new ComponentName(c, LinksWidgetProvider.class));
            if (ids != null) for (int id : ids) m.updateAppWidget(id, views(c));
        } catch (Throwable ignored) {}
    }

    /** The first four bookmarks, in the order the browser keeps them. */
    static List<String[]> links(Context c) {
        List<String[]> l = new Store(c).list("bookmarks");
        return l.size() > ROWS ? l.subList(0, ROWS) : l;
    }

    static RemoteViews views(Context c) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_links);
        boolean night = (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        v.setInt(R.id.wl_root, "setBackgroundResource", night ? R.drawable.widget_bg_night : R.drawable.widget_bg);
        v.setTextColor(R.id.wl_title, night ? 0xFF8AA6C8 : 0xFF34597F);
        for (int id : ROW_IDS) { v.setTextColor(id, night ? 0xFFE6ECF4 : 0xFF1B2B40); v.setInt(id, "setBackgroundResource", night ? R.drawable.widget_row_night : R.drawable.widget_row); }
        List<String[]> l = links(c);
        if (l.isEmpty()) {
            // an empty list still says what to do, in the first row, instead of showing four blanks
            v.setTextViewText(ROW_IDS[0], c.getString(R.string.widget_links_empty));
            v.setViewVisibility(ROW_IDS[0], android.view.View.VISIBLE);
            for (int i = 1; i < ROWS; i++) v.setViewVisibility(ROW_IDS[i], android.view.View.GONE);
            v.setOnClickPendingIntent(R.id.wl_title, openHome(c));
            return v;
        }
        for (int i = 0; i < ROWS; i++) {
            if (i < l.size()) {
                String title = l.get(i)[0] == null || l.get(i)[0].isEmpty() ? l.get(i)[1] : l.get(i)[0];
                v.setTextViewText(ROW_IDS[i], title);
                v.setViewVisibility(ROW_IDS[i], android.view.View.VISIBLE);
                v.setOnClickPendingIntent(ROW_IDS[i], open(c, i, l.get(i)[1]));
            } else {
                v.setViewVisibility(ROW_IDS[i], android.view.View.GONE);
            }
        }
        v.setOnClickPendingIntent(R.id.wl_title, openHome(c));
        return v;
    }

    static PendingIntent open(Context c, int slot, String url) {
        Intent i = new Intent(c, MainActivity.class).setAction(Intent.ACTION_VIEW)
            .setData(Uri.parse(url))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(c, 40 + slot, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static PendingIntent openHome(Context c) {
        Intent i = new Intent(c, MainActivity.class).setAction(Intent.ACTION_MAIN)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(c, 39, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
