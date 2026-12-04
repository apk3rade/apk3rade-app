package com.mangoad.comango;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;

import com.yausername.ffmpeg.FFmpeg;
import com.yausername.youtubedl_android.YoutubeDL;
import com.yausername.youtubedl_android.YoutubeDLRequest;
import com.yausername.youtubedl_android.mapper.VideoFormat;
import com.yausername.youtubedl_android.mapper.VideoInfo;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Video downloader: paste or share a link, pick quality or audio-only, download (yt-dlp). */
public class DownloaderActivity extends Activity {
    static final Handler UI = new Handler(Looper.getMainLooper());
    static volatile boolean engineReady = false, engineFailed = false;
    static String engineError = "";

    boolean dark;
    int bg, fg, field;
    EditText link;
    LinearLayout results;
    TextView status;
    ProgressBar bar;
    Button analyzeBtn, dlBtn, cancelBtn;
    // current choice: "v:<height>", "mp3", "m4a"
    String choice;
    VideoInfo info;
    String processId;
    volatile boolean busy;

    int dp(int v) { return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        int th = getSharedPreferences("mb", MODE_PRIVATE).getInt("theme", 0);
        boolean sys = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        dark = th == 2 || (th == 0 && sys);
        bg = dark ? 0xFF14142B : 0xFFFFFFFF; fg = dark ? 0xFFEDEDED : 0xFF202124; field = dark ? 0xFF24243F : 0xFFF1F3F4;
        getWindow().setStatusBarColor(bg); getWindow().setNavigationBarColor(bg);
        if (!dark) getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        build();
        initEngine(this);
        if (Build.VERSION.SDK_INT < 29 && checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) != android.content.pm.PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE}, 1);
        handleIntent(getIntent());
    }

    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); handleIntent(i); }

    void handleIntent(Intent i) {
        String t = null;
        if (i != null) {
            t = i.getStringExtra(Intent.EXTRA_TEXT);
            if (t == null && i.getData() != null) t = i.getData().toString();
        }
        String u = extractUrl(t);
        if (u == null) {
            try {
                ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                if (cm.hasPrimaryClip()) { ClipData d = cm.getPrimaryClip(); if (d != null && d.getItemCount() > 0) u = extractUrl(String.valueOf(d.getItemAt(0).getText())); }
            } catch (Exception ignored) {}
        }
        if (u != null) { link.setText(u); if (t != null && extractUrl(t) != null) analyze(); }
    }

    static String extractUrl(String s) {
        if (s == null) return null;
        Matcher m = Pattern.compile("https?://[^\\s]+").matcher(s);
        return m.find() ? m.group() : null;
    }

    static synchronized void initEngine(final Context c) {
        if (engineReady) return;
        new Thread(() -> {
            try {
                YoutubeDL.getInstance().init(c.getApplicationContext());
                FFmpeg.getInstance().init(c.getApplicationContext());
                engineReady = true;
                try { YoutubeDL.getInstance().updateYoutubeDL(c.getApplicationContext(), YoutubeDL.UpdateChannel.STABLE.INSTANCE); } catch (Throwable ignored) {}
            } catch (Throwable e) { engineFailed = true; engineError = String.valueOf(e.getMessage()); }
        }).start();
    }

    Button btn(String t, boolean primary) {
        Button b = new Button(this);
        b.setText(t); b.setAllCaps(false); b.setTextSize(15);
        GradientDrawable g = new GradientDrawable();
        g.setColor(primary ? 0xFFFF8F00 : field); g.setCornerRadius(dp(24));
        b.setBackground(g);
        b.setTextColor(primary ? 0xFF14142B : fg);
        b.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(48)));
        ((LinearLayout.LayoutParams) b.getLayoutParams()).topMargin = dp(10);
        return b;
    }

    TextView tv(String s, int size, int color) { TextView v = new TextView(this); v.setText(s); v.setTextSize(size); v.setTextColor(color); return v; }

    void build() {
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(bg);
        sv.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(20), dp(24), dp(20), dp(24));
        TextView h = tv("تحميل فيديو", 24, 0xFFFF8F00);
        h.setTypeface(null, android.graphics.Typeface.BOLD);
        col.addView(h);
        col.addView(tv("الصق رابط الفيديو أو شاركه مع كومانجو، واختار الجودة أو صوت فقط.", 14, 0xFF8A8A8A));
        link = new EditText(this);
        link.setHint("رابط الفيديو"); link.setSingleLine(true); link.setTextColor(fg); link.setHintTextColor(0xFF888888);
        link.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        link.setTextDirection(View.TEXT_DIRECTION_LTR); link.setPadding(dp(16), 0, dp(16), 0);
        GradientDrawable g = new GradientDrawable(); g.setColor(field); g.setCornerRadius(dp(24)); link.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(48)); lp.topMargin = dp(16);
        col.addView(link, lp);
        analyzeBtn = btn("عرض الجودات", true);
        analyzeBtn.setOnClickListener(v -> analyze());
        col.addView(analyzeBtn);
        status = tv("", 14, fg); status.setPadding(0, dp(12), 0, dp(4));
        col.addView(status);
        results = new LinearLayout(this); results.setOrientation(LinearLayout.VERTICAL);
        col.addView(results);
        bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(1000); bar.setVisibility(View.GONE);
        bar.getProgressDrawable().setColorFilter(0xFFFF8F00, android.graphics.PorterDuff.Mode.SRC_IN);
        col.addView(bar, new LinearLayout.LayoutParams(-1, dp(6)));
        dlBtn = btn("تحميل", true); dlBtn.setVisibility(View.GONE); dlBtn.setOnClickListener(v -> download());
        col.addView(dlBtn);
        cancelBtn = btn("إلغاء", false); cancelBtn.setVisibility(View.GONE);
        cancelBtn.setOnClickListener(v -> DownloadService.cancel());
        col.addView(cancelBtn);
        TextView note = tv("حمّل المحتوى المسموح لك بتحميله فقط. بعض المنصات تمنع التحميل في شروطها، والمسؤولية على المستخدم.", 12, 0xFF8A8A8A);
        note.setPadding(0, dp(24), 0, 0);
        col.addView(note);
        sv.addView(col);
        setContentView(sv);
    }

    void setStatus(final String s) { UI.post(() -> status.setText(s)); }

    void analyze() {
        if (busy) return;
        final String url = extractUrl(link.getText().toString());
        if (url == null) { setStatus("اكتب رابط صحيح يبدأ بـ http"); return; }
        if (engineFailed) { setStatus("تعذر تشغيل محرك التحميل: " + engineError); return; }
        busy = true; info = null; choice = null;
        results.removeAllViews(); dlBtn.setVisibility(View.GONE);
        setStatus("جاري تحليل الرابط...");
        new Thread(() -> {
            try {
                long end = System.currentTimeMillis() + 60000;
                while (!engineReady && !engineFailed && System.currentTimeMillis() < end) Thread.sleep(200);
                if (!engineReady) throw new RuntimeException("المحرك لسه بيجهز، جرب بعد ثواني");
                YoutubeDLRequest r = new YoutubeDLRequest(url);
                r.addOption("--no-playlist");
                VideoInfo vi = YoutubeDL.getInstance().getInfo(r);
                info = vi;
                Bitmap th = fetchThumb(vi.getThumbnail());
                UI.post(() -> showInfo(vi, th));
            } catch (Throwable e) {
                String m = String.valueOf(e.getMessage());
                if (m.length() > 300) m = m.substring(0, 300);
                setStatus("تعذر تحليل الرابط. المنصة ممكن تكون غيرت حاجة أو الفيديو خاص أو محمي.\n" + m);
            } finally { busy = false; }
        }).start();
    }

    Bitmap fetchThumb(String u) {
        if (u == null || !u.startsWith("http")) return null;
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection();
            c.setConnectTimeout(8000); c.setReadTimeout(8000);
            return BitmapFactory.decodeStream(c.getInputStream());
        } catch (Exception e) { return null; }
    }

    static String size(long b) { return b <= 0 ? "" : String.format(Locale.US, " • %.1f MB", b / 1048576.0); }

    void showInfo(VideoInfo vi, Bitmap th) {
        status.setText("");
        results.removeAllViews();
        if (th != null) {
            ImageView iv = new ImageView(this); iv.setImageBitmap(th); iv.setAdjustViewBounds(true);
            results.addView(iv, new LinearLayout.LayoutParams(-1, -2));
        }
        TextView t = tv(vi.getTitle() == null ? "" : vi.getTitle(), 17, fg); t.setTypeface(null, android.graphics.Typeface.BOLD);
        t.setPadding(0, dp(10), 0, dp(2)); results.addView(t);
        String sub = (vi.getUploader() == null ? "" : vi.getUploader()) + (vi.getDuration() > 0 ? " • " + fmtDur(vi.getDuration()) : "");
        results.addView(tv(sub, 13, 0xFF8A8A8A));
        // video heights
        TreeMap<Integer, Long> heights = new TreeMap<>(Collections.reverseOrder());
        ArrayList<VideoFormat> fs = vi.getFormats();
        if (fs != null) for (VideoFormat f : fs) {
            String vc = f.getVcodec();
            if (vc != null && !vc.equals("none") && f.getHeight() > 0) {
                long sz = f.getFileSize() > 0 ? f.getFileSize() : f.getFileSizeApproximate();
                Long old = heights.get(f.getHeight());
                if (old == null || sz > old) heights.put(f.getHeight(), sz);
            }
        }
        TextView vh = tv("فيديو", 15, 0xFFFF8F00); vh.setPadding(0, dp(14), 0, dp(4)); results.addView(vh);
        final List<View> rows = new ArrayList<>(); final List<String> keys = new ArrayList<>();
        for (Map.Entry<Integer, Long> e : heights.entrySet()) addChoice("v:" + e.getKey(), e.getKey() + "p" + size(e.getValue()), rows, keys);
        if (heights.isEmpty()) addChoice("v:0", "أفضل جودة متاحة", rows, keys);
        TextView ah = tv("صوت فقط", 15, 0xFFFF8F00); ah.setPadding(0, dp(14), 0, dp(4)); results.addView(ah);
        addChoice("mp3", "MP3 (أعلى جودة)", rows, keys);
        addChoice("m4a", "M4A (الصوت الأصلي)", rows, keys);
        // default: first video quality
        pick(keys.get(0), rows, keys);
        dlBtn.setVisibility(View.VISIBLE);
    }

    static String fmtDur(int s) { return s >= 3600 ? String.format(Locale.US, "%d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60) : String.format(Locale.US, "%d:%02d", s / 60, s % 60); }

    void addChoice(final String key, String label, final List<View> rows, final List<String> keys) {
        TextView r = tv("○  " + label, 16, fg);
        r.setPadding(dp(14), dp(12), dp(14), dp(12));
        r.setTag(label);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.topMargin = dp(6);
        r.setLayoutParams(lp);
        GradientDrawable g = new GradientDrawable(); g.setColor(field); g.setCornerRadius(dp(14)); r.setBackground(g);
        r.setOnClickListener(v -> pick(key, rows, keys));
        rows.add(r); keys.add(key); results.addView(r);
    }

    void pick(String key, List<View> rows, List<String> keys) {
        choice = key;
        for (int i = 0; i < rows.size(); i++) {
            TextView r = (TextView) rows.get(i);
            boolean on = keys.get(i).equals(key);
            r.setText((on ? "●  " : "○  ") + r.getTag());
            GradientDrawable g = new GradientDrawable(); g.setColor(field); g.setCornerRadius(dp(14));
            if (on) g.setStroke(dp(2), 0xFFFF8F00);
            r.setBackground(g);
        }
    }

    final DownloadService.Listener dlListener = new DownloadService.Listener() {
        public void onProgress(int p, String text) { bar.setVisibility(View.VISIBLE); bar.setProgress(p); status.setText(text); showRunning(true); }
        public void onDone(String text) { status.setText(text); bar.setVisibility(View.GONE); showRunning(false); }
    };

    void showRunning(boolean on) {
        cancelBtn.setVisibility(on ? View.VISIBLE : View.GONE);
        dlBtn.setVisibility(!on && info != null ? View.VISIBLE : View.GONE);
        analyzeBtn.setEnabled(!on);
    }

    @Override protected void onResume() {
        super.onResume();
        DownloadService.listener = dlListener;
        if (DownloadService.running) { bar.setVisibility(View.VISIBLE); bar.setProgress(DownloadService.lastProgress); status.setText(DownloadService.lastText); showRunning(true); }
    }

    @Override protected void onPause() { super.onPause(); if (DownloadService.listener == dlListener) DownloadService.listener = null; }

    void download() {
        if (choice == null || info == null || DownloadService.running) return;
        final String url = extractUrl(link.getText().toString());
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 2);
        Intent i = new Intent(this, DownloadService.class).putExtra("url", url).putExtra("choice", choice);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
        bar.setProgress(0); bar.setVisibility(View.VISIBLE); status.setText("بدأ التحميل...");
        showRunning(true);
    }
}
