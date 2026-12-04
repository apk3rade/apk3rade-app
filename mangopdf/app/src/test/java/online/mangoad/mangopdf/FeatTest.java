package online.mangoad.mangopdf;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;

import com.tom_roush.pdfbox.cos.COSName;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.pdmodel.PDPage;
import com.tom_roush.pdfbox.pdmodel.PDResources;
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle;
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotation;
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.destination.PDPageFitDestination;
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDDocumentOutline;
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem;
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDAcroForm;
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDField;
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDTextField;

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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Proves every one of the fifty features does what it claims on real files. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = App.class)
public class FeatTest {
  File dir, sample, second, blankPdf, formPdf, outlinePdf;

  @Before public void setup() throws Exception {
    dir = new File("/tmp/feat-test-out");
    dir.mkdirs();
    sample = copy("sample.pdf");
    second = copy("second.pdf");
    blankPdf = buildBlank();
    formPdf = buildForm();
    outlinePdf = buildOutline();
  }

  File copy(String name) throws Exception {
    File f = new File(dir, name);
    try (InputStream in = FeatTest.class.getResourceAsStream("/" + name); OutputStream out = new FileOutputStream(f)) {
      byte[] b = new byte[8192];
      int n;
      while ((n = in.read(b)) > 0) out.write(b, 0, n);
    }
    return f;
  }

  File out(String name) { return new File(dir, name); }

  File buildBlank() throws Exception {
    File f = out("blank.pdf");
    try (PDDocument d = Doc.open(sample, null)) {
      PDPage empty = new PDPage(PDRectangle.A4);
      d.getPages().insertBefore(empty, d.getPage(2));
      d.save(f);
    }
    return f;
  }

  File buildForm() throws Exception {
    File f = out("form.pdf");
    try (PDDocument d = new PDDocument()) {
      PDPage p = new PDPage(PDRectangle.A4);
      d.addPage(p);
      PDAcroForm form = new PDAcroForm(d);
      d.getDocumentCatalog().setAcroForm(form);
      PDResources res = new PDResources();
      res.put(COSName.getPDFName("Helv"), com.tom_roush.pdfbox.pdmodel.font.PDType1Font.HELVETICA);
      form.setDefaultResources(res);
      form.setDefaultAppearance("/Helv 0 Tf 0 g");
      PDTextField tf = new PDTextField(form);
      tf.setPartialName("fullname");
      java.util.List<PDField> fields = new java.util.ArrayList<>();
      fields.add(tf);
      form.setFields(fields);
      PDAnnotation widget = tf.getWidgets().get(0);
      widget.setRectangle(new PDRectangle(100, 700, 200, 20));
      widget.setPage(p);
      p.getAnnotations().add(widget);
      d.save(f);
    }
    return f;
  }

  File buildOutline() throws Exception {
    File f = out("outline.pdf");
    try (PDDocument d = Doc.open(sample, null)) {
      PDDocumentOutline o = new PDDocumentOutline();
      d.getDocumentCatalog().setDocumentOutline(o);
      PDOutlineItem a = new PDOutlineItem();
      a.setTitle("المقدمة");
      PDPageFitDestination da = new PDPageFitDestination();
      da.setPage(d.getPage(0));
      a.setDestination(da);
      o.addLast(a);
      PDOutlineItem b = new PDOutlineItem();
      b.setTitle("الفصل الأول");
      PDPageFitDestination db = new PDPageFitDestination();
      db.setPage(d.getPage(2));
      b.setDestination(db);
      o.addLast(b);
      d.save(f);
    }
    return f;
  }

  @Test public void catalogueIsFiftyTwentyFiveAndTwentyFive() {
    assertEquals(50, Feat.total());
    assertEquals(25, Feat.count(false));
    assertEquals(25, Feat.count(true));
    java.util.Set<Integer> ids = new java.util.HashSet<>();
    for (Feat f : Feat.all()) {
      assertTrue("duplicate id " + f.id, ids.add(f.id));
      assertNotNull(f.name);
      assertFalse(f.name.isEmpty());
      assertNotNull(Feat.by(f.id));
    }
  }

  @Test public void readsContentsTextAndStatistics() throws Exception {
    List<Ops.Node> nodes = Ops.outline(outlinePdf);
    assertEquals(2, nodes.size());
    assertEquals("المقدمة", nodes.get(0).title);
    assertEquals(2, nodes.get(1).page);

    String text = Ops.pageText(sample, 0);
    assertTrue("page text: " + text, text.trim().length() > 10);

    int[] stats = Ops.stats(sample);
    assertEquals(6, stats[0]);
    assertTrue("words", stats[1] > 20);
    assertTrue("chars", stats[2] > stats[1]);
    assertTrue("minutes", stats[3] >= 1);

    String info = Ops.info(sample);
    assertTrue(info.contains("الصفحات"));
    assertTrue(info.contains("إصدار PDF"));

    List<String[]> hits = Ops.snippets(sample, "مانجو");
    assertFalse(hits.isEmpty());
    assertTrue(hits.get(0)[1].length() > 3);
  }

  @Test public void rotatesReversesAndCrops() throws Exception {
    File rot = out("rot.pdf");
    int[] before = new int[6];
    try (PDDocument d = Doc.open(sample, null)) {
      for (int i = 0; i < 6; i++) before[i] = d.getPage(i).getRotation();
    }
    Ops.rotateAll(sample, rot, 90);
    try (PDDocument d = Doc.open(rot, null)) {
      for (int i = 0; i < d.getNumberOfPages(); i++) assertEquals((before[i] + 90) % 360, d.getPage(i).getRotation());
    }

    File one = out("rot-one.pdf");
    Ops.rotatePage(sample, one, 1, 180);
    try (PDDocument d = Doc.open(one, null)) {
      assertEquals(0, d.getPage(0).getRotation());
      assertEquals(180, d.getPage(1).getRotation());
    }

    File rev = out("rev.pdf");
    Ops.reverse(sample, rev);
    String[] t = Doc.texts(rev, null);
    assertEquals(6, t.length);

    File cropped = out("crop.pdf");
    Ops.cropMargins(sample, cropped, 20);
    try (PDDocument src = Doc.open(sample, null); PDDocument d = Doc.open(cropped, null)) {
      PDRectangle b = d.getPage(0).getCropBox();
      PDRectangle o = src.getPage(0).getCropBox();
      assertEquals(o.getWidth() - 40, b.getWidth(), 1);
      assertEquals(o.getHeight() - 40, b.getHeight(), 1);
    }

    File sides = out("crop-sides.pdf");
    Ops.cropSides(sample, sides, 0.1f, 0.05f, 0.1f, 0.05f);
    try (PDDocument d = Doc.open(sides, null)) {
      PDRectangle b = d.getPage(0).getCropBox();
      assertTrue(b.getWidth() < 595);
      assertTrue(b.getHeight() < 842);
    }
  }

  @Test public void findsAndRemovesBlankPages() throws Exception {
    int[] blanks = Ops.blankPages(blankPdf);
    assertEquals(1, blanks.length);
    assertEquals(2, blanks[0]);
    File clean = out("clean.pdf");
    int removed = Ops.dropBlanks(blankPdf, clean);
    assertEquals(1, removed);
    assertEquals(6, Doc.meta(clean, null).pages);
  }

  @Test public void splitsAndExtractsRanges() throws Exception {
    File zip = out("every-2.zip");
    Ops.splitEvery(sample, zip, 2);
    assertEquals(3, zipEntries(zip));

    int[] range = Ops.parseRanges("١-٢، ٥", 6);
    assertEquals(3, range.length);
    assertEquals(0, range[0]);
    assertEquals(4, range[2]);
    File kept = out("ranges.pdf");
    Ops.keepRanges(sample, kept, range);
    assertEquals(3, Doc.meta(kept, null).pages);

    boolean threw = false;
    try { Ops.parseRanges("abc", 6); } catch (Exception e) { threw = true; }
    assertTrue(threw);
  }

  @Test public void stampsLogoAndSetsTitle() throws Exception {
    Bitmap logo = Doc.textImage(RuntimeEnvironment.getApplication(), "شعار", 160, 0xFFCC3300, 700);
    File stamped = out("logo.pdf");
    Ops.stampImage(sample, stamped, logo, 0.3f, 0.78f, 0.08f, 0, 9999);
    assertEquals(6, Doc.meta(stamped, null).pages);
    assertTrue(stamped.length() > sample.length());

    File titled = out("titled.pdf");
    Doc.setTitle(sample, titled, "تقرير ٢٠٢٦", null);
    try (PDDocument d = Doc.open(titled, null)) {
      assertEquals("تقرير ٢٠٢٦", d.getDocumentInformation().getTitle());
    }
  }

  @Test public void insertsReplacesAndDuplicatesPages() throws Exception {
    File blank = out("blank-in.pdf");
    Ops.insertBlank(sample, blank, 2, "A5");
    try (PDDocument d = Doc.open(blank, null)) {
      assertEquals(7, d.getNumberOfPages());
      assertEquals(420, Math.round(d.getPage(2).getCropBox().getWidth()));
    }

    File inserted = out("inserted.pdf");
    Ops.insertFrom(sample, second, inserted, 1);
    System.out.println("DBG insertFrom pages=" + Doc.meta(inserted, null).pages + " second=" + Doc.meta(second, null).pages + " sample=" + Doc.meta(sample, null).pages);
    assertEquals(7, Doc.meta(inserted, null).pages);

    File replaced = out("replaced.pdf");
    Ops.replacePage(sample, second, 0, replaced, 0);
    assertEquals(6, Doc.meta(replaced, null).pages);

    File dup = out("dup.pdf");
    Ops.duplicate(sample, dup, 0, 2);
    assertEquals(8, Doc.meta(dup, null).pages);
  }

  @Test public void laysOutSheetsBookletsAndSizes() throws Exception {
    File nup2 = out("nup2.pdf");
    Ops.nup(sample, nup2, 2);
    assertEquals(3, Doc.meta(nup2, null).pages);
    try (PDDocument d = Doc.open(nup2, null)) {
      assertEquals(842, Math.round(d.getPage(0).getCropBox().getWidth()));
    }

    File nup4 = out("nup4.pdf");
    Ops.nup(sample, nup4, 4);
    assertEquals(2, Doc.meta(nup4, null).pages);

    File book = out("book.pdf");
    Ops.booklet(sample, book);
    assertEquals(4, Doc.meta(book, null).pages);

    File a5 = out("a5.pdf");
    Ops.resize(sample, a5, "A5");
    try (PDDocument d = Doc.open(a5, null)) {
      assertEquals(420, Math.round(d.getPage(0).getCropBox().getWidth()));
      assertEquals(595, Math.round(d.getPage(0).getCropBox().getHeight()));
    }
  }

  @Test public void mergesRangesAndSplitsBySize() throws Exception {
    File merged = out("merge-ranges.pdf");
    List<File> ins = new ArrayList<>();
    ins.add(sample);
    ins.add(second);
    List<int[]> rs = new ArrayList<>();
    rs.add(new int[]{0, 1});
    rs.add(new int[]{0});
    Ops.mergeRanges(ins, rs, merged);
    assertEquals(3, Doc.meta(merged, null).pages);

    File zip = out("by-size.zip");
    Ops.splitBySize(sample, zip, 60 * 1024);
    System.out.println("DBG split zip entries=" + zipEntries(zip) + " sample=" + sample.length());
    assertTrue(zipEntries(zip) >= 2);
  }

  @Test public void writesHeadersBatesAndFreeText() throws Exception {
    File head = out("head.pdf");
    Ops.headerFooter(RuntimeEnvironment.getApplication(), sample, head, "تقرير", "صفحة {n} من {t}", 0, 2);
    assertTrue(head.length() > sample.length());

    File bates = out("bates.pdf");
    Ops.bates(RuntimeEnvironment.getApplication(), sample, bates, "ABC-", 1, 6, 0);
    assertTrue(bates.length() > sample.length());

    File written = out("written.pdf");
    Ops.freeText(RuntimeEnvironment.getApplication(), sample, written, "موافقة", 0, 0.5f, 0.5f, 0.2f, 0xFFC62828);
    assertTrue(written.length() > sample.length());

    Bitmap mark = Doc.textImage(RuntimeEnvironment.getApplication(), "M", 120, 0xFF111111, 700);
    File wm = out("wm-image.pdf");
    Ops.watermarkImage(RuntimeEnvironment.getApplication(), sample, wm, mark, 0.2f, true);
    assertTrue(wm.length() > sample.length());
  }

  @Test public void addsAndStripsAnnotations() throws Exception {
    File noted = out("noted.pdf");
    Ops.addNote(sample, noted, "راجع هذه الصفحة", 1, 0.8f, 0.9f);
    try (PDDocument d = Doc.open(noted, null)) {
      assertEquals(1, d.getPage(1).getAnnotations().size());
    }

    File linked = out("linked.pdf");
    Ops.addLink(noted, linked, "https://apk3rade.mangoad.online/", 0, 0.5f, 0.5f, 0.4f, 0.1f);
    try (PDDocument d = Doc.open(linked, null)) {
      assertEquals(2, countAll(d));
    }

    File clean = out("stripped.pdf");
    int removed = Ops.stripAnnots(linked, clean);
    assertEquals(2, removed);
    try (PDDocument d = Doc.open(clean, null)) {
      assertEquals(0, countAll(d));
    }
  }

  static int countAll(PDDocument d) throws Exception {
    int n = 0;
    for (int i = 0; i < d.getNumberOfPages(); i++) n += d.getPage(i).getAnnotations().size();
    return n;
  }

  @Test public void extractsImagesAndAttachments() throws Exception {
    File imgs = out("images.zip");
    int n = Ops.extractImages(sample, imgs);
    assertTrue("images found", n >= 1);
    assertEquals(n, zipEntries(imgs));

    File payload = new File(dir, "notes.txt");
    try (FileOutputStream o = new FileOutputStream(payload)) { o.write("مرحبًا".getBytes("UTF-8")); }
    File attached = out("attached.pdf");
    Ops.attach(sample, attached, payload, "notes.txt");
    assertEquals(1, Ops.attachmentNames(attached).size());

    File outZip = out("attachments.zip");
    assertEquals(1, Ops.extractAttachments(attached, outZip));
    assertEquals(1, zipEntries(outZip));
  }

  @Test public void appliesPermissionsAndPageLabels() throws Exception {
    File locked = out("perms.pdf");
    Ops.permissions(sample, locked, "owner-1234", false, false);
    try (PDDocument d = Doc.open(locked, null)) {
      assertFalse("printing blocked", d.getCurrentAccessPermission().canPrint());
      assertFalse("copying blocked", d.getCurrentAccessPermission().canExtractContent());
      assertEquals(6, d.getNumberOfPages());
    }

    File labelled = out("labels.pdf");
    Ops.pageLabels(sample, labelled, "roman", 1);
    try (PDDocument d = Doc.open(labelled, null)) {
      String[] labels = d.getDocumentCatalog().getPageLabels().getLabelsByPageIndices();
      assertEquals("i", labels[0]);
      assertEquals("ii", labels[1]);
    }
  }

  @Test public void paintsArabicIntoAFormAndFlattens() throws Exception {
    android.content.Context ctx = RuntimeEnvironment.getApplication();
    Map<String, String> vals = new HashMap<>();
    vals.put("fullname", "مصطفى مجدي");
    File filled = out("filled-ar.pdf");
    assertEquals(1, Ops.fillForm(ctx, formPdf, filled, vals, true));
    try (PDDocument d = Doc.open(filled, null)) {
      assertTrue("flattened file still has fields", d.getDocumentCatalog().getAcroForm() == null);
    }
  }

  @Test public void fillsAndFlattensForms() throws Exception {
    System.out.println("DBG formFields=" + Ops.formFields(formPdf) + " size=" + formPdf.length());
    assertEquals(1, Ops.formFields(formPdf).size());
    Map<String, String> vals = new HashMap<>();
    vals.put("fullname", "مصطفى");
    File filled = out("filled.pdf");
    assertEquals(1, Ops.fillForm(formPdf, filled, vals, false));
    try (PDDocument d = Doc.open(filled, null)) {
      assertEquals("مصطفى", d.getDocumentCatalog().getAcroForm().getField("fullname").getValueAsString());
    }

    File flat = out("flat.pdf");
    Ops.flatten(filled, flat);
    try (PDDocument d = Doc.open(flat, null)) {
      PDAcroForm f = d.getDocumentCatalog().getAcroForm();
      assertTrue("fields flattened away", f == null || f.getFields().isEmpty());
    }
  }

  @Test public void keepsBookmarksAndSignatures() throws Exception {
    String id = "doc-1";
    Marks.clear(RuntimeEnvironment.getApplication(), id);
    assertTrue(Marks.toggle(RuntimeEnvironment.getApplication(), id, 3));
    assertTrue(Marks.has(RuntimeEnvironment.getApplication(), id, 3));
    assertFalse(Marks.toggle(RuntimeEnvironment.getApplication(), id, 3));
    assertFalse(Marks.has(RuntimeEnvironment.getApplication(), id, 3));
    Marks.toggle(RuntimeEnvironment.getApplication(), id, 5);
    assertEquals(1, Marks.list(RuntimeEnvironment.getApplication(), id).size());

    Bitmap ink = Doc.textImage(RuntimeEnvironment.getApplication(), "توقيعي", 200, 0xFF111111, 700);
    File saved = SigStore.save(RuntimeEnvironment.getApplication(), ink);
    assertTrue(saved.exists());
    assertTrue(SigStore.list(RuntimeEnvironment.getApplication()).size() >= 1);
    assertNotNull(SigStore.load(saved));
  }

  static int zipEntries(File zip) throws Exception {
    int n = 0;
    try (ZipFile z = new ZipFile(zip)) {
      java.util.Enumeration<? extends ZipEntry> e = z.entries();
      while (e.hasMoreElements()) { e.nextElement(); n++; }
    }
    return n;
  }
}
