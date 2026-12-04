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

/** Local visual check only (runs with -Dvis=true): renders screens from the real API fixtures to PNG. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, application = App.class, qualifiers = "w390dp-h844dp-xhdpi")
public class VisualTest {
  static String res(String n) throws Exception { try (InputStream in = VisualTest.class.getResourceAsStream("/" + n + ".json")) { return new String(in.readAllBytes(), "UTF-8"); } }
  static void seed() throws Exception {
    File home = new File(System.getProperty("user.home"), "ab/vis/img");
    for (File f : home.listFiles()) Net.writeFile(new File(Net.imgDir, f.getName()), Net.readFile(f));
    Net.writeFile(new File(Net.apiDir, Net.hash(Api.uList(1, "", "new"))), res("feed").getBytes("UTF-8"));
    Net.writeFile(new File(Net.apiDir, Net.hash(Api.uCats())), "{\"categories\":[\"ألعاب\",\"أدوات\",\"إسلاميات\",\"تعليم\",\"إنتاجية\"]}".getBytes("UTF-8"));
    Net.writeFile(new File(Net.apiDir, Net.hash(Api.uSearch("قرآن"))), res("search").getBytes("UTF-8"));
    Net.writeFile(new File(Net.apiDir, Net.hash(Api.uApp("com.mrtl.app"))), res("app").getBytes("UTF-8"));
  }
  static void settle(int ms) throws Exception { for (int i = 0; i < ms / 100; i++) { ShadowLooper.idleMainLooper(); Thread.sleep(100); } ShadowLooper.idleMainLooper(); }
  static void shot(MainActivity a, String name) throws Exception {
    settle(600);
    View d = a.getWindow().getDecorView(); int w = 780, h = 1688;
    d.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)); d.layout(0, 0, w, h);
    Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); d.draw(new Canvas(b));
    File o = new File("/tmp/vis/" + name + ".png"); o.getParentFile().mkdirs(); try (FileOutputStream f = new FileOutputStream(o)) { b.compress(Bitmap.CompressFormat.PNG, 100, f); }
  }
  MainActivity open(int theme, int tab) throws Exception {
    android.content.Context c = org.robolectric.RuntimeEnvironment.getApplication(); Net.init(c); Net.offline = true; seed();
    T.p(c).edit().putInt("theme", theme).apply();
    MainActivity a = Robolectric.buildActivity(MainActivity.class).create().start().resume().visible().get();
    a.insetTop = 56; a.insetBot = 56; a.applyInsets(); a.tab(tab); return a;
  }
  @Test public void interstitial() throws Exception {
    assumeTrue("true".equals(System.getProperty("vis")) || new File("/tmp/vis/RUN").exists());
    Acct.Ad ad = new Acct.Ad(); ad.id = 2; ad.title = "اختبار إعلان ملء الشاشة"; ad.image = "https://apk3rade.mangoad.online/assets/img/mangopdf-lite-6-store-banner.webp"; ad.url = "https://apk3rade.mangoad.online/"; ad.seconds = 5; ad.every = 10;
    for (int th = 2; th >= 1; th--) {
      String s = th == 2 ? "d" : "l";
      MainActivity a = open(th, 0); settle(900); a.splash.setAlpha(0); a.shell.removeView(a.splash);
      Net.writeFile(new File(Net.imgDir, Net.hash(ad.image)), Net.readFile(new File("/tmp/adimg.webp")));
      Interstitial.show(a, ad); settle(1300); shot(a, s + "-inter-locked");
      ShadowLooper.idleMainLooper(6, java.util.concurrent.TimeUnit.SECONDS); shot(a, s + "-inter-open");
    }
  }
  @Test public void account() throws Exception {
    assumeTrue("true".equals(System.getProperty("vis")) || new File("/tmp/vis/RUN").exists());
    for (int th = 2; th >= 1; th--) {
      String s = th == 2 ? "d" : "l";
      MainActivity a = open(th, 0); settle(900); a.splash.setAlpha(0); a.shell.removeView(a.splash);
      a.push(new AuthScreen(false, null)); settle(400); shot(a, s + "-auth-signin");
      AuthScreen au = (AuthScreen) a.stack.get(a.stack.size() - 1);
      au.register = true; au.paint(); settle(200); shot(a, s + "-auth-register");
      a.stack.clear(); a.tab(3); settle(300); shot(a, s + "-more-account");
      a.tab(0); AppItem it = Api.app(res("app")); DetailScreen ds = new DetailScreen(it.slug, it); a.push(ds); settle(600);
      ds.countdown(4, null); settle(1200); shot(a, s + "-countdown");
      a.stack.clear();
    }
  }
  @Test public void screens() throws Exception {
    assumeTrue("true".equals(System.getProperty("vis")) || new File("/tmp/vis/RUN").exists());
    for (int th = 2; th >= 1; th--) {
      String s = th == 2 ? "d" : "l";
      MainActivity a = open(th, 0); settle(1200); a.splash.setAlpha(0); a.shell.removeView(a.splash);
      shot(a, s + "-home");
      AppItem it = Api.app(res("app")); a.push(new DetailScreen(it.slug, it)); shot(a, s + "-detail");
      a.stack.clear(); a.tab(3); shot(a, s + "-more");
      a.tab(2); shot(a, s + "-downloads-empty");
      Dl.Rec r = new Dl.Rec(); r.id = 1; r.name = "شيش بيش أونلاين"; r.slug = "x1"; r.pkg = "x.one"; r.ver = "1"; r.state = Dl.RUNNING; r.total = 41 << 20; r.done = 23 << 20; r.speed = 2.1 * 1048576; r.icon = Api.apps(res("feed")).get(1).icon;
      Dl.Rec q = new Dl.Rec(); q.id = 2; q.name = "محاكي مصلح السيارات"; q.slug = "x2"; q.pkg = "x.two"; q.ver = "1"; q.state = Dl.QUEUED; q.total = 88 << 20; q.icon = Api.apps(res("feed")).get(2).icon;
      Dl.Rec d = new Dl.Rec(); d.id = 3; d.name = "اقرأ واستمع القرآن"; d.slug = "x3"; d.pkg = "x.three"; d.ver = "1"; d.state = Dl.DONE; d.total = 18 << 20; d.done = d.total; d.icon = Api.apps(res("feed")).get(3).icon;
      synchronized (Dl.class) { Dl.loaded = true; Dl.recs.clear(); Dl.recs.add(d); Dl.recs.add(q); Dl.recs.add(r); }
      a.tab(0); a.tab(2); ((DownloadsScreen) a.tabs[2]).refresh(); shot(a, s + "-downloads");
      a.tab(1); shot(a, s + "-search-idle"); System.out.println("LATEST " + ((SearchScreen) a.tabs[1]).latest.size());
      SearchScreen sc = (SearchScreen) a.tabs[1]; sc.et.setText("قرآن"); sc.run("قرآن"); settle(800); System.out.println("RES " + sc.results.size() + " q=" + sc.query); shot(a, s + "-search-results");
      synchronized (Dl.class) { Dl.recs.clear(); }
    }
    android.provider.Settings.Global.putFloat(org.robolectric.RuntimeEnvironment.getApplication().getContentResolver(), android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f); MainActivity a = open(2, 0); settle(100); a.buildSplash(); View dd = a.getWindow().getDecorView(); int w = 780, h = 1688; dd.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)); dd.layout(0, 0, w, h); Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); dd.draw(new Canvas(b)); try (FileOutputStream f = new FileOutputStream("/tmp/vis/d-splash.png")) { b.compress(Bitmap.CompressFormat.PNG, 100, f); }
  }
}
