package online.mangoad.apk3rade;

import online.mangoad.core.*;

import static org.junit.Assert.*;
import android.view.View;
import java.io.InputStream;
import java.util.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = App.class)
public class RealDataTest {
  static String res(String n) throws Exception { try (InputStream in = RealDataTest.class.getResourceAsStream("/" + n + ".json")) { return new String(in.readAllBytes(), "UTF-8"); } }

  @Test public void parsesRealResponses() throws Exception {
    List<AppItem> l = Api.apps(res("list")); assertFalse(l.isEmpty());
    for (AppItem a : l) { assertFalse(a.name.isEmpty()); assertEquals(a.pkg, a.slug); assertFalse(a.icon.isEmpty()); }
    AppItem d = Api.app(res("app")); assertEquals("com.mrtl.app", d.slug); assertEquals(5, d.shots.size()); assertFalse(d.desc.isEmpty()); assertFalse(d.devUrl.isEmpty());
    assertFalse("third-party host must not be trusted", Dl.trusted(d.apk));
    assertFalse(Api.cats(res("cats")).isEmpty());
    assertFalse(Api.apps(res("search")).isEmpty());
    List<AppItem> f = Api.apps(res("feed")); assertEquals(13, f.size()); for (AppItem a : f) { assertFalse(a.name.isEmpty()); assertEquals(a.pkg, a.slug); }
    Map<String, String> u = Api.versions(res("updates")); assertEquals("1.0", u.get("com.mrtl.app"));
    assertTrue(Dl.newer("2.0", "1.9")); assertFalse(Dl.newer("1.0", "1.0")); assertTrue(Dl.newer("1.0.10", "1.0.9"));
    assertTrue(Dl.trusted("https://apk3rade.mangoad.online/x.apk")); assertTrue(Dl.trusted("https://abc.supabase.co/storage/x.apk"));
    assertTrue("store release host must be trusted", Dl.trusted("https://github.com/apk3rade/apk3rade-releases/releases/download/mangoftp-v1.0.0/mangoftp_v1.0.0.apk"));
    assertTrue("own app update host must be trusted", Dl.trusted("https://github.com/apk3rade/apk3rade-app/releases/download/v3.1.0/ebek-arabi-3.1.0.apk"));
    assertFalse("github at large must not be trusted", Dl.trusted("https://github.com/other/repo/releases/download/x/y.apk"));
    assertFalse(Dl.trusted("https://github.com/apk3rade/apk3rade-releases/blob/main/x.apk"));
  }
  @Test public void storeRouteAndMembers() {
    String page = "<a class=\"dl-btn\" href=\"download/x?go=1&amp;ver_id=0&amp;token=abc123\" target=\"silentApkDownloadFrame\">تحميل</a>";
    assertEquals("go=1&ver_id=0&token=abc123", Store.goLink(page));
    assertEquals("", Store.goLink("<html><body>no link</body></html>"));
    assertEquals("", Store.goLink(null));
    String home = "<div class=\"mbr\" id=\"members-apps\"><section aria-label=\"تطبيقات الأعضاء\">"
        + "<a class=\"mbr-card\" href=\"app/online.mangoad.mangopdf.gold\"><div class=\"mbr-top\">"
        + "<img src=\"https://apk3rade.mangoad.online/assets/img/mangopdf-icon.webp\" alt=\"x\" width=\"52\">"
        + "<div><div class=\"mbr-nm\">Mango PDF Gold</div><div class=\"mbr-dv\">Mangoad · <bdi dir=\"ltr\">17.16</bdi> م.ب</div></div></div>"
        + "<span class=\"mbr-tier\">تتطلب العضوية الذهبية</span></a></section></div>";
    List<String[]> m = Store.parseMembers(home);
    assertEquals(1, m.size());
    assertEquals("online.mangoad.mangopdf.gold", m.get(0)[0]);
    assertEquals("Mango PDF Gold", m.get(0)[1]);
    assertEquals("تتطلب العضوية الذهبية", m.get(0)[2]);
    assertEquals("17.16", m.get(0)[3]);
    assertTrue(Store.memberApp("online.mangoad.mangopdf.gold"));
    assertFalse(Store.memberApp("com.apk3rde.app"));
    assertFalse("listing a member edition is not the same as having no free file", Store.premiumOnly("online.mangoad.mangopdf.gold"));
    Store.markPremiumOnly("online.mangoad.mangopdf.gold");
    assertTrue(Store.premiumOnly("online.mangoad.mangopdf.gold"));
    Store.clearMembers();
    assertFalse(Store.memberApp("online.mangoad.mangopdf.gold"));
    assertFalse(Store.premiumOnly("online.mangoad.mangopdf.gold"));
    assertEquals("9 تنزيل", Fmt.downloads("9"));
    assertEquals("1.2 ألف تنزيل", Fmt.downloads("1200"));
    assertEquals("", Fmt.downloads("0"));
    assertEquals("", Fmt.downloads(""));
  }
  @Test public void screensBuildWithRealData() throws Exception {
    MainActivity a = Robolectric.buildActivity(MainActivity.class).create().start().resume().visible().get();
    assertFalse(a.fatalShown);
    AppItem d = Api.app(res("app"));
    DetailScreen ds = new DetailScreen(d.slug, d); a.push(ds); ShadowLooper.idleMainLooper();
    Cards.memberCard(a, new String[]{"online.mangoad.mangopdf.gold", "Mango PDF Gold", "تتطلب العضوية الذهبية", "17.16", ""});
    AppItem paid = Api.app(res("app")); paid.premium = true;
    a.push(new DetailScreen(paid.slug, paid)); ShadowLooper.idleMainLooper();
    a.push(new ViewerScreen(d.shots, 2)); ShadowLooper.idleMainLooper(); a.push(new NotifScreen()); ShadowLooper.idleMainLooper();
    long t0 = System.nanoTime();
    List<AppItem> l = Api.apps(res("list")); List<AppItem> many = new ArrayList<>(); for (int i = 0; i < 50; i++) many.addAll(l);
    for (AppItem it : many) { Cards.Row r = new Cards.Row(a); r.bind(a, it); }
    long ms = (System.nanoTime() - t0) / 1000000;
    System.out.println("PERF bind+create " + many.size() + " rows: " + ms + " ms");
    assertTrue("row creation too slow: " + ms, ms < 8000);
  }
}
