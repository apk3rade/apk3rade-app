package online.mangoad.apk3rade.dev;

import android.content.Context;
import android.net.Uri;
import android.util.Base64;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.*;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import org.json.*;
import online.mangoad.core.*;

/**
 * The ONE file that talks to the site's developer API (dev-api.php). Screens only use DevData.api.
 * Tests replace `api` with a fake; production uses LiveApi.
 */
public final class DevData {
  public static Api api = new LiveApi();
  /** Called (on the main thread) when the server says the token is gone: the activity returns to sign-in. */
  public static volatile Runnable onAuthLost;
  /** The server's PHP upload cap is probably 10-20 MB (the API advertises 500 MB). Be conservative until proven otherwise. */
  public static final long MAX_UPLOAD_BYTES = 10L * 1024 * 1024;

  // ---- models ----
  public static final class Ver { public String version = "", date = "", notes = "", id = "", status = ""; public int code; public double sizeMb; public boolean current; }
  public static final class App {
    public String id = "", pkg = "", name = "", rawStatus = "", reviewStatus = "", status = "مسودة", version = "", icon = "", url = "", category = "", description = "", changelog = "", minAndroid = "", downloadLink = "", updatedAt = "", adminNote = "", youtubeUrl = "", cpuArch = "", createdAt = "";
    public boolean needsAttention; public int offline = -1, adfree = -1; // -1 = the server did not send the flag
    public double sizeMb, rating; public int downloads, ratingCount, reviewCount;
    public boolean paid; public double price; public String currency = "EGP";
    public List<Ver> versions = new ArrayList<>(); public List<String> shots = new ArrayList<>(); public boolean detailed;
  }
  public static final class Review { public String id = "", author = "", date = "", text = "", reply, repliedAt = ""; public int stars; }
  public static final class Day { public String date = ""; public int views, downloads, reviews; }
  public static final class Stats { public int downloads, downloadsInPeriod, viewsInPeriod, reviewsInPeriod, ratingCount; public double rating; public List<Day> daily = new ArrayList<>(); public String note = ""; }
  public static final class Summary { public int totalDownloads, appCount; public double avgRating; }
  // ---- v1.1 models ----
  public static final class Tx { public String id = "", type = "", direction = "", status = "", reference = "", note = "", createdAt = "", amountLocal = ""; public double amountUsd; }
  public static final class Wallet { public double balanceUsd, balanceEgp, egpRate, creditUsd, withdrawableUsd, creditTotal, debitTotal, payoutsCompleted; public List<Tx> tx = new ArrayList<>(); public boolean hasMore; }
  // ---- v0.6.0: ads credit + per-app pricing ----
  public static final class Amount { public double amount; public String currency = "EGP"; }
  public static final class AdsTx { public String kind = "", note = "", createdAt = ""; public double amount; }
  public static final class Ads { public double balance, spent, topupTotal, minTopup; public String currency = "EGP"; public List<Amount> amounts = new ArrayList<>(); public List<AdsTx> history = new ArrayList<>(); }
  public static final class PayLink { public String url = "", token = "", currency = "EGP"; public double amount; }
  public static final class PriceInfo { public String pkg = "", currency = "EGP"; public boolean paid; public double price; }
  public static final class Plan { public int days; public double priceUsd; public String label = ""; }
  public static final class PromoApp { public int appId, daysLeft; public String pkg = "", name = "", icon = "", until = ""; public boolean published, active; }
  public static final class PromoHist { public int id, appId, days; public String pkg = "", name = "", startsAt = "", endsAt = ""; public double priceUsd; }
  public static final class Promo { public List<Plan> plans = new ArrayList<>(); public Wallet wallet = new Wallet(); public List<PromoApp> apps = new ArrayList<>(), active = new ArrayList<>(); public List<PromoHist> history = new ArrayList<>(); public String boosterNote = ""; }
  public static final class PromoBought { public double chargedUsd; public int days, daysLeft; public String until = ""; public Wallet wallet = new Wallet(); }
  public static final class Tier { public String tier = "", label = "", ribbon = ""; public double priceEgp, priceUsd; public int days; public List<String> includes = new ArrayList<>(); public boolean held; }
  public static final class Membership { public String tier = "none", label = "حساب عادي", expiresAt = "", verifiedSource = "", requestStatus = ""; public boolean active, verified, eligible; public int downloadsTotal, threshold; public int daysLeft; public List<Tier> tiers = new ArrayList<>(); public List<Integer> adfree = new ArrayList<>(); public int boostedAppId; public String stacking = "", downgrade = "", payment = ""; public Wallet wallet = new Wallet(); }
  public static final class MemberBought { public Membership membership; public double chargedUsd; public Wallet wallet; }
  // ---- v1.2 models ----
  /** GET/POST ?a=verification-request. `source` is "downloads" or "tier" when verified. `request` echoes the submitted form fields the server chose to return. */
  public static final class Verification {
    public boolean verified, earned, eligible, canRequest; public String source = "", activeTier = "none", requestStatus = "none", requestedAt = "";
    public int downloadsTotal, threshold = 10000;
    public Map<String, String> request = new LinkedHashMap<>();
  }
  /** POST ?a=app-create: the new app (unpublished, pending review) plus the server's own next-step text. */
  public static final class AppCreated { public App app; public String next = ""; }
  public static final class Payout { public int id; public double amountUsd; public String amountLocal = "", method = "", status = "", adminNote = "", last4 = "", createdAt = ""; }
  public static final class PayoutRules { public double minUsd = 1, maxUsd = 10000; public String regex = "^01[0125][0-9]{8}$", hint = "", pauseNote = "", creditNote = ""; public boolean paused; }
  public static final class Payouts { public Wallet wallet = new Wallet(); public List<Payout> list = new ArrayList<>(); public PayoutRules rules = new PayoutRules(); }
  public static final class PayoutMade { public Payout payout; public Wallet wallet; }
  public static final class CMsg { public long id; public int userId; public String name = "", avatar = "", badge = "", body = "", createdAt = ""; public boolean mine; }
  public static final class RoomRules { public int minLength = 1, maxLength = 500, perMinute = 20, minSeconds = 2, dupSeconds = 60; public boolean links, profanity, images; }
  public static final class Room { public String name = "", url = "", note = ""; public int maxLength = 500, keep = 100; public RoomRules rules = new RoomRules(); public List<CMsg> messages = new ArrayList<>(); public long maxId; public boolean hasMore; public int meId; public String meName = ""; public boolean meAdmin; }
  public static final class CMsgSent { public CMsg msg; public Room room; }
  public static final class Conv { public int partnerId, unread, total; public String name = "", avatar = "", badge = "", last = "", lastAt = ""; public boolean lastMine, canSend; }
  public static final class Inbox { public List<Conv> convs = new ArrayList<>(); public int unreadTotal; public boolean allowDev = true; public int retentionDays = 3; }
  public static final class ChatPartner { public int id; public String name = "", avatar = "", badge = "", lastSeen = ""; public boolean isAdmin, online, allowDev; }
  public static final class ChatMsg { public long id; public int senderId; public boolean mine; public String text = "", status = "sent", replyTo = "", createdAt = ""; }
  public static final class ChatThread { public ChatPartner partner = new ChatPartner(); public boolean canSend = true, hasMore; public int count; public List<ChatMsg> messages = new ArrayList<>(); }
  public static final class ChatSettings { public boolean allowDev = true; public int retentionDays = 3; }
  public static final class Session { public String name = "", email = "", token = "", expiresAt = ""; }
  public static final class Uploaded { public String sha256 = "", url = "", version = ""; public int code; }
  public static class ApiError extends Exception { public String code; public ApiError(String code, String msg) { super(msg); this.code = code; } }
  public interface Progress { void on(float frac); }

  public interface Api {
    Session signIn(String email, String password) throws Exception;
    void signOut();
    boolean hasSession();
    List<App> apps() throws Exception;
    App app(String pkg) throws Exception;
    Stats stats(String pkg, String period) throws Exception;     // 7d | 30d | 365d
    List<Review> reviews(String pkg) throws Exception;
    void reply(String pkg, String reviewId, String text) throws Exception;
    Uploaded upload(Context c, String pkg, Uri file, long size, String version, String changelog, Progress p) throws Exception;
    void saveListing(String pkg, String title, String description, String category, List<String> shots, String iconUrl) throws Exception;
    String uploadImage(String pkg, String folder, String dataUri) throws Exception;
    Verification verification() throws Exception;
    Verification submitVerification(String studio, String website, String channel, String notes) throws Exception;
    AppCreated createApp(String name, String pkg, String description, String category) throws Exception;
    List<String> categories();
    Wallet wallet(int page) throws Exception;
    Promo promo() throws Exception;
    PromoBought promoBuy(String pkg, int days) throws Exception;
    Membership membership() throws Exception;
    MemberBought membershipBuy(String tier) throws Exception;
    Payouts payouts() throws Exception;
    PayoutMade payoutRequest(double usd, String number) throws Exception;
    Room community(long after) throws Exception;
    CMsgSent communitySend(String text) throws Exception;
    Inbox inbox() throws Exception;
    ChatThread thread(int partnerId, String beforeId) throws Exception;
    ChatMsg chatSend(int partnerId, String text, String replyTo) throws Exception;
    ChatSettings settings(Boolean allow) throws Exception;
    long communityDelete(long id) throws Exception;
    Ads ads() throws Exception;
    PayLink adsTopup(double amount) throws Exception;
    PriceInfo pricing(String pkg) throws Exception;
    void setPricing(String pkg, boolean paid, double amount, String currency) throws Exception;
  }

  public static Summary summary(List<App> l) {
    Summary s = new Summary(); s.appCount = l.size(); double sum = 0; int n = 0;
    for (App a : l) { s.totalDownloads += a.downloads; sum += a.rating * a.ratingCount; n += a.ratingCount; }
    s.avgRating = n == 0 ? 0 : Math.round(sum / n * 10) / 10.0; return s;
  }

  /** "2026-12-03 10:15:00" or ISO -> "3 ديسمبر". */
  public static String date(String s) {
    try { String d = s.substring(0, 10); int m = Integer.parseInt(d.substring(5, 7)), day = Integer.parseInt(d.substring(8, 10)); return day + " " + Fmt.MONTHS[m - 1]; } catch (Throwable t) { return ""; }
  }
  public static String statusOf(String status, String review) {
    String r = review == null ? "" : review.toLowerCase();
    if ("published".equals(status)) return "منشور";
    if (r.contains("reject") || r.contains("declin")) return "مرفوض";
    if (r.contains("draft")) return "مسودة";
    return "قيد المراجعة";
  }

  // ---- token store: AES-GCM with an Android Keystore key, ciphertext in private prefs ----
  static final class TokenStore {
    static final String ALIAS = "apk3rade_dev_token";
    static SecretKey key() throws Exception {
      KeyStore ks = KeyStore.getInstance("AndroidKeyStore"); ks.load(null);
      if (ks.containsAlias(ALIAS)) return ((KeyStore.SecretKeyEntry) ks.getEntry(ALIAS, null)).getSecretKey();
      KeyGenerator g = KeyGenerator.getInstance("AES", "AndroidKeyStore");
      g.init(new android.security.keystore.KeyGenParameterSpec.Builder(ALIAS, android.security.keystore.KeyProperties.PURPOSE_ENCRYPT | android.security.keystore.KeyProperties.PURPOSE_DECRYPT)
          .setBlockModes("GCM").setEncryptionPaddings("NoPadding").setKeySize(256).build());
      return g.generateKey();
    }
    static void save(Context c, String token, String exp) {
      try { Cipher k = Cipher.getInstance("AES/GCM/NoPadding"); k.init(Cipher.ENCRYPT_MODE, key()); byte[] ct = k.doFinal(token.getBytes(StandardCharsets.UTF_8));
        c.getSharedPreferences("dev_auth", Context.MODE_PRIVATE).edit().putString("t", Base64.encodeToString(ct, Base64.NO_WRAP)).putString("iv", Base64.encodeToString(k.getIV(), Base64.NO_WRAP)).putString("exp", exp).apply();
      } catch (Throwable t) { android.util.Log.w("EBEK", "token save", t); throw new IllegalStateException("تعذر حفظ الدخول بأمان على هذا الجهاز"); }
    }
    static String load(Context c) {
      try { android.content.SharedPreferences p = c.getSharedPreferences("dev_auth", Context.MODE_PRIVATE); String t = p.getString("t", null), iv = p.getString("iv", null); if (t == null || iv == null) return "";
        Cipher k = Cipher.getInstance("AES/GCM/NoPadding"); k.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP))); return new String(k.doFinal(Base64.decode(t, Base64.NO_WRAP)), StandardCharsets.UTF_8);
      } catch (Throwable t) { return ""; }
    }
    static void clear(Context c) { c.getSharedPreferences("dev_auth", Context.MODE_PRIVATE).edit().clear().apply(); }
  }

  // ---- live API ----
  static final class LiveApi implements Api {
    static final String BASE = Net.HOME + "dev-api.php?a=";
    String token;
    String token() { if (token == null) token = TokenStore.load(Net.app); return token; }
    public boolean hasSession() { return !token().isEmpty(); }

    JSONObject call(String action, String query, JSONObject body, boolean auth) throws Exception {
      Map<String, String> h = new HashMap<>(); if (auth) { String t = token(); if (t.isEmpty()) throw new ApiError("unauthorized", "سجّل الدخول أولاً"); h.put("X-Dev-Token", t); }
      Net.Resp r;
      try {
        r = body == null ? Net.request("GET", BASE + action + (query == null ? "" : "&" + query), h, null, null)
            : Net.request("POST", BASE + action, h, "application/json; charset=utf-8", o -> o.write(body.toString().getBytes(StandardCharsets.UTF_8)));
      } catch (IOException e) { throw new ApiError("network", "تعذر الاتصال بالموقع، تحقق من الإنترنت وحاول مرة أخرى"); }
      return parse(r);
    }
    JSONObject parse(Net.Resp r) throws Exception {
      JSONObject j;
      try { j = new JSONObject(r.text()); } catch (JSONException e) {
        // say what actually came back, so a broken endpoint is diagnosable instead of "unexpected response"
        String b = r.text() == null ? "" : r.text().trim();
        boolean html = b.startsWith("<");
        throw new ApiError(html ? "html_response" : "bad_response",
            html ? "الموقع أعاد صفحة ويب بدل البيانات (HTTP " + r.code + "). افتح المتجر في المتصفح ثم أعد المحاولة."
                 : "رد غير متوقع من الموقع (HTTP " + r.code + "، " + b.length() + " حرفاً).");
      }
      if (j.optBoolean("ok")) return j;
      JSONObject er = j.optJSONObject("error"); String code = er == null ? "server_error" : er.optString("code", "server_error"), msg = er == null ? "حدث خطأ غير متوقع" : er.optString("message", "حدث خطأ غير متوقع");
      if (code.equals("token_expired") || code.equals("token_revoked") || code.equals("unauthorized")) { lose(); }
      throw new ApiError(code, msg);
    }
    void lose() { token = ""; TokenStore.clear(Net.app); Runnable r = onAuthLost; if (r != null) Net.main.post(r); }

    public Session signIn(String email, String password) throws Exception {
      JSONObject j = call("login", null, new JSONObject().put("email", email).put("password", password), false);
      Session s = new Session(); s.token = j.optString("token"); s.expiresAt = j.optString("expires_at"); JSONObject d = j.optJSONObject("developer"); if (d != null) { s.name = d.optString("name"); s.email = d.optString("email", email); } else s.email = email;
      if (s.token.isEmpty()) throw new ApiError("server_error", "رد غير متوقع من الموقع");
      TokenStore.save(Net.app, s.token, s.expiresAt); token = s.token; return s;
    }
    public void signOut() { final String t = token(); token = ""; TokenStore.clear(Net.app); if (!t.isEmpty()) Net.async(() -> { Map<String, String> h = new HashMap<>(); h.put("X-Dev-Token", t); Net.request("POST", BASE + "logout", h, "application/json", o -> o.write("{}".getBytes())); return true; }, new Net.Cb<Boolean>() { public void ok(Boolean v) { } public void fail(String e) { } }); }

    App appFrom(JSONObject o, boolean detail) {
      App a = new App(); a.id = o.optString("id"); a.pkg = o.optString("package"); a.name = o.optString("name"); a.rawStatus = o.optString("status"); a.reviewStatus = o.optString("review_status"); a.status = statusOf(a.rawStatus, a.reviewStatus);
      a.needsAttention = o.optBoolean("needs_attention", false); String an = o.optString("admin_note", ""); a.adminNote = an == null || an.equals("null") ? "" : an;
      a.version = o.optString("version"); a.sizeMb = o.optDouble("size_mb", 0); a.icon = o.optString("icon_url"); a.category = o.optString("category"); a.downloads = o.optInt("downloads"); a.rating = o.optDouble("rating", 0); a.ratingCount = o.optInt("rating_count");
      a.reviewCount = o.optInt("review_count"); a.updatedAt = o.optString("updated_at"); a.url = o.optString("url"); a.minAndroid = o.optString("min_android"); a.downloadLink = o.optString("download_link"); a.youtubeUrl = o.optString("youtube_url", ""); a.cpuArch = o.optString("cpu_arch", ""); if (a.cpuArch.equals("null")) a.cpuArch = ""; a.createdAt = o.optString("created_at", "");
      if (o.has("is_offline") && !o.isNull("is_offline")) a.offline = o.optBoolean("is_offline") ? 1 : 0; if (o.has("is_adfree") && !o.isNull("is_adfree")) a.adfree = o.optBoolean("is_adfree") ? 1 : 0;
      a.paid = o.optBoolean("paid", false); a.price = o.optDouble("price", 0); a.currency = o.optString("currency", "EGP");
      if (detail) {
        a.detailed = true; a.description = o.optString("description"); a.changelog = o.optString("changelog");
        JSONArray sh = o.optJSONArray("screenshots"); if (sh != null) for (int i = 0; i < sh.length(); i++) { String u = sh.optString(i); if (!u.isEmpty()) a.shots.add(u); }
        JSONArray vs = o.optJSONArray("versions"); if (vs != null) for (int i = 0; i < vs.length(); i++) { JSONObject v = vs.optJSONObject(i); if (v == null) continue; Ver x = new Ver(); x.id = v.optString("id"); x.status = v.optString("status"); x.version = v.optString("version"); x.code = v.optInt("version_code"); x.sizeMb = v.optDouble("size_mb", 0); x.notes = v.optString("changelog"); x.date = date(v.optString("released_at")); x.current = x.version.equals(a.version); a.versions.add(x); }
      }
      return a;
    }
    public Ads ads() throws Exception {
      JSONObject j = call("ads", null, null, true); JSONObject a = j.optJSONObject("ads"); if (a == null) a = j;
      Ads x = new Ads(); x.balance = a.optDouble("balance", 0); x.spent = a.optDouble("spent", 0); x.topupTotal = a.optDouble("topup_total", 0); x.minTopup = a.optDouble("min_topup", 0); x.currency = a.optString("currency", "EGP");
      JSONArray am = a.optJSONArray("amounts");
      if (am != null) for (int i = 0; i < am.length(); i++) { JSONObject o = am.optJSONObject(i); if (o == null) continue; Amount m = new Amount(); m.amount = o.has("amount") ? o.optDouble("amount", 0) : o.optDouble("value", 0); m.currency = o.optString("currency", x.currency); if (m.amount > 0) x.amounts.add(m); }
      JSONArray h = a.optJSONArray("history");
      if (h != null) for (int i = 0; i < h.length(); i++) { JSONObject o = h.optJSONObject(i); if (o == null) continue; AdsTx t = new AdsTx(); t.kind = o.optString("kind"); t.amount = o.optDouble("amount", 0); t.note = o.optString("note", ""); t.createdAt = date(o.optString("created_at", "")); if (t.createdAt.isEmpty()) t.createdAt = o.optString("created_at", ""); x.history.add(t); }
      return x;
    }
    public PayLink adsTopup(double amount) throws Exception {
      JSONObject j = call("ads_topup", null, new JSONObject().put("amount", amount), true);
      PayLink p = new PayLink(); p.url = j.optString("url", ""); p.token = j.optString("token", ""); p.amount = j.optDouble("amount", amount); p.currency = j.optString("currency", "EGP");
      if (p.url.isEmpty()) throw new ApiError("no_url", "الشحن مش متاح دلوقتي");
      return p;
    }
    public PriceInfo pricing(String pkg) throws Exception {
      JSONObject j = call("pricing", "package=" + enc(pkg), null, true); JSONObject a = j.optJSONObject("pricing"); if (a == null) a = j.optJSONObject("app"); if (a == null) a = j;
      PriceInfo p = new PriceInfo(); p.pkg = pkg; p.paid = a.optBoolean("paid", false); p.price = a.optDouble("price", 0); p.currency = a.optString("currency", "EGP"); return p;
    }
    public void setPricing(String pkg, boolean paid, double amount, String currency) throws Exception {
      call("set-price", null, new JSONObject().put("package", pkg).put("paid", paid).put("price", paid ? amount : 0).put("currency", currency == null || currency.isEmpty() ? "EGP" : currency), true);
    }
    public List<App> apps() throws Exception { JSONArray l = call("apps", null, null, true).optJSONArray("apps"); List<App> r = new ArrayList<>(); if (l != null) for (int i = 0; i < l.length(); i++) r.add(appFrom(l.getJSONObject(i), false)); return r; }
    public App app(String pkg) throws Exception { JSONObject j = call("app", "package=" + enc(pkg), null, true); JSONObject inner = j.optJSONObject("app"); return appFrom(inner != null ? inner : j, true); }
    public Stats stats(String pkg, String period) throws Exception {
      JSONObject j = call("stats", "package=" + enc(pkg) + "&period=" + period, null, true); Stats s = new Stats(); JSONObject t = j.optJSONObject("totals");
      if (t != null) { s.downloads = t.optInt("downloads"); s.downloadsInPeriod = t.optInt("downloads_in_period"); s.viewsInPeriod = t.optInt("views_in_period"); s.rating = t.optDouble("rating", 0); s.ratingCount = t.optInt("rating_count"); s.reviewsInPeriod = t.optInt("reviews_in_period"); }
      s.note = j.optString("note"); JSONArray d = j.optJSONArray("daily"); if (d != null) for (int i = 0; i < d.length(); i++) { JSONObject o = d.getJSONObject(i); Day x = new Day(); x.date = o.optString("date"); x.views = o.optInt("views"); x.downloads = o.optInt("downloads"); x.reviews = o.optInt("reviews"); s.daily.add(x); }
      return s;
    }
    public List<Review> reviews(String pkg) throws Exception {
      JSONArray l = call("reviews", "package=" + enc(pkg) + "&limit=50&offset=0", null, true).optJSONArray("reviews"); List<Review> r = new ArrayList<>();
      if (l != null) for (int i = 0; i < l.length(); i++) { JSONObject o = l.getJSONObject(i); Review x = new Review(); x.id = o.optString("id"); x.author = o.optString("reviewer_name"); x.stars = o.optInt("rating"); x.text = o.optString("comment"); x.date = date(o.optString("created_at")); x.repliedAt = o.optString("replied_at");
        String rp = o.optString("developer_reply", ""); x.reply = o.isNull("developer_reply") || rp.isEmpty() || rp.equals("null") ? null : rp; r.add(x); }
      return r;
    }
    public void reply(String pkg, String reviewId, String text) throws Exception { call("reply", null, new JSONObject().put("package", pkg).put("review_id", reviewId).put("reply", text), true); }

    public Uploaded upload(Context c, String pkg, Uri file, long size, String version, String changelog, Progress p) throws Exception {
      final String bd = "----apk3rade" + System.nanoTime(); Map<String, String> h = new HashMap<>(); h.put("X-Dev-Token", token()); if (token().isEmpty()) throw new ApiError("unauthorized", "سجّل الدخول أولاً");
      Net.Resp r;
      try {
        r = Net.request("POST", BASE + "upload", h, "multipart/form-data; boundary=" + bd, o -> {
          String[][] f = {{"package", pkg}, {"version", version}, {"changelog", changelog}};
          for (String[] x : f) o.write(("--" + bd + "\r\nContent-Disposition: form-data; name=\"" + x[0] + "\"\r\n\r\n" + x[1] + "\r\n").getBytes(StandardCharsets.UTF_8));
          o.write(("--" + bd + "\r\nContent-Disposition: form-data; name=\"apk\"; filename=\"app.apk\"\r\nContent-Type: application/vnd.android.package-archive\r\n\r\n").getBytes(StandardCharsets.UTF_8));
          try (InputStream in = c.getContentResolver().openInputStream(file)) { byte[] buf = new byte[32768]; long done = 0; int n; while ((n = in.read(buf)) > 0) { o.write(buf, 0, n); done += n; if (p != null && size > 0) p.on(Math.min(1f, done / (float) size)); } }
          o.write(("\r\n--" + bd + "--\r\n").getBytes(StandardCharsets.UTF_8));
        });
      } catch (IOException e) { throw new ApiError("network", "تعذر الرفع، تحقق من الإنترنت وحاول مرة أخرى"); }
      if (r.code == 413) throw new ApiError("file_too_large", "حجم الملف أكبر من الحد المسموح على الخادم حالياً");
      JSONObject j = parse(r); Uploaded u = new Uploaded(); u.sha256 = j.optString("sha256"); u.url = j.optString("download_url"); u.version = j.optString("version"); u.code = j.optInt("version_code"); return u;
    }
    public void saveListing(String pkg, String title, String description, String category, List<String> shots, String iconUrl) throws Exception {
      JSONObject b = new JSONObject().put("package", pkg); if (title != null) b.put("title", title); if (description != null) b.put("description", description); if (category != null) b.put("category", category); if (shots != null) b.put("screenshots", new JSONArray(shots)); if (iconUrl != null) b.put("icon_url", iconUrl);
      call("save-listing", null, b, true);
    }
    /** POST ?a=upload-image: one image as a data URI, stored under the app's own folder; returns its public URL. */
    public String uploadImage(String pkg, String folder, String dataUri) throws Exception {
      JSONObject b = new JSONObject().put("package", pkg).put("folder", folder).put("image", dataUri);
      JSONObject j = call("upload-image", null, b, true);
      String url = j.optString("url", "");
      if (url.isEmpty()) throw new ApiError("server_error", "لم يعد الموقع رابط الصورة");
      return url;
    }
    static Verification verificationFrom(JSONObject j) {
      JSONObject o = j.optJSONObject("verification"); if (o == null) o = j;
      Verification v = new Verification();
      v.verified = o.optBoolean("verified"); v.earned = o.optBoolean("earned");
      String src = o.optString("source", ""); v.source = src == null || src.equals("null") ? "" : src;
      String at = o.optString("active_tier", "none"); v.activeTier = at == null || at.equals("null") ? "none" : at;
      String rs = o.optString("request_status", "none"); v.requestStatus = rs == null || rs.equals("null") ? "none" : rs;
      String ra = o.optString("requested_at", ""); v.requestedAt = ra == null || ra.equals("null") ? "" : ra;
      v.downloadsTotal = o.optInt("downloads_total"); v.threshold = o.optInt("threshold", 10000); v.eligible = o.optBoolean("eligible"); v.canRequest = o.optBoolean("can_request", v.eligible);
      JSONObject rq = o.optJSONObject("request");
      if (rq != null) { Iterator<String> it = rq.keys(); while (it.hasNext()) { String k = it.next(); String val = rq.optString(k, ""); if (val != null && !val.isEmpty() && !val.equals("null")) v.request.put(k, val); } }
      return v;
    }
    public Verification verification() throws Exception { return verificationFrom(call("verification-status", null, null, true)); }
    public Verification submitVerification(String studio, String website, String channel, String notes) throws Exception {
      JSONObject b = new JSONObject().put("studio_name", studio).put("website", website == null ? "" : website).put("channel", channel).put("notes", notes == null ? "" : notes);
      return verificationFrom(call("verification-request", null, b, true));
    }
    public AppCreated createApp(String name, String pkg, String description, String category) throws Exception {
      JSONObject b = new JSONObject().put("name", name).put("package", pkg).put("description", description == null ? "" : description).put("category", category);
      JSONObject j = call("app-create", null, b, true); AppCreated c = new AppCreated();
      JSONObject ap = j.optJSONObject("app");
      c.app = ap == null ? new App() : appFrom(ap, false);
      c.next = ap == null ? "" : ap.optString("next", "");
      if (c.next != null && c.next.equals("null")) c.next = "";
      return c;
    }
    public List<String> categories() {
      try { JSONArray a = new JSONObject(Net.getString(online.mangoad.core.Api.uCats())).optJSONArray("categories"); List<String> l = new ArrayList<>(); if (a != null) for (int i = 0; i < a.length(); i++) l.add(a.optString(i)); if (!l.isEmpty()) return l; } catch (Throwable t) { }
      return Arrays.asList("ألعاب", "أدوات", "إسلاميات", "تعليم", "إنتاجية", "ذكاء اصطناعي", "ترفيه");
    }
    // ---- v1.1 endpoints ----
    static Wallet walletFrom(JSONObject j) {
      Wallet w = new Wallet(); JSONObject o = j.optJSONObject("wallet");
      if (o != null) { w.balanceUsd = o.optDouble("balance_usd"); w.balanceEgp = o.optDouble("balance_egp"); w.egpRate = o.optDouble("egp_rate", 50); w.creditUsd = o.optDouble("credit_usd"); w.withdrawableUsd = o.optDouble("withdrawable_usd"); }
      JSONObject t = j.optJSONObject("totals");
      if (t != null) { w.creditTotal = t.optDouble("credit_usd"); w.debitTotal = t.optDouble("debit_usd"); w.payoutsCompleted = t.optDouble("payouts_completed_usd"); }
      JSONArray a = j.optJSONArray("transactions");
      if (a != null) for (int i = 0; i < a.length(); i++) { JSONObject x = a.optJSONObject(i); if (x == null) continue; Tx q = new Tx(); q.id = x.optString("id"); q.type = x.optString("type"); q.direction = x.optString("direction"); q.amountUsd = x.optDouble("amount_usd"); q.status = x.optString("status"); q.reference = x.optString("reference"); q.note = x.optString("note"); q.createdAt = date(x.optString("created_at")); q.amountLocal = x.optString("amount_local", ""); w.tx.add(q); }
      JSONObject pg = j.optJSONObject("pagination"); if (pg != null) w.hasMore = pg.optBoolean("has_more");
      return w;
    }
    public Wallet wallet(int page) throws Exception { return walletFrom(call("wallet", "page=" + page + "&per_page=20", null, true)); }
    public Promo promo() throws Exception {
      JSONObject j = call("promo", null, null, true); Promo p = new Promo(); p.wallet = walletFrom(j); p.boosterNote = j.optJSONObject("rules") == null ? "" : j.optJSONObject("rules").optString("one_booster_note");
      JSONArray pl = j.optJSONArray("plans"); if (pl != null) for (int i = 0; i < pl.length(); i++) { JSONObject o = pl.getJSONObject(i); Plan x = new Plan(); x.days = o.optInt("days"); x.priceUsd = o.optDouble("price_usd"); x.label = o.optString("label"); p.plans.add(x); }
      JSONArray ap = j.optJSONArray("apps"); if (ap != null) for (int i = 0; i < ap.length(); i++) p.apps.add(promoApp(ap.getJSONObject(i)));
      JSONArray ac = j.optJSONArray("active"); if (ac != null) for (int i = 0; i < ac.length(); i++) p.active.add(promoApp(ac.getJSONObject(i)));
      JSONArray hs = j.optJSONArray("history"); if (hs != null) for (int i = 0; i < hs.length(); i++) { JSONObject o = hs.getJSONObject(i); PromoHist x = new PromoHist(); x.id = o.optInt("id"); x.appId = o.optInt("app_id"); x.pkg = o.optString("package"); x.name = o.optString("name"); x.days = o.optInt("days"); x.priceUsd = o.optDouble("price_usd"); x.startsAt = date(o.optString("starts_at")); x.endsAt = date(o.optString("ends_at")); p.history.add(x); }
      return p;
    }
    static PromoApp promoApp(JSONObject o) { PromoApp x = new PromoApp(); x.appId = o.optInt("app_id"); x.pkg = o.optString("package"); x.name = o.optString("name"); x.icon = o.optString("icon_url"); x.published = o.optBoolean("published"); x.active = o.optBoolean("promo_active"); x.until = o.optString("promo_until"); x.daysLeft = o.optInt("days_left"); return x; }
    public PromoBought promoBuy(String pkg, int days) throws Exception {
      JSONObject j = call("promo-buy", null, new JSONObject().put("package", pkg).put("days", days), true); PromoBought b = new PromoBought();
      b.chargedUsd = j.optDouble("charged_usd"); b.days = j.optInt("days"); b.until = j.optString("promo_until"); b.daysLeft = j.optInt("days_left"); b.wallet = walletFrom(j); return b;
    }
    public Membership membership() throws Exception {
      JSONObject j = call("membership", null, null, true); Membership m = new Membership(); m.wallet = walletFrom(j);
      JSONObject c = j.optJSONObject("current");
      if (c != null) { m.tier = c.optString("tier", "none"); m.label = c.optString("label"); m.active = c.optBoolean("active"); m.expiresAt = c.optString("expires_at"); m.daysLeft = c.optInt("days_left"); }
      JSONArray ts = j.optJSONArray("tiers"); if (ts != null) for (int i = 0; i < ts.length(); i++) { JSONObject o = ts.getJSONObject(i); Tier t = new Tier(); t.tier = o.optString("tier"); t.label = o.optString("label"); t.priceEgp = o.optDouble("price_egp"); t.priceUsd = o.optDouble("price_usd"); t.days = o.optInt("days", 90); t.held = o.optBoolean("held"); t.ribbon = o.optString("ribbon", ""); JSONArray inc = o.optJSONArray("includes"); if (inc != null) for (int k = 0; k < inc.length(); k++) t.includes.add(inc.optString(k)); m.tiers.add(t); }
      m.verified = j.optBoolean("verified", false) || (c != null && c.optBoolean("verified", false));
      String vs = j.optString("verified_source", ""); m.verifiedSource = vs == null || vs.equals("null") ? "" : vs;
      JSONObject vj = j.optJSONObject("verification");
      if (vj != null) { m.requestStatus = vj.optString("request_status", "none"); m.eligible = vj.optBoolean("eligible"); m.downloadsTotal = vj.optInt("downloads_total"); m.threshold = vj.optInt("threshold", 10000); if (!m.verified) m.verified = vj.optBoolean("verified", false); }
      JSONObject gp = j.optJSONObject("gold_perks"); if (gp != null) { m.boostedAppId = gp.optInt("boosted_app_id"); JSONArray af = gp.optJSONArray("adfree_app_ids"); if (af != null) for (int k = 0; k < af.length(); k++) m.adfree.add(af.optInt(k)); }
      JSONObject r = j.optJSONObject("rules"); if (r != null) { m.stacking = r.optString("stacking"); m.downgrade = r.optString("downgrade"); m.payment = r.optString("payment"); }
      return m;
    }
    public MemberBought membershipBuy(String tier) throws Exception {
      JSONObject j = call("membership-buy", null, new JSONObject().put("tier", tier), true); MemberBought b = new MemberBought();
      b.chargedUsd = j.optDouble("charged_usd"); b.wallet = walletFrom(j);
      JSONObject c = j.optJSONObject("membership"); Membership m = new Membership();
      if (c != null) { m.tier = c.optString("tier"); m.label = c.optString("label"); m.active = c.optBoolean("active"); m.expiresAt = c.optString("expires_at"); m.daysLeft = c.optInt("days_left"); }
      b.membership = m; return b;
    }
    public Payouts payouts() throws Exception {
      JSONObject j = call("payouts", null, null, true); Payouts p = new Payouts(); p.wallet = walletFrom(j);
      JSONArray a = j.optJSONArray("payouts"); if (a != null) for (int i = 0; i < a.length(); i++) { JSONObject o = a.getJSONObject(i); p.list.add(payout(o)); }
      JSONObject r = j.optJSONObject("rules");
      if (r != null) { p.rules.minUsd = r.optDouble("min_usd", 1); p.rules.maxUsd = r.optDouble("max_usd", 10000); p.rules.regex = r.optString("number_regex", p.rules.regex); p.rules.hint = r.optString("number_hint"); p.rules.paused = r.optBoolean("paused"); p.rules.pauseNote = r.optString("pause_note"); p.rules.creditNote = r.optString("credit_note"); }
      return p;
    }
    static Payout payout(JSONObject o) { Payout x = new Payout(); x.id = o.optInt("id"); x.amountUsd = o.optDouble("amount_usd"); x.amountLocal = o.optString("amount_local"); x.method = o.optString("method"); x.status = o.optString("status"); x.adminNote = o.optString("admin_note"); x.last4 = o.optString("number_last4"); x.createdAt = date(o.optString("created_at")); return x; }
    public PayoutMade payoutRequest(double usd, String number) throws Exception {
      JSONObject j = call("payout-request", null, new JSONObject().put("amount_usd", usd).put("vodafone_number", number), true); PayoutMade m = new PayoutMade();
      m.payout = payout(j.getJSONObject("payout")); m.wallet = walletFrom(j); return m;
    }
    public Room community(long after) throws Exception {
      JSONObject j = call("community", after > 0 ? "after=" + after + "&limit=100" : "limit=100", null, true); Room r = new Room();
      JSONObject o = j.optJSONObject("room");
      if (o != null) { r.name = o.optString("name"); r.url = o.optString("url"); r.note = o.optString("note"); r.maxLength = o.optInt("max_length", 500); r.keep = o.optInt("keep", 100);
        JSONObject ru = o.optJSONObject("rules"); if (ru != null) { r.rules.minLength = ru.optInt("min_length", 1); r.rules.maxLength = ru.optInt("max_length", r.maxLength); r.rules.perMinute = ru.optInt("per_minute", 20); r.rules.minSeconds = ru.optInt("min_seconds_between", 2); r.rules.dupSeconds = ru.optInt("duplicate_block_seconds", 60); r.rules.links = ru.optBoolean("links_allowed"); r.rules.profanity = ru.optBoolean("profanity_blocked"); r.rules.images = ru.optBoolean("images_allowed"); } }
      JSONArray ms = j.optJSONArray("messages"); if (ms != null) for (int i = 0; i < ms.length(); i++) r.messages.add(cmsg(ms.getJSONObject(i)));
      r.maxId = j.optLong("max_id"); r.hasMore = j.optBoolean("has_more");
      JSONObject me = j.optJSONObject("me"); if (me != null) { r.meId = me.optInt("id"); r.meName = me.optString("name"); r.meAdmin = me.optBoolean("is_admin", false); }
      return r;
    }
    static CMsg cmsg(JSONObject o) { CMsg m = new CMsg(); m.id = o.optLong("id"); m.userId = o.optInt("user_id"); m.name = o.optString("name"); m.avatar = o.optString("avatar_url"); m.badge = o.optString("badge"); m.body = o.optString("body"); m.createdAt = o.optString("created_at"); m.mine = o.optBoolean("is_mine"); return m; }
    public CMsgSent communitySend(String text) throws Exception {
      JSONObject j = call("community-send", null, new JSONObject().put("message", text), true); CMsgSent s = new CMsgSent();
      s.msg = cmsg(j.getJSONObject("message"));
      Room r = new Room(); JSONObject o = j.optJSONObject("room"); if (o != null) { r.name = o.optString("name"); r.maxLength = o.optInt("max_length", 500); r.keep = o.optInt("keep", 100); JSONObject ru = o.optJSONObject("rules"); if (ru != null) { r.rules.maxLength = ru.optInt("max_length", r.maxLength); r.rules.perMinute = ru.optInt("per_minute", 20); r.rules.minSeconds = ru.optInt("min_seconds_between", 2); } }
      s.room = r; return s;
    }
    public Inbox inbox() throws Exception {
      JSONObject j = call("chat-inbox", "limit=60", null, true); Inbox b = new Inbox(); b.unreadTotal = j.optInt("unread_total"); b.allowDev = j.optBoolean("allow_dev_messages", true); b.retentionDays = j.optInt("retention_days", 3);
      JSONArray a = j.optJSONArray("conversations");
      if (a != null) for (int i = 0; i < a.length(); i++) { JSONObject o = a.getJSONObject(i); Conv c = new Conv(); c.partnerId = o.optInt("partner_id"); c.name = o.optString("partner_name"); c.avatar = o.optString("partner_avatar"); c.badge = o.optString("partner_badge"); c.last = o.optString("last_message"); c.lastAt = o.optString("last_at"); c.lastMine = o.optBoolean("last_is_mine"); c.unread = o.optInt("unread"); c.total = o.optInt("total"); c.canSend = o.optBoolean("can_send"); b.convs.add(c); }
      return b;
    }
    public ChatThread thread(int partnerId, String beforeId) throws Exception {
      String q = "partner_id=" + partnerId + "&limit=60" + (beforeId == null || beforeId.isEmpty() ? "" : "&before_id=" + beforeId);
      JSONObject j = call("chat-thread", q, null, true); ChatThread t = new ChatThread(); t.canSend = j.optBoolean("can_send", true); t.hasMore = j.optBoolean("has_more"); t.count = j.optInt("count");
      JSONObject p = j.optJSONObject("partner");
      if (p != null) { t.partner.id = p.optInt("id"); t.partner.name = p.optString("name"); t.partner.avatar = p.optString("avatar_url"); t.partner.badge = p.optString("badge"); t.partner.isAdmin = p.optBoolean("is_admin"); t.partner.online = p.optBoolean("online"); t.partner.lastSeen = p.optString("last_seen"); t.partner.allowDev = p.optBoolean("allow_dev_messages", true); }
      JSONArray a = j.optJSONArray("messages");
      if (a != null) for (int i = 0; i < a.length(); i++) { JSONObject o = a.getJSONObject(i); ChatMsg m = new ChatMsg(); m.id = o.optLong("id"); m.senderId = o.optInt("sender_id"); m.mine = o.optBoolean("is_mine"); m.text = o.optString("message"); m.status = o.optString("status", "sent"); m.replyTo = o.optString("reply_to_id"); m.createdAt = o.optString("created_at"); t.messages.add(m); }
      return t;
    }
    public ChatMsg chatSend(int partnerId, String text, String replyTo) throws Exception {
      JSONObject b = new JSONObject().put("partner_id", partnerId).put("message", text); if (replyTo != null && !replyTo.isEmpty()) b.put("reply_to_id", Long.parseLong(replyTo));
      JSONObject j = call("chat-send", null, b, true); JSONObject o = j.getJSONObject("message"); ChatMsg m = new ChatMsg(); m.id = o.optLong("id"); m.senderId = o.optInt("sender_id"); m.mine = o.optBoolean("is_mine", true); m.text = o.optString("message"); m.status = o.optString("status", "sent"); m.replyTo = o.optString("reply_to_id"); m.createdAt = o.optString("created_at"); return m;
    }
    public long communityDelete(long id) throws Exception {
      JSONObject j = call("community-delete", null, new JSONObject().put("id", id), true);
      return j.optLong("max_id", 0);
    }
    public ChatSettings settings(Boolean allow) throws Exception {
      JSONObject j = allow == null ? call("chat-settings", null, null, true) : call("chat-settings", null, new JSONObject().put("allow_dev_messages", allow.booleanValue()), true);
      ChatSettings s = new ChatSettings(); s.allowDev = j.optBoolean("allow_dev_messages", true); s.retentionDays = j.optInt("retention_days", 3); return s;
    }
    static String enc(String s) { try { return java.net.URLEncoder.encode(s, "UTF-8"); } catch (Exception e) { return s; } }
  }
}
