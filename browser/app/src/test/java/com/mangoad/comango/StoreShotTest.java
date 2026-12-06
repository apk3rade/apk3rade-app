package com.mangoad.comango;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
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

    static MainActivity light() { return themed(2); }

    /** theme 0 = the system's, 1 = light, 2 = dark. */
    static MainActivity themed(int th) {
        RuntimeEnvironment.getApplication().getSharedPreferences("mb", 0).edit()
            .putInt("theme", th)
            .putInt("yt_version", 0)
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

    /** A phone-aspect card: the element at its real size on the app's dark page, the caption under it. */
    static View card(android.content.Context c, View element, int elementW, int elementH, String caption) {
        FrameLayout root = new FrameLayout(c);
        root.setBackgroundColor(0xFF0B1017);
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        if (elementW > 0 && elementH > 0) col.addView(element, new LinearLayout.LayoutParams(elementW, elementH));
        else col.addView(element, new LinearLayout.LayoutParams(-2, -2));
        TextView cap = Ds.text(c, caption, 20, 0xFFDCE4EE, false);
        cap.setGravity(Gravity.CENTER);
        cap.setMaxWidth(860);
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-2, -2);
        cl.topMargin = 46;
        col.addView(cap, cl);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER);
        lp.setMargins(60, 0, 60, 0);
        root.addView(col, lp);
        return root;
    }

    @Test public void store3StripCard() throws Exception {
        if (System.getProperty("render") == null) return;
        MainActivity a = light();
        a.cur.url = "https://youtu.be/dQw4w9WgXcQ";
        a.ytStripOn = true;
        a.updateYtBar();
        View bar = a.ytBar;
        if (bar.getParent() instanceof android.view.ViewGroup) ((android.view.ViewGroup) bar.getParent()).removeView(bar);
        save(shot(card(a, bar, 980, 132, "سرعة التشغيل والصوت في الخلفية والتحميل، في شريط واحد فوق أي فيديو."), W, H), "store-3-strip");
    }

    @Test public void store4OfferCard() throws Exception {
        if (System.getProperty("render") == null) return;
        MainActivity a = light();
        a.cur.url = "https://youtu.be/dQw4w9WgXcQ";
        a.maybeVideoToast(a.cur.url);
        View pill = a.videoToast;
        pill.setAlpha(1f);
        if (pill.getParent() instanceof android.view.ViewGroup) ((android.view.ViewGroup) pill.getParent()).removeView(pill);
        save(shot(card(a, pill, 0, 0, "أول ما يفتح الفيديو بيسألك: الفيديو ولا الصوت بس؟"), W, H), "store-4-offer");
    }

    @Test public void store5WidgetCard() throws Exception {
        if (System.getProperty("render") == null) return;
        android.content.Context c = RuntimeEnvironment.getApplication();
        View tile = WidgetProvider.views(c).apply(c, new FrameLayout(c));
        save(shot(card(c, tile, 820, 216, "ويدجت على الشاشة الرئيسية: انسخ الرابط واضغط، التحميل يبدأ لوحده."), W, H), "store-5-widget");
    }

    @Test public void navOnAYouTubeVideo() throws Exception {
        if (System.getProperty("render") == null) return;
        MainActivity a = light();
        a.cur.url = "https://m.youtube.com/watch?v=dQw4w9WgXcQ";
        a.updateYtNav(); a.updateYtBar();
        save(shot(a.root, W, H), "nav-1-watch");
    }

    @Test public void navOnTheHomeFeed() throws Exception {
        if (System.getProperty("render") == null) return;
        MainActivity a = light();
        a.cur.url = "https://m.youtube.com/";
        a.updateYtNav();
        save(shot(a.root, W, H), "nav-2-home");
    }

    @Test public void navTheMenuCarriesTheStripEntry() throws Exception {
        if (System.getProperty("render") == null) return;
        MainActivity a = light();
        a.cur.url = "https://m.youtube.com/watch?v=dQw4w9WgXcQ";
        View m = a.menuView(() -> {});
        save(shot(card(a, m, 0, 0, "القائمة: مدخل واحد يفتح شريط السرعة والتحميل، والشريط مقفول افتراضيا."), W, H), "nav-4-menu");
    }

    @Test public void navTwoYouTubeVersions() throws Exception {
        if (System.getProperty("render") == null) return;
        MainActivity a = light();
        a.cur.url = "https://m.youtube.com/";
        a.ytVersion = 1; a.updateYtNav();
        save(shot(a.root, W, H), "mode-app");
        MainActivity b = light();
        b.cur.url = "https://m.youtube.com/";
        b.ytVersion = 0; b.updateYtNav();
        save(shot(b.root, W, H), "mode-browser");
    }

    @Test public void navShortsHasNoBottomBar() throws Exception {
        if (System.getProperty("render") == null) return;
        MainActivity a = light();
        a.cur.url = "https://m.youtube.com/shorts/abc123";
        a.updateYtNav();
        save(shot(a.root, W, H), "shorts");
    }

    @Test public void navTheWidgetSet() throws Exception {
        if (System.getProperty("render") == null) return;
        android.content.Context c = RuntimeEnvironment.getApplication();
        Store st = new Store(c);
        java.util.List<String[]> bm = new java.util.ArrayList<>();
        bm.add(new String[]{"يوتيوب كومانجو", "https://m.youtube.com/"});
        bm.add(new String[]{"متجر Apk3rade", "https://apk3rade.mangoad.online/"});
        bm.add(new String[]{"جوجل", "https://www.google.com/"});
        bm.add(new String[]{"ويكيبيديا", "https://ar.wikipedia.org/"});
        st.save("bookmarks", bm);
        View raw = android.view.LayoutInflater.from(c).inflate(R.layout.widget_links, null);
        raw.findViewById(R.id.wl_title).setVisibility(View.VISIBLE);
        ((TextView) raw.findViewById(R.id.wl_1)).setText("يوتيوب كومانجو");
        ((TextView) raw.findViewById(R.id.wl_2)).setText("متجر Apk3rade");
        ((TextView) raw.findViewById(R.id.wl_3)).setText("جوجل");
        ((TextView) raw.findViewById(R.id.wl_4)).setText("ويكيبيديا");
        save(shot(raw, 900, 420), "widget-links-raw");
        save(shot(plate(c, LinksWidgetProvider.views(c)), 900, 500), "widget-links");
        save(shot(plate(c, SearchWidgetProvider.views(c)), 900, 220), "widget-search");
        save(shot(plate(c, ShieldsWidgetProvider.views(c)), 480, 460), "widget-shields");
    }

    /** A widget as the launcher draws it, on the home screen's own dark background. */
    static View plate(android.content.Context c, android.widget.RemoteViews rv) {
        FrameLayout f = new FrameLayout(c);
        f.setBackgroundColor(0xFF0B1017);
        FrameLayout host = new FrameLayout(c);
        View v = rv.apply(c, host);
        v.measure(View.MeasureSpec.makeMeasureSpec(900, View.MeasureSpec.AT_MOST), View.MeasureSpec.makeMeasureSpec(500, View.MeasureSpec.AT_MOST));
        f.addView(v, new FrameLayout.LayoutParams(v.getMeasuredWidth(), v.getMeasuredHeight()));
        return f;
    }

    @Test public void ytBarsDark() throws Exception {
        if (System.getProperty("render") == null) return;
        MainActivity a = themed(2);
        a.cur.url = "https://m.youtube.com/";
        a.updateYtNav();
        save(shot(a.root, W, H), "bars-dark");
    }

    @Test public void ytBarsLight() throws Exception {
        if (System.getProperty("render") == null) return;
        MainActivity a = themed(1);
        a.cur.url = "https://m.youtube.com/";
        a.updateYtNav();
        save(shot(a.root, W, H), "bars-light");
    }

    @Test public void navOnAnotherSite() throws Exception {
        if (System.getProperty("render") == null) return;
        MainActivity a = light();
        a.cur.url = "https://example.com/";
        a.updateYtNav();
        save(shot(a.root, W, H), "nav-3-other");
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
