package online.mangoad.apk3rade;

import online.mangoad.core.*;
import org.json.*;
import java.util.*;

/** Blog data for the native reader: blog-index.css (list) and blog-post-<id>.css (sanitized body blocks), JSON served under a .css name. */
final class Blog {
  static final String INDEX = Net.HOME + "blog-index.css";
  static String postUrl(String id) { return Net.HOME + "blog-post-" + id + ".css"; }
  static final class Post { String id = "", slug = "", title = "", excerpt = "", cover = "", category = "", publishedAt = "", url = ""; int minutes; List<Block> body = new ArrayList<>(); }
  /** type: p, h2, h3, ul, ol, quote, img. Text-bearing blocks use text; lists use items; img uses src and alt. */
  static final class Span { String x = "", href = ""; boolean bold; }
  /** t = h2, h3, p, ul, ol, img, quote, table (server schema 5-block-schema). h2/h3/quote use text; p uses spans; lists use items (each an array of spans); img uses src, alt, cap; table uses rows of plain strings. */
  static final class Block { String type = "p", text = "", src = "", alt = "", cap = ""; List<Span> spans = new ArrayList<>(); List<List<Span>> items = new ArrayList<>(); List<List<String>> rows = new ArrayList<>(); }

  static JSONArray arr(String json) throws JSONException { return new JSONObject(json.trim()).optJSONArray("results") == null ? new JSONArray() : new JSONObject(json.trim()).getJSONArray("results"); }
  static Post head(JSONObject o) {
    Post p = new Post(); p.id = o.optString("id"); p.slug = o.optString("slug"); p.title = o.optString("title"); p.excerpt = o.optString("excerpt"); p.cover = o.optString("cover");
    p.category = o.optString("category"); p.publishedAt = o.optString("published_at"); p.url = o.optString("url"); p.minutes = o.optInt("reading_minutes"); return p;
  }
  static List<Post> parseList(String json) throws JSONException {
    JSONArray a = arr(json); List<Post> out = new ArrayList<>();
    for (int i = 0; i < a.length(); i++) { JSONObject o = a.optJSONObject(i); if (o == null) continue; Post p = head(o); if (!p.id.isEmpty() && !p.title.isEmpty()) out.add(p); }
    return out;
  }
  static List<Span> spans(JSONArray a) {
    List<Span> out = new ArrayList<>(); if (a == null) return out;
    for (int i = 0; i < a.length(); i++) { JSONObject o = a.optJSONObject(i); if (o == null) continue; Span s = new Span(); s.x = o.optString("x"); s.bold = o.optInt("b") == 1; String h = o.optString("h"); s.href = h.startsWith("http://") || h.startsWith("https://") ? h : ""; if (!s.x.isEmpty()) out.add(s); }
    return out;
  }
  static Post parsePost(String json) throws JSONException {
    JSONObject o = new JSONObject(json.trim()); Post p = head(o); JSONArray b = o.optJSONArray("blocks");
    if (b != null) for (int i = 0; i < b.length(); i++) {
      JSONObject j = b.optJSONObject(i); if (j == null) continue; Block k = new Block(); k.type = j.optString("t");
      switch (k.type) {
        case "h2": case "h3": case "quote": k.text = j.optString("x"); break;
        case "p": k.spans = spans(j.optJSONArray("s")); break;
        case "ul": case "ol": { JSONArray it = j.optJSONArray("items"); if (it != null) for (int q = 0; q < it.length(); q++) { List<Span> sp = spans(it.optJSONArray(q)); if (!sp.isEmpty()) k.items.add(sp); } break; }
        case "img": k.src = j.optString("url"); k.alt = j.optString("alt"); k.cap = j.optString("cap"); if (!k.src.startsWith("https://")) continue; break;
        case "table": { JSONArray rs = j.optJSONArray("rows"); if (rs != null) for (int q = 0; q < rs.length(); q++) { JSONArray r = rs.optJSONArray(q); if (r == null) continue; List<String> row = new ArrayList<>(); for (int z = 0; z < r.length(); z++) row.add(r.optString(z)); k.rows.add(row); } break; }
        default: continue; // unknown block types are skipped, never guessed
      }
      if (k.text.isEmpty() && k.spans.isEmpty() && k.items.isEmpty() && k.src.isEmpty() && k.rows.isEmpty()) continue;
      p.body.add(k);
    }
    return p;
  }
  static void list(Net.Cb<List<Post>> cb) { Net.async(() -> parseList(Net.getString(INDEX)), cb); }
  static void post(String id, Net.Cb<Post> cb) { Net.async(() -> parsePost(Net.getString(postUrl(id))), cb); }
  /** published_at is "YYYY-MM-DD HH:MM:SS" (server time, no zone): shown as a plain date, never shifted. */
  static String day(String s) { try { int m = Integer.parseInt(s.substring(5, 7)), d = Integer.parseInt(s.substring(8, 10)); return Fmt.num(d) + " " + Fmt.MONTHS[m - 1] + " " + s.substring(0, 4); } catch (Throwable t) { return ""; } }
  static String meta(Post p) {
    String d = day(p.publishedAt); String r = p.minutes > 0 ? Fmt.count(p.minutes, "دقيقة قراءة", "دقيقتا قراءة", "دقائق قراءة", "دقيقة قراءة") : "";
    return d.isEmpty() ? r : r.isEmpty() ? d : d + " · " + r;
  }
}
