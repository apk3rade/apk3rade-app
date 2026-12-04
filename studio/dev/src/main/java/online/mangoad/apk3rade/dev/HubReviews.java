package online.mangoad.apk3rade.dev;

import android.view.View;
import android.widget.*;
import java.util.*;
import online.mangoad.core.*;
import online.mangoad.apk3rade.dev.DevData.*;

/** التقييمات inside the hub (spec screen 7): rating hero with breakdown, filter chips, comment blocks, reply via sheet. */
final class HubReviews extends DScreen {
  final App app; LinearLayout body; List<Review> revs; boolean err; String errMsg; int filter; // 0 الكل 1 بلا رد 2 خمس نجوم
  HubReviews(App x) { app = x; }
  @Override View create() {
    ScrollView sv = new ScrollView(a); body = U.col(a); body.setPadding(0, 0, 0, T.dp(a, 24)); sv.addView(body);
    render();
    Net.async(() -> DevData.api.reviews(app.pkg), new Net.Cb<List<Review>>() { public void ok(List<Review> l) { revs = l; err = false; render(); } public void fail(String e) { err = true; errMsg = e; render(); } });
    return sv;
  }
  void render() {
    if (body == null) return; body.removeAllViews();
    if (revs == null) { body.addView(err ? U.state(a, R.drawable.ic_wifi_off, true, "تعذّر تحميل التقييمات", errMsg, "إعادة المحاولة", this::reload, null, null) : V.tv(a, "جارٍ التحميل", 14, DT.muted, 400), lpm(32)); return; }
    // hero: rating + stars + count + bars
    FrameLayout hero = V.hero(a); LinearLayout hc = U.col(a); hero.addView(hc);
    LinearLayout right = U.col(a); right.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
    right.addView(V.tv(a, app.ratingCount == 0 ? "-" : V.n(String.format(Locale.US, "%.1f", app.rating)), 40, DT.ink, 700, 44));
    right.addView(V.tv(a, ReviewsUi.stars((int) Math.round(app.rating)), 15, DT.acc, 400, 20));
    right.addView(V.tv(a, V.n(app.ratingCount) + " تقييماً", 13, DT.muted, 500, 18));
    LinearLayout top = U.row(a); top.setGravity(android.view.Gravity.CENTER); top.addView(right);
    hc.addView(top);
    body.addView(hero, lpm(14));
    // filter chips
    int un = 0; for (Review r : revs) if (r.reply == null) un++;
    LinearLayout chips = U.row(a); chips.setPadding(T.dp(a, 16), T.dp(a, 12), T.dp(a, 16), 0);
    String[] labels = {"الكل · " + V.n(revs.size()), "بلا رد · " + V.n(un), "الأدنى أولاً"};
    for (int i = 0; i < 3; i++) {
      final int k = i; TextView c = U.tvc(a, labels[i], 13, k == filter ? DT.onAcc : DT.text, 600); c.setGravity(android.view.Gravity.CENTER); c.setPadding(T.dp(a, 14), T.dp(a, 8), T.dp(a, 14), T.dp(a, 8));
      c.setBackground(V.bgd(a, k == filter ? DT.acc : DT.surface, 999, k == filter ? 0 : DT.line));
      c.setOnClickListener(v -> { filter = k; render(); }); U.press(c);
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2); p.setMarginEnd(T.dp(a, 8)); chips.addView(c, p);
    }
    body.addView(chips);
    // list
    int shown = 0;
    List<Review> list = new ArrayList<>(revs);
    if (filter == 2) Collections.sort(list, (x, y) -> Integer.compare(x.stars, y.stars));
    for (Review r : list) {
      if (filter == 1 && r.reply != null) continue;
      body.addView(ReviewsUi.comment(a, r, app, this::render)); shown++;
      View line = new View(a); line.setBackgroundColor(DT.line); LinearLayout.LayoutParams lp = U.lp(-1, 1); lp.leftMargin = T.dp(a, 16); lp.rightMargin = T.dp(a, 16); body.addView(line, lp);
    }
    if (shown == 0) body.addView(V.tv(a, revs.isEmpty() ? "لا توجد تقييمات بعد." : "لا تقييمات ضمن هذا التصفية.", 14, DT.muted, 400), lpm(16));
  }
  void reload() { err = false; revs = null; render(); Net.async(() -> DevData.api.reviews(app.pkg), new Net.Cb<List<Review>>() { public void ok(List<Review> l) { revs = l; render(); } public void fail(String e) { err = true; errMsg = e; render(); } }); }
  LinearLayout.LayoutParams lpm(int top) { LinearLayout.LayoutParams p = U.lpm(-1, -2, top); p.leftMargin = T.dp(a, 16); p.rightMargin = T.dp(a, 16); return p; }
}
