package com.mangoad.comango;

import android.content.Context;
import java.io.File;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;

/**
 * The signed block-list channel: the openssl-signed fixture must apply, and a wrongly signed,
 * tampered, partial or oversized pack must leave the lists that are already running in place.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ListsTest {

    static KeyPair key() throws Exception {
        KeyPairGenerator g = KeyPairGenerator.getInstance("EC");
        g.initialize(256);
        return g.generateKeyPair();
    }

    static byte[] sign(java.security.PrivateKey k, byte[] data) throws Exception {
        Signature s = Signature.getInstance("SHA256withECDSA");
        s.initSign(k); s.update(data);
        return s.sign();
    }

    static byte[] res(String name) throws Exception {
        try (java.io.InputStream in = ListsTest.class.getClassLoader().getResourceAsStream(name)) {
            assertNotNull(name + " fixture is on the test classpath", in);
            java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[4096]; int n;
            while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
            return b.toByteArray();
        }
    }

    static Context fresh() {
        Context c = RuntimeEnvironment.getApplication();
        Lists.joinCheck(10000);   // a check from the previous test cannot land in this one's state
        Lists.reset(c);
        Lists.base = Lists.BASE;
        AdBlock.hostsOn = true;
        return c;
    }

    /** Serves every name under one folder; unknown paths get 404 so a "missing file" test is real. */
    static String serve(Map<String, byte[]> files) throws Exception {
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
                    if (path.startsWith("/")) path = path.substring(1);
                    byte[] body = files.get(path);
                    java.io.OutputStream o = so.getOutputStream();
                    if (body == null) {
                        o.write("HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".getBytes("UTF-8"));
                    } else {
                        o.write(("HTTP/1.1 200 OK\r\nContent-Length: " + body.length + "\r\nConnection: close\r\n\r\n").getBytes("UTF-8"));
                        o.write(body);
                    }
                    o.flush(); so.close();
                } catch (Throwable ignored) {}
            }
        });
        t.setDaemon(true); t.start();
        return "http://127.0.0.1:" + ss.getLocalPort() + "/";
    }

    static Map<String, byte[]> fixture(byte[] manifest, byte[] sig) throws Exception {
        Map<String, byte[]> m = new HashMap<>();
        m.put("manifest.css", manifest);
        m.put("manifest-sig.css", sig);
        m.put("easylist.css", res("lists-pack/easylist.css"));
        m.put("easyprivacy.css", res("lists-pack/easyprivacy.css"));
        m.put("hosts.css", res("lists-pack/hosts.css"));
        return m;
    }

    interface Cond { boolean ok(); }

    static void waitFor(Cond c, long ms) throws Exception {
        long end = System.currentTimeMillis() + ms;
        while (System.currentTimeMillis() < end && !c.ok()) Thread.sleep(40);
    }

    /** The exact files tools/sign-lists.sh produces with openssl must verify and apply in the app. */
    @Test public void opensslSignedPackAppliesAndSwitchesTheListsOver() throws Exception {
        Context c = fresh();
        PublicKey pub = java.security.KeyFactory.getInstance("EC")
            .generatePublic(new X509EncodedKeySpec(res("lists-pack/pub.der")));
        byte[] mf = res("lists-pack/manifest.css"), sig = res("lists-pack/manifest-sig.css");
        JSONObject m = new JSONObject(new String(mf, "UTF-8"));
        int v = m.getInt("version");

        assertNull("bundled lists come from the APK", Lists.file(c, "easylist.txt"));
        assertTrue("bundled summary says so", Lists.summary().contains("المدمجة"));

        Lists.base = serve(fixture(mf, sig));
        Lists.check(c, pub, true, null);
        waitFor(() -> Lists.version == v, 8000);
        assertEquals("signed pack applies", v, Lists.version);
        assertTrue(Lists.remote);
        assertTrue(Lists.summary().contains("من المتجر"));
        assertTrue(new File(c.getFilesDir(), "lists/VERIFIED").exists());
        assertNotNull("the downloaded EasyList is what the app reads now", Lists.file(c, "easylist.txt"));

        // and it is actually in force: the fixture's rules block, the bundled ones still block too
        ContentFilter.ready = false;
        ContentFilter.load(c, new String[]{"easylist.txt"}, null);
        waitFor(() -> ContentFilter.ready, 8000);
        assertTrue("rules from the downloaded list are loaded", ContentFilter.networkRules > 0);
        assertTrue(ContentFilter.block("https://ad0.comango-test.example/x.js", "ad0.comango-test.example", "news.example"));

        AdBlock.reload(c);
        waitFor(() -> AdBlock.blocked("comango-test-host.example"), 8000);
        assertTrue("the downloaded hosts list is in force", AdBlock.blocked("comango-test-host.example"));
        assertTrue("the hosts list built into the app is still in force", AdBlock.blocked("doubleclick.net"));
        assertTrue(AdBlock.blocked("sub.doubleclick.net"));
    }

    @Test public void aWronglySignedOrTamperedPackIsIgnored() throws Exception {
        Context c = fresh();
        KeyPair attacker = key();
        byte[] mf = res("lists-pack/manifest.css");
        Lists.base = serve(fixture(mf, Base64.getEncoder().encode(sign(attacker.getPrivate(), mf))));
        Lists.check(c, otherKey(), true, null);
        Lists.joinCheck(10000);
        assertEquals("a pack signed by someone else never applies", 0, Lists.version);
        assertTrue(Lists.status.contains("مرفوض"));
        assertNull(Lists.file(c, "easylist.txt"));

        // right key, but one file swapped for something else
        KeyPair good = key();
        JSONObject man = new JSONObject(new String(mf, "UTF-8"));
        byte[] evil = "||evil.example^\n".getBytes("UTF-8");
        JSONObject files = man.getJSONObject("files");
        files.getJSONObject("hosts.css").put("sha256", Rules.sha256hex(evil));
        files.getJSONObject("hosts.css").put("bytes", evil.length);
        byte[] manBytes = man.toString().getBytes("UTF-8");
        Map<String, byte[]> served = fixture(manBytes, Base64.getEncoder().encode(sign(good.getPrivate(), manBytes)));
        served.put("hosts.css", evil);
        Lists.base = serve(served);
        Lists.check(c, good.getPublic(), true, null);
        Lists.joinCheck(10000);
        assertEquals("a swapped file is refused", 0, Lists.version);
        assertTrue(Lists.status.contains("مرفوض"));
    }

    @org.junit.After public void noCheckOutlivesTheTest() { Lists.joinCheck(10000); }

    static PublicKey otherKey() throws Exception { return key().getPublic(); }

    @Test public void aPartialPackLeavesTheRunningListsAlone() throws Exception {
        Context c = fresh();
        KeyPair good = key();
        byte[] mf = res("lists-pack/manifest.css");
        byte[] manBytes = mf;
        Map<String, byte[]> served = fixture(manBytes, Base64.getEncoder().encode(sign(good.getPrivate(), manBytes)));
        served.remove("easyprivacy.css");
        Lists.base = serve(served);
        Lists.check(c, good.getPublic(), true, null);
        Lists.joinCheck(10000);
        assertEquals("all three lists have to arrive", 0, Lists.version);
        assertNull(Lists.file(c, "easylist.txt"));
    }

    @Test public void resetGoesBackToTheBundledLists() throws Exception {
        Context c = fresh();
        PublicKey pub = java.security.KeyFactory.getInstance("EC")
            .generatePublic(new X509EncodedKeySpec(res("lists-pack/pub.der")));
        byte[] mf = res("lists-pack/manifest.css"), sig = res("lists-pack/manifest-sig.css");
        Lists.base = serve(fixture(mf, sig));
        Lists.check(c, pub, true, null);
        waitFor(() -> Lists.version > 0, 8000);
        assertTrue(Lists.remote);

        Lists.reset(c);
        assertEquals(0, Lists.version);
        assertFalse(Lists.remote);
        assertNull(Lists.file(c, "easylist.txt"));
        assertTrue(Lists.summary().contains("المدمجة"));
        AdBlock.reload(c);
        waitFor(() -> AdBlock.blocked("doubleclick.net"), 5000);
        assertFalse("a host from the downloaded pack is gone again", AdBlock.blocked("comango-test-host.example"));
    }

    @Test public void theDailyCheckDoesNotTouchTheNetworkTwiceInADay() throws Exception {
        Context c = fresh();
        PublicKey pub = java.security.KeyFactory.getInstance("EC")
            .generatePublic(new X509EncodedKeySpec(res("lists-pack/pub.der")));
        byte[] mf = res("lists-pack/manifest.css"), sig = res("lists-pack/manifest-sig.css");
        Lists.base = serve(fixture(mf, sig));
        Lists.check(c, pub, true, null);
        waitFor(() -> Lists.version > 0, 8000);
        int v = Lists.version;
        // a second non-forced check inside the 24h window returns without doing anything
        Lists.status = "";
        Lists.base = "http://127.0.0.1:1/";
        Lists.check(c, pub, false, null);
        Lists.joinCheck(10000);
        assertEquals("the pack is untouched", v, Lists.version);
        assertEquals("the quiet check never reports anything", "", Lists.status);
    }

    @Test public void summaryReadsAsArabicWithTheSize() throws Exception {
        Context c = fresh();
        String s = Lists.summary();
        assertTrue("says it is the bundled copy: " + s, s.contains("المدمجة"));
        assertTrue("says how big it is: " + s, s.contains("ميجا"));
        assertEquals("3.5 ميجا", Lists.sizeText(3670016L));
        assertEquals("", Lists.sizeText(0));
    }
}
