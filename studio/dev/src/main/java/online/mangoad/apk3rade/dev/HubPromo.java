package online.mangoad.apk3rade.dev;

import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;
import online.mangoad.core.*;
import online.mangoad.apk3rade.dev.DevData.*;

/** الترويج (spec screen 6) on GET promo / POST promo-buy: live plans, this app's running promo, balance after, confirmation sheet with the exact amount and end date. */
final class HubPromo extends DScreen {
  final App app; LinearLayout body; ScrollView sc; Promo p; boolean err; String errMsg; int selDays = -1;
  HubPromo(App x) { app = x; }
  @Override View create() {
    ScrollView sv = new ScrollView(a); sc = sv; body = U.col(a); body.setPadding(0, 0, 0, T.dp(a, 24)); sv.addView(body);
    render(); load(); return sv;
  }
  void load() { Net.async(() -> DevData.api.promo(), new Net.Cb<Promo>() { public void ok(Promo x) { p = x; err = false; render(); } public void fail(String e) { err = true; errMsg = e; render(); } }); }
  PromoApp mine() { if (p == null) return null; for (PromoApp x : p.apps) if (x.pkg.equals(app.pkg)) return x; return null; }
  Plan sel() {
    if (p == null || p.plans.isEmpty()) return null;
    for (Plan pl : p.plans) if (pl.days == selDays) return pl;
    Plan best = bestValue();
    selDays = best != null ? best.days : p.plans.get(0).days;
    for (Plan pl : p.plans) if (pl.days == selDays) return pl;
    return p.plans.get(0);
  }
  /** Cheapest per day, computed from the plans themselves so the pill never points at a plan that is not the best. */
  Plan bestValue() {
    Plan b = null;
    for (Plan pl : p.plans) if (pl.days > 0 && (b == null || pl.priceUsd / pl.days < b.priceUsd / b.days)) b = pl;
    return b;
  }
  static String usd(double v) { return "$" + String.format(Locale.US, "%.2f", v); }
  static String egp(Promo p, double v) { return V.n(String.format(Locale.US, "%,.2f", v * (p.wallet.egpRate > 0 ? p.wallet.egpRate : 50))) + " ج.م"; }

  void render() {
    if (body == null) return; body.removeAllViews();
    if (p == null) { body.addView(err ? U.state(a, R.drawable.ic_wifi_off, true, "تعذّر تحميل الترويج", errMsg, "إعادة المحاولة", () -> { err = false; render(); load(); }, null, null) : V.tv(a, "جارٍ التحميل", 14, DT.muted, 400), lpm(32)); return; }
    PromoApp me = mine();
    Plan cur = sel();
    // balance
    LinearLayout bal = U.row(a); bal.setGravity(android.view.Gravity.CENTER_VERTICAL);
    bal.setPadding(T.dp(a, 14), T.dp(a, 14), T.dp(a, 14), T.dp(a, 14)); bal.setBackground(V.bgd(a, DT.surface, 16, DT.line));
    LinearLayout bm = U.col(a);
    bm.addView(V.tv(a, "رصيد المحفظة", 13, DT.muted, 500, 18));
    bm.addView(V.tv(a, usd(p.wallet.balanceUsd), 26, DT.ink, 700, 32));
    bm.addView(V.tv(a, "≈ " + egp(p, p.wallet.balanceUsd) + " · الدولار = " + V.n(String.format(Locale.US, "%.0f", p.wallet.egpRate > 0 ? p.wallet.egpRate : 50)) + " ج.م", 12.5f, DT.muted, 500, 18));
    bal.addView(bm, new LinearLayout.LayoutParams(0, -2, 1));
    TextView add = V.secBtn(a, "+ إضافة رصيد", v -> a.push(new WalletScreen()));
    bal.addView(add, new LinearLayout.LayoutParams(T.dp(a, 132), T.dp(a, 44)));
    body.addView(bal, lpm(14));
    // which app
    LinearLayout who = U.row(a); who.setGravity(android.view.Gravity.CENTER_VERTICAL); who.setPadding(T.dp(a, 4), T.dp(a, 14), T.dp(a, 4), T.dp(a, 6));
    who.addView(V.iconTile(a, app.name, 44, app.icon), new LinearLayout.LayoutParams(T.dp(a, 44), T.dp(a, 44)));
    LinearLayout wm = U.col(a); wm.setPadding(T.dp(a, 12), 0, T.dp(a, 12), 0);
    wm.addView(V.tv(a, app.name, 15, DT.text, 700, 20));
    wm.addView(V.tv(a, "التطبيق الذي ستُروّج", 12.5f, DT.muted, 500, 18));
    who.addView(wm, new LinearLayout.LayoutParams(0, -2, 1));
    TextView chg = V.tv(a, "تغيير", 13, DT.accText, 600); chg.setOnClickListener(v -> a.pop()); U.press(chg);
    who.addView(chg);
    body.addView(who, lpm(0));
    // running campaign
    if (me != null && me.active) {
      LinearLayout run = U.col(a); run.setPadding(T.dp(a, 14), T.dp(a, 12), T.dp(a, 14), T.dp(a, 12)); run.setBackground(V.bgd(a, DT.accTint, 16, 0));
      run.addView(V.tv(a, "حملة نشطة لهذا التطبيق", 15, DT.text, 700, 22));
      run.addView(V.tv(a, "ينتهي " + DevData.date(me.until) + " · متبقي " + V.n(me.daysLeft) + " يوماً. الشراء مرة أخرى يمدد الحملة نفسها.", 13, DT.muted, 500, 20), U.lpm(-2, -2, 4));
      body.addView(run, lpm(10));
    }
    if (me != null && !me.published) body.addView(V.note(a, "التطبيق غير منشور بعد، لذلك لا يمكن ترويجه حتى يُنشر.", false), lpm(10));
    // duration
    LinearLayout dh = U.row(a); dh.setGravity(android.view.Gravity.CENTER_VERTICAL);
    dh.addView(V.tv(a, "مدة الحملة", 17, DT.text, 700, 24));
    dh.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1));
    dh.addView(V.tv(a, "تُخصم من المحفظة", 12.5f, DT.muted, 500, 18));
    body.addView(dh, lpm(16));
    // plans: 2 x 2
    LinearLayout row = null; int i = 0;
    for (Plan pl : p.plans) {
      if (i % 2 == 0) { row = U.row(a); body.addView(row, lpm(i == 0 ? 10 : 8)); }
      LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, -2, 1);
      if (i % 2 == 0) cp.setMarginEnd(T.dp(a, 8));
      row.addView(planCard(pl, me), cp);
      i++;
    }
    // what you get: the real constraints, not marketing
    LinearLayout rules = U.col(a); rules.setPadding(T.dp(a, 14), T.dp(a, 14), T.dp(a, 14), T.dp(a, 12)); rules.setBackground(V.bgd(a, DT.surface, 16, DT.line));
    rules.addView(V.tv(a, "ما تحصل عليه", 15, DT.text, 700, 22), U.lpm(-1, -2, 0));
    String[] lines = {"تظهر الصفحة الرئيسية ونتائج البحث", "شارة «مُروّج» على بطاقة التطبيق في القوائم", "ترتيب أعلى داخل التصنيف"};
    for (String l : lines) {
      LinearLayout r = U.row(a); r.setGravity(android.view.Gravity.CENTER_VERTICAL); r.setPadding(0, T.dp(a, 8), 0, 0);
      r.addView(U.icon(a, R.drawable.ic_check, DT.accText, 16));
      TextView t = V.tv(a, l, 13.5f, DT.text, 500, 20); t.setPadding(T.dp(a, 8), 0, 0, 0); r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
      rules.addView(r);
    }
    TextView fine = V.tv(a, "الترويج لا يمنح مكاناً حصرياً: كل التطبيقات المروّجة تظهر فوق غيرها، وترتيبها بينها حسب التنزيلات. التطبيق يحمل حملة واحدة، والشراء مرة أخرى يمددها.", 12.5f, DT.muted, 400, 19);
    fine.setPadding(0, T.dp(a, 12), 0, 0); rules.addView(fine);
    body.addView(rules, lpm(12));
    // summary + CTA
    if (cur != null) {
      LinearLayout sum = U.col(a); sum.setPadding(T.dp(a, 14), T.dp(a, 6), T.dp(a, 14), T.dp(a, 6)); sum.setBackground(V.bgd(a, DT.surface, 16, DT.line));
      double after = p.wallet.balanceUsd - cur.priceUsd;
      sum.addView(V.kv(a, "المدة", V.n(cur.days) + " يوماً"), U.lpm(-1, -2, 10));
      sum.addView(V.kv(a, "المجموع", usd(cur.priceUsd) + " · " + egp(p, cur.priceUsd), DT.ink), U.lpm(-1, -2, 10));
      sum.addView(V.kv(a, "الرصيد بعد الخصم", usd(after), after < 0 ? DT.bad : DT.ink), U.lpm(-1, -2, 10));
      body.addView(sum, lpm(12));
      boolean published = me != null && me.published;
      boolean can = published && after >= 0;
      TextView cta = V.goldBtn(a, "ابدأ الترويج", null);
      body.addView(cta, lpm(12));
      if (can) cta.setOnClickListener(v -> confirm(cur)); else V.disabled(cta, a);
      String why = !published ? "الترويج يبدأ بعد نشر التطبيق." : after < 0 ? "الرصيد لا يكفي: أضف " + usd(-after) + " إلى المحفظة." : "تُخصم القيمة من المحفظة عند بدء الحملة، وتتوقف تلقائياً بانتهاء المدة.";
      body.addView(V.tv(a, why, 12.5f, after < 0 ? DT.bad : DT.muted, 400, 18), lpm(8));
    }
    if (!p.boosterNote.isEmpty()) body.addView(V.note(a, p.boosterNote, false), lpm(12));
    if (!p.history.isEmpty()) {
      body.addView(V.sectionHead(a, "سجل الترويج", null, null), lpm(16));
      for (PromoHist h : p.history) body.addView(V.kv(a, h.name + " · " + V.n(h.days) + " أيام", DevData.date(h.startsAt) + " → " + DevData.date(h.endsAt)), lpm(4));
    }
  }
  View planCard(Plan pl, PromoApp me) {
    boolean on = pl.days == selDays;
    boolean best = bestValue() != null && bestValue().days == pl.days;
    LinearLayout c = U.col(a); c.setPadding(T.dp(a, 14), T.dp(a, 14), T.dp(a, 14), T.dp(a, 12));
    c.setBackground(V.bgd(a, on ? DT.accTint : DT.surface, 16, on ? DT.acc : DT.line));
    LinearLayout top = U.row(a); top.setGravity(android.view.Gravity.CENTER_VERTICAL);
    top.addView(V.tv(a, pl.label.isEmpty() ? V.n(pl.days) + " يوماً" : pl.label, 15, DT.text, 700, 20), new LinearLayout.LayoutParams(0, -2, 1));
    if (on) top.addView(U.icon(a, R.drawable.ic_check, DT.acc, 18));
    c.addView(top);
    c.addView(V.tv(a, usd(pl.priceUsd), 20, DT.ink, 700, 26), U.lpm(-2, -2, 4));
    c.addView(V.tv(a, "≈ " + usd(pl.days > 0 ? pl.priceUsd / pl.days : 0) + " يومياً", 12, DT.muted, 500, 17));
    if (best) {
      TextView pill = U.tvc(a, "الأفضل قيمة", 11.5f, DT.accText, 700);
      pill.setPadding(T.dp(a, 8), T.dp(a, 3), T.dp(a, 8), T.dp(a, 3)); pill.setBackground(V.bgd(a, DT.accTint, 999, 0));
      LinearLayout pr = U.row(a); pr.setPadding(0, T.dp(a, 8), 0, 0); pr.addView(pill);
      c.addView(pr);
    }
    c.setOnClickListener(v -> { selDays = pl.days; render(); }); U.press(c);
    return c;
  }
  String endDate(int days) { return new SimpleDateFormat("d MMMM yyyy", new Locale("ar")).format(new Date(System.currentTimeMillis() + days * 86400000L)); }
  void confirm(Plan pl) {
    LinearLayout box = V.sheetBox(a, "تأكيد الدفع");
    box.addView(V.kv(a, "التطبيق", app.name), U.lpm(-1, -2, 2));
    box.addView(V.kv(a, "المدة", V.n(pl.days) + " يوماً"), U.lpm(-1, -2, 6));
    box.addView(V.kv(a, "ينتهي الترويج", endDate(pl.days)), U.lpm(-1, -2, 6));
    box.addView(V.kv(a, "السعر", V.n("$" + String.format(Locale.US, "%.2f", pl.priceUsd)) + " · " + V.n(String.format(Locale.US, "%,.2f", pl.priceUsd * (p.wallet.egpRate > 0 ? p.wallet.egpRate : 50))) + " ج.م", DT.accText), U.lpm(-1, -2, 6));
    double after = p.wallet.balanceUsd - pl.priceUsd;
    box.addView(V.kv(a, "الرصيد بعد الدفع", V.n("$" + String.format(Locale.US, "%.2f", after)), after < 0 ? DT.bad : DT.text), U.lpm(-1, -2, 6));
    TextView ok = V.goldBtn(a, "تأكيد ودفع " + V.n("$" + String.format(Locale.US, "%.2f", pl.priceUsd)), null);
    ok.setOnClickListener(v -> {
      V.disabled(ok, a);
      Net.async(() -> DevData.api.promoBuy(app.pkg, pl.days), new Net.Cb<PromoBought>() {
        public void ok(PromoBought b) { a.dismissSheet(); Toast.makeText(a, "تم تفعيل الترويج حتى " + DevData.date(b.until), Toast.LENGTH_LONG).show(); load(); }
        public void fail(String e) { ok.setBackground(V.bgd(a, DT.acc, 14, 0)); ok.setTextColor(DT.onAcc); Toast.makeText(a, e == null ? "تعذّر الدفع" : e, Toast.LENGTH_LONG).show(); }
      });
    });
    box.addView(ok, U.lpm(-1, T.dp(a, 52), 12));
    box.addView(V.tv(a, "الدفع من رصيد محفظتك فقط. لا يُسترد بعد التفعيل.", 12.5f, DT.muted, 400, 18), U.lpm(-1, -2, 8));
    box.addView(V.secBtn(a, "إلغاء", v -> a.dismissSheet()), U.lpm(-1, T.dp(a, 48), 8));
    a.showSheet(box);
  }
  LinearLayout.LayoutParams lpm(int top) { LinearLayout.LayoutParams p2 = U.lpm(-1, -2, top); p2.leftMargin = T.dp(a, 16); p2.rightMargin = T.dp(a, 16); return p2; }
}
