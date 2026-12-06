package online.mangoad.apk3rade.dev;

import android.view.View;
import android.widget.*;
import java.util.*;
import online.mangoad.core.*;
import online.mangoad.apk3rade.dev.DevData.*;

/** الرئيسية inside the hub (spec screen 2): 30-day hero, quick actions, current version, latest review. */
final class HubHome extends DScreen {
  final App app; final HubScreen hub; LinearLayout body; Stats st; List<Review> latest; int unanswered = -1;
  HubHome(App x, HubScreen h) { app = x; hub = h; }
  @Override View create() {
    ScrollView sv = new ScrollView(a); body = U.col(a); body.setPadding(0, 0, 0, T.dp(a, 24)); sv.addView(body);
    render();
    Net.async(() -> DevData.api.stats(app.pkg, "30d"), new Net.Cb<Stats>() { public void ok(Stats s) { st = s; render(); } public void fail(String e) { } });
    Net.async(() -> DevData.api.reviews(app.pkg), new Net.Cb<List<Review>>() { public void ok(List<Review> l) { latest = l; int n = 0; for (Review r : l) if (r.reply == null) n++; unanswered = n; render(); } public void fail(String e) { } });
    return sv;
  }
  @Override void onShow() { }
  void render() {
    if (body == null) return; body.removeAllViews();
    // hero
    FrameLayout hero = V.hero(a); LinearLayout hc = U.col(a); hero.addView(hc);
    hc.addView(V.tv(a, "تنزيلات آخر 30 يوماً", 13, DT.muted, 500));
    LinearLayout hn = U.row(a);
    hn.addView(V.tv(a, st == null ? "…" : V.n(st.downloadsInPeriod), 40, DT.ink, 700, 44), new LinearLayout.LayoutParams(0, -2, 1));
    if (st != null && st.daily.size() > 1) {
      float[] sp = new float[st.daily.size()]; boolean any = false;
      for (int i = 0; i < sp.length; i++) { sp[i] = st.daily.get(sp.length - 1 - i).downloads; if (sp[i] > 0) any = true; }
      if (any) hn.addView(new V.Spark(a, sp), new LinearLayout.LayoutParams(T.dp(a, 110), T.dp(a, 40)));
      else if (st.downloadsInPeriod == 0) { TextView none = V.tv(a, "لا تنزيلات بعد", 12.5f, DT.ink, 500); none.setAlpha(0.6f); hn.addView(none); }
    }
    hc.addView(hn, U.lpm(-1, -2, 4));
    View dv = new View(a); dv.setBackgroundColor(DT.heroLine); hc.addView(dv, U.lpm(-1, 1, 14));
    String vRating = st == null ? "…" : (st.ratingCount == 0 ? "-" : V.n(String.format(Locale.US, "%.1f", st.rating)));
    String vUn = unanswered < 0 ? "…" : unanswered + "";
    String vViews = st == null ? "…" : V.n(st.viewsInPeriod);
    if (DT.bigText(a)) {
      // three columns of large text collide: at large scale the same numbers become label/value rows
      LinearLayout kc = U.col(a); kc.setPadding(0, T.dp(a, 10), 0, 0);
      kc.addView(V.kv(a, "التقييم", vRating), U.lpm(-1, -2, 6));
      kc.addView(V.kv(a, "تقييمات بلا رد", vUn), U.lpm(-1, -2, 6));
      kc.addView(V.kv(a, "مشاهدات", vViews), U.lpm(-1, -2, 6));
      hc.addView(kc);
    } else {
      LinearLayout kpis = U.row(a); kpis.setPadding(0, T.dp(a, 12), 0, 0);
      kpis.addView(k(vRating, "التقييم"), new LinearLayout.LayoutParams(0, -2, 1));
      kpis.addView(k(vUn, "تقييمات بلا رد", true), new LinearLayout.LayoutParams(0, -2, 1));
      kpis.addView(k(vViews, "مشاهدات"), new LinearLayout.LayoutParams(0, -2, 1));
      hc.addView(kpis);
    }
    body.addView(hero, lpm(14));
    if (app.needsAttention) {
      LinearLayout nb = U.col(a); nb.setPadding(T.dp(a, 12), T.dp(a, 10), T.dp(a, 12), T.dp(a, 10)); nb.setBackground(V.bgd(a, DT.badT, 12, 0));
      nb.addView(V.tv(a, "آخر تغيير لم تتم الموافقة عليه", 14, DT.bad, 700, 20));
      nb.addView(V.tv(a, "يمكنك تعديله وإرساله من جديد. الإصدار " + V.n(app.version) + " ما زال منشوراً للمستخدمين.", 13, DT.text, 400, 20), U.lpm(-2, -2, 4));
      if (!app.adminNote.isEmpty()) nb.addView(V.tv(a, "ملاحظة المراجعة: " + app.adminNote, 13, DT.text, 400, 20), U.lpm(-2, -2, 6));
      TextView go = V.secBtn(a, "تعديل وإعادة الإرسال", v -> hub.select(2)); nb.addView(go, U.lpm(-1, T.dp(a, 44), 10));
      body.addView(nb, lpm(10));
    }
    // quick actions: رفع إصدار · تعديل · ترويج · إحصاءات
    int[] ic = {R.drawable.ic_upload, R.drawable.ic_edit, R.drawable.ic_bolt, R.drawable.ic_chart};
    String[] lb = {"رفع إصدار", "تعديل", "ترويج", "إحصاءات"}; int[] dest = {3, 2, 4, 1};
    // four across at normal size; two per row when the text is large, so no label has to break inside a tile
    int perRow = DT.bigText(a) ? 2 : 4;
    LinearLayout qa = null;
    for (int i = 0; i < 4; i++) {
      if (i % perRow == 0) { qa = U.row(a); body.addView(qa, lpm(i == 0 ? 14 : 8)); }
      final int d = dest[i]; LinearLayout t = U.col(a); t.setGravity(android.view.Gravity.CENTER); t.setMinimumHeight(T.dp(a, 78)); t.setBackground(V.bgd(a, DT.surface, 16, DT.line));
      t.setPadding(T.dp(a, 4), T.dp(a, 10), T.dp(a, 4), T.dp(a, 10));
      t.addView(U.icon(a, ic[i], DT.accText, 24));
      TextView x = V.tv(a, lb[i], 12.5f, DT.text, 600); x.setPadding(0, T.dp(a, 6), 0, 0);
      x.setGravity(android.view.Gravity.CENTER); x.setMaxLines(2); x.setEllipsize(android.text.TextUtils.TruncateAt.END); t.addView(x);
      t.setOnClickListener(v -> { if (d == 3) a.push(new UploadScreen(app)); else hub.select(d); }); U.press(t);
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1); if (i % perRow != 0) p.setMarginStart(T.dp(a, 8)); qa.addView(t, p);
    }
    // page readiness: computed from the listing fields, and every gap opens the field it names
    Readiness.Score rs = Readiness.of(app);
    LinearLayout rc = U.col(a); rc.setPadding(T.dp(a, 14), T.dp(a, 14), T.dp(a, 14), T.dp(a, 10)); rc.setBackground(V.bgd(a, DT.surface, 16, DT.line));
    LinearLayout rh = U.row(a); rh.setGravity(android.view.Gravity.CENTER_VERTICAL);
    LinearLayout rt = U.col(a);
    rt.addView(V.tv(a, "جاهزية الصفحة", 15, DT.text, 700, 22));
    LinearLayout rl = U.row(a); rl.setGravity(android.view.Gravity.CENTER_VERTICAL);
    rl.addView(V.tv(a, V.n(rs.percent) + "%", 24, DT.accText, 700, 28));
    TextView cnt = V.tv(a, rs.full() ? "كل الحقول مكتملة" : V.n(rs.done) + " من " + V.n(rs.total) + " عنصراً", 12.5f, DT.muted, 500, 18);
    cnt.setPadding(T.dp(a, 10), 0, T.dp(a, 10), 0); rl.addView(cnt);
    rt.addView(rl);
    rh.addView(rt, new LinearLayout.LayoutParams(0, -2, 1));
    FrameLayout ric = new FrameLayout(a); ric.setBackground(V.bgd(a, DT.accTint, 12, 0));
    ric.addView(U.icon(a, R.drawable.ic_trend, DT.accText, 22), new FrameLayout.LayoutParams(T.dp(a, 22), T.dp(a, 22), android.view.Gravity.CENTER));
    LinearLayout.LayoutParams ricp = new LinearLayout.LayoutParams(T.dp(a, 40), T.dp(a, 40)); ricp.setMarginStart(T.dp(a, 12));
    rh.addView(ric, ricp);
    rc.addView(rh);
    U.Bar pb = new U.Bar(a, DT.elev, DT.acc, T.dp(a, 6)); pb.set(Math.min(1f, rs.done / (float) Math.max(1, rs.total)));
    rc.addView(pb, U.lpm(-1, T.dp(a, 6), 12));
    if (rs.gaps.isEmpty()) {
      rc.addView(V.tv(a, "لا شيء ناقص. صفحتك جاهزة كما هي.", 13, DT.muted, 500), U.lpm(-1, -2, 10));
    } else {
      for (Readiness.Gap g : rs.gaps) {
        View rv = readinessRow(g); rc.addView(rv, U.lpm(-1, -2, 2));
      }
    }
    body.addView(rc, lpm(12));
    // current version
    body.addView(V.sectionHead(a, "الإصدار الحالي", null, null), U.lpm(-1, -2, 10));
    LinearLayout cv = U.row(a); cv.setPadding(T.dp(a, 14), T.dp(a, 12), T.dp(a, 14), T.dp(a, 12)); cv.setBackground(V.bgd(a, DT.surface, 16, DT.line));
    FrameLayout okTile = new FrameLayout(a); okTile.setBackground(V.bgd(a, DT.okT, 12, 0)); okTile.addView(U.icon(a, R.drawable.ic_check, DT.ok, 20), new FrameLayout.LayoutParams(T.dp(a, 20), T.dp(a, 20), android.view.Gravity.CENTER));
    cv.addView(okTile, new LinearLayout.LayoutParams(T.dp(a, 40), T.dp(a, 40)));
    LinearLayout vm = U.col(a); vm.setPadding(T.dp(a, 12), 0, T.dp(a, 12), 0);
    vm.addView(V.tv(a, "الإصدار " + V.n(app.version) + " · " + app.status, 15, DT.text, 700, 22));
    String meta = (app.updatedAt.isEmpty() ? "" : DevData.date(app.updatedAt) + " · ") + (app.sizeMb > 0 ? V.n(String.format(Locale.US, "%.1f", app.sizeMb)) + " ميجا" : "");
    vm.addView(V.tv(a, meta, 13, DT.muted, 500, 18));
    cv.addView(vm, new LinearLayout.LayoutParams(0, -2, 1));
    cv.addView(U.icon(a, R.drawable.ic_chev_left, DT.muted, 20));
    cv.setOnClickListener(v -> hub.select(3)); U.press(cv);
    body.addView(cv, lpm(4));
    // app data: the details the tabs do not show (review reason, package, links, specs, version history)
    LinearLayout ad = U.row(a); ad.setGravity(android.view.Gravity.CENTER_VERTICAL); ad.setMinimumHeight(T.dp(a, 56)); ad.setPadding(T.dp(a, 14), T.dp(a, 8), T.dp(a, 14), T.dp(a, 8)); ad.setBackground(V.bgd(a, DT.surface, 16, DT.line));
    FrameLayout adt = new FrameLayout(a); adt.setBackground(V.bgd(a, DT.elev, 12, 0)); adt.addView(U.icon(a, R.drawable.ic_info, DT.muted, 20), new FrameLayout.LayoutParams(T.dp(a, 20), T.dp(a, 20), android.view.Gravity.CENTER));
    ad.addView(adt, new LinearLayout.LayoutParams(T.dp(a, 40), T.dp(a, 40)));
    LinearLayout adm = U.col(a); adm.setPadding(T.dp(a, 12), 0, T.dp(a, 12), 0);
    adm.addView(V.tv(a, "بيانات التطبيق", 15, DT.text, 700, 22)); adm.addView(V.tv(a, "الحزمة والروابط والمواصفات وسجل الإصدارات", 12.5f, DT.muted, 500, 18));
    ad.addView(adm, new LinearLayout.LayoutParams(0, -2, 1)); ad.addView(U.icon(a, R.drawable.ic_chev_left, DT.muted, 20));
    ad.setOnClickListener(v -> a.push(new AppInfoScreen(app, hub))); U.press(ad);
    body.addView(ad, lpm(12));
    // latest review
    body.addView(V.sectionHead(a, "أحدث التقييمات", "عرض الكل", v -> hub.select(5)), U.lpm(-1, -2, 10));
    if (latest == null) body.addView(V.tv(a, "جارٍ التحميل", 14, DT.muted, 400), lpm(8));
    else if (latest.isEmpty()) body.addView(V.tv(a, "لا توجد تقييمات بعد.", 14, DT.muted, 400), lpm(8));
    else body.addView(ReviewsUi.comment(a, latest.get(0), app, null), lpm(4));
  }
  View readinessRow(Readiness.Gap g) {
    LinearLayout r = U.row(a); r.setGravity(android.view.Gravity.CENTER_VERTICAL);
    r.setPadding(0, T.dp(a, 10), 0, T.dp(a, 10)); r.setMinimumHeight(T.dp(a, 44));
    r.addView(U.icon(a, R.drawable.ic_alert, DT.warnText, 16));
    r.addView(V.tv(a, g.label, 13, DT.text, 500, 18), new LinearLayout.LayoutParams(0, -2, 1));
    TextView chip = U.tvc(a, g.action, 12.5f, DT.accText, 700);
    chip.setPadding(T.dp(a, 12), T.dp(a, 6), T.dp(a, 12), T.dp(a, 6)); chip.setBackground(V.bgd(a, DT.accTint, 999, 0));
    r.addView(chip);
    r.setOnClickListener(v -> openGap(g)); chip.setOnClickListener(v -> openGap(g)); U.press(r);
    return r;
  }
  /** A gap opens the field it names; the ones that live in the release flow open that screen. */
  void openGap(Readiness.Gap g) {
    if (g.id.equals("changelog") || g.id.equals("status") || g.id.equals("version") || g.id.equals("download")) a.push(new UploadScreen(app));
    else a.push(new HubEdit(app, g.id));
  }
  View k(String v, String label) { return k(v, label, false); }
  View k(String v, String label, boolean goldV) {
    LinearLayout c = U.col(a); c.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
    c.addView(V.tv(a, v, 17, goldV ? DT.accText : DT.ink, 700, 22)); c.addView(V.tv(a, label, 13, DT.muted, 500, 18)); return c;
  }
  LinearLayout.LayoutParams lpm(int top) { LinearLayout.LayoutParams p = U.lpm(-1, -2, top); p.leftMargin = T.dp(a, 16); p.rightMargin = T.dp(a, 16); return p; }
}
