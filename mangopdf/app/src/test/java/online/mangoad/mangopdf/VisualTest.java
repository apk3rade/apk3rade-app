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
  static int W = 780, H = 1688;
  static float DENS = 2f;
  static String PREFIX = "";

  static android.widget.ScrollView scrollIn(android.view.View v) {
    if (v instanceof android.widget.ScrollView) return (android.widget.ScrollView) v;
    if (v instanceof android.view.ViewGroup) {
      android.view.ViewGroup g = (android.view.ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) {
        android.widget.ScrollView s = scrollIn(g.getChildAt(i));
        if (s != null) return s;
      }
    }
    return null;
  }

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
    File out = new File("/tmp/vis/" + (PREFIX.isEmpty() ? "" : PREFIX + "-") + name + ".png");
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
    return pagePreview(title, n, 780, 1104);
  }

  /** A page image at an arbitrary width, drawn the way a real page of the sample document looks. */
  static Bitmap pagePreview(String title, int n, int w, int h) {
    float s = w / 780f;
    Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
    Canvas c = new Canvas(b);
    c.drawColor(0xFFFFFFFF);
    android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    p.setColor(0xFFE1622B);
    c.drawRect(60 * s, 60 * s, 720 * s, 96 * s, p);
    p.setColor(0xFF1A1512);
    p.setTypeface(Theme.face(700));
    p.setTextSize(38 * s);
    c.drawText(title, 60 * s, 190 * s, p);
    p.setTypeface(Theme.face(400));
    p.setTextSize(22 * s);
    p.setColor(0xFF5A5148);
    for (int i = 0; i < 14; i++) c.drawText("سطر تجريبي من نص الصفحة رقم " + n + " للتحقق من العرض", 60 * s, (260 + i * 46) * s, p);
    return b;
  }

  /** Page thumbnails for every page, at the widths the home list and the organize grid ask for. */
  static void seedThumbs(File pdf, String id, int pages) throws Exception {
    int[] widths = {Math.round(38 * DENS), Math.round(96 * DENS)};
    String[] titles = {"تقرير الأداء السنوي", "الفصل الأول", "الفصل الثاني", "الملاحق", "الجدول الزمني", "الخاتمة"};
    for (int w : widths) {
      for (int pg = 0; pg < pages; pg++) {
        Bitmap b = pagePreview(titles[pg % titles.length], pg + 1, w, Math.round(w * 842f / 595f));
        File out = new File(Files.thumbs(RuntimeEnvironment.getApplication()), id + "-" + pg + "-" + w + ".png");
        try (FileOutputStream f = new FileOutputStream(out)) { b.compress(Bitmap.CompressFormat.PNG, 100, f); }
      }
    }
  }

  @Test public void screens() throws Exception {
    assumeTrue("true".equals(System.getProperty("vis")));
    PREFIX = System.getProperty("vis.prefix", "");
    RuntimeEnvironment.setQualifiers("w390dp-h844dp-xxhdpi");
    DENS = RuntimeEnvironment.getApplication().getResources().getDisplayMetrics().density;
    W = Math.round(390 * DENS);
    H = Math.round(844 * DENS);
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
      seedThumbs(u.equals(uri1) ? pdf : second, id, u.equals(uri1) ? 6 : 1);
    }
    seedThumbs(pdf, Files.hash(pdf.getPath()), 6);
    seedThumbs(second, Files.hash(second.getPath()), 1);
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
    if (BuildConfig.GOLD) {
      if (Ads.preview(hc.get())) throw new AssertionError("Gold must never show an ad");
      settle(300);
      if (ShadowDialog.getLatestDialog() != null) throw new AssertionError("Gold opened an ad dialog");
    } else {
      if (!Ads.preview(hc.get())) throw new AssertionError("Lite must show an interstitial");
      settle(300);
      shot(ShadowDialog.getLatestDialog().getWindow().getDecorView(), "interstitial");
      ShadowDialog.getLatestDialog().dismiss();
    }
    android.widget.ScrollView scv0 = scrollIn(hc.get().getWindow().getDecorView());
    if (scv0 != null) {
      scv0.scrollTo(0, 100000);
      settle(250);
      shot(hc.get().getWindow().getDecorView(), "home-bottom");
      scv0.scrollTo(0, 0);
      settle(120);
    }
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

    Tools.run(hd.get(), Tool.PROTECT, pdf, "تقرير الأداء السنوي.pdf", 0);
    settle(300);
    shot(ShadowDialog.getLatestDialog().getWindow().getDecorView(), "tool-protect");
    ShadowDialog.getLatestDialog().dismiss();

    Tools.run(hd.get(), Tool.IMAGES, pdf, "تقرير الأداء السنوي.pdf", 0);
    settle(300);
    shot(ShadowDialog.getLatestDialog().getWindow().getDecorView(), "tool-export-images");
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
    ViewUI.pen(vc.get());
    Annots.Mark hl = new Annots.Mark(); hl.page = 0; hl.type = Annots.HIGHLIGHT; hl.color = Annots.COLORS[0];
    hl.pts = new float[]{0.11f, 0.285f, 0.60f, 0.285f};
    Annots.Mark ul = new Annots.Mark(); ul.page = 0; ul.type = Annots.UNDERLINE; ul.color = Annots.COLORS[2];
    ul.pts = new float[]{0.11f, 0.375f, 0.62f, 0.375f};
    Annots.Mark pen = new Annots.Mark(); pen.page = 0; pen.type = Annots.PEN; pen.color = Annots.COLORS[3];
    pen.pts = new float[]{0.65f, 0.28f, 0.72f, 0.31f, 0.80f, 0.27f, 0.88f, 0.32f};
    vc.get().scroll.marks().add(hl); vc.get().scroll.marks().add(ul); vc.get().scroll.marks().add(pen);
    vc.get().scroll.invalidate();
    settle(200);
    shot(vc.get().getWindow().getDecorView(), "viewer-pen");
    ViewUI.penClose(vc.get());
    vc.get().scroll.marks().clear();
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

  /** The 1.1.0 screens: the fifty-feature catalogue, a couple of the new tool forms, and the Gold list. */
  @Test public void newScreens() throws Exception {
    assumeTrue("true".equals(System.getProperty("vis")));
    PREFIX = "v11";
    RuntimeEnvironment.setQualifiers("w390dp-h844dp-xxhdpi");
    DENS = RuntimeEnvironment.getApplication().getResources().getDisplayMetrics().density;
    W = Math.round(390 * DENS);
    H = Math.round(844 * DENS);
    new File("/tmp/vis").mkdirs();
    File pdf = asset("sample.pdf", "/tmp/vis/sample.pdf");
    String name = "تقرير الأداء السنوي.pdf";

    Theme.setMode(RuntimeEnvironment.getApplication(), 1);
    android.content.Intent ti = new android.content.Intent(RuntimeEnvironment.getApplication(), ToolsActivity.class);
    ti.putExtra(ToolsActivity.EXTRA_FILE, pdf.getAbsolutePath());
    ti.putExtra(ToolsActivity.EXTRA_NAME, name);
    ActivityController<ToolsActivity> tc = Robolectric.buildActivity(ToolsActivity.class, ti).create().start().resume().visible();
    settle(400);
    shot(tc.get().getWindow().getDecorView(), "tools-catalogue");
    tc.pause().stop().destroy();

    android.content.Intent hi = new android.content.Intent(RuntimeEnvironment.getApplication(), MainActivity.class);
    ActivityController<MainActivity> hc = Robolectric.buildActivity(MainActivity.class, hi).create().start().resume().visible();
    settle(300);
    FeatUI.open(hc.get(), Feat.by(Feat.NUP), pdf, name, 0);
    settle(300);
    shot(ShadowDialog.getLatestDialog().getWindow().getDecorView(), "form-nup");
    ShadowDialog.getLatestDialog().dismiss();
    FeatUI.open(hc.get(), Feat.by(Feat.SPLIT_SIZE), pdf, name, 0);
    settle(300);
    shot(ShadowDialog.getLatestDialog().getWindow().getDecorView(), "form-split-size");
    ShadowDialog.getLatestDialog().dismiss();
    FeatUI.open(hc.get(), Feat.by(Feat.HEADFOOT), pdf, name, 0);
    settle(300);
    shot(ShadowDialog.getLatestDialog().getWindow().getDecorView(), "form-header-footer");
    ShadowDialog.getLatestDialog().dismiss();
    Gold.sheet(hc.get());
    settle(200);
    shot(ShadowDialog.getLatestDialog().getWindow().getDecorView(), "gold-25");
    ShadowDialog.getLatestDialog().dismiss();
    hc.pause().stop().destroy();
  }

  /** Phone, landscape phone, unfolded foldable and tablet: book mode, the page rail and the home grid. */
  @Test public void adaptive() throws Exception {
    assumeTrue("true".equals(System.getProperty("vis")));
    PREFIX = System.getProperty("vis.prefix", "");
    File pdf = asset("sample.pdf", "/tmp/vis/sample.pdf");
    String[] names = {"phone", "phone-land", "fold-open", "tablet"};
    int[][] sz = {{390, 844}, {844, 390}, {841, 701}, {1280, 800}};
    String[] titles = {"تقرير الأداء السنوي", "الفصل الأول", "الفصل الثاني", "الملاحق", "الجدول الزمني", "الخاتمة"};
    for (int k = 0; k < names.length; k++) {
      RuntimeEnvironment.setQualifiers("w" + sz[k][0] + "dp-h" + sz[k][1] + "dp-xhdpi");
      DENS = RuntimeEnvironment.getApplication().getResources().getDisplayMetrics().density;
      W = Math.round(sz[k][0] * DENS);
      H = Math.round(sz[k][1] * DENS);
      Theme.setMode(RuntimeEnvironment.getApplication(), 1);
      seedThumbs(pdf, Files.hash(pdf.getPath()), 6);
      android.content.Intent i = new android.content.Intent(RuntimeEnvironment.getApplication(), ViewerActivity.class);
      i.putExtra(ViewerActivity.EXTRA_FILE, pdf.getAbsolutePath());
      i.putExtra(ViewerActivity.EXTRA_NAME, "تقرير الأداء السنوي.pdf");
      ActivityController<ViewerActivity> vc = Robolectric.buildActivity(ViewerActivity.class, i).create().start().resume().visible();
      settle(300);
      Bitmap[] bm = new Bitmap[6];
      float[] ws = new float[6], hs = new float[6];
      for (int n = 0; n < 6; n++) { bm[n] = fakePage(titles[n], n + 1); ws[n] = 595; hs[n] = 842; }
      vc.get().scroll.setPreview(ws, hs, bm);
      vc.get().getWindow().getDecorView().measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
      vc.get().getWindow().getDecorView().layout(0, 0, W, H);
      vc.get().scroll.setPadding(0, Theme.dp(vc.get(), 56), 0, Theme.dp(vc.get(), 72));
      vc.get().onResized();
      vc.get().scroll.setCurrentForTest(2);
      vc.get().scroll.setBook(true);
      vc.get().scroll.setPreview(ws, hs, bm);
      settle(300);
      shot(vc.get().getWindow().getDecorView(), "book-" + names[k]);
      PdfScroll.forceAnim = true;
      vc.get().scroll.turnPage(1);
      vc.get().scroll.freezeFlip(0.45f);
      settle(100);
      shot(vc.get().getWindow().getDecorView(), "book-" + names[k] + "-turning");
      vc.pause().stop().destroy();

      ActivityController<MainActivity> hc = Robolectric.buildActivity(MainActivity.class).create().start().resume().visible();
      settle(400);
      shot(hc.get().getWindow().getDecorView(), "home-" + names[k]);
      hc.pause().stop().destroy();
    }
  }
}
