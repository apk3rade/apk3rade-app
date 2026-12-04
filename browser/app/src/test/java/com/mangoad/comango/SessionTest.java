package com.mangoad.comango;

import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;

/** Tabs survive a relaunch: the open http(s) tabs are saved on pause and reopened on the next start. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class SessionTest {

    static MainActivity open() {
        RuntimeEnvironment.getApplication().getSharedPreferences("mb", 0).edit().putInt("theme", 2).commit();
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    static MainActivity.Tab add(MainActivity a, String url, boolean incognito) {
        MainActivity.Tab t = a.newTab(url, incognito);
        t.url = url; t.title = url;
        return t;
    }

    @Test public void openTabsComeBackAfterARestart() {
        MainActivity a = open();
        assertEquals("a fresh install starts with the home tab", 1, a.tabs.size());
        add(a, "https://example.com/one", false);
        add(a, "https://example.com/two", false);
        add(a, "https://secret.example/incognito", true);
        a.saveSession();

        List<String[]> saved = a.store.list("session");
        assertEquals("only the two plain tabs are kept", 2, saved.size());
        assertEquals("https://example.com/one", saved.get(0)[1]);
        assertEquals("https://example.com/two", saved.get(1)[1]);

        MainActivity b = open();
        assertEquals("exactly the saved tabs reopen, no extra home tab", 2, b.tabs.size());
        assertEquals("https://example.com/one", b.tabs.get(0).url);
        assertEquals("https://example.com/two", b.tabs.get(1).url);
        for (MainActivity.Tab t : b.tabs) assertFalse("restored tabs are never incognito", t.incognito);
    }

    @Test public void restoringCanBeTurnedOff() {
        MainActivity a = open();
        add(a, "https://example.com/kept", false);
        a.saveSession();
        a.store.setFlag("restore", false);
        a.saveSession();
        assertEquals("switching it off clears what was saved", 0, a.store.list("session").size());

        MainActivity b = open();
        assertEquals("then the next launch is a single home tab", 1, b.tabs.size());
    }

    @Test public void sessionIsCappedAtEightTabs() {
        MainActivity a = open();
        for (int i = 0; i < 12; i++) add(a, "https://example.com/p" + i, false);
        a.saveSession();
        assertEquals(8, a.store.list("session").size());
    }
}
