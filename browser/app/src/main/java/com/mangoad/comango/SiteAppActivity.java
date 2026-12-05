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
    TextView count;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Intent in = getIntent();
        url = in == null ? null : in.getStringExtra(EXTRA_URL);
        if (url == null || !(url.startsWith("http://") || url.startsWith("https://"))) { finish(); return; }
        Ds.init(this);
        store = new Store(this);
        adblock = store.flag("adblock", true);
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
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        col.setBackgroundColor(Ds.bg());

        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(Ds.dp(this, 8), Ds.dp(this, 6), Ds.dp(this, 8), Ds.dp(this, 6));
        bar.setBackground(Ds.barBg(this));
        ImageView back = icon(R.drawable.ic_back, v -> { if (wv != null && wv.canGoBack()) wv.goBack(); else finish(); });
        bar.addView(back);
        TextView title = Ds.text(this, titleFromIntent(), 15, Ds.barFg(), true);
        title.setSingleLine(true);
        title.setPadding(Ds.dp(this, 8), 0, Ds.dp(this, 8), 0);
        bar.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        count = Ds.text(this, "", 11, Ds.barFg(), false);
        count.setPadding(0, 0, Ds.dp(this, 6), 0);
        bar.addView(count);
        bar.addView(icon(R.drawable.ic_refresh, v -> { if (wv != null) wv.reload(); }));
        // back to the full browser, on the same page, so nothing is lost
        bar.addView(icon(R.drawable.ic_tab, v -> {
            Intent i = new Intent(this, MainActivity.class).setAction(Intent.ACTION_VIEW).setData(android.net.Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            finish();
        }));
        col.addView(bar, new LinearLayout.LayoutParams(-1, -2));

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
                if (t != null && !t.isEmpty()) title.setText(t);
                // the same cosmetic filtering the browser injects
                if (adblock && !shieldsOff.contains(MainActivity.hostOf(url))) {
                    v.evaluateJavascript(ContentFilter.script(shieldsOff, store.flag("noreels", false)), null);
                }
            }
        });
        wv.setWebChromeClient(new WebChromeClient());
        col.addView(wv, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));
        return root;
    }

    String titleFromIntent() {
        String t = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_TITLE);
        return t == null || t.trim().isEmpty() ? MainActivity.hostOf(url) : t;
    }

    void uiCount() {
        runOnUiThread(() -> { if (count != null) count.setText(blocked == 0 ? "" : "تم حظر " + blocked); });
    }

    ImageView icon(int res, View.OnClickListener c) {
        ImageView v = new ImageView(this);
        v.setImageDrawable(Ds.icon(this, res, Ds.barFg()));
        v.setPadding(Ds.dp(this, 10), Ds.dp(this, 10), Ds.dp(this, 10), Ds.dp(this, 10));
        v.setOnClickListener(c);
        return v;
    }

    @Override public void onBackPressed() {
        if (wv != null && wv.canGoBack()) { wv.goBack(); return; }
        super.onBackPressed();
    }

    @Override protected void onPause() { super.onPause(); if (wv != null) wv.onPause(); }
    @Override protected void onResume() { super.onResume(); if (wv != null) wv.onResume(); }
    @Override protected void onDestroy() {
        try { if (wv != null) wv.destroy(); } catch (Throwable ignored) {}
        wv = null;
        super.onDestroy();
    }
}
