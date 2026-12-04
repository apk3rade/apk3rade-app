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
    Net.async(() -> { try { return new Object[]{Acct.entitlements(), Acct.purchaseStatus()}; } catch (Acct.Err e) { throw new RuntimeException(e.code); } }, new Net.Cb<Object[]>() {
      @SuppressWarnings("unchecked") public void ok(Object[] r) { owned = (List<String[]>) r[0]; reqs = (List<Acct.Req>) r[1]; done = true; err = ""; paint(); }
      public void fail(String e) { done = true; err = Acct.ar(e); paint(); }
    });
  }
  void paint() {
    Context c = a; root.removeAllViews();
    LinearLayout page = U.col(c);
    page.addView(U.appBar(c, "مشترياتي", () -> a.pop(), 0, null));
    ScrollView sv = new ScrollView(c); LinearLayout col = U.col(c); col.setPadding(T.dp(c, 16), T.dp(c, 8), T.dp(c, 16), T.dp(c, 24));
    if (!done) col.addView(U.body(c, "جاري التحميل…"));
    else if (!err.isEmpty()) col.addView(U.tv(c, err, 14, T.danger, 500, 20));
    else {
      col.addView(U.section(c, "مفعّلة على حسابك", null, 0, null));
      if (owned.isEmpty()) col.addView(U.body(c, "مفيش نسخ مشتراة لسه."), U.lpm(-1, -2, 8));
      for (String[] o : owned) col.addView(row(c, o[1].isEmpty() ? o[0] : o[1], "مفعّلة", T.success, ""), U.lpm(-1, -2, 8));
      col.addView(U.section(c, "طلبات الشراء", null, 0, null), U.lpm(-1, -2, 20));
      if (reqs.isEmpty()) col.addView(U.body(c, "مفيش طلبات."), U.lpm(-1, -2, 8));
      for (Acct.Req q : reqs) {
        boolean ap = "approved".equals(q.status), rj = "rejected".equals(q.status);
        col.addView(row(c, q.name.isEmpty() ? q.slug : q.name, ap ? "تمت الموافقة" : rj ? "مرفوض" : "قيد المراجعة", ap ? T.success : rj ? T.danger : T.warning, q.note), U.lpm(-1, -2, 8));
      }
    }
    sv.addView(col); page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1)); root.addView(page);
  }
  View row(Context c, String name, String state, int color, String note) {
    LinearLayout b = U.col(c); b.setPadding(T.dp(c, 14), T.dp(c, 12), T.dp(c, 14), T.dp(c, 12)); b.setBackground(U.bg(c, T.surface, 14, T.line));
    LinearLayout t = U.row(c); t.setGravity(Gravity.CENTER_VERTICAL);
    t.addView(U.tv(c, name, 15, T.text, 600, 22), new LinearLayout.LayoutParams(0, -2, 1));
    t.addView(U.tv(c, state, 13, color, 700, 18)); b.addView(t);
    if (!note.isEmpty()) b.addView(U.caption(c, note), U.lpm(-1, -2, 4));
    return b;
  }
}
