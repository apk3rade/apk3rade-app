package com.mangoad.comango;

import android.content.res.Configuration;

import java.util.HashSet;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;

/**
 * The two bars that stand in for the app's chrome on YouTube: YouTube's own colours, sizes and
 * states, in both themes, and they follow the system when it flips while the page is open.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w360dp-h780dp-xxhdpi")
public class YtBarsTest {

    static final int DARK_BG = 0xFF0F0F0F, DARK_FG = 0xFFFFFFFF, DARK_IDLE = 0xFFAAAAAA;
    static final int LIGHT_BG = 0xFFFFFFFF, LIGHT_FG = 0xFF0F0F0F, LIGHT_IDLE = 0xFF606060;

    /** theme 0 = follow the system, 1 = light, 2 = dark. */
    static MainActivity open(int theme) {
        RuntimeEnvironment.getApplication().getSharedPreferences("mb", 0).edit()
            .putInt("theme", theme).putBoolean("noreels", false).putInt("yt_version", 0).commit();
        Ds.noAnim = true; Ds.variant = 2; Ds.pal = 3; Ds.homeStyle = 0; Ds.mark = 4;
        YtSkin.pageDark = -1;
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    static Configuration night(boolean dark) {
        Configuration c = new Configuration(RuntimeEnvironment.getApplication().getResources().getConfiguration());
        c.uiMode = (c.uiMode & ~Configuration.UI_MODE_NIGHT_MASK)
            | (dark ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO);
        return c;
    }

    static int px(MainActivity a, int dp) { return Math.round(a.getResources().getDisplayMetrics().density * dp); }

    static TextView label(MainActivity a, int i) {
        return (TextView) ((ViewGroup) a.ytNavItems.get(i)).getChildAt(1);
    }

    static ImageView glyph(MainActivity a, int i) {
        return (ImageView) ((ViewGroup) a.ytNavItems.get(i)).getChildAt(0);
    }

    @Test public void darkTakesYouTubesDarkPalette() {
        MainActivity a = open(2);
        a.cur.url = "https://m.youtube.com/";
        a.updateYtNav();
        assertEquals(DARK_BG, ((ColorDrawable) a.ytNav.getBackground()).getColor());
        assertEquals("the tab you are on", DARK_FG, label(a, 0).getCurrentTextColor());
        assertEquals("every tab you are not on", DARK_IDLE, label(a, 3).getCurrentTextColor());
        assertEquals(DARK_BG, ((ColorDrawable) a.ytTop.getBackground()).getColor());
    }

    @Test public void lightTakesYouTubesLightPalette() {
        MainActivity a = open(1);
        a.cur.url = "https://m.youtube.com/";
        a.updateYtNav();
        assertEquals(LIGHT_BG, ((ColorDrawable) a.ytNav.getBackground()).getColor());
        assertEquals(LIGHT_FG, label(a, 0).getCurrentTextColor());
        assertEquals(LIGHT_IDLE, label(a, 3).getCurrentTextColor());
        assertEquals(LIGHT_BG, ((ColorDrawable) a.ytTop.getBackground()).getColor());
    }

    @Test public void theBarsAreYouTubesSizes() {
        MainActivity a = open(2);
        a.cur.url = "https://m.youtube.com/";
        a.updateYtNav();
        a.root.measure(View.MeasureSpec.makeMeasureSpec(px(a, 360), View.MeasureSpec.EXACTLY),
                       View.MeasureSpec.makeMeasureSpec(px(a, 780), View.MeasureSpec.EXACTLY));
        a.root.layout(0, 0, px(a, 360), px(a, 780));
        assertEquals("a 56dp bottom bar", px(a, 56), a.ytNav.getHeight());
        assertEquals("a 48dp top bar", px(a, 48), a.ytTop.getHeight());
        assertEquals("24dp glyphs", px(a, 24), glyph(a, 0).getWidth());
        assertEquals("24dp glyphs", px(a, 24), glyph(a, 0).getHeight());
        assertEquals("one hairline between the page and the bar", px(a, 1), a.ytNavLine.getHeight());
        assertEquals("the label is 10sp, YouTube's size", 10f, label(a, 0).getTextSize() / a.getResources().getDisplayMetrics().scaledDensity, 0.35f);
        assertFalse("the label is not bold", label(a, 0).getTypeface().isBold());
    }

    @Test public void theBarIsFlatWithOneHairlineNotABoxedBorder() {
        MainActivity a = open(2);
        a.cur.url = "https://m.youtube.com/";
        a.updateYtNav();
        assertTrue("the surface is a plain fill", a.ytNav.getBackground() instanceof ColorDrawable);
        assertEquals("YouTube's dark hairline", 0xFF272727, ((ColorDrawable) a.ytNavLine.getBackground()).getColor());
        MainActivity b = open(0);
        b.cur.url = "https://m.youtube.com/";
        b.updateYtNav();
        b.onConfigurationChanged(night(false));
        assertEquals("and YouTube's light one", 0xFFE5E5E5, ((ColorDrawable) b.ytNavLine.getBackground()).getColor());
    }

    @Test public void theBarsFollowTheSystemWithoutARestart() {
        MainActivity a = open(0);
        a.cur.url = "https://m.youtube.com/";
        a.updateYtNav();
        a.onConfigurationChanged(night(true));
        assertTrue("the system went dark", Ds.dark);
        assertEquals(DARK_BG, ((ColorDrawable) a.ytNav.getBackground()).getColor());
        assertEquals(DARK_FG, label(a, 0).getCurrentTextColor());
        a.onConfigurationChanged(night(false));
        assertFalse("and back", Ds.dark);
        assertEquals(LIGHT_BG, ((ColorDrawable) a.ytNav.getBackground()).getColor());
        assertEquals(LIGHT_FG, label(a, 0).getCurrentTextColor());
        assertEquals("the page is not rebuilt, so it keeps its place", 5, a.ytNavItems.size());
    }

    @Test public void theBarsFollowThePagesOwnThemeNotThePhones() {
        MainActivity a = open(2);          // the phone is in dark mode
        a.cur.url = "https://m.youtube.com/";
        a.updateYtNav();
        assertEquals("dark bars while the page has not said anything", DARK_BG, ((ColorDrawable) a.ytNav.getBackground()).getColor());
        YtSkin.pageDark = 0;               // the account's YouTube theme is light
        a.skinYtBars();
        assertEquals("a light page gets light bars, whatever the phone is set to",
            LIGHT_BG, ((ColorDrawable) a.ytNav.getBackground()).getColor());
        assertEquals(LIGHT_FG, label(a, 0).getCurrentTextColor());
        YtSkin.pageDark = -1;
    }

    @Test public void thePageIsAskedWhichThemeItIsIn() {
        assertTrue("the reading is a colour, not an attribute name that can change",
            ContentFilter.YT_BG_JS.contains("getComputedStyle") && ContentFilter.YT_BG_JS.contains("0.2126"));
        assertTrue("and it answers dark, light, or nothing yet", ContentFilter.YT_BG_JS.contains("return l<0.5?'1':'0'"));
    }

    @Test public void theSystemStatusBarTakesYouTubesSurfaceOnYouTube() {
        MainActivity a = open(2);
        a.cur.url = "https://m.youtube.com/";
        a.updateYtNav();
        a.applySystemBars();
        assertEquals(DARK_BG, a.getWindow().getStatusBarColor());
        a.cur.url = "https://example.com/";
        a.updateYtNav();
        a.applySystemBars();
        assertEquals("on another site the app's own background is back", Ds.bg(), a.getWindow().getStatusBarColor());
    }

    @Test public void theTopBarKeepsItsActionsAndNoLogo() {
        MainActivity a = open(2);
        int icons = 0;
        for (int i = 0; i < a.ytTop.getChildCount(); i++) if (a.ytTop.getChildAt(i) instanceof ImageView) icons++;
        assertEquals("back, search, the menu and the account: nothing else", 4, icons);
        assertEquals("and no brand mark is copied into it: the search box and the gap make up the rest",
            6, a.ytTop.getChildCount());
    }

    @Test public void bothBarsSlideAwayTogetherAndComeBack() {
        MainActivity a = open(2);
        Ds.noAnim = true;
        a.cur.url = "https://m.youtube.com/";
        a.updateYtNav();
        assertEquals("they start on screen", 0f, a.ytTop.getTranslationY(), 0.01f);
        a.onPageScroll(600, 500);
        assertTrue("scrolling down puts them away", a.ytBarsHidden);
        assertTrue("the top bar leaves upwards", a.ytTop.getTranslationY() < 0);
        assertTrue("the bottom bar leaves downwards", a.ytNav.getTranslationY() > 0);
        a.onPageScroll(400, 500);
        assertFalse("scrolling up brings them back", a.ytBarsHidden);
        assertEquals(0f, a.ytTop.getTranslationY(), 0.01f);
        assertEquals(0f, a.ytNav.getTranslationY(), 0.01f);
    }

    /** Two YouTube versions, and the switch is a stored setting, not a side effect of how the app opened. */
    @Test public void theBrowserBarFollowsTheChosenYouTubeVersion() {
        MainActivity a = open(2);
        a.cur.url = "https://m.youtube.com/";
        a.ytVersion = 1;
        a.updateYtNav();
        assertEquals("the app version draws no browser bar over YouTube", View.GONE, a.topBar.getVisibility());
        a.ytVersion = 0;
        a.updateYtNav();
        assertEquals("the browser version keeps it", View.VISIBLE, a.topBar.getVisibility());
        a.cur.url = "https://example.com/";
        a.updateYtNav();
        assertEquals("and every other site has it either way", View.VISIBLE, a.topBar.getVisibility());
    }

    @Test public void theVersionSurvivesARestart() {
        MainActivity a = open(2);
        a.setYtVersion(0);
        assertEquals(0, a.store.sp.getInt("yt_version", -1));
        a.setYtVersion(1);
        assertEquals(1, a.store.sp.getInt("yt_version", -1));
    }

    /** Shorts gets the whole frame: our bottom bar would sit over the picture. */
    @Test public void shortsGetsTheWholeScreenAndTheBarComesBackAfterIt() {
        MainActivity a = open(2);
        a.cur.url = "https://m.youtube.com/shorts/abc123";
        a.updateYtNav();
        assertEquals("no bottom bar over Shorts", View.GONE, a.ytNav.getVisibility());
        assertEquals(View.GONE, a.ytNavLine.getVisibility());
        a.cur.url = "https://m.youtube.com/watch?v=dQw4w9WgXcQ";
        a.updateYtNav();
        assertEquals("and it is back on a normal video", View.VISIBLE, a.ytNav.getVisibility());
    }

    /** The app version: YouTube's own header and nav are the whole screen, nothing of ours over them. */
    @Test public void theAppVersionDrawsNoneOfOurChrome() {
        MainActivity a = open(2);
        a.cur.url = "https://m.youtube.com/watch?v=dQw4w9WgXcQ";
        a.ytVersion = 1;
        a.updateYtNav();
        assertEquals("no top bar of ours", View.GONE, a.ytTop.getVisibility());
        assertEquals("no bottom bar of ours", View.GONE, a.ytNav.getVisibility());
        assertEquals("no browser bar", View.GONE, a.topBar.getVisibility());
        assertEquals("and the video strip stays away too", View.GONE, a.ytBar.getVisibility());
        assertEquals("the one thing of ours is the dot", View.VISIBLE, a.ytHandle.getVisibility());
    }

    @Test public void theDotIsTheWayToTheMenuAndOutAndTakesNoRoom() {
        MainActivity a = open(2);
        a.cur.url = "https://m.youtube.com/";
        a.ytVersion = 1;
        a.updateYtNav();
        assertEquals("it floats over the page", a.content, a.ytHandle.getParent());
        android.widget.FrameLayout.LayoutParams lp = (android.widget.FrameLayout.LayoutParams) a.ytHandle.getLayoutParams();
        assertEquals("on the left edge, where YouTube puts none of its own controls",
            Gravity.LEFT, lp.gravity & Gravity.HORIZONTAL_GRAVITY_MASK);
        assertTrue("and it is small", lp.width <= a.dp(40));
        assertTrue("a tap opens our menu", a.ytHandle.hasOnClickListeners());
        assertTrue("a long press is the way out", a.ytHandle.isLongClickable());
    }

    @Test public void theDotStandsAsideWhileThePageScrolls() {
        MainActivity a = open(2);
        a.cur.url = "https://m.youtube.com/";
        a.ytVersion = 1;
        a.updateYtNav();
        a.onPageScroll(600, 500);
        assertEquals("a scrolling finger is never caught by the dot", View.INVISIBLE, a.ytHandle.getVisibility());
    }

    @Test public void theAppVersionGivesYouTubeItsOwnHeaderBack() {
        String browser = ContentFilter.script(new java.util.HashSet<>(), false, false);
        String app = ContentFilter.script(new java.util.HashSet<>(), false, true);
        assertTrue("the browser version runs with our chrome", browser.contains("var APP=false"));
        assertTrue("and hides their header and makes room for ours",
            browser.contains("(APP?'':'ytm-header") && browser.contains("(APP?'':'ytm-app{padding-top:48px"));
        assertTrue("the app version runs with none of our chrome", app.contains("var APP=true"));
        assertTrue("so their header is left alone", app.contains("(APP?'':'ytm-header"));
        assertTrue("and no padding of ours is reserved", app.contains("(APP?'':'ytm-app{padding-top:48px"));
    }

    @Test public void aSmallScrollDoesNotFlickerTheBars() {
        MainActivity a = open(2);
        Ds.noAnim = true;
        a.cur.url = "https://m.youtube.com/";
        a.updateYtNav();
        a.onPageScroll(104, 100);
        assertFalse("a four pixel move is not a scroll", a.ytBarsHidden);
    }

    @Test public void theBarsStandOverThePageSoNothingJumpsWhenTheyLeave() {
        MainActivity a = open(2);
        a.cur.url = "https://m.youtube.com/";
        a.updateYtNav();
        assertEquals("the top bar is drawn over the page", a.content, a.ytTop.getParent());
        assertEquals("and so is the bottom one", a.content, a.ytNav.getParent());
        String js = ContentFilter.script(new HashSet<String>(), false);
        assertTrue("the page keeps room for the top bar in its own scrolling padding",
            js.contains("ytm-app{padding-top:48px!important"));
        assertTrue("and room for the bottom bar everywhere except Shorts, which is full screen",
            js.contains("location.pathname.indexOf('/shorts/')===0?'0px':'56px'"));
    }
}
