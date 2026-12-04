package online.mangoad.mangopdf;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Our own interstitial ads, Lite only. Nothing comes from an ad network: the store's
 * own API hands us one ad, we draw it, and we tell the store when it was shown and tapped.
 *
 * The store sits behind a JS challenge, so every request goes through a WebView, which
 * solves the challenge once and keeps the cookie for the image and the beacons.
 */
public final class Ads {
  static final String BASE = "https://apk3rade.mangoad.online/";
  static final String API = BASE + "app-api.php";
  static final String APP = "online.mangoad.mangopdf";

  private static boolean showing;
  private static long lastAny;

  /** Gold never shows ads. */
  public static boolean allowed() { return !BuildConfig.GOLD; }

  static SharedPreferences prefs(Context c) { return c.getSharedPreferences("ads", Context.MODE_PRIVATE); }

  /** Ask the store for an interstitial and show one if it is due. Safe to call often. */
  public static void maybeShow(final Activity a) {
    if (!allowed() || a == null || a.isFinishing() || showing) return;
    if (System.currentTimeMillis() - lastAny < 60_000L) return;
    final String url = API + "?a=ads&placement=interstitial&app=" + APP;
    fetch(a, url, new Callback() {
      @Override public void onJson(String json) {
        Ad ad = pick(a, json);
        if (ad != null) show(a, ad);
      }
    });
  }

  /** One ad from the payload that is due under its own frequency_minutes. */
  static Ad pick(Context c, String json) {
    if (json == null) return null;
    try {
      int start = json.indexOf('{');
      if (start < 0) return null;
      JSONObject o = new JSONObject(json.substring(start));
      JSONArray arr = o.optJSONArray("ads");
      if (arr == null || arr.length() == 0) return null;
      long now = System.currentTimeMillis();
      for (int i = 0; i < arr.length(); i++) {
        JSONObject j = arr.optJSONObject(i);
        if (j == null) continue;
        Ad ad = Ad.from(j);
        if (ad == null || ad.id == null) continue;
        long last = prefs(c).getLong("last_" + ad.id, 0L);
        long gap = Math.max(1, ad.frequencyMinutes) * 60_000L;
        if (now - last >= gap) return ad;
      }
    } catch (Throwable ignored) { }
    return null;
  }

  /** Fetch a JSON body through a WebView so the site's challenge is satisfied. */
  static void fetch(final Activity a, final String url, final Callback cb) {
    try {
      final WebView w = new WebView(a);
      WebSettings s = w.getSettings();
      s.setJavaScriptEnabled(true);
      s.setDomStorageEnabled(true);
      w.setWebViewClient(new WebViewClient() {
        @Override public void onPageFinished(WebView v, String u) {
          // The first load can be the challenge page; once the page settles, read its text.
          v.evaluateJavascript("document.body?document.body.innerText:''", value -> {
            String json = unquote(value);
            if (json != null && json.trim().startsWith("{")) {
              cb.onJson(json);
              try { v.destroy(); } catch (Throwable ignored) { }
            }
          });
        }
      });
      w.loadUrl(url);
      w.postDelayed(() -> { try { w.destroy(); } catch (Throwable ignored) { } }, 15_000L);
    } catch (Throwable ignored) { }
  }

  /** evaluateJavascript hands back a JSON string literal. */
  static String unquote(String v) {
    if (v == null) return null;
    try { return new JSONArray("[" + v + "]").optString(0); } catch (Throwable t) { return null; }
  }


  static void show(final Activity a, final Ad ad) {
    if (!allowed() || a == null || a.isFinishing() || showing) return;
    showing = true;
    lastAny = System.currentTimeMillis();
    if (ad.id != null) prefs(a).edit().putLong("last_" + ad.id, lastAny).apply();

    final Dialog d = new Dialog(a);
    d.requestWindowFeature(Window.FEATURE_NO_TITLE);
    final FrameLayout root = new FrameLayout(a);
    root.setBackgroundColor(Theme.dark ? 0xFF0B0A09 : 0xFFFAF7F2);
    root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

    // The creative is native so it draws the same everywhere; the picture, when there is
    // one, comes through a WebView so it is fetched with the challenge cookie.
    final WebView[] img = new WebView[1];
    LinearLayout col = Ui.col(a);
    col.setPadding(Theme.dp(a, 20), Theme.dp(a, 64), Theme.dp(a, 20), Theme.dp(a, 110));
    // A creative with no picture reads better in the middle of the screen than at the top.
    if (ad.image == null || ad.image.isEmpty()) col.setGravity(Gravity.CENTER_VERTICAL);
    if (ad.image != null && !ad.image.isEmpty()) {
      try {
        WebView v = new WebView(a);
        WebSettings s = v.getSettings();
        s.setJavaScriptEnabled(false);
        s.setLoadsImagesAutomatically(true);
        s.setDomStorageEnabled(true);
        v.setBackgroundColor(Color.TRANSPARENT);
        v.loadDataWithBaseURL(BASE, "<html><body style='margin:0;background:transparent'>"
            + "<img src=\"" + esc(ad.image) + "\" style='width:100%;display:block;border-radius:14px'></body></html>",
            "text/html", "UTF-8", null);
        img[0] = v;
        col.addView(v, new LinearLayout.LayoutParams(-1, Theme.dp(a, 240)));
        col.addView(Ui.gap(a, 18));
      } catch (Throwable ignored) { }
    }
    TextView tag = Ui.tv(a, "إعلان", 11.5f, Theme.faint, 600, 16);
    tag.setBackground(Ui.bg(a, Theme.dark ? 0x1AFFFFFF : 0x14000000, 99, 0));
    tag.setPadding(Theme.dp(a, 10), Theme.dp(a, 3), Theme.dp(a, 10), Theme.dp(a, 3));
    LinearLayout.LayoutParams tp0 = new LinearLayout.LayoutParams(-2, -2);
    tp0.gravity = Gravity.END;
    col.addView(tag, tp0);
    TextView title = Ui.tv(a, ad.title == null ? "" : ad.title, 23, Theme.text, 700, 34);
    title.setPadding(0, Theme.dp(a, 14), 0, 0);
    col.addView(title);
    TextView body = Ui.tv(a, ad.text == null ? "" : ad.text, 15, Theme.muted, 400, 25);
    body.setPadding(0, Theme.dp(a, 10), 0, 0);
    col.addView(body);
    root.addView(col, new FrameLayout.LayoutParams(-1, -1));

    // close: dead until the ad has been up for its own seconds
    final TextView close = new TextView(a);
    close.setText("×");
    close.setTextSize(22);
    close.setGravity(Gravity.CENTER);
    close.setTextColor(Theme.text);
    close.setBackground(Ui.bg(a, Theme.surface, 999, Theme.line));
    close.setAlpha(0.45f);
    FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(Theme.dp(a, 40), Theme.dp(a, 40), Gravity.TOP | Gravity.END);
    cp.setMargins(Theme.dp(a, 16), Theme.dp(a, 16), Theme.dp(a, 16), 0);
    root.addView(close, cp);

    // call to action
    final TextView cta = new TextView(a);
    cta.setText(ad.cta == null || ad.cta.isEmpty() ? "اعرف أكثر" : ad.cta);
    cta.setTextSize(15);
    cta.setTypeface(Theme.face(700));
    cta.setTextColor(Theme.onPrimary);
    cta.setGravity(Gravity.CENTER);
    cta.setBackground(Ui.bg(a, Theme.primary, 14, 0));
    cta.setAlpha(0.45f);
    FrameLayout.LayoutParams tp = new FrameLayout.LayoutParams(-1, Theme.dp(a, 50), Gravity.BOTTOM);
    tp.setMargins(Theme.dp(a, 20), 0, Theme.dp(a, 20), Theme.dp(a, 26));
    root.addView(cta, tp);

    final boolean[] open = {false};
    final Handler h = new Handler(Looper.getMainLooper());
    final int total = Math.max(1, ad.seconds);
    final long start = System.currentTimeMillis();
    h.post(new Runnable() {
      @Override public void run() {
        long left = total - (System.currentTimeMillis() - start) / 1000L;
        if (left > 0) {
          close.setText(String.valueOf(Arabic.num((int) left)));
          close.setTextSize(14);
          h.postDelayed(this, 250);
          return;
        }
        if (open[0]) return;
        open[0] = true;
        close.setText("×");
        close.setTextSize(22);
        close.setAlpha(1f);
        cta.setAlpha(1f);
      }
    });

    close.setOnClickListener(v -> { if (open[0]) { try { d.dismiss(); } catch (Throwable ignored) { } } });
    cta.setOnClickListener(v -> {
      if (!open[0]) return;
      hit(a, "a=ad_click&placement=interstitial&app=" + APP + "&ad=" + Uri.encode(ad.id));
      try { a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(ad.url))); } catch (Throwable ignored) { }
      try { d.dismiss(); } catch (Throwable ignored) { }
    });
    d.setOnDismissListener(x -> { showing = false; try { if (img[0] != null) img[0].destroy(); } catch (Throwable ignored) { } });
    d.setContentView(root);
    Window win = d.getWindow();
    if (win != null) {
      win.setBackgroundDrawable(new ColorDrawable(0xFF000000));
      win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
      win.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
      WindowManager.LayoutParams at = win.getAttributes();
      at.dimAmount = 0.6f;
    }
    d.setCanceledOnTouchOutside(false);
    d.show();
    hit(a, "a=ad_view&placement=interstitial&app=" + APP + "&ad=" + Uri.encode(ad.id));
  }

  /** Tell the store an ad was shown or tapped. Fire and forget, through the same challenge. */
  static void hit(final Activity a, final String query) {
    try {
      final WebView w = new WebView(a);
      WebSettings s = w.getSettings();
      s.setJavaScriptEnabled(true);
      s.setDomStorageEnabled(true);
      w.setWebViewClient(new WebViewClient());
      w.loadUrl(API + "?" + query);
      w.postDelayed(() -> { try { w.destroy(); } catch (Throwable ignored) { } }, 12_000L);
    } catch (Throwable ignored) { }
  }

  static String esc(String s) {
    if (s == null) return "";
    return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
  }

  /** The ad itself, drawn in the site's own origin so its image and cookies work. */
  static String creative(Ad ad) {
    String bg = Theme.dark ? "#0B0A09" : "#FAF7F2";
    String fg = Theme.dark ? "#F6F0E9" : "#1A1512";
    String mut = Theme.dark ? "#A99B8D" : "#6C6157";
    StringBuilder b = new StringBuilder();
    b.append("<!doctype html><html dir=rtl><head><meta charset=utf-8>")
     .append("<meta name=viewport content='width=device-width,initial-scale=1'>")
     .append("<style>html,body{margin:0;padding:0;background:").append(bg).append(";color:").append(fg).append(";")
     .append("font-family:sans-serif}img{width:100%;display:block}")
     .append(".w{padding:22px 20px 120px}h1{font-size:22px;margin:0 0 10px}p{font-size:15px;line-height:1.7;color:")
     .append(mut).append(";margin:0}.tag{display:inline-block;font-size:11px;letter-spacing:.5px;color:")
     .append(mut).append(";border:1px solid ").append(mut).append(";border-radius:99px;padding:3px 10px;margin-bottom:14px}")
     .append("</style></head><body>");
    if (ad.image != null && !ad.image.isEmpty()) {
      b.append("<img src=\"").append(esc(ad.image)).append("\" alt=\"\">");
    }
    b.append("<div class=w><div class=tag>إعلان</div>");
    if (ad.title != null && !ad.title.isEmpty()) b.append("<h1>").append(esc(ad.title)).append("</h1>");
    if (ad.text != null && !ad.text.isEmpty()) b.append("<p>").append(esc(ad.text)).append("</p>");
    b.append("</div></body></html>");
    return b.toString();
  }

  /** Test hook: show an interstitial with a made-up ad, no network. False when nothing was shown. */
  public static boolean preview(Activity a) {
    if (!allowed()) return false;
    Ad ad = new Ad();
    ad.id = "preview";
    ad.title = "متجر مانجو اد";
    ad.text = "كل تطبيقاتنا في مكان واحد: مانجو جاليري، مانجو PDF، وأدوات المطورين. تحديثات وميزات جديدة كل أسبوع.";
    ad.image = null;
    ad.cta = "افتح المتجر";
    ad.url = BASE;
    ad.seconds = 5;
    ad.frequencyMinutes = 60;
    show(a, ad);
    return true;
  }

  interface Callback { void onJson(String json); }

  static final class Ad {
    String id, title, text, image, url, cta;
    int seconds = 5, frequencyMinutes = 30;

    static Ad from(JSONObject j) {
      Ad a = new Ad();
      a.id = j.optString("id", null);
      a.title = j.optString("title", "");
      a.text = j.optString("text", "");
      a.image = j.optString("image", "");
      a.url = j.optString("url", "");
      a.cta = j.optString("cta", "");
      a.seconds = j.optInt("seconds", 5);
      a.frequencyMinutes = j.optInt("frequency_minutes", 30);
      return a;
    }
  }
}
