package com.mangoad.comango;

import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;

/** Background playback, the speed control and picture-in-picture: the switches and the scripts they drive. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class PlaybackTest {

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

    static String texts(View v) {
        StringBuilder b = new StringBuilder();
        for (View x : all(v)) if (x instanceof TextView && ((TextView) x).getText() != null) b.append(((TextView) x).getText()).append('\n');
        return b.toString();
    }

    @Test public void backgroundPlaybackIsOffUntilTheUserAsksForIt() {
        MainActivity a = open();
        assertFalse("off by default: a page left running in the background costs battery", a.bgAudio);
        a.showSettings();
        CompoundButton sw = null;
        for (View v : all(a.overlay)) {
            if (!(v instanceof CompoundButton)) continue;
            String around = texts(v) + (v.getParent() instanceof ViewGroup ? texts((View) v.getParent()) : "");
            if (around.contains("الصوت في الخلفية")) { sw = (CompoundButton) v; break; }
        }
        assertNotNull("the switch is on the settings screen", sw);
        sw.setChecked(true);
        assertTrue("and it sticks", a.store.flag("bg_audio", false));
        assertTrue(a.bgAudio);
    }

    @Test public void theSpeedScriptCarriesTheRateAndReappliesIt() {
        String js = ContentFilter.speedJs(1.5);
        assertTrue(js.contains("(1.5)"));
        assertTrue("applies to what is playing now", js.contains("document.querySelectorAll('video,audio')"));
        assertTrue("and to whatever starts later", js.contains("addEventListener('play'"));
        assertTrue(js.contains("playbackRate"));
        assertTrue(ContentFilter.speedJs(0.75).contains("(0.75)"));
    }

    @Test public void theSpeedIsRememberedAcrossRestarts() {
        MainActivity a = open();
        a.setSpeed(1.5f);
        assertEquals(1.5f, a.speed, 0.001);
        assertEquals(1.5f, a.store.sp.getFloat("speed", 1f), 0.001);
        MainActivity b = open();
        assertEquals("a new activity reads it back", 1.5f, b.speed, 0.001);
        a.setSpeed(1f);
    }

    @Test public void thePauseActionRunsTheHookAndStopsTheService() {
        PlaybackService svc = Robolectric.buildService(PlaybackService.class).create().get();
        AtomicBoolean paused = new AtomicBoolean(false);
        PlaybackService.pauseHook = () -> paused.set(true);
        svc.onStartCommand(new Intent(svc, PlaybackService.class).setAction(PlaybackService.ACTION_PAUSE), 0, 1);
        assertTrue("the page is paused through the hook", paused.get());
        assertFalse(PlaybackService.running);
    }

    @Test public void theMediaScriptsAnswerTheRightQuestions() {
        String playing = ContentFilter.MEDIA_PLAYING_JS;
        assertTrue("asks the page whether anything is actually playing", playing.contains("!v.paused&&!v.ended"));
        assertTrue(playing.contains("'1'"));
        assertTrue(ContentFilter.MEDIA_PAUSE_JS.contains(".pause()"));
    }

    @Test public void thePlaybackRowsAreOnTheSettingsScreen() {
        MainActivity a = open();
        a.showSettings();
        String s = texts(a.overlay);
        assertTrue("background audio: " + s, s.contains("الصوت في الخلفية"));
        assertTrue("speed: " + s, s.contains("سرعة التشغيل"));
        assertTrue("picture in picture: " + s, s.contains("صورة داخل صورة"));
    }

    @Test public void pictureInPictureOnTheHomePageSaysSoInsteadOfCrashing() {
        MainActivity a = open();
        MainActivity.Tab t = a.newTab(MainActivity.HOME, false);
        t.url = MainActivity.HOME;
        a.cur = t;
        a.enterPip();
        assertFalse("nothing to float on the home page", a.isInPictureInPictureMode());
    }
}
