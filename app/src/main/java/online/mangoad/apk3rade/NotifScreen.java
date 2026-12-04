package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.view.View;
import android.widget.*;
import java.util.*;

/** الإشعارات: تحديثات متاحة للتطبيقات التي نزّلتها من هنا، وتطبيقات جديدة. */
final class NotifScreen extends Screen {
  LinearLayout body; List<AppItem> updates = new ArrayList<>(), fresh = new ArrayList<>(); boolean u1, f1, bad;
  @Override View create() {
    LinearLayout page = U.col(a); page.setBackgroundColor(T.bg);
    page.addView(U.appBar(a, "الإشعارات", () -> a.pop(), 0, null));
    ScrollView sv = new ScrollView(a); body = U.col(a); sv.addView(body); page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    render();
    final Set<String> own = new LinkedHashSet<>(); final Map<String, String> have = new HashMap<>();
    List<Dl.Rec> snapshot; synchronized (Dl.class) { snapshot = new ArrayList<>(Dl.recs); }
    for (Dl.Rec r : snapshot) if (r.pkg != null && !r.pkg.isEmpty() && r.state == Dl.DONE) { own.add(r.pkg); have.put(r.pkg, r.ver); }
    if (own.isEmpty()) u1 = true; else
    Net.async(() -> { String u = Api.uUpdates(own); return Api.apps(Api.MOCK ? Api.mock(u) : Net.getString(u)); }, new Net.Cb<List<AppItem>>() {
      public void ok(List<AppItem> l) { for (AppItem it : l) if (have.containsKey(it.pkg) && Dl.newer(it.version, have.get(it.pkg))) updates.add(it); u1 = true; render(); }
      public void fail(String e) { u1 = true; bad = true; render(); }
    });
    Net.async(() -> { String u = Api.uList(1, "", "new"); return Api.apps(Api.MOCK ? Api.mock(u) : Net.getString(u)); }, new Net.Cb<List<AppItem>>() {
      public void ok(List<AppItem> l) { for (AppItem it : l) if (it.isNew && fresh.size() < 10) fresh.add(it); f1 = true; render(); }
      public void fail(String e) { f1 = true; bad = true; render(); }
    });
    return page;
  }
  void render() {
    body.removeAllViews();
    if (!(u1 && f1)) { body.addView(U.tv(a, "جارٍ التحميل", 14, T.muted, 400), U.lpm(-2, -2, 40)); return; }
    if (updates.isEmpty() && fresh.isEmpty()) {
      body.addView(U.state(a, R.drawable.ic_bell, bad, bad ? "لا يوجد اتصال بالإنترنت" : "لا إشعارات الآن", bad ? "تحقق من الاتصال ثم أعد المحاولة" : "سنخبرك عند توفر تحديثات أو تطبيقات جديدة", null, null, null, null), U.lp(-1, -2));
      return;
    }
    section("تحديثات متاحة", updates); section("تطبيقات جديدة", fresh);
  }
  void section(String t, List<AppItem> l) {
    if (l.isEmpty()) return;
    TextView h = U.tv(a, t, 13, T.muted, 500, 18); h.setPadding(T.dp(a, 20), 0, T.dp(a, 20), T.dp(a, 4)); body.addView(h, U.lpm(-2, -2, 16));
    for (AppItem it : l) { Cards.Row r = new Cards.Row(a); r.bind(a, it); body.addView(r, new LinearLayout.LayoutParams(-1, -2)); }
  }
}
