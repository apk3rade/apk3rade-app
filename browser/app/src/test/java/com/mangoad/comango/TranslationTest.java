package com.mangoad.comango;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;

/** Translation through Google's own proxy, and the tools panel that fronts it. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class TranslationTest {

    static MainActivity open() {
        RuntimeEnvironment.getApplication().getSharedPreferences("mb", 0).edit().putInt("theme", 2).commit();
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    static List<View> all(View v) {
        List<View> out = new ArrayList<>();
        walk(v, out);
        return out;
    }

    static void walk(View v, List<View> out) {
        out.add(v);
        if (v instanceof ViewGroup) { ViewGroup g = (ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) walk(g.getChildAt(i), out); }
    }

    static String texts(View v) {
        StringBuilder b = new StringBuilder();
        for (View x : all(v)) if (x instanceof TextView && ((TextView) x).getText() != null) b.append(((TextView) x).getText()).append('\n');
        return b.toString();
    }

    @Test public void theProxyAddressIsBuiltTheWayGoogleExpects() {
        String t = MainActivity.translateUrl("https://en.wikipedia.org/wiki/Brave_(web_browser)", "ar");
        assertEquals("https://en-wikipedia-org.translate.goog/wiki/Brave_(web_browser)"
            + "?_x_tr_sl=auto&_x_tr_tl=ar&_x_tr_hl=ar", t);
        assertEquals("https://my--site-example-com.translate.goog/a?_x_tr_sl=auto&_x_tr_tl=ar&_x_tr_hl=ar",
            MainActivity.translateUrl("https://my-site.example.com/a", "ar"));
        String q = MainActivity.translateUrl("https://example.com/search?q=hello+world&page=2", "ar");
        assertTrue("the page's own query rides along: " + q, q.endsWith("&q=hello+world&page=2"));
        assertNull(MainActivity.translateUrl("not a url", "ar"));
        assertNull(MainActivity.translateUrl(null, "ar"));
    }

    @Test public void aTranslatedTabStillKnowsItsRealSite() {
        MainActivity a = open();
        MainActivity.Tab t = a.newTab("https://news.example/story", false);
        t.url = "https://news.example/story";
        assertEquals("news.example", a.pageHost(t));
        String tr = MainActivity.translateUrl(t.url, "ar");
        t.originalUrl = t.url;
        t.url = tr;
        assertTrue(MainActivity.isTranslated(t.url));
        assertEquals("the per-site switch keeps matching the real site, not the proxy", "news.example", a.pageHost(t));
        assertFalse(MainActivity.isTranslated("https://news.example/story"));
    }

    @Test public void autoTranslateIsRememberedPerSite() {
        MainActivity a = open();
        assertFalse(a.autoTranslate.contains("always.example"));
        a.setAutoTranslate("always.example", true);
        assertTrue(a.autoTranslate.contains("always.example"));
        MainActivity b = open();
        assertTrue("survives a restart", b.autoTranslate.contains("always.example"));
        b.setAutoTranslate("always.example", false);
        assertFalse(b.autoTranslate.contains("always.example"));
    }

    @Test public void theToolsPanelListsOnlyRealToolsAndSaysWhatItCannotDo() {
        MainActivity a = open();
        MainActivity.Tab t = a.newTab("https://news.example/story", false);
        t.url = "https://news.example/story";
        a.cur = t;
        a.showTools();
        String s = texts(a.overlay);
        assertTrue("blocking: " + s, s.contains("حظر الإعلانات والتتبع"));
        assertTrue("translation: " + s, s.contains("ترجمة الصفحة دي"));
        assertTrue("always-translate per site: " + s, s.contains("ترجمة الموقع للعربية دايماً"));
        assertTrue("save as PDF: " + s, s.contains("حفظ الصفحة PDF"));
        assertTrue("video download: " + s, s.contains("تحميل فيديو"));
        assertTrue("and it is honest about Chrome extensions: " + s, s.contains("إضافات متجر كروم مش بتشتغل هنا"));
    }

    @Test public void theAddressBarKeepsShowingTheRealAddress() {
        MainActivity a = open();
        MainActivity.Tab t = a.newTab("https://news.example/story", false);
        t.originalUrl = "https://news.example/story";
        t.url = MainActivity.translateUrl(t.originalUrl, "ar");
        a.urlBox.clearFocus();
        a.showUrl(t);
        assertEquals("news.example/story, not google's proxy host",
            "https://news.example/story", a.urlBox.getText().toString());
        a.trBar.setVisibility(android.view.View.GONE);
        a.showUrl(t);
        assertEquals(android.view.View.VISIBLE, a.trBar.getVisibility());
    }
}
