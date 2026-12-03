package online.mangoad.apk3rade;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ImageView;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.concurrent.*;

/** One shared client. A hidden WebView solves the host's JS challenge once; plain HTTP then reuses its cookie. */
final class Net {
  static final String HOME = "https://apk3rade.mangoad.online/";
  static Context app; static WebView warm; static String ua;
  static volatile boolean ready; static volatile CountDownLatch latch = new CountDownLatch(1);
  static final Handler main = new Handler(Looper.getMainLooper());
  static final ExecutorService pool = Executors.newFixedThreadPool(4);
  static final LruCache<String, Bitmap> cache = new LruCache<String, Bitmap>(24 * 1024 * 1024) {
    @Override protected int sizeOf(String k, Bitmap b) { return b.getByteCount(); }
  };
  static File apiDir, imgDir;

  static void init(Context c) {
    if (app != null) return;
    app = c.getApplicationContext();
    apiDir = new File(app.getCacheDir(), "api"); imgDir = new File(app.getCacheDir(), "img"); apiDir.mkdirs(); imgDir.mkdirs();
    main.post(() -> { try { ua = WebSettings.getDefaultUserAgent(app); warmUp(); } catch (Throwable t) { ua = null; } });
  }
  static void warmUp() {
    ready = false; latch = new CountDownLatch(1);
    if (warm == null) {
      warm = new WebView(app);
      warm.getSettings().setJavaScriptEnabled(true);
      warm.getSettings().setUserAgentString(ua);
      warm.setWebViewClient(new WebViewClient() {
        @Override public void onPageFinished(WebView v, String url) {
          String ck = android.webkit.CookieManager.getInstance().getCookie(HOME);
          if (ck != null && ck.contains("__test")) { ready = true; latch.countDown(); }
        }
      });
    }
    warm.loadUrl(HOME);
  }
  static void warmSafe() { try { warmUp(); } catch (Throwable t) { } }
  static String ua() { return ua == null ? "Mozilla/5.0 (Linux; Android) EbekArabi" : ua; }
  static String cookie() { String c = android.webkit.CookieManager.getInstance().getCookie(HOME); return c == null ? "" : c; }
  static boolean challenge(byte[] b) {
    String s = new String(b, 0, Math.min(b.length, 400));
    return s.startsWith("<html><body><script") && s.contains("aes.js");
  }
  static void awaitReady() { if (!ready) { try { latch.await(15, TimeUnit.SECONDS); } catch (InterruptedException e) { } } }
  static byte[] getBytes(String url) throws IOException {
    for (int attempt = 0; attempt < 2; attempt++) {
      awaitReady();
      HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
      c.setConnectTimeout(10000); c.setReadTimeout(15000);
      c.setRequestProperty("User-Agent", ua()); c.setRequestProperty("Cookie", cookie()); c.setRequestProperty("Accept-Language", "ar");
      int code = c.getResponseCode();
      if (code >= 400) throw new IOException("HTTP " + code);
      ByteArrayOutputStream o = new ByteArrayOutputStream();
      try (InputStream in = c.getInputStream()) { byte[] buf = new byte[8192]; int n; while ((n = in.read(buf)) > 0) o.write(buf, 0, n); }
      byte[] b = o.toByteArray();
      if (challenge(b)) { if (attempt == 0) { main.post(Net::warmSafe); try { Thread.sleep(300); } catch (InterruptedException e) { } continue; } throw new IOException("blocked by host challenge"); }
      return b;
    }
    throw new IOException("failed");
  }
  static String getString(String url) throws IOException { return new String(getBytes(url), "UTF-8"); }
  static String abs(String u) { if (u == null || u.isEmpty()) return ""; if (u.startsWith("http")) return u; return HOME + (u.startsWith("/") ? u.substring(1) : u); }
  static String hash(String s) { try { byte[] d = MessageDigest.getInstance("SHA-1").digest(s.getBytes()); StringBuilder b = new StringBuilder(); for (byte x : d) b.append(String.format("%02x", x)); return b.toString(); } catch (Exception e) { return "x" + s.hashCode(); } }
  static byte[] readFile(File f) { try (FileInputStream in = new FileInputStream(f)) { byte[] b = new byte[(int) f.length()]; int o = 0, n; while (o < b.length && (n = in.read(b, o, b.length - o)) > 0) o += n; return b; } catch (Exception e) { return null; } }
  static void writeFile(File f, byte[] b) { try (FileOutputStream o = new FileOutputStream(f)) { o.write(b); } catch (Exception e) { } }

  interface Cb<T> { void ok(T v); void fail(String e); }
  static <R> void async(Callable<R> job, Cb<R> cb) {
    pool.execute(() -> {
      try { R r = job.call(); main.post(() -> cb.ok(r)); }
      catch (Exception e) { String m = String.valueOf(e.getMessage()); main.post(() -> cb.fail(m)); }
    });
  }
  /** cache-first: data(json, true) at once if cached, then data(json, false) after the network refresh. */
  interface Swr { void data(String json, boolean cached); void fail(String err, boolean hadCache); }
  static void swr(String url, Swr cb) {
    pool.execute(() -> {
      File f = new File(apiDir, hash(url)); boolean had = false;
      byte[] old = f.exists() ? readFile(f) : null;
      if (old != null) { had = true; String s = new String(old); main.post(() -> cb.data(s, true)); }
      final boolean h = had;
      try {
        String s = Api.MOCK ? Api.mock(url) : getString(url);
        writeFile(f, s.getBytes("UTF-8"));
        if (old == null || !s.equals(new String(old))) main.post(() -> cb.data(s, false));
      } catch (Exception e) { String m = String.valueOf(e.getMessage()); main.post(() -> cb.fail(m, h)); }
    });
  }
  static void clearCache() { for (File d : new File[]{apiDir, imgDir}) { File[] l = d.listFiles(); if (l != null) for (File x : l) x.delete(); } cache.evictAll(); }

  static void image(ImageView v, String url, int maxPx) {
    url = abs(url); v.setTag(url); v.setImageDrawable(null);
    if (url.isEmpty()) return;
    Bitmap hit = cache.get(url);
    if (hit != null) { v.setImageBitmap(hit); return; }
    final String u = url;
    pool.execute(() -> {
      try {
        Bitmap bm = load(u, maxPx);
        if (bm != null) main.post(() -> { if (u.equals(v.getTag())) v.setImageBitmap(bm); });
      } catch (Exception e) { }
    });
  }
  static void prefetch(String url, int maxPx) { String u = abs(url); if (u.isEmpty() || cache.get(u) != null) return; pool.execute(() -> { try { load(u, maxPx); } catch (Exception e) { } }); }
  static Bitmap load(String u, int maxPx) throws IOException {
    Bitmap hit = cache.get(u); if (hit != null) return hit;
    File f = new File(imgDir, hash(u)); byte[] b = f.exists() ? readFile(f) : null;
    if (b == null) { b = getBytes(u); writeFile(f, b); }
    BitmapFactory.Options o = new BitmapFactory.Options(); o.inJustDecodeBounds = true;
    BitmapFactory.decodeByteArray(b, 0, b.length, o);
    int s = 1; while (o.outWidth / (s * 2) >= maxPx) s *= 2;
    o = new BitmapFactory.Options(); o.inSampleSize = s;
    Bitmap bm = BitmapFactory.decodeByteArray(b, 0, b.length, o);
    if (bm != null) cache.put(u, bm);
    return bm;
  }
}
