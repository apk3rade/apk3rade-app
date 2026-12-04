package online.mangoad.apk3rade.dev;

import android.view.View;
import android.widget.*;
import java.util.*;
import online.mangoad.core.*;
import online.mangoad.apk3rade.dev.DevData.App;

/** App hub: header + 6-tab strip (الرئيسية، الإحصاءات، التعديل، الإصدارات، الترويج، التقييمات) over inner screens. Bottom nav stays visible (spec section 1). */
final class HubScreen extends DScreen {
  final App app; int tab; final DScreen[] inner = new DScreen[6]; FrameLayout content; LinearLayout strip;
  static final String[] TABS = {"الرئيسية", "الإحصاءات", "التعديل", "الإصدارات", "الترويج", "التقييمات"};
  HubScreen(App x) { app = x; }
  @Override View create() {
    LinearLayout page = U.col(a); page.setBackgroundColor(DT.bg);
    // header: back chevron, icon 44, name + meta, status pill
    LinearLayout h = U.row(a); h.setMinimumHeight(T.dp(a, 60)); h.setPadding(T.dp(a, 8), 0, T.dp(a, 16), 0);
    h.addView(U.iconBtn(a, R.drawable.ic_chev_right, DT.text, 22, v -> a.pop()));
    h.addView(V.iconTile(a, app.name, 44, app.icon), new LinearLayout.LayoutParams(T.dp(a, 44), T.dp(a, 44)));
    LinearLayout m = U.col(a); m.setPadding(T.dp(a, 10), 0, T.dp(a, 10), 0);
    TextView nm = V.tv(a, app.name, 16.5f, DT.text, 700, 22);
    nm.setSingleLine(!DT.bigText(a)); nm.setMaxLines(DT.bigText(a) ? 2 : 1); nm.setEllipsize(android.text.TextUtils.TruncateAt.END); m.addView(nm);
    // at large scale the meta line keeps only the version: the download count is on the hero anyway
    String metaTxt = DT.bigText(a) ? "الإصدار " + V.n(app.version) : "الإصدار " + V.n(app.version) + " · " + V.n(app.downloads) + " تنزيل";
    TextView sub = V.tv(a, metaTxt, 12.5f, DT.muted, 500, 18);
    sub.setSingleLine(true); sub.setEllipsize(android.text.TextUtils.TruncateAt.END); m.addView(sub);
    h.addView(m, new LinearLayout.LayoutParams(0, -2, 1));
    h.addView(V.statusPill(a, app.status));
    page.addView(h);
    // tab strip: 6 equal cells, gold underline on active
    strip = U.row(a); strip.setMinimumHeight(T.dp(a, 46));
    for (int i = 0; i < 6; i++) {
      final int k = i; LinearLayout cell = U.col(a); cell.setGravity(android.view.Gravity.CENTER); cell.setMinimumHeight(T.dp(a, 46));
      TextView t = U.tvc(a, TABS[i], 11.5f, DT.muted, 600); t.setSingleLine(true); t.setEllipsize(android.text.TextUtils.TruncateAt.END);
      t.setTextAlignment(android.view.View.TEXT_ALIGNMENT_CENTER); t.setPadding(T.dp(a, 2), 0, T.dp(a, 2), 0); cell.addView(t);
      View ul = new View(a); cell.addView(ul, new LinearLayout.LayoutParams(-1, T.dp(a, 2.5f)));
      cell.setOnClickListener(v -> select(k)); U.press(cell);
      LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, -1, 1); strip.addView(cell, cp);
    }
    View sb = new View(a); sb.setBackgroundColor(DT.line);
    page.addView(strip, U.lp(-1, -2)); page.addView(sb, U.lp(-1, 1));
    content = new FrameLayout(a); page.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
    select(0);
    return page;
  }
  void select(int k) {
    tab = k;
    for (int i = 0; i < 6; i++) {
      LinearLayout cell = (LinearLayout) strip.getChildAt(i); TextView t = (TextView) cell.getChildAt(0); View ul = cell.getChildAt(1);
      boolean on = i == k; t.setTextColor(on ? DT.accText : DT.muted); t.setTypeface(T.face(on ? 700 : 600)); ul.setBackgroundColor(on ? DT.acc : 0);
    }
    if (inner[k] == null) { inner[k] = make(k); inner[k].a = a; }
    content.removeAllViews(); content.addView(view(inner[k])); inner[k].onShow();
  }
  View view(DScreen s) { if (s.view == null) s.view = s.create(); return s.view; }
  DScreen make(int k) {
    switch (k) {
      case 0: return new HubHome(app, this);
      case 1: return new HubStats(app);
      case 2: return new HubEdit(app);
      case 3: return new HubVersions(app);
      case 4: return new HubPromo(app);
      default: return new HubReviews(app);
    }
  }
}
