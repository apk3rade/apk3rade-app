package online.mangoad.apk3rade.dev;

import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.*;
import online.mangoad.core.*;
import online.mangoad.apk3rade.dev.DevData.*;

/** المحفظة (spec screen 10) on GET wallet + payouts: real balance, withdrawable split, transactions, payout sheet. */
final class WalletScreen extends DScreen {
  LinearLayout body; Wallet w; Payouts pay; boolean err; String errMsg; boolean loaded;
  @Override View create() {
    LinearLayout page = U.col(a); page.setBackgroundColor(DT.bg);
    LinearLayout head = U.row(a); head.setPadding(T.dp(a, 16), T.dp(a, 14), T.dp(a, 16), T.dp(a, 6));
    head.addView(V.tv(a, "المحفظة", 24, DT.text, 700, 30));
    page.addView(head);
    ScrollView sv = new ScrollView(a); body = U.col(a); body.setPadding(0, 0, 0, T.dp(a, 24)); sv.addView(body); page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    render(); load();
    return page;
  }
  @Override void onShow() { if (loaded) load(); }
  void load() {
    loaded = true;
    Net.async(() -> DevData.api.wallet(1), new Net.Cb<Wallet>() { public void ok(Wallet x) { w = x; render(); } public void fail(String e) { err = true; errMsg = e; render(); } });
    Net.async(() -> DevData.api.payouts(), new Net.Cb<Payouts>() { public void ok(Payouts p) { pay = p; render(); } public void fail(String e) { } });
  }
  void render() {
    if (body == null) return; body.removeAllViews();
    if (w == null) { body.addView(err ? U.state(a, R.drawable.ic_wifi_off, true, "تعذّر تحميل المحفظة", errMsg, "إعادة المحاولة", () -> { err = false; render(); load(); }, null, null) : V.tv(a, "جارٍ التحميل", 14, DT.muted, 400), lpm(32)); return; }
    FrameLayout hero = V.hero(a); LinearLayout hc = U.col(a); hero.addView(hc);
    hc.addView(V.tv(a, "الرصيد المتاح", 13, DT.muted, 500));
    hc.addView(V.tv(a, V.n("$" + String.format(Locale.US, "%,.2f", w.balanceUsd)), 40, DT.ink, 700, 44), U.lpm(-2, -2, 2));
    LinearLayout btns = U.row(a); btns.setPadding(0, T.dp(a, 14), 0, 0);
    TextView out = V.goldBtn(a, "طلب سحب", v -> payoutSheet()); btns.addView(out, new LinearLayout.LayoutParams(0, T.dp(a, 48), 1));
    TextView mem = V.secBtn(a, "شراء عضوية", v -> a.push(new MembershipScreen())); LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(0, T.dp(a, 48), 1); mp.setMarginStart(T.dp(a, 10)); btns.addView(mem, mp);
    hc.addView(btns);
    body.addView(hero, lpm(8));
    body.addView(adsCard(), lpm(12));
    if (w.creditUsd > 0) body.addView(V.note(a, "من رصيدك " + V.n("$" + String.format(Locale.US, "%.2f", w.creditUsd)) + " رصيد إضافة غير قابل للسحب. القابل للسحب " + V.n("$" + String.format(Locale.US, "%.2f", w.withdrawableUsd)) + ".", false), lpm(12));
    if (pay != null && !pay.list.isEmpty()) {
      Payout last = pay.list.get(0);
      if ("pending".equals(last.status)) body.addView(V.note(a, "طلب سحب " + V.n(last.amountLocal) + " قيد المراجعة. الرصيد المتاح محسوب بعد خصمه.", true), lpm(10));
    }
    body.addView(V.sectionHead(a, "آخر الحركات", null, null), lpm(14));
    if (w.tx.isEmpty()) body.addView(emptyTx(), lpm(8));
    for (Tx t : w.tx) body.addView(txRow(t, w.egpRate));
    body.addView(V.tv(a, "كل المبالغ بالدولار الأمريكي. التحويل للجنيه للعرض فقط، ويُحسب بسعر " + V.n(String.format(Locale.US, "%.0f", w.egpRate)) + " ج.م للدولار.", 12, DT.muted, 400, 18), lpm(14));
  }
  /** v0.6.0: the ads credit lives next to the money, because that is what it is. */
  View adsCard() {
    LinearLayout c = U.col(a); c.setPadding(T.dp(a, 16), T.dp(a, 14), T.dp(a, 16), T.dp(a, 14));
    c.setBackground(V.bgd(a, DT.elev, 16, DT.line));
    LinearLayout r = U.row(a);
    LinearLayout m = U.col(a);
    m.addView(V.tv(a, "رصيد الإعلانات", 15, DT.text, 700, 20));
    m.addView(V.tv(a, "اشحنه واستخدمه في إعلانات تطبيقاتك داخل المتجر", 12.5f, DT.muted, 500, 18));
    r.addView(m, new LinearLayout.LayoutParams(0, -2, 1));
    TextView go = V.secBtn(a, "اشحن", v -> a.push(new AdsScreen()));
    LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-2, T.dp(a, 40)); gp.setMarginStart(T.dp(a, 10)); r.addView(go, gp);
    c.addView(r);
    c.setOnClickListener(v -> a.push(new AdsScreen())); U.press(c);
    return c;
  }
  View txRow(Tx t, double rate) {
    LinearLayout r = U.row(a); r.setMinimumHeight(T.dp(a, 56)); r.setPadding(T.dp(a, 16), T.dp(a, 8), T.dp(a, 16), T.dp(a, 8));
    FrameLayout tile = new FrameLayout(a); tile.setBackground(V.bgd(a, "credit".equals(t.direction) ? DT.okT : DT.elev, 12, 0));
    tile.addView(U.icon(a, "credit".equals(t.direction) ? R.drawable.ic_download : R.drawable.ic_upload, "credit".equals(t.direction) ? DT.ok : DT.muted, 18), new FrameLayout.LayoutParams(T.dp(a, 18), T.dp(a, 18), Gravity.CENTER));
    r.addView(tile, new LinearLayout.LayoutParams(T.dp(a, 38), T.dp(a, 38)));
    LinearLayout m = U.col(a); m.setPadding(T.dp(a, 12), 0, 0, 0);
TextView titleT = V.tv(a, txLabel(t), 15, DT.text, 600, 20);
    titleT.setSingleLine(true); titleT.setEllipsize(android.text.TextUtils.TruncateAt.END); m.addView(titleT);
    String st = "pending".equals(t.status) ? "قيد المراجعة" : "rejected".equals(t.status) ? "مرفوضة" : "";
    // at large text the status word is the part that matters, so it drops to its own line instead of being ellipsized away
    String sub = st.isEmpty() ? t.createdAt : (DT.bigText(a) ? t.createdAt + "\n" + st : t.createdAt + " · " + st);
TextView subT = V.tv(a, sub, 12.5f, DT.muted, 500, 18);
    subT.setMaxLines(DT.bigText(a) ? 2 : 1);
    subT.setSingleLine(!DT.bigText(a)); subT.setEllipsize(android.text.TextUtils.TruncateAt.END); m.addView(subT);
    r.addView(m, new LinearLayout.LayoutParams(0, -2, 1));
    // the wallet's display currency is the Egyptian pound: every movement is shown in EGP, dollars only as a sub-line
    String amt = ("credit".equals(t.direction) ? "+" : "−") + V.n("$" + String.format(Locale.US, "%.2f", t.amountUsd));
    LinearLayout am = U.col(a); am.setGravity(Gravity.END);
    am.addView(V.tv(a, amt, 15, "credit".equals(t.direction) ? DT.ok : DT.text, 700));
    if (t.amountLocal != null && !t.amountLocal.trim().isEmpty()) {
      TextView loc = V.tv(a, t.amountLocal, 11.5f, DT.muted, 500); loc.setGravity(Gravity.END); am.addView(loc);
    }
    r.addView(am);
    View line = new View(a); line.setBackgroundColor(DT.line);
    LinearLayout wrap = U.col(a); wrap.addView(r); LinearLayout.LayoutParams lp = U.lp(-1, 1); lp.leftMargin = T.dp(a, 16); lp.rightMargin = T.dp(a, 16); wrap.addView(line, lp);
    return wrap;
  }
  /** A zero balance is a real state with a reason, not a blank area. */
  View emptyTx() {
    LinearLayout c = U.col(a); c.setPadding(T.dp(a, 16), T.dp(a, 18), T.dp(a, 16), T.dp(a, 18)); c.setBackground(V.bgd(a, DT.surface, 14, DT.line));
    c.addView(V.tv(a, "لا توجد حركات بعد", 15, DT.text, 700, 22));
    c.addView(V.tv(a, "الرصيد يزيد من أرباح الترويج والمبيعات، ويُسحب إلى فودافون كاش بالجنيه. كل حركة ستظهر هنا بالدولار، ومعها المبلغ المحلي عند السحب.", 13, DT.muted, 400, 20), U.lpm(-1, -2, 6));
    TextView go = V.secBtn(a, "اطلب سحباً", v -> payoutSheet());
    c.addView(go, U.lpm(-1, T.dp(a, 46), 12));
    return c;
  }
  static String txLabel(Tx t) {
    if ("payout".equals(t.type)) return "طلب سحب";
    if ("promo".equals(t.type)) return "ترويج تطبيق";
    if ("membership".equals(t.type)) return "عضوية";
    if ("topup".equals(t.type)) return "إضافة رصيد";
    return "تحويل";
  }
  /** Payout sheet: min/max, 11-digit Vodafone Cash, paused state, all rules read from the API. */
  void payoutSheet() {
    Payouts p = pay;
    LinearLayout box = V.sheetBox(a, "طلب سحب");
    if (p == null) { box.addView(V.tv(a, "جارٍ التحميل، حاول بعد لحظة.", 14, DT.muted, 400)); a.showSheet(box); return; }
    PayoutRules ru = p.rules;
    if (ru.paused) {
      box.addView(V.note(a, ru.pauseNote.isEmpty() ? "طلبات السحب متوقفة مؤقتاً." : ru.pauseNote, false));
      box.addView(V.secBtn(a, "إغلاق", v -> a.dismissSheet()), U.lpm(-1, T.dp(a, 48), 12)); a.showSheet(box); return;
    }
    box.addView(V.kv(a, "القابل للسحب", V.n("$" + String.format(Locale.US, "%.2f", w.withdrawableUsd)) + " · " + V.n(String.format(Locale.US, "%,.2f", w.withdrawableUsd * w.egpRate)) + " ج.م", DT.accText), U.lpm(-1, -2, 2));
    V.Field amt = V.field(a, "المبلغ بالدولار", "", "الحد الأدنى $" + V.n(String.format(Locale.US, "%.0f", ru.minUsd)), InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL, 1, 12); amt.et.setTextDirection(View.TEXT_DIRECTION_LTR);
    box.addView(amt.root, U.lpm(-1, -2, 10));
    V.Field num = V.field(a, "رقم فودافون كاش", "", "01xxxxxxxxx", InputType.TYPE_CLASS_PHONE, 1, 11); num.et.setTextDirection(View.TEXT_DIRECTION_LTR);
    box.addView(num.root, U.lpm(-1, -2, 10));
    if (!ru.hint.isEmpty()) box.addView(V.tv(a, ru.hint, 12.5f, DT.muted, 400, 18), U.lpm(-1, -2, 4));
    if (!ru.creditNote.isEmpty()) box.addView(V.note(a, ru.creditNote, false), U.lpm(-1, -2, 8));
    TextView send = V.goldBtn(a, "إرسال الطلب", null);
    send.setOnClickListener(v -> {
      String s = amt.text().replace(',', '.'); double usd;
      try { usd = Double.parseDouble(s); } catch (Exception e) { amt.error("أدخل مبلغاً صحيحاً"); return; }
      if (usd < ru.minUsd) { amt.error("الحد الأدنى $" + V.n(String.format(Locale.US, "%.2f", ru.minUsd))); return; }
      if (usd > ru.maxUsd) { amt.error("الحد الأقصى $" + V.n(String.format(Locale.US, "%.0f", ru.maxUsd))); return; }
      if (usd > w.withdrawableUsd) { amt.error("المبلغ أكبر من الرصيد القابل للسحب"); return; }
      String n = num.text();
      if (!n.matches(ru.regex)) { num.error("رقم فودافون كاش يجب أن يكون 11 رقماً ويبدأ بـ 010 أو 011 أو 012 أو 015"); return; }
      V.disabled(send, a);
      Net.async(() -> DevData.api.payoutRequest(usd, n), new Net.Cb<PayoutMade>() {
        public void ok(PayoutMade m) { a.dismissSheet(); Toast.makeText(a, "تم إرسال طلب السحب، وهو قيد المراجعة الآن", Toast.LENGTH_LONG).show(); load(); }
        public void fail(String e) { send.setBackground(V.bgd(a, DT.acc, 14, 0)); send.setTextColor(DT.onAcc); amt.error(e == null ? "تعذّر إرسال الطلب" : e); }
      });
    });
    box.addView(send, U.lpm(-1, T.dp(a, 52), 12));
    box.addView(V.tv(a, "لا تُوجد رسوم سحب. يُحوّل المبلغ إلى فودافون كاش بعد المراجعة.", 12.5f, DT.muted, 400, 18), U.lpm(-1, -2, 8));
    a.showSheet(box);
  }
  LinearLayout.LayoutParams lpm(int top) { LinearLayout.LayoutParams p = U.lpm(-1, -2, top); p.leftMargin = T.dp(a, 16); p.rightMargin = T.dp(a, 16); return p; }
}
