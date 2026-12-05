package com.mangoad.comango;

import android.content.Context;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.PublicKey;
import java.util.LinkedHashMap;
import java.util.Map;
import org.json.JSONObject;

/**
 * The block lists (EasyList, EasyPrivacy, hosts) as a pack that updates from the store.
 *
 * The app always carries a bundled copy in assets. A newer copy can be downloaded from the store
 * host: manifest.css (version, date, file list with hashes and sizes) plus manifest-sig.css, an
 * ECDSA P-256 / SHA-256 signature over the exact manifest bytes, checked against the same store key
 * that signs .cgx packages and the YouTube rules. Every list is hash-checked against the signed
 * manifest, the whole pack is written to a temp folder and moved into place, and all three files
 * have to arrive: a partial, tampered or truncated download leaves the previous lists running.
 *
 * The host's JS challenge only lets .css, .svg, .woff2 and robots through, so the manifest and the
 * lists ride on .css paths. Nothing about the content changes, only the path.
 *
 * Pack shape (manifest.css): { "version": 3, "updated": "2026-12-05",
 *   "files": { "easylist.css": {"sha256": "...", "bytes": 2116472 }, ... } }
 */
final class Lists {
    static final String BASE = "https://apk3rade.mangoad.online/lists/";
    static final String MANIFEST = "manifest.css", SIGNATURE = "manifest-sig.css";
    /** Overridable so the update path can be tested against a local server. */
    static volatile String base = BASE;
    static final long CHECK_EVERY_MS = 24L * 3600 * 1000;
    static final int MAX_FILE = 8 * 1024 * 1024, MAX_TOTAL = 24 * 1024 * 1024, MIN_FILE = 1024;

    /** remote name on the store -> name the app reads. */
    static final String[][] MAP = {
        {"easylist.css", "easylist.txt"},
        {"easyprivacy.css", "easyprivacy.txt"},
        {"hosts.css", "hosts.txt"}
    };

    static volatile int version;
    static volatile String updated = "";
    static volatile boolean remote;
    static volatile String status = "";
    static volatile long total;

    private Lists() {}

    static File dir(Context c) { return new File(c.getFilesDir(), "lists"); }
    private static File stamp(Context c) { return new File(c.getFilesDir(), "lists.stamp"); }
    private static File meta(Context c) { return new File(dir(c), "meta.css"); }

    /** Reads back what the active pack is, so the settings row can say it without touching the network. */
    static void init(Context c) {
        try {
            File m = meta(c);
            if (m.isFile() && new File(dir(c), "VERIFIED").exists()) {
                JSONObject o = new JSONObject(new String(Rules.readAll(new FileInputStream(m), 64 * 1024), "UTF-8"));
                version = o.optInt("version", 0);
                updated = o.optString("updated", "");
                remote = version > 0;
            }
        } catch (Throwable ignored) {}
        total = activeBytes(c);
    }

    /** The verified downloaded copy of a list, or null when the bundled asset is what should be used. */
    static File file(Context c, String name) {
        if (name == null || !new File(dir(c), "VERIFIED").exists()) return null;
        File f = new File(dir(c), name);
        return f.isFile() && f.length() > 0 ? f : null;
    }

    static InputStream open(Context c, String name) throws IOException {
        File f = file(c, name);
        return f != null ? new FileInputStream(f) : c.getAssets().open(name);
    }

    static long activeBytes(Context c) {
        long n = 0;
        for (String[] m : MAP) {
            File f = file(c, m[1]);
            if (f != null) { n += f.length(); continue; }
            try (InputStream in = c.getAssets().open(m[1])) {
                byte[] buf = new byte[8192]; int r;
                while ((r = in.read(buf)) > 0) n += r;
            } catch (Throwable ignored) {}
        }
        return n;
    }

    static String sizeText(long bytes) {
        if (bytes <= 0) return "";
        return (bytes / (1024 * 1024)) + "." + ((bytes / (1024 * 102)) % 10) + " ميجا";
    }

    static String summary() {
        String size = total <= 0 ? "" : " • " + sizeText(total);
        if (!remote) return "القوائم المدمجة" + size;
        return "الإصدار " + version + (updated.isEmpty() ? "" : " • " + Rules.arDate(updated)) + size + " • من المتجر";
    }

    /** Drops the downloaded pack and goes back to the copy that ships inside the app. */
    static void reset(Context c) {
        Rules.deleteRec(dir(c));
        try { stamp(c).delete(); } catch (Throwable ignored) {}
        version = 0; updated = ""; remote = false;
        status = "رجعنا للقوائم المدمجة";
        total = activeBytes(c);
    }

    /**
     * Checks the store for a newer pack. Runs on its own thread; done is posted on the main thread
     * and only runs when the active lists actually changed.
     */
    /** The check that is running now, so a caller can wait for it to finish instead of guessing. */
    static volatile Thread lastCheck;

    /** Waits for the check started last to finish. Bounded: a stuck network call never hangs the caller. */
    static void joinCheck(long ms) {
        Thread t = lastCheck;
        if (t == null) return;
        try { t.join(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    static void check(final Context c, final PublicKey key, final boolean force, final Runnable done) {
        Thread th = new Thread(() -> {
            boolean changed = false;
            String st = "";
            try {
                long last = 0;
                try { last = Long.parseLong(new String(Rules.readAll(new FileInputStream(stamp(c)), 64), "UTF-8").trim()); } catch (Throwable ignored) {}
                if (!force && System.currentTimeMillis() - last < CHECK_EVERY_MS) return;
                byte[] mf = Rules.fetch(base + MANIFEST, 64 * 1024);
                byte[] sg = Rules.fetch(base + SIGNATURE, 8192);
                if (mf == null || sg == null) { st = "مفيش تحديث متاح دلوقتي"; return; }
                if (!Rules.verify(key, mf, Rules.decodeSig(sg))) { st = "التحديث مرفوض: التوقيع مش صحيح"; return; }
                JSONObject m = new JSONObject(new String(mf, "UTF-8"));
                int v = m.optInt("version", 0);
                JSONObject files = m.optJSONObject("files");
                if (files == null) { st = "التحديث مرفوض: مفيش ملفات"; return; }
                if (v <= version) { st = "القوائم محدّثة"; mark(c); return; }
                Map<String, byte[]> got = new LinkedHashMap<>();
                long size = 0;
                for (String[] mp : MAP) {
                    JSONObject f = files.optJSONObject(mp[0]);
                    if (f == null) { st = "التحديث مرفوض: ملف ناقص"; return; }
                    byte[] b = Rules.fetch(base + mp[0], MAX_FILE);
                    if (b == null) { st = "التحديث ناقص"; return; }
                    if (b.length < MIN_FILE) { st = "التحديث مرفوض: ملف فاضي"; return; }
                    size += b.length;
                    if (size > MAX_TOTAL) { st = "التحديث مرفوض: أكبر من المسموح"; return; }
                    if (f.has("bytes") && f.optInt("bytes", -1) != b.length) { st = "التحديث مرفوض: الحجم مختلف"; return; }
                    String want = f.optString("sha256", "");
                    if (want.isEmpty() || !want.equalsIgnoreCase(Rules.sha256hex(b))) { st = "التحديث مرفوض: البصمة مختلفة"; return; }
                    got.put(mp[1], b);
                }
                File d = dir(c), tmp = new File(c.getFilesDir(), "lists.tmp"), old = new File(c.getFilesDir(), "lists.old");
                Rules.deleteRec(tmp); Rules.deleteRec(old); tmp.mkdirs();
                for (Map.Entry<String, byte[]> e : got.entrySet()) Rules.write(new File(tmp, e.getKey()), e.getValue());
                Rules.write(new File(tmp, "meta.css"), mf);
                Rules.write(new File(tmp, "VERIFIED"), new byte[0]);
                if (d.exists() && !d.renameTo(old)) { Rules.deleteRec(tmp); st = "تعذر حفظ التحديث"; return; }
                if (!tmp.renameTo(d)) { if (old.exists()) old.renameTo(d); Rules.deleteRec(tmp); st = "تعذر حفظ التحديث"; return; }
                Rules.deleteRec(old);
                version = v; updated = m.optString("updated", ""); remote = true; total = size;
                changed = true; mark(c);
                st = "تم تحديث القوائم للإصدار " + version;
            } catch (Throwable t) {
                st = "تعذر التحديث";
            } finally {
                if (!st.isEmpty()) status = st;
            }
            if (changed && done != null) new android.os.Handler(android.os.Looper.getMainLooper()).post(done);
        }, "lists-sync");
        lastCheck = th;
        th.start();
    }

    private static void mark(Context c) {
        try { Rules.write(stamp(c), String.valueOf(System.currentTimeMillis()).getBytes("UTF-8")); } catch (Throwable ignored) {}
    }
}
