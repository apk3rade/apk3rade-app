package online.mangoad.core;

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
public final class Net {
  public static final String HOME = "https://apk3rade.mangoad.online/";
  public static Context app; static WebView warm; public static String ua;
  public static volatile boolean ready; static volatile CountDownLatch latch = new CountDownLatch(1);
  public static final Handler main = new Handler(Looper.getMainLooper());
  public static final ExecutorService pool = Executors.newFixedThreadPool(4);
  /** Images only: keeps a hanging download from ever delaying an API call on the shared pool. */
  public static final ExecutorService imgPool = Executors.newFixedThreadPool(3);
  public static final LruCache<String, Bitmap> cache = new LruCache<String, Bitmap>(24 * 1024 * 1024) {
    @Override protected int sizeOf(String k, Bitmap b) { return b.getByteCount(); }
  };
  public static File apiDir, imgDir;

  public static void init(Context c) {
    if (app != null) return;
    app = c.getApplicationContext();
    apiDir = new File(app.getCacheDir(), "api"); imgDir = new File(app.getCacheDir(), "img"); apiDir.mkdirs(); imgDir.mkdirs();
    main.post(() -> { try { ua = WebSettings.getDefaultUserAgent(app); warmUp(); } catch (Throwable t) { ua = null; } });
  }
  public static void warmUp() {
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
  public static void warmSafe() { try { warmUp(); } catch (Throwable t) { } }
  public static String ua() { return ua == null ? "Mozilla/5.0 (Linux; Android) EbekArabi" : ua; }
  public static String cookie() { String c = android.webkit.CookieManager.getInstance().getCookie(HOME); return c == null ? "" : c; }
  public static boolean challenge(byte[] b) {
    String s = new String(b, 0, Math.min(b.length, 400));
    return s.startsWith("<html><body><script") && s.contains("aes.js");
  }
  public static void awaitReady() { if (!ready) { try { latch.await(15, TimeUnit.SECONDS); } catch (InterruptedException e) { } } }
  public static volatile boolean offline; // tests only
  public static byte[] getBytes(String url) throws IOException { return getBytes(url, 10000, 15000, true); }
  /** Image loads use their own pool and a short leash: a host that never answers must die, not hold a thread. */
  public static byte[] getBytes(String url, int connectMs, int readMs, boolean waitForUa) throws IOException {
    if (offline) throw new IOException("offline");
    for (int attempt = 0; attempt < 2; attempt++) {
      if (waitForUa) awaitReady();
      HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
      c.setConnectTimeout(connectMs); c.setReadTimeout(readMs);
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

  public interface Body { void write(java.io.OutputStream o) throws IOException; }
  public static final class Resp { public int code; public byte[] body; public String text() { try { return new String(body, "UTF-8"); } catch (Exception e) { return ""; } } }
  /** Any-method request through the same host-challenge path as getBytes: cookie + user agent, HTML challenge detected and retried once. 4xx/5xx are returned, not thrown. */
  public static Resp request(String method, String url, java.util.Map<String, String> headers, String contentType, Body body) throws IOException {
    if (offline) throw new IOException("offline");
    for (int attempt = 0; attempt < 2; attempt++) {
      awaitReady();
      HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
      c.setConnectTimeout(15000); c.setReadTimeout(body != null ? 120000 : 20000); c.setRequestMethod(method);
      c.setRequestProperty("User-Agent", ua()); c.setRequestProperty("Cookie", cookie()); c.setRequestProperty("Accept-Language", "ar"); c.setRequestProperty("Accept", "application/json");
      if (headers != null) for (java.util.Map.Entry<String, String> h : headers.entrySet()) c.setRequestProperty(h.getKey(), h.getValue());
      if (body != null) { c.setDoOutput(true); c.setChunkedStreamingMode(64 * 1024); if (contentType != null) c.setRequestProperty("Content-Type", contentType); try (OutputStream o = c.getOutputStream()) { body.write(o); } }
      int code = c.getResponseCode();
      InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
      ByteArrayOutputStream o = new ByteArrayOutputStream();
      if (in != null) try (InputStream i = in) { byte[] buf = new byte[8192]; int n; while ((n = i.read(buf)) > 0) o.write(buf, 0, n); }
      byte[] b = o.toByteArray();
      if (challenge(b)) { if (attempt == 0) { main.post(Net::warmSafe); try { Thread.sleep(300); } catch (InterruptedException e) { } continue; } throw new IOException("blocked by host challenge"); }
      Resp r = new Resp(); r.code = code; r.body = b; return r;
    }
    throw new IOException("failed");
  }
  public static String getString(String url) throws IOException { return new String(getBytes(url), "UTF-8"); }
  public static String abs(String u) { if (u == null || u.isEmpty()) return ""; if (u.startsWith("http")) return u; return HOME + (u.startsWith("/") ? u.substring(1) : u); }
  public static String hash(String s) { try { byte[] d = MessageDigest.getInstance("SHA-1").digest(s.getBytes()); StringBuilder b = new StringBuilder(); for (byte x : d) b.append(String.format("%02x", x)); return b.toString(); } catch (Exception e) { return "x" + s.hashCode(); } }
  public static byte[] readFile(File f) { try (FileInputStream in = new FileInputStream(f)) { byte[] b = new byte[(int) f.length()]; int o = 0, n; while (o < b.length && (n = in.read(b, o, b.length - o)) > 0) o += n; return b; } catch (Exception e) { return null; } }
  public static void writeFile(File f, byte[] b) { try (FileOutputStream o = new FileOutputStream(f)) { o.write(b); } catch (Exception e) { } }

  public interface Cb<T> { void ok(T v); void fail(String e); }
  public static <R> void async(Callable<R> job, Cb<R> cb) {
    pool.execute(() -> {
      try { R r = job.call(); main.post(() -> { try { cb.ok(r); } catch (Throwable t) { android.util.Log.w("EBEK", "cb", t); } }); }
      catch (Throwable e) { String m = String.valueOf(e.getMessage()); main.post(() -> { try { cb.fail(m); } catch (Throwable t) { android.util.Log.w("EBEK", "cb", t); } }); }
    });
  }
  /** cache-first: data(json, true) at once if cached, then data(json, false) after the network refresh. */
  public interface Swr { void data(String json, boolean cached); void fail(String err, boolean hadCache); }
  public static void swr(String url, Swr cb) {
    pool.execute(() -> {
      File f = new File(apiDir, hash(url)); boolean had = false;
      byte[] old = f.exists() ? readFile(f) : null;
      if (old != null) { had = true; String s = new String(old, java.nio.charset.StandardCharsets.UTF_8); main.post(() -> { try { cb.data(s, true); } catch (Throwable t) { android.util.Log.w("EBEK", "cb", t); } }); }
      final boolean h = had;
      try {
        String s = Api.MOCK ? Api.mock(url) : getString(url);
        writeFile(f, s.getBytes("UTF-8"));
        if (old == null || !s.equals(new String(old, java.nio.charset.StandardCharsets.UTF_8))) main.post(() -> { try { cb.data(s, false); } catch (Throwable t) { android.util.Log.w("EBEK", "cb", t); } });
      } catch (Throwable e) { String m = String.valueOf(e.getMessage()); main.post(() -> { try { cb.fail(m, h); } catch (Throwable t) { android.util.Log.w("EBEK", "cb", t); } }); }
    });
  }
  public static void clearCache() { for (File d : new File[]{apiDir, imgDir}) { File[] l = d.listFiles(); if (l != null) for (File x : l) x.delete(); } cache.evictAll(); }

  public static void image(ImageView v, String url, int maxPx) {
    url = abs(url); v.setTag(url); v.setImageDrawable(null);
    if (url.isEmpty()) return;
    Bitmap hit = cache.get(url);
    if (hit != null) { v.setImageBitmap(hit); return; }
    final String u = url;
    imgPool.execute(() -> {
      try {
        Bitmap bm = load(u, maxPx);
        if (bm != null) main.post(() -> { if (u.equals(v.getTag())) v.setImageBitmap(bm); });
      } catch (Exception e) { }
    });
  }
  public static void prefetch(String url, int maxPx) { String u = abs(url); if (u.isEmpty() || cache.get(u) != null) return; imgPool.execute(() -> { try { load(u, maxPx); } catch (Exception e) { } }); }
  public static Bitmap load(String u, int maxPx) throws IOException {
    Bitmap hit = cache.get(u); if (hit != null) return hit;
    File f = new File(imgDir, hash(u)); byte[] b = f.exists() ? readFile(f) : null;
    if (b == null) { b = getBytes(u, 5000, 8000, false); writeFile(f, b); }
    BitmapFactory.Options o = new BitmapFactory.Options(); o.inJustDecodeBounds = true;
    BitmapFactory.decodeByteArray(b, 0, b.length, o);
    int s = 1; while (o.outWidth / (s * 2) >= maxPx) s *= 2;
    o = new BitmapFactory.Options(); o.inSampleSize = s;
    Bitmap bm = BitmapFactory.decodeByteArray(b, 0, b.length, o);
    if (bm != null) cache.put(u, bm);
    return bm;
  }
}
