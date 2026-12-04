package online.mangoad.mangopdf;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/** Exercises every document operation on a real PDF and checks the result with the same engine. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = App.class)
public class DocTest {
  File dir;
  File sample, second;

  @Before public void setup() throws Exception {
    dir = new File("/tmp/doc-test-out");
    dir.mkdirs();
    sample = copy("sample.pdf");
    second = copy("second.pdf");
  }

  File copy(String name) throws Exception {
    File f = new File(dir, name);
    try (InputStream in = DocTest.class.getResourceAsStream("/" + name); OutputStream out = new FileOutputStream(f)) {
      byte[] b = new byte[8192];
      int n;
      while ((n = in.read(b)) > 0) out.write(b, 0, n);
    }
    return f;
  }

  File out(String name) { return new File(dir, name); }

  /** Arabic PDFs often store text in visual order, so a hit may be either direction. */
  static boolean has(String page, String word) {
    String t = Arabic.norm(page), w = Arabic.norm(word);
    return t.contains(w) || t.contains(new StringBuilder(w).reverse().toString());
  }

  @Test public void readsMetadata() throws Exception {
    Doc.Meta m = Doc.meta(sample, null);
    assertEquals(6, m.pages);
    assertTrue(m.w[0] > 500 && m.h[0] > 800);
    assertEquals(842, Math.round(m.w[4]), 1);
    assertEquals(595, Math.round(m.h[4]), 1);
    assertFalse(Doc.needsPassword(sample));
  }

  @Test public void findsTextOnPages() {
    String[] t = Doc.texts(sample, null);
    assertEquals(6, t.length);
    assertTrue("page one text", has(t[0], "مانجو"));
    assertTrue("page two text", has(t[1], "بطيخ"));
  }

  @Test public void deletesRotatesAndReorders() throws Exception {
    File f = out("reordered.pdf");
    Doc.keep(sample, f, new int[]{2, 0}, new int[]{90, 0}, null);
    Doc.Meta m = Doc.meta(f, null);
    assertEquals(2, m.pages);
    assertTrue(f.length() > 0);
    String[] t = Doc.texts(f, null);
    assertTrue(has(t[1], "مانجو"));
    // rotation is a page attribute: the crop box keeps its size, the viewer turns the page
    assertEquals(595, Math.round(m.w[0]), 1);
    try (com.tom_roush.pdfbox.pdmodel.PDDocument d = Doc.open(f, null)) {
      assertEquals(90, d.getPage(0).getRotation());
      assertEquals(0, d.getPage(1).getRotation());
    }
  }

  @Test public void mergesTwoDocuments() throws Exception {
    File f = out("merged.pdf");
    java.util.List<File> in = new java.util.ArrayList<>();
    in.add(sample);
    in.add(second);
    Doc.merge(in, f);
    assertEquals(7, Doc.meta(f, null).pages);
  }

  @Test public void protectsWithPassword() throws Exception {
    File f = out("protected.pdf");
    Doc.protect(sample, f, "1234", "1234", null);
    assertTrue(Doc.needsPassword(f));
    Doc.Meta m = Doc.meta(f, "1234");
    assertEquals(6, m.pages);
    File free = out("unlocked.pdf");
    Doc.unprotect(f, free, "1234");
    assertFalse(Doc.needsPassword(free));
  }

  @Test public void stampsWatermarkAndNumbers() throws Exception {
    File f = out("marked.pdf");
    Doc.watermark(RuntimeEnvironment.getApplication(), sample, f, "نسخة تجريبية", 0.25f, 0.6f, false, 0, 9999, null);
    assertEquals(6, Doc.meta(f, null).pages);
    assertTrue(f.length() > sample.length());
    File g = out("numbered.pdf");
    Doc.numbers(RuntimeEnvironment.getApplication(), sample, g, "{n} / {t}", Doc.POS_BOTTOM_CENTER, 0, 9999, null);
    assertEquals(6, Doc.meta(g, null).pages);
  }

  @Test public void stampsSignatureOnOnePage() throws Exception {
    Bitmap ink = Doc.textImage(RuntimeEnvironment.getApplication(), "توقيع", 200, 0xFF111111, 600);
    assertNotNull(ink);
    File f = out("signed.pdf");
    Doc.stamp(sample, f, ink, 0.3f, 0.78f, 0.06f, 0, 1f, 2, 2, null);
    assertEquals(6, Doc.meta(f, null).pages);
    assertTrue(f.length() > sample.length());
  }

  @Test public void compressesPhotoPage() throws Exception {
    File f = out("compressed.pdf");
    Doc.compress(sample, f, 900, 55, null);
    assertEquals(6, Doc.meta(f, null).pages);
    assertTrue("compressed should be smaller: " + sample.length() + " -> " + f.length(), f.length() < sample.length());
  }

  @Test public void reordersEveryPageBackwards() throws Exception {
    File f = out("reversed.pdf");
    int n = Doc.meta(sample, null).pages;
    int[] order = new int[n];
    for (int i = 0; i < n; i++) order[i] = n - 1 - i;
    Doc.keep(sample, f, order, new int[n], null);
    String[] t = Doc.texts(f, null);
    assertEquals(n, t.length);
    assertTrue("last output page is the original first page: " + t[n - 1], has(t[n - 1], "مانجو"));
  }

  @Test public void imagesBecomePages() throws Exception {
    File a = out("i1.png"), b = out("i2.png");
    for (File f : new File[]{a, b}) {
      Bitmap bm = Bitmap.createBitmap(400, f == a ? 300 : 600, Bitmap.Config.ARGB_8888);
      bm.eraseColor(0xFFFFAA00);
      try (OutputStream o = new FileOutputStream(f)) { bm.compress(Bitmap.CompressFormat.PNG, 100, o); }
    }
    File pdf = out("img.pdf");
    Ops.imagesToPdf(java.util.Arrays.asList(a, b), pdf, false);
    assertEquals(2, Doc.meta(pdf, null).pages);
    File pdf4 = out("img-a4.pdf");
    Ops.imagesToPdf(java.util.Arrays.asList(a, b), pdf4, true);
    Doc.Meta m = Doc.meta(pdf4, null);
    assertEquals(842, Math.round(m.w[0]), 1);
    assertEquals(595, Math.round(m.w[1]), 1);
  }

  @Test public void repairsATruncatedFile() throws Exception {
    byte[] all = java.nio.file.Files.readAllBytes(sample.toPath());
    File broken = out("broken.pdf");
    // drop the xref table and trailer: the classic "cannot open" damage
    java.nio.file.Files.write(broken.toPath(), java.util.Arrays.copyOf(all, all.length - 400));
    File fixed = out("fixed.pdf");
    int[] r = Ops.repair(broken, fixed);
    assertTrue("rescued " + r[0], r[0] >= 1);
    assertEquals(r[0], Doc.meta(fixed, null).pages);
  }

  @Test public void cleanDropsMetadata() throws Exception {
    File f = out("with-meta.pdf");
    Doc.setTitle(sample, f, "سري", null);
    File c = out("clean.pdf");
    Ops.clean(f, c);
    assertEquals(6, Doc.meta(c, null).pages);
    try (com.tom_roush.pdfbox.pdmodel.PDDocument d = Doc.open(c, null)) {
      assertTrue(d.getDocumentInformation().getTitle() == null);
    }
  }

  @Test public void marksAreWrittenIntoThePdf() throws Exception {
    java.util.List<Annots.Mark> ms = new java.util.ArrayList<>();
    Annots.Mark m = new Annots.Mark(); m.page = 0; m.type = Annots.HIGHLIGHT; m.color = Annots.COLORS[0];
    m.pts = new float[]{0.1f, 0.3f, 0.6f, 0.3f};
    ms.add(m);
    Annots.Mark p = new Annots.Mark(); p.page = 4; p.type = Annots.PEN; p.color = Annots.COLORS[3];
    p.pts = new float[]{0.2f, 0.2f, 0.4f, 0.5f, 0.6f, 0.3f};
    ms.add(p);
    File o = out("marked.pdf");
    assertEquals(2, Annots.writeInto(sample, o, ms));
    assertEquals(6, Doc.meta(o, null).pages);
    assertTrue(o.length() > sample.length());
  }
}
