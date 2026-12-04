package online.mangoad.mangopdf;

import static org.junit.Assume.assumeTrue;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/** Renders the real screens to PNG files for inspection. Run with -Dvis=true. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, application = App.class, qualifiers = "w390dp-h844dp-xhdpi")
public class VisualTest {
  static final int W = 780, H = 1688;

  static void settle(int ms) {
    for (int i = 0; i < ms / 100; i++) {
      ShadowLooper.idleMainLooper();
      try { Thread.sleep(100); } catch (InterruptedException e) { }
    }
    ShadowLooper.idleMainLooper();
  }

  static void shot(View v, String name) throws Exception {
    v.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
    v.layout(0, 0, W, H);
    Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
    b.eraseColor(Theme.bg);
    v.draw(new Canvas(b));
    File out = new File("/tmp/vis/" + name + ".png");
    out.getParentFile().mkdirs();
    try (FileOutputStream f = new FileOutputStream(out)) { b.compress(Bitmap.CompressFormat.PNG, 100, f); }
    System.out.println("VIS " + out.getAbsolutePath() + " " + out.length());
  }

  static File asset(String name, String dest) throws Exception {
    File f = new File(dest);
    f.getParentFile().mkdirs();
    try (InputStream in = VisualTest.class.getResourceAsStream("/" + name); OutputStream out = new FileOutputStream(f)) {
      byte[] b = new byte[8192];
      int n;
      while ((n = in.read(b)) > 0) out.write(b, 0, n);
    }
    return f;
  }

  /** A stand-in page image: the viewer's layout and drawing are what this checks, not PDF rasterising. */
  static Bitmap fakePage(String title, int n) {
    Bitmap b = Bitmap.createBitmap(780, 1104, Bitmap.Config.ARGB_8888);
    Canvas c = new Canvas(b);
    c.drawColor(0xFFFFFFFF);
    android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    p.setColor(0xFFE1622B);
    c.drawRect(60, 60, 720, 96, p);
    p.setColor(0xFF1A1512);
    p.setTypeface(Theme.face(700));
    p.setTextSize(38);
    c.drawText(title, 60, 190, p);
    p.setTypeface(Theme.face(400));
    p.setTextSize(22);
    p.setColor(0xFF5A5148);
    for (int i = 0; i < 14; i++) c.drawText("سطر تجريبي من نص الصفحة رقم " + n + " للتحقق من العرض", 60, 260 + i * 46, p);
    return b;
  }

  @Test public void screens() throws Exception {
    assumeTrue("true".equals(System.getProperty("vis")));
    File dir = new File("/tmp/vis");
    dir.mkdirs();
    File pdf = asset("sample.pdf", "/tmp/vis/sample.pdf");
    File second = asset("second.pdf", "/tmp/vis/second.pdf");
    asset("thumb76.png", "/tmp/vis/thumb76.png");
    asset("thumb96.png", "/tmp/vis/thumb96.png");

    String uri1 = android.net.Uri.fromFile(pdf).toString(), uri2 = android.net.Uri.fromFile(second).toString();
    Files.work(RuntimeEnvironment.getApplication());
    Files.copy(pdf, new File(Files.work(RuntimeEnvironment.getApplication()), Files.hash(uri1) + ".pdf"));
    Files.copy(second, new File(Files.work(RuntimeEnvironment.getApplication()), Files.hash(uri2) + ".pdf"));
    for (String u : new String[]{uri1, uri2}) {
      String id = Files.hash(u);
      Files.thumbs(RuntimeEnvironment.getApplication());
      Files.copy(new File("/tmp/vis/thumb76.png"), new File(Files.thumbs(RuntimeEnvironment.getApplication()), id + "-0-76.png"));
      Files.copy(new File("/tmp/vis/thumb96.png"), new File(Files.thumbs(RuntimeEnvironment.getApplication()), id + "-0-96.png"));
    }
    Recents.Item a = new Recents.Item();
    a.uri = uri1; a.name = "تقرير الأداء السنوي.pdf"; a.pages = 6; a.size = pdf.length(); a.lastPage = 2;
    Recents.add(RuntimeEnvironment.getApplication(), a);
    Recents.Item b = new Recents.Item();
    b.uri = uri2; b.name = "second.pdf"; b.pages = 1; b.size = second.length(); b.lastPage = 0;
    Recents.add(RuntimeEnvironment.getApplication(), b);

    Theme.setMode(RuntimeEnvironment.getApplication(), 1);
    ActivityController<MainActivity> hc = Robolectric.buildActivity(MainActivity.class).create().start().resume().visible();
    settle(500);
    shot(hc.get().getWindow().getDecorView(), "home-light");
    hc.pause().stop().destroy();

    Theme.setMode(RuntimeEnvironment.getApplication(), 2);
    ActivityController<MainActivity> hd = Robolectric.buildActivity(MainActivity.class).create().start().resume().visible();
    settle(400);
    shot(hd.get().getWindow().getDecorView(), "home-dark");

    Gold.sheet(hd.get());
    settle(200);
    shot(ShadowDialog.getLatestDialog().getWindow().getDecorView(), "gold-sheet");
    ShadowDialog.getLatestDialog().dismiss();

    Tools.run(hd.get(), Tool.WATERMARK, pdf, "تقرير الأداء السنوي.pdf", 0);
    settle(300);
    shot(ShadowDialog.getLatestDialog().getWindow().getDecorView(), "tool-watermark");
    ShadowDialog.getLatestDialog().dismiss();
    hd.pause().stop().destroy();

    Theme.setMode(RuntimeEnvironment.getApplication(), 1);

    android.content.Intent i = new android.content.Intent(RuntimeEnvironment.getApplication(), ViewerActivity.class);
    i.putExtra("preview", true);
    i.putExtra(ViewerActivity.EXTRA_FILE, pdf.getAbsolutePath());
    i.putExtra(ViewerActivity.EXTRA_NAME, "تقرير الأداء السنوي.pdf");
    ActivityController<ViewerActivity> vc = Robolectric.buildActivity(ViewerActivity.class, i).create().start().resume().visible();
    settle(200);
    Bitmap p1 = fakePage("تقرير الأداء السنوي", 1), p2 = fakePage("الفصل الأول", 2);
    System.out.println("VIS bitmaps " + p1.getWidth() + "x" + p1.getHeight());
    vc.get().scroll.setPreview(new float[]{595, 595, 595}, new float[]{842, 842, 842}, new Bitmap[]{p1, p2, p1});
    settle(300);
    shot(vc.get().getWindow().getDecorView(), "viewer-light");
    vc.get().scroll.setNight(true);
    settle(150);
    shot(vc.get().getWindow().getDecorView(), "viewer-night");
    vc.pause().stop().destroy();

    android.content.Intent oi = new android.content.Intent(RuntimeEnvironment.getApplication(), OrganizeActivity.class);
    oi.putExtra(OrganizeActivity.EXTRA_FILE, pdf.getAbsolutePath());
    oi.putExtra(OrganizeActivity.EXTRA_NAME, "تقرير الأداء السنوي.pdf");
    ActivityController<OrganizeActivity> oc = Robolectric.buildActivity(OrganizeActivity.class, oi).create().start().resume().visible();
    settle(700);
    shot(oc.get().getWindow().getDecorView(), "organize-light");
    oc.pause().stop().destroy();
  }
}
