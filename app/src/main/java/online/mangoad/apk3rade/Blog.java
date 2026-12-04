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
  static final class Block { String type = "p", text = "", src = ""; List<String> items = new ArrayList<>(); }

  static JSONArray arr(String json, String... keys) throws JSONException {
    String s = json.trim(); if (s.startsWith("[")) return new JSONArray(s);
    JSONObject o = new JSONObject(s); for (String k : keys) { JSONArray a = o.optJSONArray(k); if (a != null) return a; } return new JSONArray();
  }
  static Post head(JSONObject o) {
    Post p = new Post(); p.id = o.optString("id"); p.slug = o.optString("slug"); p.title = o.optString("title"); p.excerpt = o.optString("excerpt"); p.cover = Net.abs(o.optString("cover"));
    p.category = o.optString("category"); p.publishedAt = o.optString("published_at"); p.url = o.optString("url"); p.minutes = o.optInt("reading_minutes"); return p;
  }
  static List<Post> parseList(String json) throws JSONException {
    JSONArray a = arr(json, "posts", "items", "list"); List<Post> out = new ArrayList<>();
    for (int i = 0; i < a.length(); i++) { JSONObject o = a.optJSONObject(i); if (o == null) continue; Post p = head(o); if (!p.id.isEmpty() && !p.title.isEmpty()) out.add(p); }
    return out;
  }
  static Post parsePost(String json) throws JSONException {
    JSONObject o = new JSONObject(json.trim()); if (o.optJSONObject("post") != null) o = o.getJSONObject("post");
    Post p = head(o); JSONArray b = o.optJSONArray("body"); if (b == null) b = o.optJSONArray("blocks");
    if (b != null) for (int i = 0; i < b.length(); i++) {
      Object v = b.opt(i); Block k = new Block();
      if (v instanceof String) k.text = (String) v;
      else if (v instanceof JSONObject) {
        JSONObject j = (JSONObject) v; k.type = j.optString("type", "p"); k.text = j.optString("text"); k.src = Net.abs(j.optString("src"));
        JSONArray it = j.optJSONArray("items"); if (it != null) for (int q = 0; q < it.length(); q++) k.items.add(it.optString(q));
      } else continue;
      if (k.text.isEmpty() && k.items.isEmpty() && k.src.isEmpty()) continue;
      p.body.add(k);
    }
    return p;
  }
  static void list(Net.Cb<List<Post>> cb) { Net.async(() -> parseList(Net.getString(INDEX)), cb); }
  static void post(String id, Net.Cb<Post> cb) { Net.async(() -> parsePost(Net.getString(postUrl(id))), cb); }
  static String meta(Post p) {
    String d = Fmt.date(p.publishedAt); String r = p.minutes > 0 ? Fmt.count(p.minutes, "دقيقة قراءة", "دقيقتا قراءة", "دقائق قراءة", "دقيقة قراءة") : "";
    return d.isEmpty() ? r : r.isEmpty() ? d : d + " · " + r;
  }
}
