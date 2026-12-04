package online.mangoad.mangopdf;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;

import com.tom_roush.pdfbox.cos.COSName;
import com.tom_roush.pdfbox.multipdf.LayerUtility;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.pdmodel.PDDocumentNameDictionary;
import com.tom_roush.pdfbox.pdmodel.PDEmbeddedFilesNameTreeNode;
import com.tom_roush.pdfbox.pdmodel.PDPage;
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream;
import com.tom_roush.pdfbox.pdmodel.PDResources;
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle;
import com.tom_roush.pdfbox.pdmodel.common.PDPageLabelRange;
import com.tom_roush.pdfbox.pdmodel.common.PDPageLabels;
import com.tom_roush.pdfbox.pdmodel.common.filespecification.PDComplexFileSpecification;
import com.tom_roush.pdfbox.pdmodel.common.filespecification.PDEmbeddedFile;
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission;
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy;
import com.tom_roush.pdfbox.pdmodel.graphics.form.PDFormXObject;
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory;
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject;
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState;
import com.tom_roush.pdfbox.pdmodel.interactive.action.PDActionURI;
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotation;
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink;
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationText;
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationWidget;
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDDocumentOutline;
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem;
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDAcroForm;
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDCheckBox;
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDChoice;
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDField;
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDRadioButton;
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDVariableText;
import com.tom_roush.pdfbox.text.PDFTextStripper;
import com.tom_roush.pdfbox.util.Matrix;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** The document engines behind the feature catalogue. Blocking calls: run them off the UI thread. */
public final class Ops {

  private Ops() { }

  // ------------------------------------------------------------------ reading

  public static final class Node {
    public final String title;
    public final int page, depth;
    Node(String t, int p, int d) { title = t; page = p; depth = d; }
  }

  /** The document's own table of contents, flattened with its nesting depth. */
  public static List<Node> outline(File f) throws IOException {
    List<Node> out = new ArrayList<>();
    try (PDDocument d = Doc.open(f, null)) {
      PDDocumentOutline o = d.getDocumentCatalog().getDocumentOutline();
      if (o == null) return out;
      walk(d, o.getFirstChild(), out, 0);
    }
    return out;
  }

  private static void walk(PDDocument d, PDOutlineItem it, List<Node> out, int depth) {
    int guard = 0;
    while (it != null && guard++ < 2000) {
      int page = -1;
      try {
        PDPage p = it.findDestinationPage(d);
        if (p != null) page = d.getPages().indexOf(p);
      } catch (Throwable t) { page = -1; }
      out.add(new Node(it.getTitle() == null ? "" : it.getTitle(), page, Math.min(depth, 6)));
      if (it.getFirstChild() != null && depth < 6) walk(d, it.getFirstChild(), out, depth + 1);
      it = it.getNextSibling();
    }
  }

  public static String pageText(File f, int page) throws IOException {
    try (PDDocument d = Doc.open(f, null)) {
      PDFTextStripper s = new PDFTextStripper();
      int i = Math.max(0, Math.min(d.getNumberOfPages() - 1, page));
      s.setStartPage(i + 1);
      s.setEndPage(i + 1);
      s.setSortByPosition(true);
      String t = s.getText(d);
      return t == null ? "" : t.trim();
    }
  }

  /** pages, words, characters, minutes of reading (200 words a minute). */
  public static int[] stats(File f) throws IOException {
    try (PDDocument d = Doc.open(f, null)) {
      int pages = d.getNumberOfPages();
      PDFTextStripper s = new PDFTextStripper();
      String t = s.getText(d);
      String[] words = t == null ? new String[0] : t.trim().split("\\s+");
      int w = 0;
      for (String x : words) if (!x.isEmpty()) w++;
      int chars = t == null ? 0 : t.replaceAll("\\s", "").length();
      int minutes = Math.max(1, Math.round(w / 200f));
      return new int[]{pages, w, chars, minutes};
    }
  }

  public static String info(File f) {
    StringBuilder b = new StringBuilder();
    try (PDDocument d = Doc.open(f, null)) {
      b.append("الصفحات: ").append(Arabic.num(d.getNumberOfPages())).append('\n');
      b.append("الحجم: ").append(Files.human(f.length())).append('\n');
      b.append("إصدار PDF: ").append(String.format(java.util.Locale.US, "%.1f", d.getVersion())).append('\n');
      b.append("محمي بكلمة سر: ").append(d.isEncrypted() ? "نعم" : "لا").append('\n');
      try {
        if (d.getDocumentInformation().getTitle() != null) b.append("العنوان: ").append(d.getDocumentInformation().getTitle()).append('\n');
        if (d.getDocumentInformation().getAuthor() != null) b.append("المؤلف: ").append(d.getDocumentInformation().getAuthor()).append('\n');
        if (d.getDocumentInformation().getCreator() != null) b.append("البرنامج: ").append(d.getDocumentInformation().getCreator()).append('\n');
        if (d.getDocumentInformation().getProducer() != null) b.append("المنتج: ").append(d.getDocumentInformation().getProducer()).append('\n');
      } catch (Throwable t) { }
      PDRectangle r = d.getPage(0).getCropBox();
      b.append("مقاس أول صفحة: ").append(Math.round(r.getWidth())).append(" × ").append(Math.round(r.getHeight())).append(" نقطة\n");
      int forms = d.getDocumentCatalog().getAcroForm() == null ? 0 : d.getDocumentCatalog().getAcroForm().getFields().size();
      b.append("خانات نموذج: ").append(Arabic.num(forms)).append('\n');
      b.append("تعليقات: ").append(Arabic.num(countAnnots(d)));
    } catch (Throwable t) {
      b.append("تعذّرت قراءة الخصائص");
    }
    return b.toString().trim();
  }

  /** Search hits with the words around each one, for the results list. */
  public static List<String[]> snippets(File f, String q) {
    List<String[]> out = new ArrayList<>();
    String needle = Arabic.norm(q);
    if (needle.isEmpty()) return out;
    String[] texts = Doc.texts(f, null);
    for (int i = 0; i < texts.length; i++) {
      if (texts[i] == null) continue;
      String t = Arabic.norm(texts[i]);
      int at = t.indexOf(needle);
      if (at < 0) at = t.indexOf(new StringBuilder(needle).reverse().toString());
      if (at < 0) continue;
      String flat = texts[i].replaceAll("\\s+", " ").trim();
      int from = Math.max(0, Math.min(flat.length() - 1, at - 40));
      int to = Math.min(flat.length(), at + needle.length() + 60);
      String cut = flat.substring(from, to);
      out.add(new String[]{Integer.toString(i + 1), (from > 0 ? "…" : "") + cut + (to < flat.length() ? "…" : "")});
    }
    return out;
  }

  // ------------------------------------------------------------------ page order

  public static void rotateAll(File in, File out, int deg) throws IOException {
    try (PDDocument d = Doc.open(in, null)) {
      for (int i = 0; i < d.getNumberOfPages(); i++) {
        PDPage p = d.getPage(i);
        p.setRotation(((p.getRotation() + deg) % 360 + 360) % 360);
      }
      d.save(out);
    }
  }

  public static void rotatePage(File in, File out, int index, int deg) throws IOException {
    try (PDDocument d = Doc.open(in, null)) {
      int i = Math.max(0, Math.min(d.getNumberOfPages() - 1, index));
      PDPage p = d.getPage(i);
      p.setRotation(((p.getRotation() + deg) % 360 + 360) % 360);
      d.save(out);
    }
  }

  public static void reverse(File in, File out) throws IOException {
    int n = Doc.meta(in, null).pages;
    int[] order = new int[n];
    for (int i = 0; i < n; i++) order[i] = n - 1 - i;
    Doc.keep(in, out, order, new int[n], null);
  }

  /** Pages that carry neither text nor a picture. */
  public static int[] blankPages(File in) throws IOException {
    List<Integer> out = new ArrayList<>();
    try (PDDocument d = Doc.open(in, null)) {
      PDFTextStripper s = new PDFTextStripper();
      for (int i = 0; i < d.getNumberOfPages(); i++) {
        String t = "";
        try { s.setStartPage(i + 1); s.setEndPage(i + 1); t = s.getText(d); } catch (Throwable x) { }
        boolean hasText = t != null && !t.trim().isEmpty();
        boolean hasImage = false;
        try {
          PDResources r = d.getPage(i).getResources();
          if (r != null) {
            for (COSName nm : r.getXObjectNames()) {
              if (r.getXObject(nm) instanceof PDImageXObject) { hasImage = true; break; }
            }
          }
        } catch (Throwable x) { }
        if (!hasText && !hasImage) out.add(i);
      }
    }
    int[] a = new int[out.size()];
    for (int i = 0; i < a.length; i++) a[i] = out.get(i);
    return a;
  }

  public static int dropBlanks(File in, File out) throws IOException {
    int[] blank = blankPages(in);
    int n = Doc.meta(in, null).pages;
    if (blank.length == 0) { copyFile(in, out); return 0; }
    if (blank.length == n) throw new IOException("كل الصفحات فارغة");
    boolean[] skip = new boolean[n];
    for (int b : blank) skip[b] = true;
    int[] order = new int[n - blank.length];
    int k = 0;
    for (int i = 0; i < n; i++) if (!skip[i]) order[k++] = i;
    Doc.keep(in, out, order, new int[order.length], null);
    return blank.length;
  }

  public static void cropMargins(File in, File out, float points) throws IOException {
    try (PDDocument d = Doc.open(in, null)) {
      for (int i = 0; i < d.getNumberOfPages(); i++) {
        PDPage p = d.getPage(i);
        PDRectangle b = p.getCropBox();
        float m = Math.min(points, Math.min(b.getWidth(), b.getHeight()) / 3f);
        p.setCropBox(new PDRectangle(b.getLowerLeftX() + m, b.getLowerLeftY() + m, Math.max(10, b.getWidth() - 2 * m), Math.max(10, b.getHeight() - 2 * m)));
      }
      d.save(out);
    }
  }

  /** Margins as a fraction of the page on each side. */
  public static void cropSides(File in, File out, float left, float top, float right, float bottom) throws IOException {
    try (PDDocument d = Doc.open(in, null)) {
      for (int i = 0; i < d.getNumberOfPages(); i++) {
        PDPage p = d.getPage(i);
        PDRectangle b = p.getCropBox();
        float l = b.getWidth() * clamp01(left), r = b.getWidth() * clamp01(right);
        float t = b.getHeight() * clamp01(top), bo = b.getHeight() * clamp01(bottom);
        float w = Math.max(10, b.getWidth() - l - r), h = Math.max(10, b.getHeight() - t - bo);
        p.setCropBox(new PDRectangle(b.getLowerLeftX() + l, b.getLowerLeftY() + bo, w, h));
      }
      d.save(out);
    }
  }

  static void copyFile(File a, File b) throws IOException {
    try (InputStream in = new FileInputStream(a); FileOutputStream out = new FileOutputStream(b)) {
      byte[] buf = new byte[64 * 1024];
      int n;
      while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
    }
  }

  static float clamp01(float v) { return v < 0 ? 0 : (v > 0.45f ? 0.45f : v); }

  public static void splitEvery(File in, File zip, int every) throws IOException {
    int n = Doc.meta(in, null).pages;
    int step = Math.max(1, every);
    try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(zip))) {
      for (int start = 0; start < n; start += step) {
        int end = Math.min(n, start + step);
        int[] order = new int[end - start];
        for (int i = 0; i < order.length; i++) order[i] = start + i;
        File part = new File(zip.getParentFile(), "part-" + (start + 1) + ".pdf");
        Doc.keep(in, part, order, new int[order.length], null);
        addToZip(z, part, "Mango-" + (start + 1) + "-" + end + ".pdf");
        part.delete();
      }
    }
  }

  static void addToZip(ZipOutputStream z, File f, String name) throws IOException {
    z.putNextEntry(new ZipEntry(name));
    try (InputStream in = new FileInputStream(f)) {
      byte[] b = new byte[64 * 1024];
      int n;
      while ((n = in.read(b)) > 0) z.write(b, 0, n);
    }
    z.closeEntry();
  }

  /** "1-3, 5, 8-10" to zero-based page indexes. */
  public static int[] parseRanges(String spec, int pages) throws IOException {
    List<Integer> out = new ArrayList<>();
    if (spec == null || spec.trim().isEmpty()) throw new IOException("اكتب النطاق، مثل ١-٣ أو ٢،٥");
    String s = Arabic.digits(spec);
    for (String part : s.split("[,،]")) {
      String p = part.trim();
      if (p.isEmpty()) continue;
      int dash = p.indexOf('-');
      if (dash > 0) {
        int a = num(p.substring(0, dash)), b = num(p.substring(dash + 1));
        if (a <= 0 || b <= 0) throw new IOException("نطاق غير صحيح: " + part);
        if (a > b) { int t = a; a = b; b = t; }
        for (int i = a; i <= b && i <= pages; i++) out.add(i - 1);
      } else {
        int a = num(p);
        if (a <= 0) throw new IOException("رقم غير صحيح: " + part);
        if (a <= pages) out.add(a - 1);
      }
    }
    if (out.isEmpty()) throw new IOException("لا توجد صفحات في هذا النطاق");
    int[] a = new int[out.size()];
    for (int i = 0; i < a.length; i++) a[i] = out.get(i);
    return a;
  }

  static int num(String s) {
    try { return Integer.parseInt(s.trim()); } catch (Exception e) { return -1; }
  }

  public static void keepRanges(File in, File out, int[] idx) throws IOException {
    Doc.keep(in, out, idx, new int[idx.length], null);
  }

  // ------------------------------------------------------------------ page structure

  static PDRectangle size(String name) {
    if ("A5".equals(name)) return new PDRectangle(420, 595);
    if ("Letter".equals(name)) return new PDRectangle(612, 792);
    if ("A3".equals(name)) return new PDRectangle(842, 1191);
    return new PDRectangle(595, 842);
  }

  public static void insertBlank(File in, File out, int at, String size) throws IOException {
    try (PDDocument src = Doc.open(in, null); PDDocument d = new PDDocument()) {
      int n = src.getNumberOfPages();
      int i = Math.max(0, Math.min(n, at));
      for (int k = 0; k < n; k++) {
        if (k == i) d.addPage(new PDPage(size(size)));
        d.importPage(src.getPage(k));
      }
      if (i >= n) d.addPage(new PDPage(size(size)));
      d.save(out);
    }
  }

  public static void insertFrom(File in, File other, File out, int at) throws IOException {
    try (PDDocument a = Doc.open(in, null); PDDocument b = Doc.open(other, null); PDDocument d = new PDDocument()) {
      int n = a.getNumberOfPages();
      int i = Math.max(0, Math.min(n, at));
      int m = b.getNumberOfPages();
      for (int k = 0; k < n; k++) {
        if (k == i) for (int j = 0; j < m; j++) d.importPage(b.getPage(j));
        d.importPage(a.getPage(k));
      }
      if (i >= n) for (int j = 0; j < m; j++) d.importPage(b.getPage(j));
      d.save(out);
    }
  }

  public static void replacePage(File in, File other, int otherPage, File out, int at) throws IOException {
    try (PDDocument a = Doc.open(in, null); PDDocument b = Doc.open(other, null); PDDocument d = new PDDocument()) {
      int n = a.getNumberOfPages();
      if (n == 0) throw new IOException("الملف الأول بلا صفحات");
      int i = Math.max(0, Math.min(n - 1, at));
      int k = Math.max(0, Math.min(b.getNumberOfPages() - 1, otherPage));
      for (int p = 0; p < n; p++) d.importPage(p == i ? b.getPage(k) : a.getPage(p));
      d.save(out);
    }
  }

  public static void duplicate(File in, File out, int page, int times) throws IOException {
    try (PDDocument src = Doc.open(in, null); PDDocument d = new PDDocument()) {
      int n = src.getNumberOfPages();
      int at = Math.max(0, Math.min(n - 1, page));
      int k = Math.max(1, Math.min(50, times));
      for (int i = 0; i < n; i++) {
        d.importPage(src.getPage(i));            // importPage already adds the page
        if (i == at) for (int t = 0; t < k; t++) d.importPage(src.getPage(at));
      }
      d.save(out);
    }
  }

  /** Every page redrawn at the target paper size, keeping its proportions. */
  public static void resize(File in, File out, String size) throws IOException {
    PDRectangle target = size(size);
    try (PDDocument src = Doc.open(in, null); PDDocument d = new PDDocument()) {
      LayerUtility lu = new LayerUtility(d);
      for (int i = 0; i < src.getNumberOfPages(); i++) {
        PDPage from = src.getPage(i);
        PDPage to = new PDPage(target);
        d.addPage(to);
        PDFormXObject form = lu.importPageAsForm(src, from);
        PDRectangle b = from.getCropBox();
        float sx = (target.getWidth() - 24) / Math.max(1, b.getWidth());
        float sy = (target.getHeight() - 24) / Math.max(1, b.getHeight());
        float s = Math.min(sx, sy);
        float x = (target.getWidth() - b.getWidth() * s) / 2f;
        float y = (target.getHeight() - b.getHeight() * s) / 2f;
        drawForm(d, to, form, x, y, s);
      }
      d.save(out);
    }
  }

  static void drawForm(PDDocument d, PDPage page, PDFormXObject form, float x, float y, float s) throws IOException {
    try (PDPageContentStream cs = new PDPageContentStream(d, page, PDPageContentStream.AppendMode.APPEND, true, true)) {
      cs.saveGraphicsState();
      cs.transform(Matrix.getTranslateInstance(x, y));
      cs.transform(Matrix.getScaleInstance(s, s));
      cs.drawForm(form);
      cs.restoreGraphicsState();
    }
  }

  public static void nup(File in, File out, int perSheet) throws IOException {
    int per = perSheet >= 4 ? 4 : 2;
    PDRectangle sheet = per == 2 ? new PDRectangle(842, 595) : new PDRectangle(595, 842);
    try (PDDocument src = Doc.open(in, null); PDDocument d = new PDDocument()) {
      LayerUtility lu = new LayerUtility(d);
      int n = src.getNumberOfPages();
      for (int start = 0; start < n; start += per) {
        PDPage to = new PDPage(sheet);
        d.addPage(to);
        for (int k = 0; k < per && start + k < n; k++) {
          PDPage from = src.getPage(start + k);
          PDFormXObject form = lu.importPageAsForm(src, from);
          PDRectangle b = from.getCropBox();
          float cw = sheet.getWidth() / (per == 2 ? 2f : 2f);
          float ch = per == 2 ? sheet.getHeight() : sheet.getHeight() / 2f;
          int col = k % 2, row = per == 2 ? 0 : k / 2;
          float s = Math.min((cw - 16) / Math.max(1, b.getWidth()), (ch - 16) / Math.max(1, b.getHeight()));
          float x = col * cw + (cw - b.getWidth() * s) / 2f;
          float y = sheet.getHeight() - (row + 1) * ch + (ch - b.getHeight() * s) / 2f;
          drawForm(d, to, form, x, y, s);
        }
      }
      d.save(out);
    }
  }

  /** Two pages a side, ordered so the sheets fold into a booklet. */
  public static void booklet(File in, File out) throws IOException {
    try (PDDocument src = Doc.open(in, null); PDDocument d = new PDDocument()) {
      LayerUtility lu = new LayerUtility(d);
      int n = src.getNumberOfPages();
      int padded = ((n + 3) / 4) * 4;
      PDRectangle sheet = new PDRectangle(842, 595);
      for (int s = 0; s < padded / 4; s++) {
        int[] order = {padded - 1 - 2 * s, 2 * s, 2 * s + 1, padded - 2 - 2 * s};
        for (int side = 0; side < 2; side++) {
          PDPage to = new PDPage(sheet);
          d.addPage(to);
          for (int k = 0; k < 2; k++) {
            int idx = order[side * 2 + k];
            if (idx < 0 || idx >= n) continue;
            PDPage from = src.getPage(idx);
            PDFormXObject form = lu.importPageAsForm(src, from);
            PDRectangle b = from.getCropBox();
            float cw = sheet.getWidth() / 2f;
            float sc = Math.min((cw - 12) / Math.max(1, b.getWidth()), (sheet.getHeight() - 12) / Math.max(1, b.getHeight()));
            float x = k * cw + (cw - b.getWidth() * sc) / 2f;
            float y = (sheet.getHeight() - b.getHeight() * sc) / 2f;
            drawForm(d, to, form, x, y, sc);
          }
        }
      }
      d.save(out);
    }
  }

  public static void mergeRanges(List<File> ins, List<int[]> ranges, File out) throws IOException {
    List<File> parts = new ArrayList<>();
    try {
      for (int i = 0; i < ins.size(); i++) {
        int[] r = ranges.get(i);
        File part = new File(out.getParentFile(), "mr-" + i + "-" + System.nanoTime() + ".pdf");
        Doc.keep(ins.get(i), part, r, new int[r.length], null);
        parts.add(part);
      }
      Doc.merge(parts, out);
    } finally {
      for (File p : parts) p.delete();
    }
  }

  public static void splitBySize(File in, File zip, long maxBytes) throws IOException {
    int n = Doc.meta(in, null).pages;
    long cap = Math.max(50 * 1024, maxBytes);
    File dir = zip.getParentFile();
    try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(zip))) {
      int start = 0, part = 1;
      while (start < n) {
        int end = start;
        File best = null;
        while (end < n) {
          int[] order = new int[end - start + 1];
          for (int k = 0; k < order.length; k++) order[k] = start + k;
          File test = new File(dir, "szp-" + part + "-" + (end + 1) + ".pdf");
          Doc.keep(in, test, order, new int[order.length], null);
          if (test.length() > cap && end > start) { test.delete(); break; }
          if (best != null) best.delete();
          best = test;
          end++;
          if (best.length() > cap) break;
        }
        if (best == null) break;
        addToZip(z, best, "Mango-" + part + ".pdf");
        best.delete();
        start = end;
        part++;
      }
    }
  }

  // ------------------------------------------------------------------ text on pages

  static void drawImage(PDDocument d, PDPage page, PDImageXObject xo, float cx, float cy, float wFrac,
                        float opacity, float angleDeg) throws IOException {
    PDRectangle box = page.getCropBox();
    int rot = ((page.getRotation() % 360) + 360) % 360;
    boolean swap = rot == 90 || rot == 270;
    float dw = box.getWidth(), dh = box.getHeight();
    float cw = swap ? dh : dw, ch = swap ? dw : dh;
    float[] cp = Doc.contentPoint(rot, cx, cy);
    float tx = cp[0] * cw, ty = cp[1] * ch;
    float dispW = dw * wFrac;
    float dispH = dispW * xo.getHeight() / (float) Math.max(1, xo.getWidth());
    float iw = swap ? dispH : dispW, ih = swap ? dispW : dispH;
    try (PDPageContentStream cs = new PDPageContentStream(d, page, PDPageContentStream.AppendMode.APPEND, true, true)) {
      PDExtendedGraphicsState gs = new PDExtendedGraphicsState();
      gs.setNonStrokingAlphaConstant(opacity);
      cs.saveGraphicsState();
      cs.setGraphicsStateParameters(gs);
      cs.transform(Matrix.getRotateInstance(Math.toRadians(angleDeg - rot), tx, ty));
      cs.drawImage(xo, -iw / 2, -ih / 2, iw, ih);
      cs.restoreGraphicsState();
    }
  }

  static void drawText(Context c, PDDocument d, PDPage page, String s, float cx, float cy, float wFrac,
                       int px, int color) throws IOException {
    if (s == null || s.trim().isEmpty()) return;
    Bitmap b = Doc.textImage(c, s, px, color, 600);
    PDImageXObject xo = LosslessFactory.createFromImage(d, b);
    drawImage(d, page, xo, cx, cy, wFrac, 1f, 0f);
  }

  /** A header line and a footer line, each with {n}, {t} and {date}. */
  public static void headerFooter(Context c, File in, File out, String header, String footer,
                                  int headerPos, int footerPos) throws IOException {
    String date = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(new java.util.Date());
    try (PDDocument d = Doc.open(in, null)) {
      int n = d.getNumberOfPages();
      for (int i = 0; i < n; i++) {
        PDPage p = d.getPage(i);
        String h = fill(header, i + 1, n, date), f = fill(footer, i + 1, n, date);
        float[] a = Doc.anchor(headerPos == 0 ? Doc.POS_TOP_START : headerPos == 1 ? Doc.POS_TOP_END : Doc.POS_CENTER);
        float[] b = Doc.anchor(footerPos == 0 ? Doc.POS_BOTTOM_START : footerPos == 1 ? Doc.POS_BOTTOM_END : Doc.POS_BOTTOM_CENTER);
        if (headerPos == 2) a = new float[]{0.5f, 0.955f};
        drawText(c, d, p, h, a[0], a[1], 0.42f, 84, Color.BLACK);
        drawText(c, d, p, f, b[0], b[1], 0.42f, 84, Color.BLACK);
      }
      d.save(out);
    }
  }

  static String fill(String pattern, int n, int total, String date) {
    if (pattern == null) return "";
    return pattern.replace("{n}", Arabic.num(n)).replace("{t}", Arabic.num(total)).replace("{date}", date);
  }

  /** Bates stamping: prefix, fixed width counter, placed on every page. */
  public static void bates(Context c, File in, File out, String prefix, int start, int digits, int pos) throws IOException {
    try (PDDocument d = Doc.open(in, null)) {
      int n = d.getNumberOfPages();
      for (int i = 0; i < n; i++) {
        StringBuilder s = new StringBuilder(prefix == null ? "" : prefix);
        String num = Integer.toString(start + i);
        while (num.length() < Math.max(1, digits)) num = "0" + num;
        s.append(num);
        float[] a = Doc.anchor(pos == 0 ? Doc.POS_BOTTOM_START : pos == 1 ? Doc.POS_BOTTOM_END : Doc.POS_BOTTOM_CENTER);
        drawText(c, d, d.getPage(i), s.toString(), a[0], a[1], 0.22f, 72, Color.BLACK);
      }
      d.save(out);
    }
  }

  public static void watermarkImage(Context c, File in, File out, Bitmap img, float opacity, boolean tile) throws IOException {
    try (PDDocument d = Doc.open(in, null)) {
      PDImageXObject xo = LosslessFactory.createFromImage(d, img);
      int n = d.getNumberOfPages();
      for (int i = 0; i < n; i++) {
        PDPage page = d.getPage(i);
        if (!tile) { drawImage(d, page, xo, 0.5f, 0.5f, 0.45f, opacity, 0f); continue; }
        PDRectangle box = page.getCropBox();
        int rot = ((page.getRotation() % 360) + 360) % 360;
        float w = box.getWidth() * 0.3f;
        float h = w * img.getHeight() / (float) Math.max(1, img.getWidth());
        try (PDPageContentStream cs = new PDPageContentStream(d, page, PDPageContentStream.AppendMode.APPEND, true, true)) {
          PDExtendedGraphicsState gs = new PDExtendedGraphicsState();
          gs.setNonStrokingAlphaConstant(opacity);
          cs.saveGraphicsState();
          cs.setGraphicsStateParameters(gs);
          for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 3; col++) {
              float x = box.getWidth() * (col * 0.34f + 0.16f);
              float y = box.getHeight() * (row * 0.26f + 0.13f);
              cs.transform(Matrix.getRotateInstance(Math.toRadians(30 - rot), x, y));
              cs.drawImage(xo, -w / 2, -h / 2, w, h);
              cs.transform(Matrix.getRotateInstance(Math.toRadians(-(30 - rot)), x, y));
            }
          }
          cs.restoreGraphicsState();
        }
      }
      d.save(out);
    }
  }

  /** Draws a picture (logo, signature, stamp) over a page range. */
  public static void stampImage(File in, File out, Bitmap img, float wFrac, float cx, float cy,
                                int from, int to) throws IOException {
    try (PDDocument d = Doc.open(in, null)) {
      PDImageXObject xo = LosslessFactory.createFromImage(d, img);
      int n = d.getNumberOfPages();
      int a = Math.max(0, from), b = Math.min(n - 1, to);
      for (int i = a; i <= b; i++) drawImage(d, d.getPage(i), xo, cx, cy, Math.max(0.02f, Math.min(0.95f, wFrac)), 1f, 0f);
      d.save(out);
    }
  }

  public static void freeText(Context c, File in, File out, String text, int page, float cx, float cy,
                              float sizeFrac, int color) throws IOException {
    try (PDDocument d = Doc.open(in, null)) {
      int i = Math.max(0, Math.min(d.getNumberOfPages() - 1, page));
      int px = Math.max(24, Math.round(900 * Math.max(0.05f, sizeFrac)));
      drawText(c, d, d.getPage(i), text, cx, cy, Math.max(0.05f, Math.min(0.9f, sizeFrac)), px, color);
      d.save(out);
    }
  }

  // ------------------------------------------------------------------ annotations

  static int countAnnots(PDDocument d) {
    int n = 0;
    for (int i = 0; i < d.getNumberOfPages(); i++) {
      try { n += d.getPage(i).getAnnotations().size(); } catch (Throwable t) { }
    }
    return n;
  }

  /** One image per page, in order. EXIF turns are honoured; a photo is never stretched. */
  public static void imagesToPdf(List<File> imgs, File out, boolean a4) throws IOException {
    try (PDDocument d = new PDDocument()) {
      for (File f : imgs) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(f.getPath(), o);
        if (o.outWidth <= 0) continue;
        int s = 1;
        while (Math.max(o.outWidth, o.outHeight) / s > 2600) s *= 2;
        o = new BitmapFactory.Options();
        o.inSampleSize = s;
        Bitmap b = BitmapFactory.decodeFile(f.getPath(), o);
        if (b == null) continue;
        int deg = 0;
        try {
          int ori = new android.media.ExifInterface(f.getPath()).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1);
          deg = ori == 6 ? 90 : ori == 3 ? 180 : ori == 8 ? 270 : 0;
        } catch (Throwable ignored) { }
        if (deg != 0) {
          android.graphics.Matrix m = new android.graphics.Matrix();
          m.postRotate(deg);
          Bitmap r = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
          if (r != b) { b.recycle(); b = r; }
        }
        float w = b.getWidth(), h = b.getHeight();
        PDRectangle box;
        if (a4) box = w > h ? new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth()) : PDRectangle.A4;
        else { float k = 595f / Math.max(w, h) * 1.4f; box = new PDRectangle(w * k, h * k); }
        PDPage p = new PDPage(box);
        d.addPage(p);
        float mg = a4 ? 24f : 0f;
        float k = Math.min((box.getWidth() - mg * 2) / w, (box.getHeight() - mg * 2) / h);
        PDImageXObject xo = com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory.createFromImage(d, b, 0.88f);
        try (PDPageContentStream cs = new PDPageContentStream(d, p)) {
          cs.drawImage(xo, (box.getWidth() - w * k) / 2f, (box.getHeight() - h * k) / 2f, w * k, h * k);
        }
        b.recycle();
      }
      if (d.getNumberOfPages() == 0) throw new IOException("لم أستطع قراءة أي صورة");
      d.save(out);
    }
  }

  /** Re-reads a damaged file page by page and writes a fresh one. Returns {rescued, lost}. */
  public static int[] repair(File in, File out) throws IOException {
    int ok = 0, bad = 0;
    try (PDDocument src = Doc.open(in, null); PDDocument dst = new PDDocument()) {
      int n = src.getNumberOfPages();
      for (int i = 0; i < n; i++) {
        try {
          PDPage p = src.getPage(i);
          p.getContents();
          dst.importPage(p);
          ok++;
        } catch (Throwable t) { bad++; }
      }
      if (ok == 0) throw new IOException("لا توجد صفحات يمكن إنقاذها");
      dst.getDocumentInformation().setTitle(src.getDocumentInformation().getTitle());
      dst.save(out);
    }
    return new int[]{ok, bad};
  }

  /** Removes metadata, comments, scripts and auto-open actions. Returns how many things went. */
  public static int clean(File in, File out) throws IOException {
    int n = 0;
    try (PDDocument d = Doc.open(in, null)) {
      n += stripAnnotsKeepingForms(d);
      com.tom_roush.pdfbox.pdmodel.PDDocumentInformation old = d.getDocumentInformation();
      if (old != null && old.getCOSObject().size() > 0) { n += old.getCOSObject().size(); }
      d.setDocumentInformation(new com.tom_roush.pdfbox.pdmodel.PDDocumentInformation());
      com.tom_roush.pdfbox.pdmodel.PDDocumentCatalog cat = d.getDocumentCatalog();
      if (cat.getCOSObject().containsKey(COSName.METADATA)) { cat.getCOSObject().removeItem(COSName.METADATA); n++; }
      if (cat.getCOSObject().containsKey(COSName.OPEN_ACTION)) { cat.getCOSObject().removeItem(COSName.OPEN_ACTION); n++; }
      if (cat.getCOSObject().containsKey(COSName.AA)) { cat.getCOSObject().removeItem(COSName.AA); n++; }
      if (cat.getCOSObject().containsKey(COSName.getPDFName("Names"))) {
        try {
          PDDocumentNameDictionary nm = cat.getNames();
          if (nm != null && nm.getCOSObject().containsKey(COSName.getPDFName("JavaScript"))) {
            nm.getCOSObject().removeItem(COSName.getPDFName("JavaScript")); n++;
          }
        } catch (Throwable ignored) { }
      }
      d.save(out);
    }
    return n;
  }

  private static int stripAnnotsKeepingForms(PDDocument d) {
    int n = 0;
    for (int i = 0; i < d.getNumberOfPages(); i++) {
      try {
        List<PDAnnotation> keep = new ArrayList<>();
        for (PDAnnotation a : d.getPage(i).getAnnotations()) {
          if (a instanceof PDAnnotationWidget) keep.add(a); else n++;
        }
        d.getPage(i).setAnnotations(keep);
      } catch (Throwable ignored) { }
    }
    return n;
  }

  public static int stripAnnots(File in, File out) throws IOException {
    int removed;
    try (PDDocument d = Doc.open(in, null)) {
      removed = countAnnots(d);
      for (int i = 0; i < d.getNumberOfPages(); i++) {
        try { d.getPage(i).getAnnotations().clear(); } catch (Throwable t) { }
      }
      d.save(out);
    }
    return removed;
  }

  public static void addNote(File in, File out, String text, int page, float cx, float cy) throws IOException {
    try (PDDocument d = Doc.open(in, null)) {
      PDPage p = d.getPage(Math.max(0, Math.min(d.getNumberOfPages() - 1, page)));
      PDRectangle box = p.getCropBox();
      PDAnnotationText note = new PDAnnotationText();
      note.setContents(text);
      note.setName(PDAnnotationText.NAME_NOTE);
      note.setPrinted(true);
      float x = box.getLowerLeftX() + box.getWidth() * clamp01(cx), y = box.getLowerLeftY() + box.getHeight() * clamp01(cy);
      note.setRectangle(new PDRectangle(x, y, 22, 22));
      p.getAnnotations().add(note);
      d.save(out);
    }
  }

  public static void addLink(File in, File out, String url, int page, float cx, float cy, float wFrac, float hFrac) throws IOException {
    try (PDDocument d = Doc.open(in, null)) {
      PDPage p = d.getPage(Math.max(0, Math.min(d.getNumberOfPages() - 1, page)));
      PDRectangle box = p.getCropBox();
      float w = box.getWidth() * Math.max(0.03f, Math.min(0.9f, wFrac));
      float h = box.getHeight() * Math.max(0.02f, Math.min(0.5f, hFrac));
      float x = box.getLowerLeftX() + box.getWidth() * clamp01(cx) - w / 2f;
      float y = box.getLowerLeftY() + box.getHeight() * clamp01(cy) - h / 2f;
      PDAnnotationLink link = new PDAnnotationLink();
      link.setRectangle(new PDRectangle(x, y, w, h));
      PDActionURI uri = new PDActionURI();
      uri.setURI(url);
      link.setAction(uri);
      p.getAnnotations().add(link);
      d.save(out);
    }
  }

  // ------------------------------------------------------------------ images and attachments

  public static int extractImages(File in, File zip) throws IOException {
    int count = 0;
    try (PDDocument d = Doc.open(in, null); ZipOutputStream z = new ZipOutputStream(new FileOutputStream(zip))) {
      IdentityHashMap<Object, Boolean> seen = new IdentityHashMap<>();
      for (int i = 0; i < d.getNumberOfPages(); i++) {
        PDResources res;
        try { res = d.getPage(i).getResources(); } catch (Throwable t) { continue; }
        if (res == null) continue;
        for (COSName nm : res.getXObjectNames()) {
          Object xo;
          try { xo = res.getXObject(nm); } catch (Throwable t) { continue; }
          if (!(xo instanceof PDImageXObject)) continue;
          if (seen.containsKey(((PDImageXObject) xo).getCOSObject())) continue;
          seen.put(((PDImageXObject) xo).getCOSObject(), true);
          Bitmap b;
          try { b = ((PDImageXObject) xo).getImage(); } catch (Throwable t) { continue; }
          if (b == null) continue;
          count++;
          z.putNextEntry(new ZipEntry("image-" + count + "-p" + (i + 1) + ".png"));
          ByteArrayOutputStream bo = new ByteArrayOutputStream();
          b.compress(Bitmap.CompressFormat.PNG, 100, bo);
          z.write(bo.toByteArray());
          z.closeEntry();
        }
      }
    }
    return count;
  }

  public static void attach(File in, File out, File payload, String name) throws IOException {
    try (PDDocument d = Doc.open(in, null)) {
      PDDocumentNameDictionary names = d.getDocumentCatalog().getNames();
      if (names == null) { names = new PDDocumentNameDictionary(d.getDocumentCatalog()); d.getDocumentCatalog().setNames(names); }
      PDEmbeddedFilesNameTreeNode ef = names.getEmbeddedFiles();
      if (ef == null) { ef = new PDEmbeddedFilesNameTreeNode(); names.setEmbeddedFiles(ef); }
      Map<String, PDComplexFileSpecification> map = ef.getNames() == null ? new HashMap<>() : new HashMap<>(ef.getNames());
      String nm = name == null || name.trim().isEmpty() ? payload.getName() : name.trim();
      PDComplexFileSpecification spec = new PDComplexFileSpecification();
      spec.setFile(nm);
      spec.setFileUnicode(nm);
      try (InputStream is = new FileInputStream(payload)) {
        PDEmbeddedFile efile = new PDEmbeddedFile(d, is);
        efile.setSubtype("application/octet-stream");
        efile.setSize((int) payload.length());
        spec.setEmbeddedFile(efile);
      }
      map.put(nm, spec);
      ef.setNames(map);
      d.save(out);
    }
  }

  public static List<String> attachmentNames(File in) throws IOException {
    List<String> out = new ArrayList<>();
    try (PDDocument d = Doc.open(in, null)) {
      PDDocumentNameDictionary names = d.getDocumentCatalog().getNames();
      if (names == null) return out;
      PDEmbeddedFilesNameTreeNode ef = names.getEmbeddedFiles();
      if (ef == null || ef.getNames() == null) return out;
      out.addAll(ef.getNames().keySet());
    }
    return out;
  }

  public static int extractAttachments(File in, File zip) throws IOException {
    int count = 0;
    try (PDDocument d = Doc.open(in, null); ZipOutputStream z = new ZipOutputStream(new FileOutputStream(zip))) {
      PDDocumentNameDictionary names = d.getDocumentCatalog().getNames();
      if (names == null) return 0;
      PDEmbeddedFilesNameTreeNode ef = names.getEmbeddedFiles();
      if (ef == null || ef.getNames() == null) return 0;
      for (Map.Entry<String, PDComplexFileSpecification> e : ef.getNames().entrySet()) {
        PDEmbeddedFile file = e.getValue() == null ? null : e.getValue().getEmbeddedFile();
        if (file == null) continue;
        count++;
        z.putNextEntry(new ZipEntry(e.getKey()));
        try (InputStream is = file.createInputStream()) {
          byte[] b = new byte[64 * 1024];
          int n;
          while ((n = is.read(b)) > 0) z.write(b, 0, n);
        }
        z.closeEntry();
      }
    }
    return count;
  }

  // ------------------------------------------------------------------ security, labels, forms

  public static void permissions(File in, File out, String owner, boolean allowPrint, boolean allowCopy) throws IOException {
    try (PDDocument d = Doc.open(in, null)) {
      AccessPermission ap = new AccessPermission();
      ap.setCanPrint(allowPrint);
      ap.setCanExtractContent(allowCopy);
      ap.setCanModify(false);
      ap.setCanModifyAnnotations(false);
      ap.setCanFillInForm(true);
      StandardProtectionPolicy p = new StandardProtectionPolicy(owner, "", ap);
      p.setEncryptionKeyLength(128);
      p.setPermissions(ap);
      d.protect(p);
      d.save(out);
    }
  }

  public static void pageLabels(File in, File out, String style, int start) throws IOException {
    try (PDDocument d = Doc.open(in, null)) {
      PDPageLabels labels = new PDPageLabels(d);
      PDPageLabelRange r = new PDPageLabelRange();
      r.setStyle("roman".equals(style) ? PDPageLabelRange.STYLE_ROMAN_LOWER
          : "letters".equals(style) ? PDPageLabelRange.STYLE_LETTERS_UPPER : PDPageLabelRange.STYLE_DECIMAL);
      r.setStart(Math.max(1, start));
      r.setPrefix("");
      labels.setLabelItem(0, r);
      d.getDocumentCatalog().setPageLabels(labels);
      d.save(out);
    }
  }

  public static List<String> formFields(File in) throws IOException {
    List<String> out = new ArrayList<>();
    try (PDDocument d = Doc.open(in, null)) {
      PDAcroForm form = d.getDocumentCatalog().getAcroForm();
      if (form == null) return out;
      for (PDField f : form.getFields()) {
        out.add(f.getFullyQualifiedName());
      }
    }
    return out;
  }

  static boolean arabicText(String s) {
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if ((c >= 0x0600 && c <= 0x06FF) || (c >= 0x0750 && c <= 0x077F)
          || (c >= 0xFB50 && c <= 0xFEFF) || c >= 0x0600 && c <= 0x08FF) return true;
    }
    return false;
  }

  static PDField findField(PDAcroForm form, String key) {
    PDField f = form.getField(key);
    if (f != null) return f;
    String want = key.trim();
    for (java.util.Iterator<PDField> it = form.getFieldIterator(); it.hasNext(); ) {
      PDField g = it.next();
      String n = g.getFullyQualifiedName();
      if (n == null) continue;
      if (n.equalsIgnoreCase(want) || n.endsWith("." + want) || n.equalsIgnoreCase(want.replace(' ', '_'))) return g;
    }
    return null;
  }

  static void setFieldValue(PDField f, String v) throws IOException {
    if (f instanceof PDCheckBox) {
      String t = v.trim();
      if (t.equals("1") || t.equalsIgnoreCase("true") || t.equals("نعم") || t.equalsIgnoreCase("yes")
          || t.equals("✓") || t.equalsIgnoreCase("on")) ((PDCheckBox) f).check();
      else ((PDCheckBox) f).unCheck();
    } else if (f instanceof PDRadioButton) {
      ((PDRadioButton) f).setValue(v);
    } else if (f instanceof PDChoice) {
      ((PDChoice) f).setValue(v);
    } else {
      f.setValue(v);
    }
  }

  /**
   * Writes a value into a field that the base-14 fonts cannot encode (Arabic, emoji): the text is
   * painted into the widget rectangle as an image and the widget is retired, so the page keeps the
   * value even in viewers that never regenerate appearances.
   */
  static boolean paintFieldText(Context c, PDDocument d, PDAcroForm form, PDField f, String v) throws IOException {
    if (v == null) return false;
    boolean kept = false;
    try {                                   // keep the text in the field so it can still be copied out
      f.getCOSObject().setString(COSName.V, v);
      kept = v.equals(f.getValueAsString());
    } catch (Throwable t) { }
    if (c == null || v.trim().isEmpty()) return kept;
    boolean any = false;
    for (PDAnnotationWidget w : f.getWidgets()) {
      PDRectangle r = w.getRectangle();
      if (r == null || r.getWidth() < 4 || r.getHeight() < 4) continue;
      PDPage host = null;
      for (int i = 0; i < d.getNumberOfPages() && host == null; i++) {
        try {
          for (PDAnnotation a : d.getPage(i).getAnnotations()) {
            if (a.getCOSObject() == w.getCOSObject()) { host = d.getPage(i); break; }
          }
        } catch (IOException e) { }
      }
      if (host == null) continue;
      int px = Math.max(24, Math.round(r.getHeight() * 3f));
      Bitmap b = Doc.textImage(c, v, px, Color.BLACK, 600);
      PDImageXObject xo = LosslessFactory.createFromImage(d, b);
      float maxW = r.getWidth() - 4, maxH = r.getHeight() * 0.8f;
      float scale = Math.min(maxH / b.getHeight(), maxW / (float) b.getWidth());
      float iw = b.getWidth() * scale, ih = b.getHeight() * scale;
      float x = r.getLowerLeftX() + 2 + (maxW - iw) / 2f;
      float y = r.getLowerLeftY() + (r.getHeight() - ih) / 2f;
      try (PDPageContentStream cs = new PDPageContentStream(d, host, PDPageContentStream.AppendMode.APPEND, true, true)) {
        cs.drawImage(xo, x, y, iw, ih);
      } catch (IOException e) {
        continue;
      }
      any = true;
    }
    if (!any) return false;
    for (PDAnnotationWidget w : f.getWidgets()) {
      for (int i = 0; i < d.getNumberOfPages(); i++) {
        try {
          java.util.List<PDAnnotation> ann = d.getPage(i).getAnnotations();
          for (int j = ann.size() - 1; j >= 0; j--) {
            if (ann.get(j).getCOSObject() == w.getCOSObject()) ann.remove(j);
          }
        } catch (IOException e) { }
      }
    }
    return true;
  }

  public static int fillForm(Context c, File in, File out, Map<String, String> vals, boolean flatten) throws IOException {
    int filled = 0;
    try (PDDocument d = Doc.open(in, null)) {
      PDAcroForm form = d.getDocumentCatalog().getAcroForm();
      if (form == null) throw new IOException("لا يوجد نموذج في هذا الملف");
      PDResources res = form.getDefaultResources();
      if (res == null) { res = new PDResources(); form.setDefaultResources(res); }
      try { res.put(COSName.getPDFName("Helv"), com.tom_roush.pdfbox.pdmodel.font.PDType1Font.HELVETICA); } catch (Throwable t) { }
      if (form.getDefaultAppearance() == null || form.getDefaultAppearance().trim().isEmpty()) {
        form.setDefaultAppearance("/Helv 12 Tf 0 g");
      }
      for (Map.Entry<String, String> e : vals.entrySet()) {
        PDField f = findField(form, e.getKey());
        if (f == null) continue;
        String v = e.getValue() == null ? "" : e.getValue();
        boolean ok = false;
        if (!arabicText(v)) {
          try {
            if (f instanceof PDVariableText && (((PDVariableText) f).getDefaultAppearance() == null
                || ((PDVariableText) f).getDefaultAppearance().trim().isEmpty())) {
              ((PDVariableText) f).setDefaultAppearance("/Helv 12 Tf 0 g");
            }
            setFieldValue(f, v);
            ok = true;
          } catch (Throwable t) {
            ok = false;
          }
        }
        if (!ok) {
          try { ok = paintFieldText(c, d, form, f, v); } catch (Throwable t) { ok = false; }
        }
        if (ok) filled++;
      }
      try { form.refreshAppearances(); } catch (Throwable t) { }
      if (flatten) {
        try { form.flatten(); } catch (Throwable t) { }
        try {
          if (!form.getFields().isEmpty()) {   // fields painted as images have no widget to flatten
            com.tom_roush.pdfbox.cos.COSBase fb = form.getCOSObject().getDictionaryObject(COSName.FIELDS);
            if (fb instanceof com.tom_roush.pdfbox.cos.COSArray) {
              com.tom_roush.pdfbox.cos.COSArray arr = (com.tom_roush.pdfbox.cos.COSArray) fb;
              while (arr.size() > 0) arr.remove(0);
            }
          }
          if (form.getFields().isEmpty()) d.getDocumentCatalog().setAcroForm(null);
        } catch (Throwable t) { }
      }
      d.save(out);
    }
    return filled;
  }

  public static int fillForm(File in, File out, Map<String, String> vals, boolean flatten) throws IOException {
    return fillForm(null, in, out, vals, flatten);
  }

  public static void flatten(File in, File out) throws IOException {
    try (PDDocument d = Doc.open(in, null)) {
      PDAcroForm form = d.getDocumentCatalog().getAcroForm();
      if (form == null) throw new IOException("لا يوجد نموذج في هذا الملف");
      form.flatten();
      d.save(out);
    }
  }

  public static Bitmap decode(File f) {
    return BitmapFactory.decodeFile(f.getAbsolutePath());
  }

  static Map<String, String> map() { return new LinkedHashMap<>(); }
}
