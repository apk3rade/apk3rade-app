package online.mangoad.mangopdf;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Recently opened documents, kept in preferences: uri, display name, page count, last page read. */
public final class Recents {
  public static final class Item {
    public String uri, name;
    public int pages, lastPage;
    public long size, at;
    public String id() { return Files.hash(uri); }
  }

  static SharedPreferences p(Context c) { return Theme.p(c); }

  public static List<Item> list(Context c) {
    List<Item> out = new ArrayList<>();
    try {
      JSONArray a = new JSONArray(p(c).getString("recents", "[]"));
      for (int i = 0; i < a.length(); i++) {
        JSONObject o = a.getJSONObject(i);
        Item it = new Item();
        it.uri = o.optString("uri"); it.name = o.optString("name");
        it.pages = o.optInt("pages"); it.lastPage = o.optInt("lastPage");
        it.size = o.optLong("size"); it.at = o.optLong("at");
        if (it.uri != null && !it.uri.isEmpty()) out.add(it);
      }
    } catch (Throwable t) { }
    return out;
  }

  public static void save(Context c, List<Item> items) {
    JSONArray a = new JSONArray();
    for (Item it : items) {
      try {
        JSONObject o = new JSONObject();
        o.put("uri", it.uri); o.put("name", it.name); o.put("pages", it.pages);
        o.put("lastPage", it.lastPage); o.put("size", it.size); o.put("at", it.at);
        a.put(o);
      } catch (Throwable t) { }
    }
    p(c).edit().putString("recents", a.toString()).apply();
  }

  public static void add(Context c, Item it) {
    List<Item> l = list(c);
    for (int i = 0; i < l.size(); i++) if (l.get(i).uri.equals(it.uri)) l.remove(i--);
    it.at = System.currentTimeMillis();
    l.add(0, it);
    while (l.size() > 12) l.remove(l.size() - 1);
    save(c, l);
  }

  public static void progress(Context c, String uri, int page) {
    List<Item> l = list(c);
    for (Item it : l) if (it.uri.equals(uri)) { it.lastPage = page; it.at = System.currentTimeMillis(); }
    save(c, l);
  }

  public static void remove(Context c, String uri) {
    List<Item> l = list(c);
    for (int i = 0; i < l.size(); i++) if (l.get(i).uri.equals(uri)) l.remove(i--);
    save(c, l);
  }

  public static Item find(Context c, String uri) {
    for (Item it : list(c)) if (it.uri.equals(uri)) return it;
    return null;
  }

  public static Item last(Context c) {
    List<Item> l = list(c);
    return l.isEmpty() ? null : l.get(0);
  }
}
