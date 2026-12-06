package online.mangoad.apk3rade;

import online.mangoad.core.*;

import static org.junit.Assume.assumeTrue;
import static org.robolectric.Shadows.shadowOf;
import android.content.pm.PackageInfo;
import android.graphics.*;
import android.view.View;
import java.io.*;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.*;
import org.robolectric.shadows.ShadowLooper;

/** Local visual check only: the delta update row and the auto-update switches. Fixture data, not the live API. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, application = App.class, qualifiers = "w390dp-h844dp-xhdpi")
public class DeltaUiTest {
  static final String FROM = "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb";
  static final String TO = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
  static final String PATCH_SHA = "cccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccc";
  static final long PATCH = 1036132, FULL = 100161819;

  static String res(String n) throws Exception { try (InputStream in = DeltaUiTest.class.getResourceAsStream("/" + n + ".json")) { return new String(in.readAllBytes(), "UTF-8"); } }
  static void settle(int ms) throws Exception { for (int i = 0; i < ms / 100; i++) { ShadowLooper.idleMainLooper(); Thread.sleep(100); } ShadowLooper.idleMainLooper(); }
  static void shot(MainActivity a, String name) throws Exception { shot(a, name, 780, 1688); }
  static void shot(MainActivity a, String name, int w, int h) throws Exception {
    settle(700);
    View d = a.getWindow().getDecorView();
    d.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)); d.layout(0, 0, w, h);
    Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); d.draw(new Canvas(b));
    File o = new File("/tmp/vis/" + name + ".png"); o.getParentFile().mkdirs(); try (FileOutputStream f = new FileOutputStream(o)) { b.compress(Bitmap.CompressFormat.PNG, 100, f); }
  }

  /** The app detail fixture with a patch offered for 1.0 -> 2.0, and the old APK already on the device. */
  static void seedDelta() throws Exception {
    JSONObject app = new JSONObject(res("app")).optJSONObject("app");
    if (app == null) app = new JSONObject(res("app"));
    app.put("version", "2.0").put("sha256", TO).put("deltas_enabled", true);
    JSONObject d = new JSONObject().put("patch_url", "https://github.com/apk3rade/apk3rade-app/releases/download/browser-v2.0/browser-1.0-to-2.0.patch")
        .put("patch_sha256", PATCH_SHA).put("from_sha256", FROM).put("to_sha256", TO)
        .put("patch_size", PATCH).put("full_size", FULL);
    app.put("delta", d);
    Net.writeFile(new File(Net.apiDir, Net.hash(Api.uApp("com.mrtl.app"))), new JSONObject().put("app", app).toString().getBytes("UTF-8"));
  }

  /** A finished download of 1.0 whose file is still here: that is the base a patch needs. */
  static void seedBase() throws Exception {
    Dl.load(RuntimeEnvironment.getApplication());
    Dl.Rec r = new Dl.Rec();
    r.id = 1; r.name = "مرتّل"; r.pkg = "com.mrtl.app"; r.slug = "com.mrtl.app"; r.ver = "1.0"; r.sha = FROM; r.state = Dl.DONE; r.total = FULL; r.done = FULL;
    File f = Dl.file(RuntimeEnvironment.getApplication(), r); f.getParentFile().mkdirs();
    try (FileOutputStream o = new FileOutputStream(f)) { o.write("base".getBytes("UTF-8")); }
    synchronized (Dl.class) { Dl.recs.clear(); Dl.recs.add(r); }
  }

  static void install(String pkg, String ver) {
    PackageInfo pi = new PackageInfo(); pi.packageName = pkg; pi.versionName = ver;
    shadowOf(RuntimeEnvironment.getApplication().getPackageManager()).installPackage(pi);
  }

  @Test public void delta() throws Exception {
    assumeTrue("true".equals(System.getProperty("vis")) || new File("/tmp/vis/RUN").exists());
    android.content.Context c = RuntimeEnvironment.getApplication();
    Net.init(c); Net.offline = true;
    seedDelta(); seedBase();
    install("com.mrtl.app", "1.0");
    install("online.mangoad.apk3rade", "3.5.0");
    T.p(c).edit().putInt("theme", 2).apply();
    MainActivity a = Robolectric.buildActivity(MainActivity.class).create().start().resume().visible().get();
    a.insetTop = 56; a.insetBot = 56; a.applyInsets(); a.tab(3);
    settle(900); a.splash.setAlpha(0); a.shell.removeView(a.splash);
    shot(a, "x-more-auto");
    a.push(new DetailScreen("com.mrtl.app", null));
    shot(a, "x-detail-patch");
    shot(a, "x-detail-patch-tall", 780, 2600);
    // turning the per-app switch on is remembered per package, and the master switch covers everything
    AutoUpdate.setApp(c, "com.mrtl.app", true);
    System.out.println("AU on=" + AutoUpdate.on(c, "com.mrtl.app") + " master=" + AutoUpdate.master(c) + " mobile=" + AutoUpdate.mobileAllowed(c));
    a.pop(); AutoUpdate.setMaster(c, true);
    MainActivity b = Robolectric.buildActivity(MainActivity.class).create().start().resume().visible().get();
    b.insetTop = 56; b.insetBot = 56; b.applyInsets(); b.tab(3);
    settle(800); b.splash.setAlpha(0); b.shell.removeView(b.splash);
    shot(b, "x-more-auto-on");
    b.push(new DetailScreen("com.mrtl.app", null));
    shot(b, "x-detail-auto-on");
    System.out.println("AU after master=" + AutoUpdate.master(c) + " app=" + AutoUpdate.app(c, "com.mrtl.app") + " networkOk=" + AutoUpdate.networkOk(c));
  }
}
