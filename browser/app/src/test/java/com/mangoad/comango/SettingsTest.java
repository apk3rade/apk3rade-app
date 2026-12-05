package com.mangoad.comango;

import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlertDialog;

import static org.junit.Assert.*;

/** Every control on the settings screen must survive being tapped, and its switch must stick. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class SettingsTest {

    static MainActivity open() {
        RuntimeEnvironment.getApplication().getSharedPreferences("mb", 0).edit().putInt("theme", 2).commit();
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    static void collect(View v, List<View> out) {
        out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    /** A stable name for a control: the first text inside it, or inside its parent row. */
    static String name(View v) {
        String t = textIn(v);
        if (t != null) return t;
        if (v.getParent() instanceof ViewGroup) {
            String p = textIn((View) v.getParent());
            if (p != null) return p;
        }
        return v.getClass().getSimpleName() + "@" + System.identityHashCode(v);
    }

    static String textIn(View v) {
        if (v instanceof TextView && ((TextView) v).getText() != null) {
            String s = ((TextView) v).getText().toString().trim();
            if (!s.isEmpty()) return s;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                String s = textIn(g.getChildAt(i));
                if (s != null) return s;
            }
        }
        return null;
    }

    @Test public void everySettingsControlSurvivesBeingTapped() {
        MainActivity a = open();
        a.showSettings();
        Set<String> done = new HashSet<>();
        List<String> fails = new ArrayList<>();
        for (int round = 0; round < 300; round++) {
            if (a.overlay == null) { a.showSettings(); }
            List<View> all = new ArrayList<>();
            collect(a.overlay, all);
            View target = null;
            for (View v : all) {
                if (!v.isClickable() && !(v instanceof CompoundButton)) continue;
                if (!v.isEnabled()) continue;
                String k = name(v);
                if (done.contains(k)) continue;
                done.add(k);
                target = v;
                break;
            }
            if (target == null) break;
            String label = name(target);
            try {
                if (target instanceof CompoundButton) ((CompoundButton) target).setChecked(!((CompoundButton) target).isChecked());
                else target.performClick();
            } catch (Throwable t) {
                fails.add(label + " → " + t);
            }
            android.app.AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
            if (d != null && d.isShowing()) d.dismiss();
        }
        assertTrue("the sweep actually exercised the screen (" + done.size() + " controls)", done.size() >= 20);
        assertTrue("controls that threw: " + fails, fails.isEmpty());
        assertTrue("settings screen is still standing", a.overlay != null);
    }

    @Test public void aboutScreenShowsTheRealVersion() {
        MainActivity a = open();
        String ver = a.versionName();
        assertNotNull(ver);
        assertFalse("the package carries a version", ver.isEmpty());
        List<View> all = new ArrayList<>();
        collect(a.aboutView(), all);
        boolean seen = false;
        for (View v : all) if (v instanceof TextView) {
            String t = String.valueOf(((TextView) v).getText());
            if (t.contains("الإصدار")) { seen = true; assertTrue("about shows " + ver, t.contains(ver)); }
        }
        assertTrue("about screen has a version line", seen);
    }

    @Test public void aDeadRendererReopensThePageInANewTab() {
        MainActivity a = open();
        MainActivity.Tab t = a.newTab("https://example.com/dead", false);
        t.url = "https://example.com/dead";
        int before = a.tabs.size();
        a.handleRendererGone(t);
        assertFalse("the dead tab is gone", a.tabs.contains(t));
        assertEquals("the tab count is unchanged", before, a.tabs.size());
        boolean reopened = false;
        for (MainActivity.Tab x : a.tabs) if ("https://example.com/dead".equals(x.url)) reopened = true;
        assertTrue("the page was reopened", reopened);
    }

    @Test public void findBarCountsMatches() {
        MainActivity a = open();
        a.setFindCount(17, 2);
        assertEquals("3/17", a.findCount.getText().toString());
        a.setFindCount(1, 0);
        assertEquals("1/1", a.findCount.getText().toString());
        a.findBox.setText("");
        a.setFindCount(0, -1);
        assertEquals("no word shown while the box is empty", "", a.findCount.getText().toString());
        a.findBox.setText("مانجو");
        a.setFindCount(0, -1);
        assertEquals("مفيش", a.findCount.getText().toString());
    }

    @Test public void switchesWriteTheirSetting() {
        MainActivity a = open();
        a.showSettings();
        List<View> all = new ArrayList<>();
        collect(a.overlay, all);
        for (View v : all) {
            if (!(v instanceof CompoundButton)) continue;
            String label = name(v);
            if (!label.contains("JavaScript")) continue;
            CompoundButton sw = (CompoundButton) v;
            boolean was = a.store.flag("js", true);
            sw.setChecked(!was);
            assertEquals("JavaScript switch is saved", !was, a.store.flag("js", true));
            return;
        }
        fail("JavaScript switch not found on the settings screen");
    }

    @Test public void theTabRestoreSwitchClearsTheSavedSession() {
        MainActivity a = open();
        MainActivity.Tab t = a.newTab("https://example.com/x", false);
        t.url = "https://example.com/x";
        a.saveSession();
        assertEquals(1, a.store.list("session").size());
        a.showSettings();
        List<View> all = new ArrayList<>();
        collect(a.overlay, all);
        for (View v : all) {
            if (v instanceof CompoundButton && name(v).contains("استعادة التبويبات")) {
                ((CompoundButton) v).setChecked(false);
                assertEquals("saved session is dropped when restore is switched off", 0, a.store.list("session").size());
                assertFalse(a.store.flag("restore", true));
                return;
            }
        }
        fail("restore switch not found");
    }

    static void texts(View v, StringBuilder b) {
        if (v instanceof TextView) b.append(((TextView) v).getText()).append('\n');
        if (v instanceof ViewGroup) { ViewGroup g = (ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) texts(g.getChildAt(i), b); }
    }

    /** The settings row used to hardcode 0.4.0 while the build was already past it. */
    @Test public void theSettingsRowShowsTheRealVersion() {
        MainActivity a = open();
        a.showSettings();
        StringBuilder b = new StringBuilder();
        texts(a.overlay, b);
        String s = b.toString();
        assertTrue("settings row carries the version the package carries: " + s,
            s.contains("الإصدار " + a.versionName() + " • التراخيص"));
        assertFalse("no stale hardcoded version: " + s, s.contains("الإصدار 0.4.0"));
    }

    /** GPLv3 requires an offer of the source, and the offer has to say how and for how long. */
    @Test public void theAboutScreenOffersTheSource() {
        MainActivity a = open();
        StringBuilder b = new StringBuilder();
        texts(a.aboutView(), b);
        String s = b.toString();
        assertTrue("about shows the real version: " + s, s.contains("الإصدار " + a.versionName()));
        assertTrue("the source offer is there: " + s, s.contains("الكود المصدري الكامل متاح مجانًا عند الطلب"));
        assertTrue("the offer names its term: " + s, s.contains("٣ سنوات من تاريخ الإصدار"));
    }

    @Test public void theBasePaletteSlotStillReturnsAColour() {
        int was = Ds.pal;
        try {
            Ds.pal = 0;
            Ds.dark = true;
            assertNotEquals(0, Ds.text());
            Ds.dark = false;
            assertNotEquals(0, Ds.text());
        } finally {
            Ds.pal = was;
        }
    }
}
