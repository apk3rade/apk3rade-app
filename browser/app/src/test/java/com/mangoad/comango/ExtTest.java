package com.mangoad.comango;

import static org.junit.Assert.*;

import android.app.Application;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

@RunWith(RobolectricTestRunner.class)
@org.robolectric.annotation.Config(sdk = 34)
public class ExtTest {
    static byte[] cgx(String manifest, String... nameContent) throws Exception {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        try (ZipOutputStream z = new ZipOutputStream(b)) {
            z.putNextEntry(new ZipEntry("manifest.json")); z.write(manifest.getBytes("UTF-8")); z.closeEntry();
            for (int i = 0; i < nameContent.length; i += 2) { z.putNextEntry(new ZipEntry(nameContent[i])); z.write(nameContent[i + 1].getBytes("UTF-8")); z.closeEntry(); }
        }
        return b.toByteArray();
    }

    static String man(String id, String matches) {
        return "{\"id\":\"" + id + "\",\"name\":\"Test\",\"name_ar\":\"تجربة\",\"version\":\"1.0.0\",\"author\":\"dev\",\"matches\":" + matches + ",\"js\":[\"scripts/a.js\"],\"css\":[\"styles/a.css\"],"
            + "\"settings\":[{\"key\":\"hide\",\"type\":\"toggle\",\"label\":\"Hide\",\"default\":true}]}";
    }

    Ext make() {
        Application a = RuntimeEnvironment.getApplication();
        a.getSharedPreferences("mb", 0).edit().clear().putBoolean("ext_dev", true).commit();
        return new Ext(a, a.getSharedPreferences("mb", 0));
    }

    @Test public void patterns() {
        assertTrue(Ext.urlMatches("*://*.youtube.com/*", "https://m.youtube.com/watch?v=1"));
        assertTrue(Ext.urlMatches("*://*.youtube.com/*", "https://youtube.com/"));
        assertFalse(Ext.urlMatches("*://*.youtube.com/*", "https://evilyoutube.com/"));
        assertFalse(Ext.urlMatches("https://example.com/*", "http://example.com/"));
        assertTrue(Ext.urlMatches("*://example.com/a/*", "http://example.com:8080/a/b"));
        assertFalse(Ext.urlMatches("*://example.com/a/*", "https://example.com/b/a/"));
        assertTrue(Ext.validPattern("<all_urls>")); assertFalse(Ext.validPattern("file:///*")); assertFalse(Ext.validPattern("javascript:alert(1)"));
        assertTrue(Ext.broadPattern("<all_urls>")); assertTrue(Ext.broadPattern("*://*/*")); assertFalse(Ext.broadPattern("*://*.a.com/*"));
    }

    @Test public void installAndAccess() throws Exception {
        Ext e = make();
        Ext.Info i = e.install(new ByteArrayInputStream(cgx(man("com.dev.one", "[\"*://*.example.com/*\"]"), "scripts/a.js", "document.title='x';", "styles/a.css", "body{color:red}")));
        assertFalse(i.signed);
        assertTrue(e.active(i, "https://www.example.com/x"));
        assertFalse(e.active(i, "https://other.com/"));
        assertFalse(e.active(i, "file:///etc/passwd"));
        e.setEnabled(i, false);
        assertFalse(e.active(i, "https://www.example.com/x"));
        e.setEnabled(i, true);
        String js = e.script(i);
        assertTrue(js.contains("document.title='x';")); assertTrue(js.contains("body{color:red}")); assertTrue(js.contains("window.top!==window"));
        assertTrue(js.contains("\"hide\":true"));
        assertFalse("no native bridge", js.contains("addJavascriptInterface"));
        assertEquals(1, e.scripts(false).size());
        assertEquals("incognito off by default", 0, e.scripts(true).size());
        // survives reload from disk
        Ext e2 = new Ext(RuntimeEnvironment.getApplication(), RuntimeEnvironment.getApplication().getSharedPreferences("mb", 0));
        assertEquals(1, e2.items.size());
        e2.uninstall(e2.items.get("com.dev.one"));
        assertEquals(0, e2.items.size());
    }

    @Test public void broadNeedsUserGrant() throws Exception {
        Ext e = make();
        Ext.Info i = e.install(new ByteArrayInputStream(cgx(man("com.dev.broad", "[\"<all_urls>\"]"), "scripts/a.js", "1", "styles/a.css", "a{}")));
        assertTrue(i.broad);
        assertFalse("broad extension inactive until the user picks sites", e.active(i, "https://a.com/"));
        e.setMode(i, 2); e.setSites(i, new java.util.TreeSet<>(java.util.Arrays.asList("a.com")));
        assertTrue(e.active(i, "https://a.com/")); assertTrue(e.active(i, "https://www.a.com/p"));
        assertFalse(e.active(i, "https://b.com/"));
        e.setMode(i, 1);
        assertTrue(e.active(i, "https://b.com/"));
    }

    @Test public void rejectsBadPackages() throws Exception {
        Ext e = make();
        String[] bad = {man("BAD ID", "[\"*://a.com/*\"]"), man("com.dev.x", "[]"), man("com.dev.x", "[\"file:///*\"]"), "not json"};
        for (String m : bad) {
            try { e.install(new ByteArrayInputStream(cgx(m, "scripts/a.js", "1", "styles/a.css", "a{}"))); fail("accepted " + m); } catch (Ext.Bad ok) {}
        }
        try { e.install(new ByteArrayInputStream(cgx(man("com.dev.x", "[\"*://a.com/*\"]"), "scripts/a.js", "1", "styles/a.css", "a{}", "../evil.js", "x"))); fail("path traversal"); } catch (Ext.Bad ok) {}
        try { e.install(new ByteArrayInputStream(cgx(man("com.dev.x", "[\"*://a.com/*\"]"), "scripts/a.js", "1", "styles/a.css", "a{}", "lib/native.so", "x"))); fail("native file"); } catch (Ext.Bad ok) {}
        // unsigned is refused without developer mode
        Application a = RuntimeEnvironment.getApplication();
        a.getSharedPreferences("mb", 0).edit().putBoolean("ext_dev", false).commit();
        try { e.install(new ByteArrayInputStream(cgx(man("com.dev.y", "[\"*://a.com/*\"]"), "scripts/a.js", "1", "styles/a.css", "a{}"))); fail("unsigned accepted"); } catch (Ext.Bad ok) {}
        assertEquals(0, e.items.size());
    }

    @Test public void bundledStoreKeyLoads() {
        assertNotNull("store_pub.der must parse as an EC public key", make().storeKey);
    }

    @Test public void signedPackageVerifies() throws Exception {
        Ext e = make();
        java.security.KeyPairGenerator g = java.security.KeyPairGenerator.getInstance("EC"); g.initialize(256);
        java.security.KeyPair kp = g.generateKeyPair();
        e.storeKey = kp.getPublic();
        java.util.Map<String, byte[]> files = new java.util.TreeMap<>();
        files.put("manifest.json", man("com.dev.signed", "[\"*://a.com/*\"]").getBytes("UTF-8"));
        files.put("scripts/a.js", "1".getBytes()); files.put("styles/a.css", "a{}".getBytes());
        java.security.Signature s = java.security.Signature.getInstance("SHA256withECDSA"); s.initSign(kp.getPrivate()); s.update(Ext.signedBytes(files));
        String sig = android.util.Base64.encodeToString(s.sign(), android.util.Base64.NO_WRAP);
        byte[] z = cgx(new String(files.get("manifest.json"), "UTF-8"), "scripts/a.js", "1", "styles/a.css", "a{}", "SIGNATURE", sig);
        assertTrue(e.install(new ByteArrayInputStream(z)).signed);
        // tampered script: signature fails, so it needs dev mode (on here) and is reported unsigned
        byte[] t = cgx(new String(files.get("manifest.json"), "UTF-8"), "scripts/a.js", "alert(1)", "styles/a.css", "a{}", "SIGNATURE", sig);
        assertFalse(e.install(new ByteArrayInputStream(t)).signed);
    }

    @Test public void starterPackagesInstall() throws Exception {
        java.io.File dir = new java.io.File("../extensions/dist");
        if (!dir.isDirectory()) return;
        for (String n : new String[]{"com.comango.reader", "com.comango.ytplus"}) {
            Ext e = make();
            Ext.Info i = e.install(new java.io.FileInputStream(new java.io.File(dir, n + ".cgx")));
            assertEquals(n, i.id); assertFalse(i.signed);
        }
    }

    static byte[] res(String n) throws Exception { try (java.io.InputStream in = ExtTest.class.getResourceAsStream("/signed/" + n)) { return Ext.read(in, 1 << 20); } }

    @Test public void signedPackagesVerifyWithDevModeOff() throws Exception {
        Application a = RuntimeEnvironment.getApplication();
        for (String n : new String[]{"com.comango.reader", "com.comango.ytplus"}) {
            a.getSharedPreferences("mb", 0).edit().clear().commit();   // dev mode OFF
            Ext e = new Ext(a, a.getSharedPreferences("mb", 0));
            assertFalse(e.devMode());
            Ext.Info i = e.install(new java.io.ByteArrayInputStream(res(n + ".cgx")), res(n + ".cgx.sig"));
            assertEquals(n, i.id); assertTrue("signed " + n, i.signed);
            // same file without its signature must be refused when dev mode is off
            try { e.install(new java.io.ByteArrayInputStream(res(n + ".cgx")), null); fail("unsigned accepted"); } catch (Ext.Bad ok) {}
            // signature of another package must not verify
            String other = n.endsWith("reader") ? "com.comango.ytplus" : "com.comango.reader";
            try { e.install(new java.io.ByteArrayInputStream(res(n + ".cgx")), res(other + ".cgx.sig")); fail("wrong signature accepted"); } catch (Ext.Bad ok) {}
        }
    }

    /** The signing step produces exactly this: raw DER ECDSA/SHA-256 over the .cgx bytes, next to it as .cgx.sig. */
    @Test public void detachedSignatureOverBuiltPackagesIsTheAcceptedFormat() throws Exception {
        java.io.File dir = new java.io.File("../extensions/dist");
        if (!dir.isDirectory()) return;
        java.security.KeyPairGenerator g = java.security.KeyPairGenerator.getInstance("EC"); g.initialize(256);
        java.security.KeyPair kp = g.generateKeyPair();
        for (String n : new String[]{"com.comango.reader", "com.comango.ytplus"}) {
            byte[] raw = Ext.read(new java.io.FileInputStream(new java.io.File(dir, n + ".cgx")), 1 << 20);
            java.security.Signature s = java.security.Signature.getInstance("SHA256withECDSA");
            s.initSign(kp.getPrivate()); s.update(raw);
            byte[] sig = s.sign();
            Ext mine = make(); mine.storeKey = kp.getPublic();
            assertTrue(n + ": detached sig over the built package", mine.verifyDetached(raw, sig));
            byte[] flipped = sig.clone(); flipped[flipped.length / 2] ^= 1;
            assertFalse(n + ": a flipped signature byte must fail", mine.verifyDetached(raw, flipped));
            assertFalse(n + ": the pinned store key must not accept a foreign signature", make().verifyDetached(raw, sig));
            Ext e = make(); e.storeKey = kp.getPublic();
            assertTrue(n + ": install() marks a detached-signed package as signed", e.install(new ByteArrayInputStream(raw), sig).signed);
            try { e.install(new ByteArrayInputStream(raw), sig); } catch (Ext.Bad bad) { fail("reinstall rejected: " + bad.getMessage()); }
        }
    }

    @Test public void tamperedPackageRejected() throws Exception {
        Application a = RuntimeEnvironment.getApplication();
        a.getSharedPreferences("mb", 0).edit().clear().commit();
        Ext e = new Ext(a, a.getSharedPreferences("mb", 0));
        try { e.install(new java.io.ByteArrayInputStream(res("tampered.cgx")), res("com.comango.ytplus.cgx.sig")); fail("tampered accepted"); } catch (Ext.Bad ok) {}
    }
}
