package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Build;
import java.io.File;
import java.io.FileInputStream;
import java.io.OutputStream;

/**
 * Per-app automatic updates. A marked app is downloaded in the background (patch when one is worth it),
 * verified, and then handed to PackageInstaller, which shows the system's own confirmation: one tap,
 * never a silent install, because Android does not allow one.
 */
final class AutoUpdate {
  static final String ACTION_INSTALL = "online.mangoad.apk3rade.INSTALL_RESULT";

  private AutoUpdate() { }

  static boolean master(Context c) { return T.p(c).getBoolean("au_all", false); }
  static void setMaster(Context c, boolean on) { T.p(c).edit().putBoolean("au_all", on).apply(); }
  static boolean app(Context c, String pkg) { return T.p(c).getBoolean("au_" + pkg, false); }
  static void setApp(Context c, String pkg, boolean on) { T.p(c).edit().putBoolean("au_" + pkg, on).apply(); }
  static boolean on(Context c, String pkg) { return pkg != null && !pkg.isEmpty() && (master(c) || app(c, pkg)); }

  /** Off by default: the background download waits for Wi-Fi unless the user allowed mobile data. */
  static boolean mobileAllowed(Context c) { return T.p(c).getBoolean("au_mobile", false); }
  static void setMobileAllowed(Context c, boolean on) { T.p(c).edit().putBoolean("au_mobile", on).apply(); }

  static boolean networkOk(Context c) {
    try {
      ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
      Network n = cm.getActiveNetwork();
      if (n == null) return false;
      NetworkCapabilities cap = cm.getNetworkCapabilities(n);
      if (cap == null || !cap.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return false;
      if (cap.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)) return true;
      return mobileAllowed(c);
    } catch (Throwable t) {
      return false;
    }
  }

  static int id(String pkg) { return ("au:" + pkg).hashCode() & 0x7fffffff; }

  static void channel(Context c) {
    try {
      NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
      nm.createNotificationChannel(new NotificationChannel("dl_done", "اكتمال التحميل", NotificationManager.IMPORTANCE_DEFAULT));
    } catch (Throwable t) { }
  }

  static void notify(Context c, String pkg, String title, String text) {
    try {
      if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) return;
      channel(c);
      NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
      PendingIntent pi = PendingIntent.getActivity(c, id(pkg), new Intent(c, MainActivity.class).putExtra("tab", 2).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
      nm.notify(id(pkg), new Notification.Builder(c, "dl_done").setSmallIcon(R.drawable.ic_notif)
          .setContentTitle(title).setContentText(text).setContentIntent(pi).setAutoCancel(true).build());
    } catch (Throwable t) { }
  }

  /** Hand a verified APK to the system installer, which asks the user once. */
  static void commit(Context c, Dl.Rec r) {
    File apk = Dl.file(c, r);
    if (!apk.exists()) { notify(c, r.pkg, "تعذر تحديث " + r.name, "الملف غير موجود، افتح المتجر وأعد المحاولة"); return; }
    try {
      android.content.pm.PackageManager pm = c.getPackageManager();
      PackageInstaller installer = pm.getPackageInstaller();
      PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
      params.setAppPackageName(r.pkg);
      int sessionId = installer.createSession(params);
      PackageInstaller.Session session = installer.openSession(sessionId);
      try {
        OutputStream out = session.openWrite("base.apk", 0, apk.length());
        FileInputStream in = new FileInputStream(apk);
        try {
          byte[] buf = new byte[1 << 16];
          int n;
          while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
          session.fsync(out);
        } finally {
          try { in.close(); } catch (Exception ignored) { }
          try { out.close(); } catch (Exception ignored) { }
        }
        session.commit(pending(c, sessionId, r).getIntentSender());
      } finally {
        try { session.close(); } catch (Exception ignored) { }
      }
    } catch (Throwable t) {
      notify(c, r.pkg, "تعذر تحديث " + r.name, "افتح المتجر واضغط تثبيت");
    }
  }

  static PendingIntent pending(Context c, int sessionId, Dl.Rec r) {
    Intent i = new Intent(c, InstallReceiver.class).setAction(ACTION_INSTALL)
        .setData(Uri.parse("apk3rade-install://" + sessionId))
        .putExtra("pkg", r.pkg).putExtra("name", r.name).putExtra("session", sessionId);
    int flags = PendingIntent.FLAG_UPDATE_CURRENT;
    if (Build.VERSION.SDK_INT >= 31) flags |= PendingIntent.FLAG_MUTABLE; // the system fills in the confirmation intent
    return PendingIntent.getBroadcast(c, sessionId, i, flags);
  }
}
