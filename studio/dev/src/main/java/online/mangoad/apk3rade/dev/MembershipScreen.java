package online.mangoad.apk3rade.dev;

import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.*;
import online.mangoad.core.*;
import online.mangoad.apk3rade.dev.DevData.*;

/** العضوية (spec 11 + §15): hero for the active/expired state, the verified card driven only by the API flag, a scrollable tier chip row, numbered benefits verbatim from the API, sticky CTA. No price, label, benefit or duration is stored in the app. */
final class MembershipScreen extends DScreen {
  LinearLayout body, chipsRow; TextView cta, reason; Membership m; boolean err; String errMsg; String sel = "";
  @Override View create() {
    LinearLayout page = U.col(a); page.setBackgroundColor(DT.bg);
    page.addView(U.appBar(a, "العضوية", () -> a.pop(), 0, null));
    ScrollView sv = new ScrollView(a); body = U.col(a); body.setPadding(0, 0, 0, T.dp(a, 16)); sv.addView(body); page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    LinearLayout bar = U.col(a); bar.setBackgroundColor(DT.bg); bar.setPadding(T.dp(a, 16), T.dp(a, 10), T.dp(a, 16), T.dp(a, 14));
    reason = V.tv(a, "", 12.5f, DT.bad, 500); reason.setGravity(Gravity.CENTER); reason.setPadding(0, T.dp(a, 6), 0, 0); reason.setVisibility(View.GONE); bar.addView(reason);
    cta = V.goldBtn(a, "…", null); bar.addView(cta, U.lp(-1, T.dp(a, 52))); page.addView(bar);
    render(); load();
    return page;
  }
  void load() { Net.async(() -> DevData.api.membership(), new Net.Cb<Membership>() { public void ok(Membership x) { m = x; if (sel.isEmpty()) sel = pickDefault(); err = false; render(); } public void fail(String e) { err = true; errMsg = e; render(); } }); }
  String pickDefault() {
    // default selection: the tier above the current one, else the top tier
    if (m == null || m.tiers.isEmpty()) return "";
    for (Tier t : m.tiers) if (!t.held) return t.tier;
    return m.tiers.get(m.tiers.size() - 1).tier;
  }
  Tier selected() { if (m == null) return null; for (Tier t : m.tiers) if (t.tier.equals(sel)) return t; return null; }
  void render() {
    if (body == null) return; body.removeAllViews();
    if (m == null) { body.addView(err ? U.state(a, R.drawable.ic_wifi_off, true, "تعذّر تحميل العضوية", errMsg, "إعادة المحاولة", () -> { err = false; render(); load(); }, null, null) : V.tv(a, "جارٍ التحميل", 14, DT.muted, 400), lpm(32)); if (cta != null) V.disabled(cta, a); return; }
    // ---- hero ----
    FrameLayout hero = V.hero(a); LinearLayout hc = U.col(a); hero.addView(hc);
    LinearLayout top = U.row(a);
    String heroLabel = m.active ? m.label : "حساب عادي";
    TextView chip = V.tierChip(a, heroLabel); chip.setMaxWidth((int) (a.getResources().getDisplayMetrics().widthPixels * 0.52f)); chip.setSingleLine(true); chip.setEllipsize(android.text.TextUtils.TruncateAt.END);
    top.addView(chip);
    Tier cur = null; for (Tier t : m.tiers) if (t.held) cur = t;
    if (cur != null && !cur.ribbon.isEmpty()) { TextView rb = V.pill(a, cur.ribbon, DT.goldText, DT.goldTint); LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-2, -2); rp.setMarginStart(T.dp(a, 8)); top.addView(rb, rp); }
    top.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1));
    if (!m.active) top.addView(V.pill(a, "منتهية", DT.muted, DT.elev));
    hc.addView(top);
    if (m.active) {
      TextView line = V.tv(a, "تنتهي " + DevData.date(m.expiresAt), 22, DT.ink, 700, 30); line.setPadding(0, T.dp(a, 10), 0, 0); hc.addView(line);
      hc.addView(V.tv(a, "متبقي " + V.n(m.daysLeft) + " يوماً", 13, DT.muted, 500, 20), U.lpm(-2, -2, 2));
      int total = 90; if (cur != null && cur.days > 0) total = cur.days;
      U.Bar pb = new U.Bar(a, DT.elev, DT.gold, T.dp(a, 4)); pb.set(Math.max(0f, Math.min(1f, m.daysLeft / (float) total)));
      hc.addView(pb, U.lpm(-1, T.dp(a, 4), 10));
    } else {
      TextView line = V.tv(a, "انتهت العضوية في " + DevData.date(m.expiresAt), 18, DT.ink, 700, 26); line.setPadding(0, T.dp(a, 10), 0, 0); hc.addView(line);
      hc.addView(V.tv(a, "بلا تجديد", 13, DT.muted, 500, 20), U.lpm(-2, -2, 2));
    }
    body.addView(hero, lpm(10));
    // ---- verification card: shown only while it is true. A downloads badge survives the tier; a tier badge does not. ----
    boolean keepVerified = m.verified && ("downloads".equals(m.verifiedSource) || m.active);
    if (keepVerified) {
      LinearLayout vc = U.row(a); vc.setPadding(T.dp(a, 14), T.dp(a, 12), T.dp(a, 14), T.dp(a, 12)); vc.setBackground(V.bgd(a, DT.pendT, 16, 0));
      LinearLayout vm = U.col(a);
      vm.addView(V.tv(a, "حسابك موثّق", 15, DT.text, 700, 22));
      String vline = "downloads".equals(m.verifiedSource)
          ? "التوثيق عن " + V.n(m.threshold > 0 ? m.threshold : 10000) + " تحميل، ويبقى بعد انتهاء العضوية."
          : "التوثيق من العضوية الفعّالة، وينتهي معها.";
      vm.addView(V.tv(a, vline, 13, DT.muted, 400, 20), U.lpm(-2, -2, 2));
      vc.addView(vm, new LinearLayout.LayoutParams(0, -2, 1));
      FrameLayout ck = new FrameLayout(a); ck.setBackground(V.bgd(a, DT.pend, 999, 0)); ck.addView(U.icon(a, R.drawable.ic_check, 0xFFFFFFFF, 18), new FrameLayout.LayoutParams(T.dp(a, 18), T.dp(a, 18), Gravity.CENTER));
      vc.addView(ck, new LinearLayout.LayoutParams(T.dp(a, 36), T.dp(a, 36)));
      body.addView(vc, lpm(10));
    } else if (!m.active) {
      LinearLayout nc = U.row(a); nc.setPadding(T.dp(a, 14), T.dp(a, 12), T.dp(a, 14), T.dp(a, 12)); nc.setBackground(V.bgd(a, DT.elev, 16, 0));
      LinearLayout vm = U.col(a);
      vm.addView(V.tv(a, "انتهت مزايا العضوية", 15, DT.text, 700, 22));
      vm.addView(V.tv(a, "شعار العضوية والإطار وإزالة الإعلانات تعود كما كانت قبل الاشتراك.", 13, DT.muted, 400, 20), U.lpm(-2, -2, 2));
      nc.addView(vm, new LinearLayout.LayoutParams(0, -2, 1));
      nc.addView(U.icon(a, R.drawable.ic_info, DT.muted, 20), new LinearLayout.LayoutParams(T.dp(a, 20), T.dp(a, 20)));
      body.addView(nc, lpm(10));
    }
    // ---- tier chip row: scrollable, chips sized to their label ----
    HorizontalScrollView hs = new HorizontalScrollView(a); hs.setHorizontalScrollBarEnabled(false);
    chipsRow = U.row(a); chipsRow.setPadding(T.dp(a, 16), T.dp(a, 6), T.dp(a, 16), T.dp(a, 6)); hs.addView(chipsRow);
    LinearLayout hsWrap = U.col(a); hsWrap.addView(hs); body.addView(hsWrap, lpm(6));
    TextView plain = chipFor(null, "حساب عادي"); chipsRow.addView(plain);
    for (Tier t : m.tiers) chipsRow.addView(chipFor(t, t.label));
    // ---- selected tier detail ----
    Tier t = selected();
    if (t != null) {
      LinearLayout d = U.col(a); d.setPadding(T.dp(a, 16), T.dp(a, 8), T.dp(a, 16), 0);
      d.addView(V.tv(a, V.n(t.days) + " يوماً · " + V.n(fmt(t.priceEgp)) + " ج.م", 15, DT.goldText, 700, 22));
      d.addView(V.tv(a, "الأسعار من المتجر وتُحدَّث تلقائياً.", 12.5f, DT.muted, 400, 18), U.lpm(-2, -2, 2));
      body.addView(d);
      LinearLayout list = U.col(a); list.setPadding(0, T.dp(a, 10), 0, 0); body.addView(list);
      int i = 1;
      for (String inc : t.includes) list.addView(benefit(i++, inc));
      if (!t.includes.isEmpty()) body.addView(V.tv(a, "بعض التطبيقات المميزة تتطلب حداً أدنى من العضوية للتحميل.", 12.5f, DT.muted, 400, 18), lpm(12));
      if (!m.stacking.isEmpty()) body.addView(V.note(a, m.stacking, false), lpm(10));
    }
    syncCta();
  }
  static String fmt(double v) { return v == Math.rint(v) ? String.format(Locale.US, "%.0f", v) : String.format(Locale.US, "%.2f", v); }
  TextView chipFor(Tier t, String label) {
    boolean on = t == null ? sel.isEmpty() : t.tier.equals(sel);
    TextView c = U.tvc(a, label, 13.5f, on ? DT.goldText : DT.text, 600);
    c.setGravity(Gravity.CENTER); c.setSingleLine(true); c.setPadding(T.dp(a, 14), T.dp(a, 9), T.dp(a, 14), T.dp(a, 9));
    c.setBackground(V.bgd(a, on ? DT.goldTint : DT.surface, 999, on ? DT.gold : DT.line));
    c.setOnClickListener(v -> { sel = t == null ? "" : t.tier; render(); }); U.press(c);
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2); p.setMarginEnd(T.dp(a, 8)); c.setLayoutParams(p);
    return c;
  }
  View benefit(int n, String text) {
    LinearLayout r = U.row(a); r.setPadding(T.dp(a, 16), T.dp(a, 8), T.dp(a, 16), T.dp(a, 8));
    TextView num = U.tvc(a, String.valueOf(n), 12, DT.onGold, 700); num.setGravity(Gravity.CENTER); num.setBackground(V.bgd(a, DT.gold, 999, 0));
    r.addView(num, new LinearLayout.LayoutParams(T.dp(a, 22), T.dp(a, 22)));
    TextView tx = V.tv(a, text, 14, DT.text, 400, 22); tx.setPadding(T.dp(a, 10), 0, 0, 0); r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
    View line = new View(a); line.setBackgroundColor(DT.line);
    LinearLayout wrap = U.col(a); wrap.addView(r); LinearLayout.LayoutParams lp = U.lp(-1, 1); lp.leftMargin = T.dp(a, 16); lp.rightMargin = T.dp(a, 16); wrap.addView(line, lp);
    return wrap;
  }
  void syncCta() {
    if (cta == null) return;
    Tier t = selected();
    if (reason != null) reason.setVisibility(View.GONE);
    if (t == null) { V.disabled(cta, a); cta.setText("اختر عضوية"); return; }
    String verb = t.held ? "تجديد " : "ترقية إلى ";
    cta.setText(verb + t.label + " · " + V.n(fmt(t.priceEgp)) + " ج.م");
    boolean afford = m.wallet == null || m.wallet.balanceUsd >= t.priceUsd;
    if (afford) {
      cta.setBackground(V.bgd(a, DT.gold, 14, 0)); cta.setTextColor(DT.onGold); cta.setClickable(true); cta.setOnClickListener(v -> confirm(t));
    }
    else {
      V.disabled(cta, a);
      if (reason != null) { reason.setText("رصيد المحفظة لا يكفي: لديك " + V.n("$" + String.format(Locale.US, "%.2f", m.wallet == null ? 0 : m.wallet.balanceUsd)) + " والسعر " + V.n("$" + String.format(Locale.US, "%.2f", t.priceUsd)) + ". أضف رصيداً من المتجر أولاً."); reason.setVisibility(View.VISIBLE); }
    }
  }
  void confirm(Tier t) {
    LinearLayout box = V.sheetBox(a, "تأكيد الشراء");
    box.addView(V.kv(a, "العضوية", t.label), U.lpm(-1, -2, 2));
    box.addView(V.kv(a, "المدة", V.n(t.days) + " يوماً"), U.lpm(-1, -2, 6));
    box.addView(V.kv(a, "السعر", V.n(fmt(t.priceEgp)) + " ج.م", DT.goldText), U.lpm(-1, -2, 6));
    double after = (m.wallet == null ? 0 : m.wallet.balanceUsd) - t.priceUsd;
    box.addView(V.kv(a, "الرصيد بعد الشراء", V.n("$" + String.format(Locale.US, "%.2f", after)), after < 0 ? DT.bad : DT.text), U.lpm(-1, -2, 6));
    if (!m.stacking.isEmpty()) box.addView(V.tv(a, m.stacking, 12.5f, DT.muted, 400, 18), U.lpm(-1, -2, 8));
    TextView ok = V.goldBtn(a, "تأكيد ودفع " + V.n(fmt(t.priceEgp)) + " ج.م", null);
    ok.setOnClickListener(v -> {
      V.disabled(ok, a);
      Net.async(() -> DevData.api.membershipBuy(t.tier), new Net.Cb<MemberBought>() {
        public void ok(MemberBought b) { a.dismissSheet(); Toast.makeText(a, "تم تفعيل " + b.membership.label, Toast.LENGTH_LONG).show(); sel = ""; load(); }
        public void fail(String e) { ok.setBackground(V.bgd(a, DT.gold, 14, 0)); ok.setTextColor(DT.onGold); Toast.makeText(a, e == null ? "تعذّر إتمام الشراء" : e, Toast.LENGTH_LONG).show(); }
      });
    });
    box.addView(ok, U.lpm(-1, T.dp(a, 52), 12));
    box.addView(V.secBtn(a, "إلغاء", v -> a.dismissSheet()), U.lpm(-1, T.dp(a, 48), 8));
    a.showSheet(box);
  }
  LinearLayout.LayoutParams lpm(int top) { LinearLayout.LayoutParams p = U.lpm(-1, -2, top); p.leftMargin = T.dp(a, 16); p.rightMargin = T.dp(a, 16); return p; }
}
