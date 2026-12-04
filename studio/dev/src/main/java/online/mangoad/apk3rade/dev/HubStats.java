package online.mangoad.apk3rade.dev;

import android.view.View;
import android.widget.*;
import java.util.*;
import online.mangoad.core.*;
import online.mangoad.apk3rade.dev.DevData.*;

/** الإحصاءات inside the hub (spec screen 3): 7/30/سنة segmented, hero with 12 gold bars, KPI card, honest note about the series start. */
final class HubStats extends DScreen {
  final App app; LinearLayout body; Stats st; boolean err; String errMsg; int period = 1;
  static final String[] PL = {"7 أيام", "30 يوماً", "سنة"}, PK = {"7d", "30d", "365d"};
  static final String SERIES_START = "2026-12-03";
  HubStats(App x) { app = x; }
  @Override View create() {
    LinearLayout page = U.col(a); page.setBackgroundColor(DT.bg);
    LinearLayout seg = U.row(a); seg.setBackground(V.bgd(a, DT.elev, 12, 0)); seg.setPadding(T.dp(a, 3), T.dp(a, 3), T.dp(a, 3), T.dp(a, 3));
    for (int i = 0; i < 3; i++) {
      final int k = i; TextView t = U.tvc(a, PL[i], 14, k == period ? DT.text : DT.muted, 600); t.setGravity(android.view.Gravity.CENTER); t.setMinHeight(T.dp(a, 38));
      if (k == period) t.setBackground(V.bgd(a, DT.surface, 10, DT.line));
      t.setOnClickListener(v -> { period = k; st = null; rebuildSeg(seg); render(); load(); }); U.press(t);
      seg.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    }
    LinearLayout segWrap = U.col(a); segWrap.setPadding(T.dp(a, 16), T.dp(a, 14), T.dp(a, 16), 0); segWrap.addView(seg); page.addView(segWrap);
    ScrollView sv = new ScrollView(a); body = U.col(a); body.setPadding(0, 0, 0, T.dp(a, 24)); sv.addView(body); page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    render(); load();
    return page;
  }
  void rebuildSeg(LinearLayout seg) {
    for (int i = 0; i < 3; i++) { TextView t = (TextView) seg.getChildAt(i); boolean on = i == period; t.setTextColor(on ? DT.text : DT.muted); t.setBackground(on ? V.bgd(a, DT.surface, 10, DT.line) : null); }
  }
  void load() {
    if (app == null) return; final App x = app;
    Net.async(() -> DevData.api.stats(x.pkg, PK[period]), new Net.Cb<Stats>() { public void ok(Stats s) { st = s; err = false; render(); } public void fail(String e) { err = true; errMsg = e; render(); } });
  }
  void render() {
    if (body == null) return; body.removeAllViews();
    if (st == null) { body.addView(err ? U.state(a, R.drawable.ic_wifi_off, true, "تعذّر تحميل الإحصاءات", errMsg, "إعادة المحاولة", () -> { err = false; render(); load(); }, null, null) : V.tv(a, "جارٍ التحميل", 14, DT.muted, 400), lpm(32)); return; }
    // hero: downloads + bars
    FrameLayout hero = V.hero(a); LinearLayout hc = U.col(a); hero.addView(hc);
    LinearLayout cap = U.row(a); cap.addView(V.tv(a, "التنزيلات · " + PL[period], 13, DT.muted, 500), new LinearLayout.LayoutParams(0, -2, 1));
    hc.addView(cap);
    hc.addView(V.tv(a, V.n(st.downloadsInPeriod), 40, DT.ink, 700, 44), U.lpm(-2, -2, 2));
    int days = period == 0 ? 7 : period == 1 ? 12 : 12; // bars shown per spec (12 gold bars)
    int n = st.daily.size(); int[] v = new int[days]; boolean[] has = new boolean[days]; String[] lb = new String[days];
    for (int i = 0; i < days; i++) { int src = n - 1 - i; if (src < 0) { lb[i] = ""; continue; } Day d = st.daily.get(src); v[i] = d.downloads; has[i] = d.date.compareTo(SERIES_START) >= 0; lb[i] = d.date.substring(8, 10).replaceFirst("^0", ""); }
    boolean anyData = false; for (boolean h : has) anyData |= h;
    if (!anyData) {
      FrameLayout empty = new FrameLayout(a); android.graphics.drawable.GradientDrawable g = V.bgd(a, DT.elev, 14, 0); g.setStroke(T.dp(a, 1.5f), DT.line, T.dp(a, 6), T.dp(a, 4)); empty.setBackground(g);
      TextView t = V.tv(a, "لا توجد بيانات كافية للرسم بعد. تظهر الأعمدة بعد أول يوم كامل من التسجيل.", 13, DT.muted, 500, 20); t.setGravity(android.view.Gravity.CENTER); t.setPadding(T.dp(a, 20), 0, T.dp(a, 20), 0);
      empty.addView(t, new FrameLayout.LayoutParams(-1, -1)); hc.addView(empty, U.lpm(-1, T.dp(a, 160), 10));
    } else hc.addView(new V.Bars(a, v, has, lb), U.lpm(-1, T.dp(a, 160), 10));
    body.addView(hero, lpm(14));
    // KPI card
    LinearLayout card = U.row(a); card.setBackground(V.bgd(a, DT.surface, 16, DT.line)); card.setPadding(0, T.dp(a, 14), 0, T.dp(a, 14));
    card.addView(kpi(V.n(compact(st.viewsInPeriod)), "مشاهدات"), new LinearLayout.LayoutParams(0, -2, 1));
    card.addView(kpi(st.ratingCount == 0 ? "-" : V.n(String.format(Locale.US, "%.1f", st.rating)), "التقييم"), new LinearLayout.LayoutParams(0, -2, 1));
    card.addView(kpi(V.n(st.ratingCount), "مراجعات"), new LinearLayout.LayoutParams(0, -2, 1));
    body.addView(card, lpm(12));
    body.addView(V.note(a, "بدأ تسجيل الإحصاءات اليومية في 3 ديسمبر 2026. الأيام السابقة ليست صفراً، بل لم تُسجّل بعد، وإجمالي التنزيلات رقم حقيقي.", false), lpm(12));
  }
  static String compact(long v) { return v >= 1000 ? String.format(Locale.US, "%.1f", v / 1000.0).replaceAll("\\.0$", "") + " ألف" : String.valueOf(v); }
  View kpi(String v, String label) {
    LinearLayout c = U.col(a); c.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
    c.addView(V.tv(a, v, 17, DT.ink, 700, 22)); c.addView(V.tv(a, label, 13, DT.muted, 500, 18)); return c;
  }
  LinearLayout.LayoutParams lpm(int top) { LinearLayout.LayoutParams p = U.lpm(-1, -2, top); p.leftMargin = T.dp(a, 16); p.rightMargin = T.dp(a, 16); return p; }
}
