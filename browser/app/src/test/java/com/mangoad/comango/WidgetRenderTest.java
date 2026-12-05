package com.mangoad.comango;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/**
 * Renders the two new pieces so they can be looked at rather than imagined: the home-screen tile
 * (light and dark, as the widget itself builds it) and the offer that appears when a video opens.
 * Nothing here asserts pixels; it exists to produce the images.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w360dp-h780dp-xxhdpi")
public class WidgetRenderTest {

    static final String DIR = System.getProperty("render.dir", "/tmp/store");
    static final String VIDEO = "https://m.youtube.com/watch?v=dQw4w9WgXcQ";

    static Bitmap shot(View v, int w, int h) {
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        return b;
    }

    static void save(Bitmap b, String name) throws Exception {
        new File(DIR).mkdirs();
        try (FileOutputStream o = new FileOutputStream(new File(DIR, name + ".png"))) { b.compress(Bitmap.CompressFormat.PNG, 100, o); }
        b.recycle();
    }

    static View tile() {
        FrameLayout holder = new FrameLayout(RuntimeEnvironment.getApplication());
        View v = WidgetProvider.views(RuntimeEnvironment.getApplication()).apply(RuntimeEnvironment.getApplication(), holder);
        holder.addView(v);
        return holder;
    }

    @Test public void theTileInBothThemes() throws Exception {
        RuntimeEnvironment.setQualifiers("+notnight");
        save(shot(tile(), 700, 190), "widget-tile-light");
        RuntimeEnvironment.setQualifiers("+night");
        save(shot(tile(), 700, 190), "widget-tile-dark");
    }

    @Test public void theOfferOnAVideo() throws Exception {
        RuntimeEnvironment.setQualifiers("+night");
        RuntimeEnvironment.getApplication().getSharedPreferences("mb", 0).edit().putInt("theme", 2).commit();
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.maybeVideoToast(VIDEO);
        View pill = a.videoToast;
        pill.setAlpha(1f);   // it fades in on the phone; there is no animation clock here
        if (pill.getParent() instanceof android.view.ViewGroup) ((android.view.ViewGroup) pill.getParent()).removeView(pill);
        FrameLayout holder = new FrameLayout(a);
        holder.setBackgroundColor(Ds.bg());
        holder.addView(pill, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        save(shot(holder, 700, 150), "video-offer");
    }
}
