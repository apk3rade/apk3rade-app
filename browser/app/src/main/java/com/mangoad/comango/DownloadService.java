package com.mangoad.comango;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.IBinder;
import android.os.PowerManager;
import android.provider.MediaStore;

import com.yausername.youtubedl_android.YoutubeDL;
import com.yausername.youtubedl_android.YoutubeDLRequest;

import java.io.*;
import java.util.Locale;

/** Foreground service that runs one yt-dlp download so it survives leaving the app. */
public class DownloadService extends Service {
    interface Listener { void onProgress(int per1000, String text); void onDone(String text); }

    static volatile Listener listener;
    static volatile boolean running;
    static volatile String lastText = "", processId;
    static volatile int lastProgress;
    static final String CH = "dl", ACTION_CANCEL = "cancel";
    PowerManager.WakeLock wl;

    @Override public IBinder onBind(Intent i) { return null; }

    static void cancel() { String p = processId; if (p != null) YoutubeDL.getInstance().destroyProcessById(p); }

    void notifyNow(String text, int per1000, boolean ongoing) {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        nm.notify(7, build(text, per1000, ongoing));
    }

    Notification build(String text, int per1000, boolean ongoing) { return buildNotification(this, text, per1000, ongoing); }

    /**
     * The progress notification. Static and context-takeable so a test can build it: the cancel action's
     * icon must never be null, because Notification.Action.Builder rejects that and the foreground
     * service would die before the download started.
     */
    static Notification buildNotification(android.content.Context ctx, String text, int per1000, boolean ongoing) {
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(ctx, CH) : new Notification.Builder(ctx);
        b.setSmallIcon(R.drawable.ic_wolf_notify).setContentTitle("Comango").setContentText(text).setOngoing(ongoing);
        PendingIntent open = PendingIntent.getActivity(ctx, 0, new Intent(ctx, DownloaderActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE);
        b.setContentIntent(open);
        if (ongoing) {
            b.setProgress(1000, per1000, per1000 <= 0);
            PendingIntent c = PendingIntent.getService(ctx, 1, new Intent(ctx, DownloadService.class).setAction(ACTION_CANCEL), PendingIntent.FLAG_IMMUTABLE);
            b.addAction(new Notification.Action.Builder(
                android.graphics.drawable.Icon.createWithResource(ctx, R.drawable.ic_close), "إلغاء", c).build());
        } else b.setAutoCancel(true);
        return b.build();
    }

    @Override public int onStartCommand(Intent in, int flags, int startId) {
        if (in != null && ACTION_CANCEL.equals(in.getAction())) { cancel(); return START_NOT_STICKY; }
        if (in == null || running) return START_NOT_STICKY;
        if (Build.VERSION.SDK_INT >= 26) {
            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(new NotificationChannel(CH, "التحميلات", NotificationManager.IMPORTANCE_LOW));
        }
        Notification n = build("بدأ التحميل...", 0, true);
        if (Build.VERSION.SDK_INT >= 29) startForeground(7, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC); else startForeground(7, n);
        running = true; lastProgress = 0; lastText = "بدأ التحميل...";
        final String url = in.getStringExtra("url"), ch = in.getStringExtra("choice");
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "comango:dl"); wl.acquire(2 * 60 * 60 * 1000L);
        new Thread(() -> run(url, ch), "dl").start();
        return START_NOT_STICKY;
    }

    void emit(String text, int p) {
        lastText = text; lastProgress = p; lastTick = System.currentTimeMillis();
        final Listener l = listener;
        if (l != null) DownloaderActivity.UI.post(() -> l.onProgress(p, text));
        notifyNow(text, p, true);
    }

    /** If the engine says nothing at all for this long, the download is treated as stuck. */
    static final long STALL_MS = 120000L;
    volatile long lastTick = System.currentTimeMillis();

    void run(String url, String ch) {
        String result;
        lastTick = System.currentTimeMillis();
        startWatchdog();
        try {
            File ext = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
            if (ext == null) throw new IOException("التخزين الخارجي مش متاح على الجهاز");
            File dir = new File(ext, "Comango");
            if (!dir.exists() && !dir.mkdirs()) throw new IOException("مش قادر أعمل مجلد التحميل");
            File[] old = dir.listFiles();
            if (old != null) for (File f : old) f.delete();
            processId = "dl" + System.currentTimeMillis();
            YoutubeDLRequest r = new YoutubeDLRequest(url);
            r.addOption("--no-playlist");
            r.addOption("--no-mtime");
            r.addOption("--concurrent-fragments", 4);
            r.addOption("-o", new File(dir, "%(title).80s [%(id)s].%(ext)s").getAbsolutePath());
            if ("mp3".equals(ch)) { r.addOption("-f", "bestaudio/best"); r.addOption("-x"); r.addOption("--audio-format", "mp3"); r.addOption("--audio-quality", "0"); }
            else if ("m4a".equals(ch)) { r.addOption("-f", "bestaudio[ext=m4a]/bestaudio/best"); r.addOption("-x"); r.addOption("--audio-format", "m4a"); }
            else {
                int h = 0;
                try { h = Integer.parseInt(ch.substring(2)); } catch (Exception ignored) {}
                String cap = h > 0 ? "[height<=" + h + "]" : "";
                r.addOption("-f", "bestvideo" + cap + "[ext=mp4]+bestaudio[ext=m4a]/bestvideo" + cap + "+bestaudio/best" + cap + "/best");
                r.addOption("--merge-output-format", "mp4");
            }
            final long[] lastEmit = {0};
            YoutubeDL.getInstance().execute(r, processId, (progress, eta, line) -> {
                long now = System.currentTimeMillis();
                if (now - lastEmit[0] > 700) {
                    lastEmit[0] = now;
                    float p = progress == null ? 0 : Math.max(0, progress); long e = eta == null ? -1 : eta;
                    emit("جاري التحميل " + (int) p + "%" + (e > 0 ? " • باقي " + DownloaderActivity.fmtDur((int) e) : ""), (int) (p * 10));
                }
                return kotlin.Unit.INSTANCE;
            });
            File[] out = dir.listFiles();
            File best = null;
            if (out != null) for (File f : out) if (!f.getName().endsWith(".part") && !f.getName().endsWith(".ytdl") && (best == null || f.length() > best.length())) best = f;
            if (best == null) throw new IOException("الملف مش موجود بعد التحميل");
            result = "تم التحميل ✓\n" + publish(best);
        } catch (Throwable e) {
            String m = String.valueOf(e.getMessage()); if (m.length() > 300) m = m.substring(0, 300);
            result = e instanceof YoutubeDL.CanceledException ? "تم الإلغاء" : "فشل التحميل.\n" + m;
        }
        finish(result);
    }

    /**
     * A download that goes quiet used to sit in the notification forever. This turns silence into a
     * failure the user can read and act on, and it stops the engine rather than leaving it running.
     */
    void startWatchdog() {
        Thread w = new Thread(() -> {
            while (running) {
                try { Thread.sleep(15000); } catch (InterruptedException e) { return; }
                if (!running) return;
                long idle = System.currentTimeMillis() - lastTick;
                if (idle > STALL_MS) {
                    try { String p = processId; if (p != null) YoutubeDL.getInstance().destroyProcessById(p); } catch (Throwable ignored) {}
                    finish("التحميل وقف: مفيش أي تقدم من " + (STALL_MS / 1000) + " ثانية.\nممكن تكون الشبكة قطعت أو الموقع رفض الطلب. جرّب تاني، ولو كرر جرّب جودة أقل.");
                    return;
                }
            }
        }, "dl-watchdog");
        w.setDaemon(true);
        w.start();
    }

    void finish(String text) {
        running = false; processId = null; lastText = text;
        if (wl != null && wl.isHeld()) wl.release();
        final Listener l = listener;
        if (l != null) { final String t = text; DownloaderActivity.UI.post(() -> l.onDone(t)); }
        stopForeground(true);
        notifyNow(text.replace("\n", " "), 0, false);
        stopSelf();
    }

    String publish(File f) throws IOException {
        String name = f.getName();
        String ext = name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.US);
        String mime = ext.equals("mp3") ? "audio/mpeg" : ext.equals("m4a") ? "audio/mp4" : ext.equals("webm") ? "video/webm" : ext.equals("mkv") ? "video/x-matroska" : "video/mp4";
        if (Build.VERSION.SDK_INT >= 29) {
            ContentValues cv = new ContentValues();
            cv.put(MediaStore.Downloads.DISPLAY_NAME, name);
            cv.put(MediaStore.Downloads.MIME_TYPE, mime);
            cv.put(MediaStore.Downloads.RELATIVE_PATH, "Download/Comango");
            Uri u = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
            if (u == null) throw new IOException("تعذر الحفظ في التنزيلات");
            try (OutputStream o = getContentResolver().openOutputStream(u); InputStream i = new FileInputStream(f)) { copy(i, o); }
        } else {
            if (checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) != android.content.pm.PackageManager.PERMISSION_GRANTED)
                throw new IOException("صلاحية التخزين مش ممنوحة: الإعدادات ← التطبيقات ← Comango ← الأذونات");
            File d = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Comango"); d.mkdirs();
            try (OutputStream o = new FileOutputStream(new File(d, name)); InputStream i = new FileInputStream(f)) { copy(i, o); }
            android.media.MediaScannerConnection.scanFile(this, new String[]{new File(d, name).getAbsolutePath()}, null, null);
        }
        f.delete();
        return "التنزيلات / Comango / " + name;
    }

    static void copy(InputStream i, OutputStream o) throws IOException { byte[] b = new byte[65536]; int n; while ((n = i.read(b)) > 0) o.write(b, 0, n); }
}
