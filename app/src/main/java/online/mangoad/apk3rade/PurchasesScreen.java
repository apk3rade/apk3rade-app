package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.List;

/** The account's purchases: what is active on it, and the state of each request (pending, approved, rejected). */
final class PurchasesScreen extends Screen {
  FrameLayout root; List<String[]> owned; List<Acct.Req> reqs; String err = ""; boolean done;
  @Override boolean top() { return true; }
  @Override View create() { root = new FrameLayout(a); title = "مشترياتي"; paint(); load(); return root; }
  void load() {
    done = false; err = ""; paint();
    Net.async(() -> { try { return new Object[]{Acct.entitlements(), Acct.purchaseStatus()}; } catch (Acct.Err e) { throw new RuntimeException(e.code); } }, new Net.Cb<Object[]>() {
      @SuppressWarnings("unchecked") public void ok(Object[] r) { owned = (List<String[]>) r[0]; reqs = (List<Acct.Req>) r[1]; done = true; err = ""; paint(); }
      public void fail(String e) { done = true; err = e; paint(); }
    });
  }
  void paint() {
    Context c = a; root.removeAllViews();
    LinearLayout page = U.col(c);
    page.addView(U.appBar(c, "مشترياتي", () -> a.pop(), R.drawable.ic_refresh, v -> load()));
    if (!done) {
      ProgressBar pb = new ProgressBar(c); pb.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(T.primary));
      FrameLayout f = new FrameLayout(c); f.addView(pb, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER)); page.addView(f, new LinearLayout.LayoutParams(-1, 0, 1));
    } else if (!err.isEmpty()) {
      page.addView(U.errorView(c, Acct.ar(err), () -> load()), new LinearLayout.LayoutParams(-1, 0, 1));
    } else if (owned.isEmpty() && reqs.isEmpty()) {
      page.addView(empty(c), new LinearLayout.LayoutParams(-1, 0, 1));
    } else {
      ScrollView sv = new ScrollView(c); LinearLayout col = U.col(c); col.setPadding(T.dp(c, 16), T.dp(c, 4), T.dp(c, 16), T.dp(c, 24));
      if (!owned.isEmpty()) {
        col.addView(U.section(c, "نسخ مفعّلة على حسابك", null, 0, null));
        for (final String[] o : owned) col.addView(card(c, o[1].isEmpty() ? o[0] : o[1], o[2], "مفعّلة", T.success, R.drawable.ic_check, "", "", o[0]), U.lpm(-1, -2, 8));
      }
      if (!reqs.isEmpty()) {
        col.addView(U.section(c, "طلبات الشراء", null, 0, null), owned.isEmpty() ? U.lp(-1, -2) : U.lpm(-1, -2, 20));
        for (Acct.Req q : reqs) {
          boolean ap = "approved".equals(q.status), rj = "rejected".equals(q.status);
          String icon = ""; for (String[] o : owned) if (o[0].equals(q.slug)) icon = o[2];
          col.addView(card(c, q.name.isEmpty() ? q.slug : q.name, icon, ap ? "اتفعّلت" : rj ? "اترفض" : "بيتراجع", ap ? T.success : rj ? T.danger : T.warning, ap ? R.drawable.ic_check : rj ? R.drawable.ic_close : R.drawable.ic_clock, detail(q), q.note, q.slug), U.lpm(-1, -2, 8));
        }
      }
      sv.addView(col); page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    }
    root.addView(page);
  }
  static String detail(Acct.Req q) {
    StringBuilder b = new StringBuilder();
    if (!q.amount.isEmpty()) { try { b.append(Acct.price(Double.parseDouble(q.amount), q.currency)); } catch (Exception e) { b.append(q.amount); } }
    String d = Fmt.dateFull(q.date); if (!d.isEmpty()) { if (b.length() > 0) b.append(" · "); b.append(d); }
    return b.toString();
  }
  View empty(Context c) {
    LinearLayout b = U.col(c); b.setGravity(Gravity.CENTER); b.setPadding(T.dp(c, 32), 0, T.dp(c, 32), T.dp(c, 48));
    FrameLayout ring = new FrameLayout(c); ring.setBackground(U.bg(c, T.tint, 999, 0));
    ring.addView(U.icon(c, R.drawable.ic_cube, T.link, 30), new FrameLayout.LayoutParams(T.dp(c, 30), T.dp(c, 30), Gravity.CENTER));
    b.addView(ring, new LinearLayout.LayoutParams(T.dp(c, 72), T.dp(c, 72)));
    TextView h = U.tv(c, "لسه ماشتريتش حاجة", 18, T.text, 700, 26); h.setGravity(Gravity.CENTER); h.setTextAlignment(View.TEXT_ALIGNMENT_CENTER); b.addView(h, U.lpm(-1, -2, 16));
    TextView s = U.tv(c, "أي نسخة كاملة تشتريها من المتجر هتظهر هنا، وتشوف حالة كل طلب.", 14.5f, T.muted, 400, 22); s.setGravity(Gravity.CENTER); s.setTextAlignment(View.TEXT_ALIGNMENT_CENTER); b.addView(s, U.lpm(-1, -2, 6));
    return b;
  }
  View card(Context c, String name, String icon, String state, int color, int stateIcon, String sub, String note, final String slug) {
    LinearLayout b = U.col(c); b.setPadding(T.dp(c, 14), T.dp(c, 12), T.dp(c, 14), T.dp(c, 12)); b.setBackground(U.bg(c, T.surface, 16, T.line));
    LinearLayout t = U.row(c); t.setGravity(Gravity.CENTER_VERTICAL);
    ImageView ic = Cards.iconView(c, 44); if (icon != null && !icon.isEmpty()) Net.image(ic, icon, 160); ic.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    t.addView(ic, new LinearLayout.LayoutParams(T.dp(c, 44), T.dp(c, 44)));
    LinearLayout m = U.col(c); m.setPaddingRelative(T.dp(c, 12), 0, T.dp(c, 8), 0);
    m.addView(U.tv(c, name, 15.5f, T.text, 600, 22));
    if (!sub.isEmpty()) m.addView(U.caption(c, sub), U.lpm(-1, -2, 1));
    t.addView(m, new LinearLayout.LayoutParams(0, -2, 1));
    LinearLayout chip = U.row(c); chip.setGravity(Gravity.CENTER_VERTICAL); chip.setPadding(T.dp(c, 10), T.dp(c, 5), T.dp(c, 10), T.dp(c, 5)); chip.setBackground(U.bg(c, T.bg, 999, color));
    chip.addView(U.icon(c, stateIcon, color, 13), new LinearLayout.LayoutParams(T.dp(c, 13), T.dp(c, 13)));
    LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-2, -2); cp.setMarginStart(T.dp(c, 5)); chip.addView(U.tv(c, state, 12.5f, color, 700, 18), cp);
    t.addView(chip);
    b.addView(t);
    if (note != null && !note.isEmpty()) {
      LinearLayout nb = U.col(c); nb.setPadding(T.dp(c, 12), T.dp(c, 8), T.dp(c, 12), T.dp(c, 8)); nb.setBackground(U.bg(c, T.bg, 10, T.line));
      nb.addView(U.tv(c, "ملاحظة الإدارة", 12, T.muted, 600, 16)); nb.addView(U.tv(c, note, 14, T.text, 400, 21), U.lpm(-1, -2, 2));
      b.addView(nb, U.lpm(-1, -2, 10));
    }
    b.setMinimumHeight(T.dp(c, 64));
    if (slug != null && !slug.isEmpty()) { b.setOnClickListener(v -> a.push(new DetailScreen(slug, null))); U.press(b); }
    b.setContentDescription(name + "، " + state + (sub.isEmpty() ? "" : "، " + sub) + (note == null || note.isEmpty() ? "" : "، ملاحظة الإدارة: " + note));
    return b;
  }
}
