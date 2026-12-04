package com.mangoad.comango;

import static org.junit.Assert.*;
import org.junit.Test;

public class ContentFilterTest {
    @Test public void hostRuleBlocksSubdomain() {
        ContentFilter.parse("||ads.example-test.com^");
        ContentFilter.ready = true;
        assertTrue(ContentFilter.block("https://x.ads.example-test.com/a.js", "x.ads.example-test.com", "news.org"));
        assertFalse(ContentFilter.block("https://example-test.com/a.js", "example-test.com", "news.org"));
    }
    @Test public void pathAndThirdParty() {
        ContentFilter.parse("||cdn-test.net/banners/$third-party");
        ContentFilter.ready = true;
        assertTrue(ContentFilter.block("https://cdn-test.net/banners/1.png", "cdn-test.net", "site.com"));
        assertFalse(ContentFilter.block("https://cdn-test.net/banners/1.png", "cdn-test.net", "cdn-test.net"));
        assertFalse(ContentFilter.block("https://cdn-test.net/app.js", "cdn-test.net", "site.com"));
    }
    @Test public void exceptionWins() {
        ContentFilter.parse("||tracker-test.io^");
        ContentFilter.parse("@@||tracker-test.io^");
        ContentFilter.ready = true;
        assertFalse(ContentFilter.block("https://tracker-test.io/x", "tracker-test.io", "a.com"));
    }
    @Test public void cosmeticParsing() {
        int before = ContentFilter.GENERIC_CSS.size();
        ContentFilter.parse("##.ad-banner-test");
        ContentFilter.parse("##div:-abp-has(.x)");
        ContentFilter.parse("site-test.com##.promo-test");
        assertEquals(before + 1, ContentFilter.GENERIC_CSS.size());
        assertTrue(ContentFilter.siteCss("m.site-test.com").contains(".promo-test"));
    }
    @Test public void rootDomain() {
        assertEquals("example.co.uk", ContentFilter.root("a.b.example.co.uk"));
        assertEquals("example.com", ContentFilter.root("a.example.com"));
    }

    @Test public void realListsParseFast() throws Exception {
        long t0 = System.currentTimeMillis();
        for (String f : new String[]{"easylist.txt", "easyprivacy.txt"})
            for (String l : java.nio.file.Files.readAllLines(java.nio.file.Paths.get("src/main/assets/" + f), java.nio.charset.StandardCharsets.UTF_8)) ContentFilter.parse(l);
        ContentFilter.ready = true;
        long ms = System.currentTimeMillis() - t0;
        System.out.println("PARSE_MS=" + ms + " net=" + ContentFilter.networkRules + " cos=" + ContentFilter.cosmeticRules + " generic=" + ContentFilter.GENERIC_CSS.size());
        assertTrue(ContentFilter.networkRules > 40000);
        assertTrue(ContentFilter.block("https://securepubads.g.doubleclick.net/gampad/ads?x=1", "securepubads.g.doubleclick.net", "news.com"));
        assertFalse(ContentFilter.block("https://www.wikipedia.org/", "www.wikipedia.org", "www.wikipedia.org"));
        assertTrue(ms < 5000);
    }
}
