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
}
