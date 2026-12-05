package com.mangoad.comango;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.HashSet;

import static org.junit.Assert.*;

/**
 * The app's own bottom bar on YouTube: five destinations, the app's labels, and it knows which
 * screen it is on. The web's own bar is hidden, otherwise two bars stack.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class YouTubeNavTest {

    @Test public void fiveDestinationsWithTheAppsLabels() {
        assertEquals(5, MainActivity.YT_NAV.length);
        assertEquals(5, MainActivity.YT_NAV_ICONS.length);
        assertEquals("الرئيسية", MainActivity.YT_NAV[0][0]);
        assertEquals("Shorts", MainActivity.YT_NAV[1][0]);
        assertEquals("اشتراكات", MainActivity.YT_NAV[3][0]);
        assertEquals("المكتبة", MainActivity.YT_NAV[4][0]);
        assertEquals("https://m.youtube.com/", MainActivity.YT_NAV[0][1]);
        assertEquals("https://m.youtube.com/feed/subscriptions", MainActivity.YT_NAV[3][1]);
        assertEquals("https://m.youtube.com/feed/library", MainActivity.YT_NAV[4][1]);
    }

    @Test public void theBarLightsTheTabItIsOn() {
        assertTrue(MainActivity.isYtNavHere("https://m.youtube.com/", 0));
        assertTrue(MainActivity.isYtNavHere("https://www.youtube.com/", 0));
        assertFalse(MainActivity.isYtNavHere("https://m.youtube.com/watch?v=x", 0));
        assertTrue(MainActivity.isYtNavHere("https://m.youtube.com/shorts/abc", 1));
        assertTrue(MainActivity.isYtNavHere("https://m.youtube.com/feed/subscriptions", 3));
        assertTrue(MainActivity.isYtNavHere("https://m.youtube.com/feed/library", 4));
        assertTrue(MainActivity.isYtNavHere("https://m.youtube.com/playlist?list=x", 4));
        assertFalse("another site never lights a YouTube tab", MainActivity.isYtNavHere("https://example.com/shorts", 1));
        assertFalse(MainActivity.isYtNavHere(null, 0));
    }

    @Test public void theWebsOwnBottomBarIsHidden() {
        String js = ContentFilter.script(new HashSet<String>(), false);
        assertTrue("the page's own bar is hidden so only ours is on screen", js.contains("ytm-pivot-bar-renderer"));
        assertTrue(js.contains("cmg-ytchrome"));
        assertTrue("the header is left alone until the app has its own top bar", !js.contains("ytm-header"));
    }
}
