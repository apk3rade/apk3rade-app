package com.mangoad.comango;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

final class Store {
    final SharedPreferences sp;
    Store(Context c) { sp = c.getSharedPreferences("mb", Context.MODE_PRIVATE); }

    List<String[]> list(String key) {
        List<String[]> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(sp.getString(key, "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                out.add(new String[]{o.optString("t"), o.optString("u")});
            }
        } catch (Exception ignored) {}
        return out;
    }

    void save(String key, List<String[]> items) {
        JSONArray a = new JSONArray();
        try {
            for (String[] s : items) a.put(new JSONObject().put("t", s[0]).put("u", s[1]));
        } catch (Exception ignored) {}
        sp.edit().putString(key, a.toString()).apply();
    }

    void addFront(String key, String title, String url, int max) {
        List<String[]> l = list(key);
        for (int i = l.size() - 1; i >= 0; i--) if (l.get(i)[1].equals(url)) l.remove(i);
        l.add(0, new String[]{title == null || title.isEmpty() ? url : title, url});
        while (l.size() > max) l.remove(l.size() - 1);
        save(key, l);
    }

    boolean has(String key, String url) {
        for (String[] s : list(key)) if (s[1].equals(url)) return true;
        return false;
    }

    void remove(String key, String url) {
        List<String[]> l = list(key);
        for (int i = l.size() - 1; i >= 0; i--) if (l.get(i)[1].equals(url)) l.remove(i);
        save(key, l);
    }

    boolean flag(String k, boolean d) { return sp.getBoolean(k, d); }
    void setFlag(String k, boolean v) { sp.edit().putBoolean(k, v).apply(); }
}
