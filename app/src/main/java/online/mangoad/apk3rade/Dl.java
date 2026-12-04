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
  static class Rec { long id; String name = "", pkg = "", ver = "", slug = "", icon = "", url = "", err = "", sha = ""; int state; long done, total; volatile boolean stop; volatile double speed; long lastB; }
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
        r.state = o.optInt("state"); r.done = o.optLong("done"); r.total = o.optLong("total");
        if (r.state == RUNNING || r.state == QUEUED) r.state = PAUSED; // process died mid-download
        recs.add(r);
      }
    } catch (Exception e) { }
  }
  static synchronized void persist(Context c) {
    JSONArray a = new JSONArray();
    try { for (Rec r : recs) a.put(new JSONObject().put("id", r.id).put("name", r.name).put("pkg", r.pkg).put("ver", r.ver).put("slug", r.slug).put("icon", r.icon).put("url", r.url).put("sha", r.sha).put("state", r.state).put("done", r.done).put("total", r.total)); } catch (Exception e) { }
    T.p(c).edit().putString("dl2", a.toString()).apply();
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
    Rec ex = byApp(a.slug, a.version);
    if (ex != null && ex.state == DONE && file(c, ex).exists()) return ex;
    if (ex != null && ex.state != DONE) { resume(c, ex); return ex; }
    if (ex != null) recs.remove(ex); // DONE record whose file was deleted: drop it or it shadows the new download forever
    Rec r = new Rec(); r.id = System.currentTimeMillis(); r.name = a.name; r.pkg = a.pkg; r.ver = a.version; r.slug = a.slug; r.icon = a.icon; r.url = Net.abs(a.apk); r.sha = a.sha;
    r.state = QUEUED; recs.add(r); persist(c); kick(c); changed();
    countDownload(a.slug); // tell the store so the app's download counter stays true without the countdown page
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
  static boolean trusted(String url) {
    try {
      java.net.URL u = new java.net.URL(url); String h = u.getHost();
      if (h.endsWith(".mangoad.online") || h.equals("mangoad.online") || h.endsWith(".supabase.co")) return true;
      // the store's own release hosts: release assets of repos under the apk3rade account only, never github.com at large
      return h.equals("github.com") && u.getPath() != null && u.getPath().startsWith("/apk3rade/") && u.getPath().contains("/releases/download/");
    } catch (Exception e) { return false; }
  }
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
