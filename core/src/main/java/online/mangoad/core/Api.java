package online.mangoad.core;

import org.json.*;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.util.*;

/** Read-only JSON API of the store: app-api.php?a=list|search|app|updates|feed|categories */
public final class Api {
  public static final boolean MOCK = false; // placeholder data until app-api.php exists; the ONE switch
  public static final String BASE = Net.HOME + "app-api.php?a=";
  public static String q(String s) { try { return URLEncoder.encode(s, "UTF-8"); } catch (Exception e) { return s; } }

  public static String uList(int page, String cat, String sort) { return BASE + "list&page=" + page + "&sort=" + sort + (cat.isEmpty() ? "" : "&cat=" + q(cat)); }
  public static String uSearch(String t) { return BASE + "search&q=" + q(t.length() > 60 ? t.substring(0, 60) : t); }
  public static String uApp(String slug) { return uApp(slug, 0, ""); }
  /** App detail plus what is installed, so the server can serve the patch pair that matches this phone. */
  public static String uApp(String slug, int vc, String sha) {
    String u = BASE + "app&slug=" + q(slug);
    if (vc > 0) u += "&installed_vc=" + vc;
    if (sha != null && !sha.isEmpty()) u += "&installed_sha256=" + q(sha);
    return u;
  }
  public static String uCats() { return BASE + "categories"; }
  public static String uUpdates(Collection<String> pk) { return uUpdates(pk, "", ""); }
  /**
   * Update check. installed_vc and installed_sha256 are comma aligned with packages, so the nth
   * value belongs to the nth package; an empty slot means "not installed here" or "not known yet".
   */
  public static String uUpdates(Collection<String> pk, String vcs, String shas) {
    String u = BASE + "updates&packages=" + q(android.text.TextUtils.join(",", pk));
    if (vcs != null && !vcs.isEmpty()) u += "&installed_vc=" + q(vcs);
    if (shas != null && !shas.isEmpty()) u += "&installed_sha256=" + q(shas);
    return u;
  }
  public static String uFeed(String since) { return BASE + "feed&since=" + q(since); }
  /** Counts one download on the store (keeps the app's download counter true for direct downloads). */
  public static String uDownload(String slug) { return BASE + "download&slug=" + q(slug); }

  public static List<AppItem> apps(String json) throws JSONException { return AppItem.list(json); }
  public static AppItem app(String json) throws JSONException { JSONObject r = new JSONObject(json); JSONObject o = r.optJSONObject("app"); return AppItem.from(o != null ? o : r); }
  public static List<String> cats(String json) throws JSONException {
    JSONArray a = new JSONObject(json).optJSONArray("categories"); List<String> out = new ArrayList<>();
    if (a != null) for (int i = 0; i < a.length(); i++) { Object o = a.get(i); out.add(o instanceof JSONObject ? ((JSONObject) o).optString("name") : String.valueOf(o)); }
    return out;
  }
  public static Map<String, String> versions(String json) throws JSONException {
    Map<String, String> m = new HashMap<>(); JSONArray a = new JSONObject(json).optJSONArray("updates");
    if (a != null) for (int i = 0; i < a.length(); i++) { JSONObject o = a.getJSONObject(i); m.put(o.optString("package"), o.optString("latest_version")); }
    return m;
  }
  // blocking helpers for background jobs: a blocked host is "no update info", never an exception
  public static Map<String, String> updates(Collection<String> pk) { return updates(pk, "", ""); }
  public static Map<String, String> updates(Collection<String> pk, String vcs, String shas) {
    if (pk.isEmpty()) return new HashMap<>();
    try { return versions(MOCK ? mock(uUpdates(pk)) : Net.getString(uUpdates(pk, vcs, shas))); } catch (Exception e) { return new HashMap<>(); }
  }
  public static List<AppItem> feed(String since) {
    try { return apps(MOCK ? mock(uFeed(since)) : Net.getString(uFeed(since))); } catch (Exception e) { return new ArrayList<>(); }
  }

  // ---- mock responses, same JSON shape as the real endpoints, so parsing is exercised ----
  public static String mock(String url) throws Exception {
    String a = url.contains("a=") ? url.substring(url.indexOf("a=") + 2).split("&")[0] : "";
    String[][] d = {{"مليونير الصعيد","ألعاب","1.2.0","24 MB"},{"مرتّل","دينية","2.0.1","11 MB"},{"Mango Gallery","أدوات","3.4.0","18 MB"},{"شيش بيش","ألعاب","1.0.5","32 MB"},{"وحي","دينية","1.1.0","9 MB"},{"برمجة","تعليم","1.0.0","14 MB"}};
    JSONArray arr = new JSONArray();
    String qv = param(url, "q"), slug = param(url, "slug"), cat = param(url, "cat");
    for (int i = 0; i < d.length; i++) {
      JSONObject o = new JSONObject().put("id", i + 1).put("slug", "mock-" + i).put("name", d[i][0]).put("category", d[i][1]).put("version", d[i][2]).put("size", d[i][3])
          .put("package", "mock.app" + i).put("developer", "مطور تجريبي").put("description", "بيانات تجريبية للشكل فقط. هذا الوصف لا يمثل تطبيقاً حقيقياً.\nيظهر هنا وصف التطبيق كاملاً.")
          .put("downloads", "1.2K").put("rating", "4.5").put("apk_url", "");
      if (a.equals("search") && !d[i][0].contains(qv)) continue;
      if (a.equals("list") && !cat.isEmpty() && !d[i][1].equals(cat)) continue;
      if (a.equals("app")) { if (!("mock-" + i).equals(slug)) continue; return new JSONObject().put("app", o.put("versions", new JSONArray().put(new JSONObject().put("version", d[i][2]).put("date", "2026-12-01").put("notes", "تحسينات عامة")))).toString(); }
      arr.put(o);
    }
    if (a.equals("categories")) return "{\"categories\":[\"ألعاب\",\"دينية\",\"أدوات\",\"تعليم\"]}";
    if (a.equals("updates") || a.equals("feed")) return "{\"apps\":[]}";
    if (a.equals("list") && !param(url, "page").equals("1")) return "{\"apps\":[]}";
    return new JSONObject().put("apps", arr).toString();
  }
  public static String param(String url, String k) {
    int i = url.indexOf("&" + k + "="); if (i < 0) return ""; String v = url.substring(i + k.length() + 2); int e = v.indexOf('&'); if (e >= 0) v = v.substring(0, e);
    try { return URLDecoder.decode(v, "UTF-8"); } catch (Exception x) { return v; }
  }
}
