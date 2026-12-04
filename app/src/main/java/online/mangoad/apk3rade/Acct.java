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
      return new String(o.toByteArray(), "UTF-8");
    } catch (Exception e) { throw new Err("network"); }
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
      case "unavailable": return "الخدمة دي لسه متفعلتش على المتجر";
      default: return "حصل خطأ غير متوقع، جرّب تاني";
    }
  }
}
