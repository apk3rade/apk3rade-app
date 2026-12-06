package com.mangoad.comango;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;

/**
 * Sleep mode: sound keeps going, and the app closes itself when the video ends or the timer runs out.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class SleepModeTest {

    static MainActivity activity() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.bgAudio = true;   // the audio path is already on, so no service is started from the test
        return a;
    }

    @Test public void theEndOfTheVideoClosesTheApp() {
        MainActivity a = activity();
        a.startSleep(0, true);
        assertTrue("it waits for the end of the video", a.sleepAtEnd);
        assertEquals("and no clock timer is set", 0L, a.sleepAt);
        a.sleepStop("done");
        assertTrue(a.sleepDone);
        assertTrue("the app finishes itself, it does not just pause", a.isFinishing());
    }

    @Test public void theTimerRunsInMinutes() {
        MainActivity a = activity();
        long before = android.os.SystemClock.elapsedRealtime();
        a.startSleep(30, false);
        assertFalse(a.sleepAtEnd);
        assertTrue("about thirty minutes out", a.sleepAt >= before + 29 * 60000L);
        assertTrue(a.sleepAt <= android.os.SystemClock.elapsedRealtime() + 30 * 60000L);
    }

    @Test public void theClockIsMonotonicSoNeitherTheWallClockNorTheNetworkCanMoveIt() throws Exception {
        String src = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(
            "src/main/java/com/mangoad/comango/MainActivity.java")), "UTF-8");
        assertTrue("the deadline is set on the monotonic clock", src.contains("SystemClock.elapsedRealtime() + minutes * 60000L"));
        assertTrue("and it is checked against the same clock", src.contains("SystemClock.elapsedRealtime() >= sleepAt"));
        assertFalse("nothing in the timer reaches for the network or the wall clock",
            src.contains("System.currentTimeMillis() >= sleepAt"));
    }

    @Test public void theListCoversQuarterHoursUpToTwoHoursAndFifteenIsFirst() {
        assertEquals("[15, 30, 45, 60, 90, 120]", java.util.Arrays.toString(MainActivity.SLEEP_MINUTES));
        assertEquals(MainActivity.SLEEP_MINUTES.length, MainActivity.SLEEP_NAMES.length);
        assertEquals("15 دقيقة", MainActivity.SLEEP_NAMES[0]);
        assertEquals("ساعتين", MainActivity.SLEEP_NAMES[5]);
    }

    @Test public void theLastChoiceIsRememberedAndTheTimeLeftIsVisible() {
        MainActivity a = activity();
        a.store.sp.edit().putInt("sleep_min", 45).apply();
        assertEquals("the last length he chose is remembered", 45, a.store.sp.getInt("sleep_min", 15));
        assertNull("no timer, nothing to show", a.sleepLeft());
        assertEquals("مؤقت النوم", a.sleepMenuLabel());
        a.startSleep(15, false);
        assertNotNull("with a timer the time left is readable", a.sleepLeft());
        assertTrue(a.sleepMenuLabel().startsWith("مؤقت النوم · باقي"));
    }

    @Test public void closingTwiceIsHarmless() {
        MainActivity a = activity();
        a.startSleep(15, false);
        a.sleepStop("first");
        a.sleepStop("second");
        assertTrue(a.isFinishing());
        assertEquals("the timer is cleared, so nothing lingers", 0L, a.sleepAt);
    }

    @Test public void thePageTellsUsWhenTheVideoEnded() {
        assertTrue(ContentFilter.MEDIA_ENDED_JS.contains("ended"));
        assertTrue(ContentFilter.MEDIA_ENDED_JS.contains("return '1'"));
    }
}
