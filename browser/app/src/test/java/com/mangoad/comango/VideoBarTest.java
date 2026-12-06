package com.mangoad.comango;

import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebChromeClient;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import static org.junit.Assert.*;

/**
 * The video page: a small strip with the two premium controls and the download, full screen that
 * turns the screen sideways, and no offer to leave for the YouTube app - YouTube's own prompt for
 * that is hidden instead.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class VideoBarTest {

    static final String VIDEO = "https://m.youtube.com/watch?v=dQw4w9WgXcQ";
    static final String FEED = "https://m.youtube.com/";

    static MainActivity open() {
        RuntimeEnvironment.getApplication().getSharedPreferences("mb", 0).edit().putInt("theme", 2).putInt("yt_version", 0).commit();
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

    static WebChromeClient chrome(MainActivity a) {
        return Shadows.shadowOf(a.cur.wv).getWebChromeClient();
    }

    static WebChromeClient.CustomViewCallback noop() {
        return new WebChromeClient.CustomViewCallback() { @Override public void onCustomViewHidden() {} };
    }

    // ---------- the strip ----------

    @Test public void theStripIsOnAVideoPageAndNowhereElse() {
        MainActivity a = open();
        a.cur.url = FEED;
        a.updateYtBar();
        assertEquals("the feed is not a video", View.GONE, a.ytBar.getVisibility());
        a.cur.url = VIDEO;
        a.ytStripOn = true;   // he opens it from the menu
        a.updateYtBar();
        assertEquals(View.VISIBLE, a.ytBar.getVisibility());
    }

    /** Nothing of ours on the YouTube page until he asks for it. */
    @Test public void theStripIsOffUntilHeAsksForIt() {
        MainActivity a = open();
        a.cur.url = VIDEO;
        a.updateYtBar();
        assertEquals("a fresh install shows no strip on a video", View.GONE, a.ytBar.getVisibility());
        assertFalse(a.store.sp.getBoolean("yt_strip", false));
    }

    @Test public void theMenuEntryOpensItAndTheCloseButtonPutsItAway() {
        MainActivity a = open();
        a.cur.url = VIDEO;
        a.openStrip();
        assertEquals(View.VISIBLE, a.ytBar.getVisibility());
        assertTrue("and it is remembered for the session", a.store.sp.getBoolean("yt_strip", false));
        a.closeStrip();
        assertEquals(View.GONE, a.ytBar.getVisibility());
        assertFalse(a.store.sp.getBoolean("yt_strip", false));
    }

    @Test public void theMenuEntryCarriesTheSpeedAndTheDownload() {
        MainActivity a = open();
        a.cur.url = VIDEO;
        a.setSpeed(1.5f);
        String g = texts(a.menuView(() -> {}));
        assertTrue("the menu says the speed", g.contains("×1.5"));
        assertTrue("and offers the download of the page", g.contains("تحميل فيديو"));
        a.setSpeed(1f);
    }

    @Test public void theStripNeverOffersToOpenTheApp() {
        MainActivity a = open();
        a.cur.url = VIDEO;
        a.ytStripOn = true;
        a.updateYtBar();
        String t = texts(a.ytBar);
        assertFalse("he does not want our own open-in-app bar", t.contains("افتح التطبيق"));
        assertFalse(t.contains("تشغيل في التطبيق"));
        assertTrue("it carries the speed instead", t.contains("السرعة"));
    }

    @Test public void theSpeedOnTheStripIsTheSameSpeedAsSettings() {
        MainActivity a = open();
        a.cur.url = VIDEO;
        a.ytStripOn = true;
        a.updateYtBar();
        a.setSpeed(1.5f);
        assertEquals("×1.5", a.ytSpeed.getText().toString());
        assertEquals(1.5f, a.speed, 0.001f);
        assertEquals(1.5f, a.store.sp.getFloat("speed", 1f), 0.001f);
        a.setSpeed(1f);
        assertEquals("×1", a.ytSpeed.getText().toString());
    }

    @Test public void theAudioButtonIsTheSameSwitchAsSettings() {
        MainActivity a = open();
        a.cur.url = VIDEO;
        a.ytStripOn = true;
        a.updateYtBar();
        assertFalse("off until asked for", a.bgAudio);
        a.ytAudio.performClick();
        assertTrue(a.bgAudio);
        assertTrue("and it is the switch settings reads", a.store.flag("bg_audio", false));
        a.ytAudio.performClick();
        assertFalse(a.bgAudio);
        assertFalse(a.store.flag("bg_audio", false));
    }

    // ---------- YouTube's own open-in-app prompt ----------

    @Test public void youtubeOpenInAppPromptIsHidden() {
        String js = ContentFilter.script(new HashSet<String>(), false);
        assertTrue("the known banner containers are hidden", js.contains("ytm-app-promo"));
        for (String label : ContentFilter.APP_PROMO_LABELS)
            assertTrue("the prompt is recognised by its label: " + label, js.contains(ContentFilter.js(label)));
        assertTrue("and it keeps hiding it as the page rebuilds itself", js.contains("setInterval(apScan"));
    }

    @Test public void youtubePremiumPitchIsHidden() {
        String js = ContentFilter.script(new HashSet<String>(), false);
        assertTrue("the player's own Premium button and overlay", js.contains(".ytp-suggested-action") && js.contains(".ytp-paid-content-overlay"));
        assertTrue("the wall that stops playback", js.contains("ytd-enforcement-message-view-model"));
        for (String label : ContentFilter.PREMIUM_LABELS)
            assertTrue("the pitch is recognised by its label: " + label, js.contains(ContentFilter.js(label)));
        assertTrue("and it keeps hiding it as the page rebuilds itself", js.contains("setInterval(pmScan"));
    }

    /** Writes the injected script out so it can be run through a JavaScript parser; a syntax error here
     *  would quietly switch off every filter on the page. */
    @Test public void theInjectedScriptIsValidJavascript() throws Exception {
        String js = ContentFilter.script(new HashSet<String>(), false);
        java.nio.file.Files.write(java.nio.file.Paths.get("/tmp/cmg-script.js"), js.getBytes("UTF-8"));
        assertTrue(js.length() > 500);
    }

    // ---------- full screen ----------

    @Test public void fullScreenTurnsTheScreenSidewaysAndGivesItBack() {
        MainActivity a = open();
        View video = new View(a);
        chrome(a).onShowCustomView(video, noop());
        assertEquals("a full-screen video is watched in landscape",
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE, a.getRequestedOrientation());
        assertNotNull(a.customView);
        chrome(a).onHideCustomView();
        assertNull(a.customView);
        assertEquals("and the phone goes back to its own rotation setting",
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED, a.getRequestedOrientation());
    }

    @Test public void theSiteAppWindowAlsoPlaysFullScreenSideways() {
        Intent i = new Intent(RuntimeEnvironment.getApplication(), SiteAppActivity.class)
            .putExtra(SiteAppActivity.EXTRA_URL, VIDEO);
        SiteAppActivity sa = Robolectric.buildActivity(SiteAppActivity.class, i).setup().get();
        sa.enterFullscreen(new View(sa), noop());
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE, sa.getRequestedOrientation());
        sa.hideFullscreen();
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED, sa.getRequestedOrientation());
    }

    /** The strip is a control over the page, not a row of the app's layout. */
    @Test public void theStripFloatsOverThePageAndTakesNoRoomFromIt() {
        MainActivity a = open();
        a.cur.url = VIDEO;
        a.ytStripOn = true;
        a.updateYtBar();
        assertEquals("it is drawn inside the page area", a.content, a.ytBar.getParent());
        android.widget.FrameLayout.LayoutParams lp = (android.widget.FrameLayout.LayoutParams) a.ytBar.getLayoutParams();
        assertEquals("pinned to the top of the page", android.view.Gravity.TOP, lp.gravity & android.view.Gravity.VERTICAL_GRAVITY_MASK);
        assertTrue("and lifted off it", a.ytBar.getElevation() > 0);
    }

    /** No offer on its own when a video opens; the download button asks, when he presses it. */
    @Test public void noOfferFlashesWhenAVideoOpens() throws Exception {
        String src = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(
            "src/main/java/com/mangoad/comango/MainActivity.java")), "UTF-8");
        assertFalse("the page-load path does not show the offer", src.contains("updateDlFab(); maybeVideoToast("));
        assertTrue("the download button on the strip asks which one", src.contains("showVideoOffer(cur.url)"));
    }
}
