package com.mangoad.comango;

import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Local copy of the store's apps.json, filtered on-device so typed text never leaves the phone. */
final class StoreIndex {
    static final class Item {
        String slug, name, nameEn, icon, summary, version, type, url, cgx;
        double sizeMb;
        boolean isExt() { return "extension".equals(type) || "ext".equals(type) || (cgx != null && !cgx.isEmpty()); }
    }
    final List<Item> items = new ArrayList<>();

    static StoreIndex parse(String json) {
        StoreIndex ix = new StoreIndex();
        try {
            String t = json.trim();
            JSONArray a = t.startsWith("[") ? new JSONArray(t) : new JSONObject(t).optJSONArray("results");
            if (a == null) return ix;
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o == null) continue;
                Item it = new Item();
                it.slug = o.optString("slug"); it.name = o.optString("name"); it.nameEn = o.optString("name_en");
                it.icon = o.optString("icon"); it.summary = o.optString("summary"); it.version = o.optString("version");
                it.type = o.optString("type", "app"); if (it.type.isEmpty()) it.type = "app"; it.url = o.optString("url"); it.sizeMb = o.optDouble("size_mb", 0);
                String pkg = o.optString("cgx", o.optString("package", ""));
                it.cgx = pkg.startsWith("https://") ? pkg : "";
                if (!it.cgx.isEmpty()) it.type = "extension";
                if (!it.url.startsWith("https://") || (it.name.isEmpty() && it.nameEn.isEmpty())) continue;
                ix.items.add(it);
            }
        } catch (Exception ignored) {}
        return ix;
    }

    static String norm(String s) {
        return s == null ? "" : s.toLowerCase(Locale.ROOT).replaceAll("[\\u064B-\\u065F\\u0640]", "")
            .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ى', 'ي').replace('ة', 'ه').trim();
    }

    /** Prefix matches on any word rank first, then substring matches. */
    List<Item> search(String q, int limit) {
        String n = norm(q);
        List<Item> out = new ArrayList<>();
        if (n.length() < 2) return out;
        List<Item> second = new ArrayList<>();
        for (Item it : items) {
            String hay = norm(it.name) + " " + norm(it.nameEn) + " " + norm(it.slug.replace('-', ' '));
            boolean pre = false;
            for (String w : hay.split("\\s+")) if (w.startsWith(n)) { pre = true; break; }
            if (pre) out.add(it); else if (hay.contains(n)) second.add(it);
        }
        out.addAll(second);
        return out.size() > limit ? new ArrayList<>(out.subList(0, limit)) : out;
    }

    /** Both indexes are JSON served on .css paths: the host's challenge only lets .css/.svg/.woff2 through. */
    static final String URL = "https://apk3rade.mangoad.online/apps-index.css";
    static final String EXT_URL = "https://apk3rade.mangoad.online/ext-index.css";
    static volatile StoreIndex current;

    void add(StoreIndex other) { if (other != null) items.addAll(other.items); }

    /** Loads the cached copies at once, then refreshes both in the background when older than 6 hours. Failures are silent. */
    static void load(final android.content.Context c) {
        final java.io.File fa = new java.io.File(c.getFilesDir(), "apps-index.json");
        final java.io.File fe = new java.io.File(c.getFilesDir(), "ext-index.json");
        StoreIndex cached = new StoreIndex();
        cached.add(readCache(fa));
        cached.add(readCache(fe));
        if (!cached.items.isEmpty()) current = cached;
        boolean fresh = fa.exists() && fe.exists()
            && System.currentTimeMillis() - fa.lastModified() < 6L * 3600 * 1000
            && System.currentTimeMillis() - fe.lastModified() < 6L * 3600 * 1000;
        if (fresh) return;
        new Thread(() -> {
            StoreIndex a = download(URL, fa), e = download(EXT_URL, fe);
            StoreIndex merged = new StoreIndex();
            merged.add(a != null ? a : readCache(fa));
            merged.add(e != null ? e : readCache(fe));
            if (!merged.items.isEmpty()) current = merged;
        }, "store-index").start();
    }

    static StoreIndex readCache(java.io.File f) {
        try { if (f.exists()) return parse(new String(java.nio.file.Files.readAllBytes(f.toPath()), "UTF-8")); } catch (Exception ignored) {}
        return new StoreIndex();
    }

    static StoreIndex download(String url, java.io.File cache) {
        try {
            java.net.HttpURLConnection h = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
            h.setConnectTimeout(8000); h.setReadTimeout(10000);
            h.setRequestProperty("User-Agent", "Comango/0.4 okhttp/4.12.0 (Android)");
            if (h.getResponseCode() != 200) return null;
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream(); byte[] b = new byte[8192]; int n;
            java.io.InputStream in = h.getInputStream();
            while ((n = in.read(b)) > 0 && bo.size() < 4_000_000) bo.write(b, 0, n);
            StoreIndex ix = parse(bo.toString("UTF-8"));
            if (ix.items.isEmpty()) return null;
            java.nio.file.Files.write(cache.toPath(), bo.toByteArray());
            return ix;
        } catch (Exception ignored) { return null; }
    }
}
