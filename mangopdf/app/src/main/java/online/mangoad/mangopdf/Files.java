package online.mangoad.mangopdf;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.MessageDigest;

/** Storage plumbing: SAF picking, cache copies, saving through the system picker, sharing. */
public final class Files {
  public static final int OPEN = 1101, OPEN_MULTI = 1102, SAVE = 1103, OPEN_TOOL = 1104, MERGE_PICK = 1105,
      OPEN_OTHER = 1106, OPEN_IMG = 1107, OPEN_ANY = 1108, PICK_IMAGES = 1109;

  public static void pick(Activity a, int req) {
    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
    i.addCategory(Intent.CATEGORY_OPENABLE);
    i.setType("application/pdf");
    i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/pdf"});
    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
    a.startActivityForResult(i, req);
  }

  public static void pickMany(Activity a, int req) {
    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
    i.addCategory(Intent.CATEGORY_OPENABLE);
    i.setType("application/pdf");
    i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/pdf"});
    i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
    a.startActivityForResult(i, req);
  }

  public static void pickImage(Activity a, int req) {
    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
    i.addCategory(Intent.CATEGORY_OPENABLE);
    i.setType("image/*");
    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
    a.startActivityForResult(i, req);
  }

  public static void pickImages(Activity a, int req) {
    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
    i.addCategory(Intent.CATEGORY_OPENABLE);
    i.setType("image/*");
    i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
    a.startActivityForResult(i, req);
  }

  public static void pickAny(Activity a, int req) {
    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
    i.addCategory(Intent.CATEGORY_OPENABLE);
    i.setType("*/*");
    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
    a.startActivityForResult(i, req);
  }

  /** Copies any picked document (not only PDFs) into cache and keeps its real name. */
  public static File cacheAny(Context c, Uri u, String name) throws Exception {
    File f = new File(work(c), hash(u.toString()) + "-" + (name == null ? "file" : name.replaceAll("[\\/:*?\"<>|]", "-")));
    if (f.exists() && f.length() > 0) return f;
    try (InputStream in = c.getContentResolver().openInputStream(u); OutputStream out = new FileOutputStream(f)) {
      if (in == null) throw new Exception("تعذّر قراءة الملف");
      byte[] b = new byte[64 * 1024];
      int n;
      while ((n = in.read(b)) > 0) out.write(b, 0, n);
    }
    return f;
  }

  public static void shareFile(Activity a, File f, String mime, String title) {
    Intent i = new Intent(Intent.ACTION_SEND);
    i.setType(mime);
    i.putExtra(Intent.EXTRA_STREAM, shareUri(a, f));
    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
    a.startActivity(Intent.createChooser(i, title));
  }

  public static void keepAccess(Activity a, Intent data) {
    try {
      if (data != null && data.getData() != null)
        a.getContentResolver().takePersistableUriPermission(data.getData(), Intent.FLAG_GRANT_READ_URI_PERMISSION);
    } catch (Throwable t) { }
  }

  public static String name(Context c, Uri u) {
    String n = null;
    try (Cursor cur = c.getContentResolver().query(u, null, null, null, null)) {
      if (cur != null && cur.moveToFirst()) {
        int i = cur.getColumnIndex(OpenableColumns.DISPLAY_NAME);
        if (i >= 0) n = cur.getString(i);
      }
    } catch (Throwable t) { }
    if (n == null) {
      n = u.getLastPathSegment();
      if (n == null) n = "document.pdf";
      int s = n.lastIndexOf('/');
      if (s >= 0) n = n.substring(s + 1);
    }
    if (!n.toLowerCase().endsWith(".pdf")) n = n + ".pdf";
    return n;
  }

  public static long size(Context c, Uri u) {
    try (Cursor cur = c.getContentResolver().query(u, null, null, null, null)) {
      if (cur != null && cur.moveToFirst()) {
        int i = cur.getColumnIndex(OpenableColumns.SIZE);
        if (i >= 0 && !cur.isNull(i)) return cur.getLong(i);
      }
    } catch (Throwable t) { }
    return 0;
  }

  public static String hash(String s) {
    try {
      byte[] d = MessageDigest.getInstance("SHA-1").digest(s.getBytes("UTF-8"));
      StringBuilder b = new StringBuilder();
      for (int i = 0; i < 8; i++) b.append(String.format("%02x", d[i]));
      return b.toString();
    } catch (Exception e) { return "x" + Integer.toHexString(s.hashCode()); }
  }

  public static File work(Context c) { File d = new File(c.getCacheDir(), "work"); d.mkdirs(); return d; }
  public static File thumbs(Context c) { File d = new File(c.getCacheDir(), "thumbs"); d.mkdirs(); return d; }

  /** Copies a picked document into app cache and returns it. Same source keeps the same name, so the cache is reused. */
  public static File cache(Context c, Uri u) throws Exception {
    File f = new File(work(c), hash(u.toString()) + ".pdf");
    if (f.exists() && f.length() > 0) return f;
    File tmp = new File(f.getAbsolutePath() + ".part");
    try (InputStream in = c.getContentResolver().openInputStream(u); OutputStream out = new FileOutputStream(tmp)) {
      if (in == null) throw new Exception("تعذّر قراءة الملف");
      byte[] b = new byte[64 * 1024];
      int n;
      while ((n = in.read(b)) > 0) out.write(b, 0, n);
    }
    if (!tmp.renameTo(f)) { copy(tmp, f); tmp.delete(); }
    return f;
  }

  public static File temp(Context c, String name) {
    String base = name == null ? "doc" : name.replaceAll("[\\\\/:*?\"<>|]", "-");
    if (base.toLowerCase().endsWith(".pdf")) base = base.substring(0, base.length() - 4);
    return new File(work(c), base + "-" + System.currentTimeMillis() % 100000 + ".pdf");
  }

  public static void copy(File a, File b) throws Exception {
    try (InputStream in = new FileInputStream(a); OutputStream out = new FileOutputStream(b)) {
      byte[] buf = new byte[64 * 1024];
      int n;
      while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
    }
  }

  public static void saveAs(Activity a, File src, String suggestedName, int req) {
    saveAsMime(a, suggestedName, "application/pdf", req);
  }

  public static void saveAsMime(Activity a, String suggestedName, String mime, int req) {
    Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
    i.addCategory(Intent.CATEGORY_OPENABLE);
    i.setType(mime);
    i.putExtra(Intent.EXTRA_TITLE, suggestedName);
    a.startActivityForResult(i, req);
  }

  public static void write(ContentResolver cr, Uri dest, File src) throws Exception {
    try (InputStream in = new FileInputStream(src); OutputStream out = cr.openOutputStream(dest, "wt")) {
      if (out == null) throw new Exception("تعذّر الكتابة في المكان المختار");
      byte[] b = new byte[64 * 1024];
      int n;
      while ((n = in.read(b)) > 0) out.write(b, 0, n);
      out.flush();
    }
  }

  public static Uri shareUri(Context c, File f) {
    return FileProvider.getUriForFile(c, c.getPackageName() + ".files", f);
  }

  public static void share(Activity a, File f, String title) {
    Intent i = new Intent(Intent.ACTION_SEND);
    i.setType("application/pdf");
    i.putExtra(Intent.EXTRA_STREAM, shareUri(a, f));
    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
    a.startActivity(Intent.createChooser(i, title));
  }

  public static void openWith(Activity a, File f) {
    Intent i = new Intent(Intent.ACTION_VIEW);
    i.setDataAndType(shareUri(a, f), "application/pdf");
    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
    try { a.startActivity(i); } catch (Throwable t) { Ui.toast(a, "لا يوجد تطبيق آخر لفتح الملف"); }
  }

  public static String human(long b) {
    if (b <= 0) return "—";
    if (b < 1024) return b + " بايت";
    if (b < 1024 * 1024) return String.format("%.0f كيلوبايت", b / 1024.0);
    return String.format("%.1f ميجابايت", b / (1024.0 * 1024.0));
  }

  public static String stamp(long ms) {
    long d = System.currentTimeMillis() - ms;
    if (d < 60_000) return "الآن";
    if (d < 3_600_000) return (d / 60_000) + " دقيقة";
    if (d < 86_400_000) return (d / 3_600_000) + " ساعة";
    if (d < 7 * 86_400_000L) return (d / 86_400_000) + " يوم";
    return new java.text.SimpleDateFormat("d MMM", new java.util.Locale("ar")).format(new java.util.Date(ms));
  }
}
