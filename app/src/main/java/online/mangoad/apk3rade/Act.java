package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

/** One place for what the download / install / open button does, used by rows and the detail screen. */
final class Act {
  static final int GET = 0, UPDATE = 1, RUNNING = 2, INSTALL = 3, OPEN = 4, RESUME = 5;
  /** Installed version name, or null when not installed or not visible to us (no package-list permission). */
  static final java.util.HashMap<String, Object[]> seen = new java.util.HashMap<>(); // pkg -> {version or null, time}
  static String installed(MainActivity a, String pkg) {
    long now = System.currentTimeMillis(); Object[] c = seen.get(pkg);
    if (c != null && now - (Long) c[1] < 5000) return (String) c[0];
    String v = null;
    try { v = a.getPackageManager().getPackageInfo(pkg, 0).versionName; } catch (Throwable t) { }
    seen.put(pkg, new Object[]{v, now}); return v;
  }
  static boolean direct(AppItem it) { return it != null && !it.apk.isEmpty() && Dl.trusted(Net.abs(it.apk)); }
  static int state(MainActivity a, AppItem it) {
    Dl.load(a); Dl.Rec r = Dl.byApp(it.slug, it.version);
    if (r != null && r.state == Dl.DONE && Dl.file(a, r).exists()) { String iv = installed(a, it.pkg); return iv != null && !Dl.newer(it.version, iv) ? OPEN : INSTALL; }
    if (r != null && (r.state == Dl.RUNNING || r.state == Dl.QUEUED)) return RUNNING;
    if (r != null && r.state != Dl.DONE) return RESUME;
    String iv = installed(a, it.pkg);
    if (iv != null) return Dl.newer(it.version, iv) ? UPDATE : OPEN;
    return GET;
  }
  static String label(int s, int pct) {
    switch (s) { case UPDATE: return "تحديث"; case RUNNING: return pct > 0 ? "جارٍ التنزيل " + pct + "%" : "جارٍ التنزيل"; case INSTALL: return "تثبيت"; case OPEN: return "فتح"; case RESUME: return "استئناف"; default: return "تحميل"; }
  }
  static int pct(MainActivity a, AppItem it) { Dl.Rec r = Dl.byApp(it.slug, it.version); return r != null && r.total > 0 ? (int) (r.done * 100 / r.total) : 0; }
  static void click(MainActivity a, AppItem it, Runnable refresh) {
    try {
      int s = state(a, it); Dl.Rec r = Dl.byApp(it.slug, it.version);
      if (s == OPEN) { Intent i = a.getPackageManager().getLaunchIntentForPackage(it.pkg); if (i != null) { a.startActivity(i); return; } Toast.makeText(a, "مثبت على جهازك، لكن لا يمكن فتحه من هنا", Toast.LENGTH_SHORT).show(); return; }
      if (s == INSTALL && r != null) { Installer.install(a, r); return; }
      if (s == RUNNING) return;
      if (!direct(it)) { handoff(a, it); return; }
      Dl.enqueue(a, it); a.askNotifPermission(); refresh.run();
      Toast.makeText(a, "بدأ التنزيل", Toast.LENGTH_SHORT).show();
    } catch (Throwable t) { android.util.Log.w("EBEK", "act", t); Toast.makeText(a, "تعذر بدء التنزيل", Toast.LENGTH_SHORT).show(); }
  }
  /** No direct file from the store's own hosts: open the store download page. */
  static void handoff(MainActivity a, AppItem it) {
    String u = !it.dlPage.isEmpty() ? it.dlPage : Net.HOME + "download/" + it.slug;
    Toast.makeText(a, "نفتح صفحة التحميل، انتظر العداد ثم يبدأ التنزيل", Toast.LENGTH_LONG).show();
    try { a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u))); }
    catch (Throwable e) { a.push(new WebScreen(it.name, u)); }
  }
}
