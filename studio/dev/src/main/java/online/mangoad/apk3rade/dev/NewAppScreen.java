package online.mangoad.apk3rade.dev;

import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.*;
import online.mangoad.core.*;
import online.mangoad.apk3rade.dev.DevData.*;

/**
 * تطبيق جديد (v1.2 endpoint app-create): name, package, description, category. The app is created
 * unpublished and pending review, so the screen ends on the server's own status and next-step text
 * instead of pretending the app is live. package_taken comes back as a field error on the package.
 */
final class NewAppScreen extends DScreen {
  LinearLayout body, cats; TextView cta, reason, banner; List<String> catList; String cat = "";
  V.Field name, pkg, desc; boolean sending; AppCreated done;
  /** Set on the apps tab so the list reloads once the new app exists. */
  boolean created;

  @Override View create() {
    LinearLayout page = U.col(a); page.setBackgroundColor(DT.bg);
    page.addView(U.appBar(a, "تطبيق جديد", () -> a.pop(), 0, null));
    ScrollView sv = new ScrollView(a); body = U.col(a); body.setPadding(T.dp(a, 16), 0, T.dp(a, 16), T.dp(a, 24)); sv.addView(body);
    page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    LinearLayout bar = U.col(a); bar.setBackgroundColor(DT.bg); bar.setPadding(T.dp(a, 16), T.dp(a, 10), T.dp(a, 16), T.dp(a, 14));
    reason = V.tv(a, "", 12.5f, DT.bad, 500); reason.setGravity(Gravity.CENTER); reason.setVisibility(View.GONE); bar.addView(reason);
    cta = V.goldBtn(a, "إنشاء التطبيق", null); cta.setOnClickListener(v -> submit()); bar.addView(cta, U.lp(-1, T.dp(a, 52))); page.addView(bar);
    form();
    Net.async(() -> DevData.api.categories(), new Net.Cb<List<String>>() { public void ok(List<String> l) { catList = l; if (cat.isEmpty() && !l.isEmpty()) cat = l.get(0); chips(); } public void fail(String e) { } });
    return page;
  }

  void form() {
    body.removeAllViews();
    LinearLayout intro = U.col(a); intro.setPadding(0, T.dp(a, 6), 0, 0);
    intro.addView(V.tv(a, "أضف تطبيقاً جديداً", 20, DT.text, 700, 28));
    intro.addView(V.tv(a, "يُنشأ التطبيق غير منشور وقيد المراجعة، ثم ترفع ملف APK من صفحته ليظهر في المتجر.", 13.5f, DT.muted, 400, 21), U.lpm(-1, -2, 6));
    body.addView(intro);
    if (banner != null) body.addView(bannerBox(), U.lpm(-1, -2, 12));
    name = V.field(a, "اسم التطبيق", name == null ? "" : name.text(), "الاسم كما سيظهر في المتجر", InputType.TYPE_CLASS_TEXT, 1, 80);
    pkg = V.field(a, "اسم الحزمة", pkg == null ? "" : pkg.text(), "com.example.app", InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD, 1, 120);
    pkg.et.setTextDirection(View.TEXT_DIRECTION_LTR);
    desc = V.field(a, "الوصف", desc == null ? "" : desc.text(), "ما يفعله التطبيق ولمن", InputType.TYPE_CLASS_TEXT, 4, 5000);
    body.addView(name.root, U.lpm(-1, -2, 14));
    body.addView(pkg.root, U.lpm(-1, -2, 12));
    body.addView(desc.root, U.lpm(-1, -2, 12));
    body.addView(V.tv(a, "التصنيف", 13, DT.muted, 600), U.lpm(-2, -2, 14));
    cats = U.row(a); body.addView(cats, U.lpm(-1, -2, 6));
    chips();
    body.addView(V.note(a, "اسم الحزمة هو هوية التطبيق في المتجر وتحديثاته، اختره بعناية.", false), U.lpm(-1, -2, 16));
  }

  LinearLayout bannerBox() {
    LinearLayout n = U.row(a); n.setPadding(T.dp(a, 12), T.dp(a, 10), T.dp(a, 12), T.dp(a, 10)); n.setBackground(V.bgd(a, DT.badT, 12, 0));
    n.addView(U.icon(a, R.drawable.ic_alert, DT.bad, 18));
    TextView t = V.tv(a, banner.getText().toString(), 13, DT.text, 400, 20); t.setPadding(T.dp(a, 8), 0, 0, 0); n.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    return n;
  }

  void chips() {
    if (cats == null) return;
    cats.removeAllViews();
    if (catList == null) { cats.addView(V.tv(a, "جارٍ تحميل التصنيفات", 13, DT.muted, 400)); return; }
    HorizontalScrollView hs = new HorizontalScrollView(a); hs.setHorizontalScrollBarEnabled(false);
    LinearLayout row = U.row(a);
    for (String c : catList) {
      TextView ch = U.tvc(a, c, 13, c.equals(cat) ? DT.onAcc : DT.text, 600);
      ch.setPadding(T.dp(a, 14), T.dp(a, 8), T.dp(a, 14), T.dp(a, 8));
      ch.setBackground(V.bgd(a, c.equals(cat) ? DT.acc : DT.surface, 999, c.equals(cat) ? 0 : DT.line));
      ch.setOnClickListener(v -> { cat = c; chips(); }); U.press(ch);
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2); p.setMarginEnd(T.dp(a, 8)); row.addView(ch, p);
    }
    hs.addView(row); cats.addView(hs);
  }

  static final class Res { AppCreated c; String code = "", msg = ""; }

  void submit() {
    if (sending || done != null) return;
    String n = name.text(), p = pkg.text().toLowerCase(Locale.US), d = desc.text();
    name.error(null); pkg.error(null);
    if (n.isEmpty()) { name.error("أدخل اسم التطبيق"); return; }
    if (!p.matches("[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]+)+")) { pkg.error("صيغة الحزمة غير صحيحة: أحرف لاتينية صغيرة وأرقام ونقاط، مثل com.example.app"); return; }
    if (cat.isEmpty()) { Toast.makeText(a, "اختر تصنيفاً", Toast.LENGTH_SHORT).show(); return; }
    sending = true; banner = null; reason.setVisibility(View.GONE); V.disabled(cta, a); cta.setText("جارٍ الإنشاء…");
    final String cc = cat;
    Net.async(() -> {
      Res r = new Res();
      try { r.c = DevData.api.createApp(n, p, d, cc); }
      catch (DevData.ApiError e) { r.code = e.code == null ? "" : e.code; r.msg = e.getMessage() == null ? "" : e.getMessage(); }
      catch (Throwable t) { r.msg = "تعذّر إنشاء التطبيق، تحقق من الإنترنت وحاول مرة أخرى"; }
      return r;
    }, new Net.Cb<Res>() {
      public void ok(Res r) {
        sending = false; resetCta();
        if (r.c != null) { done = r.c; created = true; if (a.tabs[0] instanceof AppsScreen) ((AppsScreen) a.tabs[0]).stale = true; success(); return; }
        if ("package_taken".equals(r.code)) { pkg.error(r.msg); return; }
        banner = V.tv(a, r.msg.isEmpty() ? "تعذّر إنشاء التطبيق" : r.msg, 13, DT.text, 400, 20); form();
      }
      public void fail(String e) { sending = false; resetCta(); banner = V.tv(a, e == null || e.isEmpty() ? "تعذّر إنشاء التطبيق" : e, 13, DT.text, 400, 20); form(); }
    });
  }

  void resetCta() { if (cta == null) return; cta.setText("إنشاء التطبيق"); cta.setBackground(V.bgd(a, DT.acc, 14, 0)); cta.setTextColor(DT.onAcc); cta.setClickable(true); cta.setOnClickListener(v -> submit()); }

  /** Success: the server's status and its own next step, so nobody expects the app to be live. */
  void success() {
    body.removeAllViews();
    App x = done.app;
    LinearLayout hero = U.col(a); hero.setPadding(T.dp(a, 16), T.dp(a, 16), T.dp(a, 16), T.dp(a, 16)); hero.setBackground(V.bgd(a, DT.okT, 20, 0));
    LinearLayout hc = hero;
    hc.addView(U.icon(a, R.drawable.ic_check, DT.ok, 28), new LinearLayout.LayoutParams(T.dp(a, 28), T.dp(a, 28)));
    hc.addView(V.tv(a, "تم إنشاء التطبيق", 20, DT.ink, 700, 28), U.lpm(-1, -2, 10));
    hc.addView(V.tv(a, x.name, 15, DT.text, 600, 22), U.lpm(-1, -2, 6));
    LinearLayout pr = U.row(a); pr.setPadding(0, T.dp(a, 6), 0, 0);
    TextView pc = V.tv(a, x.pkg, 13, DT.muted, 500, 20); pc.setTextDirection(View.TEXT_DIRECTION_LTR); pr.addView(pc, new LinearLayout.LayoutParams(0, -2, 1));
    TextView st = V.pill(a, "● " + (x.status == null || x.status.isEmpty() ? "قيد المراجعة" : x.status), DT.muted, DT.elev); pr.addView(st);
    hc.addView(pr);
    body.addView(hero, U.lpm(-1, -2, 12));
    if (x.category != null && !x.category.isEmpty()) body.addView(V.kv(a, "التصنيف", x.category), U.lpm(-1, -2, 12));
    body.addView(V.note(a, "التطبيق غير منشور بعد وقيد المراجعة. ارفع ملف APK من صفحته ليُنشط ويُرسل للمراجعة.", false), U.lpm(-1, -2, 12));
    reason.setVisibility(View.GONE);
    LinearLayout bar2 = (LinearLayout) cta.getParent();
    bar2.removeView(cta);
    TextView open = V.goldBtn(a, "فتح التطبيق", v -> { a.pop(); a.push(new HubScreen(x)); });
    bar2.addView(open, U.lpm(-1, T.dp(a, 52), 0));
    TextView back = V.secBtn(a, "العودة إلى تطبيقاتي", v -> a.pop());
    bar2.addView(back, U.lpm(-1, T.dp(a, 48), 8));
  }

  LinearLayout.LayoutParams lpm(int top) { return U.lpm(-1, -2, top); }
}
