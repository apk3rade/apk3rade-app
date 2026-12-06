package online.mangoad.apk3rade;

import online.mangoad.core.*;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Advertising requests. The store owns the form at /advertise and the admin panel owns the inbox,
 * so the app posts that same form: GET the page for its CSRF token, then POST the fields with the
 * session cookie the app already holds. No price is ever computed here.
 */
final class Adv {
  static final String PAGE = Net.HOME + "advertise";
  static final String OK = "وصل طلبك إلى إدارة المتجر";
  static final String ALL_APPS = "كل التطبيقات";

  static final class Req {
    String name = "", contact = "", company = "", dates = "", budget = "", details = "";
    final List<String> placements = new ArrayList<>();
    final List<String> apps = new ArrayList<>();
  }

  /** App names the advertiser can pick from, read live from the store so nothing is invented. */
  static List<String> apps() {
    List<String> out = new ArrayList<>();
    try {
      String json = Net.getString(Net.HOME + "app-api.php?a=list&page=1");
      org.json.JSONObject o = new org.json.JSONObject(json);
      org.json.JSONArray a = o.optJSONArray("apps");
      if (a != null) for (int i = 0; i < a.length(); i++) {
        org.json.JSONObject x = a.optJSONObject(i);
        if (x == null) continue;
        String n = x.optString("name", "").trim();
        if (!n.isEmpty() && !out.contains(n)) out.add(n);
      }
    } catch (Throwable ignored) { }
    return out;
  }

  static String csrf() throws Exception {
    String h = Net.getString(PAGE);
    Matcher m = Pattern.compile("name=\"csrf_token\" value=\"([^\"]+)\"").matcher(h);
    if (!m.find()) throw new java.io.IOException("no token");
    return m.group(1);
  }

  static void add(StringBuilder b, String k, String v) throws Exception {
    if (b.length() > 0) b.append('&');
    b.append(URLEncoder.encode(k, "UTF-8")).append('=').append(URLEncoder.encode(v == null ? "" : v, "UTF-8"));
  }

  /** Returns null when the store accepted the request, or one line to show the user. */
  static String submit(Req r) {
    try {
      StringBuilder b = new StringBuilder();
      add(b, "csrf_token", csrf());
      add(b, "action", "send_ad_request");
      add(b, "adv_name", r.name);
      add(b, "adv_contact", r.contact);
      add(b, "adv_company", r.company);
      add(b, "adv_dates", r.dates);
      add(b, "adv_budget", r.budget);
      add(b, "adv_details", r.details);
      for (String p : r.placements) add(b, "adv_placements[]", p);
      for (String p : r.apps) add(b, "adv_apps[]", p);
      byte[] out = b.toString().getBytes("UTF-8");
      HttpURLConnection c = (HttpURLConnection) new URL(PAGE).openConnection();
      c.setRequestMethod("POST"); c.setDoOutput(true);
      c.setConnectTimeout(12000); c.setReadTimeout(25000);
      c.setRequestProperty("User-Agent", Net.ua());
      c.setRequestProperty("Cookie", Net.cookie());
      c.setRequestProperty("Accept-Language", "ar");
      c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
      c.setRequestProperty("X-Requested-With", "apk3rade-app");
      c.setFixedLengthStreamingMode(out.length);
      try (OutputStream o = c.getOutputStream()) { o.write(out); }
      int code = c.getResponseCode();
      InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
      ByteArrayOutputStream buf = new ByteArrayOutputStream();
      if (in != null) try (InputStream i = in) { byte[] x = new byte[8192]; int n; while ((n = i.read(x)) > 0) buf.write(x, 0, n); }
      String body = new String(buf.toByteArray(), "UTF-8");
      if (body.contains(OK)) return null;
      if (body.contains("انتهت صلاحية")) return "انتهت صلاحية الجلسة. حاول مرة أخرى.";
      return "لم يصل الطلب. تحقق من الاتصال وحاول مرة أخرى.";
    } catch (Throwable t) {
      return "لم يصل الطلب. تحقق من الاتصال وحاول مرة أخرى.";
    }
  }
}
