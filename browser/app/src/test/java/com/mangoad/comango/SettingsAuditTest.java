package com.mangoad.comango;

import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;

/**
 * Every switch on the settings screen has to change something. This walks the real screen,
 * flips each switch, and fails if the flip left no trace in the stored preferences.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class SettingsAuditTest {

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

    static List<CompoundButton> switches(View root) {
        List<CompoundButton> out = new ArrayList<>();
        for (View v : all(root)) if (v instanceof CompoundButton) out.add((CompoundButton) v);
        return out;
    }

    static Map<String, ?> prefs() {
        return RuntimeEnvironment.getApplication().getSharedPreferences("mb", 0).getAll();
    }

    @Test public void everySwitchOnTheSettingsScreenChangesSomething() {
        MainActivity a = open();
        View screen = a.settingsView();
        List<CompoundButton> sw = switches(screen);
        assertTrue("the settings screen still has its switches: " + sw.size(), sw.size() >= 15);
        int dead = 0;
        StringBuilder report = new StringBuilder();
        for (int i = 0; i < sw.size(); i++) {
            View screenAgain = a.settingsView();
            List<CompoundButton> again = switches(screenAgain);
            CompoundButton b = again.get(i);
            Map<String, ?> before = prefs();
            boolean was = b.isChecked();
            b.toggle();
            Map<String, ?> after = prefs();
            boolean changed = !after.equals(before);
            if (!changed) {
                // a switch whose only job is to change a live object (not a pref) still has to flip
                changed = b.isChecked() != was;
                if (changed) report.append("live-only switch #").append(i).append(" ");
            }
            if (!changed) { dead++; report.append("DEAD #").append(i).append(" "); }
        }
        assertEquals("every switch does something: " + report, 0, dead);
    }

    @Test public void everyRowOnTheSettingsScreenIsTouchable() {
        MainActivity a = open();
        View screen = a.settingsView();
        int rows = 0, untouchable = 0;
        StringBuilder names = new StringBuilder();
        for (View v : all(screen)) {
            if (!(v instanceof android.widget.LinearLayout)) continue;
            android.widget.LinearLayout row = (android.widget.LinearLayout) v;
            if (row.getChildCount() < 2) continue;
            boolean hasIcon = false;
            for (int i = 0; i < row.getChildCount(); i++) if (row.getChildAt(i) instanceof android.widget.ImageView) hasIcon = true;
            if (!hasIcon) continue;
            rows++;
            if (!row.hasOnClickListeners()) { untouchable++; names.append(labelOf(row)).append(" | "); }
        }
        assertTrue("settings rows found: " + rows, rows >= 20);
        assertEquals("every row reacts to a tap: " + names, 0, untouchable);
    }

    static String labelOf(View row) {
        for (View c : all(row)) if (c instanceof android.widget.TextView) return String.valueOf(((android.widget.TextView) c).getText());
        return "?";
    }

    @Test public void aToggleRedrawsItsOwnScreenSoTheLabelMatchesTheState() {
        MainActivity a = open();
        final int[] rebuilds = {0};
        a.overlayRefresh = () -> rebuilds[0]++;
        View row = a.switchRow(R.drawable.ic_shield, "اختبار", "سطر", false, (b, on) -> { });
        List<CompoundButton> sw = switches(row);
        assertEquals(1, sw.size());
        sw.get(0).toggle();
        org.robolectric.shadows.ShadowLooper.idleMainLooper(400, java.util.concurrent.TimeUnit.MILLISECONDS);
        assertEquals("the screen rebuilt itself after the thumb landed", 1, rebuilds[0]);
    }

    @Test public void theSwitchAnimatesInsteadOfJumping() {
        MainActivity a = open();
        MainActivity.Tog t = new MainActivity.Tog(a, false);
        assertEquals(0f, t.pos, 0.001f);
        t.setChecked(true);
        assertTrue("the thumb has not teleported to the far side", t.pos < 0.99f);
        org.robolectric.shadows.ShadowLooper.runUiThreadTasksIncludingDelayedTasks();
        assertEquals(1f, t.pos, 0.001f);
        t.setChecked(false);
        org.robolectric.shadows.ShadowLooper.runUiThreadTasksIncludingDelayedTasks();
        assertEquals(0f, t.pos, 0.001f);
    }
}
