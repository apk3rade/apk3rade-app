package online.mangoad.mangopdf;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;

import com.tom_roush.pdfbox.cos.COSName;
import com.tom_roush.pdfbox.cos.COSStream;
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.pdmodel.PDPage;
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream;
import com.tom_roush.pdfbox.pdmodel.PDResources;
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle;
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission;
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy;
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory;
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory;
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject;
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState;
import com.tom_roush.pdfbox.text.PDFTextStripper;
import com.tom_roush.pdfbox.util.Matrix;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/** Everything the app does to a document, in one place. All calls are blocking: run them off the UI thread. */
public final class Doc {

  public static final int POS_CENTER = 0, POS_BOTTOM_CENTER = 1, POS_BOTTOM_START = 2, POS_BOTTOM_END = 3,
      POS_TOP_START = 4, POS_TOP_END = 5;

  public static final class Meta {
    public int pages;
    public String title;
    public float[] w, h;
    public long size;
    public boolean encrypted;
  }

  public static PDDocument open(File f, String pw) throws IOException {
    return pw == null || pw.isEmpty() ? PDDocument.load(f) : PDDocument.load(f, pw);
  }

  /** True when the file opens only with a password the user has not given. */
  public static boolean needsPassword(File f) {
    try (PDDocument d = PDDocument.load(f)) { return false; }
    catch (com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException e) { return true; }
    catch (Throwable t) { return false; }
  }

  public static Meta meta(File f, String pw) throws IOException {
    Meta m = new Meta();
    m.size = f.length();
    try (PDDocument d = open(f, pw)) {
      m.pages = d.getNumberOfPages();
      m.w = new float[m.pages];
      m.h = new float[m.pages];
      for (int i = 0; i < m.pages; i++) {
        PDRectangle b = d.getPage(i).getCropBox();
        m.w[i] = b.getWidth();
        m.h[i] = b.getHeight();
      }
      try { m.title = d.getDocumentInformation().getTitle(); } catch (Throwable t) { }
    }
    return m;
  }

  public static void decrypt(File in, String pw, File out) throws IOException {
    try (PDDocument d = open(in, pw)) {
      d.setAllSecurityToBeRemoved(true);
      d.save(out);
    }
  }

  /** Writes a new document holding the given source pages, in that order, each turned by its extra rotation. */
  public static void keep(File in, File out, int[] order, int[] extraRot, String pw) throws IOException {
    try (PDDocument src = open(in, pw); PDDocument dst = new PDDocument()) {
      for (int k = 0; k < order.length; k++) {
        PDPage p = dst.importPage(src.getPage(order[k]));
        int r = extraRot == null ? 0 : extraRot[k];
        if (r != 0) p.setRotation(((p.getRotation() + r) % 360 + 360) % 360);
      }
      dst.save(out);
    }
  }

  public static void merge(List<File> ins, File out) throws IOException {
    PDFMergerUtility m = new PDFMergerUtility();
    for (File f : ins) m.addSource(f);
    m.setDestinationFileName(out.getAbsolutePath());
    m.mergeDocuments(null);
  }

  /** Sets the document title shown by other readers. */
  public static void setTitle(File in, File out, String title, String pw) throws IOException {
    try (PDDocument d = open(in, pw)) {
      d.getDocumentInformation().setTitle(title);
      d.save(out);
    }
  }

  public static void protect(File in, File out, String user, String owner, String pw) throws IOException {
    try (PDDocument d = open(in, pw)) {
      AccessPermission ap = new AccessPermission();
      StandardProtectionPolicy p = new StandardProtectionPolicy(owner == null || owner.isEmpty() ? user : owner, user, ap);
      p.setEncryptionKeyLength(128);
      p.setPermissions(ap);
      d.protect(p);
      d.save(out);
    }
  }

  public static void unprotect(File in, File out, String pw) throws IOException { decrypt(in, pw, out); }

  /** One string per page, for the in-document search. */
  public static String[] texts(File f, String pw) {
    try (PDDocument d = open(f, pw)) {
      String[] out = new String[d.getNumberOfPages()];
      PDFTextStripper s = new PDFTextStripper();
      s.setSortByPosition(true);
      for (int i = 0; i < out.length; i++) {
        s.setStartPage(i + 1);
        s.setEndPage(i + 1);
        try { out[i] = s.getText(d); } catch (Throwable t) { out[i] = ""; }
      }
      return out;
    } catch (Throwable t) {
      return new String[0];
    }
  }

  // ---------------------------------------------------------------- drawing

  /** Draws a text string into a transparent bitmap, so the device's own Arabic shaping is used. */
  public static Bitmap textImage(Context c, String text, int px, int color, int weight) {
    Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    p.setTypeface(Theme.face(weight));
    p.setTextSize(px);
    p.setColor(color);
    p.setTextAlign(Paint.Align.LEFT);
    float w = p.measureText(text);
    Paint.FontMetrics fm = p.getFontMetrics();
    int pad = Math.max(2, px / 10);
    int bw = Math.max(1, (int) Math.ceil(w) + pad * 2);
    int bh = Math.max(1, (int) Math.ceil(fm.descent - fm.ascent) + pad * 2);
    Bitmap b = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
    Canvas cv = new Canvas(b);
    cv.drawText(text, pad, pad - fm.ascent, p);
    return b;
  }

  /** Normalised display-space anchor for a placement constant, with the content point it maps to. */
  static float[] anchor(int pos) {
    switch (pos) {
      case POS_BOTTOM_CENTER: return new float[]{0.5f, 0.045f};
      case POS_BOTTOM_START: return new float[]{0.78f, 0.045f};
      case POS_BOTTOM_END: return new float[]{0.22f, 0.045f};
      case POS_TOP_START: return new float[]{0.78f, 0.955f};
      case POS_TOP_END: return new float[]{0.22f, 0.955f};
      default: return new float[]{0.5f, 0.5f};
    }
  }

  /** Maps a display-space point (u from left, v from bottom) into unrotated content space. */
  static float[] contentPoint(int rot, float u, float v) {
    switch (((rot % 360) + 360) % 360) {
      case 90: return new float[]{1 - v, u};
      case 180: return new float[]{1 - u, 1 - v};
      case 270: return new float[]{v, 1 - u};
      default: return new float[]{u, v};
    }
  }

  /**
   * Stamps one image onto pages from..to. Sizes and anchors are given in the page as the reader sees it,
   * and the stamp is counter-rotated on rotated pages so it always reads upright.
   */
  public static void stamp(File in, File out, Bitmap img, float wFrac, float cx, float cy, float angleDeg,
                           float opacity, int from, int to, String pw) throws IOException {
    try (PDDocument d = open(in, pw)) {
      PDImageXObject xo = LosslessFactory.createFromImage(d, img);
      int n = d.getNumberOfPages();
      int a = Math.max(0, from), b = Math.min(n - 1, to);
      for (int i = a; i <= b; i++) {
        PDPage page = d.getPage(i);
        PDRectangle box = page.getCropBox();
        int rot = ((page.getRotation() % 360) + 360) % 360;
        boolean swap = rot == 90 || rot == 270;
        float dw = box.getWidth(), dh = box.getHeight();     // display size
        float cw = swap ? dh : dw, ch = swap ? dw : dh;      // content size
        float[] cp = contentPoint(rot, cx, cy);
        float tx = cp[0] * cw, ty = cp[1] * ch;
        float dispW = dw * wFrac;
        float dispH = dispW * img.getHeight() / (float) img.getWidth();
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
      d.save(out);
    }
  }

  /** Diagonal or tiled text watermark across a page range. */
  public static void watermark(Context c, File in, File out, String text, float opacity, float sizeFrac,
                               boolean tile, int from, int to, String pw) throws IOException {
    int px = Math.max(40, (int) (900 * Math.min(1f, sizeFrac)));
    Bitmap t = textImage(c, text, px, Color.BLACK, 600);
    if (tile) {
      try (PDDocument d = open(in, pw)) {
        PDImageXObject xo = LosslessFactory.createFromImage(d, t);
        for (int i = Math.max(0, from); i <= Math.min(d.getNumberOfPages() - 1, to); i++) {
          PDPage page = d.getPage(i);
          PDRectangle box = page.getCropBox();
          int rot = ((page.getRotation() % 360) + 360) % 360;
          try (PDPageContentStream cs = new PDPageContentStream(d, page, PDPageContentStream.AppendMode.APPEND, true, true)) {
            PDExtendedGraphicsState gs = new PDExtendedGraphicsState();
            gs.setNonStrokingAlphaConstant(opacity);
            cs.saveGraphicsState();
            cs.setGraphicsStateParameters(gs);
            float w = box.getWidth() * 0.42f;
            float h = w * t.getHeight() / (float) t.getWidth();
            for (int row = -1; row < 5; row++) {
              for (int col = -1; col < 4; col++) {
                float x = box.getWidth() * (col * 0.34f + 0.1f);
                float y = box.getHeight() * (row * 0.24f + 0.12f);
                cs.transform(Matrix.getRotateInstance(Math.toRadians(35 - rot), x, y));
                cs.drawImage(xo, -w / 2, -h / 2, w, h);
                cs.transform(Matrix.getRotateInstance(Math.toRadians(-(35 - rot)), x, y));
              }
            }
            cs.restoreGraphicsState();
          }
        }
        d.save(out);
      }
      return;
    }
    stamp(in, out, t, 0.62f * Math.max(0.5f, sizeFrac) + 0.12f, 0.5f, 0.5f, 35, opacity, from, to, pw);
  }

  /** Page numbers in the chosen corner; pattern may contain {n} and {t}. */
  public static void numbers(Context c, File in, File out, String pattern, int pos, int from, int to, String pw) throws IOException {
    try (PDDocument d = open(in, pw)) {
      int n = d.getNumberOfPages();
      for (int i = Math.max(0, from); i <= Math.min(n - 1, to); i++) {
        String s = pattern.replace("{n}", Arabic.num(i + 1)).replace("{t}", Arabic.num(n));
        Bitmap t = textImage(c, s, 90, Color.BLACK, 500);
        PDImageXObject xo = LosslessFactory.createFromImage(d, t);
        PDPage page = d.getPage(i);
        PDRectangle box = page.getCropBox();
        int rot = ((page.getRotation() % 360) + 360) % 360;
        boolean swap = rot == 90 || rot == 270;
        float dw = box.getWidth(), dh = box.getHeight();
        float cw = swap ? dh : dw, ch = swap ? dw : dh;
        float[] a = anchor(pos);
        float[] cp = contentPoint(rot, a[0], a[1]);
        float dispW = dw * 0.16f;
        float dispH = dispW * t.getHeight() / (float) t.getWidth();
        float iw = swap ? dispH : dispW, ih = swap ? dispW : dispH;
        try (PDPageContentStream cs = new PDPageContentStream(d, page, PDPageContentStream.AppendMode.APPEND, true, true)) {
          cs.saveGraphicsState();
          cs.transform(Matrix.getRotateInstance(Math.toRadians(-rot), cp[0] * cw, cp[1] * ch));
          cs.drawImage(xo, -iw / 2, -ih / 2, iw, ih);
          cs.restoreGraphicsState();
        }
      }
      d.save(out);
    }
  }

  /**
   * Rewrites the document, re-encoding large photographic images as smaller JPEGs in place, so no
   * orphaned streams are left behind. Returns the new file size.
   */
  public static long compress(File in, File out, int maxPx, int quality, String pw) throws IOException {
    try (PDDocument d = open(in, pw)) {
      for (int i = 0; i < d.getNumberOfPages(); i++) {
        PDResources res;
        try { res = d.getPage(i).getResources(); } catch (Throwable t) { continue; }
        if (res == null) continue;
        List<COSName> names = new ArrayList<>();
        for (COSName nm : res.getXObjectNames()) names.add(nm);
        for (COSName nm : names) {
          PDImageXObject img;
          try {
            com.tom_roush.pdfbox.pdmodel.graphics.PDXObject xo = res.getXObject(nm);
            if (!(xo instanceof PDImageXObject)) continue;
            img = (PDImageXObject) xo;
          } catch (Throwable t) { continue; }
          try {
            COSStream cs0 = img.getCOSObject();
            if (cs0 == null) continue;
            if (img.getWidth() <= 0 || img.getHeight() <= 0) continue;
            boolean masked = cs0.containsKey(COSName.SMASK) || cs0.containsKey(COSName.MASK);
            if (masked) continue;
            int longest = Math.max(img.getWidth(), img.getHeight());
            if (longest <= maxPx) continue;
            float sc = maxPx / (float) longest;
            Bitmap bm = img.getImage();
            if (bm == null) continue;
            int w = Math.max(1, Math.round(bm.getWidth() * sc));
            int h = Math.max(1, Math.round(bm.getHeight() * sc));
            Bitmap small = Bitmap.createScaledBitmap(bm, w, h, true);
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            small.compress(Bitmap.CompressFormat.JPEG, quality, bo);
            COSStream cs = (COSStream) img.getCOSObject();
            cs.setItem(COSName.FILTER, COSName.DCT_DECODE);
            cs.setItem(COSName.WIDTH, com.tom_roush.pdfbox.cos.COSInteger.get(w));
            cs.setItem(COSName.HEIGHT, com.tom_roush.pdfbox.cos.COSInteger.get(h));
            cs.setItem(COSName.BITS_PER_COMPONENT, com.tom_roush.pdfbox.cos.COSInteger.get(8));
            cs.removeItem(COSName.DECODE);
            cs.removeItem(COSName.FILTER);
            cs.removeItem(COSName.DECODE_PARMS);
            try (OutputStream os = cs.createRawOutputStream()) { os.write(bo.toByteArray()); }
            cs.setItem(COSName.FILTER, COSName.DCT_DECODE);
            cs.setItem(COSName.COLORSPACE, COSName.DEVICERGB);
            if (small != bm) small.recycle();
          } catch (Throwable t) {
            // A single awkward image must never fail the whole file.
          }
        }
      }
      d.save(out);
    }
    return out.length();
  }
}
