package com.mangoad.comango;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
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
import java.util.HashSet;
import java.util.Set;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    static final String DESKTOP_UA = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";
    static final String HOME = "about:home";

    static class Tab {
        WebView wv; Bitmap thumb; androidx.webkit.ScriptHandler scriptHandler; String upgradedFrom; boolean incognito; String title = "تبويب جديد"; String url = HOME;
    }

    Store store;
    final List<Tab> tabs = new ArrayList<>();
    Tab cur;
    boolean dark, desktop, adblock, noReels;
    final Set<String> shieldsOff = new HashSet<>();
    int blockedCount = 0, theme = 0, engine = 0;
    View overlay;
    static final String[][] ENGINES = {
        {"Google", "https://www.google.com/search", "q"}, {"DuckDuckGo", "https://duckduckgo.com/", "q"},
        {"Bing", "https://www.bing.com/search", "q"}, {"Brave", "https://search.brave.com/search", "q"},
        {"Ecosia", "https://www.ecosia.org/search", "q"}, {"Yandex", "https://yandex.com/search/", "text"}};

    FrameLayout content;
    LinearLayout root, topBar, bottomBar, findBar;
    EditText urlBox, findBox;
    ProgressBar progress;
    TextView tabsBtn, incogBadge;
    View customView;
    WebChromeClient.CustomViewCallback customCb;

    int dp(int v) { return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        store = new Store(this);
        boolean sys = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        theme = store.sp.getInt("theme", 0);
        dark = theme == 2 || (theme == 0 && sys);
        engine = store.sp.getInt("engine", 0);
        AdBlock.load(this);
        ContentFilter.load(this, () -> UI_POST(() -> { for (Tab t : tabs) installScript(t); }));
        desktop = store.flag("desktop", false);
        adblock = store.flag("adblock", true);
        noReels = store.flag("noreels", false);
        shieldsOff.addAll(store.sp.getStringSet("shieldsOff", new HashSet<>()));
        buildUi();
        Uri data = getIntent().getData();
        newTab(data != null ? data.toString() : HOME, false);
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        if (i.getData() != null) newTab(i.getData().toString(), false);
    }

    // ---------- UI ----------
    int bg() { return dark ? 0xFF1B1B1F : 0xFFFFFFFF; }
    int fg() { return dark ? 0xFFEDEDED : 0xFF202124; }
    int field() { return dark ? 0xFF2D2D33 : 0xFFF1F3F4; }

    TextView iconBtn(String t, View.OnClickListener c) {
        TextView v = new TextView(this);
        v.setText(t); v.setTextSize(22); v.setGravity(Gravity.CENTER);
        v.setOnClickListener(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1));
        return v;
    }

    void buildUi() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(dp(8), dp(6), dp(8), dp(6));
        urlBox = new EditText(this);
        urlBox.setSingleLine(true);
        urlBox.setHint("ابحث أو اكتب عنوان الموقع");
        urlBox.setTextSize(15);
        urlBox.setPadding(dp(16), 0, dp(16), 0);
        urlBox.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        urlBox.setImeOptions(EditorInfo.IME_ACTION_GO);
        urlBox.setSelectAllOnFocus(true);
        urlBox.setTextDirection(View.TEXT_DIRECTION_LTR);
        urlBox.setBackground(null);
        urlBox.setOnEditorActionListener((v, a, e) -> { go(urlBox.getText().toString()); return true; });
        topBar.addView(urlBox, new LinearLayout.LayoutParams(0, dp(44), 1));
        TextView star = new TextView(this);
        star.setText("☆"); star.setTextSize(22); star.setGravity(Gravity.CENTER);
        star.setPadding(dp(10), 0, dp(10), 0);
        star.setOnClickListener(v -> toggleBookmark());
        star.setTag("star");
        topBar.addView(star, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(44)));
        topBar.addView(new View(this), new LinearLayout.LayoutParams(0, 0));
        topBar.setBackgroundColor(bg());
        root.addView(topBar, new LinearLayout.LayoutParams(-1, -2));

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100); progress.setVisibility(View.GONE);
        root.addView(progress, new LinearLayout.LayoutParams(-1, dp(3)));

        content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));

        findBar = new LinearLayout(this);
        findBar.setOrientation(LinearLayout.HORIZONTAL);
        findBar.setGravity(Gravity.CENTER_VERTICAL);
        findBar.setVisibility(View.GONE);
        findBox = new EditText(this);
        findBox.setSingleLine(true); findBox.setHint("بحث في الصفحة");
        findBox.setOnEditorActionListener((v, a, e) -> { if (cur != null) cur.wv.findNext(true); return true; });
        findBox.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) { if (cur != null) cur.wv.findAllAsync(s.toString()); }
            public void afterTextChanged(android.text.Editable s) {}
        });
        findBar.addView(findBox, new LinearLayout.LayoutParams(0, dp(46), 1));
        findBar.addView(small("▲", v -> { if (cur != null) cur.wv.findNext(false); }));
        findBar.addView(small("▼", v -> { if (cur != null) cur.wv.findNext(true); }));
        findBar.addView(small("✕", v -> closeFind()));
        root.addView(findBar, new LinearLayout.LayoutParams(-1, -2));

        bottomBar = new LinearLayout(this);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.addView(iconBtn("→", v -> { if (cur != null && cur.wv.canGoBack()) cur.wv.goBack(); }));
        bottomBar.addView(iconBtn("←", v -> { if (cur != null && cur.wv.canGoForward()) cur.wv.goForward(); }));
        bottomBar.addView(iconBtn("⌂", v -> go(HOME)));
        tabsBtn = iconBtn("1", v -> showTabs());
        tabsBtn.setTextSize(15);
        bottomBar.addView(tabsBtn);
        bottomBar.addView(iconBtn("⋮", v -> showMenu()));
        root.addView(bottomBar, new LinearLayout.LayoutParams(-1, dp(52)));

        setContentView(root);
        applyTheme();
    }

    TextView small(String t, View.OnClickListener c) {
        TextView v = new TextView(this);
        v.setText(t); v.setTextSize(18); v.setGravity(Gravity.CENTER);
        v.setPadding(dp(14), 0, dp(14), 0); v.setOnClickListener(c); v.setTag("small");
        return v;
    }

    void applyTheme() {
        int bg = bg(), fg = fg();
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        int flags = dark ? 0 : (View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | (Build.VERSION.SDK_INT >= 26 ? View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : 0));
        getWindow().getDecorView().setSystemUiVisibility(flags);
        root.setBackgroundColor(bg);
        topBar.setBackgroundColor(bg);
        bottomBar.setBackgroundColor(bg);
        findBar.setBackgroundColor(bg);
        GradientDrawable g = new GradientDrawable();
        g.setColor(field()); g.setCornerRadius(dp(22));
        urlBox.setBackground(g);
        urlBox.setTextColor(fg); urlBox.setHintTextColor(0xFF888888);
        findBox.setTextColor(fg); findBox.setHintTextColor(0xFF888888);
        for (int i = 0; i < bottomBar.getChildCount(); i++) ((TextView) bottomBar.getChildAt(i)).setTextColor(fg);
        for (int i = 0; i < findBar.getChildCount(); i++) { View v = findBar.getChildAt(i); if (v instanceof TextView && "small".equals(v.getTag())) ((TextView) v).setTextColor(fg); }
        TextView star = (TextView) topBar.findViewWithTag("star");
        star.setTextColor(0xFFFF8F00);
        progress.getProgressDrawable().setColorFilter(0xFFFF8F00, android.graphics.PorterDuff.Mode.SRC_IN);
        for (Tab t : tabs) applyWebTheme(t.wv);
    }

    void applyWebTheme(WebView w) {
        if (Build.VERSION.SDK_INT >= 33) {
            w.getSettings().setAlgorithmicDarkeningAllowed(dark);
        } else if (Build.VERSION.SDK_INT >= 29) {
            w.getSettings().setForceDark(dark ? WebSettings.FORCE_DARK_ON : WebSettings.FORCE_DARK_OFF);
        }
        w.setBackgroundColor(dark ? 0xFF1B1B1F : Color.WHITE);
    }

    // ---------- Shields ----------
    void UI_POST(Runnable r) { runOnUiThread(r); }

    static String hostOf(String u) {
        String h = UrlUtil.host(u == null ? "" : u);
        return h == null ? "" : (h.startsWith("www.") ? h.substring(4) : h);
    }

    void installScript(Tab t) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) return;
        try {
            if (t.scriptHandler != null) t.scriptHandler.remove();
            if (!adblock) { t.scriptHandler = null; return; }
            t.scriptHandler = WebViewCompat.addDocumentStartJavaScript(t.wv, ContentFilter.script(shieldsOff, noReels), new HashSet<>(java.util.Arrays.asList("https://*", "http://*")));
        } catch (Throwable ignored) {}
    }

    void reinstallAll() { for (Tab t : tabs) installScript(t); }

    void toggleShields() {
        String h = hostOf(cur.url);
        if (h.isEmpty()) return;
        if (!shieldsOff.remove(h)) shieldsOff.add(h);
        store.sp.edit().putStringSet("shieldsOff", new HashSet<>(shieldsOff)).apply();
        reinstallAll();
        cur.wv.reload();
        toast(shieldsOff.contains(h) ? "تم إيقاف الدروع لهذا الموقع" : "تم تشغيل الدروع لهذا الموقع");
    }

    // ---------- Tabs ----------
    Tab newTab(String url, boolean incognito) {
        final Tab t = new Tab();
        t.incognito = incognito;
        WebView w = new WebView(this);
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
        if (desktop) s.setUserAgentString(DESKTOP_UA);
        CookieManager.getInstance().setAcceptThirdPartyCookies(w, !incognito);
        w.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                if (adblock && r.getUrl() != null && !shieldsOff.contains(hostOf(t.url)) && ContentFilter.block(r.getUrl().toString(), r.getUrl().getHost(), hostOf(t.url))) {
                    blockedCount++;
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
                try { startActivity(new Intent(Intent.ACTION_VIEW, r.getUrl())); } catch (Exception ignored) {}
                return true;
            }
            @Override public void onReceivedError(WebView v, WebResourceRequest r, android.webkit.WebResourceError e) {
                if (r.isForMainFrame() && t.upgradedFrom != null && r.getUrl().toString().startsWith("https://")) {
                    String back = t.upgradedFrom; t.upgradedFrom = null; v.loadUrl(back);
                }
            }
            @Override public void onPageStarted(WebView v, String u, Bitmap f) {
                t.url = u;
                if (t == cur) { progress.setVisibility(View.VISIBLE); showUrl(t); }
            }
            @Override public void onPageFinished(WebView v, String u) {
                t.url = u; t.title = v.getTitle() == null ? u : v.getTitle();
                if (t == cur) { progress.setVisibility(View.GONE); showUrl(t); }
                if (!t.incognito && u != null && u.startsWith("http")) store.addFront("history", t.title, u, 500);
            }
        });
        w.setWebChromeClient(new WebChromeClient() {
            @Override public void onProgressChanged(WebView v, int p) { if (t == cur) { progress.setProgress(p); progress.setVisibility(p >= 100 ? View.GONE : View.VISIBLE); } }
            @Override public void onReceivedTitle(WebView v, String ti) { t.title = ti; }
            @Override public void onShowCustomView(View view, CustomViewCallback cb) {
                if (customView != null) { cb.onCustomViewHidden(); return; }
                customView = view; customCb = cb;
                root.setVisibility(View.GONE);
                addContentView(view, new FrameLayout.LayoutParams(-1, -1));
                getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
            }
            @Override public void onHideCustomView() { hideCustom(); }
        });
        w.setDownloadListener((u, ua, cd, mime, len) -> download(u, ua, cd, mime));
        applyWebTheme(w);
        tabs.add(t);
        installScript(t);
        switchTo(t);
        load(t, url);
        return t;
    }

    static boolean httpsUpgradable(String host) {
        if (host == null || host.equals("localhost") || host.endsWith(".local") || host.matches("[0-9.]+") || host.indexOf('.') < 0) return false;
        return true;
    }

    void hideCustom() {
        if (customView == null) return;
        ((ViewGroup) customView.getParent()).removeView(customView);
        customView = null;
        if (customCb != null) customCb.onCustomViewHidden();
        root.setVisibility(View.VISIBLE);
        applyTheme();
    }

    void switchTo(Tab t) {
        closeOverlay();
        if (cur != null && cur != t) cur.thumb = thumb(cur);
        cur = t;
        content.removeAllViews(); overlay = null;
        if (t.wv.getParent() != null) ((ViewGroup) t.wv.getParent()).removeView(t.wv);
        content.addView(t.wv, new FrameLayout.LayoutParams(-1, -1));
        showUrl(t);
        topBar.setBackgroundColor(t.incognito ? 0xFF3C3C46 : bg());
        urlBox.setHint(t.incognito ? "تصفح خفي: ابحث أو اكتب عنوان" : "ابحث أو اكتب عنوان الموقع");
        updateCount();
    }

    void closeTab(Tab t) {
        int i = tabs.indexOf(t);
        tabs.remove(t);
        t.wv.stopLoading(); t.wv.destroy();
        if (tabs.isEmpty()) { newTab(HOME, false); return; }
        if (t == cur) switchTo(tabs.get(Math.max(0, i - 1)));
        updateCount();
    }

    void updateCount() { tabsBtn.setText(String.valueOf(tabs.size())); }

    // ---------- Navigation ----------
    void showUrl(Tab t) {
        if (t.url == null || t.url.startsWith("about:") || t.url.startsWith("data:")) urlBox.setText("");
        else urlBox.setText(t.url);
        TextView star = (TextView) topBar.findViewWithTag("star");
        star.setText(store.has("bookmarks", t.url == null ? "" : t.url) ? "★" : "☆");
    }

    String normalize(String in) { return UrlUtil.normalize(in, ENGINES[engine][1], ENGINES[engine][2]); }

    void go(String in) {
        if (cur == null) return;
        load(cur, normalize(in));
        urlBox.clearFocus();
        InputMethodManager im = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        im.hideSoftInputFromWindow(urlBox.getWindowToken(), 0);
    }

    void load(Tab t, String url) {
        if (HOME.equals(url)) {
            t.url = HOME;
            t.wv.loadDataWithBaseURL("https://home.invalid/", homeHtml(t.incognito), "text/html", "utf-8", null);
            t.title = t.incognito ? "تصفح خفي" : "الصفحة الرئيسية";
            if (t == cur) showUrl(t);
        } else t.wv.loadUrl(url);
    }

    static String esc(String s) { return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;"); }

    String homeHtml(boolean incognito) {
        String bgc = dark || incognito ? "#1b1b1f" : "#ffffff", fgc = dark || incognito ? "#ededed" : "#202124", fl = dark || incognito ? "#2d2d33" : "#f1f3f4";
        StringBuilder sb = new StringBuilder("<html dir='rtl' lang='ar'><head><meta name='viewport' content='width=device-width,initial-scale=1'><meta name='color-scheme' content='light dark'><style>")
            .append("body{margin:0;padding:24px 16px;font-family:sans-serif;background:").append(bgc).append(";color:").append(fgc).append(";text-align:center}")
            .append("h1{font-size:26px;margin:28px 0 18px;color:#ff8f00}form{margin:0 auto 24px;max-width:520px}")
            .append("input{width:100%;box-sizing:border-box;padding:14px 20px;border-radius:26px;border:0;background:").append(fl).append(";color:").append(fgc).append(";font-size:16px}")
            .append(".g{display:flex;flex-wrap:wrap;justify-content:center;gap:12px;max-width:520px;margin:auto}")
            .append("a{display:block;width:96px;text-decoration:none;color:").append(fgc).append(";font-size:12px}")
            .append("a i{display:block;width:56px;height:56px;line-height:56px;margin:0 auto 6px;border-radius:50%;background:").append(fl).append(";font-style:normal;font-size:22px;color:#ff8f00}")
            .append("p{opacity:.7;font-size:13px}</style></head><body>");
        if (incognito) {
            sb.append("<h1>تصفح خفي</h1><p>لا يتم حفظ السجل ولا الكاش لهذه التبويبات.</p>");
        } else sb.append("<h1>كومانجو</h1>");
        sb.append("<form action='" + ENGINES[engine][1] + "' method='get'><input name='" + ENGINES[engine][2] + "' placeholder='ابحث في الويب' autocomplete='off'></form><div class='g'>");
        List<String[]> bm = store.list("bookmarks");
        int n = 0;
        for (String[] b : bm) {
            if (n++ >= 12) break;
            String t = b[0].isEmpty() ? b[1] : b[0];
            sb.append("<a href='").append(esc(b[1])).append("'><i>").append(esc(t.substring(0, 1).toUpperCase())).append("</i>").append(esc(t.length() > 14 ? t.substring(0, 14) : t)).append("</a>");
        }
        if (bm.isEmpty()) sb.append("<p>أضف علامات مرجعية وستظهر هنا.</p>");
        return sb.append("</div></body></html>").toString();
    }

    void toggleBookmark() {
        if (cur == null || cur.url == null || !cur.url.startsWith("http")) return;
        if (store.has("bookmarks", cur.url)) { store.remove("bookmarks", cur.url); toast("تم حذف العلامة"); }
        else { store.addFront("bookmarks", cur.title, cur.url, 1000); toast("تمت إضافة علامة مرجعية"); }
        showUrl(cur);
    }

    void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    // ---------- Overlays ----------
    void closeOverlay() {
        if (overlay != null && overlay.getParent() != null) ((ViewGroup) overlay.getParent()).removeView(overlay);
        overlay = null;
    }

    LinearLayout openOverlay(String title) {
        closeOverlay();
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundColor(bg());
        box.setClickable(true);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(16), dp(10), dp(8), dp(10));
        TextView t = new TextView(this);
        t.setText(title); t.setTextSize(20); t.setTextColor(fg());
        t.setTypeface(null, android.graphics.Typeface.BOLD);
        head.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        TextView x = small("✕", v -> closeOverlay());
        x.setTextColor(fg());
        head.addView(x);
        box.addView(head, new LinearLayout.LayoutParams(-1, -2));
        content.addView(box, new FrameLayout.LayoutParams(-1, -1));
        overlay = box;
        return box;
    }

    TextView label(String s, int size, int color) {
        TextView v = new TextView(this);
        v.setText(s); v.setTextSize(size); v.setTextColor(color);
        return v;
    }

    View row(String title, String sub, View.OnClickListener c) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.VERTICAL);
        r.setPadding(dp(20), dp(14), dp(20), dp(14));
        r.addView(label(title, 16, fg()));
        if (sub != null && !sub.isEmpty()) r.addView(label(sub, 13, 0xFF8A8A8A));
        r.setOnClickListener(c);
        return r;
    }

    void showTabs() {
        if (cur != null) cur.thumb = thumb(cur);
        LinearLayout box = openOverlay("التبويبات (" + tabs.size() + ")");
        ScrollView sv = new ScrollView(this);
        GridLayout g = new GridLayout(this);
        g.setColumnCount(2);
        g.setPadding(dp(8), dp(4), dp(8), dp(8));
        int cw = (getResources().getDisplayMetrics().widthPixels - dp(16)) / 2 - dp(8);
        for (final Tab t : new ArrayList<>(tabs)) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            GradientDrawable bgd = new GradientDrawable();
            bgd.setColor(field()); bgd.setCornerRadius(dp(14));
            if (t == cur) bgd.setStroke(dp(2), 0xFFFF8F00);
            card.setBackground(bgd);
            card.setPadding(dp(6), dp(6), dp(6), dp(6));
            LinearLayout h = new LinearLayout(this);
            h.setGravity(Gravity.CENTER_VERTICAL);
            TextView tt = label((t.incognito ? "🕶 " : "") + (t.title == null || t.title.isEmpty() ? t.url : t.title), 13, fg());
            tt.setSingleLine(true); tt.setEllipsize(android.text.TextUtils.TruncateAt.END);
            h.addView(tt, new LinearLayout.LayoutParams(0, -2, 1));
            TextView cx = label("✕", 16, fg()); cx.setPadding(dp(8), dp(4), dp(8), dp(4));
            cx.setOnClickListener(v -> { closeTab(t); showTabs(); });
            h.addView(cx);
            card.addView(h);
            ImageView im = new ImageView(this);
            im.setScaleType(ImageView.ScaleType.CENTER_CROP);
            if (t.thumb != null) im.setImageBitmap(t.thumb); else im.setBackgroundColor(t.incognito ? 0xFF3C3C46 : bg());
            card.addView(im, new LinearLayout.LayoutParams(-1, dp(170)));
            card.setOnClickListener(v -> switchTo(t));
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = cw; lp.setMargins(dp(4), dp(4), dp(4), dp(4));
            g.addView(card, lp);
        }
        sv.addView(g);
        box.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout bar = new LinearLayout(this);
        TextView a = label("+ تبويب جديد", 15, 0xFFFF8F00); a.setGravity(Gravity.CENTER);
        a.setOnClickListener(v -> newTab(HOME, false));
        TextView b = label("🕶 تبويب خفي", 15, 0xFFFF8F00); b.setGravity(Gravity.CENTER);
        b.setOnClickListener(v -> newTab(HOME, true));
        TextView c = label("إغلاق الكل", 15, 0xFFE53935); c.setGravity(Gravity.CENTER);
        c.setOnClickListener(v -> { for (Tab t : new ArrayList<>(tabs)) { tabs.remove(t); t.wv.destroy(); } cur = null; newTab(HOME, false); });
        for (TextView tv : new TextView[]{a, b, c}) bar.addView(tv, new LinearLayout.LayoutParams(0, dp(52), 1));
        box.addView(bar);
    }

    Bitmap thumb(Tab t) {
        try {
            int w = t.wv.getWidth(), h = t.wv.getHeight();
            if (w <= 0 || h <= 0) return t.thumb;
            Bitmap b = Bitmap.createBitmap(w / 3, h / 3, Bitmap.Config.RGB_565);
            Canvas cv = new Canvas(b); cv.scale(1f / 3, 1f / 3);
            t.wv.draw(cv);
            return b;
        } catch (Throwable e) { return t.thumb; }
    }

    void showList(final String key, String title) {
        LinearLayout box = openOverlay(title);
        final List<String[]> l = store.list(key);
        if (l.isEmpty()) { TextView e = label("القائمة فاضية", 15, 0xFF8A8A8A); e.setPadding(dp(20), dp(20), dp(20), dp(20)); box.addView(e); }
        ListView lv = new ListView(this);
        lv.setDivider(null);
        lv.setAdapter(new BaseAdapter() {
            public int getCount() { return l.size(); }
            public Object getItem(int i) { return l.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View cv, ViewGroup p) {
                String[] it = l.get(i);
                LinearLayout r = new LinearLayout(MainActivity.this);
                r.setOrientation(LinearLayout.VERTICAL);
                r.setPadding(dp(20), dp(10), dp(20), dp(10));
                TextView a = label(it[0], 15, fg()); a.setSingleLine(true); a.setEllipsize(android.text.TextUtils.TruncateAt.END);
                TextView b = label(it[1], 12, 0xFF8A8A8A); b.setSingleLine(true); b.setEllipsize(android.text.TextUtils.TruncateAt.END);
                b.setTextDirection(View.TEXT_DIRECTION_LTR); b.setGravity(Gravity.START);
                r.addView(a); r.addView(b);
                return r;
            }
        });
        lv.setOnItemClickListener((p, v, i, id) -> { closeOverlay(); go(l.get(i)[1]); });
        lv.setOnItemLongClickListener((p, v, i, id) -> {
            new AlertDialog.Builder(this).setItems(new String[]{"فتح في تبويب جديد", "حذف"}, (d, w) -> {
                if (w == 0) { closeOverlay(); newTab(l.get(i)[1], false); }
                else { store.remove(key, l.get(i)[1]); showList(key, title); }
            }).show();
            return true;
        });
        box.addView(lv, new LinearLayout.LayoutParams(-1, 0, 1));
        if (!l.isEmpty()) {
            TextView clr = label("مسح الكل", 15, 0xFFE53935); clr.setGravity(Gravity.CENTER);
            clr.setOnClickListener(v -> { store.save(key, new ArrayList<>()); showList(key, title); });
            box.addView(clr, new LinearLayout.LayoutParams(-1, dp(52)));
        }
    }

    void showDownloads() {
        LinearLayout box = openOverlay("التحميلات");
        final DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
        final List<long[]> ids = new ArrayList<>();
        final List<String[]> info = new ArrayList<>();
        android.database.Cursor c = null;
        try {
            c = dm.query(new DownloadManager.Query());
            while (c != null && c.moveToNext()) {
                long id = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_ID));
                int st = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                long tot = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
                long done = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
                String name = c.getString(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TITLE));
                String s = st == DownloadManager.STATUS_SUCCESSFUL ? "تم التحميل" : st == DownloadManager.STATUS_FAILED ? "فشل" :
                    st == DownloadManager.STATUS_PAUSED ? "متوقف" : (tot > 0 ? "جاري التحميل " + (done * 100 / tot) + "%" : "جاري التحميل");
                if (tot > 0) s += " • " + android.text.format.Formatter.formatShortFileSize(this, tot);
                ids.add(new long[]{id, st}); info.add(new String[]{name == null ? "ملف" : name, s});
            }
        } catch (Exception ignored) {} finally { if (c != null) c.close(); }
        if (ids.isEmpty()) { TextView e = label("مفيش تحميلات", 15, 0xFF8A8A8A); e.setPadding(dp(20), dp(20), dp(20), dp(20)); box.addView(e); }
        ScrollView sv = new ScrollView(this);
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < ids.size(); i++) {
            final long[] d = ids.get(i);
            View r = row(info.get(i)[0], info.get(i)[1], v -> {
                if (d[1] != DownloadManager.STATUS_SUCCESSFUL) { toast("لسه ما خلصش"); return; }
                try {
                    Uri u = dm.getUriForDownloadedFile(d[0]);
                    startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(u, dm.getMimeTypeForDownloadedFile(d[0])).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
                } catch (Exception e) { toast("لا يوجد تطبيق لفتح الملف"); }
            });
            r.setOnLongClickListener(v -> { dm.remove(d[0]); showDownloads(); return true; });
            col.addView(r);
        }
        sv.addView(col);
        box.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        TextView hint = label("اضغط مطولا للحذف", 12, 0xFF8A8A8A); hint.setGravity(Gravity.CENTER); hint.setPadding(0, dp(8), 0, dp(8));
        box.addView(hint);
    }

    // ---------- Menu & settings ----------
    void showMenu() {
        String[] items = {"تبويب جديد", "تبويب خفي جديد", "العلامات المرجعية", "السجل", "التحميلات",
            "بحث في الصفحة", "مشاركة الصفحة", "إعادة تحميل", (desktop ? "✓ " : "") + "وضع الكمبيوتر", "الإعدادات", "تحميل فيديو"};
        new AlertDialog.Builder(this).setItems(items, (d, w) -> {
            switch (w) {
                case 0: newTab(HOME, false); break;
                case 1: newTab(HOME, true); break;
                case 2: showList("bookmarks", "العلامات المرجعية"); break;
                case 3: showList("history", "السجل"); break;
                case 4: showDownloads(); break;
                case 5: findBar.setVisibility(View.VISIBLE); findBox.requestFocus(); ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(findBox, 0); break;
                case 6: share(); break;
                case 7: cur.wv.reload(); break;
                case 8: setDesktop(!desktop); break;
                case 9: showSettings(); break;
                case 10: startActivity(new Intent(this, DownloaderActivity.class).putExtra(Intent.EXTRA_TEXT, cur != null && cur.url != null && cur.url.startsWith("http") ? cur.url : "")); break;
            }
        }).show();
    }

    void setDesktop(boolean v) {
        desktop = v; store.setFlag("desktop", v);
        for (Tab t : tabs) t.wv.getSettings().setUserAgentString(v ? DESKTOP_UA : null);
        cur.wv.reload();
    }

    void applyThemeSetting(int th) {
        theme = th; store.sp.edit().putInt("theme", th).apply();
        boolean sys = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        dark = th == 2 || (th == 0 && sys);
        applyTheme();
        if (HOME.equals(cur.url)) load(cur, HOME);
    }

    void showSettings() {
        LinearLayout box = openOverlay("الإعدادات");
        ScrollView sv = new ScrollView(this);
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL);
        String[] themes = {"حسب النظام", "فاتح", "داكن"};
        col.addView(row("محرك البحث", ENGINES[engine][0], v -> {
            String[] n = new String[ENGINES.length];
            for (int i = 0; i < n.length; i++) n[i] = ENGINES[i][0];
            new AlertDialog.Builder(this).setSingleChoiceItems(n, engine, (d, w) -> {
                engine = w; store.sp.edit().putInt("engine", w).apply(); d.dismiss();
                if (HOME.equals(cur.url)) load(cur, HOME);
                showSettings();
            }).show();
        }));
        col.addView(row("المظهر", themes[theme], v ->
            new AlertDialog.Builder(this).setSingleChoiceItems(themes, theme, (d, w) -> { d.dismiss(); applyThemeSetting(w); showSettings(); }).show()));
        col.addView(row("حظر الإعلانات: " + (adblock ? "شغال" : "متوقف"),
            (AdBlock.size() + ContentFilter.networkRules) + " قاعدة حظر • " + ContentFilter.cosmeticRules + " قاعدة إخفاء • تم حظر " + blockedCount + " طلب في هذه الجلسة", v -> {
                adblock = !adblock; store.setFlag("adblock", adblock); reinstallAll(); cur.wv.reload(); showSettings(); }));
        col.addView(row("الدروع لهذا الموقع: " + (shieldsOff.contains(hostOf(cur.url)) ? "متوقفة" : "شغالة"), hostOf(cur.url).isEmpty() ? "افتح موقع الأول" : hostOf(cur.url), v -> { toggleShields(); showSettings(); }));
        col.addView(row("إخفاء الريلز والشورتس: " + (noReels ? "شغال" : "متوقف"), "يخفي Reels وShorts في يوتيوب وفيسبوك وإنستجرام", v -> { noReels = !noReels; store.setFlag("noreels", noReels); reinstallAll(); cur.wv.reload(); showSettings(); }));
        col.addView(row("وضع الكمبيوتر: " + (desktop ? "شغال" : "متوقف"), "يطلب النسخة الكاملة من المواقع", v -> { setDesktop(!desktop); showSettings(); }));
        col.addView(row("التحميلات", "عرض الملفات المحملة", v -> showDownloads()));
        col.addView(row("مسح بيانات التصفح", "السجل والكوكيز والكاش", v -> clearData()));
        col.addView(row("عن المتصفح", "كومانجو 0.3.0 • مبني على WebView • بدون إعلانات داخل التطبيق", v -> {}));
        sv.addView(col);
        box.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    void clearData() {
        store.save("history", new ArrayList<>());
        CookieManager.getInstance().removeAllCookies(null);
        WebStorage.getInstance().deleteAllData();
        for (Tab t : tabs) { t.wv.clearCache(true); t.wv.clearHistory(); t.wv.clearFormData(); }
        toast("تم مسح السجل والكوكيز والكاش");
    }

    void share() {
        if (cur == null || cur.url == null || !cur.url.startsWith("http")) return;
        Intent i = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, cur.url);
        startActivity(Intent.createChooser(i, "مشاركة الرابط"));
    }

    void closeFind() { findBar.setVisibility(View.GONE); if (cur != null) cur.wv.clearMatches(); }

    // ---------- Downloads ----------
    void download(String url, String ua, String cd, String mime) {
        try {
            String name = URLUtil.guessFileName(url, cd, mime);
            DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url));
            r.setMimeType(mime);
            r.addRequestHeader("User-Agent", ua);
            String ck = CookieManager.getInstance().getCookie(url);
            if (ck != null) r.addRequestHeader("Cookie", ck);
            r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name);
            ((DownloadManager) getSystemService(DOWNLOAD_SERVICE)).enqueue(r);
            toast("بدأ التحميل: " + name);
        } catch (Exception e) { toast("تعذر بدء التحميل"); }
    }

    // ---------- Lifecycle ----------
    @Override public boolean onKeyDown(int k, KeyEvent e) {
        if (k == KeyEvent.KEYCODE_BACK) {
            if (customView != null) { hideCustom(); return true; }
            if (overlay != null) { closeOverlay(); return true; }
            if (findBar.getVisibility() == View.VISIBLE) { closeFind(); return true; }
            if (cur != null && cur.wv.canGoBack()) { cur.wv.goBack(); return true; }
            if (tabs.size() > 1) { closeTab(cur); return true; }
        }
        return super.onKeyDown(k, e);
    }

    @Override protected void onPause() { super.onPause(); CookieManager.getInstance().flush(); if (cur != null) cur.wv.onPause(); }
    @Override protected void onResume() { super.onResume(); if (cur != null) cur.wv.onResume(); }
}
