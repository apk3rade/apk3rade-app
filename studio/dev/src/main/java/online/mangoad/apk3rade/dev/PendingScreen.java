package online.mangoad.apk3rade.dev;

import android.view.View;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import online.mangoad.core.*;
import online.mangoad.apk3rade.dev.DevData.App;

/** تم إرسال الإصدار (spec screen 9): confirmation hero + honest timeline. No 24-hour promise. */
final class PendingScreen extends DScreen {
  final App app; final String version;
  PendingScreen(App x, String v) { app = x; version = v; }
  @Override View create() {
    LinearLayout page = U.col(a); page.setBackgroundColor(DT.bg);
    page.addView(U.appBar(a, "تم إرسال الإصدار", null, 0, null));
    ScrollView sv = new ScrollView(a); LinearLayout body = U.col(a); body.setPadding(T.dp(a, 16), T.dp(a, 8), T.dp(a, 16), T.dp(a, 24)); sv.addView(body); page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    // hero
    FrameLayout hero = V.hero(a); LinearLayout hc = U.col(a); hc.setGravity(android.view.Gravity.CENTER_HORIZONTAL); hero.addView(hc);
    FrameLayout ck = new FrameLayout(a); ck.setBackground(V.bgd(a, DT.pendT, 999, 0)); ck.addView(U.icon(a, R.drawable.ic_clock, DT.pend, 30), new FrameLayout.LayoutParams(T.dp(a, 30), T.dp(a, 30), android.view.Gravity.CENTER));
    hc.addView(ck, new LinearLayout.LayoutParams(T.dp(a, 64), T.dp(a, 64)));
    hc.addView(V.tv(a, "قيد مراجعة الإدارة", 20, DT.text, 700, 28), U.lpm(-2, -2, 12));
    String time = new SimpleDateFormat("h:mm a", new Locale("ar")).format(new Date());
    hc.addView(V.tv(a, app.name + " · الإصدار " + V.n(version) + " · أُرسل اليوم " + time, 13, DT.muted, 500, 20), U.lpm(-2, -2, 4));
    body.addView(hero, U.lpm(-1, -2, 8));
    // timeline
    body.addView(V.sectionHead(a, "مسار الإصدار", null, null), U.lpm(-1, -2, 12));
    body.addView(step("تم رفع الملف", "اليوم " + time, 2));
    body.addView(step("مراجعة الإدارة", "الخطوة الحالية", 1));
    body.addView(step("النشر في المتجر", "بعد الموافقة", 0));
    body.addView(V.note(a, "يبقى الإصدار " + V.n(app.version) + " منشوراً للمستخدمين حتى تتم الموافقة.", true), U.lpm(-1, -2, 16));
    TextView back = V.goldBtn(a, "العودة إلى التطبيق", v -> a.pop());
    LinearLayout bar = U.col(a); bar.setPadding(T.dp(a, 16), T.dp(a, 12), T.dp(a, 16), T.dp(a, 12)); bar.addView(back, U.lp(-1, T.dp(a, 52))); page.addView(bar);
    return page;
  }
  View step(String title, String sub, int state) { // 2 done, 1 current, 0 next
    LinearLayout r = U.row(a); r.setPadding(0, T.dp(a, 8), 0, T.dp(a, 8));
    FrameLayout dot = new FrameLayout(a); dot.setBackground(V.bgd(a, state == 2 ? DT.okT : state == 1 ? DT.pendT : DT.elev, 999, 0));
    if (state == 2) dot.addView(U.icon(a, R.drawable.ic_check, DT.ok, 16), new FrameLayout.LayoutParams(T.dp(a, 16), T.dp(a, 16), android.view.Gravity.CENTER));
    else { TextView n = U.tvc(a, state == 1 ? "2" : "3", 12, state == 1 ? DT.pend : DT.muted, 700); n.setGravity(android.view.Gravity.CENTER); dot.addView(n, new FrameLayout.LayoutParams(-1, -1)); }
    r.addView(dot, new LinearLayout.LayoutParams(T.dp(a, 28), T.dp(a, 28)));
    LinearLayout m = U.col(a); m.setPadding(T.dp(a, 12), 0, 0, 0);
    m.addView(V.tv(a, title, 15, DT.text, 700, 22)); m.addView(V.tv(a, sub, 13, DT.muted, 500, 18));
    r.addView(m); return r;
  }
}
