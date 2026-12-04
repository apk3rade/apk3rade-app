package online.mangoad.mangopdf;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/** Page bookmarks per document, kept on the device. */
public final class Marks {
  private Marks() { }

  static SharedPreferences p(Context c) { return Theme.p(c); }

  public static List<Integer> list(Context c, String id) {
    List<Integer> out = new ArrayList<>();
    String raw = p(c).getString("mk:" + id, "");
    if (raw == null || raw.isEmpty()) return out;
    for (String s : raw.split(",")) {
      try { out.add(Integer.parseInt(s.trim())); } catch (Exception e) { }
    }
    return out;
  }

  public static boolean has(Context c, String id, int page) { return list(c, id).contains(page); }

  public static boolean toggle(Context c, String id, int page) {
    List<Integer> all = list(c, id);
    boolean added;
    if (all.contains(page)) { all.remove(Integer.valueOf(page)); added = false; }
    else { all.add(page); added = true; }
    save(c, id, all);
    return added;
  }

  public static void remove(Context c, String id, int page) {
    List<Integer> all = list(c, id);
    all.remove(Integer.valueOf(page));
    save(c, id, all);
  }

  public static void clear(Context c, String id) { p(c).edit().remove("mk:" + id).apply(); }

  static void save(Context c, String id, List<Integer> all) {
    StringBuilder b = new StringBuilder();
    for (int i = 0; i < all.size(); i++) {
      if (i > 0) b.append(',');
      b.append(all.get(i));
    }
    p(c).edit().putString("mk:" + id, b.toString()).apply();
  }
}
