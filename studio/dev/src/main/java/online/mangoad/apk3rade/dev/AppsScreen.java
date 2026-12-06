package online.mangoad.apk3rade.dev;

import android.content.Intent;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.*;
import online.mangoad.core.*;
import online.mangoad.apk3rade.dev.DevData.*;

/** تطبيقاتي: all apps + global 30-day hero (spec screen 1) with loading / empty / error states. */
final class AppsScreen extends DScreen {
  LinearLayout body; List<App> apps; int unanswered = -1; long d30 = -1; float[] spark; boolean err; String errMsg;
  /** Set by the app-create screen: reload once when this tab comes back into view. */
  boolean stale;
  @Override void onShow() { if (stale) { stale = false; apps = null; err = false; d30 = -1; spark = null; unanswered = -1; render(); retry(); } }
  @Override View create() {
    LinearLayout page = U.col(a); page.setBackgroundColor(DT.bg);
    LinearLayout head = U.row(a); head.setPadding(T.dp(a, 16), T.dp(a, 14), T.dp(a, 16), T.dp(a, 6));
    TextView title = V.tv(a, "تطبيقاتي", 24, DT.text, 700, 30); head.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
    TextView plus = U.tvc(a, "+", 24, DT.text, 400); plus.setGravity(Gravity.CENTER); plus.setBackground(V.bgd(a, DT.surface, 14, DT.line));
    plus.setOnClickListener(v -> a.push(new NewAppScreen())); U.press(plus); head.addView(plus, new LinearLayout.LayoutParams(T.dp(a, 48), T.dp(a, 48)));
    body = U.col(a);
    ScrollView sv = new ScrollView(a); sv.addView(body); page.addView(head); page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    render();
    Net.async(() -> DevData.api.apps(), new Net.Cb<List<App>>() {
      public void ok(List<App> l) { apps = l; err = false; render(); loadExtra(); }
      public void fail(String e) { err = true; errMsg = e; render(); }
    });
    return page;
  }
  void openSite() { try { a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(Net.HOME + "developer.php"))); } catch (Throwable t) { } }
  void loadExtra() {
    if (apps == null || apps.isEmpty()) return;
    // hero: 30-day downloads + sparkline summed across up to 6 apps; unanswered reviews for the gold KPI
    Net.async(() -> {
      long total = 0; Map<String, Integer> byDate = new TreeMap<>(); int un = 0; int k = 0;
      for (App x : apps) {
        if (k++ >= 6) break;
        try { Stats s = DevData.api.stats(x.pkg, "30d"); total += s.downloadsInPeriod; for (Day d : s.daily) byDate.put(d.date, byDate.containsKey(d.date) ? byDate.get(d.date) + d.downloads : d.downloads); } catch (Throwable t) { }
        if (x.reviewCount > 0) try { for (Review r : DevData.api.reviews(x.pkg)) if (r.reply == null) un++; } catch (Throwable t) { }
      }
      float[] sp = new float[byDate.size()]; int i = 0; for (int v : byDate.values()) sp[i++] = v;
      return new Object[]{total, sp, un};
    }, new Net.Cb<Object[]>() {
      public void ok(Object[] r) { d30 = (Long) r[0]; spark = (float[]) r[1]; unanswered = (Integer) r[2]; render(); }
      public void fail(String e) { d30 = -2; render(); }
    });
  }
  void render() {
    if (body == null) return; body.removeAllViews(); body.setPadding(0, 0, 0, T.dp(a, 24));
    if (apps == null && !err) { skeleton(); return; }
    if (err) { body.addView(U.state(a, R.drawable.ic_wifi_off, true, "تعذّر تحميل البيانات", errMsg == null ? "حدث خطأ من جهة المتجر. حاول مرة أخرى بعد قليل." : errMsg, "إعادة المحاولة", () -> { err = false; apps = null; render(); retry(); }, null, null), U.lp(-1, -2)); return; }
    if (apps.isEmpty()) {
      LinearLayout e = U.col(a); e.setGravity(Gravity.CENTER_HORIZONTAL); e.setPadding(T.dp(a, 32), T.dp(a, 64), T.dp(a, 32), 0);
      FrameLayout art = new FrameLayout(a); art.setBackground(V.bgd(a, DT.accTint, 24, 0)); art.addView(U.icon(a, R.drawable.ic_grid, DT.accText, 36), new FrameLayout.LayoutParams(T.dp(a, 36), T.dp(a, 36), Gravity.CENTER));
      e.addView(art, new LinearLayout.LayoutParams(T.dp(a, 96), T.dp(a, 96)));
      TextView t = V.tv(a, "لا توجد تطبيقات بعد", 17, DT.text, 700, 24); t.setPadding(0, T.dp(a, 16), 0, 0); e.addView(t);
      e.addView(V.tv(a, "أضف تطبيقك الأول وأرسله للمراجعة ليظهر في المتجر.", 14, DT.muted, 400, 22), U.lpm(-2, -2, 6));
      TextView add = V.goldBtn(a, "إضافة تطبيق", v -> a.push(new NewAppScreen())); e.addView(add, new LinearLayout.LayoutParams(-1, T.dp(a, 52)));
      body.addView(e); return;
    }
    // hero
    FrameLayout hero = V.hero(a); LinearLayout hc = U.col(a); hero.addView(hc);
    hc.addView(V.tv(a, "تنزيلات آخر 30 يوماً", 13, DT.muted, 500));
    LinearLayout hn = U.row(a);
    hn.addView(V.tv(a, d30 >= 0 ? V.n(d30) : "…", 40, DT.ink, 700, 44), new LinearLayout.LayoutParams(0, -2, 1));
    boolean sparkHas = false; if (spark != null) for (float v : spark) if (v > 0) sparkHas = true;
    if (sparkHas && spark.length > 1) hn.addView(new V.Spark(a, spark), new LinearLayout.LayoutParams(T.dp(a, 110), T.dp(a, 40)));
    else if (d30 == 0) { TextView none = V.tv(a, "لا تنزيلات بعد", 12.5f, DT.ink, 500); none.setAlpha(0.6f); hn.addView(none); }
    hc.addView(hn, U.lpm(-1, -2, 4));
    View dv = new View(a); dv.setBackgroundColor(DT.heroLine); hc.addView(dv, U.lpm(-1, 1, 14));
    Summary s = DevData.summary(apps);
    String k1 = apps.size() + "", l1 = apps.size() == 1 ? "تطبيق" : "تطبيقات";
    String k2 = s.avgRating == 0 ? "-" : String.format(Locale.US, "%.1f", s.avgRating), l2 = "متوسط التقييم";
    String k3 = unanswered < 0 ? "…" : unanswered + "", l3 = "تقييمات بلا رد";
    if (DT.bigText(a)) {
      LinearLayout kc = U.col(a); kc.setPadding(0, T.dp(a, 10), 0, 0);
      kc.addView(V.kv(a, l1, k1), U.lpm(-1, -2, 6));
      kc.addView(V.kv(a, l2, k2), U.lpm(-1, -2, 6));
      kc.addView(V.kv(a, l3, k3), U.lpm(-1, -2, 6));
      hc.addView(kc);
    } else {
      LinearLayout kpis = U.row(a); kpis.setPadding(0, T.dp(a, 12), 0, 0);
      kpis.addView(kpi(k1, l1), new LinearLayout.LayoutParams(0, -2, 1));
      kpis.addView(kpi(k2, l2), new LinearLayout.LayoutParams(0, -2, 1));
      kpis.addView(kpi(k3, l3, true), new LinearLayout.LayoutParams(0, -2, 1));
      hc.addView(kpis);
    }
    body.addView(hero, lpm16(14));
    body.addView(V.sectionHead(a, "تطبيقاتك", "تطبيق جديد +", v -> a.push(new NewAppScreen())), U.lpm(-1, -2, 10));
    for (App x : apps) body.addView(appRow(x));
  }
  LinearLayout.LayoutParams lpm16(int top) { LinearLayout.LayoutParams p = U.lpm(-1, -2, top); p.leftMargin = T.dp(a, 16); p.rightMargin = T.dp(a, 16); return p; }
  View kpi(String v, String label) { return kpi(v, label, false); }
  View kpi(String v, String label, boolean goldV) {
    LinearLayout c = U.col(a); c.setGravity(Gravity.CENTER_HORIZONTAL);
    c.addView(V.tv(a, v, 17, goldV ? DT.accText : DT.ink, 700, 22)); c.addView(V.tv(a, label, 13, DT.muted, 500, 18)); return c;
  }
  View appRow(App x) {
    LinearLayout r = U.col(a); r.setPadding(T.dp(a, 16), T.dp(a, 12), T.dp(a, 16), T.dp(a, 12));
    LinearLayout top = U.row(a);
    top.addView(V.iconTile(a, x.name, 56, x.icon), new LinearLayout.LayoutParams(T.dp(a, 56), T.dp(a, 56)));
    LinearLayout m = U.col(a); m.setPadding(T.dp(a, 12), 0, T.dp(a, 12), 0);
    LinearLayout nr = U.row(a); nr.addView(V.tv(a, x.name, 16, DT.text, 700, 22)); TextView st = V.statusPill(a, x.status); st.setPadding(T.dp(a, 8), T.dp(a, 3), T.dp(a, 8), T.dp(a, 3)); LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-2, -2); sp.setMarginStart(T.dp(a, 8)); nr.addView(st, sp);
    m.addView(nr); m.addView(V.tv(a, "الإصدار " + V.n(x.version) + " · " + V.n(x.downloads) + " تنزيل", 13, DT.muted, 500, 20));
    String rating = x.ratingCount == 0 ? "بلا تقييمات بعد" : V.n(String.format(Locale.US, "%.1f", x.rating)) + " ★ (" + V.n(x.ratingCount) + ")";
    m.addView(V.tv(a, rating, 13, DT.muted, 500, 20));
    LinearLayout pr = U.row(a);
    pr.addView(V.tv(a, x.paid ? "مدفوع · " + V.money(x.price, x.currency) : "مجاني", 13, x.paid ? DT.accText : DT.muted, 600, 20));
    TextView setp = V.tv(a, "تعديل السعر", 12.5f, DT.accText, 600, 18); setp.setPadding(T.dp(a, 10), 0, 0, 0);
    setp.setOnClickListener(v -> a.push(new PricingScreen(x))); U.press(setp);
    pr.addView(setp);
    m.addView(pr);
    if (x.needsAttention) m.addView(V.tv(a, "آخر تغيير لم تتم الموافقة عليه، يمكنك تعديله وإرساله من جديد.", 12.5f, DT.bad, 500, 18));
    top.addView(m, new LinearLayout.LayoutParams(0, -2, 1));
    top.addView(U.icon(a, R.drawable.ic_chev_left, DT.muted, 20), new LinearLayout.LayoutParams(T.dp(a, 20), T.dp(a, 20)));
    r.addView(top);
    r.setOnClickListener(v -> a.push(new HubScreen(x))); U.press(r);
    LinearLayout wrap = U.col(a); wrap.addView(r); View line = new View(a); line.setBackgroundColor(DT.line); LinearLayout.LayoutParams lp = U.lp(-1, 1); lp.leftMargin = T.dp(a, 16); lp.rightMargin = T.dp(a, 16); wrap.addView(line, lp);
    return wrap;
  }
  void skeleton() {
    body.setPadding(T.dp(a, 16), T.dp(a, 14), T.dp(a, 16), 0);
    FrameLayout h = new FrameLayout(a); h.setBackground(V.bgd(a, DT.sk1, 24, 0)); body.addView(h, U.lp(-1, T.dp(a, 170)));
    for (int i = 0; i < 3; i++) {
      LinearLayout r = U.row(a); r.setPadding(0, T.dp(a, 14), 0, 0);
      View ic = new View(a); ic.setBackground(V.bgd(a, DT.sk1, 12, 0)); r.addView(ic, new LinearLayout.LayoutParams(T.dp(a, 56), T.dp(a, 56)));
      LinearLayout m = U.col(a); m.setPadding(T.dp(a, 12), 0, 0, 0);
      View l1 = new View(a); l1.setBackground(V.bgd(a, DT.sk2, 8, 0)); m.addView(l1, new LinearLayout.LayoutParams(T.dp(a, 140), T.dp(a, 14)));
      View l2 = new View(a); l2.setBackground(V.bgd(a, DT.sk1, 8, 0)); LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(T.dp(a, 200), T.dp(a, 12)); p.topMargin = T.dp(a, 8); m.addView(l2, p);
      r.addView(m); body.addView(r);
    }
  }
  void retry() { Net.async(() -> DevData.api.apps(), new Net.Cb<List<App>>() { public void ok(List<App> l) { apps = l; err = false; render(); loadExtra(); } public void fail(String e) { err = true; errMsg = e; render(); } }); }
}
