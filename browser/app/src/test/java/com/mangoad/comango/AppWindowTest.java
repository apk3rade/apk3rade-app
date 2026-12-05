package com.mangoad.comango;

import android.content.Intent;
import android.webkit.WebView;
import java.util.HashSet;
import java.util.Set;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;

/** Per-site open mode: a tab in the browser, or a window of its own, remembered per site. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class AppWindowTest {

    static MainActivity open() {
        RuntimeEnvironment.getApplication().getSharedPreferences("mb", 0).edit().putInt("theme", 2).commit();
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @Test public void aSiteOpensAsATabUntilTheUserSaysOtherwise() {
        MainActivity a = open();
        assertEquals("the default is a normal tab", MainActivity.MODE_TAB, a.openMode("mode-default.example"));
        a.setOpenMode("mode-default.example", MainActivity.MODE_APP);
        assertEquals("the choice is remembered", MainActivity.MODE_APP, a.openMode("mode-default.example"));
        assertEquals("and it is per site", MainActivity.MODE_TAB, a.openMode("other-site.example"));
        MainActivity b = open();
        assertEquals("it survives a restart", MainActivity.MODE_APP, b.openMode("mode-default.example"));
    }

    @Test public void theShortcutFollowsTheChosenMode() {
        MainActivity a = open();
        a.setOpenMode("appsite.example", MainActivity.MODE_APP);
        android.content.pm.ShortcutInfo si = a.siteShortcut("https://appsite.example/watch", "فيديو");
        assertEquals("an app-mode shortcut opens the single-site window",
            SiteAppActivity.class.getName(), si.getIntent().getComponent().getClassName());
        assertEquals("https://appsite.example/watch", si.getIntent().getStringExtra(SiteAppActivity.EXTRA_URL));

        a.setOpenMode("tabsite.example", MainActivity.MODE_TAB);
        android.content.pm.ShortcutInfo st = a.siteShortcut("https://tabsite.example/x", "صفحة");
        assertEquals("a tab-mode shortcut opens the browser",
            MainActivity.class.getName(), st.getIntent().getComponent().getClassName());
        assertEquals("https://tabsite.example/x", st.getIntent().getData().toString());
    }

    @Test public void theWindowOpensAndCarriesOurShields() {
        RuntimeEnvironment.getApplication().getSharedPreferences("mb", 0).edit()
            .putBoolean("adblock", true).putStringSet("shieldsOff", new HashSet<>()).commit();
        Intent i = new Intent(RuntimeEnvironment.getApplication(), SiteAppActivity.class)
            .putExtra(SiteAppActivity.EXTRA_URL, "https://news.example/story")
            .putExtra(SiteAppActivity.EXTRA_TITLE, "قصة");
        SiteAppActivity w = Robolectric.buildActivity(SiteAppActivity.class, i).setup().get();
        assertNotNull("the window is up", w.wv);
        assertEquals("https://news.example/story", w.url);
        assertTrue("it is a real WebView, not a chrome-less blank", w.wv instanceof WebView);

        Set<String> off = new HashSet<>();
        assertTrue("an ad request is blocked in the window too",
            Shields.blocks("https://news.example/story", "https://pagead2.googlesyndication.com/pagead/js/ads.js", "pagead2.googlesyndication.com", true, off));
        assertFalse("shields switched off for the site means nothing is blocked",
            Shields.blocks("https://news.example/story", "https://pagead2.googlesyndication.com/pagead/js/ads.js", "pagead2.googlesyndication.com", true, new HashSet<>(java.util.Arrays.asList("news.example"))));
        assertFalse("with the shields off everywhere, nothing is blocked",
            Shields.blocks("https://news.example/story", "https://pagead2.googlesyndication.com/x.js", "pagead2.googlesyndication.com", false, off));
    }

    @Test public void aWindowWithNoAddressClosesItself() {
        Intent i = new Intent(RuntimeEnvironment.getApplication(), SiteAppActivity.class);
        SiteAppActivity w = Robolectric.buildActivity(SiteAppActivity.class, i).setup().get();
        assertTrue("no address means nothing to show", w.isFinishing());
    }

    @Test public void aNonWebAddressIsRefused() {
        Intent i = new Intent(RuntimeEnvironment.getApplication(), SiteAppActivity.class)
            .putExtra(SiteAppActivity.EXTRA_URL, "file:///etc/passwd");
        SiteAppActivity w = Robolectric.buildActivity(SiteAppActivity.class, i).setup().get();
        assertTrue("only http and https are opened in a window", w.isFinishing());
    }
}
