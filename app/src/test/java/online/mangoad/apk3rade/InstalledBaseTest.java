package online.mangoad.apk3rade;

import online.mangoad.core.*;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;
import static org.robolectric.Shadows.shadowOf;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * The base for a patch is the APK the system has installed, not a file we happened to download.
 * Needs the real Comango 0.6.0 and 0.6.3 APKs and the patch on disk; skipped when they are absent.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = App.class)
public class InstalledBaseTest {
  static final String APK_060 = "/tmp/comango-0.6.0.apk";
  static final String APK_063 = "/tmp/comango-0.6.3.apk";
  static final String PATCH = "/tmp/comango-0.6.0-to-0.6.3.patch";
  static final String SHA_060 = "408df3d4c6e6b7c474d9480e0299cd83aed650d34d5b40cd823b91c05c11f99a";
  static final String SHA_063 = "c1ee1f42ef5c2544fb30b5e17ed2660365de7538bb3d47c2e80e2f7a07fde205";
  static final String PKG = "com.mangoad.comango";

  static void copy(File from, File to) throws Exception {
    try (InputStream in = new FileInputStream(from); FileOutputStream out = new FileOutputStream(to)) {
      byte[] b = new byte[1 << 16];
      int n;
      while ((n = in.read(b)) > 0) out.write(b, 0, n);
    }
  }

  @Test public void installedApkIsTheBase() throws Exception {
    File a = new File(APK_060), b = new File(APK_063), p = new File(PATCH);
    assumeTrue(a.exists() && b.exists() && p.exists());
    Context c = RuntimeEnvironment.getApplication();

    // the system's copy of the installed app, exactly what sourceDir points at
    File dir = new File("/tmp/instbase");
    dir.mkdirs();
    File base = new File(dir, "base.apk");
    copy(a, base);

    ApplicationInfo ai = new ApplicationInfo();
    ai.packageName = PKG;
    ai.sourceDir = base.getAbsolutePath();
    ai.dataDir = dir.getAbsolutePath();
    PackageInfo pi = new PackageInfo();
    pi.packageName = PKG;
    pi.versionName = "0.6.0";
    pi.versionCode = 60;
    pi.applicationInfo = ai;
    shadowOf(c.getPackageManager()).installPackage(pi);

    File found = Delta.installedApk(c, PKG);
    assertNotNull("sourceDir must be readable as the base", found);
    assertEquals(base.getAbsolutePath(), found.getAbsolutePath());
    assertEquals("the installed APK must hash to the published sha of 0.6.0", SHA_060, Delta.installedSha(c, PKG));
    assertEquals(60, Delta.installedVc(c, PKG));
    // what goes on the wire: one slot per package, in the same order, empty where nothing is installed
    java.util.List<String> pk = java.util.Arrays.asList(PKG, "com.not.installed");
    assertEquals("60,", Delta.installedVcCsv(c, pk));
    assertEquals(SHA_060 + ",", Delta.installedShaCsv(c, pk));

    File used = Delta.base(c, SHA_060, PKG);
    assertNotNull("the patch base must be the installed APK", used);
    assertEquals(base.getAbsolutePath(), used.getAbsolutePath());

    File out = new File(dir, "out.apk");
    PatchCore.apply(used, p, out);
    assertEquals("the patch built on the installed APK must reproduce 0.6.3", SHA_063, PatchCore.hex(PatchCore.sha256(out)));
    assertTrue(out.length() == b.length());

    // an unreadable or missing install must not blow up: no base, and the caller falls back to the full APK
    shadowOf(c.getPackageManager()).removePackage(PKG);
    assertEquals(null, Delta.base(c, SHA_060, PKG));
  }

  /** A store item offering the 0.6.0 to 0.6.3 patch, the way the live API describes it. */
  static AppItem item(String fromSha) {
    AppItem a = new AppItem();
    a.pkg = PKG; a.slug = PKG; a.version = "0.6.3"; a.sha = SHA_063;
    a.patchUrl = "https://example.invalid/browser-0.6.0-to-0.6.3.patch";
    a.patchSha = "9d5b7ff3"; a.patchFromSha = fromSha; a.patchToSha = SHA_063;
    a.patchSize = 1036132; a.patchFullSize = 100163955;
    return a;
  }

  /**
   * The patch switch belongs to the app whose page is open. Before 3.6.4 one app page could write a
   * global pref that silently turned patches off for every other app.
   */
  @Test public void oneAppCannotTurnPatchesOffForAnother() throws Exception {
    File a = new File(APK_060);
    assumeTrue(a.exists());
    Context c = RuntimeEnvironment.getApplication();
    File dir = new File("/tmp/instbase2");
    dir.mkdirs();
    File base = new File(dir, "base.apk");
    copy(a, base);
    ApplicationInfo ai = new ApplicationInfo();
    ai.packageName = PKG; ai.sourceDir = base.getAbsolutePath(); ai.dataDir = dir.getAbsolutePath();
    PackageInfo pi = new PackageInfo();
    pi.packageName = PKG; pi.versionName = "0.6.0"; pi.versionCode = 14; pi.applicationInfo = ai;
    shadowOf(c.getPackageManager()).installPackage(pi);
    assertEquals(SHA_060, Delta.installedSha(c, PKG)); // hash once, the way the page primes it

    AppItem good = item(SHA_060);
    assertNotNull("a normal item with the installed base on offer must give a patch", Delta.info(c, good));

    // the old defect: some other app's page had written the global switch
    T.p(c).edit().putBoolean("deltas_off", true).apply();
    assertNotNull("another app's answer must not switch this app's patch off", Delta.info(c, good));
    T.p(c).edit().remove("deltas_off").apply();

    // but this app's own answer can
    good.deltasEnabled = 0;
    assertEquals(null, Delta.info(c, good));
    good.deltasEnabled = 1;
    assertNotNull(Delta.info(c, good));

    // the reason line: empty when the patch is going to be used
    assertEquals("", Delta.why(c, good, true));
    assertEquals("النسخة المثبتة مش مطابقة", Delta.why(c, item(SHA_063), true));
    assertEquals("مفيش تحديث بالفرق للتطبيق ده", Delta.why(c, new AppItem(), true));

    // nothing hashed yet: still checking, and only after an attempt may we say it cannot be read
    T.p(c).edit().remove("apksha_" + PKG).apply();
    assertEquals("بنتأكد من النسخة المثبتة…", Delta.why(c, good, false));
    assertEquals("مش قادرين نقرأ النسخة المثبتة", Delta.why(c, good, true));
    Delta.installedSha(c, PKG);
    assertEquals("a hash that lands later clears the line", "", Delta.why(c, good, true));

    // an install the system keeps out of reach is named as such, not silently shown as a full size
    shadowOf(c.getPackageManager()).removePackage(PKG);
    assertEquals("مش قادرين نقرأ النسخة المثبتة", Delta.why(c, good, true));
  }
}
