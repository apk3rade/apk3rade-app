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
    String choiceLabel = "";
    String analyzedUrl;
    VideoInfo info;
    String processId;
    volatile boolean busy;
    /** A download waiting on the storage permission answer, so the service never starts before the grant lands. */
    String pendingStart;
    /** Came from the home-screen tile: take the clipboard link and start looking at it straight away. */
    static final String EXTRA_FROM_WIDGET = "from_widget";
    /** Which row to preselect once the formats are known: "video" or "audio". */
    static final String EXTRA_PICK = "pick";
    String pendingPick;

    int dp(int v) { return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        int th = getSharedPreferences("mb", MODE_PRIVATE).getInt("theme", 0);
        boolean sys = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        dark = th == 2 || (th == 0 && sys);
        Ds.dark = dark; Ds.pal = 3; Ds.init(this); Ds.setFont(this, getSharedPreferences("mb", MODE_PRIVATE).getBoolean("sysfont", false));
        bg = Ds.bg(); fg = Ds.text(); field = Ds.night() ? Ds.surface() : 0xFFE7EDF5;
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
        boolean fromWidget = false;
        if (i != null) {
            t = i.getStringExtra(Intent.EXTRA_TEXT);
            if (t == null && i.getData() != null) t = i.getData().toString();
            fromWidget = i.getBooleanExtra(EXTRA_FROM_WIDGET, false);
            String pick = i.getStringExtra(EXTRA_PICK);
            if (pick != null) pendingPick = pick;
        }
        String u = extractUrl(t);
        if (u == null) {
            try {
                ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                if (cm.hasPrimaryClip()) { ClipData d = cm.getPrimaryClip(); if (d != null && d.getItemCount() > 0) u = extractUrl(String.valueOf(d.getItemAt(0).getText())); }
            } catch (Exception ignored) {}
        }
        // a link handed to the screen is analysed at once; the widget asks for the same thing from the clipboard
        if (u != null) { link.setText(u); if (fromWidget || (t != null && extractUrl(t) != null)) analyze(); }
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
                // Checking for a newer yt-dlp binary costs a round trip, and sometimes a full download, on every
                // visit; once a week is plenty and keeps this screen fast.
                long last = c.getSharedPreferences("mb", Context.MODE_PRIVATE).getLong("ytdl_checked", 0);
                if (shouldCheckForUpdate(last, System.currentTimeMillis())) {
                    try { YoutubeDL.getInstance().updateYoutubeDL(c.getApplicationContext(), YoutubeDL.UpdateChannel.STABLE.INSTANCE); } catch (Throwable ignored) {}
                    c.getSharedPreferences("mb", Context.MODE_PRIVATE).edit().putLong("ytdl_checked", System.currentTimeMillis()).apply();
                }
            } catch (Throwable e) {
                engineFailed = true;
                engineError = describe(e);
                android.util.Log.e("comango", "download engine failed to start", e);
            }
        }).start();
    }

    /**
     * A failure that says "null" tells nobody anything. This keeps the exception type and walks the
     * cause chain, so a phone that fails shows something that can be acted on.
     */
    static String describe(Throwable e) {
        if (e == null) return "خطأ غير معروف";
        StringBuilder b = new StringBuilder(e.getClass().getSimpleName());
        String m = e.getMessage();
        if (m != null && !m.trim().isEmpty()) b.append(": ").append(m.trim());
        Throwable c = e.getCause();
        for (int i = 0; c != null && i < 4; i++) {
            b.append(" ← ").append(c.getClass().getSimpleName());
            String cm = c.getMessage();
            if (cm != null && !cm.trim().isEmpty()) b.append(": ").append(cm.trim());
            if (c == c.getCause()) break;
            c = c.getCause();
        }
        return b.toString();
    }

    /** Sites the screen is meant for. A page address is refused before the engine is even touched. */
    static final String[] VIDEO_HOSTS = {
        "youtube.com", "youtu.be", "youtube-nocookie.com", "facebook.com", "fb.watch", "instagram.com",
        "tiktok.com", "twitter.com", "x.com", "vimeo.com", "dailymotion.com", "twitch.tv",
        "soundcloud.com", "reddit.com", "redd.it", "pinterest.com", "snapchat.com", "streamable.com",
        "rumble.com", "bilibili.com", "ok.ru", "vk.com", "tumblr.com", "linkedin.com"
    };

    static boolean looksLikeVideo(String url) {
        try {
            String h = java.net.URI.create(url).getHost();
            if (h == null) return false;
            h = h.toLowerCase(Locale.US);
            if (h.startsWith("www.")) h = h.substring(4);
            if (h.startsWith("m.")) h = h.substring(2);
            for (String v : VIDEO_HOSTS) if (h.equals(v) || h.endsWith("." + v)) return true;
            return false;
        } catch (Throwable t) { return false; }
    }

    /** yt-dlp's own updater is worth a check once a week, not on every visit to this screen. */
    static boolean shouldCheckForUpdate(long lastCheckMs, long nowMs) {
        return lastCheckMs <= 0 || nowMs - lastCheckMs > 7L * 24 * 3600 * 1000;
    }

    Button btn(String t, boolean primary) {
        Button b = new Button(this);
        b.setText(t); b.setAllCaps(false); b.setTextSize(15); b.setTypeface(Ds.reg);
        GradientDrawable g = new GradientDrawable();
        g.setColor(primary ? Ds.primary() : field); g.setCornerRadius(dp(24));
        b.setBackground(g);
        b.setTextColor(primary ? (Ds.night() ? 0xFF0B1017 : 0xFFFFFFFF) : fg);
        b.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(48)));
        ((LinearLayout.LayoutParams) b.getLayoutParams()).topMargin = dp(10);
        return b;
    }

    TextView tv(String s, int size, int color) { TextView v = new TextView(this); v.setText(s); v.setTextSize(size); v.setTextColor(color); v.setTypeface(Ds.reg); return v; }

    void build() {
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(bg);
        sv.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(20), dp(24), dp(20), dp(24));
        LinearLayout hrow = new LinearLayout(this); hrow.setGravity(Gravity.CENTER_VERTICAL);
        ImageView wm = new ImageView(this); wm.setImageResource(R.drawable.ic_wolf);
        wm.setColorFilter(Ds.primary(), android.graphics.PorterDuff.Mode.SRC_IN);
        LinearLayout.LayoutParams wl = new LinearLayout.LayoutParams(dp(32), dp(32)); wl.setMarginEnd(dp(10));
        hrow.addView(wm, wl);
        TextView h = tv("تحميل فيديو", 24, Ds.primary());
        h.setTypeface(Ds.bold);
        hrow.addView(h);
        col.addView(hrow);
        col.addView(tv("الصق رابط الفيديو أو شاركه مع كومانجو، واختار الجودة أو صوت فقط.", 14, Ds.muted()));
        link = new EditText(this); link.setTypeface(Ds.reg);
        link.setHint("رابط الفيديو"); link.setSingleLine(true); link.setTextColor(fg); link.setHintTextColor(0xFF888888);
        link.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        link.setTextDirection(View.TEXT_DIRECTION_LTR); link.setPadding(dp(16), 0, dp(16), 0);
        GradientDrawable g = new GradientDrawable(); g.setColor(field); g.setCornerRadius(dp(24)); link.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(48)); lp.topMargin = dp(16);
        col.addView(link, lp);
        link.addTextChangedListener(new android.text.TextWatcher() {
            public void afterTextChanged(android.text.Editable e) {
                String now = extractUrl(e == null ? "" : e.toString());
                if (info != null && (now == null || !now.equals(analyzedUrl))) resetAnalysis();
            }
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
        });
        analyzeBtn = btn("عرض الجودات", true);
        analyzeBtn.setOnClickListener(v -> analyze());
        col.addView(analyzeBtn);
        status = tv("", 14, fg); status.setPadding(0, dp(12), 0, dp(4));
        // Long press the status line to copy it: the exact text is what we need when a download fails.
        status.setOnLongClickListener(v -> {
            String t = String.valueOf(status.getText());
            if (t.trim().isEmpty()) return false;
            try { ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("comango", t)); } catch (Throwable ignored) {}
            android.widget.Toast.makeText(this, "اتنسخ. ابعتهولنا ونعرف المشكلة", android.widget.Toast.LENGTH_SHORT).show();
            return true;
        });
        col.addView(status);
        results = new LinearLayout(this); results.setOrientation(LinearLayout.VERTICAL);
        col.addView(results);
        bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(1000); bar.setVisibility(View.GONE);
        bar.getProgressDrawable().setColorFilter(Ds.primary(), android.graphics.PorterDuff.Mode.SRC_IN);
        col.addView(bar, new LinearLayout.LayoutParams(-1, dp(6)));
        dlBtn = btn("تحميل", true); dlBtn.setVisibility(View.GONE); dlBtn.setOnClickListener(v -> download());
        col.addView(dlBtn);
        cancelBtn = btn("إلغاء", false); cancelBtn.setVisibility(View.GONE);
        cancelBtn.setOnClickListener(v -> DownloadService.cancel());
        col.addView(cancelBtn);
        TextView note = tv("حمّل المحتوى المسموح لك بتحميله فقط. بعض المنصات تمنع التحميل في شروطها، والمسؤولية على المستخدم.", 12, Ds.muted());
        note.setPadding(0, dp(24), 0, 0);
        col.addView(note);
        sv.addView(col);
        setContentView(sv);
    }

    void setStatus(final String s) { UI.post(() -> status.setText(s)); }

    /** The link no longer matches what was analysed: drop the stale formats and the download button. */
    void resetAnalysis() {
        info = null; choice = null; analyzedUrl = null;
        if (results != null) results.removeAllViews();
        if (dlBtn != null) dlBtn.setVisibility(View.GONE);
        setStatus("الرابط اتغير. اضغط «عرض الجودات» تاني علشان تختار الجودة.");
    }

    /**
     * Runs a call that can hang (the engine is a native process behind a JNI call) with a hard
     * deadline, so the screen can always say something instead of waiting forever.
     */
    static <T> T withTimeout(final java.util.concurrent.Callable<T> task, long ms, String what) throws Exception {
        final Object[] result = new Object[2];
        Thread t = new Thread(() -> {
            try { result[0] = task.call(); }
            catch (Throwable e) { result[1] = e; }
        }, "timeout-" + what);
        t.setDaemon(true);
        t.start();
        t.join(ms);
        if (t.isAlive()) {
            t.interrupt();
            throw new RuntimeException(what + " مش بيرد بعد " + (ms / 1000) + " ثانية. جرب تاني، ولو فضل واقف جرّب فيديو تاني أو افتح الرابط في المتصفح.");
        }
        if (result[1] != null) {
            Throwable e = (Throwable) result[1];
            if (e instanceof Exception) throw (Exception) e;
            throw new RuntimeException(e);
        }
        @SuppressWarnings("unchecked") T out = (T) result[0];
        return out;
    }

    /** How long the engine may take to answer before the screen stops waiting and says so. */
    static final long ANALYZE_TIMEOUT_MS = 75000L;

    void analyze() {
        if (busy) return;
        final String url = extractUrl(link.getText().toString());
        if (url == null) { setStatus("اكتب رابط صحيح يبدأ بـ http"); return; }
        if (!looksLikeVideo(url)) {
            setStatus("الرابط ده مش رابط فيديو. الشاشة دي لتحميل فيديو من يوتيوب وفيسبوك وإنستجرام وتيك توك وغيرهم.\nالصق رابط الفيديو نفسه، مش صفحة الموقع.");
            return;
        }
        if (engineFailed) { setStatus("تعذر تشغيل محرك التحميل: " + engineError); return; }
        busy = true; info = null; choice = null; analyzedUrl = null;
        results.removeAllViews(); dlBtn.setVisibility(View.GONE);
        setStatus("جاري تحليل الرابط...");
        new Thread(() -> {
            String last = null;
            try {
                long end = System.currentTimeMillis() + 120000;
                int waited = 0;
                while (!engineReady && !engineFailed && System.currentTimeMillis() < end) {
                    Thread.sleep(500);
                    waited++;
                    if (waited == 6) setStatus("بنجهز محرك التحميل. أول مرة بياخد وقت لأنه بيفك ملفات المحرك على الجهاز...");
                    else if (waited == 60) setStatus("لسه بيفك ملفات المحرك. سيب الشاشة مفتوحة شوية.");
                }
                if (engineFailed) throw new RuntimeException(engineError);
                if (!engineReady) throw new RuntimeException("المحرك مجهزش في دقيقتين. اقفل الشاشة وافتحها تاني، ولو كرر جرّب تعيد تثبيت التطبيق.");
                VideoInfo vi = null;
                boolean yt = url.contains("youtube.com") || url.contains("youtu.be");
                String[] clients = yt ? YT_CLIENTS : new String[]{""};
                for (int i = 0; i < clients.length; i++) {
                    try {
                        YoutubeDLRequest r = new YoutubeDLRequest(url);
                        r.addOption("--no-playlist");
                        r.addOption("--socket-timeout", "20");
                        r.addOption("--retries", "2");
                        if (!clients[i].isEmpty()) {
                            r.addOption("--extractor-args", "youtube:player_client=" + clients[i]);
                            setStatus("يوتيوب رفض المحاولة الأولى، بنجرب طريقة تانية...");
                        }
                        vi = withTimeout(() -> YoutubeDL.getInstance().getInfo(r), ANALYZE_TIMEOUT_MS, "محرك التحميل");
                        break;
                    } catch (Throwable e) {
                        last = String.valueOf(e.getMessage());
                        if (!isBlocked(last)) break;
                        if (i == clients.length - 1) throw e;
                    }
                }
                if (vi == null) throw new RuntimeException(last == null ? "تحليل فاشل" : last);
                info = vi; analyzedUrl = url;
                Bitmap th = fetchThumb(vi.getThumbnail());
                final VideoInfo fvi = vi;
                UI.post(() -> showInfo(fvi, th));
            } catch (Throwable e) {
                String m = String.valueOf(e.getMessage());
                if (isBlocked(m)) { setStatus(BLOCKED_HELP); return; }
                if (m.length() > 300) m = m.substring(0, 300);
                setStatus("تعذر تحليل الرابط. المنصة ممكن تكون غيرت حاجة أو الفيديو خاص أو محمي.\n" + m);
            } finally { busy = false; }
        }).start();
    }

    /** yt-dlp player clients tried in order: no override first, then the mobile clients that skip the web bot check. */
    static final String[] YT_CLIENTS = {"", "android", "ios", "tv", "mweb"};

    static boolean isBlocked(String msg) {
        if (msg == null) return false;
        String m = msg.toLowerCase(Locale.US);
        return m.contains("sign in to confirm") || m.contains("not a bot") || m.contains("confirm you") || m.contains("cookies");
    }

    static final String BLOCKED_HELP =
        "يوتيوب رفض التحميل من الشبكة الحالية وطلب تأكيد إنك مش روبوت.\n\n"
        + "جرّب بالترتيب:\n"
        + "١. شغّل التحميل على بيانات الموبايل بدل الواي فاي (أهم خطوة).\n"
        + "٢. اقفل أي VPN أو بروكسي شغال.\n"
        + "٣. افتح الفيديو في تاب عادي في كومانجو، وبعدين شارك رابطه مع كومانجو من زر المشاركة.\n"
        + "٤. استنى دقايق وجرب تاني، الحظر ده مؤقت.\n\n"
        + "النسخة دي مش بتستخدم حساب جوجل ولا كوكيز، فمفيش حل تاني من داخل التطبيق.";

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
        TextView t = tv(vi.getTitle() == null ? "" : vi.getTitle(), 17, fg); t.setTypeface(Ds.bold);
        t.setPadding(0, dp(10), 0, dp(2)); results.addView(t);
        String sub = (vi.getUploader() == null ? "" : vi.getUploader()) + (vi.getDuration() > 0 ? " • " + fmtDur(vi.getDuration()) : "");
        results.addView(tv(sub, 13, Ds.muted()));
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
        TextView vh = tv("فيديو", 15, Ds.primary()); vh.setPadding(0, dp(14), 0, dp(4)); results.addView(vh);
        final List<View> rows = new ArrayList<>(); final List<String> keys = new ArrayList<>();
        for (Map.Entry<Integer, Long> e : heights.entrySet()) addChoice("v:" + e.getKey(), e.getKey() + "p" + size(e.getValue()), rows, keys);
        if (heights.isEmpty()) addChoice("v:0", "أفضل جودة متاحة", rows, keys);
        TextView ah = tv("صوت فقط", 15, Ds.primary()); ah.setPadding(0, dp(14), 0, dp(4)); results.addView(ah);
        addChoice("mp3", "MP3 (أعلى جودة)", rows, keys);
        addChoice("m4a", "M4A (الصوت الأصلي)", rows, keys);
        // default: whatever was picked last time if it is still on offer, else the top video quality
        pick(preferred(keys, prefs().getString("dl_quality", ""), pendingPick), rows, keys);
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
            if (on && r.getTag() != null) choiceLabel = String.valueOf(r.getTag());
            r.setText((on ? "●  " : "○  ") + r.getTag());
            GradientDrawable g = new GradientDrawable(); g.setColor(field); g.setCornerRadius(dp(14));
            if (on) g.setStroke(dp(2), Ds.primary());
            r.setBackground(g);
        }
    }

    final DownloadService.Listener dlListener = new DownloadService.Listener() {
        public void onProgress(int p, String text) { bar.setVisibility(View.VISIBLE); bar.setProgress(p); status.setText(text); showRunning(true); }
        public void onDone(String text) { status.setText(text); bar.setVisibility(View.GONE); showRunning(false); }
    };

    void showRunning(boolean on) {
        if (cancelBtn == null) return;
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

    /**
     * The quality to preselect: what the caller asked for (the toast's "صوت" or "فيديو"), else the one
     * saved from a past download when it is still offered, else the first row.
     */
    static String preferred(List<String> keys, String saved, String want) {
        if (keys == null || keys.isEmpty()) return "";
        if ("audio".equals(want)) {
            if (keys.contains("mp3")) return "mp3";
            if (keys.contains("m4a")) return "m4a";
        }
        if ("video".equals(want)) for (String k : keys) if (k.startsWith("v:")) return k;
        if (saved != null && !saved.isEmpty() && keys.contains(saved)) return saved;
        return keys.get(0);
    }

    static String preferred(List<String> keys, String saved) { return preferred(keys, saved, null); }

    android.content.SharedPreferences prefs() { return getSharedPreferences("mb", MODE_PRIVATE); }

    /** True when the connection in use is metered (mobile data), where a video download can cost real money. */
    boolean onMobileData() {
        try {
            android.net.ConnectivityManager cm = (android.net.ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
            android.net.NetworkInfo ni = cm.getActiveNetworkInfo();
            return ni != null && ni.isConnected() && cm.isActiveNetworkMetered();
        } catch (Throwable t) { return false; }
    }

    void download() {
        if (choice == null || info == null || DownloadService.running) return;
        final String url = extractUrl(link.getText().toString());
        if (url == null || analyzedUrl == null || !url.equals(analyzedUrl)) { resetAnalysis(); return; }
        prefs().edit().putString("dl_quality", choice).apply();
        if (onMobileData()) { askMobileData(url); return; }
        start(url);
    }

    /** Mobile data costs money here, and the app has a wifi-only switch: say what will be used before spending it. */
    void askMobileData(final String url) {
        boolean wifiOnly = prefs().getBoolean("wifionly", false);
        String what = choiceLabel.isEmpty() ? "الفيديو" : choiceLabel;
        String msg = "هتنزّل " + what + " على بيانات الموبايل."
            + (wifiOnly ? "\nإعداد \"التحميل على الواي فاي فقط\" مفعّل في الإعدادات." : "")
            + "\nكمّل على مسؤوليتك، أو استنى لما توصل واي فاي.";
        new Dlg(this)
            .setTitle(wifiOnly ? "الواي فاي فقط مفعّل" : "تحميل على بيانات الموبايل؟")
            .setMessage(msg)
            .setPositiveButton("تحميل بردو", (d, w) -> start(url))
            .setNegativeButton("إلغاء", null)
            .show();
    }

    void start(String url) {
        // Android 9 and older cannot write into public Downloads without this, and the answer arrives
        // asynchronously: starting the service now would fail the save on a device that never granted it.
        boolean granted = checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) == android.content.pm.PackageManager.PERMISSION_GRANTED;
        if (Dl.needsStoragePermission(Build.VERSION.SDK_INT, granted)) {
            pendingStart = url;
            setStatus("محتاجين إذن التخزين علشان نحفظ الملف. وافق على الطلب اللي ظهر.");
            requestPermissions(new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE}, 4);
            return;
        }
        // The notification permission is not worth blocking a download on: the file still saves without it.
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 2);
        beginService(url);
    }

    @Override public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        if (code != 4) return;
        String url = pendingStart;
        pendingStart = null;
        boolean ok = checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) == android.content.pm.PackageManager.PERMISSION_GRANTED;
        if (url == null) return;
        if (ok) beginService(url);
        else setStatus("من غير إذن التخزين الملف مش هيتحفظ. الإعدادات ← التطبيقات ← Comango ← الأذونات");
    }

    void beginService(String url) {
        Intent i = new Intent(this, DownloadService.class).putExtra("url", url).putExtra("choice", choice);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
        bar.setProgress(0); bar.setVisibility(View.VISIBLE); status.setText("بدأ التحميل...");
        showRunning(true);
    }
}
