package com.mangoad.comango;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
/** The downloader remembers the quality last used and only preselects it while it is still offered. */
public class DownloaderTest {

    static final List<String> KEYS = Arrays.asList("v:1080", "v:720", "v:480", "mp3", "m4a");

    @Test public void lastPickedQualityIsPreselected() {
        assertEquals("v:720", DownloaderActivity.preferred(KEYS, "v:720"));
        assertEquals("mp3", DownloaderActivity.preferred(KEYS, "mp3"));
    }

    @Test public void aQualityThatIsNoLongerOfferedFallsBackToTheTopOne() {
        assertEquals("v:1080", DownloaderActivity.preferred(KEYS, "v:2160"));
        assertEquals("v:1080", DownloaderActivity.preferred(KEYS, ""));
        assertEquals("v:1080", DownloaderActivity.preferred(KEYS, null));
    }

    @Test public void anEmptyListNeverBlowsUp() {
        assertEquals("", DownloaderActivity.preferred(Arrays.asList(), "v:720"));
        assertEquals("", DownloaderActivity.preferred(null, "v:720"));
    }

    /** A failure that prints "null" tells the user nothing; the message has to carry the cause. */
    @Test public void engineFailuresAreReadable() {
        assertEquals("خطأ غير معروف", DownloaderActivity.describe(null));
        String plain = DownloaderActivity.describe(new RuntimeException("boom"));
        assertTrue(plain.contains("RuntimeException") && plain.contains("boom"));
        Exception nullMsg = new IllegalStateException(new java.io.IOException("no space left"));
        String d = DownloaderActivity.describe(nullMsg);
        assertTrue("names the type even with no message: " + d, d.contains("IllegalStateException"));
        assertTrue("and walks to the cause: " + d, d.contains("IOException") && d.contains("no space left"));
        assertFalse("never just the word null: " + d, d.equals("null"));
    }

    /** A page address is refused before the engine is started, not after it fails. */
    @Test public void onlyVideoLinksReachTheEngine() {
        assertTrue(DownloaderActivity.looksLikeVideo("https://www.youtube.com/watch?v=abc123"));
        assertTrue(DownloaderActivity.looksLikeVideo("https://youtu.be/abc123"));
        assertTrue(DownloaderActivity.looksLikeVideo("https://m.youtube.com/watch?v=abc123"));
        assertTrue(DownloaderActivity.looksLikeVideo("https://www.facebook.com/watch/?v=1"));
        assertTrue(DownloaderActivity.looksLikeVideo("https://vm.tiktok.com/xyz/"));
        assertFalse("our own store page is not a video",
            DownloaderActivity.looksLikeVideo("https://apk3rade.mangoad.online/extensions"));
        assertFalse(DownloaderActivity.looksLikeVideo("https://example.com/page"));
        assertFalse(DownloaderActivity.looksLikeVideo("not a url"));
    }

    @Test public void aCallThatNeverAnswersBecomesAReadableFailure() {
        long t0 = System.currentTimeMillis();
        try {
            DownloaderActivity.withTimeout(() -> { Thread.sleep(5000); return "never"; }, 150, "محرك التحميل");
            fail("a hung call has to end in an error, not in a wait");
        } catch (Exception e) {
            long took = System.currentTimeMillis() - t0;
            assertTrue("it gave up on time: " + took, took < 2000);
            assertTrue("and said what happened: " + e.getMessage(), e.getMessage().contains("مش بيرد"));
            assertTrue("and what to do: " + e.getMessage(), e.getMessage().contains("جرب تاني"));
        }
    }

    @Test public void aCallThatAnswersIsReturnedUnchanged() throws Exception {
        assertEquals("ok", DownloaderActivity.withTimeout(() -> "ok", 5000, "محرك التحميل"));
        try {
            DownloaderActivity.withTimeout(() -> { throw new IllegalStateException("رفض"); }, 5000, "محرك التحميل");
            fail("an error inside the call still comes out");
        } catch (Exception e) {
            assertEquals("رفض", e.getMessage());
        }
    }

    @Test public void theDownloadServiceTreatsSilenceAsAFailure() {
        assertEquals("two minutes of nothing is a stuck download", 120000L, DownloadService.STALL_MS);
    }
}
