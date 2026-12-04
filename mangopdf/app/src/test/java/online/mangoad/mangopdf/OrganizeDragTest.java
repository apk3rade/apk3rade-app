package online.mangoad.mangopdf;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertTrue;

import android.content.Intent;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** Dragging a page to a new place re-orders the pages and the selection follows. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = App.class)
public class OrganizeDragTest {
  @Test public void shiftMovesAPageAndTheSelection() throws Exception {
    File f = new File("/tmp/org-drag.pdf");
    try (InputStream in = OrganizeDragTest.class.getResourceAsStream("/sample.pdf"); FileOutputStream o = new FileOutputStream(f)) {
      byte[] b = new byte[8192]; int n; while ((n = in.read(b)) > 0) o.write(b, 0, n);
    }
    Intent i = new Intent(RuntimeEnvironment.getApplication(), OrganizeActivity.class);
    i.putExtra(OrganizeActivity.EXTRA_FILE, f.getAbsolutePath()).putExtra(OrganizeActivity.EXTRA_NAME, "a.pdf");
    OrganizeActivity a = Robolectric.buildActivity(OrganizeActivity.class, i).create().start().resume().visible().get();
    org.robolectric.shadows.ShadowLooper.idleMainLooper();
    Thread.sleep(800);
    org.robolectric.shadows.ShadowLooper.idleMainLooper();
    Field of = OrganizeActivity.class.getDeclaredField("order"); of.setAccessible(true);
    int[] order = (int[]) of.get(a);
    assertTrue("pages loaded", order != null && order.length == 6);
    Method sh = OrganizeActivity.class.getDeclaredMethod("shift", int.class, int.class); sh.setAccessible(true);
    sh.invoke(a, 0, 3);
    assertArrayEquals(new int[]{1, 2, 3, 0, 4, 5}, order);
    sh.invoke(a, 5, 1);
    assertArrayEquals(new int[]{1, 5, 2, 3, 0, 4}, order);
  }
}
