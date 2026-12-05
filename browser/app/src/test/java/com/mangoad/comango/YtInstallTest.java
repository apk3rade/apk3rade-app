package com.mangoad.comango;

import android.content.Intent;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;

/**
 * YouTube Comango: the icon opens straight into YouTube with no browser chrome, and the install
 * prompt is offered once, not every visit.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class YtInstallTest {

    @Test public void theIconOpensWithoutTheBrowserBar() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class,
            new Intent(Intent.ACTION_VIEW).putExtra("yt_mode", true)).setup().get();
        assertTrue(a.ytMode);
        assertEquals("the address pill is gone", View.GONE, a.pill.getVisibility());
        assertEquals("no tab button either", View.GONE, a.tabsBtn.getVisibility());
    }

    @Test public void anOrdinaryLaunchKeepsTheBrowserBar() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        assertFalse(a.ytMode);
        assertNotEquals(View.GONE, a.pill.getVisibility());
    }

    @Test public void thePromptIsOfferedOnce() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        assertFalse("nothing asked yet", a.store.flag("yt_install_asked", false));
        a.maybeYtInstallPrompt(false);
        assertTrue("asked, and remembered", a.store.flag("yt_install_asked", false));
        a.maybeYtInstallPrompt(false);   // a second visit must stay quiet
        assertTrue(a.store.flag("yt_install_asked", false));
    }
}
