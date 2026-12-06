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

  /**
   * The patch to use for this app right now, or null when the full APK is the right answer. The
   * on/off decision is this app's own answer (deltas_enabled in its response): one app's page can
   * never switch the patch path off for another app.
   */
  static Info info(Context c, AppItem it) {
    if (it == null || it.deltasEnabled == 0) return null;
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

  /**
   * Empty when a patch will be used for this update; otherwise one short line saying why the full
   * size is on the button. hashed = the installed APK has been through one hashing attempt, so a
   * still-missing sha means hashing failed rather than has not finished yet.
   */
  static String why(Context c, AppItem it, boolean hashed) {
    if (it == null) return "";
    Info d = info(c, it);
    if (d == null) return "مفيش تحديث بالفرق للتطبيق ده";
    if (base(c, d.fromSha, it.pkg, false) != null) return "";
    if (installedApk(c, it.pkg) == null) return "مش قادرين نقرأ النسخة المثبتة";
    String sha = installedShaCached(c, it.pkg);
    if (sha == null) return hashed ? "مش قادرين نقرأ النسخة المثبتة" : "بنتأكد من النسخة المثبتة…";
    return "النسخة المثبتة مش مطابقة";
  }

  /** versionCode of the installed app, 0 when it is not installed. Cheap: reads the package record only. */
  static int installedVc(Context c, String pkg) {
    if (pkg == null || pkg.isEmpty()) return 0;
    try { return (int) c.getPackageManager().getPackageInfo(pkg, 0).getLongVersionCode(); } catch (Throwable t) { return 0; }
  }

  /** The cached sha of the installed APK, null until it has been hashed once. Never blocks. */
  static String installedShaCached(Context c, String pkg) {
    File f = installedApk(c, pkg);
    return f == null ? null : cachedSha(c, pkg, f);
  }

  /** versionCodes for a package list, comma aligned with it; empty slots where nothing is installed. */
  static String installedVcCsv(Context c, java.util.List<String> pk) {
    StringBuilder b = new StringBuilder();
    for (int i = 0; i < pk.size(); i++) {
      if (i > 0) b.append(',');
      int vc = installedVc(c, pk.get(i));
      if (vc > 0) b.append(vc);
    }
    return b.toString();
  }

  /** Cached installed shas for a package list, comma aligned with it; empty slots where unknown. */
  static String installedShaCsv(Context c, java.util.List<String> pk) {
    StringBuilder b = new StringBuilder();
    for (int i = 0; i < pk.size(); i++) {
      if (i > 0) b.append(',');
      String sha = installedShaCached(c, pk.get(i));
      if (sha != null) b.append(sha);
    }
    return b.toString();
  }

  /** The APK the system actually has installed for this package, or null when it cannot be read. */
  static File installedApk(Context c, String pkg) {
    if (pkg == null || pkg.isEmpty()) return null;
    try {
      android.content.pm.ApplicationInfo ai = c.getPackageManager().getApplicationInfo(pkg, 0);
      if (ai == null || ai.sourceDir == null) return null;
      File f = new File(ai.sourceDir);
      return f.canRead() && f.length() > 0 ? f : null;
    } catch (Throwable t) {
      return null; // not installed, or the system keeps the APK out of reach
    }
  }

  /** sha256 of the installed APK, cached against the file's path and size so it is hashed once per version. */
  static String installedSha(Context c, String pkg) {
    File f = installedApk(c, pkg);
    if (f == null) return null;
    String have = cachedSha(c, pkg, f);
    if (have != null) return have;
    try {
      String sha = PatchCore.hex(PatchCore.sha256(f));
      T.p(c).edit().putString("apksha_" + pkg, f.getAbsolutePath() + ":" + f.length() + ":" + sha).apply();
      return sha;
    } catch (Throwable t) {
      return null;
    }
  }

  /** The cached sha for this exact file, or null when it was never hashed or the file changed. */
  static String cachedSha(Context c, String pkg, File f) {
    String v = T.p(c).getString("apksha_" + pkg, "");
    String want = f.getAbsolutePath() + ":" + f.length() + ":";
    return v.startsWith(want) ? v.substring(want.length()) : null;
  }

  /** Hash the installed APK off the main thread so the update button can show the patch size. */
  static void prime(Context c, String pkg, Runnable done) {
    File f = installedApk(c, pkg);
    if (f == null || cachedSha(c, pkg, f) != null) return;
    Net.pool.execute(() -> {
      try { installedSha(c, pkg); } catch (Throwable t) { }
      if (done != null) Net.main.post(done);
    });
  }

  /** The base the patch is built against: the installed APK first, a file we downloaded before second. */
  static File base(Context c, String fromSha, String pkg) { return base(c, fromSha, pkg, true); }

  static File base(Context c, String fromSha, String pkg, boolean allowHash) {
    if (fromSha == null || fromSha.isEmpty()) return null;
    File inst = installedApk(c, pkg);
    if (inst != null) {
      String sha = allowHash ? installedSha(c, pkg) : cachedSha(c, pkg, inst);
      if (sha != null && fromSha.equalsIgnoreCase(sha)) return inst;
    }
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
