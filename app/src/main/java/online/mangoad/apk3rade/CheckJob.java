package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.app.*;
import android.app.job.*;
import android.content.*;
import android.os.Build;
import java.util.*;

/** Periodic check (about every 30 min, system decides): new apps and updates for apps downloaded from the store. */
public class CheckJob extends JobService {
  static final int ID = 4201;
  static void schedule(Context c) {
    try { schedule0(c); } catch (Throwable t) { android.util.Log.w("EBEK", "job schedule failed", t); }
  }
  static void schedule0(Context c) {
    JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
    if (js.getPendingJob(ID) != null) return;
    js.schedule(new JobInfo.Builder(ID, new ComponentName(c, CheckJob.class))
        .setPeriodic(30 * 60 * 1000L).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).build());
  }
  @Override public boolean onStartJob(JobParameters p) {
    Context c = getApplicationContext(); Net.init(c);
    new Thread(() -> {
      try {
        Dl.load(c); List<Dl.Rec> recs; synchronized (Dl.class) { recs = new ArrayList<>(Dl.recs); }
        // tell the store what is installed, per package, so it can pick the patch pair that matches this phone
        List<String> pk = new ArrayList<>(); for (Dl.Rec r : recs) if (!r.pkg.isEmpty() && !pk.contains(r.pkg)) pk.add(r.pkg);
        Map<String, String> up = Api.updates(pk, Delta.installedVcCsv(c, pk), Delta.installedShaCsv(c, pk));
        for (Dl.Rec r : recs) {
          String v = up.get(r.pkg); if (v == null) continue;
          T.p(c).edit().putString("latest_" + r.pkg, v).apply();
          if (!Dl.newer(v, r.ver)) continue;
          if (AutoUpdate.on(c, r.pkg) && AutoUpdate.networkOk(c)) { autoUpdate(c, r); continue; }
          if (!v.equals(T.p(c).getString("notified_" + r.pkg, ""))) {
            notify(c, r.pkg.hashCode(), "تحديث متاح: " + r.name, "الإصدار " + v + " متاح الآن على إيبك عربي");
            T.p(c).edit().putString("notified_" + r.pkg, v).apply();
          }
        }
        String since = T.p(c).getString("feed_since", "");
        if (!since.isEmpty()) {
          for (AppItem a : Api.feed(since)) if (a.id.isEmpty() || !a.id.equals(T.p(c).getString("notified_new", ""))) {
            notify(c, ("new" + a.id).hashCode(), "تطبيق جديد: " + a.name, a.cat.isEmpty() ? "تمت إضافته إلى المتجر" : a.cat);
            T.p(c).edit().putString("notified_new", a.id).apply();
          }
        }
        T.p(c).edit().putString("feed_since", new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US) {{ setTimeZone(TimeZone.getTimeZone("UTC")); }}.format(new Date())).apply();
      } catch (Exception e) { }
      jobFinished(p, false);
    }).start();
    return true;
  }
  @Override public boolean onStopJob(JobParameters p) { return true; }
  /**
   * A marked app with a newer version: resolve its download route and put the update in the queue.
   * The queue turns it into a patch when one is offered and the old APK is still here; the service
   * verifies the result and then PackageInstaller asks the user once. No URL, no download: the plain
   * update notification above stays instead.
   */
  static void autoUpdate(Context c, Dl.Rec old) {
    try {
      if (old.slug.isEmpty() || old.pkg.isEmpty() || Api.MOCK) return;
      // this runs on the job thread: hashing the installed APK here is safe, and the server needs the
      // sha to hand back the pair whose from_ is exactly what this phone has
      AppItem it = Api.app(Net.getString(Api.uApp(old.slug, Delta.installedVc(c, old.pkg), Delta.installedSha(c, old.pkg))));
      if (it == null || it.slug.isEmpty() || !Dl.newer(it.version, old.ver)) return;
      synchronized (Dl.class) {
        for (Dl.Rec r : Dl.recs) {
          if (!r.pkg.equals(it.pkg)) continue;
          if (r.state == Dl.QUEUED || r.state == Dl.RUNNING) return;
          // the new version is already here and verified: just ask the system to install it
          if (r.state == Dl.DONE && r.ver.equals(it.version) && Dl.file(c, r).exists()) { r.auto = true; Dl.persist(c); AutoUpdate.commit(c, r); return; }
        }
      }
      String url = "";
      if (Act.direct(it)) url = Net.abs(it.apk);
      else {
        try { Acct.Dl d = Acct.dl(it.slug); if (d != null && !d.member && !d.url.isEmpty()) url = Net.abs(d.url); } catch (Throwable t) { }
      }
      if (url.isEmpty() || !Dl.trusted(url)) return;
      Dl.enqueueUpdate(c, it, url, true);
    } catch (Throwable t) {
      android.util.Log.w("EBEK", "auto update failed", t);
    }
  }
  static void notify(Context c, int id, String title, String text) {
    if (!T.p(c).getBoolean("notif", true)) return; // the switch silences the update notices, not the auto-update work
    NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
    if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) return;
    nm.createNotificationChannel(new NotificationChannel("store", "المتجر", NotificationManager.IMPORTANCE_DEFAULT));
    PendingIntent pi = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
    nm.notify(id, new Notification.Builder(c, "store").setSmallIcon(R.drawable.ic_notif).setContentTitle(title).setContentText(text).setContentIntent(pi).setAutoCancel(true).build());
  }
}
