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
  @Test public void screensBuildWithRealData() throws Exception {
    MainActivity a = Robolectric.buildActivity(MainActivity.class).create().start().resume().visible().get();
    assertFalse(a.fatalShown);
    AppItem d = Api.app(res("app"));
    DetailScreen ds = new DetailScreen(d.slug, d); a.push(ds); ShadowLooper.idleMainLooper();
    a.push(new ViewerScreen(d.shots, 2)); ShadowLooper.idleMainLooper(); a.push(new NotifScreen()); ShadowLooper.idleMainLooper();
    long t0 = System.nanoTime();
    List<AppItem> l = Api.apps(res("list")); List<AppItem> many = new ArrayList<>(); for (int i = 0; i < 50; i++) many.addAll(l);
    for (AppItem it : many) { Cards.Row r = new Cards.Row(a); r.bind(a, it); }
    long ms = (System.nanoTime() - t0) / 1000000;
    System.out.println("PERF bind+create " + many.size() + " rows: " + ms + " ms");
    assertTrue("row creation too slow: " + ms, ms < 8000);
  }
}
