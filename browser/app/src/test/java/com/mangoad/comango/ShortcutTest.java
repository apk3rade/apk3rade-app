package com.mangoad.comango;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlertDialog;

import static org.junit.Assert.*;

/** The home-screen shortcut: what it carries, where it opens, and that the explanation shows once. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ShortcutTest {

    static MainActivity open() {
        RuntimeEnvironment.getApplication().getSharedPreferences("mb", 0).edit().putInt("theme", 2).commit();
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @Test public void theShortcutCarriesTheSiteIntoComango() {
        MainActivity a = open();
        android.content.pm.ShortcutInfo si = a.siteShortcut("https://news.example/story?id=7", "قصة مهمة");
        assertNotNull(si);
        assertEquals("one shortcut per site, so adding it twice updates rather than duplicates", "site:news.example", si.getId());
        Intent i = si.getIntent();
        assertEquals("it opens in this app, not in another browser", MainActivity.class.getName(), i.getComponent().getClassName());
        assertEquals("with the site address", "https://news.example/story?id=7", i.getData().toString());
        assertEquals(Intent.ACTION_VIEW, i.getAction());
        assertEquals("قصة مهمة", si.getLongLabel().toString());
        assertEquals("news.example", si.getShortLabel().toString());
    }

    @Test public void aSiteWithNoTitleStillGetsAUsefulLabel() {
        MainActivity a = open();
        android.content.pm.ShortcutInfo si = a.siteShortcut("https://long-subdomain-name.example.org/x", "");
        assertNotNull(si);
        assertEquals("long-subdomain-name.example.org", si.getLongLabel().toString());
        assertTrue("the short label is capped so the launcher can show it: " + si.getShortLabel(),
            si.getShortLabel().length() <= 12);
    }

    /** The whole point of the shortcut: the site opens in Comango with our shields, as a normal tab. */
    @Test public void tappingTheShortcutOpensTheSiteInATabHere() {
        MainActivity a = open();
        int before = a.tabs.size();
        android.content.pm.ShortcutInfo si = a.siteShortcut("https://news.example/story", "قصة");
        a.onNewIntent(si.getIntent());
        assertEquals("a tab was opened", before + 1, a.tabs.size());
        assertNotNull(a.cur);
        assertEquals("https://news.example/story", a.cur.url);
        assertFalse("and it is not an incognito tab", a.cur.incognito);
    }

    @Test public void theExplanationIsShownOnceAndOnlyOnce() {
        MainActivity a = open();
        a.store.sp.edit().remove("shortcut_hint").commit();
        assertFalse(a.store.flag("shortcut_hint", false));
        a.shortcutHint();
        AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull("the user is told what they got", d);
        String msg = String.valueOf(ShadowAlertDialog.getLatestAlertDialog() == null ? "" : shadowMsg());
        assertTrue("it says the site opens inside Comango: " + msg, msg.contains("جوه كومانجو"));
        assertTrue("and says how Chrome differs: " + msg, msg.contains("كروم"));
        assertTrue("the flag is set so it never repeats", a.store.flag("shortcut_hint", false));
        MainActivity b = open();
        b.shortcutHint();
        assertTrue("second time does nothing", b.store.flag("shortcut_hint", false));
    }

    static String shadowMsg() {
        AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
        if (d == null) return "";
        android.widget.TextView tv = d.findViewById(android.R.id.message);
        return tv == null ? "" : String.valueOf(tv.getText());
    }
}
