package com.mangoad.comango;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

/**
 * Keeps the page's audio running while the app is in the background or the screen is off.
 *
 * A WebView stops its media when the host calls WebView.onPause(), which is what the app used to do
 * on every trip to the background. With background playback switched on, the activity leaves the
 * WebView running and holds this service instead: a mediaPlayback foreground service (Android 14
 * wants the type declared, and the notification is required with it), a partial wake lock so the
 * CPU keeps feeding the audio, and a MediaSession so the lock screen and headphone buttons can pause
 * it. The pause action runs back through pauseHook, which pauses the page and hands control back to
 * the normal lifecycle.
 */
public final class PlaybackService extends Service {
    static final String ACTION_START = "com.mangoad.comango.playback.START";
    static final String ACTION_STOP = "com.mangoad.comango.playback.STOP";
    static final String ACTION_PAUSE = "com.mangoad.comango.playback.PAUSE";
    static final int NOTIF_ID = 71;
    static final String CHANNEL = "comango_playback";

    /** True while the service is up, so the activity can avoid starting it twice. */
    static volatile boolean running;
    /** Set by the activity: pause the page's media. */
    static volatile Runnable pauseHook;

    PowerManager.WakeLock wake;
    MediaSession session;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent in, int flags, int startId) {
        String a = in == null ? ACTION_START : in.getAction();
        if (ACTION_STOP.equals(a)) { stopSelf(); return START_NOT_STICKY; }
        if (ACTION_PAUSE.equals(a)) { pause(); stopSelf(); return START_NOT_STICKY; }
        start();
        return START_NOT_STICKY;
    }

    void start() {
        if (running) return;
        channel();
        Notification n = notification();
        try {
            if (Build.VERSION.SDK_INT >= 29) startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
            else startForeground(NOTIF_ID, n);
        } catch (Throwable t) {
            stopSelf();
            return;
        }
        try {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            if (pm != null) {
                wake = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "comango:playback");
                wake.setReferenceCounted(false);
                wake.acquire();
            }
        } catch (Throwable ignored) {}
        try {
            session = new MediaSession(this, "Comango");
            session.setCallback(new MediaSession.Callback() {
                @Override public void onPlay() { setState(true); }
                @Override public void onPause() { pause(); stopSelf(); }
                @Override public void onStop() { pause(); stopSelf(); }
            });
            session.setActive(true);
            setState(true);
        } catch (Throwable ignored) {}
        running = true;
    }

    void setState(boolean playing) {
        try {
            session.setPlaybackState(new PlaybackState.Builder()
                .setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_STOP)
                .setState(playing ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED, PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1f)
                .build());
        } catch (Throwable ignored) {}
    }

    void pause() {
        Runnable r = pauseHook;
        if (r != null) { try { r.run(); } catch (Throwable ignored) {} }
    }

    @Override public void onDestroy() {
        running = false;
        try { if (wake != null && wake.isHeld()) wake.release(); } catch (Throwable ignored) {}
        wake = null;
        try { if (session != null) { session.setActive(false); session.release(); } } catch (Throwable ignored) {}
        session = null;
        super.onDestroy();
    }

    void channel() {
        if (Build.VERSION.SDK_INT < 26) return;
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm == null || nm.getNotificationChannel(CHANNEL) != null) return;
            NotificationChannel ch = new NotificationChannel(CHANNEL, "التشغيل في الخلفية", NotificationManager.IMPORTANCE_LOW);
            ch.setShowBadge(false);
            ch.setSound(null, null);
            nm.createNotificationChannel(ch);
        } catch (Throwable ignored) {}
    }

    Notification notification() {
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class),
            PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        PendingIntent pause = PendingIntent.getService(this, 1, new Intent(this, PlaybackService.class).setAction(ACTION_PAUSE),
            PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, CHANNEL)
            : new Notification.Builder(this);
        b.setContentTitle("كومانجو")
            .setContentText("الصوت شغال من الصفحة اللي فاتحها")
            .setSmallIcon(R.drawable.ic_wolf_notify)
            .setContentIntent(open)
            .setOngoing(true)
            .addAction(new Notification.Action.Builder(null, "إيقاف", pause).build());
        return b.build();
    }
}
