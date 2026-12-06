package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import org.json.*;
import java.io.File;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

/** Own download queue: pause/resume (HTTP Range), 2 at a time, app-scoped storage, no storage permission. */
final class Dl {
  static final int QUEUED = 0, RUNNING = 1, PAUSED = 2, DONE = 3, FAILED = 4;
  static class Rec { long id; String name = "", pkg = "", ver = "", slug = "", icon = "", url = "", err = "", sha = ""; int state; long done, total; volatile boolean stop; volatile double speed; long lastB;
    // update by patch: url is the patch while patchUrl is set, fullUrl is the whole APK to fall back to
    String patchUrl = "", patchSha = "", patchFromSha = "", fullUrl = ""; long patchSize, fullSize; boolean auto; }
  static final List<Rec> recs = new ArrayList<>();
  static final List<Runnable> listeners = new CopyOnWriteArrayList<>();
  static boolean loaded;

  static synchronized void load(Context c) {
    if (loaded) return; loaded = true;
    try {
      JSONArray a = new JSONArray(T.p(c).getString("dl2", "[]"));
      for (int i = 0; i < a.length(); i++) {
        JSONObject o = a.getJSONObject(i); Rec r = new Rec();
        r.id = o.getLong("id"); r.name = o.optString("name"); r.pkg = o.optString("pkg"); r.ver = o.optString("ver"); r.slug = o.optString("slug"); r.icon = o.optString("icon"); r.url = o.optString("url"); r.sha = o.optString("sha");
        r.patchUrl = o.optString("patchUrl"); r.patchSha = o.optString("patchSha"); r.patchFromSha = o.optString("patchFromSha"); r.fullUrl = o.optString("fullUrl");
        r.patchSize = o.optLong("patchSize"); r.fullSize = o.optLong("fullSize"); r.auto = o.optBoolean("auto");
        r.state = o.optInt("state"); r.done = o.optLong("done"); r.total = o.optLong("total");
        if (r.state == RUNNING || r.state == QUEUED) r.state = PAUSED; // process died mid-download
        recs.add(r);
      }
    } catch (Exception e) { }
  }
  static synchronized void persist(Context c) {
    JSONArray a = new JSONArray();
    try { for (Rec r : recs) a.put(new JSONObject().put("id", r.id).put("name", r.name).put("pkg", r.pkg).put("ver", r.ver).put("slug", r.slug).put("icon", r.icon).put("url", r.url).put("sha", r.sha).put("state", r.state).put("done", r.done).put("total", r.total)
        .put("patchUrl", r.patchUrl).put("patchSha", r.patchSha).put("patchFromSha", r.patchFromSha).put("fullUrl", r.fullUrl).put("patchSize", r.patchSize).put("fullSize", r.fullSize).put("auto", r.auto)); } catch (Exception e) { }
    T.p(c).edit().putString("dl2", a.toString()).apply();
  }
  /** Queue an update: patch when it is worth it, full APK otherwise. auto means the system prompt follows by itself. */
  static synchronized Rec enqueueUpdate(Context c, AppItem a, String fullUrl, boolean auto) {
    Rec r = enqueueAt(c, a, fullUrl);
    if (r != null && r.auto != auto) { r.auto = auto; persist(c); }
    return r;
  }
  /** "1.1 ميجا بدل 95.5 ميجا" while a patch is running, empty otherwise. */
  static String updateSizes(Rec r) {
    if (r == null || r.patchUrl.isEmpty() || r.patchSize <= 0 || r.fullSize <= 0) return "";
    return Fmt.mega(r.patchSize / 1048576.0) + " بدل " + Fmt.mega(r.fullSize / 1048576.0);
  }
  static void changed() { Net.main.post(() -> { for (Runnable r : listeners) r.run(); }); }
  static synchronized Rec find(long id) { for (Rec r : recs) if (r.id == id) return r; return null; }
  static synchronized Rec byApp(String slug, String ver) { for (Rec r : recs) if (r.slug.equals(slug) && r.ver.equals(ver)) return r; return null; }
  static File file(Context c, Rec r) {
    File d = c.getExternalFilesDir("apks"); if (d == null) d = new File(c.getFilesDir(), "apks"); d.mkdirs();
    return new File(d, (r.slug.isEmpty() ? "app" : r.slug.replaceAll("[^A-Za-z0-9._-]", "_")) + "-" + r.ver.replaceAll("[^A-Za-z0-9._-]", "_") + "-" + r.id + ".apk");
  }
  static synchronized Rec enqueue(Context c, AppItem a) {
    load(c);
    return enqueueAt(c, a, Net.abs(a.apk));
  }
  /** Queue a download whose file URL was resolved from the store's own download route. */
  static synchronized Rec enqueueAt(Context c, AppItem a, String url) {
    load(c);
    Rec ex = byApp(a.slug, a.version);
    if (ex != null && ex.state == DONE && file(c, ex).exists()) return ex;
    if (ex != null && ex.state != DONE) { if (url != null && !url.isEmpty() && !url.equals(ex.url)) { ex.url = url; persist(c); } resume(c, ex); return ex; }
    if (ex != null) recs.remove(ex); // DONE record whose file was deleted: drop it or it shadows the new download forever
    Rec r = new Rec(); r.id = System.currentTimeMillis(); r.name = a.name; r.pkg = a.pkg; r.ver = a.version; r.slug = a.slug; r.icon = a.icon; r.sha = a.sha;
    r.fullUrl = url == null ? "" : url;
    // update by patch when the store offers one, it is small enough, and the APK it patches is still here
    // a patch is worth trying whenever the store offers one; the service finds the base (the installed APK
    // or a file we downloaded before) and falls back to the full APK when it cannot
    Delta.Info d = Delta.info(c, a);
    if (d != null) { r.patchUrl = d.url; r.patchSha = d.patchSha; r.patchFromSha = d.fromSha; r.patchSize = d.patchSize; r.fullSize = d.fullSize; }
    r.url = r.patchUrl.isEmpty() ? r.fullUrl : r.patchUrl;
    r.state = QUEUED; recs.add(r); persist(c); kick(c); changed();
    countDownload(a.slug); // tell the store so the app's download counter stays true
    return r;
  }
  /** Fire-and-forget increment of the store's download counter for a direct download. */
  static void countDownload(final String slug) {
    if (Api.MOCK || slug.isEmpty()) return;
    Net.pool.execute(() -> { try { Net.getString(Api.uDownload(slug)); } catch (Throwable t) { } });
  }
  static synchronized void resume(Context c, Rec r) { if (r.state == RUNNING || r.state == DONE) return; r.stop = false; r.err = ""; r.state = QUEUED; persist(c); kick(c); changed(); }
  static synchronized void pause(Context c, Rec r) { if (r.state == RUNNING || r.state == QUEUED) { r.stop = true; r.state = PAUSED; persist(c); changed(); } }
  static synchronized void remove(Context c, Rec r) {
    r.stop = true; recs.remove(r);
    File f = file(c, r); f.delete(); new File(f.getPath() + ".part").delete();
    persist(c); changed();
  }
  static void kick(Context c) {
    Intent i = new Intent(c, DlService.class);
    try { if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i); else c.startService(i); }
    catch (Throwable t) { android.util.Log.w("EBEK", "service start failed", t); }
  }
  static boolean active() { synchronized (Dl.class) { for (Rec r : recs) if (r.state == RUNNING || r.state == QUEUED) return true; } return false; }
  static boolean trusted(String url) { return Net.trusted(url); }
  static String mb(long b) { return b <= 0 ? "" : Fmt.mega(b / 1048576.0); }
  static String latest(Context c, String pkg) { return T.p(c).getString("latest_" + pkg, ""); }
  static boolean newer(String latest, String have) {
    if (latest.isEmpty() || have.isEmpty() || latest.equals(have)) return false;
    String[] a = latest.split("[^0-9]+"), b = have.split("[^0-9]+");
    for (int i = 0; i < Math.max(a.length, b.length); i++) {
      int x = i < a.length && !a[i].isEmpty() ? Integer.parseInt(a[i]) : 0, y = i < b.length && !b[i].isEmpty() ? Integer.parseInt(b[i]) : 0;
      if (x != y) return x > y;
    }
    return false;
  }
}
