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

    @Test public void aDoubleTapSeeksTheWayTheAppDoes() {
        assertEquals("left third goes back", -1, MainActivity.seekDirection(30f, 1000));
        assertEquals("right third goes forward", 1, MainActivity.seekDirection(900f, 1000));
        assertEquals("the middle is not a seek", 0, MainActivity.seekDirection(500f, 1000));
        assertEquals("no width, no seek", 0, MainActivity.seekDirection(10f, 0));
        assertTrue(ContentFilter.seekJs(10).contains("currentTime"));
        assertTrue(ContentFilter.seekJs(-10).contains("( -10 )") || ContentFilter.seekJs(-10).contains("(-10)"));
    }

    @Test public void theShortsSwitchTakesItsSlotWithIt() throws Exception {
        String src = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(
            "src/main/java/com/mangoad/comango/MainActivity.java")), "UTF-8");
        assertTrue("the Shorts slot follows the Shorts switch", src.contains("ytNavItems.get(1).setVisibility"));
        assertTrue(src.contains("noreels"));
    }

    @Test public void ourTopBarSearchesYouTubeAndOpensTheAccount() {
        String js = ContentFilter.script(new HashSet<String>(), false);
        assertTrue("the page header is hidden in the same change that adds ours", js.contains("ytm-header"));
        assertEquals("https://m.youtube.com/results?search_query=", MainActivity.YT_SEARCH);
        assertEquals("https://m.youtube.com/feed/you", MainActivity.YT_ACCOUNT);
    }

    @Test public void soundComesOnWithoutATap() {
        String js = ContentFilter.script(new HashSet<String>(), false);
        assertTrue("the mute is cleared on every video the page produces", js.contains("v.muted=false"));
        assertTrue("and the volume is pushed back to full", js.contains("v.volume<0.99"));
        assertTrue("a video that arrives later is unmuted too", js.contains("loadedmetadata"));
        assertTrue("the player flipping itself back to muted is undone", js.contains("volumechange"));
        assertTrue("one play attempt per video, so a pause stays a pause", js.contains("__cmgk"));
    }

    @Test public void theWebsOwnBottomBarIsHidden() {
        String js = ContentFilter.script(new HashSet<String>(), false);
        assertTrue("the page's own bar is hidden so only ours is on screen", js.contains("ytm-pivot-bar-renderer"));
        assertTrue(js.contains("cmg-ytchrome"));
        assertTrue("the page's header goes too, because the app now draws its own", js.contains("ytm-header"));
    }

    @Test public void theBandUnderOurBarIsClosedUp() {
        String js = ContentFilter.script(new HashSet<String>(), false);
        assertTrue("the page keeps room for our top bar in its own padding, which scrolls with it",
            js.contains("ytm-app{padding-top:48px!important"));
        assertTrue("and for the bottom bar, except on Shorts",
            js.contains("location.pathname.indexOf('/shorts/')===0?'0px':'56px'"));
        assertTrue("the page cannot be wider than the screen, or the WebView shrinks the whole page",
            js.contains("overflow-x:hidden"));
        assertTrue("edge to edge, with no gutter the app does not have", js.contains("ytm-rich-item-margin"));
        assertTrue("the chips row scrolls with the page, the way the app's does",
            js.contains("ytm-feed-filter-chip-bar-renderer{position:static!important;top:auto!important}"));
        assertTrue("and the 50px its wrapper keeps for the old fixed bar is gone, so no strip is left",
            js.contains(".rich-grid-renderer-header{margin-bottom:0!important}"));
    }

    @Test public void theFeedIsTwoCardsToARowAndNothingElseIs() {
        String js = ContentFilter.script(new HashSet<String>(), false);
        assertTrue("two columns", js.contains("grid-template-columns:minmax(0,1fr) minmax(0,1fr)!important"));
        assertTrue("the same container also holds posts and shelves: they take the whole row",
            js.contains("ytm-rich-item-renderer[data-cmgv=\"0\"]{grid-column:1/-1!important}"));
        assertTrue("and each cell is tagged by what is in it, not by where it sits",
            js.contains("yt-lockup-view-model')?'1':'0'"));
        assertTrue("the compact card: two lines then an ellipsis", js.contains("-webkit-line-clamp:2!important"));
        assertTrue("no avatar and no menu on the card", js.contains(".ytLockupMetadataViewModelAvatar,.ytLockupMetadataViewModelMenuButton{display:none!important}"));
        assertTrue("channel and views on one line", js.contains(".ytContentMetadataViewModelMetadataRow{display:block!important;white-space:nowrap!important"));
    }

    @Test public void aPromotedCardIsHiddenWhole() {
        String js = ContentFilter.script(new HashSet<String>(), false);
        assertTrue("the promoted renderers are matched wherever a card is built",
            js.contains("ytm-promoted-sparkles-web-renderer") && js.contains("ytm-in-feed-ad-layout-renderer"));
        assertTrue("and so is the ad badge, which is what the newest cards carry",
            js.contains("aria-label=\"إعلان\""));
        assertTrue("the card is marked and then hidden whole, so the row closes up",
            js.contains("data-cmgad"));
    }

    @Test public void theRulesPackCarriesTheAdSelectorsAndCanBeUpdatedWithoutABuild() throws Exception {
        String pack = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(
            "src/main/assets/yt-rules.json")), "UTF-8").replace("\\\"", "\"");
        assertTrue("the feed", pack.contains("ytm-rich-item-renderer:has([aria-label=\"إعلان\"])"));
        assertTrue("search results", pack.contains("ytm-video-with-context-renderer:has([aria-label=\"إعلان\"])"));
        assertTrue("the related list under a video", pack.contains("ytm-compact-video-renderer:has([aria-label=\"إعلان\"])"));
        assertTrue("and the mark-then-hide rule rides in the same pack", pack.contains("data-cmgad"));
        assertTrue("a newer pack can replace this one", pack.contains("\"version\": 3"));
    }

    @Test public void theBrowserBarIsOffTheScreenOnYouTubeAndBackEverywhereElse() throws Exception {
        String src = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(
            "src/main/java/com/mangoad/comango/MainActivity.java")), "UTF-8");
        assertTrue("in the app version the browser bar is not drawn at all",
            src.contains("topBar.setVisibility(on && ytVersion == 1 ? View.GONE : View.VISIBLE)"));
        assertTrue("and it comes back on any other site", src.contains("updateYtNav();"));
        assertTrue("the menu is reachable from the YouTube bar", src.contains("v -> showMenu()"));
        assertTrue("and there is a way back to the address bar", src.contains("showAddressBar"));
        assertTrue("a URL can still be typed from a page that hides the bar", src.contains("case 15: showAddressBar(); break;"));
    }
}
