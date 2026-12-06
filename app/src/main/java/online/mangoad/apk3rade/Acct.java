package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.content.Context;
import org.json.*;
import java.io.*;
import java.net.*;
import java.util.*;

/**
 * The store's account and app-service calls. Everything here talks to app-api.php, the same host and
 * cookie the rest of the app already uses, so a signed-in session is the site's own session.
 * A call that the store has not answered yet (endpoint absent) fails with "unavailable" rather than
 * pretending anything: the screens say so and offer a retry.
 */
final class Acct {
  static final class User {
    int id; String name = "", email = "", plan = ""; boolean member;
    boolean signedIn() { return id > 0; }
  }
  static final class Ad { int id; String title = "", image = "", url = ""; int seconds, every; }
  static final class Dl { int wait; String url = ""; boolean member; }

  static final class Err extends Exception {
    final String code;
    Err(String c) { super(c); code = c; }
  }

  static User user;
  static boolean asked;

  static String api(String q) { return Net.HOME + "app-api.php?a=" + q; }

  // ---------- parsing ----------
  static User user(JSONObject o) {
    if (o == null) return null;
    User u = new User();
    u.id = o.optInt("id", 0);
    u.name = o.optString("name", "").trim();
    u.email = o.optString("email", "").trim();
    u.plan = o.optString("membership", "").trim();
    u.member = !u.plan.isEmpty() && !"none".equalsIgnoreCase(u.plan) && !"free".equalsIgnoreCase(u.plan);
    return u.id > 0 ? u : null;
  }

  static JSONObject obj(String body) throws Err {
    String s = body == null ? "" : body.trim();
    if (!s.startsWith("{")) throw new Err("unavailable"); // an HTML page means the endpoint is not there
    try { return new JSONObject(s); } catch (Exception e) { throw new Err("unavailable"); }
  }

  // ---------- http ----------
  static String post(String url, Map<String, String> form) throws Err {
    try {
      Net.awaitReady();
      HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
      c.setRequestMethod("POST"); c.setDoOutput(true);
      c.setConnectTimeout(12000); c.setReadTimeout(20000);
      c.setRequestProperty("User-Agent", Net.ua());
      c.setRequestProperty("Cookie", Net.cookie());
      c.setRequestProperty("Accept-Language", "ar");
      c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
      c.setRequestProperty("X-Requested-With", "apk3rade-app");
      StringBuilder b = new StringBuilder();
      for (Map.Entry<String, String> e : form.entrySet()) {
        if (b.length() > 0) b.append('&');
        b.append(URLEncoder.encode(e.getKey(), "UTF-8")).append('=').append(URLEncoder.encode(e.getValue(), "UTF-8"));
      }
      byte[] out = b.toString().getBytes("UTF-8");
      c.setFixedLengthStreamingMode(out.length);
      try (OutputStream o = c.getOutputStream()) { o.write(out); }
      int code = c.getResponseCode();
      InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
      ByteArrayOutputStream o = new ByteArrayOutputStream();
      if (in != null) try (InputStream i = in) { byte[] buf = new byte[8192]; int n; while ((n = i.read(buf)) > 0) o.write(buf, 0, n); }
      String s = new String(o.toByteArray(), "UTF-8");
      if (code >= 500) throw new Err("server");
      return s;
    } catch (Err e) { throw e; } catch (Exception e) { throw new Err("network"); }
  }

  static String get(String url) throws Err {
    try { return Net.getString(url); }
    catch (Exception e) { throw new Err("network"); }
  }

  // ---------- account ----------
  static User me() throws Err {
    JSONObject r = obj(get(api("me")));
    if (!r.has("user")) throw new Err("unavailable");
    asked = true;
    user = user(r.optJSONObject("user"));
    save();
    return user;
  }

  static User login(String email, String pass) throws Err {
    Map<String, String> f = new LinkedHashMap<>();
    f.put("email", email); f.put("password", pass);
    JSONObject r = obj(post(api("login"), f));
    if (!r.optBoolean("ok", false)) throw new Err(r.optString("error", "bad_credentials"));
    user = user(r.optJSONObject("user"));
    if (user == null) throw new Err("server");
    asked = true; save(); return user;
  }

  static User register(String name, String email, String pass) throws Err {
    Map<String, String> f = new LinkedHashMap<>();
    f.put("name", name); f.put("email", email); f.put("password", pass);
    JSONObject r = obj(post(api("register"), f));
    if (!r.optBoolean("ok", false)) throw new Err(r.optString("error", "server"));
    user = user(r.optJSONObject("user"));
    if (user == null) throw new Err("server");
    asked = true; save(); return user;
  }

  static void logout() {
    user = null; save();
    try {
      Map<String, String> f = new LinkedHashMap<>();
      post(api("logout"), f);
    } catch (Throwable t) { }
  }

  // ---------- ads ----------
  static List<Ad> ads() throws Err { return ads("app_banner"); }

  static List<Ad> interstitials() throws Err { return ads("interstitial"); }

  static List<Ad> ads(String placement) throws Err {
    Context c = T.app;
    String pkg = c == null ? "" : c.getPackageName();
    JSONObject r = obj(get(api("ads&placement=" + placement + "&app=" + Api.q(pkg))));
    JSONArray a = r.optJSONArray("ads");
    List<Ad> out = new ArrayList<>();
    if (a == null) return out;
    for (int i = 0; i < a.length(); i++) {
      JSONObject o = a.optJSONObject(i); if (o == null) continue;
      if (!o.optBoolean("active", true)) continue;
      Ad d = new Ad();
      d.id = o.optInt("id", 0);
      d.title = o.optString("title", "").trim();
      if (d.title.isEmpty()) d.title = o.optString("text", "").trim();
      d.image = Net.abs(o.optString("image", "").trim());
      d.url = o.optString("url", "").trim();
      d.seconds = Math.max(0, o.optInt("seconds", 5));
      d.every = Math.max(0, o.optInt("frequency_minutes", 0));
      if (d.image.isEmpty() || d.url.isEmpty()) continue; // an ad without a picture or a target is not an ad
      out.add(d);
    }
    return out;
  }

  /** Counted when the banner is actually on screen. */
  static void adView(int id) {
    if (id <= 0) return;
    Net.pool.execute(() -> { try { get(api("ad_view&id=" + id)); } catch (Throwable t) { } });
  }

  static void adClick(int id) {
    if (id <= 0) return;
    Net.pool.execute(() -> { try { get(api("ad_click&id=" + id)); } catch (Throwable t) { } });
  }

  // ---------- download ----------
  /** Raw GET that keeps the HTTP status, so a member-only app can say exactly what it needs. */
  static String getStatus(String url, int[] codeOut) throws Err {
    for (int attempt = 0; attempt < 2; attempt++) {
      try {
        Net.awaitReady();
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(12000); c.setReadTimeout(20000);
        c.setRequestProperty("User-Agent", Net.ua());
        c.setRequestProperty("Cookie", Net.cookie());
        c.setRequestProperty("Accept-Language", "ar");
        c.setRequestProperty("X-Requested-With", "apk3rade-app");
        int code = c.getResponseCode(); codeOut[0] = code;
        InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        if (in != null) try (InputStream i = in) { byte[] buf = new byte[8192]; int n; while ((n = i.read(buf)) > 0) o.write(buf, 0, n); }
        byte[] raw = o.toByteArray();
        // a challenge page served with 200 is not an answer: warm the WebView again and ask once more
        if (code < 400 && !Net.json(raw) && attempt == 0) { Net.warmSafe(); try { Thread.sleep(400); } catch (InterruptedException e) { } continue; }
        return new String(raw, "UTF-8");
      } catch (Exception e) { throw new Err("network"); }
    }
    throw new Err("network");
  }

  static Dl dl(String slug) throws Err {
    int[] code = {0};
    String body = getStatus(api("dl&slug=" + Api.q(slug)), code);
    if (code[0] == 401) throw new Err("login_required");
    if (code[0] == 403) throw new Err("membership_required");
    if (code[0] == 404) throw new Err("not_found");
    if (code[0] >= 400) throw new Err("network");
    JSONObject r = obj(body);
    Dl d = new Dl();
    d.wait = Math.max(0, r.optInt("wait", 0));
    d.member = r.optBoolean("member", false);
    d.url = Net.abs(r.optString("url", "").trim());
    if (!d.member && (d.url.isEmpty() || !Net.trusted(d.url))) throw new Err("unavailable");
    return d;
  }

  // ---------- in-store purchase ----------
  static final class Method { String id = "", label = "", account = "", holder = ""; }
  static final class Req { String status = "", note = "", method = "", reference = "", slug = "", name = "", date = "", amount = "", currency = ""; }
  static final class Purchase {
    String slug = "", name = "", icon = "", version = "", reason = "", instructions = "", currency = "";
    double amount; boolean available, loggedIn, owned;
    Req request; List<Method> methods = new ArrayList<>();
    /** The Buy button shows only when the store says so and the account does not own the app already. */
    boolean canBuy() { return available && !owned && amount > 0; }
    boolean pending() { return request != null && "pending".equals(request.status); }
  }

  static Req req(JSONObject o) {
    if (o == null) return null;
    Req r = new Req();
    r.status = o.optString("status", "").trim().toLowerCase(Locale.US);
    r.note = o.isNull("admin_note") ? "" : o.optString("admin_note", "").trim();
    r.method = o.optString("method", "").trim();
    r.reference = o.optString("reference", "").trim();
    r.slug = o.optString("slug", o.optString("app_slug", "")).trim();
    r.name = o.optString("name", "").trim();
    r.date = o.optString("created_at", "").trim();
    r.amount = o.isNull("amount") ? "" : o.optString("amount", "").trim();
    r.currency = o.isNull("currency") ? "" : o.optString("currency", "").trim();
    return r.status.isEmpty() ? null : r;
  }

  static Purchase purchase(JSONObject r) {
    Purchase p = new Purchase();
    JSONObject app = r.optJSONObject("app");
    if (app != null) { p.slug = app.optString("slug", ""); p.name = app.optString("name", ""); p.icon = Net.abs(app.optString("icon_url", "")); p.version = app.optString("version", ""); }
    p.available = r.optBoolean("available", false);
    p.reason = r.optString("reason", "");
    JSONObject pr = r.optJSONObject("price");
    if (pr != null) { p.amount = pr.optDouble("amount", 0); p.currency = pr.optString("currency", ""); }
    p.loggedIn = r.optBoolean("logged_in", false);
    p.owned = r.optBoolean("owned", false);
    if (!p.slug.isEmpty()) { if (p.owned) ownedSlugs.add(p.slug); else ownedSlugs.remove(p.slug); }
    p.request = req(r.optJSONObject("request"));
    p.instructions = r.isNull("instructions") ? "" : r.optString("instructions", "").trim();
    JSONArray m = r.optJSONArray("methods");
    if (m != null) for (int i = 0; i < m.length(); i++) {
      JSONObject o = m.optJSONObject(i); if (o == null || o.optString("id", "").isEmpty()) continue;
      Method d = new Method(); d.id = o.optString("id", ""); d.label = o.optString("label", d.id); d.account = o.optString("account", ""); d.holder = o.optString("holder", "");
      p.methods.add(d);
    }
    return p;
  }

  // ---------- gateway payment ----------
  /** Where the store sends this account to pay for an app at its current price. */
  static final class PayLink { String url = "", token = "", currency = ""; double amount; }

  /** Apps this account owns, as the store has confirmed them. A download never starts for a paid app outside this. */
  static final java.util.Set<String> ownedSlugs = java.util.Collections.synchronizedSet(new java.util.LinkedHashSet<String>());
  static boolean owned(String slug) { return slug != null && !slug.isEmpty() && ownedSlugs.contains(slug); }

  /** A payment page may live on the gateway's own host, so this is any https page, not only our own. */
  static boolean gatewayUrl(String u) {
    try {
      java.net.URI x = new java.net.URI(u);
      return "https".equalsIgnoreCase(x.getScheme()) && x.getHost() != null && x.getHost().contains(".");
    } catch (Exception e) { return false; }
  }

  /**
   * Ask the store for a payment page for this app. It answers with the page to open; nothing is granted
   * until the gateway confirms and the store marks the account as owning the app.
   */
  static PayLink payStart(String slug) throws Err {
    int[] code = {0};
    String body = getStatus(api("pay_start&slug=" + Api.q(slug)), code);
    if (code[0] == 404) throw new Err("unavailable"); // the store has no gateway action yet
    if (code[0] == 401) throw new Err("login_required");
    if (code[0] >= 500) throw new Err("server");
    JSONObject r = obj(body);
    if (r.has("error")) throw new Err(r.optString("error", "server"));
    PayLink p = new PayLink();
    p.url = r.optString("url", "").trim();
    p.token = r.optString("token", "");
    p.currency = r.optString("currency", "");
    p.amount = r.optDouble("amount", 0);
    if (!gatewayUrl(p.url)) throw new Err("unavailable");
    return p;
  }

  static Purchase purchaseInfo(String slug) throws Err {
    int[] code = {0};
    String body = getStatus(api("purchase_info&slug=" + Api.q(slug)), code);
    if (code[0] == 404) throw new Err("not_found");
    if (code[0] >= 500) throw new Err("server");
    JSONObject r = obj(body);
    if (r.has("error")) throw new Err(r.optString("error", "server"));
    return purchase(r);
  }

  static List<Req> purchaseStatus() throws Err {
    int[] code = {0};
    String body = getStatus(api("purchase_status"), code);
    if (code[0] == 401) throw new Err("login_required");
    if (code[0] >= 400) throw new Err("server");
    JSONObject r = obj(body);
    List<Req> out = new ArrayList<>();
    JSONArray a = r.optJSONArray("requests");
    if (a != null) for (int i = 0; i < a.length(); i++) { Req q = req(a.optJSONObject(i)); if (q != null) out.add(q); }
    return out;
  }

  static List<String[]> entitlements() throws Err {
    int[] code = {0};
    String body = getStatus(api("entitlements"), code);
    if (code[0] == 401) throw new Err("login_required");
    if (code[0] >= 400) throw new Err("server");
    JSONObject r = obj(body);
    List<String[]> out = new ArrayList<>();
    JSONArray a = r.optJSONArray("entitlements");
    if (a != null) for (int i = 0; i < a.length(); i++) { JSONObject o = a.optJSONObject(i); if (o != null) { String sl = o.optString("slug", ""); if (!sl.isEmpty()) ownedSlugs.add(sl); out.add(new String[]{sl, o.optString("name", ""), Net.abs(o.optString("icon_url", "")), o.optString("granted_at", "")}); } }
    return out;
  }

  static final int PROOF_MAX = 3 * 1024 * 1024;

  /** Reads the picked image and checks what the store checks, so the user hears it before the upload. */
  static byte[] readProof(Context c, android.net.Uri u, String[] mimeOut) throws Err {
    try {
      String mime = c.getContentResolver().getType(u);
      if (mime == null) mime = "";
      mime = mime.toLowerCase(Locale.US);
      ByteArrayOutputStream o = new ByteArrayOutputStream();
      try (InputStream in = c.getContentResolver().openInputStream(u)) {
        if (in == null) throw new Err("proof_invalid");
        byte[] buf = new byte[16384]; int n;
        while ((n = in.read(buf)) > 0) { o.write(buf, 0, n); if (o.size() > PROOF_MAX) throw new Err("proof_too_large"); }
      }
      byte[] b = o.toByteArray();
      android.graphics.BitmapFactory.Options op = new android.graphics.BitmapFactory.Options(); op.inJustDecodeBounds = true;
      android.graphics.BitmapFactory.decodeByteArray(b, 0, b.length, op);
      if (op.outWidth <= 0 || op.outHeight <= 0) throw new Err("proof_invalid");
      String real = op.outMimeType == null ? "" : op.outMimeType.toLowerCase(Locale.US);
      if (!(real.equals("image/jpeg") || real.equals("image/png") || real.equals("image/webp"))) throw new Err("proof_invalid_type");
      if (Math.min(op.outWidth, op.outHeight) < 200) throw new Err("proof_invalid");
      mimeOut[0] = real;
      return b;
    } catch (Err e) { throw e; } catch (Exception e) { throw new Err("proof_invalid"); }
  }

  static String purchaseSubmit(String slug, String method, String reference, byte[] proof, String mime) throws Err {
    return purchaseSubmitTo(api("purchase_submit"), slug, method, reference, proof, mime);
  }

  static String purchaseSubmitTo(String url, String slug, String method, String reference, byte[] proof, String mime) throws Err {
    try {
      Net.awaitReady();
      String bd = "----apk3rade" + Long.toHexString(System.nanoTime());
      ByteArrayOutputStream o = new ByteArrayOutputStream();
      String[][] f = {{"slug", slug}, {"method", method}, {"reference", reference}};
      for (String[] kv : f) {
        o.write(("--" + bd + "\r\nContent-Disposition: form-data; name=\"" + kv[0] + "\"\r\n\r\n").getBytes("UTF-8"));
        o.write(kv[1].getBytes("UTF-8")); o.write("\r\n".getBytes("UTF-8"));
      }
      String ext = "image/png".equals(mime) ? "png" : "image/webp".equals(mime) ? "webp" : "jpg";
      o.write(("--" + bd + "\r\nContent-Disposition: form-data; name=\"proof\"; filename=\"proof." + ext + "\"\r\nContent-Type: " + mime + "\r\n\r\n").getBytes("UTF-8"));
      o.write(proof); o.write(("\r\n--" + bd + "--\r\n").getBytes("UTF-8"));
      byte[] out = o.toByteArray();
      HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
      c.setRequestMethod("POST"); c.setDoOutput(true);
      c.setConnectTimeout(12000); c.setReadTimeout(40000);
      c.setRequestProperty("User-Agent", Net.ua());
      c.setRequestProperty("Cookie", Net.cookie());
      c.setRequestProperty("Accept-Language", "ar");
      c.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + bd);
      c.setRequestProperty("X-Requested-With", "apk3rade-app");
      c.setFixedLengthStreamingMode(out.length);
      try (OutputStream os = c.getOutputStream()) { os.write(out); }
      int code = c.getResponseCode();
      InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
      ByteArrayOutputStream ro = new ByteArrayOutputStream();
      if (in != null) try (InputStream i = in) { byte[] buf = new byte[8192]; int n; while ((n = i.read(buf)) > 0) ro.write(buf, 0, n); }
      String s = new String(ro.toByteArray(), "UTF-8");
      if (code >= 500) throw new Err("server");
      if (code >= 400) {
        String e = ""; try { e = new JSONObject(s.trim()).optString("error", ""); } catch (Exception x) { }
        throw new Err(e.isEmpty() ? (code == 401 ? "login_required" : "server") : e);
      }
      JSONObject r = obj(s);
      if (r.has("error")) throw new Err(r.optString("error", "server"));
      return s;
    } catch (Err e) { throw e; } catch (Exception e) { throw new Err("network"); }
  }

  static String price(double amount, String currency) {
    String n = amount == Math.rint(amount) ? String.valueOf((long) amount) : String.format(Locale.US, "%.2f", amount);
    return n + (currency == null || currency.isEmpty() || "EGP".equalsIgnoreCase(currency) ? " جنيه" : " " + currency);
  }

  // ---------- storage ----------
  static void load(Context c) {
    String s = T.p(c).getString("acct", "");
    if (s == null || s.isEmpty()) return;
    try { user = user(new JSONObject(s).optJSONObject("user")); } catch (Exception e) { user = null; }
  }

  static void save() {
    Context c = T.app;
    if (c == null) return;
    try {
      JSONObject o = new JSONObject();
      if (user != null) o.put("user", new JSONObject().put("id", user.id).put("name", user.name).put("email", user.email).put("membership", user.plan));
      T.p(c).edit().putString("acct", o.toString()).apply();
    } catch (Exception e) { }
  }

  /** Arabic for every code the store can answer with; unknown codes never reach the user raw. */
  static String ar(String code) {
    switch (code == null ? "" : code) {
      case "bad_credentials": return "البريد الإلكتروني أو كلمة المرور غير صحيحة";
      case "unverified": return "الحساب محتاج تأكيد البريد الإلكتروني الأول";
      case "locked": return "الحساب مقفول مؤقتاً، جرّب بعد شوية";
      case "email_taken": return "البريد الإلكتروني مسجّل بالفعل، جرّب تسجيل الدخول";
      case "invalid_email": return "اكتب بريد إلكتروني صحيح";
      case "weak_password": return "كلمة المرور قصيرة، خليها 8 حروف على الأقل";
      case "network": return "لا يوجد اتصال بالإنترنت";
      case "server": return "حصل خطأ عند المتجر، جرّب تاني";
      case "login_required": return "النسخة دي تحتاج تسجيل الدخول الأول";
      case "membership_required": return "النسخة دي لأعضاء العضوية";
      case "not_found": return "التطبيق غير متاح حالياً على المتجر";
      case "not_available": return "الشراء مش متاح للنسخة دي دلوقتي";
      case "already_owned": return "انت مشتري النسخة دي بالفعل";
      case "pending_exists": return "عندك طلب شراء قيد المراجعة للنسخة دي";
      case "reference_used": return "رقم العملية ده مستخدم قبل كده، راجع الرقم";
      case "rate_limited": return "محاولات كتير، جرّب بعد شوية";
      case "invalid_method": return "اختار طريقة الدفع";
      case "invalid_reference": return "رقم العملية لازم يكون من 4 إلى 60 حرف";
      case "proof_required": return "ارفع صورة إيصال التحويل";
      case "proof_too_large": return "الصورة أكبر من 3 ميجا، اختار صورة أصغر";
      case "proof_invalid_type": return "الصورة لازم تكون JPG أو PNG أو WebP";
      case "proof_invalid": return "الصورة غير صالحة، لازم تكون 200 بكسل على الأقل";
      case "forbidden": return "مش مسموح بالعملية دي";
      case "unavailable": return "الخدمة دي لسه متفعلتش على المتجر";
      default: return "حصل خطأ غير متوقع، جرّب تاني";
    }
  }
}
