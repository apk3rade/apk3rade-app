package com.mangoad.comango;

import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * YouTube filter rules that can be updated without shipping a new build.
 *
 * The app always carries a bundled copy in assets/yt-rules.json. A newer copy can be downloaded from
 * the store host: manifest.json (version, file list, hashes) plus manifest.sig, an ECDSA P-256 /
 * SHA-256 signature over the exact manifest bytes, checked against the same store key that signs .cgx
 * packages. Every rule file is hash-checked against the signed manifest before anything is swapped in,
 * and the pack is written to a temp folder and moved into place, so a broken or tampered download
 * leaves the previous rules running.
 *
 * Pack shape (yt.css): { "version": 2, "updated": "2026-12-04",
 *   "ads": [selectors hidden always], "shorts": [selectors hidden when the Shorts switch is on],
 *   "layout": [selectors hidden for the mobile layout cleanup], "css": [raw CSS rules] }
 */
final class Rules {
    static final String BASE = "https://apk3rade.mangoad.online/rules/";
    /**
     * The host's JS challenge only lets .css, .svg, .woff2 and robots through, so the JSON bodies and the
     * signature ride on .css URLs. Nothing about the content changes, only the path.
     */
    static final String MANIFEST = "manifest.css", SIGNATURE = "manifest-sig.css";
    /** Overridable so the update path can be tested against a local server. */
    static volatile String base = BASE;
    static final String PACK = "yt.css";
    static final long CHECK_EVERY_MS = 24L * 3600 * 1000;
    static final int MAX_BYTES = 512 * 1024;

    static volatile int version;
    static volatile String updated = "";
    static volatile List<String> ads = new ArrayList<>(), shorts = new ArrayList<>(), layout = new ArrayList<>(), extra = new ArrayList<>();
    static volatile boolean remote;
    static volatile String status = "";
    static volatile int generation;

    private Rules() {}

    static File dir(Context c) { return new File(c.getFilesDir(), "rules"); }
    private static File stamp(Context c) { return new File(c.getFilesDir(), "rules.stamp"); }

    /** Bundled rules first, then a verified downloaded pack if one is on disk. */
    static void init(Context c) {
        loadBundled(c);
        File p = new File(dir(c), PACK);
        if (p.exists() && new File(dir(c), "VERIFIED").exists()) {
            try { applyPack(new String(readFile(p), "UTF-8"), true); } catch (Throwable ignored) {}
        }
    }

    static void loadBundled(Context c) {
        try (InputStream in = c.getAssets().open("yt-rules.json")) { applyPack(new String(readAll(in, MAX_BYTES), "UTF-8"), false); }
        catch (Throwable ignored) {}
    }

    /** Drops the downloaded pack and goes back to the copy that ships inside the app. */
    static void reset(Context c) {
        deleteRec(dir(c));
        try { stamp(c).delete(); } catch (Throwable ignored) {}
        loadBundled(c);
        status = "رجعنا للقواعد المدمجة";
    }

    static synchronized void applyPack(String json, boolean isRemote) {
        try {
            JSONObject o = new JSONObject(json);
            int v = o.optInt("version", 1);
            if (isRemote && v < version) return;
            List<String> a = list(o, "ads"), s = list(o, "shorts"), l = list(o, "layout"), x = list(o, "css");
            if (a.isEmpty() && s.isEmpty() && l.isEmpty() && x.isEmpty()) return;
            version = v; updated = o.optString("updated", "");
            ads = a; shorts = s; layout = l; extra = x;
            remote = isRemote; generation++;
        } catch (Throwable ignored) {}
    }

    static List<String> list(JSONObject o, String k) {
        List<String> r = new ArrayList<>();
        JSONArray a = o.optJSONArray(k);
        if (a != null) for (int i = 0; i < a.length(); i++) { String s = a.optString(i, "").trim(); if (!s.isEmpty()) r.add(s); }
        return r;
    }

    /** One CSS rule that hides every selector in the list, or "" when the list is empty. */
    static String hide(List<String> sels) {
        StringBuilder b = new StringBuilder();
        for (String s : sels) { if (s.indexOf('{') >= 0) continue; if (b.length() > 0) b.append(','); b.append(s); }
        return b.length() == 0 ? "" : b.append("{display:none!important}").toString();
    }

    /** Raw CSS rules as a JS array literal, so the injected script can insert them directly. */
    static String rawJs() {
        StringBuilder b = new StringBuilder("[");
        for (String s : extra) {
            if (s.indexOf('{') < 0 || s.indexOf('@') >= 0) continue;
            if (b.length() > 1) b.append(',');
            b.append('\'').append(ContentFilter.js(s)).append('\'');
        }
        return b.append(']').toString();
    }

    /** ISO date to "4 ديسمبر 2026", so an RTL line does not scramble the digits. */
    static String arDate(String iso) {
        String[] m = {"يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"};
        try {
            String[] p = iso.split("-");
            return Integer.parseInt(p[2]) + " " + m[Integer.parseInt(p[1]) - 1] + " " + p[0];
        } catch (Throwable t) { return iso; }
    }

    static String summary() {
        return "الإصدار " + version + (updated.isEmpty() ? "" : " • " + arDate(updated)) + (remote ? " • محدّثة من المتجر" : " • المدمجة");
    }

    // ---- verification ----

    static PublicKey storeKey(Context c) {
        try (InputStream in = c.getAssets().open("store_pub.der")) {
            return KeyFactory.getInstance("EC").generatePublic(new X509EncodedKeySpec(readAll(in, 8192)));
        } catch (Throwable t) { return null; }
    }

    static boolean verify(PublicKey k, byte[] data, byte[] sig) {
        if (k == null || data == null || sig == null || sig.length == 0) return false;
        try {
            Signature s = Signature.getInstance("SHA256withECDSA");
            s.initVerify(k); s.update(data);
            return s.verify(sig);
        } catch (Throwable t) { return false; }
    }

    /** The signature file may be raw DER or base64 text; both are accepted. */
    static byte[] decodeSig(byte[] b) {
        if (b == null) return null;
        boolean text = true;
        for (byte x : b) { if (x == '\n' || x == '\r' || x == ' ') continue; if (x < 0x2B || x > 0x7A) { text = false; break; } }
        if (!text) return b;
        try { return android.util.Base64.decode(new String(b, "UTF-8").trim(), android.util.Base64.DEFAULT); } catch (Throwable t) { return b; }
    }

    static String sha256hex(byte[] b) {
        try {
            MessageDigest d = MessageDigest.getInstance("SHA-256");
            byte[] h = d.digest(b);
            StringBuilder s = new StringBuilder();
            for (byte x : h) s.append(String.format(java.util.Locale.ROOT, "%02x", x));
            return s.toString();
        } catch (Throwable t) { return ""; }
    }

    // ---- update ----

    /**
     * Checks the store for a newer pack. Runs on its own thread; done is posted on the main thread and
     * only runs when the active rules actually changed.
     */
    static void check(final Context c, final PublicKey key, final boolean force, final Runnable done) {
        new Thread(() -> {
            boolean changed = false;
            String st = "";
            try {
                long last = 0;
                try { last = Long.parseLong(new String(readFile(stamp(c)), "UTF-8").trim()); } catch (Throwable ignored) {}
                if (!force && System.currentTimeMillis() - last < CHECK_EVERY_MS) return;
                byte[] mf = fetch(base + MANIFEST, MAX_BYTES);
                byte[] sg = fetch(base + SIGNATURE, 8192);
                if (mf == null || sg == null) { st = "مفيش تحديث متاح دلوقتي"; return; }
                if (!verify(key, mf, decodeSig(sg))) { st = "التحديث مرفوض: التوقيع مش صحيح"; return; }
                JSONObject m = new JSONObject(new String(mf, "UTF-8"));
                int v = m.optInt("version", 0);
                JSONObject files = m.optJSONObject("files");
                if (v <= version || files == null) { st = "القواعد محدّثة"; mark(c); return; }
                java.util.Map<String, byte[]> got = new java.util.LinkedHashMap<>();
                for (Iterator<String> it = files.keys(); it.hasNext(); ) {
                    String name = it.next();
                    if (!name.matches("^[a-z0-9_.-]{1,40}\\.css$")) { st = "التحديث مرفوض: اسم ملف غير مسموح"; return; }
                    JSONObject f = files.optJSONObject(name);
                    if (f == null) continue;
                    byte[] b = fetch(base + name, MAX_BYTES);
                    if (b == null) { st = "التحديث ناقص"; return; }
                    if (f.has("bytes") && f.optInt("bytes", -1) != b.length) { st = "التحديث مرفوض: الحجم مختلف"; return; }
                    String want = f.optString("sha256", "");
                    if (want.isEmpty() || !want.equalsIgnoreCase(sha256hex(b))) { st = "التحديث مرفوض: البصمة مختلفة"; return; }
                    got.put(name, b);
                }
                byte[] pack = got.get(PACK);
                if (pack == null) { st = "التحديث مرفوض: مفيش ملف قواعد"; return; }
                File d = dir(c), tmp = new File(c.getFilesDir(), "rules.tmp"), old = new File(c.getFilesDir(), "rules.old");
                deleteRec(tmp); deleteRec(old); tmp.mkdirs();
                for (java.util.Map.Entry<String, byte[]> e : got.entrySet()) write(new File(tmp, e.getKey()), e.getValue());
                write(new File(tmp, "VERIFIED"), new byte[0]);
                if (d.exists() && !d.renameTo(old)) { deleteRec(tmp); st = "تعذر حفظ التحديث"; return; }
                if (!tmp.renameTo(d)) { if (old.exists()) old.renameTo(d); deleteRec(tmp); st = "تعذر حفظ التحديث"; return; }
                deleteRec(old);
                applyPack(new String(pack, "UTF-8"), true);
                changed = true;
                mark(c);
                st = "تم التحديث للإصدار " + version;
            } catch (Throwable t) {
                st = "تعذر التحديث";
            } finally {
                if (!st.isEmpty()) status = st;
            }
            if (changed && done != null) new android.os.Handler(android.os.Looper.getMainLooper()).post(done);
        }, "rules-sync").start();
    }

    private static void mark(Context c) { try { write(stamp(c), String.valueOf(System.currentTimeMillis()).getBytes("UTF-8")); } catch (Throwable ignored) {} }

    static byte[] fetch(String url, int max) {
        try {
            HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
            h.setConnectTimeout(8000); h.setReadTimeout(12000);
            h.setRequestProperty("User-Agent", "Comango/0.4 okhttp/4.12.0 (Android)");
            if (h.getResponseCode() != 200) return null;
            return readAll(h.getInputStream(), max);
        } catch (Throwable t) { return null; }
    }

    static byte[] readAll(InputStream in, int max) throws java.io.IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        byte[] buf = new byte[8192]; int n; int total = 0;
        while ((n = in.read(buf)) > 0) { total += n; if (total > max) throw new java.io.IOException("too big"); b.write(buf, 0, n); }
        return b.toByteArray();
    }

    static byte[] readFile(File f) throws java.io.IOException { try (InputStream in = new java.io.FileInputStream(f)) { return readAll(in, MAX_BYTES); } }

    static void write(File f, byte[] b) throws java.io.IOException {
        f.getParentFile().mkdirs();
        try (FileOutputStream o = new FileOutputStream(f)) { o.write(b); }
    }

    static void deleteRec(File f) {
        File[] c = f.listFiles();
        if (c != null) for (File x : c) deleteRec(x);
        f.delete();
    }
}
