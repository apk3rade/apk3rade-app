package online.mangoad.apk3rade;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.security.MessageDigest;
import java.util.zip.Inflater;
import java.util.zip.InflaterInputStream;

/**
 * Applies a segment-copy patch: the recipe says "copy this range of the base file" or "write these
 * literal bytes", so the output is built without touching zip structure or recompressing anything.
 * A correct recipe therefore reproduces the published APK byte for byte, and the sha256 written into
 * the patch is checked before this method returns.
 */
final class PatchCore {
  static final int MAGIC = 0x504b5041; // "APKP" little endian
  static final int VERSION = 2;
  private static final int MAX_SEGMENTS = 2000000;

  private PatchCore() { }

  static void apply(File base, File patch, File out) throws IOException {
    DataInputStream in = new DataInputStream(new BufferedInputStream(new FileInputStream(patch), 1 << 16));
    try {
      if (le32(in) != MAGIC) throw new IOException("الملف ليس تحديثاً صالحاً");
      int version = le32(in);
      if (version != VERSION) throw new IOException("إصدار تحديث غير مدعوم");
      byte[] from = new byte[32];
      byte[] to = new byte[32];
      in.readFully(from);
      in.readFully(to);
      long toSize = le64(in);
      long literalSize = le64(in);
      int count = le32(in);
      if (count < 0 || count > MAX_SEGMENTS || toSize <= 0 || literalSize < 0) throw new IOException("تحديث تالف");
      int[] kind = new int[count];
      long[] a = new long[count];
      long[] b = new long[count];
      for (int i = 0; i < count; i++) {
        kind[i] = in.readUnsignedByte();
        a[i] = le64(in);
        b[i] = le64(in);
      }
      if (!hex(sha256(base)).equals(hex(from))) throw new IOException("النسخة القديمة غير مطابقة للتحديث");

      RandomAccessFile bf = new RandomAccessFile(base, "r");
      FileOutputStream of = new FileOutputStream(out);
      InflaterInputStream lits = new InflaterInputStream(in, new Inflater(), 1 << 16);
      MessageDigest md = MessageDigest.getInstance("SHA-256");
      byte[] buf = new byte[1 << 16];
      long written = 0, litUsed = 0;
      try {
        for (int i = 0; i < count; i++) {
          if (kind[i] == 0) {
            bf.seek(a[i]);
            long left = b[i];
            while (left > 0) {
              int n = bf.read(buf, 0, (int) Math.min(buf.length, left));
              if (n <= 0) throw new IOException("الملف القديم أقصر من المتوقع");
              of.write(buf, 0, n); md.update(buf, 0, n); written += n; left -= n;
            }
          } else {
            long left = b[i];
            while (left > 0) {
              int n = lits.read(buf, 0, (int) Math.min(buf.length, left));
              if (n <= 0) throw new IOException("بيانات التحديث ناقصة");
              of.write(buf, 0, n); md.update(buf, 0, n); written += n; litUsed += n; left -= n;
            }
          }
        }
        of.flush();
      } finally {
        try { of.close(); } catch (Exception ignored) { }
        try { bf.close(); } catch (Exception ignored) { }
      }
      if (written != toSize || litUsed != literalSize) throw new IOException("حجم الناتج غير مطابق");
      if (!hex(md.digest()).equals(hex(to))) throw new IOException("الناتج لا يطابق بصمة النسخة الجديدة");
    } catch (IOException e) {
      throw e;
    } catch (Exception e) {
      throw new IOException(e.getMessage() == null ? "تعذر تطبيق التحديث" : e.getMessage());
    } finally {
      try { in.close(); } catch (Exception ignored) { }
    }
  }

  /** The patch header is little-endian, like the generator that writes it. */
  static int le32(DataInputStream in) throws IOException { return Integer.reverseBytes(in.readInt()); }
  static long le64(DataInputStream in) throws IOException { return Long.reverseBytes(in.readLong()); }

  static byte[] sha256(File f) throws IOException {
    try {
      MessageDigest md = MessageDigest.getInstance("SHA-256");
      FileInputStream in = new FileInputStream(f);
      try {
        byte[] b = new byte[1 << 16];
        int n;
        while ((n = in.read(b)) > 0) md.update(b, 0, n);
      } finally { in.close(); }
      return md.digest();
    } catch (IOException e) {
      throw e;
    } catch (Exception e) {
      throw new IOException("تعذر حساب البصمة");
    }
  }

  static String hex(byte[] b) {
    StringBuilder s = new StringBuilder(b.length * 2);
    for (byte x : b) s.append(Character.forDigit((x >> 4) & 0xF, 16)).append(Character.forDigit(x & 0xF, 16));
    return s.toString();
  }
}
