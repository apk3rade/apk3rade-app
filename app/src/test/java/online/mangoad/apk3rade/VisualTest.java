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
  static void shot(MainActivity a, String name) throws Exception { shot(a, name, 780, 1688); }
  static void shot(MainActivity a, String name, int w, int h) throws Exception {
    settle(600);
    View d = a.getWindow().getDecorView();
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
  /** 3.5.0 pass. All data here is FIXTURE data (names from the brief; versions, sizes, permissions, posts and ads invented for layout only). */
  @Test public void v35() throws Exception {
    assumeTrue("true".equals(System.getProperty("vis")) || new File("/tmp/vis/RUN").exists());
    Acct.Ad ad = new Acct.Ad(); ad.id = 2; ad.title = "اختبار إعلان ملء الشاشة"; ad.image = "https://apk3rade.mangoad.online/assets/img/mangopdf-lite-6-store-banner.webp"; ad.url = "https://apk3rade.mangoad.online/"; ad.seconds = 5;
    String ei = new String(java.nio.file.Files.readAllBytes(new File("/downloads/4-ext-index-sample-d442e8bc.css").toPath()), "UTF-8");
    List<Ext.Item> exts = Ext.parse(ei); exts.add(exts.get(0)); exts.set(1, Ext.parse(ei.replace("com.comango.reader", "com.comango.ytplus").replace("\"id\":\"reader\"", "\"id\":\"ytplus\"").replace("\"name\":\"Reader\"", "\"name\":\"YouTube Plus\"")).get(0)); // second row: same real sample with the other extension's name (the live index has no published row yet)
    List<Blog.Post> posts = Blog.parseList(new String(java.nio.file.Files.readAllBytes(new File("/downloads/1-blog-index-sample-bef3f018.css").toPath()), "UTF-8"));
    Blog.Post full = Blog.parsePost(new String(java.nio.file.Files.readAllBytes(new File("/downloads/2-blog-post-14-7df118eb.css").toPath()), "UTF-8"));
    Blog.Post types = Blog.parsePost(new String(java.nio.file.Files.readAllBytes(new File("/downloads/3-block-types-sample-31e849b1.css").toPath()), "UTF-8"));
    for (int th = 2; th >= 1; th--) {
      String s = th == 2 ? "d" : "l";
      for (int big = 0; big < 2; big++) {
        org.robolectric.RuntimeEnvironment.setFontScale(big == 1 ? 2.0f : 1.0f); String z = big == 1 ? "200" : "100";
        MainActivity a = open(th, 0); settle(900); a.splash.setAlpha(0); a.shell.removeView(a.splash);
        Net.writeFile(new File(Net.imgDir, Net.hash(ad.image)), Net.readFile(new File("/tmp/adimg.webp")));
        Ext.cache = exts; exts.get(0).icon = "https://fixture.invalid/reader.png"; exts.get(1).icon = "https://fixture.invalid/ytplus.png"; // the real index icons are .svg, which Android cannot decode; the PNGs stand in here
        Net.writeFile(new File(Net.imgDir, Net.hash(exts.get(0).icon)), Net.readFile(new File("/downloads/reader-512-c88205ec.png"))); Net.writeFile(new File(Net.imgDir, Net.hash(exts.get(1).icon)), Net.readFile(new File("/downloads/ytplus-512-f4611093.png")));
        if (big == 0) { HomeScreen hs = (HomeScreen) a.tabs[0]; AdSlot.fill(a, (android.widget.FrameLayout) hs.banner, ad); settle(500); shot(a, "n-" + s + "-banner");
          Interstitial.show(a, ad); settle(1300); shot(a, "n-" + s + "-inter-locked"); ShadowLooper.idleMainLooper(6, java.util.concurrent.TimeUnit.SECONDS); shot(a, "n-" + s + "-inter-open"); a.shell.removeViewAt(a.shell.getChildCount() - 1); }
        a.push(new ExtensionsScreen(exts, false)); settle(700); shot(a, "n-" + s + z + "-ext-nocomango");
        if (big == 0) { a.pop(); a.push(new ExtensionsScreen(exts, true)); settle(700); shot(a, "n-" + s + z + "-ext-installed"); }
        a.push(new BlogScreen(posts)); settle(700); shot(a, "n-" + s + z + "-bloglist");
        a.push(new BlogPostScreen(full)); settle(700); shot(a, "n-" + s + z + "-blogpost"); shot(a, "n-" + s + z + "-blogposttall", 780, 4200); if (big == 0) { a.pop(); a.push(new BlogPostScreen(types)); settle(700); shot(a, "n-" + s + z + "-blogtypes", 780, 2400); }
        if (big == 0) { a.pop(); a.pop(); a.pop(); a.tab(3); settle(700); shot(a, "n-" + s + "-more"); }
      }
    }
    org.robolectric.RuntimeEnvironment.setFontScale(1.0f);
  }
  static final String FIX_INFO = "{\"app\":{\"slug\":\"online.mangoad.mangopdf.gold\",\"name\":\"Mango PDF Gold\",\"icon_url\":\"https://apk3rade.mangoad.online/assets/img/mangopdf-gold-icon.webp\",\"version\":\"1.2.0\"},\"available\":true,\"reason\":\"\",\"price\":{\"amount\":\"150.00\",\"currency\":\"EGP\"},\"logged_in\":true,\"owned\":false,\"request\":%REQ%,\"methods\":[{\"id\":\"vodafone_cash\",\"label\":\"فودافون كاش\",\"account\":\"01000000000\",\"holder\":\"اسم صاحب الحساب\"},{\"id\":\"instapay\",\"label\":\"إنستا باي\",\"account\":\"test@instapay\",\"holder\":\"اسم صاحب الحساب\"}],\"instructions\":\"حوّل المبلغ ثم اكتب رقم العملية وارفع صورة الإيصال.\"}";
  static Acct.Purchase fix(String req, boolean owned) throws Exception {
    org.json.JSONObject o = new org.json.JSONObject(FIX_INFO.replace("%REQ%", req)); o.put("owned", owned); return Acct.purchase(o);
  }
  @Test public void purchase() throws Exception {
    assumeTrue("true".equals(System.getProperty("vis")) || new File("/tmp/vis/RUN").exists());
    for (int th = 2; th >= 1; th--) {
      String s = th == 2 ? "d" : "l";
      MainActivity a = open(th, 0); settle(900); a.splash.setAlpha(0); a.shell.removeView(a.splash);
      AppItem it = Api.app(res("app")); it.premium = true; it.name = "Mango PDF Gold";
      Acct.user = new Acct.User(); Acct.user.id = 1; Acct.user.name = "تجربة";
      DetailScreen ds = new DetailScreen("online.mangoad.mangopdf.gold", it); a.push(ds); settle(600);
      ds.pAsked = true; ds.pi = fix("null", false); ds.render(); settle(400); shot(a, s + "-buy-detail");
      Acct.User keep = Acct.user; Acct.user = null; ds.pi = fix("null", false); ds.pi.methods.clear(); ds.pi.loggedIn = false; ds.render(); settle(300); shot(a, s + "-buy-detail-loggedout"); Acct.user = keep;
      ds.pi = fix("{\"status\":\"pending\"}", false); ds.render(); settle(300); shot(a, s + "-buy-detail-pending");
      ds.pi = fix("null", true); ds.render(); settle(300); shot(a, s + "-buy-detail-owned");
      PurchaseScreen ps = new PurchaseScreen("online.mangoad.mangopdf.gold", "Mango PDF Gold", fix("null", false), null); a.push(ps); settle(500); shot(a, s + "-buy-form-empty");
      ps.method = ps.info.methods.get(0); ps.copied = true; ps.refText = "TX123456789"; File pf = new File("/tmp/proof_test.png");
      ps.picked(android.net.Uri.fromFile(pf)); settle(300); shot(a, s + "-buy-form-filled");
      shot(a, s + "-buy-form-tall", 780, 2900);
      ps.refText = "ab"; ps.paint(); settle(200); shot(a, s + "-buy-form-short");
      ps.refText = "TX123456789"; ps.sending = true; ps.paint(); settle(200); shot(a, s + "-buy-form-sending"); ps.sending = false;
      ps.proof = null; ps.thumb = null; ps.refText = "ab"; ps.submit(); settle(200); shot(a, s + "-buy-form-error");
      ps.proof = Net.readFile(new File("/tmp/proof_test.png"));
      ps.info = fix("{\"status\":\"pending\"}", false); ps.paint(); settle(300); shot(a, s + "-buy-pending");
      ps.info = fix("{\"status\":\"rejected\",\"admin_note\":\"الإيصال غير واضح، ارفع صورة أوضح\"}", false); ps.paint(); settle(300); shot(a, s + "-buy-rejected");
      ps.info = fix("{\"status\":\"approved\"}", true); ps.paint(); settle(300); shot(a, s + "-buy-approved");
      a.stack.clear(); a.tab(0); try { MoreScreen ms = new MoreScreen(); ms.a = a; ms.create(); } catch (Throwable t) { t.printStackTrace(System.out); } a.tabs[3] = a.mk(new MoreScreen()); a.tab(3); settle(600); for (org.robolectric.shadows.ShadowLog.LogItem li : org.robolectric.shadows.ShadowLog.getLogs()) if ("EBEK".equals(li.tag) && li.throwable != null) li.throwable.printStackTrace(System.out); shot(a, s + "-more-purchases");
      PurchasesScreen pu = new PurchasesScreen(); a.push(pu); settle(300);
      pu.owned = new java.util.ArrayList<>(); pu.reqs = new java.util.ArrayList<>(); pu.done = true; pu.paint(); settle(300); shot(a, s + "-purchases-empty");
      pu.owned = new java.util.ArrayList<>(); pu.owned.add(new String[]{"online.mangoad.mangopdf.gold", "Mango PDF Gold", "", ""});
      pu.reqs = new java.util.ArrayList<>(); Acct.Req q = new Acct.Req(); q.status = "rejected"; q.slug = "online.mangoad.mangopdf.gold"; q.name = "Mango PDF Gold"; q.amount = "150.00"; q.currency = "EGP"; q.date = "2026-12-04T04:22:12-05:00"; q.note = "الإيصال غير واضح"; pu.reqs.add(q); Acct.Req q2 = new Acct.Req(); q2.status = "pending"; q2.slug = "online.mangoad.nahw"; q2.name = "نحو الإعدادية"; q2.amount = "75.00"; q2.currency = "EGP"; q2.date = "2026-12-05T09:00:00+02:00"; pu.reqs.add(q2); pu.done = true; pu.paint(); settle(300); shot(a, s + "-purchases");
      a.stack.clear(); Acct.user = null;
    }
  }
  @Test public void multipart() throws Exception {
    assumeTrue("true".equals(System.getProperty("vis")) || new File("/tmp/vis/RUN").exists());
    android.content.Context c = org.robolectric.RuntimeEnvironment.getApplication(); Net.init(c); Net.offline = true;
    final byte[][] got = new byte[1][]; final String[] hdr = new String[2];
    final java.net.ServerSocket ss = new java.net.ServerSocket(0, 1, java.net.InetAddress.getByName("127.0.0.1"));
    Thread th = new Thread(() -> { try (java.net.Socket k = ss.accept()) {
      java.io.InputStream in = k.getInputStream(); java.io.ByteArrayOutputStream h = new java.io.ByteArrayOutputStream(); int st = 0, x;
      while (st < 4 && (x = in.read()) >= 0) { h.write(x); st = (x == '\r' && (st == 0 || st == 2)) || (x == '\n' && (st == 1 || st == 3)) ? st + 1 : (x == '\r' ? 1 : 0); }
      String hs = new String(h.toByteArray(), "ISO-8859-1"); int len = 0;
      for (String l : hs.split("\r\n")) { String lo = l.toLowerCase(); if (lo.startsWith("content-length:")) len = Integer.parseInt(l.substring(15).trim()); if (lo.startsWith("content-type:")) hdr[0] = l.substring(13).trim(); if (lo.startsWith("x-requested-with:")) hdr[1] = l.substring(17).trim(); }
      byte[] b = new byte[len]; int o = 0; while (o < len) { int n = in.read(b, o, len - o); if (n < 0) break; o += n; } got[0] = b;
      byte[] r = "{\"ok\":true}".getBytes(); k.getOutputStream().write(("HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: " + r.length + "\r\nConnection: close\r\n\r\n").getBytes()); k.getOutputStream().write(r); k.getOutputStream().flush();
    } catch (Exception e) { e.printStackTrace(); } });
    th.start();
    byte[] png = Net.readFile(new File("/tmp/proof_test.png"));
    String r = Acct.purchaseSubmitTo("http://127.0.0.1:" + ss.getLocalPort() + "/x", "app.slug", "vodafone_cash", "TX123456789", png, "image/png");
    th.join(5000); ss.close();
    String body = new String(got[0], "ISO-8859-1");
    System.out.println("MP resp=" + r + " ct=" + hdr[0] + " xrw=" + hdr[1] + " bytes=" + got[0].length);
    for (String n : new String[]{"slug", "method", "reference", "proof"}) System.out.println("MP field " + n + " " + body.contains("name=\"" + n + "\""));
    System.out.println("MP png bytes inside=" + (body.contains("\u0089PNG")) + " filename=" + body.contains("filename=\"proof.png\"") + " ctype=" + body.contains("Content-Type: image/png"));
  }
  @Test @Config(sdk = 34, application = App.class, qualifiers = "w320dp-h568dp-xhdpi") public void purchaseSmall() throws Exception {
    assumeTrue("true".equals(System.getProperty("vis")) || new File("/tmp/vis/RUN").exists());
    org.robolectric.RuntimeEnvironment.setFontScale(1.3f);
    MainActivity a = open(2, 0); settle(900); a.splash.setAlpha(0); a.shell.removeView(a.splash);
    Acct.user = new Acct.User(); Acct.user.id = 1; Acct.user.name = "تجربة";
    PurchaseScreen ps = new PurchaseScreen("online.mangoad.mangopdf.gold", "Mango PDF Gold", fix("null", false), null); a.push(ps); settle(500); shot(a, "small-buy-form", 640, 1136);
    ps.copied = true; ps.refText = "TX123456789"; ps.picked(android.net.Uri.fromFile(new File("/tmp/proof_test.png"))); settle(300); shot(a, "small-buy-form-filled", 640, 1136);
    ps.info = fix("{\"status\":\"pending\"}", false); ps.paint(); settle(300); shot(a, "small-buy-pending", 640, 1136);
    Acct.user = null;
  }
  @Test public void liveshape() throws Exception {
    android.content.Context c = org.robolectric.RuntimeEnvironment.getApplication(); Net.init(c);
    String in = "{\"app\":{\"slug\":\"online.mangoad.mangopdf.gold\",\"name\":\"Mango PDF Gold\",\"icon_url\":\"https://apk3rade.mangoad.online/assets/img/mangopdf-gold-icon.webp\",\"version\":\"1.2.0\"},\"available\":true,\"reason\":null,\"price\":{\"amount\":\"50.00\",\"currency\":\"EGP\"},\"logged_in\":true,\"owned\":false,\"request\":null,\"methods\":[{\"id\":\"vodafone_cash\",\"label\":\"فودافون كاش\",\"account\":\"01000916166\",\"holder\":\"Maged mostafa\"}],\"instructions\":null}";
    Acct.Purchase p = Acct.purchase(new org.json.JSONObject(in));
    System.out.println("LS canBuy=" + p.canBuy() + " price=" + Acct.price(p.amount, p.currency) + " methods=" + p.methods.size() + " reason=[" + p.reason + "] instr=[" + p.instructions + "]");
    String rq = "{\"id\":2,\"slug\":\"online.mangoad.mangopdf.gold\",\"name\":\"Mango PDF Gold\",\"amount\":\"50.00\",\"currency\":\"EGP\",\"method\":\"vodafone_cash\",\"reference\":\"X\",\"status\":\"pending\",\"admin_note\":null,\"created_at\":\"2026-12-04T04:22:12-05:00\",\"decided_at\":null}";
    Acct.Req r = Acct.req(new org.json.JSONObject(rq)); System.out.println("LS req status=" + r.status + " note=[" + r.note + "] name=" + r.name);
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
  @Test public void audit() throws Exception {
    assumeTrue("true".equals(System.getProperty("vis")) || new File("/tmp/vis/RUN").exists());
    org.robolectric.RuntimeEnvironment.setFontScale(2.0f);
    for (int th = 2; th >= 1; th--) {
      String s = "a2" + (th == 2 ? "d" : "l");
      MainActivity a = open(th, 0); settle(1200); a.splash.setAlpha(0); a.shell.removeView(a.splash);
      shot(a, s + "-home"); shot(a, s + "-hometall", 780, 3400);
      AppItem it = Api.app(res("app")); a.push(new DetailScreen(it.slug, it)); shot(a, s + "-detail"); shot(a, s + "-detailtall", 780, 3400);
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
    org.robolectric.RuntimeEnvironment.setFontScale(1.0f);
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

  /** Comango house ads, FIXTURE only: creatives from /tmp/vis, URLs invented for layout. */
  @Test public void comango() throws Exception {
    assumeTrue("true".equals(System.getProperty("vis")) || new File("/tmp/vis/RUN").exists());
    String pkg = org.robolectric.RuntimeEnvironment.getApplication().getPackageName();
    String adsUrl = Net.HOME + "app-api.php?a=ads&placement=app_banner&app=" + Api.q(pkg);
    String img = "https://apk3rade.mangoad.online/assets/img/comango-ad-1.png";
    String full = "https://apk3rade.mangoad.online/assets/img/comango-full-1.png";
    String ads = "{\"ads\":[{\"id\":9,\"title\":\"كومانجو\",\"image\":\"" + img + "\",\"url\":\"https://apk3rade.mangoad.online/app/com.mangoad.comango\",\"cta\":\"افتح\",\"active\":true}],\"refresh\":300}";
    for (int th = 2; th >= 1; th--) {
      String s = th == 2 ? "d" : "l";
      android.content.Context c = org.robolectric.RuntimeEnvironment.getApplication(); Net.init(c); Net.offline = true; seed();
      Net.writeFile(new File(Net.apiDir, Net.hash(adsUrl)), ads.getBytes("UTF-8"));
      Net.writeFile(new File(Net.imgDir, Net.hash(img)), Net.readFile(new File("/tmp/vis/comango-banner-1.png")));
      Net.writeFile(new File(Net.imgDir, Net.hash(full)), Net.readFile(new File("/tmp/vis/comango-full-1.png")));
      T.p(c).edit().putInt("theme", th).apply();
      MainActivity a = Robolectric.buildActivity(MainActivity.class).create().start().resume().visible().get();
      a.insetTop = 56; a.insetBot = 56; a.applyInsets(); a.tab(0);
      settle(1200); a.splash.setAlpha(0); a.shell.removeView(a.splash);
      Acct.Ad bannerAd = new Acct.Ad(); bannerAd.id = 9; bannerAd.title = "كومانجو"; bannerAd.image = img; bannerAd.url = "https://apk3rade.mangoad.online/app/com.mangoad.comango";
      AdSlot.fill(a, (android.widget.FrameLayout) ((HomeScreen) a.tabs[0]).banner, bannerAd);
      settle(900); shot(a, s + "-home-comango");
      Acct.Ad ad = new Acct.Ad(); ad.id = 9; ad.title = "كومانجو: يوتيوب بدون إعلانات"; ad.image = full; ad.url = "https://apk3rade.mangoad.online/app/com.mangoad.comango"; ad.seconds = 5; ad.every = 10;
      Interstitial.show(a, ad); settle(1300); shot(a, s + "-inter-comango-open", 780, 1688);
      ShadowLooper.idleMainLooper(6, java.util.concurrent.TimeUnit.SECONDS); shot(a, s + "-inter-comango-close", 780, 1688);
    }
  }
  static android.widget.ScrollView find(android.view.View v) {
    if (v instanceof android.widget.ScrollView) return (android.widget.ScrollView) v;
    if (v instanceof android.view.ViewGroup) {
      android.view.ViewGroup g = (android.view.ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) { android.widget.ScrollView r = find(g.getChildAt(i)); if (r != null) return r; }
    }
    return null;
  }
  /** Advertisers screen, both themes. No network in this harness, so the app list is empty by design. */
  @Test public void advertise() throws Exception {
    assumeTrue("true".equals(System.getProperty("vis")) || new File("/tmp/vis/RUN").exists());
    for (int th = 2; th >= 1; th--) {
      String s = th == 2 ? "d" : "l";
      MainActivity a = open(th, 3);
      settle(600); a.splash.setAlpha(0); a.shell.removeView(a.splash);
      a.tab(3); settle(400); shot(a, s + "-more");
      a.push(new AdvertiseScreen()); settle(700);
      shot(a, s + "-adv");
      shot(a, s + "-adv-tall", 780, 5600);
      android.widget.ScrollView sv = find(a.getWindow().getDecorView());
      AdvertiseScreen sc = (AdvertiseScreen) a.stack.get(a.stack.size() - 1);
      sc.done(); settle(300); shot(a, s + "-adv-done"); shot(a, s + "-adv-done-tall", 780, 5600);
    }
  }

  /** 3.6.4: the one line under the update button when the full size is shown instead of a patch. */
  @Test public void whyLine() throws Exception {
    assumeTrue("true".equals(System.getProperty("vis")) || new File("/tmp/vis/RUN").exists());
    String slug = "com.mangoad.comango";
    String from = "408df3d4c6e6b7c474d9480e0299cd83aed650d34d5b40cd823b91c05c11f99a";
    String to = "8b9208a4beee4cd96f8750c8f1ce64d0721a3a0d2d11487877ae6bb31425d0ce";
    for (int th = 2; th >= 1; th--) {
      String s = th == 2 ? "d" : "l";
      android.content.Context c = org.robolectric.RuntimeEnvironment.getApplication(); Net.init(c); Net.offline = true; seed();
      // a fake install so the page is in the update state and the button has a reason to give
      File dir = new File("/tmp/vis/whybase"); dir.mkdirs();
      File base = new File(dir, "base.apk");
      try (FileOutputStream o = new FileOutputStream(base)) { o.write(new byte[4096]); }
      android.content.pm.ApplicationInfo ai = new android.content.pm.ApplicationInfo();
      ai.packageName = slug; ai.sourceDir = base.getAbsolutePath(); ai.dataDir = dir.getAbsolutePath();
      android.content.pm.PackageInfo pi = new android.content.pm.PackageInfo();
      pi.packageName = slug; pi.versionName = "0.6.0"; pi.versionCode = 14; pi.applicationInfo = ai;
      org.robolectric.Shadows.shadowOf(c.getPackageManager()).installPackage(pi);
      T.p(c).edit().putInt("theme", th).apply();
      T.p(c).edit().remove("apksha_" + slug).apply();
      String delta = ",\"delta\":{\"patch_url\":\"https://example.invalid/p.patch\",\"patch_sha256\":\"9d5b7ff3\",\"from_sha256\":\"" + from + "\",\"to_sha256\":\"" + to + "\",\"patch_size\":1057575,\"full_size\":100163955}";
      String json = "{\"id\":43,\"slug\":\"" + slug + "\",\"name\":\"Comango\",\"package\":\"" + slug + "\",\"version\":\"0.6.4\",\"size\":\"95.5 MB\",\"size_mb\":95.5,\"category\":\"أدوات\",\"short_desc\":\"متصفح عربي\",\"sha256\":\"" + to + "\"" + delta + "}";
      Net.writeFile(new File(Net.apiDir, Net.hash(Api.uApp(slug, 14, ""))), json.getBytes("UTF-8"));
      MainActivity a = Robolectric.buildActivity(MainActivity.class).create().start().resume().visible().get();
      a.insetTop = 56; a.insetBot = 56; a.applyInsets();
      settle(600); a.splash.setAlpha(0); a.shell.removeView(a.splash);
      a.push(new DetailScreen(slug, Api.app(json)));
      settle(2500); shot(a, s + "-why-mismatch");
      // and the same page when the store offers no patch for this app at all
      T.p(c).edit().remove("apksha_" + slug).apply();
      String noDelta = "{\"id\":43,\"slug\":\"" + slug + "\",\"name\":\"Comango\",\"package\":\"" + slug + "\",\"version\":\"0.6.4\",\"size\":\"95.5 MB\",\"size_mb\":95.5,\"category\":\"أدوات\",\"sha256\":\"" + to + "\"}";
      Net.writeFile(new File(Net.apiDir, Net.hash(Api.uApp(slug, 14, ""))), noDelta.getBytes("UTF-8"));
      a.push(new DetailScreen(slug, Api.app(noDelta)));
      settle(2000); shot(a, s + "-why-nopatch");
      // and the same page when the patch really does apply: the size on the button, no reason line
      T.p(c).edit().remove("apksha_" + slug).apply();
      String junk = PatchCore.hex(PatchCore.sha256(base));
      String goodDelta = delta.replace(from, junk);
      String goodJson = json.replace(delta, goodDelta);
      Net.writeFile(new File(Net.apiDir, Net.hash(Api.uApp(slug, 14, ""))), goodJson.getBytes("UTF-8"));
      a.push(new DetailScreen(slug, Api.app(goodJson)));
      settle(2500); shot(a, s + "-why-patch");
    }
  }

  /** 3.7.0: on a paid app the account has not bought, the price sits where the install word sits and there is no download. */
  @Test public void paidPage() throws Exception {
    assumeTrue("true".equals(System.getProperty("vis")) || new File("/tmp/vis/RUN").exists());
    String slug = "com.mangoad.comango";
    String to = "8b9208a4beee4cd96f8750c8f1ce64d0721a3a0d2d11487877ae6bb31425d0ce";
    for (int th = 2; th >= 1; th--) {
      String s = th == 2 ? "d" : "l";
      android.content.Context c = org.robolectric.RuntimeEnvironment.getApplication(); Net.init(c); Net.offline = true; seed();
      T.p(c).edit().putInt("theme", th).apply();
      String json = "{\"id\":43,\"slug\":\"" + slug + "\",\"name\":\"Comango\",\"package\":\"" + slug + "\",\"version\":\"0.6.4\",\"size\":\"95.5 MB\",\"size_mb\":95.5,\"category\":\"أدوات\",\"premium_enabled\":true,\"short_desc\":\"متصفح عربي\",\"sha256\":\"" + to + "\"}";
      Acct.Purchase p = new Acct.Purchase();
      p.slug = slug; p.name = "Comango"; p.available = true; p.loggedIn = true; p.owned = false; p.amount = 15; p.currency = "EGP";
      p.instructions = "حوّل المبلغ على الرقم ثم ارفع الإيصال";
      Acct.Method m = new Acct.Method(); m.id = "vodafone"; m.label = "فودافون كاش"; m.account = "01000000000"; m.holder = "إيبك عربي";
      p.methods.add(m);
      MainActivity a = Robolectric.buildActivity(MainActivity.class).create().start().resume().visible().get();
      a.insetTop = 56; a.insetBot = 56; a.applyInsets();
      settle(600); a.splash.setAlpha(0); a.shell.removeView(a.splash);
      DetailScreen d = new DetailScreen(slug, Api.app(json)); d.pi = p; d.pAsked = true;
      a.push(d);
      settle(1500); shot(a, s + "-paid-locked");
      Acct.Purchase own = new Acct.Purchase();
      own.slug = slug; own.name = "Comango"; own.available = true; own.owned = true; own.amount = 15; own.currency = "EGP";
      DetailScreen d2 = new DetailScreen(slug, Api.app(json)); d2.pi = own; d2.pAsked = true;
      a.push(d2);
      settle(1500); shot(a, s + "-paid-owned");
    }
  }
}
