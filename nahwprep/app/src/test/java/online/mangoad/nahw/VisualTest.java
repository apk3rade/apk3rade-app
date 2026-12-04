package online.mangoad.nahw;

import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-w390dp-h844dp-xhdpi")
public class VisualTest {
  static int W = 780, H = 1688;

  static void shot(View v, String name) throws Exception {
    v.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
    v.layout(0, 0, W, H);
    Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
    b.eraseColor(MainActivity.BG);
    v.draw(new Canvas(b));
    File out = new File("/tmp/vis/" + name + ".png");
    out.getParentFile().mkdirs();
    try (FileOutputStream f = new FileOutputStream(out)) { b.compress(Bitmap.CompressFormat.PNG, 100, f); }
    System.out.println("VIS " + out.getAbsolutePath());
  }

  static void collect(View v, List<TextView> out) {
    if (v instanceof TextView) out.add((TextView) v);
    if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) collect(((ViewGroup) v).getChildAt(i), out);
  }

  static TextView find(MainActivity a, String startsWith) {
    List<TextView> l = new ArrayList<>();
    collect(a.root, l);
    for (TextView t : l) if (t.getText().toString().startsWith(startsWith)) return t;
    throw new AssertionError("no view: " + startsWith);
  }

  @Test public void dataIsSane() {
    MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
    assertEquals(64, a.all.size());
    for (Q q : a.all) {
      assertTrue(q.lesson >= 0 && q.lesson < Q.LESSONS.length);
      java.util.Set<String> s = new java.util.HashSet<>();
      s.add(q.right); for (String w : q.wrong) s.add(w);
      assertEquals("duplicate options in q" + q.id, 4, s.size());
    }
  }

  @Test public void flow() throws Exception {
    assumeTrue("true".equals(System.getProperty("vis")));
    MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
    shot(a.root, "1-home");
    a.startLesson(4);
    shot(a.root, "2-question");
    // tap a wrong option, if possible, to show feedback
    Q q = a.quiz.get(0);
    int wrongIdx = a.opts[0].equals(q.right) ? 1 : 0;
    a.root.findViewWithTag(null);
    List<TextView> l = new ArrayList<>();
    collect(a.root, l);
    for (TextView t : l) if (t.getText().toString().equals(a.opts[wrongIdx]) && t.hasOnClickListeners()) { t.performClick(); break; }
    shot(a.root, "3-wrong");
    a.startLesson(0);
    q = a.quiz.get(0);
    l.clear(); collect(a.root, l);
    for (TextView t : l) if (t.getText().toString().equals(q.right) && t.hasOnClickListeners()) { t.performClick(); break; }
    shot(a.root, "4-right");
    // finish quickly
    for (int i = 0; i < a.quiz.size(); i++) {
      Q c = a.quiz.get(a.pos);
      l.clear(); collect(a.root, l);
      for (TextView t : l) if (t.getText().toString().equals(c.right) && t.hasOnClickListeners()) { t.performClick(); break; }
      if (i == a.quiz.size() - 1) { a.result(); break; }
      a.pos++; a.question();
    }
    shot(a.root, "5-result");
    a.home();
    shot(a.root, "6-home-progress");
  }
}
