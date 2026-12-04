package online.mangoad.mangopdf;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.android.controller.ActivityController;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/**
 * Weight check in the harness: cold activity creation, heap footprint and engine work.
 * JVM proxies, not device numbers: they catch regressions and give a floor, nothing more.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = App.class)
public class PerfTest {

  private static long usedMb() { return (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / (1024 * 1024); }

  @Test public void report() throws Exception {
    RuntimeEnvironment.setQualifiers("w390dp-h844dp-xxhdpi");
    Theme.setMode(RuntimeEnvironment.getApplication(), 1);

    // ---- theme + font load (runs at process start in App.onCreate)
    Theme.loaded = false;
    long t0 = System.nanoTime();
    Theme.apply(RuntimeEnvironment.getApplication());
    long themeMs = (System.nanoTime() - t0) / 1000000;

    // ---- cold home screen creation, best of 3
    long best = Long.MAX_VALUE;
    long heapBefore = 0, heapAfter = 0;
    for (int i = 0; i < 3; i++) {
      if (i == 2) { System.gc(); heapBefore = usedMb(); }
      long t = System.nanoTime();
      ActivityController<MainActivity> c = Robolectric.buildActivity(MainActivity.class).create().start().resume().visible();
      long ms = (System.nanoTime() - t) / 1000000;
      if (i == 2) heapAfter = usedMb();
      best = Math.min(best, ms);
      c.pause().stop().destroy();
    }

    // ---- document engine: open + read a 6-page Arabic PDF
    File f = new File("/tmp/perf-sample.pdf");
    try (InputStream in = PerfTest.class.getResourceAsStream("/sample.pdf"); FileOutputStream out = new FileOutputStream(f)) {
      byte[] b = new byte[8192];
      int n;
      while ((n = in.read(b)) > 0) out.write(b, 0, n);
    }
    long bestMeta = Long.MAX_VALUE, bestText = Long.MAX_VALUE;
    for (int i = 0; i < 3; i++) {
      long t = System.nanoTime();
      Doc.Meta m = Doc.meta(f, null);
      bestMeta = Math.min(bestMeta, (System.nanoTime() - t) / 1000000);
      t = System.nanoTime();
      String[] tx = Doc.texts(f, null);
      bestText = Math.min(bestText, (System.nanoTime() - t) / 1000000);
    }

    System.out.println("PERF theme+fonts " + themeMs + " ms");
    System.out.println("PERF home cold create best " + best + " ms");
    System.out.println("PERF heap after home " + heapAfter + " MB (delta " + (heapAfter - heapBefore) + ")");
    System.out.println("PERF doc meta best " + bestMeta + " ms, 6-page text extract best " + bestText + " ms");
  }
}
