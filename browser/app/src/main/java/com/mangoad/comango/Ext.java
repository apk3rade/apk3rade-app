package com.mangoad.comango;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.*;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.Signature;
import java.security.KeyFactory;
import java.security.spec.X509EncodedKeySpec;
import java.util.*;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Comango extensions (.cgx). A .cgx is a zip: manifest.json, scripts/*.js, styles/*.css, optional icon.png, optional SIGNATURE.
 * Content scripts only. There is no native bridge: scripts run in the page of matched sites and get a frozen `cgx` object.
 */
final class Ext {
    static final int MAX_BYTES = 2 * 1024 * 1024, MAX_FILES = 40;
    static final Pattern ID = Pattern.compile("^[a-z0-9]+(\\.[a-z0-9_-]+){1,5}$");
    static final int APP_API = 1;

    static final class Setting { String key, type, label, def; List<String> options = new ArrayList<>(); }

    static final class Info {
        String id, name, nameAr, version, description, author, runAt = "document_end";
        List<String> matches = new ArrayList<>(), exclude = new ArrayList<>(), js = new ArrayList<>(), css = new ArrayList<>();
        List<Setting> settings = new ArrayList<>();
        boolean signed, enabled = true, broad;
        int siteMode;                 // 0 = declared matches, 1 = all sites, 2 = only user-listed hosts
        Set<String> sites = new TreeSet<>();
        Map<String, String> values = new HashMap<>();
        String display() { return nameAr != null && !nameAr.isEmpty() ? nameAr : name; }
    }

    static class Bad extends Exception { Bad(String m) { super(m); } }

    final File dir;
    final SharedPreferences sp;
    PublicKey storeKey;
    final Map<String, Info> items = new LinkedHashMap<>();

    Ext(Context c, SharedPreferences sp) {
        this.sp = sp;
        dir = new File(c.getFilesDir(), "ext"); dir.mkdirs();
        PublicKey k = null;
        try (InputStream in = c.getAssets().open("store_pub.der")) {
            ByteArrayOutputStream b = new ByteArrayOutputStream(); byte[] buf = new byte[4096]; int n;
            while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
            k = KeyFactory.getInstance("EC").generatePublic(new X509EncodedKeySpec(b.toByteArray()));
        } catch (Throwable ignored) {}
        storeKey = k;
        reload();
    }

    boolean devMode() { return sp.getBoolean("ext_dev", false); }
    boolean inIncognito() { return sp.getBoolean("ext_incog", false); }

    void reload() {
        items.clear();
        File[] fs = dir.listFiles();
        if (fs == null) return;
        Arrays.sort(fs);
        for (File f : fs) {
            try {
                File m = new File(f, "manifest.json");
                if (!m.exists()) continue;
                Info i = parse(new String(read(new FileInputStream(m), 200000), "UTF-8"));
                i.signed = new File(f, "VERIFIED").exists();
                load(i);
                items.put(i.id, i);
            } catch (Throwable ignored) {}
        }
    }

    void load(Info i) {
        i.enabled = sp.getBoolean("x_en_" + i.id, true);
        i.siteMode = sp.getInt("x_mode_" + i.id, i.broad ? 2 : 0);
        i.sites = new TreeSet<>(sp.getStringSet("x_sites_" + i.id, new HashSet<>()));
        for (Setting s : i.settings) i.values.put(s.key, sp.getString("x_v_" + i.id + "_" + s.key, s.def));
    }

    void setEnabled(Info i, boolean on) { i.enabled = on; sp.edit().putBoolean("x_en_" + i.id, on).apply(); }
    void setMode(Info i, int m) { i.siteMode = m; sp.edit().putInt("x_mode_" + i.id, m).apply(); }
    void setSites(Info i, Set<String> s) { i.sites = new TreeSet<>(s); sp.edit().putStringSet("x_sites_" + i.id, new HashSet<>(s)).apply(); }
    void setValue(Info i, String k, String v) { i.values.put(k, v); sp.edit().putString("x_v_" + i.id + "_" + k, v).apply(); }

    void uninstall(Info i) {
        deleteRec(new File(dir, i.id));
        SharedPreferences.Editor e = sp.edit();
        for (String k : new ArrayList<>(sp.getAll().keySet())) if (k.startsWith("x_") && k.contains(i.id)) e.remove(k);
        e.apply();
        items.remove(i.id);
    }

    static void deleteRec(File f) { File[] c = f.listFiles(); if (c != null) for (File x : c) deleteRec(x); f.delete(); }

    static byte[] read(InputStream in, int max) throws IOException, Bad {
        ByteArrayOutputStream b = new ByteArrayOutputStream(); byte[] buf = new byte[8192]; int n;
        while ((n = in.read(buf)) > 0) { b.write(buf, 0, n); if (b.size() > max) throw new Bad("الملف كبير أكثر من اللازم"); }
        return b.toByteArray();
    }

    static String str(JSONObject o, String k) { return o.optString(k, "").trim(); }
    static List<String> arr(JSONObject o, String k, int max) throws Bad {
        List<String> r = new ArrayList<>(); JSONArray a = o.optJSONArray(k);
        if (a == null) return r;
        if (a.length() > max) throw new Bad("عدد كبير في " + k);
        for (int i = 0; i < a.length(); i++) r.add(a.optString(i));
        return r;
    }

    static boolean safePath(String p) { return p.matches("^(scripts|styles)/[A-Za-z0-9_.-]+\\.(js|css)$"); }

    static Info parse(String json) throws Bad {
        JSONObject o;
        try { o = new JSONObject(json); } catch (Exception e) { throw new Bad("manifest.json غير صالح"); }
        Info i = new Info();
        i.id = str(o, "id"); i.name = str(o, "name"); i.nameAr = str(o, "name_ar"); i.version = str(o, "version");
        i.description = str(o, "description"); i.author = str(o, "author");
        if (!ID.matcher(i.id).matches()) throw new Bad("المعرّف غير صالح (مثال: com.dev.name)");
        if (i.name.isEmpty() || i.name.length() > 60) throw new Bad("اسم الإضافة مطلوب");
        if (!i.version.matches("^\\d+\\.\\d+\\.\\d+$")) throw new Bad("رقم الإصدار لازم يكون مثل 1.0.0");
        if (o.optInt("min_app", 1) > APP_API) throw new Bad("الإضافة تحتاج نسخة أحدث من كومانجو");
        String ra = str(o, "run_at"); if (!ra.isEmpty()) { if (!ra.equals("document_start") && !ra.equals("document_end")) throw new Bad("run_at غير صالح"); i.runAt = ra; }
        i.matches = arr(o, "matches", 20); i.exclude = arr(o, "exclude", 20); i.js = arr(o, "js", 10); i.css = arr(o, "css", 10);
        if (i.matches.isEmpty()) throw new Bad("matches مطلوبة");
        for (String m : i.matches) { if (!validPattern(m)) throw new Bad("نمط غير صالح: " + m); if (broadPattern(m)) i.broad = true; }
        for (String m : i.exclude) if (!validPattern(m)) throw new Bad("نمط استثناء غير صالح: " + m);
        if (i.js.isEmpty() && i.css.isEmpty()) throw new Bad("لازم ملف js أو css");
        for (String p : i.js) if (!safePath(p) || !p.endsWith(".js")) throw new Bad("مسار غير مسموح: " + p);
        for (String p : i.css) if (!safePath(p) || !p.endsWith(".css")) throw new Bad("مسار غير مسموح: " + p);
        JSONArray st = o.optJSONArray("settings");
        if (st != null) {
            if (st.length() > 20) throw new Bad("إعدادات كثيرة");
            for (int k = 0; k < st.length(); k++) {
                JSONObject so = st.optJSONObject(k); if (so == null) continue;
                Setting s = new Setting(); s.key = str(so, "key"); s.type = str(so, "type"); s.label = str(so, "label"); s.def = so.optString("default", "");
                if (!s.key.matches("^[a-zA-Z][a-zA-Z0-9_]{0,30}$") || !(s.type.equals("toggle") || s.type.equals("select") || s.type.equals("text"))) throw new Bad("إعداد غير صالح");
                if (s.type.equals("toggle")) s.def = so.optBoolean("default", false) ? "true" : "false";
                JSONArray op = so.optJSONArray("options"); if (op != null) for (int q = 0; q < op.length() && q < 20; q++) s.options.add(op.optString(q));
                i.settings.add(s);
            }
        }
        return i;
    }

    // ---- match patterns:  scheme://host/path  with scheme = http | https | *, host = * | *.example.com | example.com, or <all_urls> ----
    static boolean validPattern(String p) {
        if (p.equals("<all_urls>")) return true;
        return p.matches("^(\\*|https?)://(\\*|\\*\\.[a-z0-9.-]+|[a-z0-9.-]+)(/.*)$");
    }
    static boolean broadPattern(String p) {
        if (p.equals("<all_urls>")) return true;
        return p.matches("^(\\*|https?)://\\*/.*$");
    }

    static String regex(String p) {
        if (p.equals("<all_urls>")) p = "*://*/*";
        int s = p.indexOf("://"); String scheme = p.substring(0, s); String rest = p.substring(s + 3);
        int sl = rest.indexOf('/'); String host = rest.substring(0, sl), path = rest.substring(sl);
        String hs = host.equals("*") ? "[^/:]+" : host.startsWith("*.") ? "(?:[^/:]+\\.)?" + Pattern.quote(host.substring(2)) : Pattern.quote(host);
        StringBuilder ps = new StringBuilder();
        for (char ch : path.toCharArray()) ps.append(ch == '*' ? ".*" : Pattern.quote(String.valueOf(ch)));
        return "^" + (scheme.equals("*") ? "https?" : scheme) + "://" + hs + "(?::\\d+)?" + ps + "$";
    }

    /** JS-safe regex source (java.util.regex quoting converted to plain escapes). */
    static String jsRegex(String p) {
        if (p.equals("<all_urls>")) p = "*://*/*";
        int s = p.indexOf("://"); String scheme = p.substring(0, s); String rest = p.substring(s + 3);
        int sl = rest.indexOf('/'); String host = rest.substring(0, sl), path = rest.substring(sl);
        String hs = host.equals("*") ? "[^/:]+" : host.startsWith("*.") ? "(?:[^/:]+\\.)?" + esc(host.substring(2)) : esc(host);
        StringBuilder ps = new StringBuilder();
        for (char ch : path.toCharArray()) ps.append(ch == '*' ? ".*" : esc(String.valueOf(ch)));
        return "^" + (scheme.equals("*") ? "https?" : scheme) + ":\\/\\/" + hs + "(?::\\d+)?" + ps + "$";
    }
    static String esc(String s) { return s.replaceAll("([\\\\^$.|?*+()\\[\\]{}/-])", "\\\\$1"); }

    static boolean urlMatches(String p, String url) { return Pattern.compile(regex(p), Pattern.CASE_INSENSITIVE).matcher(url).matches(); }

    /** true when the extension may run on this page: it matches and the user's site access allows it. */
    boolean active(Info i, String url) {
        if (!i.enabled || url == null || !(url.startsWith("http://") || url.startsWith("https://"))) return false;
        boolean m = false;
        for (String p : i.matches) if (urlMatches(p, url)) { m = true; break; }
        if (!m) return false;
        for (String p : i.exclude) if (urlMatches(p, url)) return false;
        if (i.siteMode == 1) return true;
        if (i.siteMode == 2) { String h = MainActivity.hostOf(url); return i.sites.contains(h); }
        return !i.broad;
    }

    /** The extension's own icon.png, if the package shipped one. */
    android.graphics.Bitmap icon(Info i) {
        try {
            File f = new File(new File(dir, i.id), "icon.png");
            if (!f.exists()) return null;
            android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            android.graphics.BitmapFactory.decodeFile(f.getAbsolutePath(), o);
            int sc = 1;
            while (o.outWidth / sc > 192) sc *= 2;
            android.graphics.BitmapFactory.Options o2 = new android.graphics.BitmapFactory.Options();
            o2.inSampleSize = sc;
            return android.graphics.BitmapFactory.decodeFile(f.getAbsolutePath(), o2);
        } catch (Throwable t) { return null; }
    }

    // ---- install ----
    /** Reads a .cgx stream, validates everything, writes it to private storage. Returns the installed Info. */
    Info install(InputStream in) throws Bad { return install(in, null); }

    /** Detached signature: DER ECDSA P-256 / SHA-256 over the exact bytes of the .cgx file. */
    boolean verifyDetached(byte[] cgx, byte[] sig) {
        try {
            if (sig == null || sig.length == 0 || storeKey == null) return false;
            Signature s = Signature.getInstance("SHA256withECDSA"); s.initVerify(storeKey); s.update(cgx);
            return s.verify(sig);
        } catch (Throwable t) { return false; }
    }

    Info install(InputStream in0, byte[] detachedSig) throws Bad {
        final byte[] raw;
        try { raw = read(in0, MAX_BYTES); } catch (IOException e) { throw new Bad("تعذر قراءة الملف"); }
        Map<String, byte[]> files = new TreeMap<>();
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(raw))) {
            ZipEntry e; int total = 0;
            while ((e = z.getNextEntry()) != null) {
                if (e.isDirectory()) continue;
                String n = e.getName();
                if (files.size() >= MAX_FILES) throw new Bad("ملفات كثيرة");
                if (!(n.equals("manifest.json") || n.equals("SIGNATURE") || n.equals("icon.png") || safePath(n))) throw new Bad("ملف غير مسموح: " + n);
                byte[] b = read(z, MAX_BYTES - total); total += b.length; files.put(n, b);
            }
        } catch (Bad b) { throw b; } catch (Exception e) { throw new Bad("الملف مش حزمة صالحة"); }
        byte[] mf = files.get("manifest.json");
        if (mf == null) throw new Bad("manifest.json ناقص");
        Info i;
        try { i = parse(new String(mf, "UTF-8")); } catch (UnsupportedEncodingException e) { throw new Bad("manifest"); }
        for (String p : i.js) if (!files.containsKey(p)) throw new Bad("ملف ناقص: " + p);
        for (String p : i.css) if (!files.containsKey(p)) throw new Bad("ملف ناقص: " + p);
        boolean ok = verifyDetached(raw, detachedSig) || verify(files);
        if (!ok && !devMode()) throw new Bad("الإضافة غير موقعة. فعّل وضع المطور من شاشة الإضافات لو انت واثق فيها");
        File d = new File(dir, i.id); deleteRec(d); d.mkdirs();
        try {
            for (Map.Entry<String, byte[]> en : files.entrySet()) {
                File f = new File(d, en.getKey()); f.getParentFile().mkdirs();
                try (FileOutputStream o = new FileOutputStream(f)) { o.write(en.getValue()); }
            }
            if (ok) new File(d, "VERIFIED").createNewFile();
        } catch (IOException e) { throw new Bad("تعذر حفظ الإضافة"); }
        i.signed = ok; load(i); items.put(i.id, i);
        return i;
    }

    /** SIGNATURE = base64 of SHA256withECDSA over: for each file except SIGNATURE in sorted order, name + 0 + bytes + 0. */
    boolean verify(Map<String, byte[]> files) {
        try {
            byte[] sig = files.get("SIGNATURE");
            if (sig == null || storeKey == null) return false;
            Signature s = Signature.getInstance("SHA256withECDSA"); s.initVerify(storeKey);
            s.update(signedBytes(files));
            return s.verify(android.util.Base64.decode(new String(sig, "UTF-8").trim(), android.util.Base64.DEFAULT));
        } catch (Throwable t) { return false; }
    }

    static byte[] signedBytes(Map<String, byte[]> files) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        for (Map.Entry<String, byte[]> e : new TreeMap<>(files).entrySet()) {
            if (e.getKey().equals("SIGNATURE")) continue;
            b.write(e.getKey().getBytes("UTF-8")); b.write(0); b.write(e.getValue()); b.write(0);
        }
        return b.toByteArray();
    }

    // ---- injection ----
    static String q(String s) { return JSONObject.quote(s); }

    String file(Info i, String rel) {
        try { return new String(read(new FileInputStream(new File(new File(dir, i.id), rel)), MAX_BYTES), "UTF-8"); } catch (Throwable t) { return ""; }
    }

    /** One self-contained script per enabled extension. Each guards itself by URL, top frame only, and runs once. */
    List<String> scripts(boolean incognito) {
        List<String> out = new ArrayList<>();
        if (incognito && !inIncognito()) return out;
        for (Info i : items.values()) { if (i.enabled) out.add(script(i)); }
        return out;
    }

    String script(Info i) {
        StringBuilder m = new StringBuilder("["), x = new StringBuilder("[");
        for (String p : i.matches) { if (m.length() > 1) m.append(','); m.append("new RegExp(").append(q(jsRegex(p))).append(",'i')"); }
        for (String p : i.exclude) { if (x.length() > 1) x.append(','); x.append("new RegExp(").append(q(jsRegex(p))).append(",'i')"); }
        m.append(']'); x.append(']');
        StringBuilder sets = new StringBuilder("{");
        for (Setting s : i.settings) {
            String v = i.values.get(s.key);
            if (sets.length() > 1) sets.append(',');
            sets.append(q(s.key)).append(':').append(s.type.equals("toggle") ? ("true".equals(v) ? "true" : "false") : q(v == null ? "" : v));
        }
        sets.append('}');
        StringBuilder sites = new StringBuilder("[");
        for (String h : i.sites) { if (sites.length() > 1) sites.append(','); sites.append(q(h)); }
        sites.append(']');
        StringBuilder css = new StringBuilder();
        for (String c : i.css) css.append(file(i, c)).append('\n');
        String body = "var cgx=Object.freeze({id:" + q(i.id) + ",version:" + q(i.version) + ",host:location.hostname,settings:Object.freeze(" + sets + ")});"
            + (css.length() > 0 ? "var st=document.createElement('style');st.setAttribute('data-cgx'," + q(i.id) + ");st.textContent=" + q(css.toString()) + ";(document.head||document.documentElement).appendChild(st);" : "");
        StringBuilder js = new StringBuilder();
        for (String f : i.js) js.append(file(i, f)).append("\n;\n");
        // the extension JS is placed inline in its own function so that a syntax error only breaks this script
        String access = i.siteMode == 1 ? "true" : i.siteMode == 2 ? "(" + sites + ".indexOf(location.hostname.replace(/^www\\./,''))>=0)" : (i.broad ? "false" : "true");
        return "(function(){try{if(window.top!==window)return;var u=location.href;if(!/^https?:/.test(u))return;"
            + "var M=" + m + ",X=" + x + ",ok=false;for(var a=0;a<M.length;a++)if(M[a].test(u)){ok=true;break}if(!ok)return;"
            + "for(var b=0;b<X.length;b++)if(X[b].test(u))return;if(!" + access + ")return;"
            + "var D=window.__cgxd||(window.__cgxd={});var K=" + q(i.id) + ";if(D[K])return;D[K]=1;"
            + "function run(){try{" + body + "(function(cgx){" + js + "\n})(cgx);}catch(e){}}"
            + (i.runAt.equals("document_start") ? "run();" : "if(document.readyState==='loading')document.addEventListener('DOMContentLoaded',run);else run();")
            + "}catch(e){}})();";
    }
}
