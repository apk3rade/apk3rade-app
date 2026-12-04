package com.mangoad.comango;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.File;
import java.io.FileOutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Site icon cache: icons seen by WebView are saved, missing ones are fetched once from the site itself. */
final class Fav {
    private Fav() {}
    private static final ExecutorService EX = Executors.newSingleThreadExecutor();
    interface Cb { void got(Bitmap b); }

    static File file(Context c, String host) {
        File dir = new File(c.getCacheDir(), "fav"); dir.mkdirs();
        return new File(dir, host.replaceAll("[^a-zA-Z0-9.-]", "_") + ".png");
    }

    static String host(String url) {
        try { String h = android.net.Uri.parse(url).getHost(); return h == null ? null : h.replaceFirst("^(www|m|mobile)\\.", ""); } catch (Exception e) { return null; }
    }

    static Bitmap get(Context c, String url) {
        String h = host(url); if (h == null) return null;
        File f = file(c, h);
        return f.exists() ? BitmapFactory.decodeFile(f.getPath()) : null;
    }

    static void put(Context c, String url, Bitmap b) {
        String h = host(url); if (h == null || b == null) return;
        try (FileOutputStream o = new FileOutputStream(file(c, h))) { b.compress(Bitmap.CompressFormat.PNG, 100, o); } catch (Exception ignored) {}
    }

    /** Loads from cache or network on a background thread; cb runs on that thread. */
    static void fetch(final Context c, final String url, final Cb cb) {
        final String h = host(url); if (h == null) return;
        EX.execute(() -> {
            try {
                File f = file(c, h);
                if (f.exists()) { cb.got(BitmapFactory.decodeFile(f.getPath())); return; }
                for (String u : new String[]{"https://" + h + "/apple-touch-icon.png", "https://www." + h + "/favicon.ico", "https://" + h + "/favicon.ico"}) {
                    HttpURLConnection k = (HttpURLConnection) new URL(u).openConnection();
                    k.setConnectTimeout(4000); k.setReadTimeout(4000); k.setInstanceFollowRedirects(true);
                    try {
                        if (k.getResponseCode() != 200) continue;
                        Bitmap b = BitmapFactory.decodeStream(k.getInputStream());
                        if (b != null && b.getWidth() >= 16) { put(c, url, b); cb.got(b); return; }
                    } finally { k.disconnect(); }
                }
            } catch (Throwable ignored) {}
        });
    }
}
