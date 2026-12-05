package com.mangoad.comango;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.ByteArrayInputStream;
import java.util.HashSet;
import java.util.Set;

/**
 * One site in its own window: no address bar, no tab strip, just the page with our shields on it.
 *
 * It is the same browsing stack as a normal tab, deliberately: the same blocking decision through
 * Shields, the same filter lists, the same per-site allow list. What is different is only the
 * chrome around the page. Launched from a home-screen shortcut that was set to open as an app, or
 * from the browser when the user picks that mode for this site.
 */
public class SiteAppActivity extends Activity {
    static final String EXTRA_URL = "url";
    static final String EXTRA_TITLE = "title";

    Store store;
    WebView wv;
    String url;
    boolean adblock;
    Set<String> shieldsOff = new HashSet<>();
    int blocked;
    ImageView grip;
    String pageTitle;
    FrameLayout rootView;
    View customView;
    WebChromeClient.CustomViewCallback customCb;
    /** Follows the browser's own switch: audio keeps going when the window is left. */
    boolean bgAudio;
    boolean mediaPlaying;
    final android.os.Handler ui = new android.os.Handler(android.os.Looper.getMainLooper());
    /** Watches the page so leaving the window knows whether anything is actually playing. */
    final Runnable mediaPoll = new Runnable() {
        @Override public void run() {
            if (!bgAudio || wv == null) return;
            try { wv.evaluateJavascript(ContentFilter.MEDIA_PLAYING_JS, v -> mediaPlaying = v != null && v.contains("1")); } catch (Throwable ignored) {}
            ui.postDelayed(this, 1500);
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Intent in = getIntent();
        url = in == null ? null : in.getStringExtra(EXTRA_URL);
        if (url == null || !(url.startsWith("http://") || url.startsWith("https://"))) { finish(); return; }
        Ds.init(this);
        store = new Store(this);
        adblock = store.flag("adblock", true);
        bgAudio = store.flag("bg_audio", false);
        shieldsOff.addAll(store.sp.getStringSet("shieldsOff", new HashSet<>()));
        // Launched straight from a shortcut the lists may not be loaded yet; the browser is not here to do it.
        Lists.init(this);
        AdBlock.hostsOn = store.flag("l_hosts", true);
        AdBlock.load(this);
        ContentFilter.load(this, Shields.enabledLists(store), null);
        setContentView(build());
        wv.loadUrl(url);
    }

    View build() {
        FrameLayout root = new FrameLayout(this);
        rootView = root;
        root.setBackgroundColor(Ds.bg());
        wv = new WebView(this);
        WebSettings s = wv.getSettings();
        s.setJavaScriptEnabled(store.flag("js", true));
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setAllowFileAccess(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        CookieManager.getInstance().setAcceptCookie(store.flag("cookies", true));
        CookieManager.getInstance().setAcceptThirdPartyCookies(wv, store.flag("cookies3", true));
        wv.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                if (r.getUrl() == null || r.isForMainFrame()) return null;
                if (Shields.blocks(url, r.getUrl().toString(), r.getUrl().getHost(), adblock, shieldsOff)) {
                    blocked++;
                    uiCount();
                    return new WebResourceResponse("text/plain", "utf-8", new ByteArrayInputStream(new byte[0]));
                }
                return null;
            }
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                String u = r.getUrl().toString();
                if (u.startsWith("http://") || u.startsWith("https://") || u.startsWith("about:") || u.startsWith("data:")) return false;
                return true;
            }
            @Override public void onPageStarted(WebView v, String u, Bitmap f) { if (u != null) url = u; }
            @Override public void onPageFinished(WebView v, String u) {
                if (u != null) url = u;
                String t = v.getTitle();
                if (t != null && !t.isEmpty()) pageTitle = t;
                // the same cosmetic filtering the browser injects
                if (adblock && !shieldsOff.contains(MainActivity.hostOf(url))) {
                    v.evaluateJavascript(ContentFilter.script(shieldsOff, store.flag("noreels", false)), null);
                }
            }
        });
        wv.setWebChromeClient(new WebChromeClient() {
            @Override public void onShowCustomView(View view, CustomViewCallback cb) { enterFullscreen(view, cb); }
            @Override public void onHideCustomView() { hideFullscreen(); }
        });
        root.addView(wv, new FrameLayout.LayoutParams(-1, -1));

        // No bar at all: the page owns the window. The controls live behind one small grip,
        // and system back still walks history and then leaves, so nobody gets trapped.
        grip = new ImageView(this);
        grip.setImageDrawable(Ds.icon(this, R.drawable.ic_more, 0xFFEDEFF2));
        grip.setBackground(Ds.round(0xE61B1F26, 22, this));
        grip.setPadding(Ds.dp(this, 11), Ds.dp(this, 11), Ds.dp(this, 11), Ds.dp(this, 11));
        grip.setAlpha(0.85f);
        grip.setOnClickListener(v -> { grip.animate().alpha(0.85f).setDuration(120).start(); controls(); });
        FrameLayout.LayoutParams gl = new FrameLayout.LayoutParams(Ds.dp(this, 44), Ds.dp(this, 44), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        gl.setMargins(0, 0, 0, Ds.dp(this, 20));
        root.addView(grip, gl);
        // it steps back out of the way after a few seconds, and comes forward the moment it is touched
        grip.postDelayed(() -> { if (grip != null) grip.animate().alpha(0.3f).setDuration(600).start(); }, 4000);
        if (!store.flag("appwin_hint", false)) {
            store.setFlag("appwin_hint", true);
            android.widget.Toast.makeText(this, "النقطة تحت في النص: رجوع وتحديث وخروج. وزرار الرجوع في الموبايل شغال عادي.", android.widget.Toast.LENGTH_LONG).show();
        }
        return root;
    }

    /** The whole chrome, in one small sheet. */
    void controls() {
        android.app.Dialog d = new android.app.Dialog(this);
        d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.setBackground(Ds.round(Ds.surface(), 22, this));
        box.setPadding(0, Ds.dp(this, 8), 0, Ds.dp(this, 10));
        TextView head = Ds.text(this, pageTitle == null || pageTitle.trim().isEmpty() ? titleFromIntent() : pageTitle, 14, Ds.muted(), false);
        head.setPadding(Ds.dp(this, 20), Ds.dp(this, 12), Ds.dp(this, 20), Ds.dp(this, 4));
        head.setSingleLine(true);
        box.addView(head);
        box.addView(action(R.drawable.ic_back, "رجوع", () -> { d.dismiss(); if (wv != null && wv.canGoBack()) wv.goBack(); else finish(); }));
        box.addView(action(R.drawable.ic_refresh, "تحديث", () -> { d.dismiss(); if (wv != null) wv.reload(); }));
        box.addView(action(R.drawable.ic_tab, "افتح في المتصفح", () -> { d.dismiss(); openInBrowser(); }));
        box.addView(action(R.drawable.ic_close, "خروج", () -> { d.dismiss(); finish(); }));
        if (blocked > 0) {
            TextView c = Ds.text(this, "تم حظر " + blocked + " طلب إعلانات وتتبع على الصفحة دي", 12, Ds.muted(), false);
            c.setPadding(Ds.dp(this, 20), Ds.dp(this, 12), Ds.dp(this, 20), 0);
            box.addView(c);
        }
        d.setContentView(box);
        android.view.Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0x00000000));
            w.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            android.view.WindowManager.LayoutParams lp = w.getAttributes();
            lp.width = (int) (getResources().getDisplayMetrics().widthPixels * 0.92f);
            w.setAttributes(lp);
        }
        d.show();
    }

    View action(int icon, String label, final Runnable r) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ds.dp(this, 20), Ds.dp(this, 14), Ds.dp(this, 20), Ds.dp(this, 14));
        ImageView iv = new ImageView(this);
        iv.setImageDrawable(Ds.icon(this, icon, Ds.text()));
        row.addView(iv, new LinearLayout.LayoutParams(Ds.dp(this, 22), Ds.dp(this, 22)));
        TextView t = Ds.text(this, label, 16, Ds.text(), false);
        t.setPadding(Ds.dp(this, 14), 0, 0, 0);
        row.addView(t);
        row.setOnClickListener(v -> r.run());
        MainActivity.pressFeedback(row);
        return row;
    }

    void openInBrowser() {
        Intent i = new Intent(this, MainActivity.class).setAction(Intent.ACTION_VIEW).setData(android.net.Uri.parse(url));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
        finish();
    }

    String titleFromIntent() {
        String t = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_TITLE);
        return t == null || t.trim().isEmpty() ? MainActivity.hostOf(url) : t;
    }

    void uiCount() { /* the count lives in the controls sheet now, not in a bar */ }

    ImageView icon(int res, View.OnClickListener c) {
        ImageView v = new ImageView(this);
        v.setImageDrawable(Ds.icon(this, res, Ds.barFg()));
        v.setPadding(Ds.dp(this, 10), Ds.dp(this, 10), Ds.dp(this, 10), Ds.dp(this, 10));
        v.setOnClickListener(c);
        return v;
    }

    /** A video in full screen, sideways: the window has no bars, so the video gets all of it. */
    void enterFullscreen(View view, WebChromeClient.CustomViewCallback cb) {
        if (customView != null) { cb.onCustomViewHidden(); return; }
        customView = view; customCb = cb;
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        try { setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE); } catch (Throwable ignored) {}
        if (rootView != null) rootView.addView(view, new FrameLayout.LayoutParams(-1, -1));
        if (grip != null) grip.setVisibility(View.GONE);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    void hideFullscreen() {
        if (customView == null) return;
        if (customView.getParent() instanceof ViewGroup) ((ViewGroup) customView.getParent()).removeView(customView);
        customView = null;
        getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        try { setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED); } catch (Throwable ignored) {}
        if (customCb != null) customCb.onCustomViewHidden();
        if (grip != null) grip.setVisibility(View.VISIBLE);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
    }

    boolean startPlayback() {
        PlaybackService.pauseHook = () -> ui.post(() -> {
            if (wv != null) {
                try { wv.evaluateJavascript(ContentFilter.MEDIA_PAUSE_JS, null); } catch (Throwable ignored) {}
                wv.onPause();
            }
            mediaPlaying = false;
        });
        try {
            Intent i = new Intent(this, PlaybackService.class).setAction(PlaybackService.ACTION_START);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
            return true;
        } catch (Throwable t) { PlaybackService.pauseHook = null; return false; }
    }

    void stopPlayback() { try { stopService(new Intent(this, PlaybackService.class)); } catch (Throwable ignored) {} }

    @Override public void onBackPressed() {
        if (customView != null) { hideFullscreen(); return; }
        if (wv != null && wv.canGoBack()) { wv.goBack(); return; }
        super.onBackPressed();
    }

    @Override protected void onPause() {
        super.onPause();
        ui.removeCallbacks(mediaPoll);
        if (wv == null) return;
        // background audio: leave the page running and hold the media service instead of pausing it
        if (bgAudio && mediaPlaying && startPlayback()) return;
        wv.onPause();
    }

    @Override protected void onResume() {
        super.onResume();
        stopPlayback();
        if (wv != null) wv.onResume();
        if (bgAudio) ui.post(mediaPoll);
    }

    @Override protected void onDestroy() {
        ui.removeCallbacks(mediaPoll);
        hideFullscreen();
        try { if (wv != null) wv.destroy(); } catch (Throwable ignored) {}
        wv = null;
        super.onDestroy();
    }
}
