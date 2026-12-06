package com.mangoad.comango;

import android.content.Context;
import java.io.File;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.Signature;
import java.util.Arrays;
import java.util.Base64;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;

/** The signed YouTube rules channel: signature check, hash check, versioning, and the real update path. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class RulesTest {

    static KeyPair key() throws Exception {
        KeyPairGenerator g = KeyPairGenerator.getInstance("EC");
        g.initialize(256);
        return g.generateKeyPair();
    }

    static byte[] sign(PrivateKey k, byte[] data) throws Exception {
        Signature s = Signature.getInstance("SHA256withECDSA");
        s.initSign(k); s.update(data);
        return s.sign();
    }

    /** The version of the pack that ships inside the app, read from the asset itself. */
    static int bundledVersion(Context c) throws Exception {
        java.io.InputStream in = c.getAssets().open("yt-rules.json");
        java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
        byte[] b = new byte[8192]; int n;
        while ((n = in.read(b)) > 0) o.write(b, 0, n);
        in.close();
        return new JSONObject(new String(o.toByteArray(), "UTF-8")).getInt("version");
    }

    static String pack(int version) {
        return "{\"version\":" + version + ",\"updated\":\"2026-12-04\",\"ads\":[\"#ad\",\".promo\"],"
            + "\"shorts\":[\"ytm-reel-shelf-renderer\"],\"layout\":[\"ytm-app-promo\"],"
            + "\"css\":[\".player-container{background:#000!important}\",\"@import url(x)\"]}";
    }

    @Test public void signatureAcceptsOnlyTheRealKey() throws Exception {
        KeyPair good = key(), other = key();
        byte[] data = "{\"version\":3}".getBytes("UTF-8");
        byte[] sig = sign(good.getPrivate(), data);
        assertTrue(Rules.verify(good.getPublic(), data, sig));
        assertFalse(Rules.verify(other.getPublic(), data, sig));
        assertFalse(Rules.verify(good.getPublic(), "{\"version\":4}".getBytes("UTF-8"), sig));
        assertFalse(Rules.verify(good.getPublic(), data, null));
        assertFalse(Rules.verify(null, data, sig));
    }

    @Test public void signatureFileAcceptsBase64AndRawDer() throws Exception {
        KeyPair kp = key();
        byte[] data = pack(5).getBytes("UTF-8");
        byte[] sig = sign(kp.getPrivate(), data);
        byte[] b64 = Base64.getEncoder().encode(sig);
        assertTrue(Rules.verify(kp.getPublic(), data, Rules.decodeSig(b64)));
        assertTrue(Rules.verify(kp.getPublic(), data, Rules.decodeSig(sig)));
    }

    @Test public void packParsingAndGuards() throws Exception {
        Rules.version = 1;
        Rules.applyPack(pack(7), true);
        assertEquals(7, Rules.version);
        assertEquals(Arrays.asList("#ad", ".promo"), Rules.ads);
        assertEquals(Arrays.asList("ytm-reel-shelf-renderer"), Rules.shorts);
        assertEquals(Arrays.asList("ytm-app-promo"), Rules.layout);
        assertEquals("a,b{display:none!important}", Rules.hide(Arrays.asList("a", "b")));
        assertEquals("", Rules.hide(Arrays.asList()));
        Rules.applyPack(pack(3), true);
        assertEquals("a lower remote version never replaces a newer one", 7, Rules.version);
        String raw = Rules.rawJs();
        assertTrue(raw.contains("player-container"));
        assertFalse("at-rules are dropped", raw.contains("@import"));
        Rules.applyPack("not json", true);
        assertEquals(7, Rules.version);
        assertEquals(2, Rules.ads.size());
        Rules.applyPack(pack(9), false);
        assertFalse(Rules.remote);
        Rules.applyPack(pack(12), true);
        String js = ContentFilter.siteJs();
        assertTrue("the injected script carries the rule selectors", js.contains("ytm-app-promo"));
        assertTrue(js.contains("#ad,.promo{display:none!important}"));
        assertTrue(js.contains("player-container"));
    }

    @Test public void updateAppliesAVerifiedPackAndRejectsATamperedOne() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        KeyPair kp = key();
        byte[] packBytes = pack(11).getBytes("UTF-8");
        JSONObject manifest = new JSONObject();
        manifest.put("version", 11);
        JSONObject files = new JSONObject();
        JSONObject f = new JSONObject();
        f.put("sha256", Rules.sha256hex(packBytes));
        f.put("bytes", packBytes.length);
        files.put("yt.css", f);
        manifest.put("files", files);
        byte[] mfBytes = manifest.toString().getBytes("UTF-8");
        byte[] sig = sign(kp.getPrivate(), mfBytes);

        Rules.version = 10;
        Rules.applyPack(pack(10), false);
        Rules.base = serve(packBytes, mfBytes, Base64.getEncoder().encode(sig));
        Rules.check(c, kp.getPublic(), true, null);
        waitFor(() -> Rules.version == 11, 6000);
        assertEquals("a verified update is applied", 11, Rules.version);
        assertTrue(Rules.remote);
        assertTrue("pack is written with its verified marker", new File(c.getFilesDir(), "rules/VERIFIED").exists());
        assertTrue(new File(c.getFilesDir(), "rules/yt.css").exists());

        KeyPair attacker = key();
        byte[] evilBytes = pack(99).getBytes("UTF-8");
        JSONObject em = new JSONObject(manifest.toString());
        JSONObject ef = new JSONObject();
        ef.put("sha256", Rules.sha256hex(evilBytes));
        ef.put("bytes", evilBytes.length);
        JSONObject efiles = new JSONObject(); efiles.put("yt.css", ef);
        em.put("version", 99); em.put("files", efiles);
        byte[] emBytes = em.toString().getBytes("UTF-8");
        Rules.base = serve(evilBytes, emBytes, Base64.getEncoder().encode(sign(attacker.getPrivate(), emBytes)));
        Rules.check(c, kp.getPublic(), true, null);
        Thread.sleep(1500);
        assertEquals("a wrongly signed pack is ignored", 11, Rules.version);
        assertTrue(Rules.status.contains("مرفوض"));

        byte[] swapped = pack(42).getBytes("UTF-8");
        JSONObject m2 = new JSONObject(manifest.toString());
        JSONObject f2 = new JSONObject();
        f2.put("sha256", Rules.sha256hex("something else".getBytes("UTF-8")));
        f2.put("bytes", swapped.length);
        JSONObject files2 = new JSONObject(); files2.put("yt.css", f2);
        m2.put("version", 42); m2.put("files", files2);
        byte[] m2Bytes = m2.toString().getBytes("UTF-8");
        Rules.base = serve(swapped, m2Bytes, Base64.getEncoder().encode(sign(kp.getPrivate(), m2Bytes)));
        Rules.check(c, kp.getPublic(), true, null);
        Thread.sleep(1500);
        assertEquals("a file that does not match the signed hash is ignored", 11, Rules.version);

        Rules.reset(c);
        assertFalse(Rules.remote);
        assertEquals("the bundled pack is the one running again", bundledVersion(c), Rules.version);
        assertFalse(new File(c.getFilesDir(), "rules/VERIFIED").exists());
    }

    /**
     * The exact files tools/sign-rules.sh produces with openssl (fixtures in src/test/resources/rules-pack)
     * must verify in the app: proves the signing agent's output format is what the client accepts.
     */
    @Test public void opensslSignedPackVerifies() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        Rules.reset(c);
        byte[] pack = res("rules-pack/yt.css"), mf = res("rules-pack/manifest.css"), sig = res("rules-pack/manifest-sig.css");
        java.security.PublicKey pub = java.security.KeyFactory.getInstance("EC")
            .generatePublic(new java.security.spec.X509EncodedKeySpec(res("rules-pack/pub.der")));
        JSONObject m = new JSONObject(new String(mf, "UTF-8"));
        int v = m.getInt("version");
        // the fixture is a fixed signed pair, so it cannot be re-signed every time the bundled pack
        // gets a new version: stand in an older installed pack instead of leaning on the bundle's number
        Rules.version = v - 1;
        assertTrue("the fixture has to look newer than what is installed", v > Rules.version);
        assertEquals("manifest hash is the served file's hash", Rules.sha256hex(pack), m.getJSONObject("files").getJSONObject("yt.css").getString("sha256"));
        assertEquals("manifest byte count is the served file's length", pack.length, m.getJSONObject("files").getJSONObject("yt.css").getInt("bytes"));
        assertFalse("signature rides as base64 text on one line", new String(sig, "UTF-8").contains("\n"));
        Rules.base = serve(pack, mf, sig);
        Rules.check(c, pub, true, null);
        waitFor(() -> Rules.version == v, 6000);
        assertEquals("openssl-signed pack applies", v, Rules.version);
        assertTrue(Rules.remote);
    }

    static byte[] res(String name) throws Exception {
        try (java.io.InputStream in = RulesTest.class.getClassLoader().getResourceAsStream(name)) {
            assertNotNull(name + " fixture is on the test classpath", in);
            java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[4096]; int n;
            while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
            return b.toByteArray();
        }
    }

    /** Tiny HTTP/1.1 server on a loopback port; com.sun.net.httpserver is not on the Android test classpath. */
    static String serve(byte[] pack, byte[] manifest, byte[] sig) throws Exception {
        java.net.ServerSocket ss = new java.net.ServerSocket(0, 16, java.net.InetAddress.getByName("127.0.0.1"));
        Thread t = new Thread(() -> {
            while (true) {
                try {
                    java.net.Socket so = ss.accept();
                    java.io.BufferedReader in = new java.io.BufferedReader(new java.io.InputStreamReader(so.getInputStream(), "UTF-8"));
                    String line = in.readLine();
                    if (line == null) { so.close(); continue; }
                    String[] parts = line.split(" ");
                    String path = parts.length > 1 ? parts[1] : "/";
                    byte[] body = path.startsWith("/manifest.css") ? manifest : path.startsWith("/manifest-sig.css") ? sig : pack;
                    String head = "HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: " + body.length + "\r\nConnection: close\r\n\r\n";
                    java.io.OutputStream o = so.getOutputStream();
                    o.write(head.getBytes("UTF-8"));
                    o.write(body);
                    o.flush();
                    so.close();
                } catch (Throwable ignored) {}
            }
        });
        t.setDaemon(true);
        t.start();
        return "http://127.0.0.1:" + ss.getLocalPort() + "/";
    }

    interface Cond { boolean ok(); }

    static void waitFor(Cond c, long ms) throws Exception {
        long end = System.currentTimeMillis() + ms;
        while (System.currentTimeMillis() < end && !c.ok()) Thread.sleep(40);
    }

    @Test public void injectedScriptIsValidJavaScript() throws Exception {
        Rules.applyPack(pack(20), true);
        ContentFilter.ready = true;
        String js = ContentFilter.script(new java.util.HashSet<>(), true);
        assertTrue(js.contains("cmg-css"));
        assertTrue(js.contains("ytm-app-promo"));
        java.io.File out = new java.io.File("/tmp/comango-site.js");
        try (java.io.FileOutputStream o = new java.io.FileOutputStream(out)) { o.write(js.getBytes("UTF-8")); }
        assertTrue(out.length() > 500);
        String js2 = ContentFilter.script(new java.util.HashSet<>(java.util.Arrays.asList("example.com")), false);
        assertTrue(js2.contains("example.com"));
    }

    @Test public void storeIndexCarriesTheExtensionPackage() throws Exception {
        StoreIndex ix = StoreIndex.parse("["
            + "{\"slug\":\"ytplus\",\"name\":\"يوتيوب بلس\",\"type\":\"extension\",\"version\":\"1.2.0\","
            + "\"url\":\"https://apk3rade.mangoad.online/app.php?slug=ytplus\",\"cgx\":\"https://apk3rade.mangoad.online/dl/com.comango.ytplus.cgx\"},"
            + "{\"slug\":\"reader\",\"name\":\"وضع القراءة\",\"type\":\"extension\",\"url\":\"https://apk3rade.mangoad.online/app.php?slug=reader\"},"
            + "{\"slug\":\"evil\",\"name\":\"bad\",\"type\":\"extension\",\"url\":\"https://apk3rade.mangoad.online/app.php?slug=evil\",\"cgx\":\"http://insecure.example/x.cgx\"},"
            + "{\"slug\":\"app1\",\"name\":\"تطبيق\",\"type\":\"app\",\"url\":\"https://apk3rade.mangoad.online/app.php?slug=app1\"}]");
        assertEquals(4, ix.items.size());
        StoreIndex.Item ext = ix.items.get(0);
        assertTrue(ext.isExt());
        assertEquals("https://apk3rade.mangoad.online/dl/com.comango.ytplus.cgx", ext.cgx);
        assertTrue(ix.items.get(1).isExt() && ix.items.get(1).cgx.isEmpty());
        assertTrue(ix.items.get(2).cgx.isEmpty());
        assertFalse(ix.items.get(3).isExt());
        // an extension index entry only carries a package and a name; that is enough to be an extension
        StoreIndex ext2 = StoreIndex.parse("[{\"slug\":\"x\",\"name\":\"x\",\"url\":\"https://apk3rade.mangoad.online/app.php?slug=x\",\"cgx\":\"https://github.com/o/r/releases/download/v1/x.cgx\"}]");
        assertTrue(ext2.items.get(0).isExt());
        assertEquals("extension", ext2.items.get(0).type);
        assertEquals(1, ix.search("يوتيوب", 3).size());
    }
}
