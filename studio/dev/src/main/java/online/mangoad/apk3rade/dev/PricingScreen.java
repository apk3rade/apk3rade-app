package online.mangoad.apk3rade.dev;

import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.*;
import online.mangoad.core.*;
import online.mangoad.apk3rade.dev.DevData.*;

/**
 * سعر التطبيق: whether one of the developer's own apps is free or paid, and its price.
 * The app only sends what the developer typed; the server decides what is allowed.
 */
final class PricingScreen extends DScreen {
  final App app; LinearLayout body, bar; V.Field f; TextView save;
  boolean paid, busy; String msg = "", priceText, cur;
  double price;

  PricingScreen(App app) {
    this.app = app; this.paid = app.paid; this.price = app.price;
    this.cur = app.currency == null || app.currency.isEmpty() ? "EGP" : app.currency;
    this.priceText = app.price > 0 ? (Math.abs(app.price - Math.rint(app.price)) < 0.005 ? String.valueOf((long) Math.rint(app.price)) : String.format(Locale.US, "%.2f", app.price)) : "";
  }

  @Override View create() {
    LinearLayout page = U.col(a); page.setBackgroundColor(DT.bg);
    page.addView(U.appBar(a, "سعر التطبيق", () -> a.pop(), 0, null));
    ScrollView sv = new ScrollView(a); body = U.col(a); body.setPadding(0, 0, 0, T.dp(a, 24)); sv.addView(body);
    page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    bar = U.col(a); bar.setBackgroundColor(DT.bg); bar.setPadding(T.dp(a, 16), T.dp(a, 8), T.dp(a, 16), T.dp(a, 14));
    page.addView(bar);
    render();
    return page;
  }

  LinearLayout.LayoutParams lpm(int top) { LinearLayout.LayoutParams p = U.lpm(-1, -2, top); p.leftMargin = T.dp(a, 16); p.rightMargin = T.dp(a, 16); return p; }

  String curLabel() { return cur.equals("EGP") ? "جنيه" : cur; }

  void render() {
    if (body == null) return;
    if (f != null) priceText = f.text();
    body.removeAllViews();

    LinearLayout card = U.row(a); card.setPadding(T.dp(a, 16), T.dp(a, 12), T.dp(a, 16), T.dp(a, 12));
    card.addView(V.iconTile(a, app.name, 44, app.icon), new LinearLayout.LayoutParams(T.dp(a, 44), T.dp(a, 44)));
    LinearLayout m = U.col(a); m.setPadding(T.dp(a, 12), 0, 0, 0);
    m.addView(V.tv(a, app.name, 16, DT.text, 700, 22));
    m.addView(V.tv(a, app.pkg, 12.5f, DT.muted, 500, 18));
    card.addView(m, new LinearLayout.LayoutParams(0, -2, 1));
    body.addView(card, lpm(10));

    body.addView(V.sectionHead(a, "نوع التطبيق", null, null), lpm(14));
    LinearLayout seg = U.row(a);
    seg.addView(segBtn("مجاني", !paid, v -> { priceText = f != null ? f.text() : priceText; paid = false; msg = ""; render(); }), new LinearLayout.LayoutParams(0, T.dp(a, 46), 1));
    LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(0, T.dp(a, 46), 1); p2.setMarginStart(T.dp(a, 10));
    seg.addView(segBtn("مدفوع", paid, v -> { priceText = f != null ? f.text() : priceText; paid = true; msg = ""; render(); }), p2);
    body.addView(seg, lpm(4));

    if (paid) {
      f = V.field(a, "السعر (" + curLabel() + ")", priceText, "مثال: 15", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL, 1, 8);
      body.addView(f.root, lpm(14));
      body.addView(V.note(a, "السعر بيظهر للمستخدم مكان زرار «تثبيت» في المتجر، ومحدش يقدر ينزّل التطبيق غير اللي اشتراه. المتجر بياخد 20% وانت بتاخد 80% من كل بيعة.", false), lpm(10));
    } else {
      f = null;
      body.addView(V.note(a, "التطبيق مجاني لكل المستخدمين، وزرار «تثبيت» شغال عادي.", false), lpm(10));
    }
    if (!msg.isEmpty()) body.addView(V.tv(a, msg, 13, DT.bad, 500, 18), lpm(10));

    if (bar != null) {
      bar.removeAllViews();
      save = V.goldBtn(a, busy ? "بنحفظ…" : "حفظ", v -> commit());
      if (busy) V.disabled(save, a);
      bar.addView(save, U.lp(-1, T.dp(a, 52)));
    }
  }

  TextView segBtn(String label, boolean on, View.OnClickListener l) {
    TextView t = V.tv(a, label, 15, on ? DT.onGold : DT.text, 700);
    t.setGravity(Gravity.CENTER);
    t.setBackground(V.bgd(a, on ? DT.gold : DT.elev, 12, on ? 0 : DT.line));
    t.setOnClickListener(l); U.press(t);
    return t;
  }

  void commit() {
    if (busy) return;
    msg = "";
    double v = 0;
    if (paid) {
      String t = f == null ? priceText : f.text();
      try { v = Double.parseDouble(t.replace(",", ".")); } catch (Exception e) { v = 0; }
      if (v <= 0) { if (f != null) f.error("اكتب سعر أكبر من صفر"); msg = "السعر لازم يكون أكبر من صفر"; return; }
      if (v > 100000) { if (f != null) f.error("السعر كبير أوي"); return; }
    }
    busy = true; render();
    final double amount = v; final boolean isPaid = paid;
    Net.async(() -> { DevData.api.setPricing(app.pkg, isPaid, amount, cur); return Boolean.TRUE; }, new Net.Cb<Boolean>() {
      public void ok(Boolean b) {
        busy = false; app.paid = isPaid; app.price = isPaid ? amount : 0;
        Toast.makeText(a, isPaid ? "بقى مدفوع · " + V.money(amount, cur) : "بقى مجاني", Toast.LENGTH_SHORT).show();
        a.pop();
      }
      public void fail(String e) { busy = false; msg = e == null || e.isEmpty() ? "مقدرناش نحفظ السعر" : e; render(); }
    });
  }
}
