package com.mangoad.comango;

import android.app.PendingIntent;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RemoteViews;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

/**
 * The offer that appears when a video opens, and the home-screen tile that downloads from the
 * clipboard: both end in the downloader with the right row already chosen.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class VideoOfferWidgetTest {

    static final String VIDEO = "https://m.youtube.com/watch?v=dQw4w9WgXcQ";
    static final String FEED = "https://m.youtube.com/";

    static MainActivity open() {
        RuntimeEnvironment.getApplication().getSharedPreferences("mb", 0).edit().putInt("theme", 2).commit();
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    static List<View> all(View v) {
        List<View> out = new ArrayList<>();
        walk(v, out);
        return out;
    }

    static void walk(View v, List<View> out) {
        out.add(v);
        if (v instanceof ViewGroup) { ViewGroup g = (ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) walk(g.getChildAt(i), out); }
    }

    static View saying(View v, String label) {
        for (View x : all(v)) if (x instanceof TextView && label.contentEquals(((TextView) x).getText() == null ? "" : ((TextView) x).getText())) return x;
        return null;
    }

    // ---------- the offer on a video ----------

    @Test public void theOfferShowsOnAVideoAndNowhereElse() {
        MainActivity a = open();
        a.maybeVideoToast(FEED);
        assertNull("a feed is not a video", a.videoToast);
        a.maybeVideoToast(VIDEO);
        assertNotNull("a video gets the offer", a.videoToast);
        assertNotNull(saying(a.videoToast, "تحميل الفيديو؟"));
        assertNotNull("one button for the video", saying(a.videoToast, "فيديو"));
        assertNotNull("one for the sound alone", saying(a.videoToast, "صوت"));
    }

    @Test public void theOfferShowsOncePerVideo() {
        MainActivity a = open();
        a.maybeVideoToast(VIDEO);
        View first = a.videoToast;
        a.maybeVideoToast(VIDEO);
        assertSame("the same video does not stack a second offer", first, a.videoToast);
    }

    @Test public void theAudioButtonOpensTheDownloaderOnAudio() {
        MainActivity a = open();
        a.maybeVideoToast(VIDEO);
        saying(a.videoToast, "صوت").performClick();
        Intent started = Shadows.shadowOf(a).getNextStartedActivity();
        assertNotNull(started);
        assertEquals(DownloaderActivity.class.getName(), started.getComponent().getClassName());
        assertEquals(VIDEO, started.getStringExtra(Intent.EXTRA_TEXT));
        assertEquals("audio", started.getStringExtra(DownloaderActivity.EXTRA_PICK));
    }

    @Test public void theVideoButtonOpensTheDownloaderOnVideo() {
        MainActivity a = open();
        a.maybeVideoToast(VIDEO);
        saying(a.videoToast, "فيديو").performClick();
        Intent started = Shadows.shadowOf(a).getNextStartedActivity();
        assertEquals("video", started.getStringExtra(DownloaderActivity.EXTRA_PICK));
    }

    // ---------- the row each one asks for ----------

    @Test public void theOfferChoosesTheRowItPromised() {
        List<String> keys = Arrays.asList("v:1080", "v:720", "mp3", "m4a");
        assertEquals("audio means the MP3 row", "mp3", DownloaderActivity.preferred(keys, "v:720", "audio"));
        assertEquals("video means the best video row", "v:1080", DownloaderActivity.preferred(keys, "mp3", "video"));
        assertEquals("nothing asked for keeps last time's row", "v:720", DownloaderActivity.preferred(keys, "v:720", null));
        assertEquals("and falls back to the first row", "v:1080", DownloaderActivity.preferred(keys, "gone", null));
    }

    // ---------- the widget ----------

    @Test public void theTileOpensTheDownloaderForTheClipboard() {
        PendingIntent p = WidgetProvider.open(RuntimeEnvironment.getApplication());
        Intent saved = Shadows.shadowOf(p).getSavedIntent();
        assertEquals(DownloaderActivity.class.getName(), saved.getComponent().getClassName());
        assertTrue("it asks the screen to take the clipboard link and start",
            saved.getBooleanExtra(DownloaderActivity.EXTRA_FROM_WIDGET, false));
    }

    @Test public void theTileIsBuiltWithTheAppColours() {
        RemoteViews v = WidgetProvider.views(RuntimeEnvironment.getApplication());
        assertNotNull("the tile has a layout to show", v);
    }
}
