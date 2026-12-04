package online.mangoad.apk3rade;

import online.mangoad.core.*;

import static org.junit.Assume.assumeTrue;
import android.graphics.*;
import android.view.View;
import java.io.*;
import java.util.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.*;
import org.robolectric.shadows.ShadowLooper;

/** Store-page screenshots of the real 3.0.0 UI at 1080x2400 (360x800dp xxhdpi), from the real API fixtures. Runs with /tmp/vis/RUN present. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, application = App.class, qualifiers = "w360dp-h800dp-xxhdpi")
public class StoreShotsTest {
  static String res(String n) throws Exception { try (InputStream in = StoreShotsTest.class.getResourceAsStream("/" + n + ".json")) { return new String(in.readAllBytes(), "UTF-8"); } }
  static void seed() throws Exception {
    File home = new File(System.getProperty("user.home"), "ab/vis/img");
    for (File f : home.listFiles()) Net.writeFile(new File(Net.imgDir, f.getName()), Net.readFile(f));
    Net.writeFile(new File(Net.apiDir, Net.hash(Api.uList(1, "", "new"))), res("feed").getBytes("UTF-8"));
    Net.writeFile(new File(Net.apiDir, Net.hash(Api.uCats())), "{\"categories\":[\"ألعاب\",\"أدوات\",\"إسلاميات\",\"تعليم\",\"إنتاجية\"]}".getBytes("UTF-8"));
    Net.writeFile(new File(Net.apiDir, Net.hash(Api.uSearch("قرآن"))), res("search").getBytes("UTF-8"));
    Net.writeFile(new File(Net.apiDir, Net.hash(Api.uApp("com.mrtl.app"))), res("app").getBytes("UTF-8"));
    Net.writeFile(new File(Net.apiDir, Net.hash(Api.uUpdates(Arrays.asList("com.mrtl.app")))), res("updates").getBytes("UTF-8"));
  }
  static void settle(int ms) throws Exception { for (int i = 0; i < ms / 100; i++) { ShadowLooper.idleMainLooper(); Thread.sleep(100); } ShadowLooper.idleMainLooper(); }
  static void shot(MainActivity a, String name) throws Exception {
    settle(700);
    View d = a.getWindow().getDecorView(); int w = 1080, h = 2400;
    d.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)); d.layout(0, 0, w, h);
    Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); d.draw(new Canvas(b));
    File o = new File("/tmp/vis/" + name + ".png"); o.getParentFile().mkdirs(); try (FileOutputStream f = new FileOutputStream(o)) { b.compress(Bitmap.CompressFormat.PNG, 100, f); }
  }
  MainActivity open(int theme, int tab) throws Exception {
    android.content.Context c = org.robolectric.RuntimeEnvironment.getApplication(); Net.init(c); Net.offline = true; seed();
    T.p(c).edit().putInt("theme", theme).apply();
    MainActivity a = Robolectric.buildActivity(MainActivity.class).create().start().resume().visible().get();
    a.insetTop = 84; a.insetBot = 84; a.applyInsets(); a.tab(tab);
    settle(1200); a.splash.setAlpha(0); a.shell.removeView(a.splash); return a;
  }
  static Dl.Rec rec(int id, String name, String slug, String pkg, String ver, int state, int total, int done, double speed, String icon) {
    Dl.Rec r = new Dl.Rec(); r.id = id; r.name = name; r.slug = slug; r.pkg = pkg; r.ver = ver; r.state = state; r.total = total; r.done = done; r.speed = speed; r.icon = icon; return r;
  }
  @Test public void storeShots() throws Exception {
    assumeTrue(new File("/tmp/vis/RUN").exists());
    AppItem it = Api.app(res("app"));
    List<AppItem> feed = Api.apps(res("feed"));
    synchronized (Dl.class) { Dl.loaded = true; Dl.recs.clear(); }

    // ---- dark ----
    MainActivity a = open(2, 0);
    shot(a, "store-01-home-dark");
    SearchScreen sc = (SearchScreen) a.tabs[1]; a.tab(1); sc.et.setText("قرآن"); sc.run("قرآن"); settle(900);
    shot(a, "store-02-search-results-dark");
    a.tab(0);
    // notifications: one installed app with an available update
    synchronized (Dl.class) { Dl.recs.clear(); Dl.recs.add(rec(9, "مرتّل", "com.mrtl.app", "com.mrtl.app", "0.9", Dl.DONE, 6 << 20, 6 << 20, 0, it.icon)); }
    a.push(new NotifScreen()); settle(400);
    NotifScreen n = (NotifScreen) a.stack.get(a.stack.size() - 1); // offline harness: inject the seeded responses, then render the real UI
    for (AppItem u : Api.apps(res("updates"))) if ("com.mrtl.app".equals(u.pkg)) n.updates.add(u);
    for (AppItem f : feed) if (f.isNew) n.fresh.add(f);
    n.u1 = n.f1 = true; n.render();
    shot(a, "store-06-notifications-dark"); a.pop();
    // downloads in progress with speed + detail with the sticky progress button
    synchronized (Dl.class) {
      Dl.recs.clear();
      Dl.recs.add(rec(1, "مرتّل", "com.mrtl.app", "com.mrtl.app", "1.0", Dl.RUNNING, 6 << 20, (int) (6 << 20) * 45 / 100, 1.8 * 1048576, it.icon));
      Dl.recs.add(rec(2, "شيش بيش أونلاين", "x1", "x.one", "1", Dl.RUNNING, 41 << 20, 23 << 20, 2.1 * 1048576, feed.get(1).icon));
      Dl.recs.add(rec(3, "محاكي مصلح السيارات", "x2", "x.two", "1", Dl.QUEUED, 88 << 20, 0, 0, feed.get(2).icon));
      Dl.recs.add(rec(4, "اقرأ واستمع القرآن", "x3", "x.three", "1", Dl.DONE, 18 << 20, 18 << 20, 0, feed.get(3).icon));
    }
    a.push(new DetailScreen(it.slug, it)); shot(a, "store-03-detail-progress-dark"); a.pop();
    a.tab(2); ((DownloadsScreen) a.tabs[2]).refresh(); shot(a, "store-04-downloads-speed-dark");
    a.tab(3); shot(a, "store-05-more-dark");
    synchronized (Dl.class) { Dl.recs.clear(); }

    // ---- light ----
    MainActivity b = open(1, 0);
    shot(b, "store-07-home-light");
    b.push(new DetailScreen(it.slug, it)); shot(b, "store-08-detail-light"); b.pop();
  }
}
