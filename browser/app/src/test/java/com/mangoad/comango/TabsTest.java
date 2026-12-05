package com.mangoad.comango;

import android.graphics.Bitmap;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;

/** Closing tabs: the neighbour takes over, and a tab whose renderer is gone is never drawn again. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class TabsTest {

    static MainActivity open() {
        RuntimeEnvironment.getApplication().getSharedPreferences("mb", 0).edit().putInt("theme", 2).commit();
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @Test public void closingTheCurrentTabHandsOverToTheNeighbour() {
        MainActivity a = open();
        MainActivity.Tab first = a.cur;
        MainActivity.Tab second = a.newTab("https://example.com/a", false);
        MainActivity.Tab third = a.newTab("https://example.com/b", false);
        assertEquals(3, a.tabs.size());
        assertSame(third, a.cur);
        a.closeTab(third);
        assertTrue("closed tab is marked dead", third.dead);
        assertEquals(2, a.tabs.size());
        assertSame(second, a.cur);
        a.closeTab(second);
        assertSame(first, a.cur);
        a.closeTab(first);
        assertEquals("closing the last tab leaves a fresh home tab", 1, a.tabs.size());
        assertFalse(a.tabs.get(0).dead);
        assertNotNull(a.cur);
        assertEquals(MainActivity.HOME, a.cur.url);
    }

    @Test public void aDeadTabIsNeverRedrawn() {
        MainActivity a = open();
        MainActivity.Tab t = a.cur;
        Bitmap b = Bitmap.createBitmap(3, 3, Bitmap.Config.ARGB_8888);
        t.thumb = b;
        t.dead = true;
        assertSame("a dead renderer must not be asked to draw", b, a.thumb(t));
    }

    @Test public void closingABackgroundTabKeepsTheCurrentOne() {
        MainActivity a = open();
        MainActivity.Tab first = a.cur;
        MainActivity.Tab second = a.newTab("https://example.com/a", false);
        a.closeTab(first);
        assertTrue(first.dead);
        assertSame(second, a.cur);
        assertEquals(1, a.tabs.size());
    }

    @Test public void theSwitcherShowsEachTabsTitle() {
        MainActivity a = open();
        MainActivity.Tab wiki = a.newTab("https://ar.wikipedia.org/wiki/x", false);
        wiki.title = "مانجو - ويكيبيديا";
        android.view.View v = a.tabsView();
        v.measure(android.view.View.MeasureSpec.makeMeasureSpec(1080, android.view.View.MeasureSpec.EXACTLY),
                  android.view.View.MeasureSpec.makeMeasureSpec(2340, android.view.View.MeasureSpec.EXACTLY));
        v.layout(0, 0, 1080, 2340);
        java.util.List<String> found = new java.util.ArrayList<>();
        java.util.List<String> colours = new java.util.ArrayList<>();
        walk(v, found);
        collectColours(v, colours);
        assertTrue("the tab title is on screen: " + found, found.contains("مانجو - ويكيبيديا"));
    }

    static String describe(android.view.View v) {
        java.util.List<String> l = new java.util.ArrayList<>();
        collectColours(v, l);
        return l.toString();
    }

    static void collectColours(android.view.View v, java.util.List<String> out) {
        if (v instanceof android.widget.TextView) {
            android.widget.TextView t = (android.widget.TextView) v;
            if (t.getText() != null && !t.getText().toString().isEmpty())
                out.add(t.getText() + ":" + Integer.toHexString(t.getCurrentTextColor()) + ":" + t.getAlpha() + ":" + t.getWidth() + "x" + t.getHeight());
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collectColours(g.getChildAt(i), out);
        }
    }

    static void walk(android.view.View v, java.util.List<String> out) {
        if (v instanceof android.widget.TextView) {
            android.widget.TextView t = (android.widget.TextView) v;
            if (t.getText() != null && !t.getText().toString().isEmpty() && t.getWidth() > 0 && t.getHeight() > 0)
                out.add(t.getText().toString());
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) walk(g.getChildAt(i), out);
        }
    }
}
