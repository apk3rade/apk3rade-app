package online.mangoad.apk3rade;

import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.webkit.*;
import android.widget.*;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

final class WebScreen extends Screen {
  String url; WebView web; View offline; boolean failed; SwipeRefreshLayout sw;
  WebScreen(String title, String url) { this.title = title; this.url = url; }
  @Override View create() {
    FrameLayout f = new FrameLayout(a);
    sw = new SwipeRefreshLayout(a); web = new WebView(a); sw.addView(web); f.addView(sw);
    offline = U.errorView(a, "لا يوجد اتصال بالإنترنت", () -> { failed = false; offline.setVisibility(View.GONE); web.reload(); });
    offline.setBackgroundColor(T.bg); offline.setVisibility(View.GONE); f.addView(offline);
    web.setBackgroundColor(T.bg);
    WebSettings s = web.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setAllowFileAccess(false); s.setAllowContentAccess(false);
    s.setUserAgentString(Net.ua);
    sw.setColorSchemeColors(T.accent); sw.setOnRefreshListener(() -> web.reload());
    web.setWebViewClient(new WebViewClient() {
      @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
        Uri u = r.getUrl(); String h = u.getHost();
        if (h != null && ("https".equals(u.getScheme())) && h.endsWith("mangoad.online")) return false;
        try { a.startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception e) { } return true;
      }
      @Override public void onPageStarted(WebView v, String u, android.graphics.Bitmap b) { failed = false; }
      @Override public void onPageFinished(WebView v, String u) { sw.setRefreshing(false); offline.setVisibility(failed ? View.VISIBLE : View.GONE); }
      @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) { if (r.isForMainFrame()) { failed = true; offline.setVisibility(View.VISIBLE); sw.setRefreshing(false); } }
    });
    web.setDownloadListener((u, ua, cd, mime, len) -> {
      try {
        android.app.DownloadManager.Request q = new android.app.DownloadManager.Request(Uri.parse(u));
        q.addRequestHeader("Cookie", CookieManager.getInstance().getCookie(u)); q.addRequestHeader("User-Agent", ua); q.setMimeType(mime);
        q.setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
        q.setDestinationInExternalPublicDir(android.os.Environment.DIRECTORY_DOWNLOADS, URLUtil.guessFileName(u, cd, mime));
        ((android.app.DownloadManager) a.getSystemService(android.content.Context.DOWNLOAD_SERVICE)).enqueue(q); Toast.makeText(a, "بدأ التنزيل", Toast.LENGTH_SHORT).show();
      } catch (Exception e) { try { a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u))); } catch (Exception x) { } }
    });
    web.loadUrl(url);
    return f;
  }
  @Override boolean onBack() { if (web != null && web.canGoBack()) { web.goBack(); return true; } return false; }
}
