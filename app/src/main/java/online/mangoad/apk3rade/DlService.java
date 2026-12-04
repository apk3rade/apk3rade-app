package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.app.*;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;

public class DlService extends Service {
  static final int NID = 77;
  int running;

  @Override public IBinder onBind(Intent i) { return null; }
  @Override public int onStartCommand(Intent i, int f, int id) {
    try {
      channels(this);
      Notification n = ongoing("جارٍ التحميل", "", 0, true);
      if (Build.VERSION.SDK_INT >= 29) startForeground(NID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC); else startForeground(NID, n);
    } catch (Throwable t) { android.util.Log.w("EBEK", "startForeground failed", t); }
    Net.init(this); Dl.load(this);
    pump();
    return START_NOT_STICKY;
  }
  static void channels(Context c) {
    NotificationManager nm = (NotificationManager) c.getSystemService(NOTIFICATION_SERVICE);
    nm.createNotificationChannel(new NotificationChannel("dl_progress", "التحميلات الجارية", NotificationManager.IMPORTANCE_LOW));
    nm.createNotificationChannel(new NotificationChannel("dl_done", "اكتمال التحميل", NotificationManager.IMPORTANCE_DEFAULT));
  }
  PendingIntent open() {
    Intent i = new Intent(this, MainActivity.class).putExtra("tab", 2).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
    return PendingIntent.getActivity(this, 1, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
  }
  Notification ongoing(String title, String text, int pct, boolean indeterminate) {
    return new Notification.Builder(this, "dl_progress").setSmallIcon(R.drawable.ic_notif).setContentTitle(title).setContentText(text)
        .setProgress(100, pct, indeterminate).setOngoing(true).setOnlyAlertOnce(true).setContentIntent(open()).build();
  }
  synchronized void pump() {
    int run = 0, queued = 0;
    for (Dl.Rec r : Dl.recs) { if (r.state == Dl.RUNNING) run++; }
    for (Dl.Rec r : Dl.recs) {
      if (r.state == Dl.QUEUED && run < 2) { r.state = Dl.RUNNING; run++; final Dl.Rec rr = r; new Thread(() -> { download(rr); pump(); }).start(); }
      else if (r.state == Dl.QUEUED) queued++;
    }
    Dl.changed();
    if (run == 0 && queued == 0) { stopForeground(STOP_FOREGROUND_REMOVE); stopSelf(); }
  }
  void progress(Dl.Rec r) {
    int pct = r.total > 0 ? (int) (r.done * 100 / r.total) : 0;
    NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
    try { nm.notify(NID, ongoing("جارٍ تحميل " + r.name, r.total > 0 ? pct + "%" : "", pct, r.total <= 0)); } catch (Exception e) { }
  }
  void download(Dl.Rec r) {
    File f = Dl.file(this, r), part = new File(f.getPath() + ".part");
    long lastUi = 0, lastSave = 0;
    try {
      if (r.url.isEmpty()) throw new IOException("لا يوجد رابط تحميل");
      for (int attempt = 0; attempt < 3; attempt++) {
        Net.awaitReady();
        long have = part.exists() ? part.length() : 0;
        HttpURLConnection c = (HttpURLConnection) new URL(r.url).openConnection();
        c.setConnectTimeout(12000); c.setReadTimeout(20000);
        c.setRequestProperty("User-Agent", Net.ua()); c.setRequestProperty("Cookie", Net.cookie());
        if (r.url.contains("mangoad.online")) c.setRequestProperty("Referer", Net.HOME);
        if (have > 0) c.setRequestProperty("Range", "bytes=" + have + "-");
        int code = c.getResponseCode();
        if (code == 416) { part.delete(); continue; }
        if (code >= 400) throw new IOException("HTTP " + code);
        String ct = c.getContentType();
        if (ct != null && ct.startsWith("text/html")) { Net.main.post(Net::warmSafe); try { Thread.sleep(400); } catch (InterruptedException e) { } continue; }
        boolean append = code == 206 && have > 0;
        if (!append) have = 0;
        long len = c.getContentLengthLong();
        r.total = len > 0 ? have + len : r.total; r.done = have;
        try (InputStream in = c.getInputStream(); FileOutputStream out = new FileOutputStream(part, append)) {
          byte[] buf = new byte[32768]; int n;
          while ((n = in.read(buf)) > 0) {
            if (r.stop) return; // paused or removed: leave the .part for resume
            out.write(buf, 0, n); r.done += n;
            long now = System.currentTimeMillis();
            if (now - lastUi > 400) { if (lastUi > 0) { double inst = (r.done - r.lastB) * 1000.0 / Math.max(1, now - lastUi); r.speed = r.speed <= 0 ? inst : r.speed * 0.7 + inst * 0.3; } r.lastB = r.done; lastUi = now; progress(r); Dl.changed(); }
            if (now - lastSave > 3000) { lastSave = now; Dl.persist(this); }
          }
        }
        if (r.stop) return;
        try (FileInputStream t = new FileInputStream(part)) { if (t.read() != 'P' || t.read() != 'K') { part.delete(); throw new IOException("الملف المحمل ليس تطبيقاً صالحاً"); } }
        android.content.pm.PackageInfo pi = getPackageManager().getPackageArchiveInfo(part.getPath(), 0);
        if (pi == null) { part.delete(); throw new IOException("ملف التطبيق تالف"); }
        if (!r.pkg.isEmpty() && !r.pkg.equals(pi.packageName)) { part.delete(); throw new IOException("الملف لا يطابق التطبيق المطلوب"); }
        if (!r.sha.isEmpty() && !r.sha.equalsIgnoreCase(sha256(part))) { part.delete(); throw new IOException("بصمة الملف غير مطابقة"); }
        if (f.exists()) f.delete();
        if (!part.renameTo(f)) throw new IOException("تعذر حفظ الملف");
        r.total = f.length(); r.done = r.total; r.state = Dl.DONE;
        synchronized (Dl.class) { // drop superseded versions of the same app: their files are dead weight
          for (int i = Dl.recs.size() - 1; i >= 0; i--) { Dl.Rec o = Dl.recs.get(i); if (o != r && o.slug.equals(r.slug) && o.state == Dl.DONE) { o.stop = true; File of = Dl.file(this, o); of.delete(); new File(of.getPath() + ".part").delete(); Dl.recs.remove(i); } }
        }
        Dl.persist(this);
        done(r); return;
      }
      throw new IOException("الموقع رفض الطلب");
    } catch (Exception e) {
      if (r.stop) return;
      r.state = Dl.FAILED; String m = e.getMessage() == null ? "" : e.getMessage(); r.err = (m.startsWith("الملف") || m.startsWith("ملف") || m.startsWith("بصمة") || m.startsWith("لا يوجد") || m.startsWith("تعذر حفظ")) ? m : "تعذر التحميل، تحقق من الاتصال"; Dl.persist(this);
    }
  }
  static String sha256(File f) throws Exception {
    java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
    try (FileInputStream in = new FileInputStream(f)) { byte[] b = new byte[65536]; int n; while ((n = in.read(b)) > 0) md.update(b, 0, n); }
    StringBuilder s = new StringBuilder(); for (byte x : md.digest()) s.append(String.format("%02x", x)); return s.toString();
  }
  void done(Dl.Rec r) {
    if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) return;
    NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
    nm.notify((int) (r.id % 100000) + 100, new Notification.Builder(this, "dl_done").setSmallIcon(R.drawable.ic_notif)
        .setContentTitle("اكتمل تحميل " + r.name).setContentText("اضغط لفتح التحميلات والتثبيت").setContentIntent(open()).setAutoCancel(true).build());
  }
}
