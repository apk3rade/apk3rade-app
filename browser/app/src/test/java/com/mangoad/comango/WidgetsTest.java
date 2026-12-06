package com.mangoad.comango;

import android.content.Context;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;

/**
 * The home-screen set. Android allows one provider per widget, so a set is several providers, each
 * declared in the manifest with its own size and layout: there is no such thing as one widget that
 * grows a menu of choices.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w360dp-h780dp-xxhdpi")
public class WidgetsTest {

    static Context c() { return RuntimeEnvironment.getApplication(); }

    @Test public void fourWidgetsAreRegistered() throws Exception {
        String xml = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(
            "src/main/AndroidManifest.xml")), "UTF-8");
        assertTrue("the downloader tile", xml.contains("android:name=\".WidgetProvider\""));
        assertTrue("the search bar", xml.contains("android:name=\".SearchWidgetProvider\""));
        assertTrue("the quick sites", xml.contains("android:name=\".LinksWidgetProvider\""));
        assertTrue("the shields counter", xml.contains("android:name=\".ShieldsWidgetProvider\""));
        assertEquals("each one carries its own provider info", 4, count(xml, "android.appwidget.provider"));
    }

    @Test public void everyWidgetBuildsItsViews() {
        assertNotNull(WidgetProvider.views(c()));
        assertNotNull(SearchWidgetProvider.views(c()));
        assertNotNull(LinksWidgetProvider.views(c()));
        assertNotNull(ShieldsWidgetProvider.views(c()));
        assertNotNull(SearchWidgetProvider.open(c()));
        assertNotNull(ShieldsWidgetProvider.open(c()));
    }

    @Test public void theLinksWidgetShowsAtMostFourBookmarks() {
        Store s = new Store(c());
        List<String[]> l = new ArrayList<>();
        for (int i = 0; i < 6; i++) l.add(new String[]{"موقع " + i, "https://example.com/" + i});
        s.save("bookmarks", l);
        assertEquals("a widget has room for four rows", 4, LinksWidgetProvider.links(c()).size());
        assertEquals("the newest bookmark first, as the browser keeps it", "https://example.com/0", LinksWidgetProvider.links(c()).get(0)[1]);
        s.save("bookmarks", new ArrayList<>());
        assertTrue("an empty list is allowed: the widget says so instead of showing blanks", LinksWidgetProvider.links(c()).isEmpty());
        assertNotNull(LinksWidgetProvider.views(c()));
    }

    @Test public void theShieldsWidgetReadsTheSameMonthlyNumberAsTheDashboard() {
        c().getSharedPreferences("mb", Context.MODE_PRIVATE).edit()
            .putString("blk_m", MainActivity.monthKey()).putInt("blk_n", 1234).apply();
        assertEquals(1234, ShieldsWidgetProvider.thisMonth(c()));
        c().getSharedPreferences("mb", Context.MODE_PRIVATE).edit().putString("blk_m", "2000-01").apply();
        assertEquals("last month's number is not this month's", 0, ShieldsWidgetProvider.thisMonth(c()));
    }

    static int count(String hay, String needle) {
        int n = 0, i = 0;
        while ((i = hay.indexOf(needle, i)) >= 0) { n++; i += needle.length(); }
        return n;
    }
}
