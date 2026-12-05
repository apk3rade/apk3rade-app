package com.mangoad.comango;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import java.io.File;
import java.io.FileOutputStream;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * The six store screenshots, drawn from the real activities at a real phone size.
 * Nothing here is a mockup: each image is the app's own view tree, measured, laid out and drawn
 * through the normal Android pipeline. What the harness cannot provide is stated in the report:
 * a WebView shows no page, and the download engine cannot run here.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w360dp-h780dp-xxhdpi")
public class StoreShotTest {
    static final int W = 1080, H = 2400;
    static final String DIR = System.getProperty("render.dir", "/tmp/store");

    static Bitmap shot(View v, int w, int h) {
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        return b;
    }

    static void save(Bitmap b, String name) throws Exception {
        new File(DIR).mkdirs();
        try (FileOutputStream o = new FileOutputStream(new File(DIR, name + ".png"))) { b.compress(Bitmap.CompressFormat.PNG, 100, o); }
        b.recycle();
    }

    static void set(Object target, String field, Object value) throws Exception {
        java.lang.reflect.Field f = target.getClass().getDeclaredField(field);
        f.setAccessible(true);
        f.set(target, value);
    }

    static MainActivity light() {
        RuntimeEnvironment.getApplication().getSharedPreferences("mb", 0).edit()
            .putInt("theme", 2)                 // the app's own dark look
            .putBoolean("tile_circle", true)
            .putBoolean("menu_grid", true)
            .putBoolean("adblock", true)
            .putBoolean("js", true)
            .putBoolean("cookies", true)
            .putBoolean("noreels", true)
            .putBoolean("restore", true)
            .putBoolean("bg_audio", true)
            .putBoolean("wifionly", false)
            .putBoolean("desktop", false)
            .putBoolean("l_hosts", false)
            .commit();
        Ds.noAnim = true; Ds.variant = 2; Ds.pal = 3; Ds.homeStyle = 0; Ds.mark = 4;
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @Test public void store1Home() throws Exception {
        if (System.getProperty("render") == null) return;
        MainActivity a = light();
        a.monthCount = 0;      // a fresh install has blocked nothing yet: no invented numbers
        a.blockedCount = 0;
        save(shot(a.buildNtp(false), W, H), "store-1-home");
    }

    @Test public void store2Download() throws Exception {
        if (System.getProperty("render") == null) return;
        light();
        DownloaderActivity d = Robolectric.buildActivity(DownloaderActivity.class).setup().get();
        d.link.setText("https://www.youtube.com/watch?v=Kx9mQ2Lp");
        // The engine cannot run in this harness, so the format list is built here and handed to the
        // screen through the same method the engine's answer goes through.
        com.yausername.youtubedl_android.mapper.VideoInfo vi = new com.yausername.youtubedl_android.mapper.VideoInfo();
        set(vi, "title", "١٥ إعداد في الأندرويد بيوفر بطارية ومساحة");
        set(vi, "uploader", "أحمد سالم");
        set(vi, "duration", 512);
        java.util.ArrayList<com.yausername.youtubedl_android.mapper.VideoFormat> fs = new java.util.ArrayList<>();
        int[][] spec = {{1080, 84_000_000}, {720, 41_000_000}, {480, 22_000_000}, {360, 12_000_000}};
        for (int[] s : spec) {
            com.yausername.youtubedl_android.mapper.VideoFormat f = new com.yausername.youtubedl_android.mapper.VideoFormat();
            set(f, "vcodec", "avc1");
            set(f, "height", s[0]);
            set(f, "fileSize", (long) s[1]);
            set(f, "fileSizeApproximate", 0L);
            fs.add(f);
        }
        set(vi, "formats", fs);
        d.showInfo(vi, null);
        save(shot(d.getWindow().getDecorView(), W, H), "store-2-download");
    }

    /** The top of a video page: the real top bar with the video's address, and the strip under it. */
    @Test public void store2Video() throws Exception {
        if (System.getProperty("render") == null) return;
        MainActivity a = light();
        a.cur.url = "https://youtu.be/dQw4w9WgXcQ";
        a.switchTo(a.cur);
        a.urlBox.clearFocus();
        a.urlBox.setText(a.cur.url);
        a.updateYtBar();
        Bitmap full = shot(a.getWindow().getDecorView(), W, H);
        save(Bitmap.createBitmap(full, 0, 0, W, 540), "store-2-video");
        full.recycle();
    }

    /** The strip on its own, as a card. */
    @Test public void store3Strip() throws Exception {
        if (System.getProperty("render") == null) return;
        MainActivity a = light();
        a.cur.url = "https://m.youtube.com/watch?v=dQw4w9WgXcQ";
        a.updateYtBar();
        View bar = a.ytBar;
        if (bar.getParent() instanceof android.view.ViewGroup) ((android.view.ViewGroup) bar.getParent()).removeView(bar);
        FrameLayout holder = new FrameLayout(a);
        holder.setBackgroundColor(0xFF0B1017);
        holder.addView(bar, new FrameLayout.LayoutParams(900, 130, Gravity.CENTER));
        save(shot(holder, W, 608), "store-3-strip");
    }

    /** The widget tile at the size the launcher gives it, on the app's own background. */
    @Test public void store4Widget() throws Exception {
        if (System.getProperty("render") == null) return;
        FrameLayout holder = new FrameLayout(RuntimeEnvironment.getApplication());
        holder.setBackgroundColor(0xFF0B1017);
        View tile = WidgetProvider.views(RuntimeEnvironment.getApplication()).apply(RuntimeEnvironment.getApplication(), holder);
        holder.addView(tile, new FrameLayout.LayoutParams(820, 216, Gravity.CENTER));
        save(shot(holder, W, 608), "store-4-widget");
    }

    /** The offer on its own, as a card. */
    @Test public void store5Offer() throws Exception {
        if (System.getProperty("render") == null) return;
        MainActivity a = light();
        a.cur.url = "https://m.youtube.com/watch?v=dQw4w9WgXcQ";
        a.maybeVideoToast(a.cur.url);
        View pill = a.videoToast;
        pill.setAlpha(1f);
        if (pill.getParent() instanceof android.view.ViewGroup) ((android.view.ViewGroup) pill.getParent()).removeView(pill);
        FrameLayout holder = new FrameLayout(a);
        holder.setBackgroundColor(0xFF0B1017);
        holder.addView(pill, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        save(shot(holder, W, 608), "store-5-offer");
    }

    @Test public void store3Settings() throws Exception {
        if (System.getProperty("render") == null) return;
        MainActivity a = light();
        a.showSettings();
        save(shot(a.overlay, W, H), "store-3-settings");
    }

    @Test public void store4AppWindow() throws Exception {
        if (System.getProperty("render") == null) return;
        light();
        android.content.Intent i = new android.content.Intent(RuntimeEnvironment.getApplication(), SiteAppActivity.class)
            .setAction(android.content.Intent.ACTION_VIEW)
            .putExtra(SiteAppActivity.EXTRA_URL, "https://m.youtube.com/watch?v=Kx9mQ2")
            .putExtra(SiteAppActivity.EXTRA_TITLE, "يوتيوب");
        SiteAppActivity act = Robolectric.buildActivity(SiteAppActivity.class, i).setup().get();
        save(shot(act.getWindow().getDecorView(), W, H), "store-4-app-window");
    }

    @Test public void store5Tabs() throws Exception {
        if (System.getProperty("render") == null) return;
        MainActivity a = light();
        MainActivity.Tab t1 = a.newTab("https://m.youtube.com/watch?v=Kx9mQ2", false); t1.title = "يوتيوب • مقطع";
        MainActivity.Tab t2 = a.newTab("https://ar.wikipedia.org/wiki/مانجو", false); t2.title = "مانجو - ويكيبيديا";
        MainActivity.Tab t3 = a.newTab("https://apk3rade.mangoad.online", false); t3.title = "متجر Apk3rade";
        a.showTabs();
        save(shot(a.overlay, W, H), "store-5-tabs");
    }

    @Test public void store6Tools() throws Exception {
        if (System.getProperty("render") == null) return;
        MainActivity a = light();
        MainActivity.Tab t = a.newTab("https://ar.wikipedia.org/wiki/مانجو", false);
        t.url = "https://ar.wikipedia.org/wiki/مانجو"; t.title = "مانجو - ويكيبيديا"; t.blockedPage = 14;
        a.cur = t;
        a.showTools();
        save(shot(a.overlay, W, H), "store-6-tools");
    }

    /** An extra, in case the app-window shot cannot be used: the shields panel is the same story. */
    @Test public void store7Shields() throws Exception {
        if (System.getProperty("render") == null) return;
        MainActivity a = light();
        MainActivity.Tab t = a.newTab("https://ar.wikipedia.org/wiki/مانجو", false);
        t.url = "https://ar.wikipedia.org/wiki/مانجو"; t.title = "مانجو - ويكيبيديا";
        t.blockedPage = 14;
        a.cur = t;
        a.showShields();
        save(shot(a.overlay, W, H), "store-7-shields");
    }
}
