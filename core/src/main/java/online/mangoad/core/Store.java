package online.mangoad.core;

import java.io.*;
import java.net.*;
import java.util.*;

/**
 * The store's own download route. The download page mints a one-time go= link; that link answers with a
 * redirect to the real file (or streams it), so a download made through here is the same download the
 * site counts. Member-only editions answer with a redirect to the app page instead of a link.
 */
public final class Store {
  public static final int OK = 0, MEMBER = 1, GONE = 2, FAIL = 3;

  public static final class Result {
    public int status = FAIL;
    public String url = "", page = "", msg = "";
    static Result of(int s, String u, String p, String m) { Result r = new Result(); r.status = s; r.url = u; r.page = p; r.msg = m; return r; }
  }

  /** Slugs the store lists as member-only, learned from its own pages. */
  static final Set<String> members = Collections.synchronizedSet(new LinkedHashSet<String>());
  static final Map<String, String[]> memberInfo = Collections.synchronizedMap(new LinkedHashMap<String, String[]>());
  /** Slugs whose whole listing is the paid edition: the store sends a free-route request to the app page. */
  static final Set<String> premiumOnly = Collections.synchronizedSet(new LinkedHashSet<String>());

  /** The store lists a member edition for this app (it may still have a free edition). */
  public static boolean memberApp(String slug) { return slug != null && !slug.isEmpty() && members.contains(slug); }
  public static void markMember(String slug) { if (slug != null && !slug.isEmpty()) members.add(slug); }
  /** No free file at all: the store will not serve a download to a non-member. */
  public static boolean premiumOnly(String slug) { return slug != null && !slug.isEmpty() && premiumOnly.contains(slug); }
  public static void markPremiumOnly(String slug) { if (slug != null && !slug.isEmpty()) premiumOnly.add(slug); }
  public static List<String[]> memberList() { synchronized (memberInfo) { return new ArrayList<>(memberInfo.values()); } }
  public static void clearMembers() { members.clear(); memberInfo.clear(); premiumOnly.clear(); }

  /** Absolute download page for a slug, or the URL itself when one was given. */
  public static String page(String slugOrUrl) {
    String u = slugOrUrl == null ? "" : slugOrUrl.trim();
    if (u.startsWith("http")) return u;
    return Net.HOME + "download/" + u;
  }

  /** The one-time go= link inside the store's download page, or "" when the page has none. */
  public static String goLink(String html) {
    if (html == null) return "";
    int i = html.indexOf("go=1&");
    if (i < 0) return "";
    int j = i;
    while (j < html.length()) {
      char ch = html.charAt(j);
      if (ch == '"' || ch == '\'' || ch == '<' || ch == '>' || ch == ' ' || ch == '\n' || ch == '\r') break;
      j++;
    }
    String s = unescape(html.substring(i, j));
    return s.contains("token=") ? s : "";
  }

  /**
   * Walk the store's download route for one app and hand back the file URL.
   * MEMBER means the store says the edition needs a membership; GONE means the listing has no file.
   */
  public static Result resolve(String slug, String dlPage) {
    String pg = page(dlPage == null || dlPage.isEmpty() ? slug : dlPage);
    try {
      Net.awaitReady();
      Reply r1 = get(pg, null);
      if (isRedirect(r1.code)) {
        Result r = afterRedirect(r1.location, pg);
        if (r != null) return r;
      }
      if (r1.code == 404 || r1.code == 410) return Result.of(GONE, "", pg, "HTTP " + r1.code);
      if (r1.code != 200) return Result.of(FAIL, "", pg, "HTTP " + r1.code);
      String go = goLink(r1.text);
      if (go.isEmpty()) return Result.of(FAIL, "", pg, "no download link on the page");
      String link = pg + (pg.indexOf('?') >= 0 ? "&" : "?") + go;
      Reply r2 = get(link, pg);
      if (isRedirect(r2.code)) {
        Result r = afterRedirect(r2.location, pg);
        if (r != null) return r;
      }
      if (r2.code == 200 && !isHtml(r2.type)) return Result.of(OK, link, pg, ""); // the link itself streams the file
      if (r2.code == 404 || r2.code == 410) return Result.of(GONE, "", pg, "HTTP " + r2.code);
      return Result.of(FAIL, "", pg, "HTTP " + r2.code);
    } catch (Throwable t) {
      return Result.of(FAIL, "", pg, String.valueOf(t.getMessage()));
    }
  }

  static Result afterRedirect(String loc, String pg) {
    if (loc == null || loc.isEmpty()) return Result.of(FAIL, "", pg, "empty redirect");
    String abs = loc.startsWith("http") ? loc : Net.HOME + (loc.startsWith("/") ? loc.substring(1) : loc);
    if (abs.contains("/app/")) return Result.of(MEMBER, "", pg, "");
    if (Net.trusted(abs)) return Result.of(OK, abs, pg, "");
    return Result.of(FAIL, "", pg, "untrusted redirect: " + abs);
  }

  static boolean isRedirect(int c) { return c == 301 || c == 302 || c == 303 || c == 307 || c == 308; }
  static boolean isHtml(String type) { return type != null && type.toLowerCase(Locale.US).contains("html"); }

  static final class Reply { int code; String location, type, text = ""; }

  static Reply get(String url, String referer) throws IOException {
    HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
    c.setInstanceFollowRedirects(false);
    c.setConnectTimeout(12000); c.setReadTimeout(20000);
    c.setRequestProperty("User-Agent", Net.ua());
    c.setRequestProperty("Accept-Language", "ar");
    String ck = Net.cookie(); if (!ck.isEmpty()) c.setRequestProperty("Cookie", ck);
    if (referer != null && !referer.isEmpty()) c.setRequestProperty("Referer", referer);
    Reply r = new Reply();
    try {
      r.code = c.getResponseCode();
      r.location = c.getHeaderField("Location");
      r.type = c.getContentType();
      if (r.code == 200 && isHtml(r.type)) {
        InputStream in = c.getInputStream();
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        int n, total = 0;
        while (total < 262144 && (n = in.read(buf)) > 0) { o.write(buf, 0, n); total += n; }
        in.close();
        r.text = new String(o.toByteArray(), "UTF-8");
      }
    } finally {
      try { c.disconnect(); } catch (Throwable t) { }
    }
    return r;
  }

  /** Member-only apps as the store's own home page lists them: {slug, name, tier, size, icon}. */
  public static List<String[]> parseMembers(String html) {
    List<String[]> out = new ArrayList<>();
    if (html == null) return out;
    int i = html.indexOf("id=\"members-apps\"");
    if (i < 0) return out;
    int end = html.indexOf("</section>", i);
    String block = end > i ? html.substring(i, end) : html.substring(i);
    int p = 0;
    while (out.size() < 40) {
      int k = block.indexOf("href=\"app/", p);
      if (k < 0) break;
      int q = k + "href=\"app/".length();
      int q2 = block.indexOf('"', q);
      if (q2 < 0) break;
      String slug = unescape(block.substring(q, q2)).trim();
      while (slug.startsWith("/")) slug = slug.substring(1);
      while (slug.endsWith("/")) slug = slug.substring(0, slug.length() - 1);
      int next = block.indexOf("href=\"app/", q2);
      String seg = block.substring(q2, next < 0 ? block.length() : next);
      String name = tag(seg, "mbr-nm"), tier = tag(seg, "mbr-tier"), icon = attr(seg, "src"), size = "";
      int bd = seg.indexOf("<bdi");
      if (bd >= 0) {
        int b1 = seg.indexOf('>', bd), b2 = seg.indexOf("</bdi>", b1);
        if (b1 > 0 && b2 > b1) size = unescape(seg.substring(b1 + 1, b2)).trim();
      }
      if (!slug.isEmpty() && !slug.contains("'")) {
        String[] row = {slug, name, tier, size, icon};
        out.add(row);
        memberInfo.put(slug, row);
        members.add(slug);
      }
      p = q2 + 1;
    }
    return out;
  }

  static String tag(String html, String cls) {
    int i = html.indexOf("class=\"" + cls + "\"");
    if (i < 0) return "";
    int a = html.indexOf('>', i), b = html.indexOf('<', a + 1);
    if (a < 0 || b < 0) return "";
    return unescape(html.substring(a + 1, b)).trim();
  }

  static String attr(String html, String name) {
    int i = html.indexOf(name + "=\"");
    if (i < 0) return "";
    int a = i + name.length() + 2, b = html.indexOf('"', a);
    return b > a ? unescape(html.substring(a, b)).trim() : "";
  }

  static String unescape(String s) {
    if (s == null || s.indexOf('&') < 0) return s == null ? "" : s;
    return s.replace("&amp;", "&").replace("&quot;", "\"").replace("&#39;", "'").replace("&#x27;", "'")
        .replace("&lt;", "<").replace("&gt;", ">").replace("&nbsp;", " ");
  }
}
