package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.content.Context;
import android.os.StatFs;
import java.io.File;

/** What the store knows about updating by patch instead of downloading the whole APK again. */
final class Delta {
  /** A patch is only worth using when it is at most this share of the full APK (measured, see the report). */
  static final double MAX_RATIO = 0.35;
  /** Room left over after the patch and the rebuilt APK, so a device never runs itself out of space. */
  static final long MARGIN = 20L * 1024 * 1024;

  static final class Info {
    String url = "", patchSha = "", fromSha = "", toSha = "";
    long patchSize, fullSize;
  }

  private Delta() { }

  /** The API can switch patches off for everyone without shipping an app update. */
  static boolean enabled(Context c) { return !T.p(c).getBoolean("deltas_off", false); }

  static void note(Context c, AppItem it) {
    if (it == null || it.deltasEnabled < 0) return;
    boolean off = it.deltasEnabled == 0;
    if (off != T.p(c).getBoolean("deltas_off", false)) T.p(c).edit().putBoolean("deltas_off", off).apply();
  }

  /** The patch to use for this app right now, or null when the full APK is the right answer. */
  static Info info(Context c, AppItem it) {
    if (it == null || !enabled(c)) return null;
    if (it.patchUrl.isEmpty() || it.patchFromSha.isEmpty() || it.patchSha.isEmpty()) return null;
    if (it.patchSize <= 0 || it.patchFullSize <= 0) return null;
    if (it.patchSize > (long) (it.patchFullSize * MAX_RATIO)) return null;
    if (!it.sha.isEmpty() && !it.patchToSha.isEmpty() && !it.sha.equalsIgnoreCase(it.patchToSha)) return null;
    if (!it.patchUrl.startsWith("https://")) return null;
    Info d = new Info();
    d.url = it.patchUrl;
    d.patchSha = it.patchSha.toLowerCase(java.util.Locale.US);
    d.fromSha = it.patchFromSha.toLowerCase(java.util.Locale.US);
    d.toSha = it.patchToSha.isEmpty() ? it.sha.toLowerCase(java.util.Locale.US) : it.patchToSha.toLowerCase(java.util.Locale.US);
    d.patchSize = it.patchSize;
    d.fullSize = it.patchFullSize;
    return d;
  }

  /** The APK we downloaded for this app before, if it is still on the device and is the base the patch needs. */
  static File base(Context c, String fromSha) {
    if (fromSha == null || fromSha.isEmpty()) return null;
    Dl.load(c);
    java.util.List<Dl.Rec> all;
    synchronized (Dl.class) { all = new java.util.ArrayList<>(Dl.recs); }
    for (int i = all.size() - 1; i >= 0; i--) {
      Dl.Rec r = all.get(i);
      if (r.state != Dl.DONE) continue;
      File f = Dl.file(c, r);
      if (!f.exists()) continue;
      String sha = r.sha;
      if (sha == null || sha.isEmpty()) {
        try { sha = PatchCore.hex(PatchCore.sha256(f)); } catch (Exception e) { continue; }
      }
      if (fromSha.equalsIgnoreCase(sha)) return f;
    }
    return null;
  }

  /** Room for the patch, the rebuilt APK and a margin, in the folder the downloads live in. */
  static boolean enoughSpace(Context c, long patchSize, long fullSize) {
    try {
      File dir = c.getExternalFilesDir("apks");
      if (dir == null) dir = new File(c.getFilesDir(), "apks");
      dir.mkdirs();
      StatFs st = new StatFs(dir.getAbsolutePath());
      long free = st.getAvailableBytes();
      return free > patchSize + fullSize + MARGIN;
    } catch (Throwable t) {
      return false; // unknown: do not risk a half-written update
    }
  }

  static String sizes(Info d) {
    return Fmt.mega(d.patchSize / 1048576.0) + " بدل " + Fmt.mega(d.fullSize / 1048576.0);
  }
}
