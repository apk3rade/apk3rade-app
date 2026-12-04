package com.mangoad.comango;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

import android.net.Uri;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import java.util.Map;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowWebView;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w360dp-h780dp-xxhdpi")
public class ShieldsTest {
    static WebResourceRequest req(final String url, final boolean main) {
        return new WebResourceRequest() {
            public Uri getUrl() { return Uri.parse(url); }
            public boolean isForMainFrame() { return main; }
            public boolean isRedirect() { return false; }
            public boolean hasGesture() { return false; }
            public String getMethod() { return "GET"; }
            public Map<String, String> getRequestHeaders() { return java.util.Collections.emptyMap(); }
        };
    }

    @Test public void engineLoadsAndBlocksAds() throws Exception {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        long end = System.currentTimeMillis() + 20000;
        while (!ContentFilter.ready && System.currentTimeMillis() < end) Thread.sleep(100);
        assertTrue("filter lists loaded", ContentFilter.ready);
        assertTrue(ContentFilter.networkRules > 40000);
        WebView wv = a.cur.wv;
        ShadowWebView sh = shadowOf(wv);
        android.webkit.WebViewClient c = sh.getWebViewClient();
        assertNotNull(c);
        a.cur.url = "https://news.example.org/";
        int before = a.blockedCount;
        WebResourceResponse r = c.shouldInterceptRequest(wv, req("https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js", false));
        assertNotNull("ad request is blocked", r);
        assertEquals(before + 1, a.blockedCount);
        assertNull("normal request passes", c.shouldInterceptRequest(wv, req("https://news.example.org/style.css", false)));
        assertNull("main frame is never blocked", c.shouldInterceptRequest(wv, req("https://pagead2.googlesyndication.com/", true)));
        System.out.println("PROOF blocked=" + a.blockedCount + " rules=" + ContentFilter.networkRules);
    }

    @Test public void scriptCoversYoutubeAndReels() throws Exception {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        String off = ContentFilter.script(new java.util.HashSet<String>(), false);
        String on = ContentFilter.script(new java.util.HashSet<String>(), true);
        assertTrue(off.contains("adPlacements"));
        assertTrue(off.contains("var NOREELS=false"));
        assertTrue(on.contains("var NOREELS=true"));
        assertTrue(on.contains("ytd-reel-shelf-renderer"));
        assertTrue(on.contains("/reel/"));
    }
}
