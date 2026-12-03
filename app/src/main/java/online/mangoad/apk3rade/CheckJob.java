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
        if (!T.p(c).getBoolean("notif", true)) return;
        Dl.load(c); List<Dl.Rec> recs; synchronized (Dl.class) { recs = new ArrayList<>(Dl.recs); } Set<String> pk = new HashSet<>(); for (Dl.Rec r : recs) if (!r.pkg.isEmpty()) pk.add(r.pkg);
        Map<String, String> up = Api.updates(pk);
        for (Dl.Rec r : recs) {
          String v = up.get(r.pkg); if (v == null) continue;
          T.p(c).edit().putString("latest_" + r.pkg, v).apply();
          if (Dl.newer(v, r.ver) && !v.equals(T.p(c).getString("notified_" + r.pkg, "")) ) {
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
  static void notify(Context c, int id, String title, String text) {
    NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
    if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) return;
    nm.createNotificationChannel(new NotificationChannel("store", "المتجر", NotificationManager.IMPORTANCE_DEFAULT));
    PendingIntent pi = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
    nm.notify(id, new Notification.Builder(c, "store").setSmallIcon(R.drawable.ic_notif).setContentTitle(title).setContentText(text).setContentIntent(pi).setAutoCancel(true).build());
  }
}
