package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.content.Context;
import org.json.*;
import java.util.*;

/** Local favorites and search history. */
final class Fav {
  static List<AppItem> all(Context c) {
    List<AppItem> l = new ArrayList<>();
    try { JSONArray a = new JSONArray(T.p(c).getString("favs", "[]")); for (int i = 0; i < a.length(); i++) l.add(AppItem.from(a.getJSONObject(i))); } catch (Exception e) { }
    return l;
  }
  static boolean is(Context c, String slug) { for (AppItem a : all(c)) if (a.slug.equals(slug)) return true; return false; }
  static boolean toggle(Context c, AppItem it) {
    List<AppItem> l = all(c); boolean had = false; Iterator<AppItem> x = l.iterator();
    while (x.hasNext()) if (x.next().slug.equals(it.slug)) { x.remove(); had = true; }
    if (!had) l.add(0, it);
    JSONArray a = new JSONArray(); for (AppItem i : l) a.put(i.toJson());
    T.p(c).edit().putString("favs", a.toString()).apply();
    return !had;
  }
  static List<String> history(Context c) {
    List<String> l = new ArrayList<>();
    try { JSONArray a = new JSONArray(T.p(c).getString("hist", "[]")); for (int i = 0; i < a.length(); i++) l.add(a.getString(i)); } catch (Exception e) { }
    return l;
  }
  static void addHistory(Context c, String q) {
    q = q.trim(); if (q.length() < 2) return;
    List<String> l = history(c); l.remove(q); l.add(0, q); while (l.size() > 12) l.remove(l.size() - 1);
    T.p(c).edit().putString("hist", new JSONArray(l).toString()).apply();
  }
  static void removeHistory(Context c, String q) { List<String> l = history(c); l.remove(q); T.p(c).edit().putString("hist", new JSONArray(l).toString()).apply(); }
  static void clearHistory(Context c) { T.p(c).edit().remove("hist").apply(); }
}
