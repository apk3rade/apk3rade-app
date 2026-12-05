package com.mangoad.comango;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.HashSet;

import static org.junit.Assert.*;

/**
 * Nothing on a video page may hand the video to the official YouTube app or to the Play Store:
 * not the page's own banner, not its interstitial dialog, and not an intent:// or youtube:// link.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class YouTubeAppPromptTest {

    // ---------- links that would leave the app ----------

    @Test public void youtubeAppLinksAreRecognised() {
        assertTrue(MainActivity.leavesForYoutube("youtube://watch?v=dQw4w9WgXcQ"));
        assertTrue(MainActivity.leavesForYoutube("vnd.youtube:dQw4w9WgXcQ"));
        assertTrue(MainActivity.leavesForYoutube("intent://watch?v=x#Intent;package=com.google.android.youtube;scheme=youtube;end"));
        assertTrue(MainActivity.leavesForYoutube("intent://watch#Intent;scheme=vnd.youtube;end"));
        assertTrue(MainActivity.leavesForYoutube("market://details?id=com.google.android.youtube"));
        assertFalse("a phone number is still a phone number", MainActivity.leavesForYoutube("tel:+201116026729"));
        assertFalse(MainActivity.leavesForYoutube("mailto:someone@example.com"));
        assertFalse("an ordinary page is not a YouTube surface", MainActivity.leavesForYoutube("https://example.com/watch"));
        assertFalse(MainActivity.leavesForYoutube(null));
    }

    @Test public void aYoutubeAppLinkBecomesTheSameVideoOnTheWeb() {
        assertEquals("https://m.youtube.com/watch?v=dQw4w9WgXcQ", MainActivity.intentToWeb("youtube://watch?v=dQw4w9WgXcQ"));
        assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", MainActivity.intentToWeb("youtube://www.youtube.com/watch?v=dQw4w9WgXcQ"));
        assertEquals("https://m.youtube.com/watch?v=dQw4w9WgXcQ", MainActivity.intentToWeb("vnd.youtube:dQw4w9WgXcQ?v=dQw4w9WgXcQ"));
        assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            MainActivity.intentToWeb("intent://www.youtube.com/watch?v=dQw4w9WgXcQ#Intent;scheme=https;package=com.google.android.youtube;end"));
    }

    // ---------- the page's own surfaces ----------

    @Test public void theInterstitialDialogIsCoveredNotJustTheBanner() {
        String js = ContentFilter.script(new HashSet<String>(), false);
        assertTrue("the dialog itself is hidden, not only the button inside it", js.contains("tp-yt-paper-dialog"));
        assertTrue("and its dimmed backdrop goes with it", js.contains("tp-yt-iron-overlay-backdrop"));
        assertTrue(js.contains("[role=\"dialog\"]"));
        for (String label : ContentFilter.APP_PROMO_LABELS)
            assertTrue("the prompt is recognised by its label: " + label, js.contains(ContentFilter.js(label)));
        assertTrue("the scan can be called on its own, which is how it is tested", js.contains("window.__cmgAppPromoScan"));
    }

    /** Dumps the injected script so it can be run against a fake page by the JavaScript test. */
    @Test public void dumpTheScript() throws Exception {
        String js = ContentFilter.script(new HashSet<String>(), false);
        java.nio.file.Files.write(java.nio.file.Paths.get("/tmp/cmg-script.js"), js.getBytes("UTF-8"));
        assertTrue(js.length() > 500);
    }
}
