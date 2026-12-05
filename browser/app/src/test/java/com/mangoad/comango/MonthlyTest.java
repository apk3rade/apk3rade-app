package com.mangoad.comango;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;

/** The home panel: a real local tally for the month, and an estimate that says it is an estimate. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class MonthlyTest {

    static MainActivity open() {
        RuntimeEnvironment.getApplication().getSharedPreferences("mb", 0).edit().putInt("theme", 2).commit();
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    static String texts(View v) {
        StringBuilder b = new StringBuilder();
        List<View> all = new ArrayList<>();
        collect(v, all);
        for (View x : all) if (x instanceof TextView && ((TextView) x).getText() != null) b.append(((TextView) x).getText()).append('\n');
        return b.toString();
    }

    static void collect(View v, List<View> out) {
        out.add(v);
        if (v instanceof ViewGroup) { ViewGroup g = (ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out); }
    }

    @Test public void blockedRequestsAreCountedAndSurviveARestart() {
        MainActivity a = open();
        a.monthCount = 0;
        MainActivity.Tab t = a.newTab("https://news.example/story", false);
        t.url = "https://news.example/story";
        for (int i = 0; i < 7; i++) a.noteBlocked(t);
        assertEquals(7, a.monthCount);
        a.flushMonth();
        MainActivity b = open();
        assertEquals("the tally is read back on the next launch", 7, b.monthCount);
    }

    @Test public void aNewMonthStartsFromZero() {
        MainActivity a = open();
        a.store.sp.edit().putString("blk_m", "2020-01").putInt("blk_n", 999).apply();
        a.loadMonth();
        assertEquals(0, a.monthCount);
        a.flushMonth();
        assertEquals(MainActivity.monthKey(), a.store.sp.getString("blk_m", ""));
        assertEquals(0, a.store.sp.getInt("blk_n", -1));
    }

    @Test public void theTimeFigureIsAStatedEstimate() {
        assertEquals("ولا دقيقة", MainActivity.savedTime(0));
        assertEquals("أقل من دقيقة", MainActivity.savedTime(60));
        assertEquals("دقيقة واحدة", MainActivity.savedTime(1200));
        assertEquals("دقيقتين", MainActivity.savedTime(1200 * 2));
        assertEquals("10 دقائق", MainActivity.savedTime(1200 * 10));
        assertEquals("ساعتين", MainActivity.savedTime(1200 * 120));
        assertEquals("ساعة واحدة و30 دقيقة", MainActivity.savedTime(1200 * 90));
        assertEquals("the assumption is written down in the app", 50, MainActivity.MS_PER_BLOCKED);
    }

    @Test public void thePanelSaysEstimateAndExplainsTheAssumption() {
        MainActivity a = open();
        a.monthCount = 2400; // two minutes at the stated assumption
        View p = a.monthlyPanel(0xFF202122, 0xFF6B7785, 0xFFFFFFFF);
        String s = texts(p);
        assertTrue(s, s.contains("2,400"));
        assertTrue("the number is shown with its label: " + s, s.contains("إعلان ومتتبع"));
        assertTrue("the time is marked as an estimate: " + s, s.contains("(تقدير)"));
        assertTrue("and the assumption is named: " + s, s.contains("٥٠ مللي ثانية"));
        assertTrue("it says the count stays on the device: " + s, s.contains("مش بيتبعت"));
    }
}
