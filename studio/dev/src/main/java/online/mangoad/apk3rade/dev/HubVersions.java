package online.mangoad.apk3rade.dev;

import android.view.View;
import android.widget.*;
import java.util.*;
import online.mangoad.core.*;
import online.mangoad.apk3rade.dev.DevData.*;

/** الإصدارات (spec screen 5): upload action + full version list with status. No 24-hour promise anywhere. */
final class HubVersions extends DScreen {
  final App app; LinearLayout body; boolean loaded;
  HubVersions(App x) { app = x; }
  @Override View create() {
    LinearLayout page = U.col(a); page.setBackgroundColor(DT.bg);
    LinearLayout top = U.col(a); top.setPadding(T.dp(a, 16), T.dp(a, 14), T.dp(a, 16), 0);
    top.addView(V.goldBtn(a, "رفع إصدار جديد ↑", v -> a.push(new UploadScreen(app))), U.lp(-1, T.dp(a, 52)));
    page.addView(top);
    ScrollView sv = new ScrollView(a); body = U.col(a); body.setPadding(0, 0, 0, T.dp(a, 24)); sv.addView(body); page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    render();
    if (!app.detailed) Net.async(() -> DevData.api.app(app.pkg), new Net.Cb<App>() { public void ok(App d) { app.versions = d.versions; app.detailed = true; render(); } public void fail(String e) { render(); } });
    return page;
  }
  @Override void onShow() { if (loaded) Net.async(() -> DevData.api.app(app.pkg), new Net.Cb<App>() { public void ok(App d) { app.versions = d.versions; app.version = d.version; app.detailed = true; render(); } public void fail(String e) { } }); loaded = true; }
  void render() {
    if (body == null) return; body.removeAllViews();
    body.addView(V.sectionHead(a, "كل الإصدارات", null, null), U.lpm(-1, -2, 6));
    if (!app.detailed) { body.addView(V.tv(a, "جارٍ التحميل", 14, DT.muted, 400), lpm(8)); for (int i = 0; i < 3; i++) body.addView(skeletonRow()); return; }
    if (app.versions.isEmpty()) { body.addView(V.tv(a, "لا توجد إصدارات مسجّلة بعد.", 14, DT.muted, 400), lpm(8)); }
    for (Ver v : app.versions) body.addView(row(v));
    body.addView(V.note(a, "الإصدار المنشور لا يُحذف. الإصدار الجديد يستبدله بعد الموافقة.", false), lpm(14));
  }
  /** Skeleton in the exact shape of a version row so the layout holds while the list loads. */
  View skeletonRow() {
    LinearLayout r = U.row(a); r.setPadding(T.dp(a, 16), T.dp(a, 10), T.dp(a, 16), T.dp(a, 10));
    View tile = new View(a); tile.setBackground(V.bgd(a, DT.sk1, 12, 0)); r.addView(tile, new LinearLayout.LayoutParams(T.dp(a, 40), T.dp(a, 40)));
    LinearLayout m = U.col(a); m.setPadding(T.dp(a, 12), 0, 0, 0);
    View l1 = new View(a); l1.setBackground(V.bgd(a, DT.sk2, 8, 0)); m.addView(l1, new LinearLayout.LayoutParams(T.dp(a, 120), T.dp(a, 14)));
    View l2 = new View(a); l2.setBackground(V.bgd(a, DT.sk1, 8, 0)); LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(T.dp(a, 180), T.dp(a, 12)); p.topMargin = T.dp(a, 8); m.addView(l2, p);
    r.addView(m, new LinearLayout.LayoutParams(0, -2, 1));
    return r;
  }
  View row(Ver v) {
    LinearLayout r = U.row(a); r.setPadding(T.dp(a, 16), T.dp(a, 10), T.dp(a, 16), T.dp(a, 10));
    FrameLayout tile = new FrameLayout(a); tile.setBackground(V.bgd(a, v.current ? DT.okT : DT.elev, 12, 0));
    tile.addView(U.icon(a, v.current ? R.drawable.ic_check : R.drawable.ic_file, v.current ? DT.ok : DT.muted, 20), new FrameLayout.LayoutParams(T.dp(a, 20), T.dp(a, 20), android.view.Gravity.CENTER));
    r.addView(tile, new LinearLayout.LayoutParams(T.dp(a, 40), T.dp(a, 40)));
    LinearLayout m = U.col(a); m.setPadding(T.dp(a, 12), 0, T.dp(a, 12), 0);
    m.addView(V.tv(a, "الإصدار " + V.n(v.version), 15, DT.text, 700, 22));
    String meta = v.date + (v.sizeMb > 0 ? " · " + V.n(String.format(Locale.US, "%.1f", v.sizeMb)) + " ميجا" : "");
    m.addView(V.tv(a, meta, 13, DT.muted, 500, 18));
    r.addView(m, new LinearLayout.LayoutParams(0, -2, 1));
    if (v.current) r.addView(V.pill(a, "الحالي", DT.ok, DT.okT));
    else if (!v.status.isEmpty() && !"published".equals(v.status)) r.addView(V.pill(a, "قيد المراجعة", DT.pend, DT.pendT));
    View line = new View(a); line.setBackgroundColor(DT.line);
    LinearLayout wrap = U.col(a); wrap.addView(r); LinearLayout.LayoutParams lp = U.lp(-1, 1); lp.leftMargin = T.dp(a, 16); lp.rightMargin = T.dp(a, 16); wrap.addView(line, lp);
    return wrap;
  }
  LinearLayout.LayoutParams lpm(int top) { LinearLayout.LayoutParams p = U.lpm(-1, -2, top); p.leftMargin = T.dp(a, 16); p.rightMargin = T.dp(a, 16); return p; }
}
