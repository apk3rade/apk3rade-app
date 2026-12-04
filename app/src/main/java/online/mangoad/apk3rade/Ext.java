package online.mangoad.apk3rade;

import online.mangoad.core.*;
import org.json.*;
import java.util.*;

/** Comango extensions index (ext-index.css, JSON served under a .css name). The store lists; Comango installs and verifies. */
final class Ext {
  static final String COMANGO_PKG = "com.mangoad.comango";
  static final String INDEX = Net.HOME + "ext-index.css";
  static final class Item { String id = "", name = "", version = "", cgx = "", sig = "", sha = "", minBrowser = "", icon = "", url = ""; long size; List<String> perms = new ArrayList<>(); }

  /** Accepts a bare array or an object holding the array under extensions/items/list. Rows without id, name and an https cgx_url are dropped. */
  static List<Item> parse(String json) throws JSONException {
    String s = json.trim(); JSONArray a;
    if (s.startsWith("[")) a = new JSONArray(s);
    else { JSONObject o = new JSONObject(s); a = o.optJSONArray("extensions"); if (a == null) a = o.optJSONArray("items"); if (a == null) a = o.optJSONArray("list"); if (a == null) a = new JSONArray(); }
    List<Item> out = new ArrayList<>();
    for (int i = 0; i < a.length(); i++) {
      JSONObject o = a.optJSONObject(i); if (o == null) continue;
      Item x = new Item(); x.id = o.optString("id"); x.name = o.optString("name"); x.version = o.optString("version"); x.cgx = o.optString("cgx_url"); x.sig = o.optString("sig_url");
      x.sha = o.optString("sha256"); x.size = o.optLong("size"); x.minBrowser = o.optString("min_browser"); x.icon = Net.abs(o.optString("icon")); x.url = o.optString("url");
      JSONArray p = o.optJSONArray("permissions"); if (p != null) for (int k = 0; k < p.length(); k++) { Object v = p.opt(k); String t = v instanceof JSONObject ? ((JSONObject) v).optString("name") : String.valueOf(v); if (!t.isEmpty() && !t.equals("null")) x.perms.add(t); }
      if (x.id.isEmpty() || x.name.isEmpty() || !x.cgx.startsWith("https://")) continue;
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
