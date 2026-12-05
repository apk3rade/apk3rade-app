package com.mangoad.comango;

import android.app.Application;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import org.junit.Test;
import static org.junit.Assert.assertTrue;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/** Renders real screens to PNG (native graphics) for design review. Run with -Drender=1 to write files. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w360dp-h780dp-xxhdpi")
public class RenderTest {
    static final int W = 1080, H = 2340;
    static final String DIR = System.getProperty("render.dir", "/tmp/renders");

    static Bitmap shot(View v, int w, int h) {
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        return b;
    }


    static Bitmap shotWrapOn(View v, int bgColor, int maxW, int maxH) {
        v.measure(View.MeasureSpec.makeMeasureSpec(maxW, View.MeasureSpec.AT_MOST), View.MeasureSpec.makeMeasureSpec(maxH, View.MeasureSpec.AT_MOST));
        int w = Math.max(1, v.getMeasuredWidth()), h = Math.max(1, v.getMeasuredHeight());
        v.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b); cv.drawColor(bgColor); v.draw(cv);
        return b;
    }

    static void save(Bitmap b, String name) throws Exception {
        new File(DIR).mkdirs();
        try (FileOutputStream o = new FileOutputStream(new File(DIR, name + ".png"))) { b.compress(Bitmap.CompressFormat.PNG, 100, o); }
    }

    MainActivity open(boolean dark, float font) {
        RuntimeEnvironment.setFontScale(font);
        android.content.SharedPreferences sp = RuntimeEnvironment.getApplication().getSharedPreferences("mb", 0);
        sp.edit().putInt("theme", dark ? 2 : 1).putBoolean("hero_card", Ds.variant == 2).putBoolean("menu_grid", Ds.variant == 2).commit();
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    View fakePage(MainActivity a) {
        ScrollView sv = new ScrollView(a);
        LinearLayout c = new LinearLayout(a); c.setOrientation(LinearLayout.VERTICAL); c.setPadding(48, 48, 48, 48);
        c.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        c.setBackgroundColor(Color.WHITE);
        TextView t = Ds.text(a, "المانجو", 26, 0xFF202122, true); c.addView(t);
        TextView p = Ds.text(a, "المانجو فاكهة استوائية حلوة المذاق، وهي من أكثر الفواكه انتشارا في العالم. (محتوى الصفحة هنا تمثيلي: العرض الحقيقي يتم بواسطة WebView على الجهاز)", 16, 0xFF202122, false);
        p.setPadding(0, 24, 0, 0); c.addView(p);
        sv.addView(c);
        return sv;
    }

    void screens(int variant, boolean dark, float font, String tag, boolean full) throws Exception {
        Ds.variant = variant; Ds.noAnim = true; Ds.menuGrid = (variant == 2); Ds.heroCard = (variant == 2);
        MainActivity a = open(dark, font);
        save(shot(a.root, W, H), "ntp-" + tag);
        if (!full) return;
        a.cur.url = "https://ar.wikipedia.org/wiki/مانجو"; a.cur.title = "مانجو - ويكيبيديا";
        a.showUrl(a.cur);
        a.refreshNtp();
        a.content.addView(fakePage(a), new FrameLayout.LayoutParams(-1, -1));
        save(shot(a.root, W, H), "main-" + tag);
        MainActivity b = open(dark, font);
        b.newTab("https://m.youtube.com", false); b.cur.title = "يوتيوب"; b.cur.url = "https://m.youtube.com";
        b.newTab("https://ar.wikipedia.org", false); b.cur.title = "ويكيبيديا، الموسوعة الحرة"; b.cur.url = "https://ar.wikipedia.org";
        b.newTab(MainActivity.HOME, true);
        b.showTabs();
        save(shot(b.root, W, H), "tabs-" + tag);
        MainActivity c = open(dark, font);
        FrameLayout f = new FrameLayout(c); f.setBackgroundColor(0xFF222222);
        boolean v2 = variant == 2 && dark;
        f.addView(c.menuView(() -> {}), new FrameLayout.LayoutParams(v2 ? 1020 : 840, -2, v2 ? (Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL) : (Gravity.TOP | Gravity.LEFT)));
        if (!v2) ((FrameLayout.LayoutParams) f.getChildAt(0).getLayoutParams()).setMargins(24, 170, 0, 0); else ((FrameLayout.LayoutParams) f.getChildAt(0).getLayoutParams()).setMargins(0, 0, 0, 40);
        save(shot(f, W, H), "menu-" + tag);
        MainActivity d = open(dark, font);
        d.showSettings();
        save(shot(d.overlay, W, 5600), "settings-" + tag);
    }

    @Test public void renderStore() throws Exception {
        if (System.getProperty("render") == null) return;
        StoreIndex.current = StoreIndex.parse("{\"results\":[{\"slug\":\"a\",\"name\":\"صانع الأوائل\",\"url\":\"https://x.y/a\"},{\"slug\":\"b\",\"name\":\"مانجو PDF\",\"url\":\"https://x.y/b\"},{\"slug\":\"c\",\"name\":\"تطبيق ثالث\",\"url\":\"https://x.y/c\"},{\"slug\":\"d\",\"name\":\"Mango Reader\",\"url\":\"https://x.y/d\"}]}");
        Ds.variant = 2;
        save(shot(open(true, 1f).root, W, 3300), "store-dark");
        save(shot(open(false, 1f).root, W, 3300), "store-light");
        StoreIndex.current = null;
    }

    @Test public void renderTyping() throws Exception {
        if (System.getProperty("render") == null) return;
        Ds.noAnim = true; Ds.variant = 2;
        String j = "{\"results\":[{\"slug\":\"a\",\"name\":\"مانجو PDF\",\"summary\":\"قارئ ومحرر ملفات PDF سريع وبدون إعلانات\",\"version\":\"1.2\",\"size_mb\":18.4,\"url\":\"https://x.y/a\"},{\"slug\":\"b\",\"name\":\"مانجو للتعلم\",\"summary\":\"شرح بالفيديو وتدريبات للصف الثالث\",\"version\":\"2.0\",\"size_mb\":42,\"url\":\"https://x.y/b\"},{\"slug\":\"c\",\"type\":\"extension\",\"name\":\"مانجو دارك\",\"summary\":\"وضع ليلي لكل المواقع\",\"version\":\"0.9\",\"url\":\"https://x.y/c\"}]}";
        for (boolean dk : new boolean[]{true, false}) {
            MainActivity a = open(dk, 1f);
            a.store.setFlag("store_suggest", true);
            StoreIndex.current = StoreIndex.parse(j);
            a.urlBox.requestFocus(); a.showStoreSuggestions("مانجو");
            save(shot(a.root, W, H), "typing-" + (dk ? "dark" : "light"));
        }
        MainActivity a = open(true, 1f); StoreIndex.current = StoreIndex.parse(j); a.urlBox.requestFocus(); a.showStoreSuggestions("apk زززز");
        save(shot(a.root, W, H), "typing-empty");
        StoreIndex.current = null;
    }

    @Test public void renderDirs() throws Exception {
        if (System.getProperty("render") == null) return;
        Ds.noAnim = true; Ds.variant = 2;
        String j = "{\"results\":[{\"slug\":\"a\",\"name\":\"صانع الأوائل\",\"summary\":\"شرح بالفيديو وتدريبات للصف الثالث\",\"url\":\"https://x.y/a\"},{\"slug\":\"b\",\"name\":\"مانجو PDF\",\"summary\":\"قارئ PDF سريع\",\"url\":\"https://x.y/b\"},{\"slug\":\"c\",\"name\":\"إيبك عربي\",\"summary\":\"تعلم اللغة\",\"url\":\"https://x.y/c\"},{\"slug\":\"d\",\"name\":\"Klencod Web\",\"summary\":\"أدوات المطورين\",\"url\":\"https://x.y/d\"}]}";
        for (int st = 1; st <= 3; st++) {
            Ds.homeStyle = st;
            MainActivity a = open(true, 1f);
            StoreIndex.current = StoreIndex.parse(j);
            a.rebuildUi();
            save(shot(a.root, W, H), "dir-" + st);
        }
        Ds.homeStyle = 0; StoreIndex.current = null;
    }

    @Test public void renderPal() throws Exception {
        if (System.getProperty("render") == null) return;
        Ds.noAnim = true; Ds.variant = 2;
        String j = "{\"results\":[{\"slug\":\"a\",\"name\":\"صانع الأوائل\",\"url\":\"https://x.y/a\"},{\"slug\":\"b\",\"name\":\"مانجو PDF\",\"url\":\"https://x.y/b\"},{\"slug\":\"c\",\"name\":\"إيبك عربي\",\"url\":\"https://x.y/c\"},{\"slug\":\"d\",\"name\":\"Klencod Web\",\"url\":\"https://x.y/d\"}]}";
        for (int pl = 1; pl <= 3; pl++) for (boolean dk : new boolean[]{true, false}) {
            Ds.pal = pl;
            MainActivity a = open(dk, 1f);
            StoreIndex.current = StoreIndex.parse(j);
            a.rebuildUi();
            save(shot(a.root, W, H), "pal" + pl + (dk ? "-dark" : "-light"));
            if (pl == 1 || true) { a.showMenu(); }
        }
        Ds.pal = 0; StoreIndex.current = null;
    }

    @Test public void renderLogos() throws Exception {
        if (System.getProperty("render") == null) return;
        MainActivity a = open(true, 1f);
        android.widget.LinearLayout all = new android.widget.LinearLayout(a); all.setOrientation(android.widget.LinearLayout.VERTICAL);
        for (int bgi = 0; bgi < 2; bgi++) {
            android.widget.LinearLayout row = new android.widget.LinearLayout(a); row.setBackgroundColor(bgi == 0 ? 0xFF0B0B0D : 0xFFF5F4F1); row.setPadding(20, 20, 20, 20);
            for (int p = 1; p <= 3; p++) for (int k = 0; k < 2; k++) {
                android.widget.ImageView iv = new android.widget.ImageView(a); iv.setImageResource(k == 0 ? Ds.LOGO[p] : Ds.LOGO_MONO[p]);
                row.addView(iv, new android.widget.LinearLayout.LayoutParams(170, 170));
            }
            all.addView(row, new android.widget.LinearLayout.LayoutParams(1080, 210));
        }
        save(shot(all, 1080, 420), "logos-pal");
    }

    @Test public void renderMarks() throws Exception {
        if (System.getProperty("render") == null) return;
        Ds.noAnim = true; Ds.variant = 2;
        String j = "{\"results\":[{\"slug\":\"a\",\"name\":\"صانع الأوائل\",\"url\":\"https://x.y/a\"},{\"slug\":\"b\",\"name\":\"مانجو PDF\",\"url\":\"https://x.y/b\"},{\"slug\":\"c\",\"name\":\"إيبك عربي\",\"url\":\"https://x.y/c\"},{\"slug\":\"d\",\"name\":\"Klencod Web\",\"url\":\"https://x.y/d\"}]}";
        for (int k = 1; k <= 3; k++) for (boolean dk : new boolean[]{true, false}) {
            Ds.mark = k; Ds.pal = k;
            MainActivity a = open(dk, 1f);
            StoreIndex.current = StoreIndex.parse(j);
            a.rebuildUi();
            save(shot(a.root, W, H), "mark" + k + (dk ? "-dark" : "-light"));
        }
        // logo grid: 3 marks x 3 palettes, dark and light
        MainActivity a = open(true, 1f);
        android.widget.LinearLayout all = new android.widget.LinearLayout(a); all.setOrientation(android.widget.LinearLayout.VERTICAL);
        for (int bgi = 0; bgi < 2; bgi++) {
            android.widget.LinearLayout row = new android.widget.LinearLayout(a); row.setBackgroundColor(bgi == 0 ? 0xFF0B0B0D : 0xFFF5F4F1); row.setPadding(20, 20, 20, 20);
            Ds.dark = bgi == 0;
            for (int mk = 1; mk <= 3; mk++) for (int p = 1; p <= 3; p++) {
                Ds.pal = p; android.widget.ImageView iv = new android.widget.ImageView(a); Ds.mark = mk; Ds.setLogo(iv);
                row.addView(iv, new android.widget.LinearLayout.LayoutParams(110, 110));
            }
            all.addView(row, new android.widget.LinearLayout.LayoutParams(1080, 150));
        }
        save(shot(all, 1080, 300), "marks-grid");
        Ds.mark = 0; Ds.pal = 0; StoreIndex.current = null;
    }

    @Test public void renderBlue() throws Exception {
        if (System.getProperty("render") == null) return;
        Ds.noAnim = true; Ds.pal = 3; Ds.mark = 4;
        screens(2, true, 1f, "blue-dark", true);
        screens(2, false, 1f, "blue-light", true);
        for (boolean dk : new boolean[]{true, false}) {
            MainActivity w = open(dk, 1f);
            w.store.sp.edit().putString("wall", "sunset").commit();
            w.rebuildUi();
            save(shot(w.root, W, H), "wall-" + (dk ? "dark" : "light"));
            w.store.sp.edit().putString("wall", "").commit();
        }
        Ds.mark = 0;
    }

    @Test public void renderWolfSheet() throws Exception {
        if (System.getProperty("render") == null) return;
        Ds.noAnim = true; Ds.variant = 2; Ds.pal = 3; Ds.mark = 4;
        MainActivity a = open(true, 1f);
        int[] sizes = {24, 32, 40, 56, 80, 120};
        android.widget.LinearLayout all = new android.widget.LinearLayout(a); all.setOrientation(android.widget.LinearLayout.VERTICAL);
        for (int bgi = 0; bgi < 2; bgi++) {
            Ds.dark = bgi == 0;
            android.widget.LinearLayout row = new android.widget.LinearLayout(a); row.setGravity(Gravity.CENTER_VERTICAL); row.setBackgroundColor(Ds.bg()); row.setPadding(30, 24, 30, 24);
            for (int sz : sizes) { ImageView iv = new ImageView(a); iv.setImageResource(R.drawable.ic_wolf); iv.setColorFilter(Ds.primary(), android.graphics.PorterDuff.Mode.SRC_IN); row.addView(iv, new android.widget.LinearLayout.LayoutParams(Ds.dp(a, sz), Ds.dp(a, sz))); }
            all.addView(row, new android.widget.LinearLayout.LayoutParams(1080, 200));
        }
        save(shot(all, 1080, 400), "wolf-sizes");
        // launcher icon: adaptive bg + fg, square and circle
        MainActivity b = open(true, 1f);
        android.widget.LinearLayout row = new android.widget.LinearLayout(b); row.setGravity(Gravity.CENTER); row.setBackgroundColor(0xFF9AA3AE); row.setPadding(40, 40, 40, 40);
        for (int i = 0; i < 2; i++) {
            android.graphics.drawable.LayerDrawable ld = new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{b.getDrawable(R.drawable.ic_launcher_bg), b.getDrawable(R.drawable.ic_launcher_fg)});
            ImageView iv = new ImageView(b); iv.setImageDrawable(ld);
            if (i == 1) { iv.setClipToOutline(true); iv.setOutlineProvider(new android.view.ViewOutlineProvider() { public void getOutline(View v, android.graphics.Outline o) { o.setOval(0, 0, v.getWidth(), v.getHeight()); } }); }
            row.addView(iv, new android.widget.LinearLayout.LayoutParams(216, 216));
        }
        save(shot(row, 1080, 296), "launcher");
        Ds.dark = true;
    }

    @Test public void renderIcons() throws Exception {
        if (System.getProperty("render") == null) return;
        Ds.noAnim = true; Ds.variant = 2; Ds.pal = 3; Ds.mark = 4;

        // splash, both modes
        for (boolean dk : new boolean[]{true, false}) {
            MainActivity a = open(dk, 1f);
            FrameLayout f = new FrameLayout(a);
            f.setBackground(dk ? a.getDrawable(R.drawable.splash_night) : a.getDrawable(R.drawable.splash));
            save(shot(f, W, H), "splash-" + (dk ? "dark" : "light"));
        }

        // icon sheet: mark, incognito variants, notification, store placeholder
        MainActivity a = open(true, 1f);
        android.widget.LinearLayout all = new android.widget.LinearLayout(a); all.setOrientation(android.widget.LinearLayout.VERTICAL);
        for (int bgi = 0; bgi < 2; bgi++) {
            Ds.dark = bgi == 0;
            android.widget.LinearLayout row = new android.widget.LinearLayout(a); row.setGravity(Gravity.CENTER_VERTICAL); row.setBackgroundColor(Ds.bg()); row.setPadding(24, 20, 24, 20);
            int[] ids = {R.drawable.ic_wolf, R.drawable.ic_wolf_incognito};
            for (int id : ids) for (int sz : new int[]{36, 68}) {
                ImageView iv = new ImageView(a); iv.setImageResource(id); iv.setColorFilter(Ds.primary(), android.graphics.PorterDuff.Mode.SRC_IN);
                row.addView(iv, new android.widget.LinearLayout.LayoutParams(Ds.dp(a, sz), Ds.dp(a, sz)));
            }
            // notification icon at 24dp and blown up
            ImageView n = new ImageView(a); n.setImageResource(R.drawable.ic_wolf_notify); n.setColorFilter(0xFFFFFFFF, android.graphics.PorterDuff.Mode.SRC_IN);
            android.widget.LinearLayout nb = new android.widget.LinearLayout(a); nb.setBackgroundColor(0xFF000000); nb.setPadding(Ds.dp(a, 8), Ds.dp(a, 8), Ds.dp(a, 8), Ds.dp(a, 8));
            nb.addView(n, new android.widget.LinearLayout.LayoutParams(Ds.dp(a, 24), Ds.dp(a, 24)));
            row.addView(nb);
            // store placeholder tile
            ImageView ph = new ImageView(a); a.placeholder(ph, 14);
            row.addView(ph, new android.widget.LinearLayout.LayoutParams(Ds.dp(a, 64), Ds.dp(a, 64)));
            // launcher
            android.graphics.drawable.LayerDrawable ld = new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{a.getDrawable(R.drawable.ic_launcher_bg), a.getDrawable(R.drawable.ic_launcher_fg)});
            ImageView lv = new ImageView(a); lv.setImageDrawable(ld);
            row.addView(lv, new android.widget.LinearLayout.LayoutParams(Ds.dp(a, 64), Ds.dp(a, 64)));
            all.addView(row, new android.widget.LinearLayout.LayoutParams(1080, 180));
        }
        save(shot(all, 1080, 360), "icons");
        Ds.dark = true;

        // about dialog content
        for (boolean dk : new boolean[]{true, false}) {
            MainActivity b = open(dk, 1f);
            FrameLayout f = new FrameLayout(b); f.setBackgroundColor(Ds.bg()); f.setPadding(24, 24, 24, 24);
            f.addView(b.aboutView(), new FrameLayout.LayoutParams(-1, -2));
            save(shot(f, W, 1900), "about-" + (dk ? "dark" : "light"));
        }

        // shields panel: working, and switched off for the site
        for (boolean dk : new boolean[]{true, false}) {
            MainActivity b = open(dk, 1f);
            Lists.reset(b); // another test may have left a downloaded pack behind; render the shipped state
            MainActivity.Tab t = b.newTab("https://news.example/story", false);
            t.url = "https://news.example/story"; b.cur = t; b.resetPageCount(t);
            for (int i = 0; i < 12; i++) b.noteBlocked(t);
            b.showShields();
            save(shot(b.overlay, W, 1750), "shields-" + (dk ? "dark" : "light"));
        }
        for (boolean dk : new boolean[]{true, false}) {
            MainActivity b = open(dk, 1f);
            Lists.reset(b);
            MainActivity.Tab t = b.newTab("https://broken.example/page", false);
            t.url = "https://broken.example/page"; b.cur = t;
            b.shieldsOff.add("broken.example");
            b.showShields();
            save(shot(b.overlay, W, 1750), "shields-off-" + (dk ? "dark" : "light"));
        }

        // video downloader screen
        for (boolean dk : new boolean[]{true, false}) {
            RuntimeEnvironment.getApplication().getSharedPreferences("mb", 0).edit().putInt("theme", dk ? 2 : 1).commit();
            DownloaderActivity d = Robolectric.buildActivity(DownloaderActivity.class).setup().get();
            save(shot(d.getWindow().getDecorView(), W, H), "downloader-" + (dk ? "dark" : "light"));
        }

        // downloader: YouTube bot-check help and the stale-link state
        for (boolean dk : new boolean[]{true, false}) {
            RuntimeEnvironment.getApplication().getSharedPreferences("mb", 0).edit().putInt("theme", dk ? 2 : 1).commit();
            DownloaderActivity d = Robolectric.buildActivity(DownloaderActivity.class).setup().get();
            d.setStatus(DownloaderActivity.BLOCKED_HELP);
            d.link.setText("https://www.youtube.com/watch?v=aqz-KE-bpKQ");
            save(shot(d.getWindow().getDecorView(), W, 1500), "dl-blocked-" + (dk ? "dark" : "light"));
            DownloaderActivity e = Robolectric.buildActivity(DownloaderActivity.class).setup().get();
            e.link.setText("https://www.youtube.com/watch?v=aqz-KE-bpKQ");
            e.analyzedUrl = "https://www.youtube.com/watch?v=other";
            e.resetAnalysis();
            save(shot(e.getWindow().getDecorView(), W, 1000), "dl-stale-" + (dk ? "dark" : "light"));
        }
    }

    @Test public void renderAll() throws Exception {
        if (System.getProperty("render") == null) return;
        screens(1, true, 1f, "v1-dark", true);
        screens(1, false, 1f, "v1-light", true);
        screens(2, true, 1f, "v2-dark", true);
        screens(2, false, 1f, "v2-light", true);
        screens(1, true, 2f, "v1-dark-200", true);
        screens(2, true, 2f, "v2-dark-200", false);
        screens(1, false, 2f, "v1-light-200", false);
        Ds.variant = 1;
    }

    @Test public void renderExtensions() throws Exception {
        if (System.getProperty("render") == null) return;
        for (int v = 1; v <= 2; v++) {
            Ds.variant = v; Ds.noAnim = true;
            MainActivity a = open(true, 1f);
            a.store.setFlag("ext_dev", true);
            a.installExt(new java.io.ByteArrayInputStream(ExtTest.cgx("{\"id\":\"com.comango.shorts\",\"name\":\"Shorts Hider\",\"name_ar\":\"مخفي الشورتس\",\"version\":\"1.2.0\",\"author\":\"Comango\",\"description\":\"يخفي الشورتس والريلز\",\"matches\":[\"*://*.youtube.com/*\"],\"js\":[\"scripts/a.js\"],\"settings\":[{\"key\":\"hide\",\"type\":\"toggle\",\"label\":\"إخفاء الشورتس\",\"default\":true}]}", "scripts/a.js", "1")));
            a.installExt(new java.io.ByteArrayInputStream(ExtTest.cgx("{\"id\":\"com.comango.dark\",\"name\":\"Page Night\",\"name_ar\":\"ليل الصفحات\",\"version\":\"0.9.0\",\"author\":\"dev\",\"matches\":[\"<all_urls>\"],\"css\":[\"styles/a.css\"]}", "styles/a.css", "a{}")));
            for (Ext.Info i : a.ext.items.values()) a.ext.setEnabled(i, i.id.endsWith("shorts"));
            a.showExtensions();
            save(shot(a.overlay, W, H), "ext-v" + v);
            a.showExtension(a.ext.items.get("com.comango.dark"));
            save(shot(a.overlay, W, H), "extdetail-v" + v);
        }
        Ds.variant = 1;
    }

    @Test public void renderWalls() throws Exception {
        if (System.getProperty("render") == null) return;
        Ds.variant = 2; Ds.noAnim = true;
        String[] k = {"sunset", "night", "bokeh"};
        for (String w : k) {
            RuntimeEnvironment.getApplication().getSharedPreferences("mb", 0).edit().putString("wall", w).putInt("accent", 0).commit();
            MainActivity.wallKey = null;
            MainActivity a = open(true, 1f);
            save(shot(a.root, W, H), "wall-" + w);
        }
        RuntimeEnvironment.getApplication().getSharedPreferences("mb", 0).edit().putString("wall", "sunset").putInt("accent", 1).commit();
        MainActivity.wallKey = null;
        save(shot(open(false, 1f).root, W, H), "wall-sunset-light-berry");
        RuntimeEnvironment.getApplication().getSharedPreferences("mb", 0).edit().putString("wall", "").putInt("accent", 2).commit();
        MainActivity m = open(true, 1f);
        save(shot(m.root, W, H), "accent-lagoon");
        RuntimeEnvironment.getApplication().getSharedPreferences("mb", 0).edit().putInt("accent", 0).commit();
    }


    /** Specimen: bundled IBM Plex Sans Arabic vs the system font, to prove which one the app actually renders. */
    @Test public void renderFont() throws Exception {
        if (System.getProperty("render") == null) return;
        Ds.noAnim = true; Ds.pal = 3; Ds.mark = 4; Ds.dark = true;
        MainActivity a = open(true, 1f);
        System.out.println("FONTCHECK reg=" + Ds.reg + " def=" + android.graphics.Typeface.DEFAULT + " same=" + (Ds.reg == android.graphics.Typeface.DEFAULT));
        String[] lines = {
            "كومانجو — متصفح عربي بسيط",
            "التبويبات، الإعدادات، التحميل، المفضلة، السجل",
            "جحخدذرزسشصضطظعغفقكلمنهوي",
            "طلبات محظورة 0 • تبويبات 4 • 0123456789",
            "Comango 0.4.0  https://example.com/ar",
        };
        LinearLayout sheet = new LinearLayout(a); sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setBackgroundColor(0xFFFFFFFF); sheet.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        sheet.setPadding(40, 36, 40, 36);
        String[] names = {"IBM Plex Sans Arabic (مضمّن)", "خط النظام (Roboto)"};
        android.graphics.Typeface[] tfs = {Ds.reg, android.graphics.Typeface.DEFAULT};
        for (int c = 0; c < 2; c++) {
            TextView head = new TextView(a); head.setText(names[c]); head.setTextSize(13); head.setTextColor(0xFF5A6878);
            head.setTypeface(android.graphics.Typeface.MONOSPACE); head.setPadding(0, c == 0 ? 0 : 36, 0, 12);
            sheet.addView(head);
            for (String s : lines) {
                TextView t = new TextView(a); t.setText(s); t.setTextColor(0xFF111A24);
                t.setTextSize(c == 0 ? 18 : 18); t.setTypeface(tfs[c]); t.setIncludeFontPadding(true);
                t.setPadding(0, 6, 0, 6); sheet.addView(t);
            }
            int[] sizes = {12, 13, 14, 16, 20, 24};
            StringBuilder sb = new StringBuilder();
            for (int sz : sizes) sb.append(sz).append("  ");
            TextView scale = new TextView(a); scale.setText("أحجام: " + sb.toString().trim()); scale.setTextColor(0xFF34597F);
            scale.setTypeface(tfs[c]); scale.setTextSize(15); scale.setPadding(0, 12, 0, 6); sheet.addView(scale);
            for (int sz : sizes) {
                TextView t = new TextView(a); t.setText(sz + "sp — إعدادات الخط والقياس"); t.setTextColor(0xFF111A24);
                t.setTypeface(tfs[c]); t.setTextSize(sz); t.setPadding(0, 3, 0, 3); sheet.addView(t);
            }
        }
        save(shot(sheet, W, 2300), "font-specimen");
        // prove the settings toggle switches to the system font
        android.content.SharedPreferences sp = RuntimeEnvironment.getApplication().getSharedPreferences("mb", 0);
        sp.edit().putBoolean("sysfont", true).commit();
        Ds.reg = null; Ds.bold = null;
        MainActivity b = open(true, 1f);
        System.out.println("FONTCHECK after-toggle reg=" + Ds.reg + " same=" + (Ds.reg == android.graphics.Typeface.DEFAULT));
        save(shot(b.root, W, H), "home-sysfont");
        sp.edit().putBoolean("sysfont", false).commit();
        Ds.reg = null; Ds.bold = null;
        // downloader: system font (what it looked like before) vs the app face
        for (int i = 0; i < 2; i++) {
            boolean sys = i == 0;
            RuntimeEnvironment.getApplication().getSharedPreferences("mb", 0).edit().putBoolean("sysfont", sys).commit();
            Ds.reg = null; Ds.bold = null;
            DownloaderActivity d = Robolectric.buildActivity(DownloaderActivity.class).setup().get();
            save(shot(d.getWindow().getDecorView(), W, H), "dl-font-" + (sys ? "sys" : "plex"));
            d.finish();
        }
        RuntimeEnvironment.getApplication().getSharedPreferences("mb", 0).edit().putBoolean("sysfont", false).commit();
        Ds.reg = null; Ds.bold = null;
    }


    /** Dialog chrome: app face, palette and rounded surface instead of the stock Material dialog. */
    @Test public void renderDialog() throws Exception {
        if (System.getProperty("render") == null) return;
        Ds.noAnim = true; Ds.pal = 3; Ds.mark = 4;
        for (boolean dk : new boolean[]{true, false}) {
            MainActivity a = open(dk, 1f);
            android.app.AlertDialog old = new android.app.AlertDialog.Builder(a, dk ? android.R.style.Theme_Material_Dialog_Alert : android.R.style.Theme_Material_Light_Dialog_Alert)
                .setTitle("إغلاق كل التبويبات؟")
                .setMessage("هيتقفل 4 تبويب. التبويبات المفتوحة كلها هتتقفل وهترجع للصفحة الرئيسية.")
                .setPositiveButton("إغلاق الكل", null)
                .setNegativeButton("إلغاء", null)
                .show();
            save(shotWrapOn(old.getWindow().getDecorView(), Ds.bg(), W, 1000), "dialog-old-" + (dk ? "dark" : "light"));
            old.dismiss();
            android.app.AlertDialog d = new Dlg(a)
                .setTitle("إغلاق كل التبويبات؟")
                .setMessage("هيتقفل 4 تبويب. التبويبات المفتوحة كلها هتتقفل وهترجع للصفحة الرئيسية.")
                .setPositiveButton("إغلاق الكل", null)
                .setNegativeButton("إلغاء", null)
                .show();
            save(shotWrapOn(d.getWindow().getDecorView(), Ds.bg(), W, 1000), "dialog-" + (dk ? "dark" : "light"));
            d.dismiss();
        }
        Ds.mark = 0;
    }


    static android.widget.ScrollView scrollIn(View v) {
        if (v instanceof android.widget.ScrollView) return (android.widget.ScrollView) v;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) { android.widget.ScrollView s = scrollIn(g.getChildAt(i)); if (s != null) return s; }
        }
        return null;
    }

    static Bitmap shotTall(View content, int w, int maxH, int bg) {
        content.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(maxH, View.MeasureSpec.AT_MOST));
        int h = Math.min(maxH, Math.max(1, content.getMeasuredHeight()));
        content.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b); cv.drawColor(bg); content.draw(cv);
        return b;
    }

    /** The signed YouTube rules row in settings, and a store suggestion row for an extension. */
    @Test public void renderRules() throws Exception {
        if (System.getProperty("render") == null) return;
        Ds.noAnim = true; Ds.pal = 3; Ds.mark = 4;
        StoreIndex ix = StoreIndex.parse("["
            + "{\"slug\":\"ytplus\",\"name\":\"يوتيوب بلس\",\"type\":\"extension\",\"version\":\"1.2.0\",\"url\":\"https://apk3rade.mangoad.online/app.php?slug=ytplus\",\"cgx\":\"https://apk3rade.mangoad.online/dl/com.comango.ytplus.cgx\"},"
            + "{\"slug\":\"reader\",\"name\":\"وضع القراءة\",\"type\":\"extension\",\"version\":\"1.0.0\",\"url\":\"https://apk3rade.mangoad.online/app.php?slug=reader\",\"cgx\":\"https://apk3rade.mangoad.online/dl/com.comango.reader.cgx\"},"
            + "{\"slug\":\"millowner\",\"name\":\"مليونير الصعيد\",\"type\":\"app\",\"version\":\"3.1\",\"url\":\"https://apk3rade.mangoad.online/app.php?slug=millowner\"}]");
        StoreIndex.current = ix;
        for (boolean dk : new boolean[]{true, false}) {
            MainActivity a = open(dk, 1f);
            a.showSettings();
            android.widget.ScrollView sv = scrollIn(a.overlay);
            if (sv != null && sv.getChildCount() > 0) save(shotTall(sv.getChildAt(0), W, 9000, Ds.bg()), "rules-settings-" + (dk ? "dark" : "light"));
            a.closeOverlay();
            a.showStoreSuggestions("يوتيوب");
            if (a.sugBox != null) save(shotTall(a.sugBox, W, 600, 0xFF000000), "rules-store-" + (dk ? "dark" : "light"));
        }
        StoreIndex.current = null;
        Ds.mark = 0;
    }


    /** The mobile-data warning before a video download. */
    @Test public void renderMobileData() throws Exception {
        if (System.getProperty("render") == null) return;
        Ds.noAnim = true; Ds.pal = 3; Ds.mark = 4;
        for (boolean dk : new boolean[]{true, false}) {
            RuntimeEnvironment.getApplication().getSharedPreferences("mb", 0).edit().putInt("theme", dk ? 2 : 1).putBoolean("wifionly", true).commit();
            DownloaderActivity d = Robolectric.buildActivity(DownloaderActivity.class).setup().get();
            d.choiceLabel = "720p • 48.2 MB";
            d.askMobileData("https://www.youtube.com/watch?v=aqz-KE-bpKQ");
            android.app.AlertDialog ad = org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
            if (ad != null) save(shotWrapOn(ad.getWindow().getDecorView(), Ds.bg(), W, 900), "dl-mobile-" + (dk ? "dark" : "light"));
            if (ad != null) ad.dismiss();
            d.finish();
        }
        RuntimeEnvironment.getApplication().getSharedPreferences("mb", 0).edit().putBoolean("wifionly", false).commit();
        Ds.mark = 0;
    }

    /** The find bar with its match counter. */
    @Test public void renderFindBar() throws Exception {
        if (System.getProperty("render") == null) return;
        Ds.noAnim = true; Ds.pal = 3; Ds.mark = 4;
        for (boolean dk : new boolean[]{true, false}) {
            MainActivity a = open(dk, 1f);
            a.findBar.setVisibility(View.VISIBLE);
            a.findBox.setText("مانجو");
            a.setFindCount(17, 2);
            save(shot(a.root, W, H), "findbar-" + (dk ? "dark" : "light"));
            a.setFindCount(0, -1);
            save(shot(a.root, W, H), "findbar-none-" + (dk ? "dark" : "light"));
            a.closeOverlay();
        }
        Ds.mark = 0;
    }

    /** Long-press sheet on a link, dark and light. */
    @Test public void renderLinkMenu() throws Exception {
        if (System.getProperty("render") == null) return;
        Ds.noAnim = true; Ds.pal = 3; Ds.mark = 4;
        for (boolean dk : new boolean[]{true, false}) {
            MainActivity a = open(dk, 1f);
            a.linkMenu("https://apk3rade.mangoad.online/app.php?slug=ytplus");
            save(shot(a.overlay, W, H), "link-menu-" + (dk ? "dark" : "light"));
            a.closeOverlay();
            a.imageMenu("https://apk3rade.mangoad.online/img/ytplus-512.png");
            save(shot(a.overlay, W, H), "image-menu-" + (dk ? "dark" : "light"));
            a.closeOverlay();
        }
        Ds.mark = 0;
    }

    /** Extensions list: each row shows the package's own icon.png when it shipped one, wolf mark otherwise. */
    @Test public void renderExtIcons() throws Exception {
        if (System.getProperty("render") == null) return;
        Ds.noAnim = true; Ds.pal = 3; Ds.mark = 4;
        for (boolean dk : new boolean[]{true, false}) {
            MainActivity a = open(dk, 1f);
            a.store.setFlag("ext_dev", true);
            a.installExt(new java.io.ByteArrayInputStream(ExtTest.cgx("{\"id\":\"com.comango.ytplus\",\"name\":\"YouTube Plus\",\"name_ar\":\"يوتيوب بلس\",\"version\":\"1.2.0\",\"matches\":[\"*://*.youtube.com/*\"],\"js\":[\"scripts/a.js\"]}", "scripts/a.js", "1")));
            a.installExt(new java.io.ByteArrayInputStream(ExtTest.cgx("{\"id\":\"com.comango.reader\",\"name\":\"Reader\",\"name_ar\":\"وضع القراءة\",\"version\":\"1.0.0\",\"matches\":[\"*://*/*\"],\"css\":[\"styles/a.css\"]}", "styles/a.css", "a{}")));
            a.installExt(new java.io.ByteArrayInputStream(ExtTest.cgx("{\"id\":\"com.comango.dark\",\"name\":\"Page Night\",\"name_ar\":\"ليل الصفحات\",\"version\":\"0.9.0\",\"matches\":[\"*://*/*\"],\"css\":[\"styles/b.css\"]}", "styles/b.css", "b{}")));
            putIcon(a, "com.comango.ytplus", "/downloads/icons/ytplus-512.png");
            putIcon(a, "com.comango.reader", "/downloads/icons/reader-512.png");
            a.showExtensions();
            save(shot(a.overlay, W, H), "ext-icons-" + (dk ? "dark" : "light"));
            a.showExtension(a.ext.items.get("com.comango.ytplus"));
            save(shot(a.overlay, W, H), "ext-detail-icon-" + (dk ? "dark" : "light"));
            a.closeOverlay();
        }
        Ds.mark = 0;
    }

    static void putIcon(MainActivity a, String id, String png) throws Exception {
        java.io.File src = new java.io.File(png);
        java.io.File d = new java.io.File(a.ext.dir, id); d.mkdirs();
        if (src.exists()) java.nio.file.Files.copy(src.toPath(), new java.io.File(d, "icon.png").toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    /** Wide store card per extension: flat navy, wolf watermark, the extension icon and its Arabic name. */
    @Test public void renderStoreCards() throws Exception {
        if (System.getProperty("render") == null) return;
        Ds.noAnim = true; Ds.pal = 3; Ds.mark = 4;
        MainActivity a = open(true, 1f);
        card(a, "/downloads/icons/reader-512.png", "وضع القراءة", "المقال في صفحة نظيفة، بخط مريح، وبدون إعلانات أو قوائم.", "card-reader");
        card(a, "/downloads/icons/ytplus-512.png", "يوتيوب بلس", "سرعة التشغيل، إخفاء الشورتس، وتنظيف واجهة يوتيوب على الموبايل.", "card-ytplus");
        card(a, "/downloads/icons/wolf-512.png", "كومانجو", "متصفح عربي خفيف، بلا إعلانات، بخط عربي مريح.", "card-browser");
        Ds.mark = 0;
    }

    void card(MainActivity a, String iconPath, String title, String line, String name) throws Exception {
        int Wc = 1200, Hc = 630;
        FrameLayout root = new FrameLayout(a);
        root.setBackgroundColor(0xFF0B1017);
        // flat wolf watermark, one tone above the background, kept clear of the icon
        ImageView wm = new ImageView(a);
        wm.setImageResource(R.drawable.ic_wolf);
        wm.setColorFilter(0xFF101822, android.graphics.PorterDuff.Mode.SRC_IN);
        FrameLayout.LayoutParams wlp = new FrameLayout.LayoutParams(430, 430);
        wlp.gravity = Gravity.BOTTOM | Gravity.LEFT; wlp.leftMargin = -60; wlp.bottomMargin = -50;
        root.addView(wm, wlp);
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        row.setPadding(84, 0, 84, 0);
        ImageView ic = new ImageView(a);
        try { ic.setImageBitmap(android.graphics.BitmapFactory.decodeFile(iconPath)); } catch (Throwable ignored) {}
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(192, 192); ilp.setMarginEnd(48);
        row.addView(ic, ilp);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL); col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        TextView t = Ds.text(a, title, 30, 0xFFE6ECF4, true);
        col.addView(t);
        TextView l = Ds.text(a, line, 16, 0xFF8A96A6, false);
        l.setPadding(0, 18, 0, 0); l.setMaxWidth(620);
        col.addView(l);
        TextView brand = Ds.text(a, "إضافة لمتصفح كومانجو", 14, 0xFF8AA6C8, true);
        brand.setPadding(28, 12, 28, 12);
        brand.setBackground(Ds.round(0xFF16202C, 16, a));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-2, -2); blp.topMargin = 36;
        col.addView(brand, blp);
        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(row, new FrameLayout.LayoutParams(-1, -1));
        save(shot(root, Wc, Hc), name);
    }


    /** The downloads screen: ours only, with a state per row that says what actually happened. */
    @Test public void downloadsScreen() throws Exception {
        Ds.variant = 2; Ds.noAnim = true; Ds.menuGrid = true; Ds.heroCard = true;
        MainActivity a = open(false, 1f);
        java.util.List<Dls.Rec> recs = new java.util.ArrayList<>();
        recs.add(new Dls.Rec(11, "المانجو - ويكيبيديا.pdf", "https://ar.wikipedia.org/x.pdf"));
        recs.add(new Dls.Rec(12, "مقطع يوتيوب [abc].mp4", "https://youtu.be/abc"));
        recs.add(new Dls.Rec(13, "مانجو-2024.zip", "https://example.com/mango.zip"));
        recs.add(new Dls.Rec(14, "تقرير الشهر.pdf", "https://example.com/r.pdf"));
        a.store.sp.edit().putString("dlused", Dls.join(recs, 40)).commit();
        a.showDownloads();
        save(shot(a.overlay, W, 900), "downloads-sheet");
        java.util.Map<Long, String[]> st = new java.util.HashMap<>();
        st.put(11L, new String[]{"تم التحميل • 2.4 MB", String.valueOf(android.app.DownloadManager.STATUS_SUCCESSFUL)});
        st.put(12L, new String[]{"بينزل 42% • 18 MB", String.valueOf(android.app.DownloadManager.STATUS_RUNNING)});
        st.put(13L, new String[]{"فشل: خطأ من السيرفر (503)", String.valueOf(android.app.DownloadManager.STATUS_FAILED)});
        st.put(14L, new String[]{"مستني واي فاي", String.valueOf(android.app.DownloadManager.STATUS_PAUSED)});
        save(shotWrapOn(a.downloadsList(recs, st), Ds.bg(), W, 800), "downloads-states");
    }


    /** The tab switcher: a picture per tab, and the one thing a title cannot say - that a tab is incognito. */
    @Test public void tabSwitcher() throws Exception {
        Ds.variant = 2; Ds.noAnim = true; Ds.menuGrid = true; Ds.heroCard = true;
        MainActivity a = open(false, 1f);
        MainActivity.Tab wiki = a.newTab("https://ar.wikipedia.org/wiki/مانجو", false);
        wiki.title = "مانجو - ويكيبيديا";
        MainActivity.Tab yt = a.newTab("https://m.youtube.com/watch?v=abc", false);
        yt.title = "مقطع يوتيوب طويل الاسم شوية";
        MainActivity.Tab inc = a.newTab("https://example.com/private", true);
        inc.title = "صفحة خاصة";
        a.showTabs();
        android.graphics.Bitmap bmp = shot(a.overlay, W, 1400);
        // a tab title that is laid out but never drawn is the bug this render caught: count its ink
        int ink = 0;
        for (int y = 190; y < 300; y++) for (int x = 45; x < 540; x++) {
            int c = bmp.getPixel(x, y);
            if (((c >> 16) & 0xff) + ((c >> 8) & 0xff) + (c & 0xff) < 300) ink++;
        }
        assertTrue("the tab title is drawn, not just measured: ink=" + ink, ink > 1000);
        save(bmp, "tabs-switcher");
    }

    /** The menu entry that adds a site to the home screen, and the one line that explains what it does. */
    @Test public void shortcutRenders() throws Exception {
        if (System.getProperty("render") == null) return;
        Ds.noAnim = true; Ds.variant = 2; Ds.pal = 3; Ds.mark = 4;
        for (boolean dk : new boolean[]{true, false}) {
            MainActivity c = open(dk, 1f);
            FrameLayout f = new FrameLayout(c); f.setBackgroundColor(dk ? 0xFF101014 : 0xFFEDF1F6);
            f.addView(c.menuView(() -> {}), new FrameLayout.LayoutParams(1020, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
            ((FrameLayout.LayoutParams) f.getChildAt(0).getLayoutParams()).setMargins(0, 0, 0, 40);
            save(shot(f, W, 1500), "menu-shortcut-" + (dk ? "dark" : "light"));
        }
        for (boolean dk : new boolean[]{true, false}) {
            MainActivity a = open(dk, 1f);
            android.app.AlertDialog d = new Dlg(a)
                .setTitle(MainActivity.SHORTCUT_HINT_TITLE)
                .setMessage(MainActivity.SHORTCUT_HINT_BODY)
                .setPositiveButton("تمام", null)
                .show();
            save(shotWrapOn(d.getWindow().getDecorView(), Ds.bg(), W, 900), "shortcut-hint-" + (dk ? "dark" : "light"));
            d.dismiss();
        }
    }

    /** The tools panel, and the strip that tells you a page is showing a translation. */
    @Test public void toolsRenders() throws Exception {
        if (System.getProperty("render") == null) return;
        Ds.noAnim = true; Ds.variant = 2; Ds.pal = 3; Ds.mark = 4;
        for (boolean dk : new boolean[]{true, false}) {
            MainActivity a = open(dk, 1f);
            MainActivity.Tab t = a.newTab("https://news.example/story", false);
            t.url = "https://news.example/story"; t.title = "خبر اليوم"; t.blockedPage = 14;
            a.cur = t;
            a.showTools();
            save(shot(a.overlay, W, 2160), "tools-" + (dk ? "dark" : "light"));
        }
        for (boolean dk : new boolean[]{true, false}) {
            MainActivity a = open(dk, 1f);
            MainActivity.Tab t = a.newTab("https://news.example/story", false);
            t.originalUrl = "https://news.example/story";
            t.url = MainActivity.translateUrl(t.originalUrl, "ar");
            t.title = "خبر اليوم";
            a.cur = t;
            a.urlBox.clearFocus();
            a.showUrl(t);
            save(shot(a.root, W, H), "translated-bar-" + (dk ? "dark" : "light"));
        }
    }

    /** The three new things: the month panel, the app window with no chrome, and the switch mid-travel. */
    @Test public void newBitsRenders() throws Exception {
        if (System.getProperty("render") == null) return;
        Ds.noAnim = true; Ds.variant = 2; Ds.pal = 3; Ds.mark = 4;
        MainActivity a = open(true, 1f);
        a.monthCount = 12840;
        save(shot(a.buildNtp(false), W, 2600), "ntp-month-dark");
        View mp = a.monthlyPanel(Ds.text(), Ds.muted(), Ds.surface());
        save(shotWrapOn(mp, Ds.bg(), W, 900), "month-panel-dark");
        MainActivity b = open(false, 1f);
        b.monthCount = 12840;
        View mp2 = b.monthlyPanel(Ds.text(), Ds.muted(), Ds.surface());
        save(shotWrapOn(mp2, Ds.bg(), W, 900), "month-panel-light");

        android.content.Intent i = new android.content.Intent(RuntimeEnvironment.getApplication(), SiteAppActivity.class)
            .setAction(android.content.Intent.ACTION_VIEW)
            .putExtra(SiteAppActivity.EXTRA_URL, "https://m.youtube.com/watch?v=abc")
            .putExtra(SiteAppActivity.EXTRA_TITLE, "يوتيوب");
        SiteAppActivity act = Robolectric.buildActivity(SiteAppActivity.class, i).setup().get();
        save(shot(act.getWindow().getDecorView(), W, H), "app-window");

        MainActivity c = open(true, 1f);
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        col.setBackgroundColor(Ds.bg());
        col.setPadding(48, 48, 48, 48);
        for (float p : new float[]{0f, 0.5f, 1f}) {
            LinearLayout r = (LinearLayout) c.row(R.drawable.ic_shield, p == 0f ? "مقفول" : p == 0.5f ? "في النص" : "شغال", "الحركة بين الحالتين", null);
            MainActivity.Tog t = new MainActivity.Tog(c, p > 0.5f);
            t.pos = p;
            r.addView(t);
            col.addView(r);
        }
        save(shot(col, W, 760), "switch-states");
    }
}
