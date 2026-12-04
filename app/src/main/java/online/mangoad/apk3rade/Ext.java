package online.mangoad.apk3rade;

import online.mangoad.core.*;
import org.json.*;
import java.util.*;

/** Comango extensions index (ext-index.css, JSON served under a .css name). The store lists; Comango installs and verifies. */
final class Ext {
  static final String COMANGO_PKG = "com.mangoad.comango";
  static final String INDEX = Net.HOME + "ext-index.css";
  static final class Item { String id = "", pkg = "", summary = "", author = "", name = "", version = "", cgx = "", sig = "", sha = "", minBrowser = "", icon = "", url = ""; long size; List<String> perms = new ArrayList<>(); }

  /** ext-index.css: {generated_at, count, results[]}. Unpublished rows (empty cgx_url) and rows without an https cgx_url are dropped. */
  static List<Item> parse(String json) throws JSONException {
    JSONArray a = new JSONObject(json.trim()).optJSONArray("results"); List<Item> out = new ArrayList<>(); if (a == null) return out;
    for (int i = 0; i < a.length(); i++) {
      JSONObject o = a.optJSONObject(i); if (o == null) continue;
      Item x = new Item(); x.id = o.optString("id"); x.pkg = o.optString("package_id"); x.name = o.optString("name"); x.summary = o.optString("summary"); x.author = o.optString("author"); x.version = o.optString("version"); x.cgx = o.optString("cgx_url"); x.sig = o.optString("sig_url");
      x.sha = o.optString("sha256"); x.size = o.optLong("size_bytes"); x.minBrowser = o.optString("min_browser"); x.icon = o.optString("icon"); x.url = o.optString("url");
      JSONArray p = o.optJSONArray("permissions"); if (p != null) for (int k = 0; k < p.length(); k++) { String t = p.optString(k); if (!t.isEmpty()) x.perms.add(t); }
      if (x.id.isEmpty() || x.name.isEmpty() || !x.cgx.startsWith("https://") || !x.sig.startsWith("https://")) continue;
      out.add(x);
    }
    return out;
  }
  /** Text with a fixed line height only at normal scale: at large font sizes a fixed height makes lines overlap. */
  static android.widget.TextView t(android.content.Context c, String s, float sp, int color, int weight, float lh) { return U.tv(c, s, sp, color, weight, c.getResources().getConfiguration().fontScale > 1.15f ? 0 : lh); }
  static android.widget.TextView t(android.content.Context c, String s, float sp, int color, int weight) { return t(c, s, sp, color, weight, 0); }
  static String size(long b) { if (b <= 0) return ""; double kb = b / 1024.0; return kb >= 1024 ? Fmt.mega(kb / 1024) : Fmt.num(kb) + " ك.ب"; }
  static boolean comangoInstalled(android.content.Context c) { try { c.getPackageManager().getPackageInfo(COMANGO_PKG, 0); return true; } catch (Throwable t) { return false; } }
  /** Fetch once per process; true only when the index answered with at least one valid extension. */
  static volatile List<Item> cache;
  static void load(final Net.Cb<List<Item>> cb) {
    Net.async(() -> { List<Item> l = parse(Net.getString(INDEX)); cache = l; return l; }, cb);
  }
}
