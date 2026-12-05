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
        long before = System.currentTimeMillis();
        a.startSleep(30, false);
        assertFalse(a.sleepAtEnd);
        assertTrue("about thirty minutes out", a.sleepAt >= before + 29 * 60000L);
        assertTrue(a.sleepAt <= System.currentTimeMillis() + 30 * 60000L);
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
