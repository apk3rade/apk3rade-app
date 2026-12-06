package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

/** One place for what the download / install / open button does, used by rows and the detail screen. */
final class Act {
  static final int GET = 0, UPDATE = 1, RUNNING = 2, INSTALL = 3, OPEN = 4, RESUME = 5;
  /** Installed version name, or null when not installed or not visible to us (no package-list permission). */
  static final java.util.HashMap<String, Object[]> seen = new java.util.HashMap<>(); // pkg -> {version or null, time}
  static String installed(MainActivity a, String pkg) {
    long now = System.currentTimeMillis(); Object[] c = seen.get(pkg);
    if (c != null && now - (Long) c[1] < 5000) return (String) c[0];
    String v = null;
    try { v = a.getPackageManager().getPackageInfo(pkg, 0).versionName; } catch (Throwable t) { }
    seen.put(pkg, new Object[]{v, now}); return v;
  }
  static boolean direct(AppItem it) { return it != null && !it.apk.isEmpty() && Dl.trusted(Net.abs(it.apk)); }
  static int state(MainActivity a, AppItem it) {
    Dl.load(a); Dl.Rec r = Dl.byApp(it.slug, it.version);
    if (r != null && r.state == Dl.DONE && Dl.file(a, r).exists()) { String iv = installed(a, it.pkg); return iv != null && !Dl.newer(it.version, iv) ? OPEN : INSTALL; }
    if (r != null && (r.state == Dl.RUNNING || r.state == Dl.QUEUED)) return RUNNING;
    if (r != null && r.state != Dl.DONE) return RESUME;
    String iv = installed(a, it.pkg);
    if (iv != null) return Dl.newer(it.version, iv) ? UPDATE : OPEN;
    return GET;
  }
  static String label(int s, int pct) {
    switch (s) { case UPDATE: return "تحديث"; case RUNNING: return pct > 0 ? "جارٍ التنزيل " + pct + "%" : "جارٍ التنزيل"; case INSTALL: return "تثبيت"; case OPEN: return "فتح"; case RESUME: return "استئناف"; default: return "تحميل"; }
  }
  static int pct(MainActivity a, AppItem it) { Dl.Rec r = Dl.byApp(it.slug, it.version); return r != null && r.total > 0 ? (int) (r.done * 100 / r.total) : 0; }
  /** "تحديث 1.1 ميجا بدل 95.5 ميجا" when the store offers a patch we can still use, else the full size. */
  static String updateLabel(MainActivity a, AppItem it) {
    if (it == null) return "تحديث";
    Delta.Info d = Delta.info(a, it);
    if (d != null && Delta.base(a, d.fromSha, it.pkg, false) != null) return "تحديث " + Delta.sizes(d);
    String sz = Fmt.size(it);
    return "تحديث" + (sz.isEmpty() ? "" : " · " + sz);
  }
  static final java.util.Set<String> preparing = java.util.Collections.synchronizedSet(new java.util.LinkedHashSet<String>());
  static void click(MainActivity a, AppItem it, Runnable refresh) { click(a, it, refresh, null); }
  static void click(MainActivity a, AppItem it, Runnable refresh, DetailScreen host) {
    try {
      int s = state(a, it); Dl.Rec r = Dl.byApp(it.slug, it.version);
      // a paid app is never downloaded before the account owns it: the page offers the buy action instead
      if (it.premium && !Acct.owned(it.slug)) {
        if (!onDetail(a, it.slug)) { try { a.push(new DetailScreen(it.slug, it)); } catch (Throwable t) { } }
        else Toast.makeText(a, "التطبيق ده محتاج شراء الأول", Toast.LENGTH_SHORT).show();
        return;
      }
      if (s == OPEN) { Intent i = a.getPackageManager().getLaunchIntentForPackage(it.pkg); if (i != null) { a.startActivity(i); return; } Toast.makeText(a, "مثبت على جهازك، لكن لا يمكن فتحه من هنا", Toast.LENGTH_SHORT).show(); return; }
      if (s == INSTALL && r != null) { Installer.install(a, r); return; }
      if (s == RUNNING || preparing.contains(it.slug)) return;
      if (direct(it)) { start(a, it, refresh); return; }
      prepare(a, it, refresh, host);
    } catch (Throwable t) { android.util.Log.w("EBEK", "act", t); Toast.makeText(a, "تعذر بدء التنزيل", Toast.LENGTH_SHORT).show(); }
  }
  static void start(MainActivity a, AppItem it, Runnable refresh) {
    Dl.enqueue(a, it); a.askNotifPermission(); if (refresh != null) refresh.run();
    Toast.makeText(a, "بدأ التنزيل", Toast.LENGTH_SHORT).show();
  }
  /**
   * The listing carries no file URL of its own: ask the store's download route for one (that is the route
   * the site counts), then download the file it hands back. Member-only editions stop here with a clear message.
   */
  static void prepare(final MainActivity a, final AppItem it, final Runnable refresh) { prepare(a, it, refresh, null); }
  /**
   * Ask the store's own app endpoint for the download: it answers with the file URL and the wait the site
   * wants before the link is used, so the countdown the user sees is the store's, not one the app invented.
   */
  static void prepare(final MainActivity a, final AppItem it, final Runnable refresh, final DetailScreen host) {
    preparing.add(it.slug);
    if (refresh != null) refresh.run();
    Net.async(() -> { try { return Acct.dl(it.slug); } catch (Acct.Err e) { throw new RuntimeException(e.code); } }, new Net.Cb<Acct.Dl>() {
      public void ok(Acct.Dl d) {
        if (d != null && d.member) {
          preparing.remove(it.slug); it.premium = true; Store.markPremiumOnly(it.slug);
          Toast.makeText(a, "النسخة دي لأعضاء العضوية. سجّل الدخول بحساب عضو أو اشترك الأول", Toast.LENGTH_LONG).show();
          if (!onDetail(a, it.slug)) { try { a.push(new DetailScreen(it.slug, it)); } catch (Throwable t) { } }
          if (refresh != null) refresh.run();
          return;
        }
        if (d == null) { legacy(a, it, refresh); return; } // the store has not answered a=dl yet: walk the download page instead
        final String url = d.url;
        if (d.wait > 0 && host != null) {
          host.countdown(d.wait, () -> { preparing.remove(it.slug); Dl.enqueueAt(a, it, url); a.askNotifPermission(); Toast.makeText(a, "بدأ التنزيل", Toast.LENGTH_SHORT).show(); if (refresh != null) refresh.run(); });
          return;
        }
        preparing.remove(it.slug);
        Dl.enqueueAt(a, it, url); a.askNotifPermission();
        Toast.makeText(a, "بدأ التنزيل", Toast.LENGTH_SHORT).show();
        if (refresh != null) refresh.run();
      }
      public void fail(String e) {
        preparing.remove(it.slug);
        if (refresh != null) refresh.run();
        if ("login_required".equals(e)) {
          Toast.makeText(a, Acct.ar("login_required"), Toast.LENGTH_LONG).show();
          a.push(new AuthScreen(false, () -> { if (refresh != null) refresh.run(); }));
        } else if ("membership_required".equals(e)) {
          Toast.makeText(a, Acct.ar("membership_required"), Toast.LENGTH_LONG).show();
        } else if ("not_found".equals(e)) {
          Toast.makeText(a, Acct.ar("not_found"), Toast.LENGTH_LONG).show();
        } else {
          legacy(a, it, refresh);
        }
      }
    });
  }
  /** The page walk that shipped in 3.2.0, kept as the fallback while the store endpoint is being added. */
  static void legacy(final MainActivity a, final AppItem it, final Runnable refresh) {
    preparing.add(it.slug);
    if (refresh != null) refresh.run();
    Toast.makeText(a, "بنجهّز رابط التحميل…", Toast.LENGTH_SHORT).show();
    Net.async(() -> Store.resolve(it.slug, it.dlPage), new Net.Cb<Store.Result>() {
      public void ok(Store.Result r) {
        preparing.remove(it.slug);
        if (r.status == Store.OK && Dl.trusted(r.url)) {
          Dl.enqueueAt(a, it, r.url); a.askNotifPermission();
          Toast.makeText(a, "بدأ التنزيل", Toast.LENGTH_SHORT).show();
        } else if (r.status == Store.MEMBER) {
          it.premium = true; Store.markPremiumOnly(it.slug);
          Toast.makeText(a, "النسخة دي لأعضاء العضوية. سجّل الدخول بحساب عضو أو اشترك الأول", Toast.LENGTH_LONG).show();
          if (!onDetail(a, it.slug)) { try { a.push(new DetailScreen(it.slug, it)); } catch (Throwable t) { } }
        } else if (r.status == Store.GONE) {
          Toast.makeText(a, "التطبيق غير متاح حالياً على المتجر", Toast.LENGTH_LONG).show();
        } else {
          handoff(a, it);
        }
        if (refresh != null) refresh.run();
      }
      public void fail(String e) {
        preparing.remove(it.slug);
        if (refresh != null) refresh.run();
        handoff(a, it);
      }
    });
  }
  /**
   * One tap on a paid app: the store's payment page in the browser, then we keep asking the store
   * until the account owns the app. The buy action exists only because the app cannot be downloaded yet.
   */
  static void pay(final MainActivity a, final AppItem it, final Runnable started, final Runnable unavailable) {
    Net.async(() -> { try { return Acct.payStart(it.slug); } catch (Acct.Err e) { throw new RuntimeException(e.code); } }, new Net.Cb<Acct.PayLink>() {
      public void ok(Acct.PayLink l) {
        try {
          Intent i = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(l.url));
          i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
          a.startActivity(i);
        } catch (Exception e) {
          Toast.makeText(a, "مفيش متصفح على الجهاز", Toast.LENGTH_LONG).show();
          if (unavailable != null) unavailable.run();
          return;
        }
        if (started != null) started.run();
      }
      public void fail(String e) {
        if ("login_required".equals(e)) {
          Toast.makeText(a, Acct.ar("login_required"), Toast.LENGTH_LONG).show();
          a.push(new AuthScreen(false, unavailable));
          return;
        }
        if (unavailable != null) unavailable.run(); // no gateway yet: the manual transfer screen still works
      }
    });
  }

  /** Ask the store whether the account owns the app yet; keeps asking for about three minutes. */
  static void waitForOwned(final MainActivity a, final String slug, final int tries, final Runnable done) {
    if (tries <= 0) return;
    Net.async(() -> { try { return Acct.purchaseInfo(slug); } catch (Acct.Err e) { throw new RuntimeException(e.code); } }, new Net.Cb<Acct.Purchase>() {
      public void ok(Acct.Purchase p) {
        if (p != null && p.owned) { if (done != null) done.run(); return; }
        Net.main.postDelayed(() -> waitForOwned(a, slug, tries - 1, done), 3000);
      }
      public void fail(String e) { Net.main.postDelayed(() -> waitForOwned(a, slug, tries - 1, done), 4000); }
    });
  }

  static boolean onDetail(MainActivity a, String slug) {
    if (a.stack.isEmpty()) return false;
    Screen s = a.stack.get(a.stack.size() - 1);
    return s instanceof DetailScreen && slug.equals(((DetailScreen) s).slug);
  }
  /** No direct file from the store's own hosts: open the store download page. */
  static void handoff(MainActivity a, AppItem it) {
    String u = !it.dlPage.isEmpty() ? it.dlPage : Net.HOME + "download/" + it.slug;
    Toast.makeText(a, "نفتح صفحة التحميل، انتظر العداد ثم يبدأ التنزيل", Toast.LENGTH_LONG).show();
    try { a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u))); }
    catch (Throwable e) { a.push(new WebScreen(it.name, u)); }
  }
}
