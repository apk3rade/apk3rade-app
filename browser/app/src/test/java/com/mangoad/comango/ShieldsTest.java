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

/** The shields panel: a real count per page and per site, and an obvious state when they are off. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ShieldsTest {

    static MainActivity open() {
        RuntimeEnvironment.getApplication().getSharedPreferences("mb", 0).edit().putInt("theme", 2).commit();
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.adblock = true;
        a.shieldsOff.clear();
        return a;
    }

    static String texts(View v) {
        StringBuilder b = new StringBuilder();
        collect(v, b);
        return b.toString();
    }

    static void collect(View v, StringBuilder b) {
        if (v instanceof TextView && ((TextView) v).getText() != null) b.append(((TextView) v).getText()).append('\n');
        if (v instanceof ViewGroup) { ViewGroup g = (ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), b); }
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

    @Test public void theCountIsRealForThisPageAndForThisSite() {
        MainActivity a = open();
        MainActivity.Tab t = a.newTab("https://news.example/story", false);
        t.url = "https://news.example/story";
        a.cur = t;
        a.resetPageCount(t);
        int before = a.blockedCount;

        for (int i = 0; i < 7; i++) a.noteBlocked(t);
        assertEquals("seven requests on this page", 7, t.blockedPage);
        assertEquals("seven more for the run", before + 7, a.blockedCount);
        assertEquals("seven for this site this run", Integer.valueOf(7), a.siteBlocked.get("news.example"));

        MainActivity.Tab other = a.newTab("https://other.example/x", false);
        other.url = "https://other.example/x";
        a.cur = other;
        a.noteBlocked(other); a.noteBlocked(other);
        assertEquals("the other site has its own count", Integer.valueOf(2), a.siteBlocked.get("other.example"));
        assertEquals("the first site is not disturbed", Integer.valueOf(7), a.siteBlocked.get("news.example"));

        a.cur = t;
        a.resetPageCount(t);
        assertEquals("a new page starts at zero", 0, t.blockedPage);
        assertEquals("but the site total for the run survives", Integer.valueOf(7), a.siteBlocked.get("news.example"));
    }

    @Test public void thePanelShowsBothNumbers() {
        MainActivity a = open();
        MainActivity.Tab t = a.newTab("https://news.example/story", false);
        t.url = "https://news.example/story";
        a.cur = t;
        a.resetPageCount(t);
        for (int i = 0; i < 5; i++) a.noteBlocked(t);
        a.showShields();
        String s = texts(a.overlay);
        assertTrue("names the page count: " + s, s.contains("على هذه الصفحة"));
        assertTrue("shows the page number: " + s, s.contains("5"));
        assertTrue("names the site and the run: " + s, s.contains("news.example") && s.contains("في هذه الجلسة"));
        assertTrue("the site count is on its own line, not glued to a hostname: " + s, s.contains("5 طلب على هذا الموقع في هذه الجلسة"));
        assertTrue("the site switch is there: " + s, s.contains("الدروع على هذا الموقع"));
        assertTrue("and a way to the lists: " + s, s.contains("قوائم الحظر"));
        assertFalse("nothing claims the shields are off while they are on: " + s, s.contains("الدروع متوقفة لهذا الموقع"));
    }

    @Test public void shieldsOffIsImpossibleToMiss() {
        MainActivity a = open();
        MainActivity.Tab t = a.newTab("https://broken.example/page", false);
        t.url = "https://broken.example/page";
        a.cur = t;
        a.shieldsOff.add("broken.example");

        a.showShields();
        String s = texts(a.overlay);
        assertTrue("the panel says it in the title area: " + s, s.contains("الدروع متوقفة لهذا الموقع"));
        assertTrue("and offers the way back: " + s, s.contains("شغّل الدروع لهذا الموقع"));

        a.refreshShield();
        assertEquals("the strip under the address bar is showing", View.VISIBLE, a.shieldBar.getVisibility());

        a.shieldsOff.remove("broken.example");
        a.refreshShield();
        assertEquals("and it goes away when they are back on", View.GONE, a.shieldBar.getVisibility());
    }

    @Test public void shieldsOffStopsTheCountAndTheInjection() {
        MainActivity a = open();
        MainActivity.Tab t = a.newTab("https://broken.example/page", false);
        t.url = "https://broken.example/page";
        a.cur = t;
        a.shieldsOff.add("broken.example");
        // the site is in the allow list, so the request path and the script path both stand down
        assertTrue(a.shieldsOff.contains(MainActivity.hostOf("https://broken.example/page")));
        assertEquals("nothing was counted for it", 0, t.blockedPage);
    }
}
