package com.mangoad.comango;

import static org.junit.Assert.*;
import org.junit.Test;

public class UrlUtilTest {
    static final String G = "https://www.google.com/search";
    @Test public void emptyIsHome() { assertEquals(UrlUtil.HOME, UrlUtil.normalize("  ", G, "q")); }
    @Test public void httpKept() { assertEquals("http://a.b/x", UrlUtil.normalize("http://a.b/x", G, "q")); }
    @Test public void hostGetsHttps() { assertEquals("https://example.com", UrlUtil.normalize("example.com", G, "q")); }
    @Test public void wordsSearch() { assertEquals(G + "?q=hello+world", UrlUtil.normalize("hello world", G, "q")); }
    @Test public void arabicSearchEncoded() { assertTrue(UrlUtil.normalize("مرحبا", G, "q").startsWith(G + "?q=%D9")); }
    @Test public void hostOf() { assertEquals("a.b.com", UrlUtil.host("https://a.b.com/x?y=1")); }
}
