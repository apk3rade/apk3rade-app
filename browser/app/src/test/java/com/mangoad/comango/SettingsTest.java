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
}
