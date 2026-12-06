package com.mangoad.comango;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.app.DownloadManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.URLUtil;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.*;

import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.HashMap;
import java.util.TreeMap;
import java.util.TreeSet;

public class MainActivity extends Activity {
    static final String DESKTOP_UA = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";
    static final String HOME = UrlUtil.HOME;
    static final String[][] ENGINES = {
        {"Google", "https://www.google.com/search", "q"}, {"DuckDuckGo", "https://duckduckgo.com/", "q"},
        {"Bing", "https://www.bing.com/search", "q"}, {"Brave", "https://search.brave.com/search", "q"},
        {"Ecosia", "https://www.ecosia.org/search", "q"}, {"Yandex", "https://yandex.com/search/", "text"}};
    /** Default shortcuts: label, url, brand letter. */
    static final String[][] SHORTCUTS = {
        {"يوتيوب", "https://m.youtube.com", "Y"}, {"جوجل", "https://www.google.com", "G"},
        {"فيسبوك", "https://m.facebook.com", "F"}, {"إنستجرام", "https://www.instagram.com", "I"},
        {"تيك توك", "https://www.tiktok.com", "T"}, {"ويكيبيديا", "https://ar.wikipedia.org", "W"},
        {"متجر Apk3rade", "https://apk3rade.mangoad.online", "A"}, {"مانجو PDF", "https://apk3rade.mangoad.online/app/online.mangoad.mangopdf", "M"}};

    static class Tab {
        WebView wv; Bitmap thumb; androidx.webkit.ScriptHandler scriptHandler; String upgradedFrom;
        boolean incognito, fromHome; String title = "تبويب جديد"; String url = HOME; boolean docStart; final List<androidx.webkit.ScriptHandler> extHandlers = new ArrayList<>();
        /** Set before the WebView is destroyed, so nothing ever asks a dead renderer to draw. */
        boolean dead;
        /** What the shields blocked on the page that is open in this tab right now. */
        int blockedPage;
        /** The real address, while the tab is showing a translated copy of it. */
        String originalUrl;
    }

    Store store;
    Ext ext0;
    final List<Tab> tabs = new ArrayList<>();
    Tab cur;
    boolean desktop, adblock, noReels, bgAudio;
    /** Playback speed for pages with media; 1 is normal. */
    float speed = 1f;
    /** Whether the open page is playing something, refreshed while the app is in front. */
    volatile boolean mediaPlaying;
    final android.os.Handler ui = new android.os.Handler(android.os.Looper.getMainLooper());
    final Set<String> shieldsOff = new HashSet<>();
    int blockedCount = 0, theme = 0, engine = 0;
    /** Blocked requests this calendar month, counted on the device and never sent anywhere. */
    int monthCount = 0;
    /** Blocked per site for this run of the app, so the panel can show a real number and not a guess. */
    final java.util.Map<String, Integer> siteBlocked = new java.util.concurrent.ConcurrentHashMap<>();
    /** Sites the user asked to always translate. */
    final Set<String> autoTranslate = new HashSet<>();

    LinearLayout root, topBar, findBar, pill;
    TextView findCount;
    FrameLayout content;
    EditText urlBox, findBox;
    ImageView siteIcon, reloadBtn, menuBtn, shieldBtn;
    TextView shieldBar, trBar;
    /** The strip on a video page: speed, background audio and download, one tap from the video. */
    LinearLayout ytBar;
    LinearLayout ytNav;
    LinearLayout ytTop;
    /** The hairline between the page and the bottom bar, and the gap that lets the search field take the top bar. */
    View ytNavLine, ytTopSpacer;
    boolean ytMode;            // opened from the YouTube Comango icon: no browser bar, no tabs
    int ytPageDark = -1;       // the theme the YouTube page itself is drawn in: 1 dark, 0 light, -1 not known
    boolean ytThemePolling;    // the page is being asked which theme it is in
    boolean ytBarsHidden;      // the bars are slid off because he scrolled down
    boolean inPip;             // picture in picture takes the chrome off screen; the page decides what comes back
    int ytVersion = 1;         // 1 = the app window (no browser bar over YouTube), 0 = YouTube inside the browser
    boolean ytOnPage;          // the current tab is on YouTube
    ImageView ytHandle;        // the app version's only chrome: a dot at the edge for the menu and the way out
    boolean ytStripOn;         // the speed/download strip is off until he asks for it from the menu
    long sleepAt;              // ms, 0 when no timer
    boolean sleepAtEnd;        // close when the video ends
    boolean sleepDone;
    EditText ytSearchBox;
    final java.util.List<View> ytNavItems = new java.util.ArrayList<>();
    TextView ytSpeed;
    ImageView ytAudio;
    /** The short offer on a video page: the video, or just its sound. */
    View videoToast;
    String videoToastUrl;
    TextView tabsCount;
    FrameLayout tabsBtn;
    ProgressBar progress;
    View ntp, overlay, customView;
    WebChromeClient.CustomViewCallback customCb;
    boolean loading;

    int dp(int v) { return Ds.dp(this, v); }

    // ================= lifecycle =================
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ds.init(this);
        store = new Store(this);
        ytMode = getIntent() != null && getIntent().getBooleanExtra("yt_mode", false);
        // the pinned icon is the app version of YouTube, and it says so in the setting, not just this launch
        if (ytMode) { ytVersion = 1; store.sp.edit().putInt("yt_version", 1).apply(); }
        if (getIntent() != null && getIntent().getBooleanExtra("search", false)) ui.post(() -> focusSearch());
        ext = new Ext(this, store.sp);
        loadStyle();
        AdBlock.hostsOn = store.flag("l_hosts", true);
        theme = store.sp.getInt("theme", 2);
        engine = store.sp.getInt("engine", 0);
        desktop = store.flag("desktop", false);
        adblock = store.flag("adblock", true);
        bgAudio = store.flag("bg_audio", false);
        ytStripOn = store.sp.getBoolean("yt_strip", false);
        ytVersion = store.sp.getInt("yt_version", 1);
        speed = store.sp.getFloat("speed", 1f);
        noReels = store.flag("noreels", false);
        loadMonth();
        if (store.flag("store_suggest", true)) StoreIndex.load(getApplicationContext());
        Rules.init(this);
        Lists.init(this);
        shieldsOff.addAll(store.sp.getStringSet("shieldsOff", new HashSet<>()));
        autoTranslate.addAll(store.sp.getStringSet("autoTranslate", new HashSet<>()));
        resolveDark();
        buildUi();
        AdBlock.load(this);
        reloadLists();
        // signed YouTube rules: once a day, quietly, and only rebuild the tabs if something changed
        Rules.check(this, Rules.storeKey(this), false, () -> runOnUiThread(() -> reinstallAll()));
        // the block lists update themselves the same way, signed, once a day
        Lists.check(this, Rules.storeKey(this), false, () -> runOnUiThread(() -> { AdBlock.reload(this); reloadLists(); }));
        dlReceiver = new android.content.BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) {
                long id = i.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1);
                if (id >= 0) reportDownload(id, dlNames.remove(id));
            }
        };
        try {
            android.content.IntentFilter f = new android.content.IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(dlReceiver, f, Context.RECEIVER_NOT_EXPORTED);
            else registerReceiver(dlReceiver, f);
        } catch (Throwable ignored) {}
        Uri data = getIntent().getData();
        List<String[]> session = store.flag("restore", true) ? store.list("session") : new ArrayList<String[]>();
        if (data != null) newTab(data.toString(), false);
        else if (!session.isEmpty()) for (String[] t : session) newTab(t[1], false);
        else newTab(HOME, false);
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        if (i.getData() != null) newTab(i.getData().toString(), false);
    }

    void resolveDark() { resolveDark(getResources().getConfiguration()); }

    /** The theme in force for this configuration: dark when the app is told to be dark, else the system's. */
    void resolveDark(Configuration c) {
        boolean sys = (c.uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        Ds.dark = theme == 2 || (theme == 0 && sys);
    }

    /**
     * The bars take their colours from the theme in force right now, not from the one the app
     * started in: the system can flip to dark while the page is open, and the page follows it.
     */
    @Override public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        boolean was = Ds.dark;
        resolveDark(c);
        if (was != Ds.dark) {
            skinYtBars();
            if (cur != null) applyWebTheme(cur.wv);
            if (cur != null && HOME.equals(cur.url)) showHome(cur);
        }
    }

    /** Repaints the two YouTube bars for the current theme. Nothing is rebuilt, so the page stays put. */
    void skinYtBars() {
        if (root != null) root.setBackground(Ds.rootBg());
        if (ytTop != null) {
            ytTop.setBackgroundColor(YtSkin.bg());
            for (int i = 0; i < ytTop.getChildCount(); i++) {
                View v = ytTop.getChildAt(i);
                if (v instanceof ImageView) ((ImageView) v).setColorFilter(YtSkin.fg(), android.graphics.PorterDuff.Mode.SRC_IN);
            }
            if (ytSearchBox != null) {
                ytSearchBox.setTextColor(YtSkin.fg());
                ytSearchBox.setHintTextColor(YtSkin.idle());
                ytSearchBox.setBackground(Ds.round(YtSkin.field(), 20, this));
            }
        }
        if (ytNav != null) {
            ytNav.setBackgroundColor(YtSkin.bg());
            if (ytNavLine != null) ytNavLine.setBackgroundColor(YtSkin.line());
            updateYtNav();
        }
        applySystemBars();
    }

    @Override protected void onDestroy() {
        try { if (dlReceiver != null) unregisterReceiver(dlReceiver); } catch (Throwable ignored) {}
        super.onDestroy();
    }

    @Override protected void onPause() {
        super.onPause();
        CookieManager.getInstance().flush();
        if (cur != null) {
            // Background playback: leave the page running and hold a media service instead of pausing it.
            if (bgAudio && mediaPlaying && startPlayback()) { /* the WebView keeps playing */ }
            else cur.wv.onPause();
        }
        ui.removeCallbacks(mediaPoll);
        saveSession();
        flushMonth();
    }
    @Override protected void onResume() {
        super.onResume();
        stopPlayback();
        if (cur != null) cur.wv.onResume();
        if (bgAudio) ui.post(mediaPoll);
    }

    /** Watches the open page so onPause knows whether anything is actually playing. */
    final Runnable mediaPoll = new Runnable() {
        @Override public void run() {
            if ((!bgAudio && sleepAt <= 0 && !sleepAtEnd) || cur == null || cur.dead) return;
            try {
                cur.wv.evaluateJavascript(ContentFilter.MEDIA_PLAYING_JS, v -> mediaPlaying = v != null && v.contains("1"));
            } catch (Throwable ignored) {}
            if (sleepAt > 0 && android.os.SystemClock.elapsedRealtime() >= sleepAt) { sleepStop("خلص وقت النوم، والتشغيل وقف."); return; }
            if (sleepAtEnd) {
                try { cur.wv.evaluateJavascript(ContentFilter.MEDIA_ENDED_JS, v -> { if (v != null && v.contains("1")) sleepStop("الفيديو خلص، التطبيق اتقفل."); }); } catch (Throwable ignored) {}
            }
            ui.postDelayed(this, 1500);
        }
    };

    boolean startPlayback() {
        PlaybackService.pauseHook = () -> ui.post(() -> {
            if (cur != null && !cur.dead) {
                try { cur.wv.evaluateJavascript(ContentFilter.MEDIA_PAUSE_JS, null); } catch (Throwable ignored) {}
                cur.wv.onPause();
            }
            mediaPlaying = false;
        });
        try {
            Intent i = new Intent(this, PlaybackService.class).setAction(PlaybackService.ACTION_START);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
            return true;
        } catch (Throwable t) {
            PlaybackService.pauseHook = null;
            return false;
        }
    }

    void stopPlayback() {
        try { stopService(new Intent(this, PlaybackService.class)); } catch (Throwable ignored) {}
    }

    /** Playback speed for whatever is on the page, not only YouTube. */
    void setSpeed(float r) {
        speed = r;
        store.sp.edit().putFloat("speed", r).apply();
        applySpeed();
        updateYtBar();
        toast(r == 1f ? "السرعة العادية" : "السرعة ×" + (r == Math.round(r) ? String.valueOf((int) r) : String.valueOf(r)));
    }

    void applySpeed() {
        if (speed == 1f || cur == null || cur.dead) return;
        try { cur.wv.evaluateJavascript(ContentFilter.speedJs(speed), null); } catch (Throwable ignored) {}
    }

    boolean canPip() {
        return Build.VERSION.SDK_INT >= 26
            && getPackageManager().hasSystemFeature(android.content.pm.PackageManager.FEATURE_PICTURE_IN_PICTURE);
    }

    /** A small floating window that keeps the video going when the user leaves the app. */
    void enterPip() {
        if (cur == null || cur.url == null || HOME.equals(cur.url)) { toast("افتح فيديو الأول"); return; }
        if (!canPip()) { toast("الصورة داخل صورة مش متاحة على الجهاز ده"); return; }
        try {
            android.app.PictureInPictureParams.Builder b = new android.app.PictureInPictureParams.Builder();
            b.setAspectRatio(new android.util.Rational(16, 9));
            enterPictureInPictureMode(b.build());
        } catch (Throwable t) {
            toast("الصورة داخل صورة مش متاحة دلوقتي");
        }
    }

    @Override public void onPictureInPictureModeChanged(boolean in, android.content.res.Configuration c) {
        super.onPictureInPictureModeChanged(in, c);
        if (topBar == null) return;
        inPip = in;
        topBar.setVisibility(in ? View.GONE : View.VISIBLE);
        if (!in) updateYtNav();
        if (in) { if (ytBar != null) ytBar.setVisibility(View.GONE); } else updateYtBar();
        if (shieldBar != null) shieldBar.setVisibility(in ? View.GONE : (adblock && cur != null && shieldsOff.contains(hostOf(cur.url)) ? View.VISIBLE : View.GONE));
        if (findBar != null && in) findBar.setVisibility(View.GONE);
        if (!in) refreshShield();
    }

    @Override public boolean onKeyDown(int k, KeyEvent e) {
        if (k == KeyEvent.KEYCODE_BACK) {
            if (customView != null) { hideCustom(); return true; }
            if (overlay != null) { if (overlayBack != null) overlayBack.run(); else closeOverlay(); return true; }
            if (findBar.getVisibility() == View.VISIBLE) { closeFind(); return true; }
            if (cur != null && !HOME.equals(cur.url)) {
                if (cur.wv.canGoBack()) { cur.wv.goBack(); return true; }
                if (cur.fromHome) { showHome(cur); return true; }
            }
            if (tabs.size() > 1) { closeTab(cur); return true; }
        }
        return super.onKeyDown(k, e);
    }

    // ================= UI construction =================
    ImageView iconBtn(int res, int color, int sizeDp, int padDp, View.OnClickListener c) {
        ImageView v = new ImageView(this);
        v.setImageDrawable(Ds.icon(this, res, color));
        v.setPadding(dp(padDp), dp(padDp), dp(padDp), dp(padDp));
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        if (c != null) v.setOnClickListener(c);
        return v;
    }

    void buildUi() {
        ytNavItems.clear();
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackground(Ds.rootBg());
        if (Build.VERSION.SDK_INT >= 35) {
            root.setOnApplyWindowInsetsListener((v, ins) -> {
                android.graphics.Insets s = ins.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                android.graphics.Insets ime = ins.getInsets(WindowInsets.Type.ime());
                v.setPadding(s.left, s.top, s.right, Math.max(s.bottom, ime.bottom));
                return WindowInsets.CONSUMED;
            });
        }
        // --- top bar ---
        topBar = new LinearLayout(this);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(dp(10), dp(8), dp(6), dp(8)); topBar.setBackground(Ds.barBg(this));
        pill = new LinearLayout(this);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setBackground(Ds.heroBar() ? Ds.round(0xF2FFFFFF, 26, this) : Ds.glass(this, 26));
        pill.setPadding(dp(14), 0, dp(4), 0);
        siteIcon = new ImageView(this);
        siteIcon.setImageDrawable(Ds.icon(this, R.drawable.ic_search, Ds.muted()));
        pill.addView(siteIcon, new LinearLayout.LayoutParams(dp(20), dp(20)));
        urlBox = new EditText(this);
        urlBox.setSingleLine(true);
        urlBox.setHint("ابحث أو اكتب عنوان الموقع");
        urlBox.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, Ds.px(this, 15));
        urlBox.setTypeface(Ds.reg);
        urlBox.setTextColor(Ds.heroBar() ? Ds.text() : Ds.text()); urlBox.setHintTextColor(Ds.heroBar() ? 0xFF7A5F52 : Ds.muted());
        urlBox.setBackground(null);
        urlBox.setPadding(dp(10), dp(8), dp(10), dp(8));
        urlBox.setMinHeight(dp(44));
        urlBox.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        urlBox.setImeOptions(EditorInfo.IME_ACTION_GO);
        urlBox.setSelectAllOnFocus(true);
        urlBox.setTextDirection(View.TEXT_DIRECTION_LTR);
        urlBox.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        urlBox.setOnEditorActionListener((v, a, e) -> { go(urlBox.getText().toString()); return true; });
        urlBox.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence q, int a, int b, int c) {}
            public void onTextChanged(CharSequence q, int a, int b, int c) { if (urlBox.hasFocus()) showStoreSuggestions(q.toString()); }
            public void afterTextChanged(android.text.Editable q) {}
        });
        urlBox.setOnFocusChangeListener((v, f) -> { if (!f) hideSuggestions(); });
        pill.addView(urlBox, new LinearLayout.LayoutParams(0, -2, 1));
        reloadBtn = iconBtn(R.drawable.ic_refresh, Ds.muted(), 40, 9, v -> { if (cur == null) return; if (loading) cur.wv.stopLoading(); else if (HOME.equals(cur.url)) showHome(cur); else cur.wv.reload(); });
        pill.addView(reloadBtn);
        topBar.addView(pill, new LinearLayout.LayoutParams(0, -2, 1));
        shieldBtn = iconBtn(R.drawable.ic_shield, Ds.muted(), 40, 10, v -> showShields());
        topBar.addView(shieldBtn, new LinearLayout.LayoutParams(dp(40), dp(44)));
        tabsBtn = new FrameLayout(this);
        tabsCount = Ds.text(this, "1", 13, Ds.barFg(), true);
        tabsCount.setGravity(Gravity.CENTER);
        GradientDrawable tb = new GradientDrawable(); tb.setCornerRadius(dp(8)); tb.setStroke(dp(2), Ds.barFg()); tb.setColor(Color.TRANSPARENT);
        tabsCount.setBackground(tb);
        tabsBtn.addView(tabsCount, new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER));
        tabsBtn.setOnClickListener(v -> showTabs());
        topBar.addView(tabsBtn, new LinearLayout.LayoutParams(dp(44), dp(44)));
        menuBtn = iconBtn(R.drawable.ic_more, Ds.barFg(), 44, 10, v -> showMenu());
        topBar.addView(menuBtn);
        root.addView(topBar, new LinearLayout.LayoutParams(-1, -2));
        // --- YouTube's own top bar: search, the menu and the account, at YouTube's sizes ---
        // The actions sit in one cluster at the end the page's header leaves empty, with the account
        // outermost, the way YouTube arranges them. Their logo is not copied; this bar carries no mark.
        ytTop = new LinearLayout(this);
        ytTop.setGravity(Gravity.CENTER_VERTICAL);
        ytTop.setBackgroundColor(YtSkin.bg());
        ytTop.setPadding(dp(4), 0, dp(8), 0);
        ytTop.setVisibility(View.GONE);
        // the app version draws no browser bar, so the way back is in this one, where the app puts it
        ytTop.addView(iconBtn(R.drawable.ic_back, YtSkin.fg(), 44, 10, v -> {
            if (cur != null && cur.wv.canGoBack()) cur.wv.goBack(); else if (cur != null) showHome(cur);
        }));
        ytTop.addView(iconBtn(R.drawable.ic_search, YtSkin.fg(), 44, 10, v -> toggleYtSearch()));
        ytSearchBox = new EditText(this);
        ytSearchBox.setSingleLine(true);
        ytSearchBox.setHint("ابحث في يوتيوب");
        ytSearchBox.setTextColor(YtSkin.fg());
        ytSearchBox.setHintTextColor(YtSkin.idle());
        ytSearchBox.setBackground(Ds.round(YtSkin.field(), 20, this));
        ytSearchBox.setPadding(dp(16), dp(8), dp(16), dp(8));
        ytSearchBox.setVisibility(View.GONE);
        ytSearchBox.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        ytSearchBox.setOnEditorActionListener((v, a, e) -> { ytSearchGo(); return true; });
        ytTop.addView(ytSearchBox, new LinearLayout.LayoutParams(0, dp(36), 1));
        ytTopSpacer = new View(this);
        ytTop.addView(ytTopSpacer, new LinearLayout.LayoutParams(0, 1, 1));
        ytTop.addView(iconBtn(R.drawable.ic_more, YtSkin.fg(), 44, 10, v -> showMenu()));
        ytTop.addView(iconBtn(R.drawable.ic_person, YtSkin.fg(), 44, 10, v -> { if (cur != null) cur.wv.loadUrl(YT_ACCOUNT); }));
        // --- progress ---
        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100); progress.setVisibility(View.INVISIBLE);
        progress.getProgressDrawable().setColorFilter(Ds.primary(), android.graphics.PorterDuff.Mode.SRC_IN);
        root.addView(progress, new LinearLayout.LayoutParams(-1, dp(3)));
        // --- the video strip: on a video page, the two premium controls and the download, one tap away ---
        ytBar = new LinearLayout(this);
        ytBar.setGravity(Gravity.CENTER_VERTICAL);
        ytBar.setPadding(dp(12), 0, dp(6), 0);
        GradientDrawable ybd = new GradientDrawable(); ybd.setColor(Ds.surface()); ybd.setStroke(dp(1), Ds.primary());
        ytBar.setBackground(ybd);
        ytBar.setVisibility(View.GONE);
        ytBar.addView(iconBtn(R.drawable.ic_close, Ds.muted(), 34, 6, v -> closeStrip()));
        TextView speedCap = Ds.text(this, "السرعة", 12, Ds.muted(), false);
        speedCap.setPadding(dp(2), dp(10), dp(8), dp(10));
        ytBar.addView(speedCap);
        ytSpeed = Ds.text(this, speedLabel(), 13, Ds.primary(), true);
        ytSpeed.setGravity(Gravity.CENTER);
        ytSpeed.setPadding(dp(4), dp(10), dp(10), dp(10));
        ytSpeed.setOnClickListener(v -> speedDialog());
        ytBar.addView(ytSpeed);
        ytBar.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        ytAudio = iconBtn(R.drawable.ic_movie, Ds.muted(), 40, 10, v -> toggleBgAudio());
        ytBar.addView(ytAudio);
        ytBar.addView(iconBtn(R.drawable.ic_download, Ds.primary(), 40, 10, v -> { if (cur != null) showVideoOffer(cur.url); }));
        // when the shields are off for the site you are on, this says so until you turn them back on
        shieldBar = Ds.text(this, "الدروع متوقفة لهذا الموقع — اضغط لتشغيلها", 13, Ds.text(), true);
        shieldBar.setGravity(Gravity.CENTER_VERTICAL);
        shieldBar.setPadding(dp(16), dp(10), dp(16), dp(10));
        GradientDrawable sbd = new GradientDrawable(); sbd.setColor(Ds.surface()); sbd.setStroke(dp(1), Ds.primary());
        shieldBar.setBackground(sbd);
        shieldBar.setVisibility(View.GONE);
        shieldBar.setOnClickListener(v -> { if (cur != null && shieldsOff.contains(hostOf(cur.url))) toggleShields(); });
        root.addView(shieldBar, new LinearLayout.LayoutParams(-1, -2));
        trBar = Ds.text(this, "الصفحة مترجمة • اضغط لعرض الأصل", 13, Ds.text(), true);
        trBar.setGravity(Gravity.CENTER_VERTICAL);
        trBar.setPadding(dp(16), dp(10), dp(16), dp(10));
        GradientDrawable tbd = new GradientDrawable(); tbd.setColor(Ds.surface()); tbd.setStroke(dp(1), Ds.primary());
        trBar.setBackground(tbd);
        trBar.setVisibility(View.GONE);
        trBar.setOnClickListener(v -> showOriginal());
        root.addView(trBar, new LinearLayout.LayoutParams(-1, -2));
        // --- content ---
        content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
        // the video strip floats over the page: on a video it is a control, not a row of the app's
        // layout, and a row of chrome inside YouTube is exactly what he asked to get rid of
        mountYtChrome();
        // --- YouTube's own bottom bar: ours, because the web drops its bar on a video page ---
        ytNavLine = new View(this);
        ytNavLine.setBackgroundColor(YtSkin.line());
        ytNavLine.setVisibility(View.GONE);
        ytNav = new LinearLayout(this);
        ytNav.setGravity(Gravity.CENTER_VERTICAL);
        ytNav.setBackgroundColor(YtSkin.bg());
        ytNav.setVisibility(View.GONE);
        for (int i = 0; i < YT_NAV.length; i++) {
            final int idx = i;
            View item = navItem(YT_NAV_ICONS[i], YT_NAV[i][0], v -> onYtNav(idx));
            ytNav.addView(item, new LinearLayout.LayoutParams(0, dp(YtSkin.BAR_DP), 1));
            ytNavItems.add(item);
        }
        // --- find bar ---
        findBar = new LinearLayout(this);
        findBar.setGravity(Gravity.CENTER_VERTICAL);
        findBar.setBackgroundColor(Ds.surface());
        findBar.setVisibility(View.GONE);
        findBox = new EditText(this);
        findBox.setSingleLine(true); findBox.setHint("بحث في الصفحة"); findBox.setTypeface(Ds.reg);
        findBox.setTextColor(Ds.text()); findBox.setHintTextColor(Ds.muted()); findBox.setBackground(null);
        findBox.setPadding(dp(16), dp(10), dp(8), dp(10));
        findBox.setOnEditorActionListener((v, a, e) -> { if (cur != null) cur.wv.findNext(true); return true; });
        findBox.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) { if (cur != null) cur.wv.findAllAsync(s.toString()); }
            public void afterTextChanged(android.text.Editable s) {}
        });
        findBar.addView(findBox, new LinearLayout.LayoutParams(0, -2, 1));
        findCount = Ds.text(this, "", 12, Ds.muted(), false);
        findCount.setPadding(0, 0, dp(8), 0);
        findBar.addView(findCount);
        ImageView up = iconBtn(R.drawable.ic_back, Ds.text(), 44, 12, v -> { if (cur != null) cur.wv.findNext(false); }); up.setRotation(90);
        ImageView dn = iconBtn(R.drawable.ic_back, Ds.text(), 44, 12, v -> { if (cur != null) cur.wv.findNext(true); }); dn.setRotation(-90);
        findBar.addView(up); findBar.addView(dn);
        findBar.addView(iconBtn(R.drawable.ic_close, Ds.text(), 44, 12, v -> closeFind()));
        root.addView(findBar, new LinearLayout.LayoutParams(-1, -2));
        dlFab = new ImageView(this);
        dlFab.setImageDrawable(Ds.icon(this, R.drawable.ic_download, 0xFFFFFFFF)); dlFab.setPadding(dp(14), dp(14), dp(14), dp(14));
        dlFab.setBackground(Ds.round(Ds.primary(), 28, this)); dlFab.setElevation(dp(8)); dlFab.setVisibility(View.GONE);
        dlFab.setContentDescription("تحميل الفيديو");
        dlFab.setOnClickListener(v -> { if (cur != null) menuAction(5); });
        FrameLayout.LayoutParams fl = new FrameLayout.LayoutParams(dp(56), dp(56), Gravity.BOTTOM | Gravity.END); fl.setMargins(dp(16), dp(16), dp(16), dp(24));
        content.addView(dlFab, fl);
        setContentView(root);
        applySystemBars();
        applyYtMode();
    }
    ImageView dlFab;
    LinearLayout sugBox;
    final java.util.Map<String, Bitmap> sugIcons = new java.util.HashMap<>();
    static final String STORE_HOME = "https://apk3rade.mangoad.online/";
    void hideSuggestions() { if (sugBox != null) sugBox.setVisibility(View.GONE); }
    void showStoreSuggestions(String q) {
        if (sugBox == null) {
            sugBox = new LinearLayout(this); sugBox.setOrientation(LinearLayout.VERTICAL); sugBox.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            { GradientDrawable sg = Ds.round(Ds.surface(), 26, this); sg.setStroke(dp(1), Ds.night() ? 0x2EFFFFFF : (Ds.pal > 0 ? 0x1F000000 : 0xFFEBD3BA)); sugBox.setBackground(sg); } sugBox.setElevation(dp(8));
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -2, Gravity.TOP); lp.setMargins(dp(10), dp(4), dp(10), 0);
            content.addView(sugBox, lp);
        }
        sugBox.removeAllViews();
        String t = q.trim();
        boolean store = t.regionMatches(true, 0, "apk ", 0, 4);
        if (store) t = t.substring(4).trim();
        StoreIndex ix = StoreIndex.current;
        if (!this.store.flag("store_suggest", true) || (cur != null && cur.incognito) || t.length() < 2 || ix == null || t.contains(".") && !store) { hideSuggestions(); return; }
        java.util.List<StoreIndex.Item> res = ix.search(t, 3);
        if (res.isEmpty() && !store) { hideSuggestions(); return; }
        int idx = 0;
        for (final StoreIndex.Item it : res) {
            LinearLayout row = new LinearLayout(this); row.setGravity(Gravity.CENTER_VERTICAL); row.setPadding(dp(18), dp(14), dp(18), dp(14));
            final ImageView iv = new ImageView(this); Ds.setLogo(iv); iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setBackground(Ds.round(Ds.field(), 10, this)); iv.setClipToOutline(true); iv.setOutlineProvider(roundOutline(10));
            row.addView(iv, new LinearLayout.LayoutParams(dp(40), dp(40)));
            loadSugIcon(it.icon, iv);
            LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL); col.setPadding(dp(14), 0, 0, 0);
            col.addView(Ds.text(this, it.name.isEmpty() ? it.nameEn : it.name, 15, Ds.text(), true));
            String line = !it.summary.isEmpty() ? it.summary : (it.isExt() ? "إضافة" : "تطبيق") + (it.version.isEmpty() ? "" : " • " + it.version);
            if (it.isExt()) {
                TextView chip = Ds.text(this, it.cgx.isEmpty() ? "إضافة" : "تثبيت", 11, 0xFFFFFFFF, true);
                chip.setPadding(dp(8), dp(2), dp(8), dp(2)); chip.setBackground(Ds.round(Ds.primary(), 9, this));
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-2, -2); clp.setMarginStart(dp(8));
                row.addView(chip, clp);
            }
            TextView sm = Ds.text(this, line, 13, Ds.muted(), false); sm.setMaxLines(1); sm.setEllipsize(TextUtils.TruncateAt.END); sm.setPadding(0, dp(3), 0, 0); col.addView(sm);
            row.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
            row.setOnClickListener(v -> { hideSuggestions(); urlBox.clearFocus(); if (it.isExt() && !it.cgx.isEmpty()) installStoreExt(it); else newTab(it.url, false); });
            sugBox.addView(row); animIn(row, 35 * idx++);
            View dv = new View(this); dv.setBackgroundColor(Ds.divider()); LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-1, 1); dl.setMargins(dp(18), 0, dp(18), 0); sugBox.addView(dv, dl);
        }
        final String qq = t;
        if (res.isEmpty()) {
            TextView em = Ds.text(this, "لا توجد نتائج في المتجر", 14, Ds.muted(), false);
            em.setPadding(dp(18), dp(18), dp(18), dp(6)); sugBox.addView(em);
        }
        TextView st = Ds.text(this, "ابحث في المتجر عن «" + qq + "»", 14, Ds.primary(), false);
        st.setPadding(dp(18), dp(16), dp(18), dp(16));
        st.setOnClickListener(v -> { hideSuggestions(); urlBox.clearFocus(); newTab(STORE_HOME + "index.php?q=" + android.net.Uri.encode(qq), false); });
        sugBox.addView(st);
        sugBox.setVisibility(View.VISIBLE);
    }
    android.view.ViewOutlineProvider roundOutline(final int rdp) {
        return new android.view.ViewOutlineProvider() { @Override public void getOutline(View v, android.graphics.Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dp(rdp)); } };
    }
    View chip(String t, boolean accent) {
        TextView c = Ds.text(this, t, 11, accent ? 0xFFFFFFFF : Ds.muted(), accent);
        c.setPadding(dp(8), dp(3), dp(8), dp(3));
        c.setBackground(accent ? Ds.round(Ds.primary(), 10, this) : Ds.round(Ds.night() ? 0x22FFFFFF : 0xFFF6E7D6, 10, this));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2); lp.setMarginEnd(dp(6)); c.setLayoutParams(lp);
        return c;
    }
    /** Store icon placeholder: the wolf on a pale tile, swapped for the real icon when it loads. */
    void placeholder(ImageView iv, int radius) {
        iv.setBackground(Ds.round(Ds.night() ? 0x1FFFFFFF : 0xFFE7EDF5, radius, this));
        iv.setImageResource(R.drawable.ic_wolf);
        iv.setColorFilter(Ds.primary(), android.graphics.PorterDuff.Mode.SRC_IN);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int p = Math.max(dp(5), dp(radius) - dp(2));
        iv.setPadding(p, p, p, p);
        iv.setClipToOutline(true); iv.setOutlineProvider(roundOutline(radius));
    }

    void loadSugIcon(final String u, final ImageView iv) {
        if (u == null || !u.startsWith("https://")) return;
        Bitmap b = sugIcons.get(u);
        if (b != null) { iv.clearColorFilter(); iv.setPadding(0, 0, 0, 0); iv.setBackground(null); iv.setScaleType(ImageView.ScaleType.CENTER_CROP); iv.setImageBitmap(b); return; }
        new Thread(() -> { try { java.net.HttpURLConnection h = (java.net.HttpURLConnection) new java.net.URL(u).openConnection(); h.setConnectTimeout(5000); h.setReadTimeout(5000); h.setRequestProperty("User-Agent", "Comango/0.4 okhttp/4.12.0 (Android)");
            Bitmap bm = android.graphics.BitmapFactory.decodeStream(h.getInputStream()); if (bm != null) { sugIcons.put(u, bm); runOnUiThread(() -> { iv.clearColorFilter(); iv.setPadding(0, 0, 0, 0); iv.setBackground(null); iv.setScaleType(ImageView.ScaleType.CENTER_CROP); iv.setImageBitmap(bm); }); } } catch (Exception ignored) {} }).start();
    }
    static boolean isVideoPage(String u) {
        if (u == null) return false;
        try { android.net.Uri x = android.net.Uri.parse(u); String h = x.getHost() == null ? "" : x.getHost().toLowerCase(java.util.Locale.ROOT), pa = x.getPath() == null ? "" : x.getPath();
            if (h.endsWith("youtube.com")) return pa.startsWith("/watch") || pa.startsWith("/shorts/");
            return h.equals("youtu.be") && pa.length() > 1; } catch (Exception e) { return false; }
    }
    void updateDlFab() { if (dlFab != null) dlFab.setVisibility(cur != null && overlay == null && isVideoPage(cur.url) ? View.VISIBLE : View.GONE); }

    /** The rate written the same way in the strip and in settings. */
    String speedLabel() {
        return "×" + (speed == Math.round(speed) ? String.valueOf((int) speed) : String.valueOf(speed));
    }

    /** The same switch that sits in settings, one tap away from the video. */
    /**
     * A short offer on a video page: the video, or just its sound. It shows once per video, fades on
     * its own after a couple of seconds, and its buttons open the downloader with the row already
     * chosen. A second is too short to read and reach for, so it stays for two and a half.
     */
    void maybeVideoToast(String url) {
        if (url == null || !isVideoPage(url)) return;
        if (url.equals(videoToastUrl)) return;
        if (cur != null && cur.incognito) return;
        showVideoOffer(url);
    }

    /** The offer, on request: the download button on the video strip asks which one he wants. */
    void showVideoOffer(String url) {
        if (url == null || !isVideoPage(url)) return;
        if (cur != null && cur.incognito) return;
        videoToastUrl = url;
        if (videoToast != null && videoToast.getParent() != null) ((ViewGroup) videoToast.getParent()).removeView(videoToast);
        LinearLayout pill = new LinearLayout(this);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        pill.setPadding(dp(14), dp(8), dp(8), dp(8));
        GradientDrawable bg = Ds.round(Ds.surface(), 22, this); bg.setStroke(dp(1), Ds.primary());
        pill.setBackground(bg);
        pill.setElevation(dp(6));
        TextView label = Ds.text(this, "تحميل الفيديو؟", 12, Ds.muted(), false);
        label.setPadding(0, 0, dp(10), 0);
        pill.addView(label);
        TextView vid = Ds.text(this, "فيديو", 13, Ds.primary(), true);
        vid.setPadding(dp(10), dp(6), dp(10), dp(6));
        vid.setOnClickListener(v -> openDownloader(url, "video"));
        pill.addView(vid);
        TextView aud = Ds.text(this, "صوت", 13, Ds.primary(), true);
        aud.setPadding(dp(10), dp(6), dp(10), dp(6));
        aud.setOnClickListener(v -> openDownloader(url, "audio"));
        pill.addView(aud);
        videoToast = pill;
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        lp.setMargins(dp(16), dp(16), dp(16), dp(96));
        content.addView(pill, lp);
        pill.setAlpha(0f);
        pill.animate().alpha(1f).setDuration(160).start();
        ui.postDelayed(() -> hideVideoToast(pill), 2500);
    }

    void hideVideoToast(View pill) {
        if (pill == null || pill.getParent() == null) return;
        pill.animate().alpha(0f).setDuration(220).withEndAction(() -> {
            if (pill.getParent() instanceof ViewGroup) ((ViewGroup) pill.getParent()).removeView(pill);
            if (videoToast == pill) videoToast = null;
        }).start();
    }

    void openDownloader(String url, String pick) {
        hideVideoToast(videoToast);
        try {
            startActivity(new Intent(this, DownloaderActivity.class)
                .putExtra(Intent.EXTRA_TEXT, url)
                .putExtra(DownloaderActivity.EXTRA_PICK, pick));
        } catch (Throwable t) { toast("تعذر فتح شاشة التحميل"); }
    }

    void toggleBgAudio() {
        bgAudio = !bgAudio;
        store.setFlag("bg_audio", bgAudio);
        ui.removeCallbacks(mediaPoll);
        if (bgAudio) ui.post(mediaPoll); else stopPlayback();
        updateYtBar();
        toast(bgAudio ? "الصوت هيكمّل لما تسيب التطبيق" : "الصوت هيقف لما تسيب التطبيق");
    }

    /**
     * The five destinations of the app's bottom bar, in the app's order, with the app's own labels.
     * The middle slot is the plus: the app opens its create sheet there, ours opens the downloader,
     * which is the thing this browser is for.
     */
    static final String[][] YT_NAV = {
        {"الرئيسية", "https://m.youtube.com/"},
        {"Shorts", "https://m.youtube.com/shorts/"},
        {"تحميل", ""},
        {"اشتراكات", "https://m.youtube.com/feed/subscriptions"},
        {"المكتبة", "https://m.youtube.com/feed/library"}
    };
    /** -1 for the left third of the video, 1 for the right third, 0 for the middle. */
    static int seekDirection(float x, int width) {
        if (width <= 0) return 0;
        if (x < width * 0.35f) return -1;
        if (x > width * 0.65f) return 1;
        return 0;
    }

    void doubleTapSeek(Tab t, float x, int width) {
        if (t == null || t.dead || !isVideoPage(t.url)) return;
        int dir = seekDirection(x, width);
        if (dir == 0) return;
        int secs = 10 * dir;
        try { t.wv.evaluateJavascript(ContentFilter.seekJs(secs), null); } catch (Throwable ignored) {}
        toast(dir < 0 ? "١٠ ثواني لورا" : "١٠ ثواني لقدام");
    }

    /** Where our top bar's search and account buttons go. */
    static final String YT_SEARCH = "https://m.youtube.com/results?search_query=";
    static final String YT_ACCOUNT = "https://m.youtube.com/feed/you";

    static final int[] YT_NAV_ICONS = {
        R.drawable.ic_home, R.drawable.ic_movie, R.drawable.ic_add, R.drawable.ic_bookmark, R.drawable.ic_tab
    };

    void toggleYtSearch() {
        if (ytSearchBox == null) return;
        boolean show = ytSearchBox.getVisibility() != View.VISIBLE;
        ytSearchBox.setVisibility(show ? View.VISIBLE : View.GONE);
        if (!show) return;
        ytSearchBox.requestFocus();
        android.view.inputmethod.InputMethodManager imm =
            (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.showSoftInput(ytSearchBox, 0);
    }

    void ytSearchGo() {
        if (cur == null || ytSearchBox == null) return;
        String q = ytSearchBox.getText().toString().trim();
        if (q.isEmpty()) return;
        cur.wv.loadUrl(YT_SEARCH + android.net.Uri.encode(q));
        ytSearchBox.setText("");
        ytSearchBox.setVisibility(View.GONE);
        android.view.inputmethod.InputMethodManager imm =
            (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(ytSearchBox.getWindowToken(), 0);
    }

    View navItem(int icon, String label, View.OnClickListener c) {
        LinearLayout it = new LinearLayout(this);
        it.setOrientation(LinearLayout.VERTICAL);
        it.setGravity(Gravity.CENTER);
        it.setPadding(0, dp(7), 0, dp(5));
        ImageView iv = new ImageView(this);
        iv.setImageDrawable(Ds.icon(this, icon, YtSkin.idle()));
        it.addView(iv, new LinearLayout.LayoutParams(dp(YtSkin.ICON_DP), dp(YtSkin.ICON_DP)));
        TextView tv = Ds.text(this, label, 10, YtSkin.idle(), false);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(0, dp(4), 0, 0);
        it.addView(tv);
        it.setOnClickListener(c);
        return it;
    }

    void onYtNav(int i) {
        if (cur == null) return;
        String url = YT_NAV[i][1];
        if (url.isEmpty()) { openDownloader(null, null); return; }
        if (cur.url != null && cur.url.equals(url)) { cur.wv.reload(); return; }
        cur.wv.loadUrl(url);
    }

    /** The app's bar belongs to YouTube only; on every other site this is still a browser. */
    void updateYtNav() {
        if (ytNav == null) return;
        String u = cur == null ? null : cur.url;
        boolean on = u != null && !isTranslated(u) && (u.contains("youtube.com") || u.contains("youtu.be"));
        // Shorts is the one screen the app gives the whole frame to the video: a bar over it would eat
        // into the picture, so on a Shorts page our bottom bar stands down and the page keeps no room for it.
        boolean shorts = on && isShorts(u);
        // the app version draws nothing of ours over YouTube: no top bar, no bottom bar, no strip. Its own
        // header and its own bottom nav are the whole screen, the way the app on the phone looks.
        boolean app = on && ytVersion == 1;
        ytOnPage = on;
        if (cur != null && !cur.dead) {
            // the app has no scrollbar and no stretch glow at the page edge; the web view's are a tell
            cur.wv.setOverScrollMode(app ? View.OVER_SCROLL_NEVER : View.OVER_SCROLL_IF_CONTENT_SCROLLS);
            cur.wv.setVerticalScrollBarEnabled(!app);
            cur.wv.setHorizontalScrollBarEnabled(!app);
        }
        if (app) progress.setVisibility(View.INVISIBLE);
        applySystemBars();
        ytNav.setVisibility(on && !shorts && !app ? View.VISIBLE : View.GONE);
        if (ytNavLine != null) ytNavLine.setVisibility(on && !shorts && !app ? View.VISIBLE : View.GONE);
        if (!on && ytBarsHidden) { ytBarsHidden = false; animateBar(ytTop, 0); animateBar(ytBar, 0); animateBar(ytNav, 0); if (ytNavLine != null) animateBar(ytNavLine, 0); }
        if (on) {
            if (!ytThemePolling) { ytThemePolling = true; ui.removeCallbacks(ytThemePoll); ui.postDelayed(ytThemePoll, 500); }
            if (cur != null && !cur.dead) cur.wv.setBackgroundColor(YtSkin.bg());
        } else {
            ytThemePolling = false;
            ui.removeCallbacks(ytThemePoll);
            ytPageDark = -1; YtSkin.pageDark = -1;
            if (cur != null && !cur.dead) applyWebTheme(cur.wv);
        }
        if (ytTop != null) ytTop.setVisibility(on && !app ? View.VISIBLE : View.GONE);
        if (ytBar != null && app) ytBar.setVisibility(View.GONE);
        if (ytHandle != null) {
            ytHandle.setVisibility(app ? View.VISIBLE : View.GONE);
            if (app) fadeHandle();
        }
        // in the browser version the browser bar is not on screen on YouTube either: no address pill, no
        // shield, no tabs. It comes back the moment the page is not YouTube, so leaving is never a trap.
        if (topBar != null && !inPip) topBar.setVisibility(app ? View.GONE : View.VISIBLE);
        if (!on && ytSearchBox != null && ytSearchBox.getVisibility() == View.VISIBLE) { ytSearchBox.setText(""); ytSearchBox.setVisibility(View.GONE); }
        if (!on || ytNavItems.size() < YT_NAV.length) return;
        // the Shorts switch takes the Shorts slot with it, so the bar does not offer a door to a room we emptied
        ytNavItems.get(1).setVisibility(store.flag("noreels", false) ? View.GONE : View.VISIBLE);
        for (int i = 0; i < YT_NAV.length; i++) {
            boolean here = isYtNavHere(u, i);
            android.view.ViewGroup it = (android.view.ViewGroup) ytNavItems.get(i);
            ((ImageView) it.getChildAt(0)).setImageDrawable(Ds.icon(this, YT_NAV_ICONS[i], here ? YtSkin.fg() : YtSkin.idle()));
            ((TextView) it.getChildAt(1)).setTextColor(here ? YtSkin.fg() : YtSkin.idle());
        }
    }

    /**
     * Asks the page which theme it is drawn in. YouTube's theme is the account's setting, not the
     * phone's, so a dark phone can be looking at a light YouTube page: the bars follow the page.
     */
    final Runnable ytThemePoll = new Runnable() {
        @Override public void run() {
            if (cur == null || cur.dead || !ytOnPage) { ytThemePolling = false; return; }
            try {
                cur.wv.evaluateJavascript(ContentFilter.YT_BG_JS, v -> {
                    if (v == null) return;
                    String r = v.replace("\"", "").trim();
                    if (r.isEmpty()) return;
                    int d = r.equals("1") ? 1 : 0;
                    if (d != ytPageDark) { ytPageDark = d; YtSkin.pageDark = d; skinYtBars(); if (cur != null && !cur.dead) cur.wv.setBackgroundColor(YtSkin.bg()); applySystemBars(); }
                });
            } catch (Throwable ignored) {}
            ui.postDelayed(this, 2000);
        }
    };

    /** Which tab a YouTube page belongs to, so the bar can light it up. */
    static boolean isYtNavHere(String u, int i) {
        if (u == null) return false;
        try {
            android.net.Uri x = android.net.Uri.parse(u);
            String h = x.getHost() == null ? "" : x.getHost().toLowerCase(java.util.Locale.ROOT);
            String pa = x.getPath() == null ? "" : x.getPath();
            boolean yt = h.endsWith("youtube.com") || h.equals("youtu.be");
            if (!yt) return false;
            switch (i) {
                case 0: return pa.equals("") || pa.equals("/");
                case 1: return pa.startsWith("/shorts");
                case 3: return pa.startsWith("/feed/subscriptions");
                case 4: return pa.startsWith("/feed/library") || pa.startsWith("/feed/you") || pa.startsWith("/playlist");
                default: return false;
            }
        } catch (Exception e) { return false; }
    }

    /** Shown on a video page and nowhere else: on a feed or an article it would just be clutter. */
    void updateYtBar() {
        if (ytBar == null) return;
        String u = cur == null ? null : cur.url;
        // off by default: nothing of ours sits on the YouTube page unless he opened the strip himself
        boolean on = ytStripOn && u != null && isVideoPage(u);
        ytBar.setVisibility(on ? View.VISIBLE : View.GONE);
        if (!on || ytSpeed == null || ytAudio == null) return;
        ytSpeed.setText(speedLabel());
        ytAudio.setImageDrawable(Ds.icon(this, R.drawable.ic_movie, bgAudio ? Ds.primary() : Ds.muted()));
        ytAudio.setContentDescription(bgAudio ? "الصوت في الخلفية شغال" : "تشغيل الصوت في الخلفية");
    }

    static boolean isShorts(String u) {
        return u != null && u.contains("/shorts/");
    }

    String ytVersionLabel() {
        return ytVersion == 1 ? "نسخة يوتيوب: تطبيق" : "نسخة يوتيوب: متصفح";
    }

    /** The switch between the two YouTube versions: the app window, or YouTube inside the browser. */
    void setYtVersion(int v) {
        ytVersion = v == 0 ? 0 : 1;
        store.sp.edit().putInt("yt_version", ytVersion).apply();
        // the page side changes with the version: with no bars over it, YouTube's own header and nav come back
        reinstallAll();
        updateYtNav();
        if (cur != null && !HOME.equals(cur.url)) cur.wv.reload();
        toast(ytVersion == 1 ? "نسخة التطبيق: يوتيوب على الشاشة كاملة، من غير شريط المتصفح" : "نسخة المتصفح: شريط المتصفح ظاهر فوق يوتيوب");
    }

    void focusSearch() {
        try {
            showAddressBar();
            urlBox.requestFocus();
            ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(urlBox, 0);
        } catch (Throwable ignored) {}
    }

    /** The menu entry: the strip is his to open, and it stays until he closes it. */
    void openStrip() {
        if (cur == null || cur.url == null || !isVideoPage(cur.url)) { toast("افتح فيديو الأول"); return; }
        ytStripOn = true;
        store.sp.edit().putBoolean("yt_strip", true).apply();
        updateYtBar();
        toast("شريط السرعة والتحميل ظهر فوق الفيديو");
    }

    void closeStrip() {
        ytStripOn = false;
        store.sp.edit().putBoolean("yt_strip", false).apply();
        updateYtBar();
        toast("الشريط اتقفل، تقدر تفتحه من القائمة");
    }

    void applySystemBars() {
        Window w = getWindow();
        // on YouTube the system bars are YouTube's surface too, so nothing frames the page in another colour
        boolean yt = ytOnPage || (ytTop != null && ytTop.getVisibility() == View.VISIBLE);
        w.setStatusBarColor(yt ? YtSkin.bg() : (Ds.heroBar() ? Ds.primary() : Ds.bg()));
        w.setNavigationBarColor(yt ? YtSkin.bg() : Ds.bg());
        int f = yt ? (YtSkin.dark() ? 0 : (View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | (Build.VERSION.SDK_INT >= 26 ? View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : 0))) : (Ds.night() || Ds.heroBar()) ? 0 : (View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | (Build.VERSION.SDK_INT >= 26 ? View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : 0));
        w.getDecorView().setSystemUiVisibility(f);
    }

    /** Rebuilds all chrome (used when the theme changes); keeps the tabs. */
    void rebuildUi() {
        for (Tab t : tabs) if (t.wv.getParent() != null) ((ViewGroup) t.wv.getParent()).removeView(t.wv);
        overlay = null; ntp = null;
        buildUi();
        Tab c = cur; cur = null;
        if (c != null) switchTo(c);
    }

    // ================= new-tab page =================
    int tileColor(String s) {
        int[] c = {0xFF34597F, 0xFF2E4E70, 0xFF3F668F, 0xFF2A4463, 0xFF4A6E96, 0xFF35597F};
        return c[Math.abs(s.hashCode()) % c.length];
    }

    // ---------- alternative home directions ----------
    List<String[]> homeItems() {
        List<String[]> items = new ArrayList<>();
        for (String[] b : store.list("bookmarks")) { if (items.size() >= 8) break; items.add(new String[]{b[0].isEmpty() ? b[1] : b[0], b[1], b[0].isEmpty() ? "•" : b[0].substring(0, 1).toUpperCase()}); }
        for (String[] s : SHORTCUTS) { if (items.size() >= 8) break; boolean dup = false; for (String[] i : items) if (i[1].equals(s[1])) dup = true; if (!dup) items.add(s); }
        return items;
    }
    View altTile(final String[] it, int size, int radius, int bg, int fgc, int labelColor, int strokeColor) {
        LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setGravity(Gravity.CENTER_HORIZONTAL); c.setPadding(dp(2), dp(8), dp(2), dp(8));
        final TextView tile = Ds.text(this, it[2], 22, fgc, true); tile.setGravity(Gravity.CENTER);
        GradientDrawable g = Ds.round(bg, radius, this); if (strokeColor != 0) g.setStroke(dp(1), strokeColor); tile.setBackground(g);
        final Bitmap fv = Fav.get(this, it[1]);
        if (fv != null) setTileIcon(tile, fv); else Fav.fetch(this, it[1], b -> runOnUiThread(() -> setTileIcon(tile, b)));
        c.addView(tile, new LinearLayout.LayoutParams(dp(size), dp(size)));
        TextView lb = Ds.text(this, it[0], 11, labelColor, false); lb.setGravity(Gravity.CENTER); lb.setMaxLines(1); lb.setEllipsize(TextUtils.TruncateAt.END); lb.setPadding(0, dp(6), 0, 0);
        c.addView(lb, new LinearLayout.LayoutParams(-1, -2));
        c.setOnClickListener(v -> go(it[1])); pressFx(c);
        return c;
    }
    View altGrid(int size, int radius, int bg, int fgc, int labelColor, int strokeColor) {
        LinearLayout g = new LinearLayout(this); g.setOrientation(LinearLayout.VERTICAL);
        LinearLayout row = null; int n = 0;
        for (String[] it : homeItems()) {
            if (n % 4 == 0) { row = new LinearLayout(this); g.addView(row, new LinearLayout.LayoutParams(-1, -2)); }
            row.addView(altTile(it, size, radius, bg, fgc, labelColor, strokeColor), new LinearLayout.LayoutParams(0, -2, 1)); n++;
        }
        return g;
    }
    View altStore(int titleColor, int nameColor, int subColor, int style) {
        StoreIndex six = StoreIndex.current;
        if (six == null || six.items.isEmpty() || !store.flag("store_suggest", true)) return null;
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        if (style == 2) {
            for (int i = 0; i < Math.min(3, six.items.size()); i++) {
                final StoreIndex.Item it = six.items.get(i);
                LinearLayout r = new LinearLayout(this); r.setGravity(Gravity.CENTER_VERTICAL); r.setPadding(dp(12), dp(10), dp(12), dp(10));
                ImageView iv = new ImageView(this); placeholder(iv, 12);
                r.addView(iv, new LinearLayout.LayoutParams(dp(44), dp(44))); loadSugIcon(it.icon, iv);
                LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL); col.setPadding(dp(12), 0, dp(8), 0);
                col.addView(Ds.text(this, it.name.isEmpty() ? it.nameEn : it.name, 14, nameColor, true));
                if (!it.summary.isEmpty()) { TextView sm = Ds.text(this, it.summary, 11, subColor, false); sm.setMaxLines(1); sm.setEllipsize(TextUtils.TruncateAt.END); col.addView(sm); }
                r.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
                TextView go = Ds.text(this, "عرض", 12, Ds.primary(), true); go.setPadding(dp(12), dp(6), dp(12), dp(6)); go.setBackground(Ds.round(0x22FFFFFF, 14, this)); r.addView(go);
                r.setOnClickListener(v -> newTab(it.url, false)); pressFx(r); box.addView(r);
            }
            return box;
        }
        LinearLayout rw = new LinearLayout(this);
        int shown = 0;
        for (final StoreIndex.Item it : six.items) {
            if (shown >= 4) break; shown++;
            LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setGravity(Gravity.CENTER_HORIZONTAL);
            ImageView iv = new ImageView(this); placeholder(iv, style == 3 ? 6 : 20);
            c.addView(iv, new LinearLayout.LayoutParams(dp(style == 3 ? 72 : 60), dp(style == 3 ? 72 : 60))); loadSugIcon(it.icon, iv);
            TextView nm = Ds.text(this, it.name.isEmpty() ? it.nameEn : it.name, 11, nameColor, false); nm.setGravity(Gravity.CENTER); nm.setMaxLines(2); nm.setEllipsize(TextUtils.TruncateAt.END); nm.setPadding(dp(2), dp(6), dp(2), 0);
            c.addView(nm, new LinearLayout.LayoutParams(-1, -2));
            c.setOnClickListener(v -> newTab(it.url, false)); pressFx(c);
            rw.addView(c, new LinearLayout.LayoutParams(0, -2, 1));
        }
        while (shown++ < 4) rw.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        box.addView(rw);
        return box;
    }
    View searchBar(int bg, int stroke, int radius, int hintColor, int height, int elev) {
        LinearLayout sp = new LinearLayout(this); sp.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable g = Ds.round(bg, radius, this); if (stroke != 0) g.setStroke(dp(stroke == 2 ? 2 : 1), stroke == 1 ? 0x44FFFFFF : stroke == 4 ? Ds.divider() : Ds.primary()); sp.setBackground(g);
        if (elev > 0) sp.setElevation(dp(elev));
        sp.setPadding(dp(20), 0, dp(20), 0); sp.setMinimumHeight(dp(height));
        ImageView si = new ImageView(this); si.setImageDrawable(Ds.icon(this, R.drawable.ic_search, hintColor));
        sp.addView(si, new LinearLayout.LayoutParams(dp(22), dp(22)));
        TextView h = Ds.text(this, "ابحث في الويب أو اكتب عنوان", 16, hintColor, false); h.setPadding(dp(12), 0, 0, 0); sp.addView(h, new LinearLayout.LayoutParams(0, -2, 1));
        sp.setOnClickListener(v -> { urlBox.requestFocus(); ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(urlBox, 0); });
        return sp;
    }
    TextView sectionTitle(String t, int size, int color) { TextView x = Ds.text(this, t, size, color, true); x.setPadding(0, dp(24), 0, dp(10)); return x; }

    View buildAlt(int style) {
        final int MANGO = Ds.ACC_DARK[Ds.accent];
        ScrollView sv = new ScrollView(this); sv.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL); col.setPadding(0, 0, 0, dp(32));
        sv.addView(col);
        if (style == 1) { // A: flat AMOLED
            final Bitmap wp = Ds.pal > 0 ? wallpaper() : null;
            if (wp != null) {
                android.graphics.drawable.BitmapDrawable bd = new android.graphics.drawable.BitmapDrawable(getResources(), wp); bd.setGravity(Gravity.FILL);
                sv.setBackground(new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{bd, new android.graphics.drawable.ColorDrawable(Ds.night() ? 0xB8000000 : 0x99000000)}));
            } else sv.setBackgroundColor(Ds.pal > 0 ? Ds.bg() : 0xFF000000);
            final int fg = wp != null ? 0xFFFFFFFF : (Ds.pal > 0 ? Ds.text() : 0xFFFFFFFF);
            final int mu2 = wp != null ? 0xD9FFFFFF : (Ds.pal > 0 ? Ds.muted() : 0xFFB8ADA6);
            LinearLayout top = new LinearLayout(this); top.setOrientation(LinearLayout.VERTICAL); top.setGravity(Gravity.CENTER_HORIZONTAL); top.setPadding(dp(24), dp(56), dp(24), 0);
            ImageView lg = new ImageView(this); Ds.setLogo(lg); top.addView(lg, new LinearLayout.LayoutParams(dp(72), dp(72)));
            TextView nm = Ds.text(this, "كومانجو", 24, fg, true); nm.setPadding(0, dp(10), 0, 0); top.addView(nm);
            col.addView(top);
            LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2); sl.setMargins(dp(24), dp(32), dp(24), 0);
            col.addView(searchBar(Ds.surface(), 4, 28, mu2, 56, 0), sl);
            LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-1, -2); gl.setMargins(dp(16), dp(36), dp(16), 0);
            col.addView(altGrid(56, 28, Ds.surface(), Ds.primary(), mu2, Ds.divider()), gl);
            View line = new View(this); line.setBackgroundColor(Ds.pal > 0 ? Ds.primary() : MANGO); LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(dp(36), dp(2)); ll.setMargins(dp(24), dp(32), 0, 0); col.addView(line, ll);
            TextView st = Ds.text(this, adblock ? "الدروع شغالة  •  " + String.format(java.util.Locale.US, "%,d", blockedCount) + " طلب محظور" : "الدروع متوقفة", 13, mu2, false); st.setPadding(dp(24), dp(12), dp(24), 0); col.addView(st);
            LinearLayout.LayoutParams ml1 = new LinearLayout.LayoutParams(-1, -2); ml1.setMargins(dp(16), dp(18), dp(16), 0);
            col.addView(monthlyPanel(fg, mu2, Ds.surface()), ml1);
            View sa = altStore(0, fg, mu2, 1);
            if (sa != null) { TextView h = Ds.text(this, "من المتجر", 15, fg, true); h.setPadding(dp(24), dp(32), dp(24), dp(10)); col.addView(h); LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-1, -2); al.setMargins(dp(16), 0, dp(16), 0); col.addView(sa, al); }
        } else if (style == 2) { // B: shield dashboard
            sv.setBackgroundColor(0xFF0D0D11);
            LinearLayout bar = new LinearLayout(this); bar.setGravity(Gravity.CENTER_VERTICAL); bar.setPadding(dp(20), dp(18), dp(20), 0);
            ImageView lg = new ImageView(this); Ds.setLogo(lg); bar.addView(lg, new LinearLayout.LayoutParams(dp(36), dp(36)));
            TextView nm = Ds.text(this, "كومانجو", 18, 0xFFFFFFFF, true); nm.setPadding(dp(10), 0, 0, 0); bar.addView(nm, new LinearLayout.LayoutParams(0, -2, 1));
            TextView chip = Ds.text(this, adblock ? "الحماية تعمل" : "الحماية متوقفة", 12, adblock ? Ds.primary() : Ds.primary(), true); chip.setPadding(dp(12), dp(6), dp(12), dp(6)); chip.setBackground(Ds.round(adblock ? 0x225BD98A : 0x228AA6C8, 14, this)); bar.addView(chip);
            col.addView(bar);
            LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2); sl.setMargins(dp(16), dp(18), dp(16), 0);
            col.addView(searchBar(0xFF1B1B22, 0, 16, 0xFF8E8A96, 52, 0), sl);
            LinearLayout dash = new LinearLayout(this); dash.setOrientation(LinearLayout.VERTICAL); dash.setPadding(dp(18), dp(16), dp(18), dp(16));
            GradientDrawable dg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF2A1810, 0xFF1B1B22}); dg.setCornerRadius(dp(20)); dg.setStroke(dp(1), 0x338AA6C8); dash.setBackground(dg);
            dash.addView(Ds.text(this, "تم حظر", 12, 0xFFB8ADA6, false));
            TextView big = Ds.text(this, String.valueOf(blockedCount), 40, MANGO, true); big.setPadding(0, dp(2), 0, dp(2)); dash.addView(big);
            dash.addView(Ds.text(this, "طلب إعلانات وتتبع منذ تشغيل التطبيق", 12, 0xFFB8ADA6, false));
            LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-1, -2); dl.setMargins(dp(16), dp(14), dp(16), 0); dash.setOnClickListener(v -> showSettings()); col.addView(dash, dl);
            LinearLayout.LayoutParams ml2 = new LinearLayout.LayoutParams(-1, -2); ml2.setMargins(dp(16), dp(14), dp(16), 0);
            col.addView(monthlyPanel(0xFFFFFFFF, 0xFFB8ADA6, 0xFF1B1B22), ml2);
            LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-1, -2); gl.setMargins(dp(12), dp(14), dp(12), 0);
            col.addView(altGrid(56, 16, 0xFF1B1B22, MANGO, 0xFFCFC9D6, 0), gl);
            View sa = altStore(0, 0xFFFFFFFF, 0xFF8E8A96, 2);
            if (sa != null) { TextView h = Ds.text(this, "تطبيقات من المتجر", 15, 0xFFFFFFFF, true); h.setPadding(dp(20), dp(22), dp(20), dp(6)); col.addView(h);
                LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL); card.setBackground(Ds.round(0xFF1B1B22, 18, this)); card.addView(sa);
                LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-1, -2); al.setMargins(dp(16), 0, dp(16), 0); col.addView(card, al); }
        } else { // C: editorial
            sv.setBackgroundColor(0xFF0A0A0A);
            FrameLayout head = new FrameLayout(this);
            LinearLayout orange = new LinearLayout(this); orange.setOrientation(LinearLayout.VERTICAL); orange.setPadding(dp(24), dp(40), dp(24), dp(56));
            orange.setBackgroundColor(Ds.primary());
            TextView kick = Ds.text(this, "متصفح بدون إعلانات", 13, 0xCCFFFFFF, true); orange.addView(kick);
            TextView big = Ds.text(this, "كومانجو", 58, 0xFFFFFFFF, true); big.setPadding(0, dp(4), 0, 0); orange.addView(big);
            TextView sub = Ds.text(this, "سريع. نظيف. بدون إعلانات.", 17, 0xFFFFE9D6, false); orange.addView(sub);
            head.addView(orange, new FrameLayout.LayoutParams(-1, -2));
            ImageView lg = new ImageView(this); Ds.setLogo(lg); lg.setRotation(-12);
            FrameLayout.LayoutParams ml = new FrameLayout.LayoutParams(dp(96), dp(96), Gravity.LEFT | Gravity.BOTTOM); ml.setMargins(dp(20), 0, 0, dp(34)); head.addView(lg, ml);
            col.addView(head, new LinearLayout.LayoutParams(-1, -2));
            LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2); sl.setMargins(dp(20), -dp(30), dp(20), 0);
            col.addView(searchBar(0xFFFFFFFF, 0, 10, 0xFF6A4B3C, 60, 10), sl);
            LinearLayout.LayoutParams t1 = new LinearLayout.LayoutParams(-2, -2); TextView n1 = sectionTitle("اختصاراتك", 24, 0xFFFFFFFF); n1.setPadding(dp(24), dp(30), dp(24), dp(8)); col.addView(n1);
            LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-1, -2); gl.setMargins(dp(16), 0, dp(16), 0);
            col.addView(altGrid(60, 10, 0xFF1A1A1A, 0xFFFFFFFF, 0xFFD9D2CC, 0), gl);
            View sa = altStore(0, 0xFFFFFFFF, 0xFFB8ADA6, 3);
            if (sa != null) { TextView n2 = sectionTitle("من المتجر", 24, 0xFFFFFFFF); n2.setPadding(dp(24), dp(30), dp(24), dp(10)); col.addView(n2);
                LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-1, -2); al.setMargins(dp(16), 0, dp(16), 0); col.addView(sa, al); }
            TextView st = Ds.text(this, adblock ? "الدروع شغالة. تم حظر " + blockedCount + " طلب." : "الدروع متوقفة", 14, Ds.primary(), true); st.setPadding(dp(24), dp(30), dp(24), 0); col.addView(st);
            LinearLayout.LayoutParams ml3 = new LinearLayout.LayoutParams(-1, -2); ml3.setMargins(dp(16), dp(18), dp(16), 0);
            col.addView(monthlyPanel(0xFFFFFFFF, 0xFFB8ADA6, 0xFF1A1A1A), ml3);
        }
        return sv;
    }

    View buildNtp(final boolean incognito) {
        if ((Ds.homeStyle > 0 || Ds.pal > 0) && !incognito) return buildAlt(Ds.pal > 0 ? 1 : Ds.homeStyle);
        int bg = incognito ? Ds.incognito() : Ds.bg();
        int fg = incognito ? 0xFFE6ECF4 : Ds.text();
        int mu = incognito ? 0xFF8A96A6 : Ds.muted();
        int field = incognito ? 0xFF1E2733 : Ds.field();
        ScrollView sv = new ScrollView(this);
        if (incognito) sv.setBackgroundColor(bg); else sv.setBackground(Ds.rootBg());
        sv.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        final boolean sun = Ds.heroBar() && !incognito;
        final boolean v2 = Ds.heroCard && (Ds.night() || Ds.variant == 2) && !incognito;
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(0, 0, 0, dp(28));
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(dp(20), dp(sun ? 10 : 28), dp(20), dp(sun ? 26 : 4));
        if (v2) {
            GradientDrawable hb = new GradientDrawable(GradientDrawable.Orientation.TL_BR, Ds.ACC[Ds.accent]);
            hb.setCornerRadius(dp(36)); hb.setStroke(dp(1), 0x55FFFFFF); hero.setBackground(hb); hero.setPadding(dp(22), dp(20), dp(22), dp(28)); hero.setElevation(dp(10));
        }
        if (sun) {
            GradientDrawable hb = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{Ds.ACC[Ds.accent][0], Ds.ACC[Ds.accent][1], Ds.ACC[Ds.accent][2]});
            float r = dp(40); hb.setCornerRadii(new float[]{0, 0, 0, 0, r, r, r, r});
            hero.setBackground(hb);
        }
        final Bitmap wp = incognito ? null : wallpaper();
        if (wp != null && (v2 || sun)) { GradientDrawable wg = new GradientDrawable(); wg.setColor(0x38000000); wg.setStroke(dp(1), 0x55FFFFFF); wg.setCornerRadius(dp(36)); hero.setBackground(wg); if (sun) hero.setPadding(dp(20), dp(18), dp(20), dp(26)); }
        FrameLayout logoBox = new FrameLayout(this);
        if (!incognito) {
            View glow = new View(this);
            final int gc0 = sun ? 0x66FFFFFF : 0x338AA6C8, gc1 = sun ? 0x00FFFFFF : 0x008AA6C8;
            android.graphics.drawable.ShapeDrawable gl = new android.graphics.drawable.ShapeDrawable(new android.graphics.drawable.shapes.OvalShape());
            gl.setShaderFactory(new android.graphics.drawable.ShapeDrawable.ShaderFactory() {
                @Override public android.graphics.Shader resize(int w, int h) {
                    return new android.graphics.RadialGradient(w / 2f, h / 2f, Math.max(1, Math.min(w, h) / 2f), new int[]{gc0, gc1}, null, android.graphics.Shader.TileMode.CLAMP);
                }
            });
            glow.setBackground(gl);
            logoBox.addView(glow, new FrameLayout.LayoutParams(dp(240), dp(240), Gravity.CENTER));
        }
        ImageView logo = new ImageView(this);
        logo.setImageResource(incognito ? R.drawable.ic_wolf_incognito : Ds.logo());
        logo.setColorFilter(incognito ? 0xFFE6ECF4 : Ds.primary(), android.graphics.PorterDuff.Mode.SRC_IN);
        logoBox.addView(logo, new FrameLayout.LayoutParams(dp(incognito ? 96 : 160), dp(incognito ? 96 : 160), Gravity.CENTER));
        hero.addView(logoBox, new LinearLayout.LayoutParams(dp(240), dp(incognito ? 110 : 190)));
        TextView name = Ds.text(this, incognito ? "تصفح خفي" : "كومانجو", 36, incognito || sun || v2 ? 0xFFFFFFFF : Ds.primary(), true);
        name.setPadding(0, dp(4), 0, dp(4)); name.setGravity(Gravity.CENTER);
        hero.addView(name);
        TextView sub = Ds.text(this, incognito ? "لا نحفظ السجل ولا الكاش في هذه التبويبات" : "سريع. نظيف. بدون إعلانات.", 15, sun || v2 ? 0xE6FFFFFF : mu, false);
        sub.setGravity(Gravity.CENTER); hero.addView(sub);
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(-1, -2); if (v2) hl.setMargins(dp(16), dp(14), dp(16), dp(4));
        col.addView(hero, hl);
        col.setClipChildren(false); hero.setClipChildren(false);
        LinearLayout body = new LinearLayout(this); body.setClipChildren(false);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(20), 0, dp(20), 0);
        col.addView(body, new LinearLayout.LayoutParams(-1, -2));
        // search pill
        LinearLayout sp = new LinearLayout(this);
        sp.setGravity(Gravity.CENTER_VERTICAL);
        sp.setBackground(incognito ? Ds.round(field, 28, this) : (sun ? Ds.round(0xFFFFFFFF, 30, this) : v2 ? Ds.round(0x33FFFFFF, 30, this) : Ds.glass(this, 30))); if (sun) sp.setElevation(dp(8));
        sp.setPadding(dp(18), dp(14), dp(18), dp(14));
        ImageView si = new ImageView(this); si.setImageDrawable(Ds.icon(this, R.drawable.ic_search, mu));
        sp.addView(si, new LinearLayout.LayoutParams(dp(22), dp(22)));
        TextView hint = Ds.text(this, "ابحث في الويب أو اكتب عنوان", 16, mu, false);
        hint.setPadding(dp(12), 0, 0, 0); hint.setSingleLine(true); hint.setEllipsize(TextUtils.TruncateAt.END);
        sp.addView(hint, new LinearLayout.LayoutParams(0, -2, 1));
        sp.setOnClickListener(v -> { urlBox.requestFocus(); ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(urlBox, 0); });
        LinearLayout.LayoutParams spl = new LinearLayout.LayoutParams(-1, -2); spl.topMargin = dp(sun ? 22 : 20); spl.bottomMargin = dp(sun ? 0 : 20);
        if (sun || v2) hero.addView(sp, spl); else body.addView(sp, spl); if (sun) body.setPadding(dp(20), dp(20), dp(20), 0);
        LinearLayout.LayoutParams mld = new LinearLayout.LayoutParams(-1, -2); mld.setMargins(dp(20), dp(16), dp(20), 0);
        body.addView(monthlyPanel(incognito ? 0xFFE6ECF4 : Ds.text(), incognito ? 0xFF8A96A6 : Ds.muted(), incognito ? 0xFF1E2733 : Ds.surface()), mld);
        // shortcuts
        List<String[]> items = new ArrayList<>();
        for (String[] b : store.list("bookmarks")) { if (items.size() >= 8) break; items.add(new String[]{b[0].isEmpty() ? b[1] : b[0], b[1], b[0].isEmpty() ? "•" : b[0].substring(0, 1).toUpperCase()}); }
        for (String[] s : SHORTCUTS) { if (items.size() >= 8) break; boolean dup = false; for (String[] i : items) if (i[1].equals(s[1])) dup = true; if (!dup) items.add(s); }
        GridLayout g = new GridLayout(this);
        g.setColumnCount(4);
        int cell = (getResources().getDisplayMetrics().widthPixels - dp(40)) / 4;
        for (final String[] it : items) {
            LinearLayout c = new LinearLayout(this);
            c.setOrientation(LinearLayout.VERTICAL); c.setGravity(Gravity.CENTER_HORIZONTAL);
            c.setPadding(dp(2), dp(8), dp(2), dp(8));
            final TextView tile = Ds.text(this, it[2], 24, 0xFFFFFFFF, true);
            tile.setGravity(Gravity.CENTER);
            final android.graphics.Bitmap fv = Fav.get(this, it[1]);
            if (fv != null) setTileIcon(tile, fv); else if (!incognito) Fav.fetch(this, it[1], b -> runOnUiThread(() -> setTileIcon(tile, b)));
            tile.setElevation(Ds.night() ? dp(4) : dp(2)); tile.setBackground(Ds.round(tileColor(it[1]), Ds.tileCircle ? 30 : 16, this));
            c.addView(tile, new LinearLayout.LayoutParams(dp(60), dp(60)));
            TextView lb = Ds.text(this, it[0], 11, fg, false);
            lb.setGravity(Gravity.CENTER); lb.setSingleLine(true); lb.setEllipsize(TextUtils.TruncateAt.END);
            lb.setPadding(0, dp(6), 0, 0);
            c.addView(lb, new LinearLayout.LayoutParams(-1, -2));
            c.setOnClickListener(v -> go(it[1])); pressFx(c);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams(); lp.width = cell;
            g.addView(c, lp);
        }
        g.setPadding(dp(4), dp(8), dp(4), dp(8)); LinearLayout gc = new LinearLayout(this); gc.setBackground(incognito ? null : Ds.glass(this, 26)); gc.addView(g); body.addView(gc, new LinearLayout.LayoutParams(-1, -2));
        // shields card
        if (!incognito) {
            LinearLayout card = new LinearLayout(this);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setBackground(Ds.glass(this, 24));
            card.setPadding(dp(16), dp(14), dp(16), dp(14));
            ImageView sh = new ImageView(this); sh.setImageDrawable(Ds.icon(this, R.drawable.ic_shield, adblock ? Ds.primary() : Ds.muted()));
            card.addView(sh, new LinearLayout.LayoutParams(dp(30), dp(30)));
            LinearLayout tx = new LinearLayout(this); tx.setOrientation(LinearLayout.VERTICAL); tx.setPadding(dp(12), 0, 0, 0);
            tx.addView(Ds.text(this, adblock ? "الدروع شغالة" : "الدروع متوقفة", 15, fg, true));
            tx.addView(Ds.text(this, "تم حظر " + blockedCount + " طلب إعلانات وتتبع", 12, mu, false));
            card.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
            card.setOnClickListener(v -> showShields());
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, -2); cl.topMargin = dp(20);
            body.addView(card, cl);
            StoreIndex six = StoreIndex.current;
            if (!incognito && six != null && !six.items.isEmpty() && store.flag("store_suggest", true)) {
                LinearLayout sc = new LinearLayout(this); sc.setOrientation(LinearLayout.VERTICAL);
                sc.setBackground(Ds.glass(this, 28)); sc.setPadding(dp(14), dp(14), dp(14), dp(10));
                LinearLayout hd = new LinearLayout(this); hd.setGravity(Gravity.CENTER_VERTICAL);
                TextView ht = Ds.text(this, "من المتجر", 15, fg, true); hd.addView(ht, new LinearLayout.LayoutParams(0, -2, 1));
                TextView all = Ds.text(this, "المتجر", 13, Ds.primary(), false); all.setOnClickListener(v -> newTab(STORE_HOME, false)); all.setPadding(dp(8), dp(6), dp(8), dp(6));
                hd.addView(all); sc.addView(hd);
                LinearLayout rw = new LinearLayout(this); rw.setPadding(0, dp(10), 0, 0);
                int shown = 0;
                for (final StoreIndex.Item it : six.items) {
                    if (shown >= 4) break; shown++;
                    LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setGravity(Gravity.CENTER_HORIZONTAL); c.setPadding(dp(2), dp(4), dp(2), dp(4));
                    ImageView iv = new ImageView(this); Ds.setLogo(iv); iv.setBackground(Ds.round(Ds.field(), 18, this)); iv.setClipToOutline(true); iv.setOutlineProvider(roundOutline(18)); iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    c.addView(iv, new LinearLayout.LayoutParams(dp(56), dp(56)));
                    loadSugIcon(it.icon, iv);
                    TextView nm = Ds.text(this, it.name.isEmpty() ? it.nameEn : it.name, 11, fg, false); nm.setGravity(Gravity.CENTER); nm.setMaxLines(2); nm.setEllipsize(TextUtils.TruncateAt.END); nm.setPadding(0, dp(6), 0, 0);
                    c.addView(nm, new LinearLayout.LayoutParams(-1, -2));
                    c.setOnClickListener(v -> { if (it.isExt() && !it.cgx.isEmpty()) installStoreExt(it); else newTab(it.url, false); });
                    rw.addView(c, new LinearLayout.LayoutParams(0, -2, 1));
                }
                while (shown++ < 4) rw.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
                sc.addView(rw);
                LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2); sl.topMargin = dp(14);
                body.addView(sc, sl);
            }
        }
        sv.addView(col);
        if (!incognito) { animIn(hero, 0); animIn(body, 90); }
        if (wp != null) {
            sv.setBackground(null);
            FrameLayout fl = new FrameLayout(this);
            ImageView iv = new ImageView(this); iv.setScaleType(ImageView.ScaleType.CENTER_CROP); iv.setImageBitmap(wp);
            fl.addView(iv, new FrameLayout.LayoutParams(-1, -1));
            View dim = new View(this); dim.setBackground(Ds.grad(Ds.night() ? new int[]{0x99000000, 0x44000000, 0xAA000000} : new int[]{0x33000000, 0x11000000, 0x44000000}, GradientDrawable.Orientation.TOP_BOTTOM, 0));
            fl.addView(dim, new FrameLayout.LayoutParams(-1, -1));
            fl.addView(sv, new FrameLayout.LayoutParams(-1, -1));
            return fl;
        }
        return sv;
    }

    void setTileIcon(TextView tile, android.graphics.Bitmap b) {
        if (b == null || tile.getWindowToken() == null && tile.getParent() == null) return;
        tile.setText("");
        android.graphics.drawable.BitmapDrawable bd = new android.graphics.drawable.BitmapDrawable(getResources(), b);
        android.graphics.drawable.GradientDrawable base = Ds.round(0xFFFFFFFF, 20, this);
        android.graphics.drawable.LayerDrawable ld = new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{base, bd});
        ld.setLayerInset(1, dp(12), dp(12), dp(12), dp(12));
        tile.setBackground(ld);
    }

    /** subtle motion: fade+rise on appear, press feedback */
    void animIn(View v, int delayMs) {
        if (Ds.noAnim) return;
        v.setAlpha(0f); v.setTranslationY(dp(14));
        v.animate().alpha(1f).translationY(0).setStartDelay(delayMs).setDuration(280).start();
    }

    void pressFx(View v) {
        v.setOnTouchListener((x, e) -> {
            int a = e.getActionMasked();
            if (a == android.view.MotionEvent.ACTION_DOWN) x.animate().scaleX(0.94f).scaleY(0.94f).setDuration(90).start();
            else if (a == android.view.MotionEvent.ACTION_UP || a == android.view.MotionEvent.ACTION_CANCEL) x.animate().scaleX(1f).scaleY(1f).setDuration(140).start();
            return false;
        });
    }

    void showHome(Tab t) {
        t.url = HOME; t.title = t.incognito ? "تصفح خفي" : "الصفحة الرئيسية"; t.fromHome = false;
        t.wv.stopLoading();
        if (t == cur) { refreshNtp(); showUrl(t); }
    }

    void refreshNtp() {
        if (ntp != null && ntp.getParent() != null) ((ViewGroup) ntp.getParent()).removeView(ntp);
        if (cur != null && HOME.equals(cur.url)) {
            ntp = buildNtp(cur.incognito);
            content.addView(ntp, new FrameLayout.LayoutParams(-1, -1));
            cur.wv.setVisibility(View.INVISIBLE);
        } else { ntp = null; if (cur != null) cur.wv.setVisibility(View.VISIBLE); }
        mountYtChrome();
        if (overlay != null) { overlay.bringToFront(); }
    }

    // ================= shields =================
    static String hostOf(String u) {
        String h = UrlUtil.host(u == null ? "" : u);
        return h == null ? "" : (h.startsWith("www.") ? h.substring(4) : h);
    }

    void installScript(Tab t) {
        try {
            if (t.scriptHandler != null) { t.scriptHandler.remove(); t.scriptHandler = null; }
            for (androidx.webkit.ScriptHandler h : t.extHandlers) h.remove();
            t.extHandlers.clear();
            t.docStart = WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT);
            if (!t.docStart) return;
            if (adblock) t.scriptHandler = WebViewCompat.addDocumentStartJavaScript(t.wv, ContentFilter.script(shieldsOff, noReels, ytVersion == 1), Collections.singleton("*"));
            for (String js : ext.scripts(t.incognito)) t.extHandlers.add(WebViewCompat.addDocumentStartJavaScript(t.wv, js, Collections.singleton("*")));
        } catch (Throwable ignored) { t.scriptHandler = null; }
    }

    /** Runs the scripts on page start/finish when document-start injection is unavailable or failed. */
    void injectFallback(Tab t, String u) {
        if (u == null || !u.startsWith("http")) return;
        if (adblock && t.scriptHandler == null && !shieldsOff.contains(pageHost(t))) {
            ContentFilter.injections++;
            t.wv.evaluateJavascript(ContentFilter.script(shieldsOff, noReels, ytVersion == 1), null);
        }
        if (!t.docStart) for (String js : ext.scripts(t.incognito)) t.wv.evaluateJavascript(js, null);
    }

    void reinstallAll() { for (Tab t : tabs) installScript(t); }

    void toggleShields() {
        String h = hostOf(cur.url);
        if (h.isEmpty()) return;
        if (!shieldsOff.remove(h)) shieldsOff.add(h);
        store.sp.edit().putStringSet("shieldsOff", new HashSet<>(shieldsOff)).apply();
        reinstallAll();
        cur.wv.reload();
        refreshShield();
        toast(shieldsOff.contains(h) ? "تم إيقاف الدروع لهذا الموقع" : "تم تشغيل الدروع لهذا الموقع");
    }

    /** Turns an Android intent:// URL into the plain web URL it wraps, so the page stays in the browser. */
    /**
     * Every scheme that would open the official YouTube app, or push the user to the Play Store to
     * install it. Nothing here is ever handed to another app: a link that carries a video is turned
     * into its web page, and the rest is dropped.
     */
    static boolean leavesForYoutube(String u) {
        if (u == null) return false;
        String s = u.toLowerCase(java.util.Locale.US);
        if (s.startsWith("youtube:") || s.startsWith("vnd.youtube:")) return true;
        if (s.startsWith("market://")) return s.contains("youtube");
        if (s.startsWith("intent:")) return s.contains("com.google.android.youtube") || s.contains("package=youtube")
            || s.contains("scheme=youtube") || s.contains("vnd.youtube");
        return false;
    }

    static String intentToWeb(String u) {
        if (u == null) return null;
        try {
            if (u.startsWith("youtube:") && !u.startsWith("youtube://watch") && !u.startsWith("youtube://www.") && !u.startsWith("youtube://m.")) {
                int q = u.indexOf("v=");
                if (q > 0) return "https://m.youtube.com/watch?v=" + u.substring(q + 2).split("[&#]")[0];
            }
            if (u.startsWith("youtube://")) {
                String rest = u.substring("youtube://".length());
                if (rest.startsWith("www.youtube.com/") || rest.startsWith("m.youtube.com/")) return "https://" + rest;
                if (rest.startsWith("watch")) return "https://m.youtube.com/" + rest;
            }
            if (u.startsWith("vnd.youtube:")) {
                int q = u.indexOf("v=");
                return q > 0 ? "https://m.youtube.com/watch?v=" + u.substring(q + 2).split("[&#]")[0] : null;
            }
            if (!u.startsWith("intent:")) return null;
            String rest = u.substring(7);
            String scheme = "https";
            int hs = rest.indexOf("#Intent;");
            String body = hs >= 0 ? rest.substring(0, hs) : rest;
            String frag = hs >= 0 ? rest.substring(hs) : "";
            int si = frag.indexOf("scheme=");
            if (si >= 0) { String v = frag.substring(si + 7); int sc = v.indexOf(';'); scheme = sc >= 0 ? v.substring(0, sc) : v; }
            int fi = frag.indexOf("S.browser_fallback_url=");
            if (fi >= 0) {
                String v = frag.substring(fi + 23); int sc = v.indexOf(';'); if (sc >= 0) v = v.substring(0, sc);
                v = android.net.Uri.decode(v);
                if (v.startsWith("http://") || v.startsWith("https://")) return v;
            }
            if (!body.startsWith("//")) return null;
            return scheme + ":" + body;
        } catch (Throwable t) { return null; }
    }

    static boolean httpsUpgradable(String host) {
        return !(host == null || host.equals("localhost") || host.endsWith(".local") || host.matches("[0-9.]+") || host.indexOf('.') < 0);
    }

    // ================= tabs =================
    Tab newTab(String url, boolean incognito) {
        final Tab t = new Tab();
        t.incognito = incognito;
        if (HOME.equals(url) && !incognito && !store.sp.getString("home", "").isEmpty()) url = store.sp.getString("home", "");
        WebView w = new WebView(this);
        w.setOnScrollChangeListener((v, sx, sy, osx, osy) -> onPageScroll(sy, osy));
        t.wv = w;
        WebSettings s = w.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setSupportZoom(true); s.setBuiltInZoomControls(true); s.setDisplayZoomControls(false);
        s.setLoadWithOverviewMode(true); s.setUseWideViewPort(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setAllowFileAccess(false);
        s.setSaveFormData(!incognito);
        s.setCacheMode(incognito ? WebSettings.LOAD_NO_CACHE : WebSettings.LOAD_DEFAULT);
        applyWebSettings(t);
        w.setOnLongClickListener(v -> {
            WebView.HitTestResult hr = w.getHitTestResult();
            if (hr == null) return false;
            String extra = hr.getExtra();
            if (extra == null || extra.isEmpty()) return false;
            int ty = hr.getType();
            if (ty == WebView.HitTestResult.SRC_ANCHOR_TYPE || ty == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE) { linkMenu(extra); return true; }
            if (ty == WebView.HitTestResult.IMAGE_TYPE) { imageMenu(extra); return true; }
            return false; // plain text: let the page handle selection and the copy bar
        });
        // Double tap on a video seeks ten seconds, the way the app does; anywhere else the page gets the tap
        final long[] tapAt = {0};
        final float[] tapX = {0}, tapY = {0};
        w.setOnTouchListener((v, ev) -> {
            if (ev.getAction() != android.view.MotionEvent.ACTION_DOWN) return false;
            long now = android.os.SystemClock.uptimeMillis();
            if (now - tapAt[0] < 320 && Math.abs(ev.getX() - tapX[0]) < dp(90) && Math.abs(ev.getY() - tapY[0]) < dp(90)) {
                tapAt[0] = 0;
                doubleTapSeek(t, ev.getX(), v.getWidth());
                return true;
            }
            tapAt[0] = now; tapX[0] = ev.getX(); tapY[0] = ev.getY();
            return false;
        });
        w.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                if (adblock && r.getUrl() != null && !r.isForMainFrame() && !shieldsOff.contains(pageHost(t))
                    && ContentFilter.block(r.getUrl().toString(), r.getUrl().getHost(), pageHost(t))) {
                    noteBlocked(t);
                    return new WebResourceResponse("text/plain", "utf-8", new ByteArrayInputStream(new byte[0]));
                }
                return null;
            }
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                String u = r.getUrl().toString();
                if (u.startsWith("http://") && r.isForMainFrame() && !shieldsOff.contains(hostOf(u)) && httpsUpgradable(r.getUrl().getHost())) {
                    t.upgradedFrom = u;
                    v.loadUrl("https://" + u.substring(7));
                    return true;
                }
                if (u.startsWith("http://") || u.startsWith("https://") || u.startsWith("about:") || u.startsWith("data:")) return false;
                // Anything that would hand the video to the YouTube app, or to the Play Store to install it,
                // stays here: the same video is loaded as a page instead, and the nudge is dropped silently.
                String web = intentToWeb(u);
                if (web != null && (web.startsWith("http://") || web.startsWith("https://"))) { v.loadUrl(web); return true; }
                if (leavesForYoutube(u)) return true;
                try { startActivity(new Intent(Intent.ACTION_VIEW, r.getUrl())); } catch (Exception ignored) {}
                return true;
            }
            @Override public boolean onRenderProcessGone(WebView v, android.webkit.RenderProcessGoneDetail d) {
                // The page's renderer was killed (usually low memory). Returning true keeps the app alive;
                // without this Android takes the whole process down with it.
                handleRendererGone(t);
                return true;
            }
            @Override public void onReceivedError(WebView v, WebResourceRequest r, android.webkit.WebResourceError e) {
                if (r.isForMainFrame() && t.upgradedFrom != null && r.getUrl().toString().startsWith("https://")) {
                    String back = t.upgradedFrom; t.upgradedFrom = null; v.loadUrl(back);
                }
            }
            @Override public void onPageStarted(WebView v, String u, Bitmap f) {
                t.url = u; injectFallback(t, u); resetPageCount(t);
                if (t == cur) { setLoading(true); showUrl(t); updateDlFab(); }
            }
            @Override public void onPageFinished(WebView v, String u) {
                if (t == cur && u != null && !isTranslated(u) && autoTranslate.contains(pageHost(t)) && u.startsWith("http")) {
                    String tr = translateUrl(u, store.sp.getString("tlang", "ar"));
                    if (tr != null) { t.originalUrl = u; v.loadUrl(tr); return; }
                }
                t.url = u; t.title = v.getTitle() == null ? u : v.getTitle(); injectFallback(t, u);
                if (t == cur) applySpeed();
                if (t == cur && adblock && isTranslated(u)) checkTranslationLanded(t);
                if (t == cur) { setLoading(false); showUrl(t); updateDlFab(); if (u != null && u.contains("youtube.com")) maybeYtInstallPrompt(false); }
                if (!t.incognito && u != null && u.startsWith("http")) store.addFront("history", t.title, u, 500);
            }
        });
        w.setWebChromeClient(new WebChromeClient() {
            @Override public void onProgressChanged(WebView v, int p) { if (t == cur) { progress.setProgress(p); progress.setVisibility(p >= 100 || (ytOnPage && ytVersion == 1) ? View.INVISIBLE : View.VISIBLE); } }
            @Override public void onReceivedTitle(WebView v, String ti) { t.title = ti; }
            @Override public void onReceivedIcon(WebView v, android.graphics.Bitmap ic) { if (!t.incognito && ic != null && v.getUrl() != null) Fav.put(MainActivity.this, v.getUrl(), ic); }
            @Override public void onShowCustomView(View view, CustomViewCallback cb) { enterFullscreen(view, cb); }
            @Override public void onHideCustomView() { hideCustom(); }
            @Override public void onGeolocationPermissionsShowPrompt(final String origin, final android.webkit.GeolocationPermissions.Callback cb) {
                sitePerm(hostOf(origin), "loc", permLabel("loc"), !t.incognito,
                    () -> needAndroidPerm(new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION}, () -> cb.invoke(origin, true, false), () -> cb.invoke(origin, false, false)),
                    () -> cb.invoke(origin, false, false));
            }
            @Override public void onPermissionRequest(android.webkit.PermissionRequest r) { handlePermissionRequest(t, r); }
        });
        w.setFindListener((active, total, done) -> { if (done) runOnUiThread(() -> setFindCount(total, active - 1)); });
        w.setDownloadListener((u, ua, cd, mime, len) -> { String lp = u.toLowerCase(); int q = lp.indexOf('?'); if ((q < 0 ? lp : lp.substring(0, q)).endsWith(".cgx")) offerExtDownload(u); else download(u, ua, cd, mime); });
        applyWebTheme(w);
        tabs.add(t);
        installScript(t);
        switchTo(t);
        if (HOME.equals(url)) showHome(t); else load(t, url);
        return t;
    }

    void applyWebTheme(WebView w) {
        int pd = store.sp.getInt("pagedark", 0); boolean dk = pd == 1 || (pd == 0 && Ds.dark);
        if (Build.VERSION.SDK_INT >= 33) w.getSettings().setAlgorithmicDarkeningAllowed(dk);
        else if (Build.VERSION.SDK_INT >= 29) w.getSettings().setForceDark(dk ? WebSettings.FORCE_DARK_ON : WebSettings.FORCE_DARK_OFF);
        w.setBackgroundColor(dk ? 0xFF12100E : Color.WHITE);
    }

    void setLoading(boolean on) {
        loading = on;
        reloadBtn.setImageDrawable(Ds.icon(this, on ? R.drawable.ic_close : R.drawable.ic_refresh, Ds.muted()));
        if (on && !(ytOnPage && ytVersion == 1)) progress.setVisibility(View.VISIBLE);
    }

    /**
     * A video in full screen is watched sideways. The activity is not recreated on rotation (see
     * configChanges in the manifest), so the player keeps its position across the turn, and leaving
     * full screen hands the screen back to the sensor and to the user's own rotation lock.
     */
    void enterFullscreen(View view, WebChromeClient.CustomViewCallback cb) {
        if (customView != null) { cb.onCustomViewHidden(); return; }
        customView = view; customCb = cb;
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        try { setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE); } catch (Throwable ignored) {}
        root.setVisibility(View.GONE);
        addContentView(view, new FrameLayout.LayoutParams(-1, -1));
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    void hideCustom() {
        if (customView == null) return;
        ((ViewGroup) customView.getParent()).removeView(customView);
        customView = null;
        getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (customCb != null) customCb.onCustomViewHidden();
        try { setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED); } catch (Throwable ignored) {}
        root.setVisibility(View.VISIBLE);
        applySystemBars();
    }

    /**
     * The YouTube chrome sits over the page, not above it: that is what lets the bars slide away as
     * he scrolls, the way the app does, instead of leaving a gap where they were. The page keeps
     * room for them with its own padding, which scrolls up with the content.
     */
    void mountYtChrome() {
        if (content == null) return;
        if (ytTop != null && ytTop.getParent() != content) {
            if (ytTop.getParent() instanceof ViewGroup) ((ViewGroup) ytTop.getParent()).removeView(ytTop);
            content.addView(ytTop, new FrameLayout.LayoutParams(-1, dp(YtSkin.TOP_DP), Gravity.TOP));
        }
        if (ytBar != null && ytBar.getParent() != content) {
            if (ytBar.getParent() instanceof ViewGroup) ((ViewGroup) ytBar.getParent()).removeView(ytBar);
            FrameLayout.LayoutParams ylp = new FrameLayout.LayoutParams(-1, -2, Gravity.TOP);
            ylp.setMargins(dp(8), dp(YtSkin.TOP_DP) + dp(6), dp(8), 0);
            GradientDrawable ybg = new GradientDrawable();
            ybg.setColor(Ds.surface()); ybg.setCornerRadius(dp(18)); ybg.setStroke(dp(1), Ds.primary());
            ytBar.setBackground(ybg);
            ytBar.setElevation(dp(6));
            content.addView(ytBar, ylp);
        }
        if (ytNavLine != null && ytNavLine.getParent() != content) {
            if (ytNavLine.getParent() instanceof ViewGroup) ((ViewGroup) ytNavLine.getParent()).removeView(ytNavLine);
            FrameLayout.LayoutParams llp = new FrameLayout.LayoutParams(-1, dp(1), Gravity.BOTTOM);
            llp.bottomMargin = dp(YtSkin.BAR_DP);
            content.addView(ytNavLine, llp);
        }
        if (ytNav != null && ytNav.getParent() != content) {
            if (ytNav.getParent() instanceof ViewGroup) ((ViewGroup) ytNav.getParent()).removeView(ytNav);
            content.addView(ytNav, new FrameLayout.LayoutParams(-1, dp(YtSkin.BAR_DP), Gravity.BOTTOM));
        }
        // the page is added after the bars, so the bars have to be lifted back over it
        if (ytTop != null) ytTop.bringToFront();
        if (ytBar != null) ytBar.bringToFront();
        if (ytNavLine != null) ytNavLine.bringToFront();
        if (ytNav != null) ytNav.bringToFront();
        // The app version draws nothing over YouTube, so the way to our menu and the way out have to be a
        // thing that takes no room: a small dot on the left edge, where YouTube puts none of its own
        // controls, that dims itself and stands aside while the page is scrolling.
        if (ytHandle == null) {
            ytHandle = new ImageView(this);
            ytHandle.setImageDrawable(Ds.icon(this, R.drawable.ic_wolf, 0xFFB9C4D2));
            ytHandle.setPadding(dp(9), dp(9), dp(9), dp(9));
            ytHandle.setBackground(Ds.round(0x660B1017, 17, this));
            ytHandle.setContentDescription("قائمة كومانجو");
            ytHandle.setVisibility(View.GONE);
            ytHandle.setOnClickListener(v -> showMenu());
            ytHandle.setOnLongClickListener(v -> { if (cur != null) showHome(cur); return true; });
        }
        // switchTo() empties the page area, so the dot is put back every time rather than only created once
        if (ytHandle != null && ytHandle.getParent() != content) {
            if (ytHandle.getParent() instanceof ViewGroup) ((ViewGroup) ytHandle.getParent()).removeView(ytHandle);
            FrameLayout.LayoutParams hp = new FrameLayout.LayoutParams(dp(34), dp(34), Gravity.LEFT | Gravity.CENTER_VERTICAL);
            hp.leftMargin = dp(2);
            content.addView(ytHandle, hp);
        }
        if (ytHandle != null) ytHandle.bringToFront();
    }

    void fadeHandle() {
        if (ytHandle == null) return;
        ytHandle.setAlpha(0.7f);
        ui.removeCallbacks(handleFade);
        ui.postDelayed(handleFade, 2200);
    }

    final Runnable handleFade = () -> { if (ytHandle != null) ytHandle.animate().alpha(0.26f).setDuration(400).start(); };

    final Runnable handleBack = () -> { if (ytHandle != null && ytVersion == 1) updateYtNav(); };

    /** The dot stands aside the moment a scroll starts, so a finger dragging past it scrolls the page. */
    void hideHandleWhileScrolling() {
        if (ytHandle == null || ytHandle.getVisibility() != View.VISIBLE) return;
        ytHandle.setVisibility(View.INVISIBLE);
        ui.removeCallbacks(handleBack);
        ui.postDelayed(handleBack, 900);
    }

    /** The bars slide off as he scrolls down and come back on the way up, both together. */
    void onPageScroll(int y, int old) {
        hideHandleWhileScrolling();
        if (ytTop == null || ytTop.getVisibility() != View.VISIBLE || inPip) return;
        int dy = y - old;
        if (dy > 6 && y > dp(YtSkin.TOP_DP) && !ytBarsHidden) slideYtBars(true);
        else if (dy < -6 && ytBarsHidden) slideYtBars(false);
    }

    void slideYtBars(boolean hide) {
        if (ytBarsHidden == hide) return;
        ytBarsHidden = hide;
        animateBar(ytTop, hide ? -Math.max(ytTop.getHeight(), dp(YtSkin.TOP_DP)) : 0);
        if (ytBar != null && ytBar.getVisibility() == View.VISIBLE)
            animateBar(ytBar, hide ? -(dp(YtSkin.TOP_DP) + ytBar.getHeight() + dp(6)) : 0);
        animateBar(ytNav, hide ? Math.max(ytNav.getHeight(), dp(YtSkin.BAR_DP)) : 0);
        if (ytNavLine != null) animateBar(ytNavLine, hide ? dp(YtSkin.BAR_DP) + dp(1) : 0);
    }

    void animateBar(View v, float to) {
        if (v == null) return;
        if (Ds.noAnim) { v.setTranslationY(to); return; }
        v.animate().translationY(to).setDuration(180)
            .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
    }

    void switchTo(Tab t) {
        closeOverlay();
        if (cur != null && cur != t && !HOME.equals(cur.url)) cur.thumb = thumb(cur);
        cur = t;
        content.removeAllViews(); ntp = null;
        if (t.wv.getParent() != null) ((ViewGroup) t.wv.getParent()).removeView(t.wv);
        content.addView(t.wv, new FrameLayout.LayoutParams(-1, -1));
        mountYtChrome();
        refreshNtp();
        showUrl(t);
        if (t.incognito) topBar.setBackgroundColor(Ds.incognito()); else topBar.setBackground(Ds.barBg(this));
        pill.setBackground(Ds.round(t.incognito ? 0xFF1E2733 : Ds.field(), 24, this));
        updateCount();
    }

    /** Reopens a tab whose renderer died, in a new tab at the same address. */
    void handleRendererGone(final Tab dead) {
        final String url = dead.url;
        final boolean incog = dead.incognito;
        runOnUiThread(() -> {
            try { newTab(url == null ? HOME : url, incog); } catch (Throwable ignored) {}
            try {
                tabs.remove(dead);
                dead.dead = true;
                dead.wv.stopLoading();
                dead.wv.destroy();
            } catch (Throwable ignored) {}
            toast("الصفحة دي وقعت، فتحناها في تبويب جديد");
            updateCount();
        });
    }

    void closeTab(Tab t) {
        int i = tabs.indexOf(t);
        if (t == cur && !HOME.equals(t.url)) t.thumb = thumb(t);   // last chance: after destroy there is nothing to draw
        tabs.remove(t);
        t.dead = true;
        try { t.wv.stopLoading(); t.wv.destroy(); } catch (Throwable ignored) {}
        if (tabs.isEmpty()) { cur = null; newTab(HOME, false); return; }
        if (t == cur) switchTo(tabs.get(Math.max(0, i - 1)));
        updateCount();
    }

    void updateCount() { tabsCount.setText(String.valueOf(tabs.size())); }

    /** Remembers the open http(s) tabs so the next launch can reopen them. Incognito tabs are never saved. */
    void saveSession() {
        if (store == null) return;
        List<String[]> l = new ArrayList<>();
        if (store.flag("restore", true)) {
            for (Tab t : tabs) {
                if (t.incognito || t.url == null || !t.url.startsWith("http")) continue;
                l.add(new String[]{t.title == null ? t.url : t.title, t.url});
                if (l.size() == 8) break;
            }
        }
        store.save("session", l);
    }

    Bitmap thumb(Tab t) {
        if (t == null || t.dead) return t == null ? null : t.thumb;
        try {
            int w = t.wv.getWidth(), h = t.wv.getHeight();
            if (w <= 0 || h <= 0) return t.thumb;
            Bitmap b = Bitmap.createBitmap(w / 3, h / 3, Bitmap.Config.RGB_565);
            Canvas cv = new Canvas(b); cv.scale(1f / 3, 1f / 3);
            t.wv.draw(cv);
            return b;
        } catch (Throwable e) { return t.thumb; }
    }

    // ================= navigation =================
    void showUrl(Tab t) { updateDlFab(); updateYtBar(); updateYtNav();
        boolean home = HOME.equals(t.url) || t.url == null || t.url.startsWith("data:");
        // a translated page keeps showing its real address, not Google's proxy address
        String shown = (isTranslated(t.url) && t.originalUrl != null) ? t.originalUrl : t.url;
        if (!urlBox.hasFocus()) urlBox.setText(home ? "" : shown);
        boolean https = t.url != null && t.url.startsWith("https://");
        siteIcon.setImageDrawable(Ds.icon(this, https ? R.drawable.ic_lock : R.drawable.ic_search, https ? Ds.primary() : Ds.muted()));
        refreshShield();
        if (trBar != null) trBar.setVisibility(isTranslated(t.url) ? View.VISIBLE : View.GONE);
    }

    /** One blocked request, counted three ways: this page, this site this run, and the whole run. */
    void noteBlocked(Tab t) {
        if (t == null) return;
        t.blockedPage++;
        blockedCount++;
        monthCount++;
        String h = hostOf(t.url);
        if (!h.isEmpty()) siteBlocked.merge(h, 1, Integer::sum);
    }

    void resetPageCount(Tab t) { if (t != null) t.blockedPage = 0; }

    // ================= monthly tally =================
    /** How long one blocked request is assumed to have cost, in milliseconds. The label says estimate. */
    static final int MS_PER_BLOCKED = 50;

    static String monthKey() { return new java.text.SimpleDateFormat("yyyy-MM", java.util.Locale.US).format(new java.util.Date()); }

    void loadMonth() {
        monthCount = monthKey().equals(store.sp.getString("blk_m", "")) ? store.sp.getInt("blk_n", 0) : 0;
    }

    /** Writes the running tally down. Called when the app goes away, not on every request. */
    void flushMonth() {
        try { store.sp.edit().putString("blk_m", monthKey()).putInt("blk_n", monthCount).apply(); } catch (Throwable ignored) {}
        ShieldsWidgetProvider.refresh(this);
    }

    String monthLabel() {
        String[] names = {"يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"};
        try {
            java.util.Calendar c = java.util.Calendar.getInstance();
            return names[c.get(java.util.Calendar.MONTH)] + " " + c.get(java.util.Calendar.YEAR);
        } catch (Throwable t) { return monthKey(); }
    }

    /** Arabic counts its nouns by number: one minute, two minutes, three to ten minutes, then minutes again. */
    static String arCount(long n, String one, String two, String few, String many) {
        if (n == 1) return one;
        if (n == 2) return two;
        if (n >= 3 && n <= 10) return n + " " + few;
        return n + " " + many;
    }

    /** "ساعة و١٢ دقيقة", from an estimate in milliseconds. */
    static String savedTime(int blocked) {
        long min = (long) blocked * MS_PER_BLOCKED / 60000L;
        if (blocked == 0) return "ولا دقيقة";
        if (min < 1) return "أقل من دقيقة";
        long h = min / 60, m = min % 60;
        String mm = arCount(m, "دقيقة واحدة", "دقيقتين", "دقائق", "دقيقة");
        String hh = arCount(h, "ساعة واحدة", "ساعتين", "ساعات", "ساعة");
        if (h == 0) return mm;
        if (m == 0) return hh;
        return hh + " و" + mm;
    }

    /** The home panel: what was blocked this month, and the time it is estimated to have saved. */
    View monthlyPanel(int fg, int mu, int card) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(16), dp(18), dp(16));
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.setBackground(Ds.round(card, 18, this));
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        TextView t = Ds.text(this, "حجب الشهر ده", 13, mu, false);
        head.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        head.addView(Ds.text(this, monthLabel(), 12, mu, false));
        box.addView(head);
        TextView n = Ds.text(this, String.format(java.util.Locale.US, "%,d", monthCount), 30, Ds.primary(), true);
        n.setPadding(0, dp(4), 0, 0);
        box.addView(n);
        box.addView(Ds.text(this, monthCount == 0 ? "لسه مفيش حاجة محجوبة الشهر ده" : "إعلان ومتتبع محجوب على جهازك", 13, fg, false));
        TextView est = Ds.text(this, "وفّرتلك حوالي " + savedTime(monthCount) + " (تقدير)", 13, fg, true);
        est.setPadding(0, dp(10), 0, 0);
        box.addView(est);
        TextView note = Ds.text(this, "التقدير على أساس ٥٠ مللي ثانية لكل طلب محجوب. العدد نفسه بيتحسب على جهازك ومش بيتبعت لأي مكان.", 11, mu, false);
        note.setPadding(0, dp(4), 0, 0);
        box.addView(note);
        return box;
    }

    /** The toolbar shield carries the state: solid while the shields are on, muted while they are off. */
    void refreshShield() {
        if (shieldBtn == null) return;
        String h = cur == null ? "" : hostOf(cur.url);
        boolean off = adblock && !h.isEmpty() && shieldsOff.contains(h);
        shieldBtn.setImageDrawable(Ds.icon(this, R.drawable.ic_shield, adblock && !off ? Ds.primary() : Ds.muted()));
        if (shieldBar != null) shieldBar.setVisibility(off ? View.VISIBLE : View.GONE);
    }

    /**
     * The one place that says what the shields are doing on the site you are on: how much was blocked
     * on this page and for this site, the switch for this site, and a way back to the lists.
     */
    /**
     * Our tools in one place, each one real and each one switchable. No Chrome extension runs here,
     * and the screen says so rather than implying otherwise.
     */
    void showTools() {
        final String h = cur == null ? "" : pageHost(cur);
        final boolean off = !h.isEmpty() && shieldsOff.contains(h);
        final boolean auto = !h.isEmpty() && autoTranslate.contains(h);
        LinearLayout box = openOverlay("الأدوات");
        overlayRefresh = this::showTools;
        ScrollView sv = new ScrollView(this);
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL); col.setPadding(0, 0, 0, dp(24));
        sv.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout g = group(col);
        TextView note = Ds.text(this, "أدوات شغالة جوه كومانجو. إضافات متجر كروم مش بتشتغل هنا، لأنها محتاجة محرك كروم نفسه.", 12, Ds.muted(), false);
        note.setPadding(dp(18), dp(14), dp(18), dp(6));
        addTo(g, note);

        LinearLayout g2 = group(col);
        addTo(g2, switchRow(R.drawable.ic_shield, "حظر الإعلانات والتتبع",
            h.isEmpty() ? "افتح موقع الأول" : (off ? "متوقف هنا" : "شغال هنا • " + (cur == null ? 0 : cur.blockedPage) + " طلب على الصفحة دي"),
            !off && !h.isEmpty(), (b, on) -> { if (!h.isEmpty() && on == off) { toggleShields(); showTools(); } }));
        addTo(g2, switchRow(R.drawable.ic_translate, "ترجمة الموقع للعربية دايماً",
            h.isEmpty() ? "افتح موقع الأول" : (auto ? "بيفتح مترجم" : "زي ما هو"), auto && !h.isEmpty(),
            (b, on) -> { setAutoTranslate(h, on); showTools(); }));

        LinearLayout g3 = group(col);
        addTo(g3, row(R.drawable.ic_translate, "ترجمة الصفحة دي", isTranslated(cur == null ? null : cur.url) ? "مترجمة • اضغط لعرض الأصل" : "بترجمة جوجل نفسها اللي كروم بيستخدمها",
            v -> { if (cur != null && isTranslated(cur.url)) showOriginal(); else translatePage(); }));
        addTo(g3, row(R.drawable.ic_pdf, "حفظ الصفحة PDF", "عن طريق طباعة أندرويد", v -> savePdf()));
        addTo(g3, row(R.drawable.ic_movie, "تحميل فيديو", "من الصفحة اللي فاتحها", v -> menuAction(5)));
        addTo(g3, row(R.drawable.ic_more, "الإضافات المثبتة", ext.items.isEmpty() ? "ولا إضافة" : ext.items.size() + " إضافة", v -> showExtensions()));
        addTo(g3, row(R.drawable.ic_settings, "إعدادات الحماية", "القوائم والقواعد والمظهر", v -> showSettings()));

        sv.addView(col);
        box.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    void showShields() {
        final String h = cur == null ? "" : hostOf(cur.url);
        final boolean off = !h.isEmpty() && shieldsOff.contains(h);
        LinearLayout box = openOverlay("الدروع");
        overlayRefresh = this::showShields;
        ScrollView sv = new ScrollView(this);
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL); col.setPadding(0, 0, 0, dp(24));
        sv.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout g = group(col);

        if (!adblock) {
            LinearLayout warn = new LinearLayout(this); warn.setOrientation(LinearLayout.VERTICAL); warn.setPadding(dp(18), dp(14), dp(18), dp(14));
            GradientDrawable wd = new GradientDrawable(); wd.setColor(Ds.surface()); wd.setStroke(dp(1), Ds.primary()); warn.setBackground(wd);
            warn.addView(Ds.text(this, "الحماية متوقفة من الإعدادات", 15, Ds.text(), true));
            warn.addView(Ds.text(this, "مفيش أي طلب بيتحظر على كل المواقع. شغّلها من هنا.", 12, Ds.muted(), false));
            warn.setOnClickListener(v -> { adblock = true; store.setFlag("adblock", true); reinstallAll(); refreshShield(); showShields(); });
            addTo(g, warn);
        } else if (off) {
            LinearLayout warn = new LinearLayout(this); warn.setOrientation(LinearLayout.VERTICAL); warn.setPadding(dp(18), dp(14), dp(18), dp(14));
            GradientDrawable wd = new GradientDrawable(); wd.setColor(Ds.surface()); wd.setStroke(dp(2), Ds.primary()); warn.setBackground(wd);
            warn.addView(Ds.text(this, "الدروع متوقفة لهذا الموقع", 16, Ds.text(), true));
            warn.addView(Ds.text(this, "كل الإعلانات والمتتبعات بتتحمّل هنا. لو الصفحة بقت شغالة كده، سيبه مقفول.", 12, Ds.muted(), false));
            TextView back = Ds.text(this, "شغّل الدروع لهذا الموقع", 14, Ds.primary(), true); back.setPadding(0, dp(10), 0, 0);
            back.setOnClickListener(v -> { toggleShields(); showShields(); });
            warn.addView(back);
            addTo(g, warn);
        }

        LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL); card.setPadding(dp(18), dp(16), dp(18), dp(16));
        card.setBackground(Ds.round(Ds.surface(), 18, this));
        int session = h.isEmpty() ? 0 : (siteBlocked.containsKey(h) ? siteBlocked.get(h) : 0);
        if (!h.isEmpty()) card.addView(Ds.text(this, h, 12, Ds.muted(), false));
        card.addView(Ds.text(this, h.isEmpty() ? "مفيش صفحة مفتوحة" : "على هذه الصفحة", 12, Ds.muted(), false));
        TextView big = Ds.text(this, String.valueOf(cur == null ? 0 : cur.blockedPage), 40, Ds.primary(), true);
        big.setPadding(0, dp(2), 0, dp(2)); card.addView(big);
        card.addView(Ds.text(this, session + " طلب على هذا الموقع في هذه الجلسة", 12, Ds.muted(), false));
        addTo(g, card);

        LinearLayout g2 = group(col);
        addTo(g2, switchRow(R.drawable.ic_shield, "الدروع على هذا الموقع",
            h.isEmpty() ? "افتح موقع الأول" : (off ? "متوقفة هنا" : "شغالة هنا"), !off && !h.isEmpty(),
            (b, on) -> { if (!h.isEmpty() && on == off) { toggleShields(); showShields(); } }));
        addTo(g2, row(R.drawable.ic_translate, "الأدوات", "الحجب والترجمة وPDF وتحميل الفيديو في مكان واحد", v -> showTools()));
        addTo(g2, row(R.drawable.ic_tab, "افتح الموقع كتطبيق لوحده", "نافذة من غير شريط العناوين، بنفس الحجب", v -> openAsApp()));
        addTo(g2, row(R.drawable.ic_home, "أضف للشاشة الرئيسية", "تاب أو تطبيق، وانت تختار", v -> addToHome()));
        addTo(g2, row(R.drawable.ic_shield, "قوائم الحظر", Lists.summary(), v -> listsDialog()));
        addTo(g2, row(R.drawable.ic_lock, "مواقع مستثناة من الحظر", shieldsOff.isEmpty() ? "ولا موقع" : shieldsOff.size() + " موقع", v -> showAllowList()));
        addTo(g2, row(R.drawable.ic_more, "إعدادات الحماية", "القوائم والقواعد", v -> showSettings()));
        sv.addView(col);
        box.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    String normalize(String in) { return UrlUtil.normalize(in, ENGINES[engine][1], ENGINES[engine][2]); }

    void go(String in) {
        hideSuggestions();
        if (cur == null) return;
        String u = normalize(in);
        urlBox.clearFocus();
        ((InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(urlBox.getWindowToken(), 0);
        if (HOME.equals(u)) { showHome(cur); return; }
        cur.fromHome = HOME.equals(cur.url) || cur.fromHome;
        load(cur, u);
    }

    void load(Tab t, String url) {
        t.url = url;
        if (t == cur) refreshNtp();
        t.wv.setVisibility(View.VISIBLE);
        t.wv.loadUrl(url);
    }

    void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    // ================= overlays =================
    void reloadCurrent() { if (cur != null && !HOME.equals(cur.url) && cur.url != null && cur.url.startsWith("http")) cur.wv.reload(); }

    void closeOverlay() {
        overlayRefresh = null;
        if (overlay != null && overlay.getParent() != null) ((ViewGroup) overlay.getParent()).removeView(overlay);
        overlay = null; overlayBack = null;
    }

    LinearLayout openOverlay(String title) {
        closeOverlay();
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(Ds.rootBg());
        box.setClickable(true);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(8), dp(8), dp(20), dp(8));
        head.addView(iconBtn(R.drawable.ic_back, Ds.text(), 44, 10, v -> { if (overlayBack != null) overlayBack.run(); else closeOverlay(); }));
        TextView t = Ds.text(this, title, 20, Ds.text(), true);
        t.setPadding(dp(8), 0, 0, 0);
        head.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        box.addView(head, new LinearLayout.LayoutParams(-1, -2));
        content.addView(box, new FrameLayout.LayoutParams(-1, -1));
        overlay = box;
        return box;
    }

    View row(int icon, String title, String sub, View.OnClickListener c) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(20), dp(14), dp(20), dp(14));
        if (icon != 0) {
            ImageView iv = new ImageView(this); iv.setImageDrawable(Ds.icon(this, icon, Ds.muted()));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(24), dp(24)); lp.setMarginEnd(dp(16));
            r.addView(iv, lp);
        }
        LinearLayout tx = new LinearLayout(this); tx.setOrientation(LinearLayout.VERTICAL);
        tx.addView(Ds.text(this, title, 16, Ds.text(), false));
        if (sub != null && !sub.isEmpty()) { TextView s = Ds.text(this, sub, 13, Ds.muted(), false); s.setPadding(0, dp(3), 0, 0); tx.addView(s); }
        r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        if (c != null) r.setOnClickListener(c);
        pressFeedback(r);
        return r;
    }

    /** Rows dip slightly under the finger. Cheap, but it is the difference between a list and a wall. */
    static void pressFeedback(final View v) {
        v.setOnTouchListener((view, e) -> {
            int a = e.getActionMasked();
            if (a == android.view.MotionEvent.ACTION_DOWN) view.animate().scaleX(0.985f).scaleY(0.985f).setDuration(90).start();
            else if (a == android.view.MotionEvent.ACTION_UP || a == android.view.MotionEvent.ACTION_CANCEL) view.animate().scaleX(1f).scaleY(1f).setDuration(140).start();
            return false;
        });
    }

    /** A row whose subtitle is a URL: one line, LTR, tail-truncated so the domain stays readable. */
    LinearLayout urlRow(int icon, String title, String url, View.OnClickListener c) {
        LinearLayout r = (LinearLayout) row(icon, title, url, c);
        View last = r.getChildAt(r.getChildCount() - 1);
        if (last instanceof LinearLayout && ((LinearLayout) last).getChildCount() > 1) {
            View sub = ((LinearLayout) last).getChildAt(1);
            if (sub instanceof TextView) {
                TextView s = (TextView) sub;
                s.setSingleLine(true);
                s.setEllipsize(TextUtils.TruncateAt.END);
                s.setTextDirection(View.TEXT_DIRECTION_LTR);
                s.setGravity(Gravity.START);
            }
        }
        return r;
    }

    TextView sectionLabel(String s) {
        TextView v = Ds.text(this, s, 13, Ds.primary(), true);
        v.setPadding(dp(20), dp(18), dp(20), dp(4));
        return v;
    }

    View divider() { View v = new View(this); v.setBackgroundColor(Ds.divider()); v.setLayoutParams(new LinearLayout.LayoutParams(-1, 1)); return v; }

    View tabsView() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(Ds.rootBg());
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(8), dp(8), dp(20), dp(8));
        head.addView(iconBtn(R.drawable.ic_back, Ds.text(), 44, 10, v -> closeOverlay()));
        TextView title = Ds.text(this, "التبويبات (" + tabs.size() + ")", 20, Ds.text(), true);
        title.setPadding(dp(8), 0, 0, 0);
        head.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        head.addView(iconBtn(R.drawable.ic_incognito, Ds.text(), 44, 10, v -> newTab(HOME, true)));
        head.addView(iconBtn(R.drawable.ic_delete, Ds.muted(), 44, 10, v -> confirmCloseAll()));
        box.addView(head);
        ScrollView sv = new ScrollView(this);
        GridLayout g = new GridLayout(this);
        g.setColumnCount(2);
        g.setPadding(dp(10), dp(4), dp(10), dp(10));
        int cw = (getResources().getDisplayMetrics().widthPixels - dp(20)) / 2 - dp(8);
        for (final Tab t : new ArrayList<>(tabs)) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            GradientDrawable bgd = t.incognito ? Ds.round(Ds.incognito(), 22, this) : Ds.glass(this, 22); if (!t.incognito && !Ds.night()) { bgd.setColor(0xFFFFFFFF); bgd.setStroke(dp(1), Ds.pal > 0 ? 0x1F000000 : 0xFFE2C4A4); card.setElevation(dp(3)); }
            if (t == cur) bgd.setStroke(dp(2), Ds.primary());
            card.setBackground(bgd);
            card.setPadding(dp(4), dp(4), dp(4), dp(8));
            LinearLayout h = new LinearLayout(this);
            h.setGravity(Gravity.CENTER_VERTICAL);
            h.setPadding(dp(8), dp(2), 0, dp(2));
            String label = HOME.equals(t.url) ? (t.incognito ? "تصفح خفي" : "كومانجو") : (t.title == null || t.title.isEmpty() ? t.url : t.title);
            if (t.incognito && !HOME.equals(t.url)) {
                // a page title alone does not say the tab is incognito, and that is the one thing to know here
                TextView badge = Ds.text(this, "خفي", 10, 0xFF0B1017, true);
                badge.setBackground(Ds.round(0xFF8AA6C8, 8, this));
                badge.setPadding(dp(6), dp(2), dp(6), dp(2));
                h.addView(badge);
            }
            TextView tt = Ds.text(this, label, 13, t.incognito ? 0xFFE6ECF4 : Ds.text(), true);
            tt.setMaxLines(1); tt.setEllipsize(TextUtils.TruncateAt.END);
            h.addView(tt, new LinearLayout.LayoutParams(0, -2, 1));
            h.addView(iconBtn(R.drawable.ic_close, t.incognito ? 0xFFE6ECF4 : Ds.text(), 36, 9, v -> { closeTab(t); if (overlay != null) showTabs(); }));
            // the row must span the card: with a wrap-content row the weighted title has no space to take
            card.addView(h, new LinearLayout.LayoutParams(-1, -2));
            View thumbV;
            if (t.thumb != null && !HOME.equals(t.url)) { ImageView im = new ImageView(this); im.setScaleType(ImageView.ScaleType.CENTER_CROP); im.setImageBitmap(t.thumb); im.setBackground(Ds.round(Ds.field(), 12, this)); im.setClipToOutline(true); thumbV = im; }
            else {
                FrameLayout fl = new FrameLayout(this); fl.setBackground(t.incognito ? Ds.round(0xFF1E2733, 12, this) : Ds.night() ? Ds.round(Ds.field(), 12, this) : Ds.pal > 0 ? Ds.round(0xFFE7EDF5, 12, this) : Ds.grad(new int[]{0xFFEDF1F7, 0xFFE7EDF5}, GradientDrawable.Orientation.TL_BR, dp(12)));
                ImageView lg = new ImageView(this); if (t.incognito) { lg.setImageResource(R.drawable.ic_wolf_incognito); lg.setColorFilter(0xFFE6ECF4, android.graphics.PorterDuff.Mode.SRC_IN); } else Ds.setLogo(lg); lg.setAlpha(HOME.equals(t.url) ? 1f : 0.6f);
                fl.addView(lg, new FrameLayout.LayoutParams(dp(56), dp(56), Gravity.CENTER)); thumbV = fl;
            }
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-1, dp(150)); tl.setMargins(dp(4), 0, dp(4), 0);
            card.addView(thumbV, tl);
            card.setOnClickListener(v -> switchTo(t)); pressFx(card); animIn(card, 40 * tabs.indexOf(t));
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = cw; lp.setMargins(dp(4), dp(4), dp(4), dp(4));
            g.addView(card, lp);
        }
        FrameLayout addCard = new FrameLayout(this);
        GradientDrawable abg = Ds.round(Ds.night() ? Ds.surface() : 0xFFFFFFFF, 22, this);
        abg.setStroke(dp(1), Ds.divider());
        addCard.setBackground(abg);
        LinearLayout addCol = new LinearLayout(this);
        addCol.setOrientation(LinearLayout.VERTICAL); addCol.setGravity(Gravity.CENTER);
        FrameLayout plusBox = new FrameLayout(this);
        plusBox.setBackground(Ds.round(Ds.primary(), 30, this));
        ImageView plus = new ImageView(this);
        plus.setImageDrawable(Ds.icon(this, R.drawable.ic_add, Ds.night() ? 0xFF0B1017 : 0xFFFFFFFF));
        plusBox.addView(plus, new FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER));
        addCol.addView(plusBox, new LinearLayout.LayoutParams(dp(56), dp(56)));
        TextView addLabel = Ds.text(this, "تبويب جديد", 13, Ds.muted(), false);
        addLabel.setGravity(Gravity.CENTER); addLabel.setPadding(0, dp(10), 0, 0);
        addCol.addView(addLabel, new LinearLayout.LayoutParams(-2, -2));
        addCard.addView(addCol, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        addCard.setContentDescription("تبويب جديد");
        addCard.setOnClickListener(v -> newTab(HOME, false)); pressFx(addCard);
        GridLayout.LayoutParams alp = new GridLayout.LayoutParams();
        alp.width = cw; alp.height = dp(196); alp.setMargins(dp(4), dp(4), dp(4), dp(4));
        g.addView(addCard, alp);
        sv.addView(g);
        box.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        return box;
    }

    LinearLayout.LayoutParams circleLp(int size, int gapDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(size), dp(size));
        if (gapDp > 0) { lp.setMarginStart(dp(gapDp)); lp.setMarginEnd(dp(gapDp)); }
        return lp;
    }

    /** Round icon button for the floating tab bar. One filled accent action, the rest quiet. */
    View roundBtn(int icon, String desc, boolean primary, View.OnClickListener c) {
        FrameLayout f = new FrameLayout(this);
        ImageView iv = new ImageView(this);
        iv.setImageDrawable(Ds.icon(this, icon, primary ? (Ds.night() ? 0xFF0B1017 : 0xFFFFFFFF) : Ds.text()));
        f.addView(iv, new FrameLayout.LayoutParams(dp(primary ? 26 : 22), dp(primary ? 26 : 22), Gravity.CENTER));
        f.setBackground(primary ? Ds.round(Ds.primary(), 40, this) : Ds.round(Ds.night() ? 0x14FFFFFF : 0xFFEFF3F8, 40, this));
        f.setContentDescription(desc);
        f.setOnClickListener(c); pressFx(f);
        return f;
    }

    /** YouTube rules: shows what is active, lets the user check now, or fall back to the bundled copy. */
    void rulesDialog() {
        dlg().setTitle("قواعد يوتيوب")
            .setMessage(Rules.summary()
                + "\n\nالقواعد بتتحدّث من المتجر، وأي تحديث لازم يكون موقّع بمفتاح المتجر ويطابق بصمة الملف قبل ما يتطبق. لو التحديث ناقص أو مش موقّع، التطبيق بيفضل على اللي عنده.")
            .setPositiveButton("تحقق من تحديث", (d, w) -> {
                toast("بيتحقق من التحديث...");
                Rules.check(this, Rules.storeKey(this), true, () -> runOnUiThread(() -> { reinstallAll(); showSettings(); toast(Rules.status); }));
            })
            .setNeutralButton("استعادة المدمجة", (d, w) -> { Rules.reset(this); reinstallAll(); showSettings(); toast("رجعنا للقواعد المدمجة"); })
            .setNegativeButton("إغلاق", null).show();
    }

    /** Block lists: shows what is active, checks for an update now, or falls back to the bundled copy. */
    void listsDialog() {
        dlg().setTitle("قوائم الحظر")
            .setMessage(Lists.summary()
                + "\n\nقوائم EasyList وEasyPrivacy والنطاقات بتتحدّث من المتجر كل 24 ساعة، وأي تحديث لازم يكون موقّع بمفتاح المتجر ويطابق بصمة كل ملف قبل ما يتطبق. لو التحديث ناقص أو مش موقّع، القوائم اللي عندك بتفضل شغالة.")
            .setPositiveButton("تحديث الآن", (d, w) -> {
                toast("بيتحقق من التحديث...");
                Lists.check(this, Rules.storeKey(this), true, () -> runOnUiThread(() -> {
                    AdBlock.reload(this); reloadLists(); showSettings(); toast(Lists.status);
                }));
            })
            .setNeutralButton("استعادة المدمجة", (d, w) -> {
                Lists.reset(this); AdBlock.reload(this); reloadLists(); showSettings(); toast(Lists.status);
            })
            .setNegativeButton("إغلاق", null).show();
    }

    /** 1x by default; anything else is applied to the page and to whatever starts playing later. */
    void speedDialog() {
        final float[] rates = {0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f};
        String[] labels = new String[rates.length];
        for (int i = 0; i < rates.length; i++) labels[i] = rates[i] == 1f ? "عادية (×1)" : "×" + (rates[i] == Math.round(rates[i]) ? String.valueOf((int) rates[i]) : String.valueOf(rates[i]));
        dlg().setTitle("سرعة التشغيل")
            .setItems(labels, (d, w) -> { setSpeed(rates[w]); showSettings(); })
            .setNegativeButton("إغلاق", null).show();
    }

    void confirmCloseAll() {
        if (tabs.isEmpty()) return;
        dlg().setTitle("إغلاق كل التبويبات؟")
            .setMessage("هيتقفل " + tabs.size() + " تبويب.")
            .setPositiveButton("إغلاق الكل", (d, w) -> { for (Tab t : new ArrayList<>(tabs)) { tabs.remove(t); t.dead = true; try { t.wv.destroy(); } catch (Throwable ignored) {} } cur = null; newTab(HOME, false); })
            .setNegativeButton("إلغاء", null).show();
    }

    void showTabs() {
        if (cur != null && !HOME.equals(cur.url)) cur.thumb = thumb(cur);
        closeOverlay();
        View v = tabsView();
        content.addView(v, new FrameLayout.LayoutParams(-1, -1));
        overlay = v;
    }

    // ================= menu =================
    Dialog menuDialog;

    View menuView(final Runnable dismiss) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        { GradientDrawable mg = Ds.round(Ds.surface(), 28, this); mg.setStroke(dp(1), Ds.night() ? 0x33FFFFFF : (Ds.pal > 0 ? 0x1F000000 : 0xFFDDE4EE)); card.setBackground(mg); }
        card.setPadding(0, dp(6), 0, dp(6));
        boolean bm = cur != null && store.has("bookmarks", cur.url == null ? "" : cur.url);
        LinearLayout top = new LinearLayout(this);
        top.setPadding(dp(8), dp(4), dp(8), dp(8));
        top.addView(menuAction(R.drawable.ic_forward, Ds.text(), v -> { dismiss.run(); if (cur != null && cur.wv.canGoForward()) cur.wv.goForward(); }), new LinearLayout.LayoutParams(0, -2, 1));
        top.addView(menuAction(bm ? R.drawable.ic_star : R.drawable.ic_star_border, bm ? Ds.primary() : Ds.text(), v -> { dismiss.run(); toggleBookmark(); }), new LinearLayout.LayoutParams(0, -2, 1));
        top.addView(menuAction(R.drawable.ic_share, Ds.text(), v -> { dismiss.run(); share(); }), new LinearLayout.LayoutParams(0, -2, 1));
        top.addView(menuAction(R.drawable.ic_refresh, Ds.text(), v -> { dismiss.run(); if (cur != null) { if (HOME.equals(cur.url)) showHome(cur); else cur.wv.reload(); } }), new LinearLayout.LayoutParams(0, -2, 1));
        card.addView(top);
        card.addView(divider());
        if (Ds.menuGrid) {
            card.setBackground(Ds.round(Ds.surface(), 32, this));
            LinearLayout gg = new LinearLayout(this); gg.setOrientation(LinearLayout.VERTICAL); LinearLayout rowL = null; int ci = 0; gg.setPadding(dp(8), dp(8), dp(8), dp(12));
            Object[][] its = {{R.drawable.ic_add, "تبويب جديد", 0}, {R.drawable.ic_incognito, "تبويب خفي", 1}, {R.drawable.ic_bookmark, "العلامات", 2}, {R.drawable.ic_history, "السجل", 3},
                {R.drawable.ic_download, "التحميلات", 4}, {R.drawable.ic_movie, "تحميل فيديو", 5}, {R.drawable.ic_find, "بحث بالصفحة", 6}, {R.drawable.ic_desktop, "الكمبيوتر", 7},
                {R.drawable.ic_translate, "ترجمة الصفحة", 9}, {R.drawable.ic_pdf, "حفظ PDF", 10},
                {R.drawable.ic_home, "أضف للشاشة", 11}, {R.drawable.ic_translate, "الأدوات", 12}, {R.drawable.ic_movie, sleepMenuLabel(), 13}, {R.drawable.ic_home, "يوتيوب كومانجو", 14},
                {R.drawable.ic_search, "شريط العنوان", 15}, {R.drawable.ic_movie, "السرعة " + speedLabel(), 16}, {R.drawable.ic_home, ytVersionLabel(), 17}};
                        for (final Object[] it : its) {
                LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setGravity(Gravity.CENTER_HORIZONTAL); c.setPadding(dp(2), dp(8), dp(2), dp(8));
                ImageView iv = new ImageView(this); iv.setImageDrawable(Ds.icon(this, (Integer) it[0], Ds.pal > 0 ? Ds.primary() : 0xFFFFFFFF)); iv.setPadding(dp(14), dp(14), dp(14), dp(14));
                iv.setBackground(Ds.pal > 0 ? Ds.round(Ds.night() ? 0x14FFFFFF : 0xFFF0F2F0, 20, this) : Ds.grad(new int[]{Ds.ACC[Ds.accent][0], Ds.ACC[Ds.accent][1]}, GradientDrawable.Orientation.TL_BR, dp(22)));
                c.addView(iv, new LinearLayout.LayoutParams(dp(56), dp(56)));
                TextView lb = Ds.text(this, (String) it[1], 11, Ds.text(), false); lb.setGravity(Gravity.CENTER); lb.setPadding(0, dp(6), 0, 0);
                c.addView(lb, new LinearLayout.LayoutParams(-1, -2));
                c.setOnClickListener(v -> { dismiss.run(); menuAction((Integer) it[2]); });
                if (ci % 4 == 0) { rowL = new LinearLayout(this); gg.addView(rowL, new LinearLayout.LayoutParams(-1, -2)); } rowL.addView(c, new LinearLayout.LayoutParams(0, -2, 1)); ci++;
            }
            while (ci % 4 != 0) { rowL.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1)); ci++; }
            card.addView(gg);
            card.addView(divider());
            View st = row(R.drawable.ic_settings, "الإعدادات", null, v -> { dismiss.run(); menuAction(8); }); st.setPadding(dp(20), dp(12), dp(20), dp(12));
            card.addView(st);
            return card;
        }
        Object[][] items = {
            {R.drawable.ic_add, "تبويب جديد", 0}, {R.drawable.ic_incognito, "تبويب خفي جديد", 1},
            {R.drawable.ic_bookmark, "العلامات المرجعية", 2}, {R.drawable.ic_history, "السجل", 3},
            {R.drawable.ic_download, "التحميلات", 4}, {R.drawable.ic_movie, "تحميل فيديو", 5},
            {R.drawable.ic_find, "بحث في الصفحة", 6}, {R.drawable.ic_desktop, "وضع الكمبيوتر" + (desktop ? "  ✓" : ""), 7},
            {R.drawable.ic_translate, "ترجمة الصفحة", 9}, {R.drawable.ic_pdf, "حفظ كـ PDF", 10},
            {R.drawable.ic_home, "أضف الشاشة الرئيسية", 11},
            {R.drawable.ic_translate, "الأدوات", 12},
            {R.drawable.ic_search, "شريط العنوان", 15},
            {R.drawable.ic_movie, "السرعة والتحميل · " + speedLabel(), 16},
            {R.drawable.ic_home, ytVersionLabel(), 17},
            {R.drawable.ic_settings, "الإعدادات", 8}};
        for (final Object[] it : items) {
            View r = row((Integer) it[0], (String) it[1], null, v -> { dismiss.run(); menuAction((Integer) it[2]); });
            r.setPadding(dp(20), dp(12), dp(20), dp(12));
            card.addView(r);
        }
        ScrollView sv = new ScrollView(this);
        sv.addView(card);
        return sv;
    }

    View menuAction(int icon, int color, View.OnClickListener c) {
        ImageView iv = new ImageView(this);
        iv.setImageDrawable(Ds.icon(this, icon, color));
        iv.setPadding(dp(12), dp(12), dp(12), dp(12));
        iv.setOnClickListener(c);
        return iv;
    }

    /**
     * The launcher shortcut for one site. It carries the site address into this same activity, so the
     * icon opens the site inside Comango: our blocking, our tabs, our Arabic UI, not Chrome's.
     */
    android.content.pm.ShortcutInfo siteShortcut(String url, String title) {
        if (Build.VERSION.SDK_INT < 25) return null;
        String h = hostOf(url);
        String label = title == null || title.trim().isEmpty() ? h : title.trim();
        if (label.length() > 40) label = label.substring(0, 40).trim();
        String shortLabel = h.isEmpty() ? label : h;
        if (shortLabel.length() > 12) shortLabel = shortLabel.substring(0, 12);
        Intent target;
        if (MODE_APP.equals(openMode(h))) {
            target = new Intent(this, SiteAppActivity.class).setAction(Intent.ACTION_VIEW).putExtra(SiteAppActivity.EXTRA_URL, url).putExtra(SiteAppActivity.EXTRA_TITLE, label);
        } else {
            target = new Intent(this, MainActivity.class).setAction(Intent.ACTION_VIEW).setData(Uri.parse(url));
        }
        return new android.content.pm.ShortcutInfo.Builder(this, "site:" + h)
            .setShortLabel(shortLabel)
            .setLongLabel(label)
            .setIntent(target)
            .setIcon(shortcutIcon(url))
            .build();
    }

    android.graphics.drawable.Icon shortcutIcon(String url) {
        try {
            android.graphics.Bitmap bm = Fav.get(this, url);
            if (bm != null && bm.getWidth() >= 24) return android.graphics.drawable.Icon.createWithBitmap(bm);
        } catch (Throwable ignored) {}
        return android.graphics.drawable.Icon.createWithResource(this, R.mipmap.ic_launcher);
    }

    static final String MODE_TAB = "tab", MODE_APP = "app";

    /** How this site opens: a normal tab in the browser, or a window of its own. Remembered per site. */
    String openMode(String host) {
        String set = store.sp.getString("mode:" + host, null);
        if (set != null) return set;
        // A video site reads as a web page inside tabs and as an app in its own window, so that is
        // the default until the user says otherwise for that site.
        return isVideoSite(host) ? MODE_APP : MODE_TAB;
    }

    static boolean isVideoSite(String host) {
        if (host == null) return false;
        String h = host.startsWith("www.") ? host.substring(4) : host;
        return h.equals("youtube.com") || h.equals("m.youtube.com") || h.equals("youtu.be") || h.equals("music.youtube.com");
    }

    void setOpenMode(String host, String mode) {
        if (host == null || host.isEmpty()) return;
        store.sp.edit().putString("mode:" + host, mode).apply();
    }

    /** Opens the page that is on screen in its own window, without the browser chrome. */
    void openAsApp() {
        if (cur == null || cur.url == null || !cur.url.startsWith("http")) { toast("افتح الموقع الأول"); return; }
        setOpenMode(hostOf(cur.url), MODE_APP);
        Intent i = new Intent(this, SiteAppActivity.class)
            .putExtra(SiteAppActivity.EXTRA_URL, cur.url)
            .putExtra(SiteAppActivity.EXTRA_TITLE, cur.title);
        startActivity(i);
    }

    /** Puts the site that is open now on the home screen, after asking how it should open. */
    void addToHome() {
        if (cur == null || cur.url == null || !cur.url.startsWith("http")) { toast("افتح الموقع الأول وبعدين ضيفه للشاشة"); return; }
        final String h = hostOf(cur.url);
        boolean app = MODE_APP.equals(openMode(h));
        dlg().setTitle("يفتح إزاي؟")
            .setMessage(h + "\n\nكـ تطبيق: بيفتح لوحده في نافذة من غير شريط العناوين.\nكـ تاب: بيفتح جوه كومانجو مع باقي التابات.")
            .setPositiveButton(app ? "تطبيق لوحده ✓" : "تطبيق لوحده", (d, w) -> { setOpenMode(h, MODE_APP); pinShortcut(); })
            .setNeutralButton(app ? "تاب عادي" : "تاب عادي ✓", (d, w) -> { setOpenMode(h, MODE_TAB); pinShortcut(); })
            .setNegativeButton("إلغاء", null).show();
    }

    /** Does the pinning itself, using whatever mode is stored for this site. */
    void pinShortcut() {
        if (cur == null || cur.url == null) return;
        final String url = cur.url, title = cur.title;
        if (Build.VERSION.SDK_INT >= 26) {
            try {
                android.content.pm.ShortcutManager sm = (android.content.pm.ShortcutManager) getSystemService(Context.SHORTCUT_SERVICE);
                if (sm != null && sm.isRequestPinShortcutSupported()) {
                    sm.requestPinShortcut(siteShortcut(url, title), null);
                    shortcutHint();
                    return;
                }
            } catch (Throwable t) { android.util.Log.e("comango", "pin shortcut failed", t); }
        }
        // Android 7 and older: the old launcher broadcast. Some launchers honour it, some ignore it.
        try {
            Intent i = new Intent("com.android.launcher.action.INSTALL_SHORTCUT");
            i.putExtra(Intent.EXTRA_SHORTCUT_INTENT, new Intent(this, MainActivity.class).setAction(Intent.ACTION_VIEW).setData(Uri.parse(url)));
            i.putExtra(Intent.EXTRA_SHORTCUT_NAME, title == null || title.trim().isEmpty() ? hostOf(url) : title);
            i.putExtra("duplicate", false);
            android.graphics.Bitmap bm = Fav.get(this, url);
            if (bm != null) i.putExtra(Intent.EXTRA_SHORTCUT_ICON, bm);
            else i.putExtra(Intent.EXTRA_SHORTCUT_ICON_RESOURCE, Intent.ShortcutIconResource.fromContext(this, R.mipmap.ic_launcher));
            sendBroadcast(i);
            shortcutHint();
        } catch (Throwable t) {
            toast("الشاشة دي مش بتقبل اختصارات من التطبيقات");
        }
    }

    static final String SHORTCUT_HINT_TITLE = "الاختصار جاهز";
    static final String SHORTCUT_HINT_BODY =
        "الاختصار بيفتح الموقع جوه كومانجو، بالحجب والتابات بتاعتنا. الموقع اللي بتضيفه من كروم بيفتح في كروم من غير حجبنا.";

    /** One line, once, so nobody has to guess what the icon they just added will do. */
    void shortcutHint() {
        if (store.flag("shortcut_hint", false)) return;
        store.setFlag("shortcut_hint", true);
        dlg().setTitle(SHORTCUT_HINT_TITLE).setMessage(SHORTCUT_HINT_BODY).setPositiveButton("تمام", null).show();
    }

    /** Brings the browser bar back for a moment so a URL can be typed from a page that hides it. */
    void showAddressBar() {
        if (topBar != null) topBar.setVisibility(View.VISIBLE);
        if (urlBox == null) return;
        urlBox.requestFocus();
        urlBox.selectAll();
        try { ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(urlBox, 0); } catch (Throwable ignored) {}
    }

    void menuAction(int id) {
        switch (id) {
            case 0: newTab(HOME, false); break;
            case 1: newTab(HOME, true); break;
            case 2: showList("bookmarks", "العلامات المرجعية"); break;
            case 3: showList("history", "السجل"); break;
            case 4: showDownloads(); break;
            case 5: startActivity(new Intent(this, DownloaderActivity.class).putExtra(Intent.EXTRA_TEXT, cur != null && cur.url != null && cur.url.startsWith("http") ? cur.url : "")); break;
            case 6: if (HOME.equals(cur.url)) { toast("افتح صفحة الأول"); break; } findBar.setVisibility(View.VISIBLE); findBox.requestFocus(); ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(findBox, 0); break;
            case 7: setDesktop(!desktop); break;
            case 8: showSettings(); break;
            case 9: translatePage(); break;
            case 10: savePdf(); break;
            case 11: addToHome(); break;
            case 12: showTools(); break;
            case 13: sleepDialog(); break;
            case 14: maybeYtInstallPrompt(true); break;
            case 15: showAddressBar(); break;
            case 16: openStrip(); break;
            case 17: setYtVersion(ytVersion == 1 ? 0 : 1); break;
        }
    }

    /**
     * YouTube Comango: an icon on the home screen that opens straight into YouTube with our own bars
     * and no browser chrome. The icon is a real launcher shortcut pinned by the phone itself, not a
     * pretend one; if the launcher refuses, nothing is promised.
     */
    void applyYtMode() {
        if (!ytMode) return;
        try { if (pill != null) pill.setVisibility(View.GONE); } catch (Throwable ignored) {}
        try { if (shieldBtn != null) shieldBtn.setVisibility(View.GONE); } catch (Throwable ignored) {}
        try { if (tabsBtn != null) tabsBtn.setVisibility(View.GONE); } catch (Throwable ignored) {}
    }

    void maybeYtInstallPrompt(boolean fromMenu) {
        if (ytMode && !fromMenu) return;
        if (!fromMenu && store.flag("yt_install_asked", false)) return;
        store.setFlag("yt_install_asked", true);
        dlg().setTitle("تثبيت يوتيوب كومانجو؟")
            .setMessage("تحب يبقى يوتيوب على الشاشة الرئيسية زي تطبيق؟ هيفتح على طول على يوتيوب، من غير شريط المتصفح، ومن غير إعلانات، ومعه الشريط اللي تحت.")
            .setPositiveButton("ثبّت", (d, w) -> pinYtShortcut())
            .setNegativeButton("لا شكرًا", null).show();
    }

    void pinYtShortcut() {
        final Intent open = new Intent(this, MainActivity.class).setAction(Intent.ACTION_VIEW)
            .setData(Uri.parse("https://m.youtube.com/")).putExtra("yt_mode", true);
        if (Build.VERSION.SDK_INT >= 26) {
            try {
                android.content.pm.ShortcutManager sm = (android.content.pm.ShortcutManager) getSystemService(Context.SHORTCUT_SERVICE);
                if (sm != null && sm.isRequestPinShortcutSupported()) {
                    android.content.pm.ShortcutInfo si = new android.content.pm.ShortcutInfo.Builder(this, "yt_comango")
                        .setShortLabel("يوتيوب كومانجو").setLongLabel("يوتيوب كومانجو")
                        .setIcon(android.graphics.drawable.Icon.createWithResource(this, R.mipmap.ic_launcher))
                        .setIntent(open).build();
                    sm.requestPinShortcut(si, null);
                    toast("وافق على الإضافة من الرسالة اللي هتطلع");
                    return;
                }
            } catch (Throwable t) { android.util.Log.e("comango", "yt shortcut failed", t); }
        }
        try {
            Intent i = new Intent("com.android.launcher.action.INSTALL_SHORTCUT");
            i.putExtra(Intent.EXTRA_SHORTCUT_INTENT, open);
            i.putExtra(Intent.EXTRA_SHORTCUT_NAME, "يوتيوب كومانجو");
            i.putExtra("duplicate", false);
            i.putExtra(Intent.EXTRA_SHORTCUT_ICON_RESOURCE, Intent.ShortcutIconResource.fromContext(this, R.mipmap.ic_launcher));
            sendBroadcast(i);
            toast("لو مظهرش على الشاشة، ضيفه من إعدادات اللانشر");
        } catch (Throwable t) {
            toast("الشاشة دي مش بتقبل اختصارات من التطبيقات");
        }
    }

    /**
     * Sleep mode: the sound keeps going with the screen off, and when the video ends or the timer
     * runs out the app closes itself - playback stopped, service stopped, task removed from recents.
     */
    static final int[] SLEEP_MINUTES = {15, 30, 45, 60, 90, 120};
    static final String[] SLEEP_NAMES = {"15 دقيقة", "30 دقيقة", "45 دقيقة", "ساعة", "ساعة ونص", "ساعتين"};

    void sleepDialog() {
        final String[] items = new String[SLEEP_NAMES.length + 2];
        items[0] = "لما الفيديو يخلص";
        for (int i = 0; i < SLEEP_NAMES.length; i++) items[i + 1] = SLEEP_NAMES[i];
        items[items.length - 1] = "إلغاء مؤقت النوم";
        // the last length he picked is the one that comes back checked, so the list suits him
        int last = store.sp.getInt("sleep_min", 15), checked = 0;
        for (int i = 0; i < SLEEP_MINUTES.length; i++) if (SLEEP_MINUTES[i] == last) checked = i + 1;
        dlg().setTitle(sleepLeft() == null ? "مؤقت النوم" : "مؤقت النوم · باقي " + sleepLeft())
            .setSingleChoiceItems(items, checked, (d, w) -> {
                d.dismiss();
                if (w == 0) startSleep(0, true);
                else if (w == items.length - 1) {
                    sleepAt = 0; sleepAtEnd = false; ui.removeCallbacks(mediaPoll);
                    toast("مؤقت النوم اتلغى");
                } else {
                    store.sp.edit().putInt("sleep_min", SLEEP_MINUTES[w - 1]).apply();
                    startSleep(SLEEP_MINUTES[w - 1], false);
                }
            })
            .setNegativeButton("إغلاق", null).show();
    }

    /** What is left on the timer as mm:ss, or null when nothing is set. */
    String sleepLeft() {
        if (sleepAt <= 0) return null;
        long ms = sleepAt - android.os.SystemClock.elapsedRealtime();
        if (ms < 0) ms = 0;
        long m = ms / 60000L, sec = (ms % 60000L) / 1000L;
        return String.format(java.util.Locale.US, "%d:%02d", m, sec);
    }

    /** The menu line, so the time left is visible without opening anything else. */
    String sleepMenuLabel() {
        String l = sleepLeft();
        return l == null ? "مؤقت النوم" : "مؤقت النوم · باقي " + l;
    }

    void startSleep(int minutes, boolean atEnd) {
        sleepDone = false;
        sleepAtEnd = atEnd;
        // the monotonic clock: no wall-clock change and no network can move the deadline
        sleepAt = minutes > 0 ? android.os.SystemClock.elapsedRealtime() + minutes * 60000L : 0;
        if (!bgAudio) {
            bgAudio = true; store.setFlag("bg_audio", true);
            startPlayback(); ui.removeCallbacks(mediaPoll); ui.post(mediaPoll); updateYtBar();
        }
        toast(atEnd ? "الصوت هيكمّل، ولما الفيديو يخلص التطبيق هيقفل" : "هيقفل بعد " + minutes + " دقيقة، والصوت شغال");
    }

    void sleepStop(String why) {
        if (sleepDone) return;
        sleepDone = true;
        sleepAt = 0; sleepAtEnd = false;
        ui.removeCallbacks(mediaPoll);
        try { toast(why); } catch (Throwable ignored) {}
        stopPlayback();
        try { stopService(new Intent(this, PlaybackService.class)); } catch (Throwable ignored) {}
        try { stopService(new Intent(this, DownloadService.class)); } catch (Throwable ignored) {}
        try { finishAndRemoveTask(); } catch (Throwable ignored) { finish(); }
    }

    void showMenu() {
        final Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        d.setContentView(menuView(d::dismiss));
        Window w = d.getWindow();
        w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        if (Ds.menuGrid) { w.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL); WindowManagerParamsHelper.apply(w, dp(340), 0, dp(12)); }
        else { w.setGravity(Gravity.TOP | Gravity.LEFT); WindowManagerParamsHelper.apply(w, dp(280), dp(8), dp(56)); }
        d.show();
        menuDialog = d;
    }

    void toggleBookmark() {
        if (cur == null || cur.url == null || !cur.url.startsWith("http")) { toast("افتح صفحة الأول"); return; }
        if (store.has("bookmarks", cur.url)) { store.remove("bookmarks", cur.url); toast("تم حذف العلامة"); }
        else { store.addFront("bookmarks", cur.title, cur.url, 1000); toast("تمت إضافة علامة مرجعية"); }
        LinksWidgetProvider.refresh(this);
    }

    void setDesktop(boolean v) {
        desktop = v; store.setFlag("desktop", v);
        applyAllWebSettings(false);
        if (cur != null && !HOME.equals(cur.url)) cur.wv.reload();
        toast(v ? "وضع الكمبيوتر شغال" : "وضع الكمبيوتر متوقف");
    }

    void applyThemeSetting(int th) {
        theme = th; store.sp.edit().putInt("theme", th).apply();
        resolveDark();
        for (Tab t : tabs) applyWebTheme(t.wv);
        rebuildUi();
    }

    // ================= lists, downloads, settings =================
    void showList(final String key, final String title) {
        LinearLayout box = openOverlay(title);
        final List<String[]> l = store.list(key);
        if (l.isEmpty()) { TextView e = Ds.text(this, "القائمة فاضية", 15, Ds.muted(), false); e.setPadding(dp(24), dp(24), dp(24), dp(24)); box.addView(e); }
        ListView lv = new ListView(this);
        lv.setDivider(null);
        lv.setAdapter(new BaseAdapter() {
            public int getCount() { return l.size(); }
            public Object getItem(int i) { return l.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View cv, ViewGroup p) {
                String[] it = l.get(i);
                LinearLayout r = new LinearLayout(MainActivity.this);
                r.setGravity(Gravity.CENTER_VERTICAL);
                r.setPadding(dp(20), dp(10), dp(20), dp(10));
                TextView tile = Ds.text(MainActivity.this, it[0].isEmpty() ? "•" : it[0].substring(0, 1).toUpperCase(), 16, 0xFFFFFFFF, true);
                tile.setGravity(Gravity.CENTER); tile.setBackground(Ds.round(tileColor(it[1]), 12, MainActivity.this));
                LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(dp(40), dp(40)); tl.setMarginEnd(dp(14));
                r.addView(tile, tl);
                LinearLayout tx = new LinearLayout(MainActivity.this); tx.setOrientation(LinearLayout.VERTICAL);
                TextView a = Ds.text(MainActivity.this, it[0], 15, Ds.text(), false); a.setSingleLine(true); a.setEllipsize(TextUtils.TruncateAt.END);
                TextView b = Ds.text(MainActivity.this, it[1], 13, Ds.muted(), false); b.setSingleLine(true); b.setEllipsize(TextUtils.TruncateAt.END);
                b.setTextDirection(View.TEXT_DIRECTION_LTR); b.setGravity(Gravity.START);
                tx.addView(a); tx.addView(b);
                r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
                return r;
            }
        });
        lv.setOnItemClickListener((p, v, i, id) -> { closeOverlay(); go(l.get(i)[1]); });
        lv.setOnItemLongClickListener((p, v, i, id) -> {
            dlg().setItems(new String[]{"فتح في تبويب جديد", "حذف"}, (d, w) -> {
                if (w == 0) { closeOverlay(); newTab(l.get(i)[1], false); }
                else { store.remove(key, l.get(i)[1]); showList(key, title); }
            }).show();
            return true;
        });
        box.addView(lv, new LinearLayout.LayoutParams(-1, 0, 1));
        if (!l.isEmpty()) {
            TextView clr = Ds.text(this, "مسح الكل", 15, Ds.DANGER, true); clr.setGravity(Gravity.CENTER); clr.setPadding(0, dp(16), 0, dp(16));
            clr.setOnClickListener(v -> { store.save(key, new ArrayList<>()); showList(key, title); });
            box.addView(clr, new LinearLayout.LayoutParams(-1, -2));
        }
    }

    void showDownloads() {
        LinearLayout box = openOverlay("التحميلات");
        List<Dls.Rec> recs = Dls.parse(store.sp.getString("dlused", ""));
        if (recs.isEmpty()) {
            // the list only knows what this build started; files from an older build are still in Downloads
            TextView e = Ds.text(this, "مفيش تحميلات في السجل. أي ملف نزّلته قبل التحديث لسه موجود في مجلد التنزيلات.", 15, Ds.muted(), false);
            e.setPadding(dp(24), dp(24), dp(24), dp(24));
            box.addView(e);
            return;
        }
        box.addView(downloadsList(recs, downloadStatuses(recs)), new LinearLayout.LayoutParams(-1, 0, 1));
        TextView hint = Ds.text(this, "اضغط الملف اللي خلص لفتحه، واللي فشل لإعادة المحاولة. اضغط مطولا للحذف.", 12, Ds.muted(), false);
        hint.setGravity(Gravity.CENTER); hint.setPadding(dp(16), dp(10), dp(16), dp(10));
        box.addView(hint);
    }

    /** Status for our own ids only, so the screen never lists what other apps downloaded. */
    Map<Long, String[]> downloadStatuses(List<Dls.Rec> recs) {
        Map<Long, String[]> out = new HashMap<>();
        long[] ids = new long[recs.size()];
        for (int i = 0; i < ids.length; i++) ids[i] = recs.get(i).id;
        DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
        android.database.Cursor c = null;
        try {
            c = dm.query(new DownloadManager.Query().setFilterById(ids));
            while (c != null && c.moveToNext()) {
                long id = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_ID));
                int st = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                long done = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
                long tot = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
                int why = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON));
                String sub = Dls.status(st, done, tot, why);
                if (tot > 0) sub += " • " + android.text.format.Formatter.formatShortFileSize(this, tot);
                out.put(id, new String[]{sub, String.valueOf(st)});
            }
        } catch (Throwable ignored) {} finally { if (c != null) c.close(); }
        return out;
    }

    /** The rows themselves, so the screen can be rendered and reviewed without the system's download database. */
    View downloadsList(final List<Dls.Rec> recs, final Map<Long, String[]> st) {
        final DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
        ScrollView sv = new ScrollView(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        for (final Dls.Rec rec : recs) {
            final String[] state = st.get(rec.id);
            View r = row(R.drawable.ic_download, rec.name, state == null ? "مش موجود في تحميلات النظام" : state[0],
                v -> downloadRowTap(rec, state));
            r.setOnLongClickListener(v -> {
                forgetDownload(rec.id);
                try { dm.remove(rec.id); } catch (Throwable ignored) {}
                showDownloads();
                return true;
            });
            col.addView(r);
        }
        sv.addView(col);
        return sv;
    }

    /** Tap a finished file to open it, a failed one to try again, a paused one to carry on. */
    void downloadRowTap(Dls.Rec rec, String[] state) {
        DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
        int st = state == null ? -1 : Integer.parseInt(state[1]);
        if (st == DownloadManager.STATUS_SUCCESSFUL) {
            try {
                Uri u = dm.getUriForDownloadedFile(rec.id);
                startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(u, dm.getMimeTypeForDownloadedFile(rec.id)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
            } catch (Exception e) { toast("لا يوجد تطبيق لفتح الملف"); }
            return;
        }
        if (st == DownloadManager.STATUS_FAILED) {
            if (rec.url.isEmpty()) { toast("مش عارف رابط الملف، نزّله تاني من الصفحة"); return; }
            toast("بنعيد المحاولة");
            enqueueAt(rec.url, downloadPath(Dl.clean(rec.name)), null, null);
            showDownloads();
            return;
        }
        if (st == DownloadManager.STATUS_PAUSED) {
            // DownloadManager has no resume call: a paused download carries on by itself when its condition clears
            toast("التحميل مستني الشبكة وهيكمل لوحده. مش عايز تستنى؟ اضغط مطولا للحذف");
            return;
        }
        toast(st < 0 ? "الملف اتشال من النظام" : "لسه بينزل");
    }

    // ================= web settings, permissions, dialogs =================
    static final String CHROME_UA = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36";
    static final String IPHONE_UA = "Mozilla/5.0 (iPhone; CPU iPhone OS 17_4 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.4 Mobile/15E148 Safari/604.1";
    Runnable overlayBack;
    Ext ext;
    /** DownloadManager ids of the downloads started in this session, so a failure can name the file. */
    final Map<Long, String> dlNames = new HashMap<>();
    android.content.BroadcastReceiver dlReceiver;

    Dlg dlg() { return new Dlg(this); }

    String uaString() {
        if (desktop) return DESKTOP_UA;
        switch (store.sp.getInt("ua", 0)) {
            case 1: return CHROME_UA;
            case 2: return IPHONE_UA;
            case 3: { String c = store.sp.getString("ua_custom", ""); return c.isEmpty() ? null : c; }
            default: return null;
        }
    }

    void applyWebSettings(Tab t) {
        WebSettings s = t.wv.getSettings();
        s.setJavaScriptEnabled(store.flag("js", true));
        s.setTextZoom(store.sp.getInt("zoom", 100));
        s.setJavaScriptCanOpenWindowsAutomatically(!store.flag("popups_block", true));
        if (Build.VERSION.SDK_INT >= 26) s.setSafeBrowsingEnabled(store.flag("safe", true));
        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(store.flag("cookies", true));
        cm.setAcceptThirdPartyCookies(t.wv, !t.incognito && store.flag("cookies", true) && store.flag("cookies3", true));
        s.setUserAgentString(uaString());
    }

    void applyAllWebSettings(boolean reload) {
        for (Tab t : tabs) applyWebSettings(t);
        if (reload && cur != null && !HOME.equals(cur.url)) cur.wv.reload();
    }

    final Map<Integer, Runnable> pendingPerm = new HashMap<>();
    int permCode = 100;

    void needAndroidPerm(final String[] perms, final Runnable ok, final Runnable no) {
        boolean all = true;
        if (Build.VERSION.SDK_INT >= 23) for (String p : perms) if (checkSelfPermission(p) != android.content.pm.PackageManager.PERMISSION_GRANTED) all = false;
        if (all) { ok.run(); return; }
        final int c = permCode++;
        pendingPerm.put(c, () -> {
            boolean g = true;
            for (String p : perms) if (checkSelfPermission(p) != android.content.pm.PackageManager.PERMISSION_GRANTED) g = false;
            if (g) ok.run(); else no.run();
        });
        requestPermissions(perms, c);
    }

    @Override public void onRequestPermissionsResult(int c, String[] p, int[] r) {
        super.onRequestPermissionsResult(c, p, r);
        Runnable x = pendingPerm.remove(c); if (x != null) x.run();
    }

    /** Per-site permission: remembered allow/deny, otherwise ask once. Incognito tabs never remember. */
    void sitePerm(final String host, final String type, String label, final boolean remember, final Runnable allow, final Runnable deny) {
        final String k = "perm_" + host + "_" + type;
        String v = store.sp.getString(k, null);
        if ("1".equals(v)) { allow.run(); return; }
        if ("0".equals(v)) { deny.run(); return; }
        dlg().setTitle(host).setMessage("الموقع ده عايز يستخدم " + label)
            .setPositiveButton("سماح", (d, w) -> { if (remember) store.sp.edit().putString(k, "1").apply(); allow.run(); })
            .setNegativeButton("رفض", (d, w) -> { if (remember) store.sp.edit().putString(k, "0").apply(); deny.run(); })
            .setOnCancelListener(d -> deny.run()).show();
    }

    static String permLabel(String t) { return t.equals("loc") ? "موقعك" : t.equals("cam") ? "الكاميرا" : "الميكروفون"; }

    void handlePermissionRequest(final Tab t, final android.webkit.PermissionRequest r) {
        final String host = hostOf(r.getOrigin().toString());
        final List<String> types = new ArrayList<>(), res = new ArrayList<>();
        for (String x : r.getResources()) {
            if (x.equals(android.webkit.PermissionRequest.RESOURCE_VIDEO_CAPTURE)) { types.add("cam"); res.add(x); }
            else if (x.equals(android.webkit.PermissionRequest.RESOURCE_AUDIO_CAPTURE)) { types.add("mic"); res.add(x); }
        }
        if (types.isEmpty()) { r.deny(); return; }
        askSeq(t, host, types, 0, res, r);
    }

    void askSeq(final Tab t, final String host, final List<String> types, final int i, final List<String> res, final android.webkit.PermissionRequest r) {
        if (i >= types.size()) {
            String[] ap = new String[types.size()];
            for (int k = 0; k < ap.length; k++) ap[k] = types.get(k).equals("cam") ? android.Manifest.permission.CAMERA : android.Manifest.permission.RECORD_AUDIO;
            needAndroidPerm(ap, () -> r.grant(res.toArray(new String[0])), r::deny);
            return;
        }
        sitePerm(host, types.get(i), permLabel(types.get(i)), !t.incognito, () -> askSeq(t, host, types, i + 1, res, r), r::deny);
    }

    // ================= style, wallpapers, translate, pdf =================
    void loadStyle() {
        Ds.accent = store.sp.getInt("accent", 0);
        Ds.tileCircle = store.flag("tile_circle", true);
        Ds.heroCard = store.flag("hero_card", true);
        Ds.menuGrid = store.flag("menu_grid", true);
        Ds.setFont(this, store.flag("sysfont", false));
    }

    static Bitmap wallBmp; static String wallKey;
    Bitmap wallpaper() {
        String k = store.sp.getString("wall", "");
        if (k.isEmpty()) return null;
        if (k.equals(wallKey) && wallBmp != null) return wallBmp;
        try {
            if (k.equals("custom")) wallBmp = android.graphics.BitmapFactory.decodeFile(new java.io.File(getFilesDir(), "wall.jpg").getPath());
            else try (java.io.InputStream in = getAssets().open("wallpapers/" + k + ".jpg")) { wallBmp = android.graphics.BitmapFactory.decodeStream(in); }
            wallKey = k;
        } catch (Throwable t) { wallBmp = null; }
        return wallBmp;
    }

    void restyle() { loadStyle(); resolveDark(); rebuildUi(); showSettings(); }

    static boolean isTranslated(String u) { return u != null && u.contains(".translate.goog/"); }

    /**
     * The address of the same page through Google's translate proxy, which is what Chrome's own page
     * translation uses. The host is rewritten the way Google expects: dots become dashes and an
     * existing dash doubles, then the page path and query ride along untouched.
     */
    static String translateUrl(String original, String target) {
        if (original == null) return null;
        try {
            java.net.URI u = java.net.URI.create(original);
            String host = u.getHost();
            if (host == null || host.isEmpty()) return null;
            String h = host.replace("-", "--").replace(".", "-");
            String path = u.getRawPath() == null || u.getRawPath().isEmpty() ? "/" : u.getRawPath();
            StringBuilder b = new StringBuilder("https://").append(h).append(".translate.goog").append(path)
                .append("?_x_tr_sl=auto&_x_tr_tl=").append(target).append("&_x_tr_hl=ar");
            if (u.getRawQuery() != null && !u.getRawQuery().isEmpty()) b.append('&').append(u.getRawQuery());
            return b.toString();
        } catch (Throwable t) { return null; }
    }

    /** The site the user thinks they are on: the original, even while a translation is showing. */
    String pageHost(Tab t) {
        if (t == null) return "";
        return hostOf(t.originalUrl != null ? t.originalUrl : t.url);
    }

    void translatePage() {
        if (cur == null || cur.url == null || !cur.url.startsWith("http")) { toast("افتح صفحة الأول"); return; }
        if (isTranslated(cur.url)) { toast("الصفحة مترجمة بالفعل"); return; }
        String t = translateUrl(cur.url, store.sp.getString("tlang", "ar"));
        if (t == null) { toast("مش قادر أترجم العنوان ده"); return; }
        cur.originalUrl = cur.url;
        cur.wv.loadUrl(t);
        toast("بنترجم الصفحة...");
    }

    /** Back to the page as the site published it. */
    void showOriginal() {
        if (cur == null) return;
        String o = cur.originalUrl;
        cur.originalUrl = null;
        if (o != null) cur.wv.loadUrl(o); else toast("مفيش أصل محفوظ");
    }

    /** A translated page that came back untranslated says so instead of pretending it worked. */
    void checkTranslationLanded(Tab t) {
        if (t == null || t.dead) return;
        try {
            t.wv.evaluateJavascript("(function(){try{var b=document.body?document.body.innerText:'';"
                + "var m=b.match(/[\\u0600-\\u06FF]/g);return (m?m.length:0)>40?'1':'0'}catch(e){return '0'}})()", v -> {
                boolean ok = v != null && v.contains("1");
                if (!ok && t == cur && trBar != null) {
                    trBar.setText("الصفحة دي مش قابلة للترجمة من جوجل • اضغط لعرض الأصل");
                    trBar.setVisibility(View.VISIBLE);
                }
            });
        } catch (Throwable ignored) {}
    }

    void setAutoTranslate(String host, boolean on) {
        if (host == null || host.isEmpty()) return;
        if (on) autoTranslate.add(host); else autoTranslate.remove(host);
        store.sp.edit().putStringSet("autoTranslate", new HashSet<>(autoTranslate)).apply();
    }

    void savePdf() {
        if (cur == null || cur.url == null || !cur.url.startsWith("http")) { toast("افتح صفحة الأول"); return; }
        try {
            android.print.PrintManager pm = (android.print.PrintManager) getSystemService(Context.PRINT_SERVICE);
            String name = (cur.title == null || cur.title.isEmpty() ? "page" : cur.title.replaceAll("[^\\p{L}\\p{N} _-]", ""));
            pm.print(name, cur.wv.createPrintDocumentAdapter(name), new android.print.PrintAttributes.Builder().build());
        } catch (Throwable e) { toast("تعذر حفظ الصفحة"); }
    }

    static final String[] WALL_KEYS = {"", "sunset", "night", "bokeh", "custom"};
    static final int REQ_WALL = 78;

    // ================= settings UI =================
    /** A scrolling screen that comes back to where it was after a toggle rebuilds it. */
    ScrollView scroller() {
        ScrollView sv = new ScrollView(this);
        sv.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        final int y = overlayScrollY;
        sv.setOnScrollChangeListener((v, x0, y0, x1, y1) -> overlayScrollY = y1);
        sv.post(() -> sv.scrollTo(0, y));
        return sv;
    }

    LinearLayout group(LinearLayout parent) {
        LinearLayout g = new LinearLayout(this);
        g.setOrientation(LinearLayout.VERTICAL);
        g.setBackground(Ds.glass(this, 24));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(dp(16), dp(4), dp(16), dp(4));
        parent.addView(g, lp);
        return g;
    }

    void addTo(LinearLayout g, View v) {
        if (g.getChildCount() > 0) {
            View d = divider();
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, 1); lp.setMargins(dp(60), 0, dp(16), 0);
            g.addView(d, lp);
        }
        g.addView(v);
    }

    /** Flat palette toggle: rounded track plus round thumb. Drawn by hand so it always matches the palette. */
    /**
     * The switch. The thumb travels and the track fades between the two colours instead of
     * jumping, so touching it reads as a state change rather than a dead control.
     */
    static class Tog extends android.widget.CompoundButton {
        float pos;
        android.animation.ValueAnimator anim;
        Tog(Context c, boolean on) { super(c); pos = on ? 1f : 0f; setChecked(on); }
        @Override public void setChecked(boolean checked) {
            boolean changed = isChecked() != checked;
            super.setChecked(checked);
            if (changed) glideTo(checked ? 1f : 0f);
        }
        void glideTo(float target) {
            if (anim != null) anim.cancel();
            anim = android.animation.ValueAnimator.ofFloat(pos, target);
            anim.setDuration(170);
            anim.setInterpolator(new android.view.animation.DecelerateInterpolator());
            anim.addUpdateListener(a -> { pos = (float) a.getAnimatedValue(); invalidate(); });
            anim.start();
        }
        @Override public boolean onTouchEvent(android.view.MotionEvent e) {
            int a = e.getActionMasked();
            if (a == android.view.MotionEvent.ACTION_DOWN) animate().scaleX(0.9f).scaleY(0.9f).setDuration(90).start();
            else if (a == android.view.MotionEvent.ACTION_UP || a == android.view.MotionEvent.ACTION_CANCEL) animate().scaleX(1f).scaleY(1f).setDuration(130).start();
            return super.onTouchEvent(e);
        }
        @Override protected void onMeasure(int wSpec, int hSpec) { setMeasuredDimension(Ds.dp(getContext(), 46), Ds.dp(getContext(), 28)); }
        @Override protected void onDraw(android.graphics.Canvas cv) {
            Context c = getContext();
            float h = Ds.dp(c, 26), w = Ds.dp(c, 46), top = (getHeight() - h) / 2f, r = h / 2f;
            boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
            int off = Ds.night() ? 0x33FFFFFF : 0x33000000;
            int track = (Integer) new android.animation.ArgbEvaluator().evaluate(pos, off, Ds.primary());
            android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            p.setColor(track);
            cv.drawRoundRect(0, top, w, top + h, r, r, p);
            float d = h - Ds.dp(c, 8);
            float cxOn = rtl ? r : w - r, cxOff = rtl ? w - r : r;
            float cx = cxOff + (cxOn - cxOff) * pos;
            p.setColor(pos > 0.5f ? 0xFFFFFFFF : (Ds.night() ? 0xFF9AA6B4 : 0xFFFFFFFF));
            cv.drawCircle(cx, top + h / 2f, d / 2f, p);
        }
    }

    android.widget.CompoundButton mkSwitch(boolean on) { return new Tog(this, on); }

    /** Which screen is open, so a toggle can refresh its own labels once the thumb has moved. */
    Runnable overlayRefresh;
    int overlayScrollY;

    View switchRow(int icon, String title, String sub, boolean on, final android.widget.CompoundButton.OnCheckedChangeListener l) {
        LinearLayout r = (LinearLayout) row(icon, title, sub, null);
        final android.widget.CompoundButton sw = mkSwitch(on);
        r.addView(sw);
        r.setOnClickListener(v -> sw.toggle());
        sw.setOnCheckedChangeListener((b, checked) -> {
            l.onCheckedChanged(b, checked);
            // the subtitle is part of the state: rebuild the screen once the thumb lands
            final Runnable refresh = overlayRefresh;
            if (refresh != null) new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(refresh, 210);
        });
        return r;
    }

    void choice(String title, String[] names, int sel, final android.content.DialogInterface.OnClickListener l) {
        dlg().setTitle(title).setSingleChoiceItems(names, sel, (d, w) -> { d.dismiss(); l.onClick(d, w); }).show();
    }

    void textInput(String title, String hint, String cur0, final java.util.function.Consumer<String> done) {
        final EditText e = new EditText(this);
        e.setText(cur0); e.setHint(hint); e.setSingleLine(true); e.setTypeface(Ds.reg);
        e.setTextDirection(View.TEXT_DIRECTION_LTR);
        e.setTextColor(Ds.night() ? Ds.text() : Ds.text());
        FrameLayout f = new FrameLayout(this); f.setPadding(dp(20), dp(8), dp(20), 0); f.addView(e);
        dlg().setTitle(title).setView(f).setPositiveButton("حفظ", (d, w) -> done.accept(e.getText().toString().trim())).setNegativeButton("إلغاء", null).show();
    }

    View settingsView() {
        final LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(0, 0, 0, dp(24));
        final String[] themes = {"حسب النظام", "فاتح", "داكن"};
        final int[] zooms = {80, 90, 100, 115, 130, 150, 200};
        final String[] zoomNames = {"صغير جدا (80%)", "صغير (90%)", "عادي (100%)", "كبير (115%)", "كبير جدا (130%)", "ضخم (150%)", "أضخم (200%)"};
        final String[] uas = {"تلقائي", "كروم أندرويد", "آيفون سفاري", "مخصص"};
        // -------- look
        col.addView(sectionLabel("الشكل والتخصيص"));
        LinearLayout lg = group(col);
        final String[] wallNames = {"بدون خلفية", "غروب المانجو", "ليل استوائي", "أوراق مضيئة", "صورة من جهازك"};
        int wi = 0; for (int i = 0; i < WALL_KEYS.length; i++) if (WALL_KEYS[i].equals(store.sp.getString("wall", ""))) wi = i;
        addTo(lg, row(R.drawable.ic_movie, "خلفية الصفحة الرئيسية", wallNames[wi], v -> choice("خلفية الصفحة الرئيسية", wallNames, Math.max(0, java.util.Arrays.asList(WALL_KEYS).indexOf(store.sp.getString("wall", ""))), (d, w) -> {
            if (w == 4) { Intent in = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"); try { startActivityForResult(in, REQ_WALL); } catch (Exception e) { toast("مفيش تطبيق صور"); } }
            else { store.sp.edit().putString("wall", WALL_KEYS[w]).apply(); restyle(); } })));
        addTo(lg, switchRow(R.drawable.ic_tab, "اختصارات دائرية", "لو اتقفلت تبقى مربعات بحواف مدورة", Ds.tileCircle, (b, on) -> { store.setFlag("tile_circle", on); restyle(); }));
        addTo(lg, switchRow(R.drawable.ic_more, "القائمة كشبكة أيقونات", "لو اتقفلت تبقى قائمة عادية", Ds.menuGrid, (b, on) -> { store.setFlag("menu_grid", on); restyle(); }));
        addTo(lg, switchRow(R.drawable.ic_find, "خط النظام بدل IBM Plex", store.flag("sysfont", false) ? "خط النظام (Roboto)" : "IBM Plex Sans Arabic", store.flag("sysfont", false), (b, on) -> { store.setFlag("sysfont", on); restyle(); }));
        final String[] pdNames = {"حسب المظهر", "دايما شغال", "متوقف"};
        addTo(lg, row(R.drawable.ic_dark, "الوضع الليلي للصفحات", pdNames[store.sp.getInt("pagedark", 0)], v -> choice("الوضع الليلي للصفحات", pdNames, store.sp.getInt("pagedark", 0), (d, w) -> { store.sp.edit().putInt("pagedark", w).apply(); for (Tab t : tabs) applyWebTheme(t.wv); showSettings(); })));
        final String[] tl = {"ar", "en", "fr", "de", "es", "tr"}, tn = {"العربية", "English", "Français", "Deutsch", "Español", "Türkçe"};
        int ti = java.util.Arrays.asList(tl).indexOf(store.sp.getString("tlang", "ar")); final int tsel = Math.max(0, ti);
        addTo(lg, row(R.drawable.ic_translate, "لغة ترجمة الصفحات", tn[tsel] + " • الترجمة بتمر على خدمة جوجل", v -> choice("لغة الترجمة", tn, tsel, (d, w) -> { store.sp.edit().putString("tlang", tl[w]).apply(); showSettings(); })));
        // -------- general
        col.addView(sectionLabel("عام"));
        LinearLayout g = group(col);
        addTo(g, row(R.drawable.ic_search, "محرك البحث", ENGINES[engine][0], v -> {
            String[] n = new String[ENGINES.length];
            for (int i = 0; i < n.length; i++) n[i] = ENGINES[i][0];
            choice("محرك البحث", n, engine, (d, w) -> { engine = w; store.sp.edit().putInt("engine", w).apply(); if (cur != null && HOME.equals(cur.url)) refreshNtp(); showSettings(); });
        }));
        addTo(g, row(R.drawable.ic_dark, "المظهر", themes[theme], v -> choice("المظهر", themes, theme, (d, w) -> { applyThemeSetting(w); showSettings(); })));
        String hp = store.sp.getString("home", "");
        addTo(g, row(R.drawable.ic_home, "الصفحة الرئيسية", hp.isEmpty() ? "صفحة كومانجو الافتراضية" : hp, v ->
            textInput("الصفحة الرئيسية", "https://  (سيبها فاضية للصفحة الافتراضية)", store.sp.getString("home", ""), s -> {
                if (!s.isEmpty()) s = UrlUtil.normalize(s, ENGINES[engine][1], ENGINES[engine][2]);
                store.sp.edit().putString("home", s).apply(); showSettings(); })));
        int zi = 2; for (int i = 0; i < zooms.length; i++) if (zooms[i] == store.sp.getInt("zoom", 100)) zi = i;
        final int zsel = zi;
        addTo(g, row(R.drawable.ic_find, "حجم الخط في الصفحات", zoomNames[zi], v -> choice("حجم الخط", zoomNames, zsel, (d, w) -> {
            store.sp.edit().putInt("zoom", zooms[w]).apply(); applyAllWebSettings(false); showSettings(); })));
        // -------- browsing
        col.addView(sectionLabel("التصفح"));
        g = group(col);
        addTo(g, switchRow(R.drawable.ic_desktop, "وضع الكمبيوتر", "يطلب النسخة الكاملة من المواقع", desktop, (b, on) -> setDesktop(on)));
        addTo(g, switchRow(R.drawable.ic_tab, "استعادة التبويبات", "يرجع يفتح تبويباتك لما تفتح المتصفح تاني", store.flag("restore", true), (b, on) -> { store.setFlag("restore", on); if (!on) store.save("session", new ArrayList<String[]>()); }));
        addTo(g, row(R.drawable.ic_settings, "معرّف المتصفح (User Agent)", desktop ? "وضع الكمبيوتر شغال" : uas[store.sp.getInt("ua", 0)], v -> choice("معرّف المتصفح", uas, store.sp.getInt("ua", 0), (d, w) -> {
            store.sp.edit().putInt("ua", w).apply();
            if (w == 3) textInput("User Agent مخصص", "Mozilla/5.0 ...", store.sp.getString("ua_custom", ""), s -> { store.sp.edit().putString("ua_custom", s).apply(); applyAllWebSettings(true); showSettings(); });
            else { applyAllWebSettings(true); showSettings(); } })));
        addTo(g, switchRow(R.drawable.ic_tab, "JavaScript", "لو اتقفل أغلب المواقع مش هتشتغل", store.flag("js", true), (b, on) -> { store.setFlag("js", on); applyAllWebSettings(true); reloadCurrent(); }));
        addTo(g, switchRow(R.drawable.ic_close, "منع النوافذ المنبثقة", "يمنع المواقع من فتح نوافذ لوحدها", store.flag("popups_block", true), (b, on) -> { store.setFlag("popups_block", on); applyAllWebSettings(false); }));
        addTo(g, switchRow(R.drawable.ic_lock, "التصفح الآمن", "تحذير من المواقع الخبيثة (Google Safe Browsing)", store.flag("safe", true), (b, on) -> { store.setFlag("safe", on); applyAllWebSettings(false); }));
        // -------- privacy
        col.addView(sectionLabel("الخصوصية"));
        g = group(col);
        addTo(g, switchRow(R.drawable.ic_history, "الكوكيز", "لو اتقفلت مش هتقدر تسجل دخول في أغلب المواقع", store.flag("cookies", true), (b, on) -> { store.setFlag("cookies", on); applyAllWebSettings(true); reloadCurrent(); }));
        addTo(g, switchRow(R.drawable.ic_incognito, "كوكيز الأطراف الخارجية", "أغلبها للتتبع. قفلها أأمن", store.flag("cookies3", true), (b, on) -> { store.setFlag("cookies3", on); applyAllWebSettings(true); }));
        addTo(g, row(R.drawable.ic_lock, "أذونات المواقع", "الموقع والكاميرا والميكروفون لكل موقع", v -> showSitePerms()));
        addTo(g, row(R.drawable.ic_delete, "مسح بيانات التصفح", "اختار النوع: السجل، الكوكيز، الكاش...", v -> clearDataDialog()));
        // -------- shields
        col.addView(sectionLabel("الدروع"));
        g = group(col);
        addTo(g, switchRow(R.drawable.ic_shield, "حظر الإعلانات والتتبع", (AdBlock.size() + ContentFilter.networkRules) + " قاعدة حظر • " + ContentFilter.cosmeticRules + " قاعدة إخفاء • تم حظر " + blockedCount + " طلب", adblock, (b, on) -> {
            adblock = on; store.setFlag("adblock", on); reinstallAll(); refreshShield(); if (cur != null && !HOME.equals(cur.url)) cur.wv.reload(); }));
        addTo(g, switchRow(R.drawable.ic_shield, "قائمة EasyList", "إعلانات المواقع (إعادة تحميل القوائم لحظات)", store.flag("l_easylist", true), (b, on) -> { store.setFlag("l_easylist", on); reloadLists(); }));
        addTo(g, switchRow(R.drawable.ic_shield, "قائمة EasyPrivacy", "متتبعات وتحليلات", store.flag("l_privacy", true), (b, on) -> { store.setFlag("l_privacy", on); reloadLists(); }));
        addTo(g, switchRow(R.drawable.ic_shield, "قائمة النطاقات", "أكثر من 3500 نطاق إعلانات ومتتبعات", store.flag("l_hosts", true), (b, on) -> { store.setFlag("l_hosts", on); AdBlock.hostsOn = on; }));
        String host = cur == null ? "" : hostOf(cur.url);
        addTo(g, switchRow(R.drawable.ic_lock, "الدروع للموقع الحالي", host.isEmpty() ? "افتح موقع الأول" : host, !shieldsOff.contains(host) && !host.isEmpty(), (b, on) -> { if (!host.isEmpty() && on == shieldsOff.contains(host)) toggleShields(); }));
        addTo(g, row(R.drawable.ic_bookmark, "مواقع مستثناة من الحظر", shieldsOff.isEmpty() ? "ولا موقع" : shieldsOff.size() + " موقع", v -> showAllowList()));
        addTo(g, switchRow(R.drawable.ic_movie, "إخفاء الريلز والشورتس", "يخفي Reels وShorts في يوتيوب وفيسبوك وإنستجرام", noReels, (b, on) -> { noReels = on; store.setFlag("noreels", on); reinstallAll(); if (cur != null && !HOME.equals(cur.url)) cur.wv.reload(); }));
        addTo(g, row(R.drawable.ic_home, "نسخة يوتيوب", ytVersion == 1 ? "تطبيق: شاشة كاملة بدون شريط المتصفح" : "متصفح: يوتيوب بشريط المتصفح",
            v -> choice("نسخة يوتيوب", new String[]{"تطبيق (شاشة كاملة)", "متصفح (بشريط المتصفح)"}, ytVersion == 1 ? 0 : 1,
                (d, w) -> { setYtVersion(w == 0 ? 1 : 0); showSettings(); })));
        addTo(g, row(R.drawable.ic_shield, "قواعد يوتيوب", Rules.summary(), v -> rulesDialog()));
        addTo(g, row(R.drawable.ic_shield, "تحديث قوائم الحظر", Lists.summary(), v -> listsDialog()));
        addTo(g, switchRow(R.drawable.ic_search, "اقتراحات متجر apk3rade", "يقترح تطبيقات المتجر وأنت تكتب. البحث على الجهاز ولا يُرسل أي نص", store.flag("store_suggest", true), (b, on) -> { store.setFlag("store_suggest", on); if (on) StoreIndex.load(getApplicationContext()); }));
        // -------- extensions
        col.addView(sectionLabel("الإضافات"));
        g = group(col);
        int en = 0; for (Ext.Info i : ext.items.values()) if (i.enabled) en++;
        addTo(g, row(R.drawable.ic_add, "الإضافات", ext.items.isEmpty() ? "ولا إضافة مثبتة" : en + " شغالة من " + ext.items.size(), v -> showExtensions()));
        // -------- downloads
        col.addView(sectionLabel("التحميلات"));
        g = group(col);
        addTo(g, row(R.drawable.ic_download, "التحميلات", "عرض الملفات المحملة", v -> showDownloads()));
        String fd = store.sp.getString("dlfolder", "");
        addTo(g, row(R.drawable.ic_home, "مجلد التحميل", "Downloads/" + (fd.isEmpty() ? "" : fd), v -> textInput("اسم المجلد داخل Downloads", "Comango  (فاضي = Downloads مباشرة)", store.sp.getString("dlfolder", ""), s -> {
            store.sp.edit().putString("dlfolder", s.replaceAll("[^\\p{L}\\p{N} _-]", "")).apply(); showSettings(); })));
        addTo(g, switchRow(R.drawable.ic_download, "التحميل على الواي فاي فقط", "الملفات العادية. بدون استهلاك باقة الموبايل", store.flag("wifionly", false), (b, on) -> store.setFlag("wifionly", on)));
        // -------- playback
        col.addView(sectionLabel("التشغيل"));
        g = group(col);
        addTo(g, switchRow(R.drawable.ic_movie, "الصوت في الخلفية", bgAudio ? "شغال: الصوت بيكمّل والشاشة مقفولة" : "مقفول: الصوت بيقف لما تسيب التطبيق", bgAudio, (b, on) -> {
            bgAudio = on; store.setFlag("bg_audio", on);
            if (on) ui.post(mediaPoll); else { ui.removeCallbacks(mediaPoll); stopPlayback(); }
        }));
        addTo(g, row(R.drawable.ic_movie, "سرعة التشغيل", speed == 1f ? "السرعة العادية" : speedLabel(), v -> speedDialog()));
        addTo(g, row(R.drawable.ic_tab, "صورة داخل صورة", canPip() ? "الفيديو يكمّل في نافذة صغيرة" : "مش متاحة على الجهاز ده", v -> enterPip()));
        // -------- app
        col.addView(sectionLabel("التطبيق"));
        g = group(col);
        addTo(g, row(R.drawable.ic_home, "المتصفح الافتراضي", isDefaultBrowser() ? "كومانجو هو المتصفح الافتراضي" : "اضغط لتعيين كومانجو كمتصفح افتراضي", v -> openDefaultBrowserSettings()));
        addTo(g, row(R.drawable.ic_wolf, "عن كومانجو", "الإصدار " + versionName() + " • التراخيص", v -> showAbout()));
        ScrollView sv = scroller();
        sv.addView(col);
        return sv;
    }

    void showSettings() {
        LinearLayout box = openOverlay("الإعدادات");
        overlayRefresh = this::showSettings;
        View v;
        try {
            v = settingsView();
        } catch (Throwable t) {
            // A settings screen that fails to build used to come up empty with no explanation.
            // Now it says what broke and where, so a phone that fails can be diagnosed.
            android.util.Log.e("comango", "settings failed to build", t);
            box.addView(errorPanel("الإعدادات", t), new LinearLayout.LayoutParams(-1, 0, 1));
            return;
        }
        box.addView(v, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    /** What a screen shows instead of a blank page when it cannot be built. */
    View errorPanel(String where, Throwable t) {
        ScrollView sv = new ScrollView(this);
        sv.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(20), dp(24), dp(20), dp(24));
        col.addView(Ds.text(this, "حصلت مشكلة في فتح " + where, 17, Ds.text(), true));
        col.addView(Ds.text(this, "ابعت صورة الشاشة دي وهنعرف سبب المشكلة بالظبط.", 13, Ds.muted(), false));
        TextView box = Ds.text(this, String.valueOf(t) + "\n\n" + android.util.Log.getStackTraceString(t), 11, Ds.muted(), false);
        box.setTextIsSelectable(true);
        box.setPadding(0, dp(16), 0, 0);
        col.addView(box);
        sv.addView(col);
        return sv;
    }

    boolean isDefaultBrowser() {
        try {
            if (Build.VERSION.SDK_INT >= 29) { android.app.role.RoleManager rm = (android.app.role.RoleManager) getSystemService(Context.ROLE_SERVICE); return rm != null && rm.isRoleHeld(android.app.role.RoleManager.ROLE_BROWSER); }
        } catch (Throwable ignored) {}
        return false;
    }

    void openDefaultBrowserSettings() {
        try { startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)); }
        catch (Exception e) { try { startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS)); } catch (Exception ignored) {} }
    }

    void reloadLists() {
        List<String> f = new ArrayList<>();
        if (store.flag("l_easylist", true)) f.add("easylist.txt");
        if (store.flag("l_privacy", true)) f.add("easyprivacy.txt");
        ContentFilter.load(this, f.toArray(new String[0]), () -> runOnUiThread(() -> { reinstallAll(); if (overlay != null && ntp == null) { /* settings stay open */ } }));
    }

    /** The version the package actually carries, so the about screen cannot drift from the build. */
    String versionName() {
        try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Throwable t) { return ""; }
    }

    View aboutView() {
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout head = new LinearLayout(this); head.setGravity(Gravity.CENTER); head.setPadding(0, dp(18), 0, 0);
        ImageView mark = new ImageView(this); mark.setImageResource(R.drawable.ic_wolf); mark.setColorFilter(Ds.primary(), android.graphics.PorterDuff.Mode.SRC_IN);
        head.addView(mark, new LinearLayout.LayoutParams(dp(72), dp(72)));
        box.addView(head, new LinearLayout.LayoutParams(-1, -2));
        TextView nm = Ds.text(this, "كومانجو", 20, Ds.text(), true); nm.setGravity(Gravity.CENTER); nm.setPadding(0, dp(8), 0, 0);
        box.addView(nm);
        TextView tv = Ds.text(this, "الإصدار " + versionName() + "\nمتصفح مبني على Android WebView بدون إعلانات داخل التطبيق.\n\nالتراخيص:\n• كومانجو: GPLv3\n• EasyList وEasyPrivacy: GPLv3+ / CC BY-SA 3.0\n• قائمة النطاقات: Yoyo ad servers\n• تحميل الفيديو: youtubedl-android وyt-dlp وFFmpeg (GPLv3 / Unlicense)\n• الخط: IBM Plex Sans Arabic (OFL)\n• androidx.webkit: Apache 2.0\n\nالكود المصدري الكامل متاح مجانًا عند الطلب من صفحة التواصل على موقعنا، والعرض ساري ٣ سنوات من تاريخ الإصدار.", 14, Ds.night() ? Ds.text() : Ds.text(), false);
        tv.setPadding(dp(24), dp(12), dp(24), dp(24));
        box.addView(tv);
        ScrollView sv = new ScrollView(this); sv.addView(box);
        return sv;
    }

    void showAbout() {
        dlg().setTitle("عن كومانجو").setView(aboutView()).setPositiveButton("تمام", null).show();
    }

    void clearDataDialog() {
        final String[] names = {"سجل التصفح", "الكوكيز", "الكاش", "بيانات المواقع المحفوظة", "بيانات النماذج", "أذونات المواقع"};
        final boolean[] on = {true, true, true, false, false, false};
        dlg().setTitle("مسح بيانات التصفح").setMultiChoiceItems(names, on, (d, i, c) -> on[i] = c)
            .setPositiveButton("مسح", (d, w) -> {
                if (on[0]) store.save("history", new ArrayList<>());
                if (on[1]) CookieManager.getInstance().removeAllCookies(null);
                if (on[2]) for (Tab t : tabs) t.wv.clearCache(true);
                if (on[3]) WebStorage.getInstance().deleteAllData();
                if (on[4]) { for (Tab t : tabs) t.wv.clearFormData(); android.webkit.WebViewDatabase.getInstance(this).clearFormData(); }
                if (on[5]) { android.content.SharedPreferences.Editor e = store.sp.edit(); for (String k : new ArrayList<>(store.sp.getAll().keySet())) if (k.startsWith("perm_")) e.remove(k); e.apply(); }
                toast("تم المسح");
            }).setNegativeButton("إلغاء", null).show();
    }

    void showSitePerms() {
        LinearLayout box = openOverlay("أذونات المواقع"); overlayBack = this::showSettings;
        ScrollView sv = new ScrollView(this);
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout g = group(col);
        TreeMap<String, String> m = new TreeMap<>();
        for (Map.Entry<String, ?> e : store.sp.getAll().entrySet()) if (e.getKey().startsWith("perm_")) m.put(e.getKey(), String.valueOf(e.getValue()));
        if (m.isEmpty()) { TextView t = Ds.text(this, "لسه مفيش موقع طلب إذن. لما موقع يطلب الموقع أو الكاميرا أو الميكروفون هتلاقي اختيارك هنا.", 14, Ds.muted(), false); t.setPadding(dp(20), dp(20), dp(20), dp(20)); g.addView(t); }
        for (final Map.Entry<String, String> e : m.entrySet()) {
            String k = e.getKey().substring(5); int u = k.lastIndexOf('_');
            String host = k.substring(0, u), type = k.substring(u + 1);
            addTo(g, row(type.equals("loc") ? R.drawable.ic_search : type.equals("cam") ? R.drawable.ic_movie : R.drawable.ic_find, host, permLabel(type) + ": " + (e.getValue().equals("1") ? "مسموح" : "مرفوض") + "  (اضغط للحذف)", v -> { store.sp.edit().remove(e.getKey()).apply(); showSitePerms(); }));
        }
        sv.addView(col);
        box.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    void showAllowList() {
        LinearLayout box = openOverlay("مواقع مستثناة من الحظر"); overlayBack = this::showSettings;
        ScrollView sv = new ScrollView(this);
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout g = group(col);
        if (shieldsOff.isEmpty()) { TextView t = Ds.text(this, "ولا موقع. ادخل الموقع واقفل الدروع من الإعدادات وهيظهر هنا.", 14, Ds.muted(), false); t.setPadding(dp(20), dp(20), dp(20), dp(20)); g.addView(t); }
        for (final String h : new TreeSet<>(shieldsOff)) addTo(g, row(R.drawable.ic_lock, h, "اضغط لإرجاع الدروع", v -> { shieldsOff.remove(h); store.sp.edit().putStringSet("shieldsOff", new HashSet<>(shieldsOff)).apply(); reinstallAll(); showAllowList(); }));
        LinearLayout g2 = group(col);
        addTo(g2, row(R.drawable.ic_add, "إضافة موقع", "اكتب النطاق مثل example.com", v -> textInput("إضافة موقع", "example.com", "", s -> {
            String h = hostOf(s.contains("://") ? s : "https://" + s); if (h.isEmpty()) return;
            shieldsOff.add(h); store.sp.edit().putStringSet("shieldsOff", new HashSet<>(shieldsOff)).apply(); reinstallAll(); showAllowList(); })));
        sv.addView(col);
        box.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    // ================= extensions UI =================
    static final int REQ_EXT = 77;

    void showExtensions() {
        LinearLayout box = openOverlay("الإضافات"); overlayBack = this::showSettings;
        ScrollView sv = new ScrollView(this);
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL); col.setPadding(0, 0, 0, dp(24));
        LinearLayout g = group(col);
        if (ext.items.isEmpty()) { TextView t = Ds.text(this, "مفيش إضافات لسه. ثبّت إضافة من المتجر أو من ملف .cgx.", 14, Ds.muted(), false); t.setPadding(dp(20), dp(20), dp(20), dp(20)); g.addView(t); }
        for (final Ext.Info i : ext.items.values()) {
            LinearLayout r = (LinearLayout) row(R.drawable.ic_wolf, i.display() + "  " + i.version, (i.signed ? "موقّعة" : "غير موقّعة") + " • " + (i.siteMode == 1 ? "كل المواقع" : i.siteMode == 2 ? (i.sites.isEmpty() ? "مواقع تحددها (لسه فاضية)" : i.sites.size() + " موقع") : "المواقع المعلنة"), v -> showExtension(i));
            Bitmap ic = ext.icon(i);
            if (ic != null && r.getChildAt(0) instanceof ImageView) {
                ImageView iv = (ImageView) r.getChildAt(0);
                iv.clearColorFilter(); iv.setPadding(0, 0, 0, 0);
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                iv.setImageBitmap(ic);
                iv.setBackground(Ds.round(Ds.field(), 9, this));
                iv.setClipToOutline(true); iv.setOutlineProvider(roundOutline(9));
                iv.getLayoutParams().width = dp(36); iv.getLayoutParams().height = dp(36);
            }
            final android.widget.CompoundButton sw = mkSwitch(i.enabled);
            sw.setOnCheckedChangeListener((b, on) -> { ext.setEnabled(i, on); reinstallAll(); });
            r.addView(sw);
            addTo(g, r);
        }
        LinearLayout g2 = group(col);
        addTo(g2, row(R.drawable.ic_download, "تثبيت من ملف", "اختار ملف .cgx من الجهاز", v -> {
            Intent in = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
            try { startActivityForResult(in, REQ_EXT); } catch (Exception e) { toast("مفيش تطبيق ملفات"); } }));
        addTo(g2, row(R.drawable.ic_search, "متجر الإضافات", "افتح المتجر وحمّل ملف .cgx وهيتثبت بتأكيدك", v -> { closeOverlay(); newTab("https://apk3rade.mangoad.online", false); }));
        addTo(g2, switchRow(R.drawable.ic_settings, "وضع المطور", "السماح بإضافات غير موقّعة. للمطورين فقط", ext.devMode(), (b, on) -> store.setFlag("ext_dev", on)));
        addTo(g2, switchRow(R.drawable.ic_incognito, "تشغيل الإضافات في التصفح الخفي", "الإضافات بتتوقف في التبويبات الخفية افتراضيا", ext.inIncognito(), (b, on) -> { store.setFlag("ext_incog", on); reinstallAll(); }));
        sv.addView(col);
        box.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    void showExtension(final Ext.Info i) {
        LinearLayout box = openOverlay(i.display()); overlayBack = this::showExtensions;
        ScrollView sv = new ScrollView(this);
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL); col.setPadding(0, 0, 0, dp(24));
        LinearLayout g = group(col);
        addTo(g, switchRow(R.drawable.ic_check, "مفعّلة", i.description.isEmpty() ? i.id : i.description, i.enabled, (b, on) -> { ext.setEnabled(i, on); reinstallAll(); }));
        addTo(g, row(R.drawable.ic_settings, "المطوّر والإصدار", (i.author.isEmpty() ? "غير معروف" : i.author) + " • " + i.version + " • " + (i.signed ? "موقّعة من المتجر" : "غير موقّعة"), null));
        col.addView(sectionLabel("الوصول للمواقع"));
        g = group(col);
        StringBuilder ms = new StringBuilder(); for (String p : i.matches) ms.append(ms.length() > 0 ? "\n" : "").append(p);
        addTo(g, row(R.drawable.ic_lock, "المواقع اللي طلبتها الإضافة", ms.toString(), null));
        String[] modes = {"المواقع المعلنة فقط", "كل المواقع", "مواقع أحددها فقط"};
        addTo(g, row(R.drawable.ic_shield, "مسموح لها تشتغل على", modes[i.siteMode] + (i.broad && i.siteMode != 1 ? " (طلبت كل المواقع: محتاجة إذنك)" : ""), v -> {
            String[] n = i.broad ? new String[]{"كل المواقع", "مواقع أحددها فقط"} : modes;
            int[] map = i.broad ? new int[]{1, 2} : new int[]{0, 1, 2};
            int sel = 0; for (int k = 0; k < map.length; k++) if (map[k] == i.siteMode) sel = k;
            choice("الوصول للمواقع", n, sel, (d, w) -> { ext.setMode(i, map[w]); reinstallAll(); showExtension(i); });
        }));
        if (i.siteMode == 2) {
            for (final String h : new ArrayList<>(i.sites)) addTo(g, row(R.drawable.ic_close, h, "اضغط للإزالة", v -> { Set<String> s = new TreeSet<>(i.sites); s.remove(h); ext.setSites(i, s); reinstallAll(); showExtension(i); }));
            addTo(g, row(R.drawable.ic_add, "إضافة موقع", cur != null && !hostOf(cur.url).isEmpty() ? "الموقع الحالي: " + hostOf(cur.url) : "اكتب النطاق", v -> textInput("إضافة موقع", "example.com", cur != null ? hostOf(cur.url) : "", s -> {
                String h = hostOf(s.contains("://") ? s : "https://" + s); if (h.isEmpty()) return;
                Set<String> ss = new TreeSet<>(i.sites); ss.add(h); ext.setSites(i, ss); reinstallAll(); showExtension(i); })));
        }
        if (!i.settings.isEmpty()) {
            col.addView(sectionLabel("إعدادات الإضافة"));
            g = group(col);
            for (final Ext.Setting s : i.settings) {
                String val = i.values.get(s.key);
                if (s.type.equals("toggle")) addTo(g, switchRow(R.drawable.ic_settings, s.label, null, "true".equals(val), (b, on) -> { ext.setValue(i, s.key, on ? "true" : "false"); reinstallAll(); }));
                else if (s.type.equals("select")) addTo(g, row(R.drawable.ic_settings, s.label, val, v -> choice(s.label, s.options.toArray(new String[0]), Math.max(0, s.options.indexOf(val)), (d, w) -> { ext.setValue(i, s.key, s.options.get(w)); reinstallAll(); showExtension(i); })));
                else addTo(g, row(R.drawable.ic_settings, s.label, val.isEmpty() ? "فاضي" : val, v -> textInput(s.label, "", val, x -> { ext.setValue(i, s.key, x); reinstallAll(); showExtension(i); })));
            }
        }
        g = group(col);
        addTo(g, row(R.drawable.ic_delete, "حذف الإضافة", "يمسح الإضافة وإعداداتها", v -> dlg().setTitle("حذف " + i.display() + "؟").setPositiveButton("حذف", (d, w) -> { ext.uninstall(i); reinstallAll(); showExtensions(); }).setNegativeButton("إلغاء", null).show()));
        sv.addView(col);
        box.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_WALL && res == RESULT_OK && data != null && data.getData() != null) {
            try {
                android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options(); o.inSampleSize = 1;
                android.graphics.BitmapFactory.Options b0 = new android.graphics.BitmapFactory.Options(); b0.inJustDecodeBounds = true;
                try (java.io.InputStream in = getContentResolver().openInputStream(data.getData())) { android.graphics.BitmapFactory.decodeStream(in, null, b0); }
                while (b0.outHeight / o.inSampleSize > 2600) o.inSampleSize *= 2;
                Bitmap bm; try (java.io.InputStream in = getContentResolver().openInputStream(data.getData())) { bm = android.graphics.BitmapFactory.decodeStream(in, null, o); }
                try (java.io.FileOutputStream fo = new java.io.FileOutputStream(new java.io.File(getFilesDir(), "wall.jpg"))) { bm.compress(Bitmap.CompressFormat.JPEG, 85, fo); }
                wallKey = null; store.sp.edit().putString("wall", "custom").apply(); restyle();
            } catch (Throwable e) { toast("تعذر استخدام الصورة"); }
        }
        if (req == REQ_EXT && res == RESULT_OK && data != null && data.getData() != null) {
            try { installExt(getContentResolver().openInputStream(data.getData())); } catch (Exception e) { toast("تعذر قراءة الملف"); }
        }
    }

    void installExt(java.io.InputStream in) { installExt(in, null); }

    void installExt(java.io.InputStream in, byte[] sig) {
        try {
            Ext.Info i = ext.install(in, sig);
            ext.setEnabled(i, false);
            StringBuilder ms = new StringBuilder(); for (String p : i.matches) ms.append("\n• ").append(p);
            final Ext.Info fi = i;
            dlg().setTitle("تثبيت " + i.display())
                .setMessage((i.signed ? "موقّعة من المتجر." : "غير موقّعة (وضع المطور).") + "\nبتشتغل على:" + ms + (i.broad ? "\n\nطالبة كل المواقع: مش هتشتغل غير على المواقع اللي تسمح بيها." : ""))
                .setPositiveButton("تفعيل", (d, w) -> { ext.setEnabled(fi, true); reinstallAll(); toast("تم تفعيل الإضافة"); showExtensions(); })
                .setNegativeButton("مش دلوقتي", (d, w) -> showExtensions()).show();
        } catch (Ext.Bad b) { dlg().setTitle("تعذر التثبيت").setMessage(b.getMessage()).setPositiveButton("تمام", null).show(); }
        finally { try { in.close(); } catch (Exception ignored) {} }
    }

    /** Store item that ships a signed .cgx: install it without leaving the browser. */
    void installStoreExt(final StoreIndex.Item it) {
        final String name = it.name.isEmpty() ? it.nameEn : it.name;
        dlg().setTitle("تثبيت " + name)
            .setMessage((it.version.isEmpty() ? "" : "الإصدار " + it.version + "\n") + "هتتحمّل من المتجر وتتثبت كإضافة. لازم تكون موقّعة بمفتاح المتجر، وإلا مش هتتثبت.")
            .setPositiveButton("تثبيت", (d, w) -> downloadExt(it.cgx, name))
            .setNegativeButton("إلغاء", null).show();
    }

    /** Downloads a .cgx plus its detached signature and hands both to the installer. */
    void downloadExt(final String url, final String label) {
        if (url == null || !url.startsWith("https://")) { toast("التثبيت من روابط https فقط"); return; }
        toast("بنحمّل " + (label == null || label.isEmpty() ? "الإضافة" : label) + "...");
        new Thread(() -> {
            try {
                java.net.HttpURLConnection k = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
                k.setConnectTimeout(8000); k.setReadTimeout(15000);
                k.setRequestProperty("User-Agent", "Comango/0.4 okhttp/4.12.0 (Android)");
                final byte[] b = Ext.read(k.getInputStream(), Ext.MAX_BYTES);
                byte[] sg = null;
                try {
                    int qi = url.indexOf('?'); String su = (qi < 0 ? url : url.substring(0, qi)) + ".sig";
                    java.net.HttpURLConnection k2 = (java.net.HttpURLConnection) new java.net.URL(su).openConnection();
                    k2.setConnectTimeout(8000); k2.setReadTimeout(8000);
                    if (k2.getResponseCode() == 200) sg = Ext.read(k2.getInputStream(), 1024);
                } catch (Throwable ignored) {}
                final byte[] fsg = sg;
                runOnUiThread(() -> installExt(new java.io.ByteArrayInputStream(b), fsg));
            } catch (Throwable e) { runOnUiThread(() -> toast("تعذر تحميل الإضافة")); }
        }).start();
    }

    void offerExtDownload(final String url) {
        if (!url.startsWith("https://")) { toast("التثبيت من روابط https فقط"); return; }
        dlg().setTitle("تثبيت إضافة").setMessage("تحميل الإضافة من " + hostOf(url) + " وتثبيتها؟").setPositiveButton("تحميل", (d, w) -> new Thread(() -> {
            try {
                java.net.HttpURLConnection k = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
                k.setConnectTimeout(8000); k.setReadTimeout(8000);
                final byte[] b = Ext.read(k.getInputStream(), Ext.MAX_BYTES);
                byte[] sg = null;
                try { // detached signature next to the package: <url path>.sig
                    int qi = url.indexOf('?'); String su = (qi < 0 ? url : url.substring(0, qi)) + ".sig";
                    java.net.HttpURLConnection k2 = (java.net.HttpURLConnection) new java.net.URL(su).openConnection(); k2.setConnectTimeout(8000); k2.setReadTimeout(8000);
                    if (k2.getResponseCode() == 200) sg = Ext.read(k2.getInputStream(), 1024);
                } catch (Throwable ignored) {}
                final byte[] fsg = sg;
                runOnUiThread(() -> installExt(new java.io.ByteArrayInputStream(b), fsg));
            } catch (Throwable e) { runOnUiThread(() -> toast("تعذر تحميل الإضافة")); }
        }).start()).setNegativeButton("إلغاء", null).show();
    }

    void share() {
        if (cur == null || cur.url == null || !cur.url.startsWith("http")) { toast("افتح صفحة الأول"); return; }
        shareUrl(cur.url);
    }

    void shareUrl(String url) {
        Intent i = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, url);
        startActivity(Intent.createChooser(i, "مشاركة الرابط"));
    }

    void copyText(String s) {
        try { ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("comango", s)); } catch (Throwable ignored) {}
    }

    String uaNow() { return cur != null && cur.wv.getSettings().getUserAgentString() != null ? cur.wv.getSettings().getUserAgentString() : ""; }

    /** Long press on a link: open it here, open it hidden, copy it, share it, or download it. */
    void linkMenu(final String url) {
        LinearLayout box = openOverlay("الرابط");
        ScrollView sv = new ScrollView(this);
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL); col.setPadding(0, 0, 0, dp(24));
        LinearLayout g = group(col);
        addTo(g, urlRow(R.drawable.ic_add, "فتح في تبويب جديد", url, v -> { closeOverlay(); newTab(url, false); }));
        addTo(g, row(R.drawable.ic_incognito, "فتح في تبويب خفي", "من غير سجل ولا كوكيز", v -> { closeOverlay(); newTab(url, true); }));
        addTo(g, row(R.drawable.ic_copy, "نسخ الرابط", null, v -> { copyText(url); toast("تم نسخ الرابط"); closeOverlay(); }));
        addTo(g, row(R.drawable.ic_share, "مشاركة الرابط", null, v -> { closeOverlay(); shareUrl(url); }));
        addTo(g, row(R.drawable.ic_download, "تحميل الرابط", "بمدير التحميل في الجهاز", v -> { closeOverlay(); download(url, uaNow(), null, null); }));
        sv.addView(col);
        box.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    /** Long press on an image: look at it, copy its address, or save it. */
    void imageMenu(final String url) {
        LinearLayout box = openOverlay("الصورة");
        ScrollView sv = new ScrollView(this);
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL); col.setPadding(0, 0, 0, dp(24));
        LinearLayout g = group(col);
        addTo(g, urlRow(R.drawable.ic_add, "فتح الصورة لوحدها", url, v -> { closeOverlay(); newTab(url, false); }));
        addTo(g, row(R.drawable.ic_copy, "نسخ رابط الصورة", null, v -> { copyText(url); toast("تم نسخ الرابط"); closeOverlay(); }));
        addTo(g, row(R.drawable.ic_download, "تحميل الصورة", null, v -> { closeOverlay(); download(url, uaNow(), null, null); }));
        sv.addView(col);
        box.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    void closeFind() { findBar.setVisibility(View.GONE); if (cur != null) cur.wv.clearMatches(); if (findCount != null) findCount.setText(""); }

    /** "3/17" in the find bar, or a plain no-results word; silent while the box is empty. */
    void setFindCount(int total, int index) {
        if (findCount == null) return;
        if (total <= 0) { findCount.setText(findBox == null || findBox.getText().length() == 0 ? "" : "مفيش"); return; }
        findCount.setText((index + 1) + "/" + total);
    }

    // ================= downloads (system DownloadManager for plain files) =================
    /** Entry point for every plain-file download. Asks for the permissions a real phone needs, then queues it. */
    void download(String url, String ua, String cd, String mime) {
        if (url == null) return;
        String low = url.toLowerCase(java.util.Locale.US);
        if (!low.startsWith("http://") && !low.startsWith("https://")) {
            toast(low.startsWith("data:") || low.startsWith("blob:")
                ? "النوع ده من الملفات مش بيتحمّل من المتصفح (data/blob). افتح الصفحة الأصلية وجرب تاني"
                : "التحميل من روابط الويب بس");
            return;
        }
        List<String> need = new ArrayList<>();
        // Android 13+ hides DownloadManager's notification without this, so the download looks like nothing happened
        if (Build.VERSION.SDK_INT >= 33) need.add(android.Manifest.permission.POST_NOTIFICATIONS);
        // Android 9 and older still need the write permission for a public Downloads file
        if (Build.VERSION.SDK_INT < 29) need.add(android.Manifest.permission.WRITE_EXTERNAL_STORAGE);
        final Runnable go = () -> enqueueDownload(url, ua, cd, mime);
        if (need.isEmpty()) go.run(); else needAndroidPerm(need.toArray(new String[0]), go, go);
    }

    /** Downloads/<folder>/<name> with -1, -2 … added, so downloading the same file twice cannot collide. */
    String downloadPath(String name) {
        return Dl.unique(store.sp.getString("dlfolder", ""), name, dlTaken(),
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS));
    }

    /** The names we already handed to DownloadManager, so a repeat download cannot collide. */
    java.util.Set<String> dlTaken() {
        java.util.Set<String> s = new java.util.HashSet<>();
        for (Dls.Rec r : Dls.parse(store.sp.getString("dlused", ""))) s.add(r.name);
        return s;
    }

    void rememberDownload(long id, String rel, String url) {
        List<Dls.Rec> recs = new ArrayList<>();
        recs.add(new Dls.Rec(id, rel, url));
        for (Dls.Rec r : Dls.parse(store.sp.getString("dlused", ""))) if (r.id != id && !r.name.equals(rel)) recs.add(r);
        store.sp.edit().putString("dlused", Dls.join(recs, 40)).putString("dlname_" + id, rel).apply();
    }

    /** Drops one record from the list, without touching the file itself. */
    void forgetDownload(long id) {
        List<Dls.Rec> keep = new ArrayList<>();
        for (Dls.Rec r : Dls.parse(store.sp.getString("dlused", ""))) if (r.id != id) keep.add(r);
        store.sp.edit().putString("dlused", Dls.join(keep, 40)).remove("dlname_" + id).apply();
    }

    /** True when the active connection is Wi-Fi. Anything unknown counts as Wi-Fi so we never warn wrongly. */
    boolean onWifi() {
        try {
            android.net.ConnectivityManager cm = (android.net.ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
            android.net.NetworkInfo ni = cm.getActiveNetworkInfo();
            if (ni == null || !ni.isConnected()) return true;
            return ni.getType() == android.net.ConnectivityManager.TYPE_WIFI
                || ni.getType() == android.net.ConnectivityManager.TYPE_ETHERNET;
        } catch (Throwable t) { return true; }
    }

    void enqueueDownload(String url, String ua, String cd, String mime) {
        String name = Dl.withExtension(Dl.clean(URLUtil.guessFileName(url, cd, mime)), mime);
        if (name.isEmpty()) name = "download";
        enqueueAt(url, downloadPath(name), mime, ua);
    }

    /** Queues one file at an exact path, and remembers it so the downloads screen can list and retry it. */
    void enqueueAt(String url, String rel, String mime, String ua) {
        try {
            DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url));
            if (mime != null && !mime.isEmpty()) r.setMimeType(mime);
            if (ua != null && !ua.isEmpty()) r.addRequestHeader("User-Agent", ua);
            String ck = CookieManager.getInstance().getCookie(url);
            if (ck != null) r.addRequestHeader("Cookie", ck);
            r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            if (store.flag("wifionly", false)) r.setAllowedNetworkTypes(DownloadManager.Request.NETWORK_WIFI);
            r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, rel);
            long id = ((DownloadManager) getSystemService(DOWNLOAD_SERVICE)).enqueue(r);
            dlNames.put(id, rel);
            rememberDownload(id, rel, url);
            toast((Dl.waitsForWifi(store.flag("wifionly", false), onWifi()) ? "التحميل مستني واي فاي: " : "بدأ التحميل: ") + rel);
        } catch (Throwable e) {
            String m = String.valueOf(e.getMessage());
            toast("تعذر بدء التحميل" + (m == null || m.isEmpty() ? "" : "\n" + m));
        }
    }

    /** Says what actually happened to a finished download instead of leaving the user guessing. */
    void reportDownload(long id, String name) {
        try {
            DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
            android.database.Cursor c = dm.query(new DownloadManager.Query().setFilterById(id));
            if (c == null) return;
            try {
                if (!c.moveToFirst()) return;
                int st = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                // the in-memory name is gone if the browser was killed while the download ran, so the stored one is the fallback
                String label = name;
                if (label == null) label = store.sp.getString("dlname_" + id, null);
                if (label == null) label = String.valueOf(c.getString(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TITLE)));
                if (st == DownloadManager.STATUS_SUCCESSFUL) { toast("تم التحميل: " + label); return; }
                if (st == DownloadManager.STATUS_FAILED) {
                    int why = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON));
                    toast("فشل التحميل: " + whyText(why) + "\n" + label);
                }
            } finally { c.close(); }
            store.sp.edit().remove("dlname_" + id).apply();
        } catch (Throwable ignored) {}
    }

    static String whyText(int why) {
        switch (why) {
            case 488: return "الملف موجود بالفعل";
            case 198: return "المساحة مش كفاية";
            case 199: return "التخزين مش متاح";
            case 1006: return "مش قادر يكمل التحميل";
            case 1001: return "خطأ في الملف";
            case 1004: return "الشبكة قطعت البيانات";
            case 1005: return "تحويلات كتير";
            default:
                if (why >= 400 && why < 500) return "الموقع رفض الطلب (" + why + ")";
                if (why >= 500 && why < 600) return "خطأ من السيرفر (" + why + ")";
                return "كود " + why;
        }
    }
}
