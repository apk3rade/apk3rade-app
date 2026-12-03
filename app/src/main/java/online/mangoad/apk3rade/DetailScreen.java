package online.mangoad.apk3rade;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

final class DetailScreen extends Screen {
  String slug; AppItem item; FrameLayout root; TextView dlBtn, favBtn;
  DetailScreen(String slug, AppItem preload) { this.slug = slug; this.item = preload; }
  @Override View create() {
    root = new FrameLayout(a); title = item != null ? item.name : "";
    if (item != null) render(); else root.addView(new ProgressBar(a), new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
    fetch(); return root;
  }
  void fetch() {
    Net.swr(Api.uApp(slug), new Net.Swr() {
      public void data(String j, boolean cached) { try { item = Api.app(j); title = item.name; a.refreshTitle(); render(); } catch (Exception e) { if (item == null) showErr(); } }
      public void fail(String e, boolean had) { if (item == null) showErr(); }
    });
  }
  void showErr() { root.removeAllViews(); root.addView(U.errorView(a, "تعذر تحميل صفحة التطبيق", () -> { root.removeAllViews(); root.addView(new ProgressBar(a), new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER)); fetch(); })); }
  @Override void onShow() { if (item != null && root != null) updateButtons(); }
  void render() {
    Context c = a; AppItem it = item; root.removeAllViews();
    ScrollView sv = new ScrollView(c);
    LinearLayout col = U.col(c); col.setPadding(T.dp(c, T.S4), T.dp(c, T.S2), T.dp(c, T.S4), T.dp(c, T.S6));
    LinearLayout head = U.row(c);
    ImageView ic = Cards.iconView(c, 88, 22); Net.image(ic, it.icon, 300); head.addView(ic, new LinearLayout.LayoutParams(T.dp(c, 88), T.dp(c, 88)));
    LinearLayout m = U.col(c); m.setPadding(T.dp(c, 14), 0, 0, 0);
    m.addView(U.tv(c, it.name, T.H1, T.text, true)); m.addView(U.space(c, T.S2));
    if (!it.dev.isEmpty()) m.addView(U.tv(c, it.dev, T.BODY, T.accentText, true));
    if (!it.cat.isEmpty()) { m.addView(U.space(c, T.S1)); m.addView(U.tv(c, it.cat, T.SMALL, T.sub, false)); }
    head.addView(m, new LinearLayout.LayoutParams(0, -2, 1)); col.addView(head, Cards.gapLp(c));
    LinearLayout facts = U.row(c); facts.setBackground(U.bg(c, T.surface, T.RADIUS, T.line)); facts.setPadding(0, T.dp(c, T.S3), 0, T.dp(c, T.S3));
    fact(facts, "الإصدار", it.version); fact(facts, "الحجم", it.size); fact(facts, "التحميلات", it.downloads);
    if (!it.rating.isEmpty() && !it.rating.equals("0")) fact(facts, "التقييم", it.rating + " ★");
    col.addView(facts, Cards.gapLp(c));
    LinearLayout act = U.row(c);
    dlBtn = U.button(c, "تحميل", true, v -> download()); act.addView(dlBtn, new LinearLayout.LayoutParams(0, -2, 1));
    favBtn = U.button(c, "", false, v -> { Fav.toggle(a, item); updateButtons(); }); LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-2, -2); fp.setMarginStart(T.dp(c, T.S2)); act.addView(favBtn, fp);
    TextView sh = U.button(c, "مشاركة", false, v -> share()); LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-2, -2); sp.setMarginStart(T.dp(c, T.S2)); act.addView(sh, sp);
    col.addView(act, Cards.gapLp(c));
    TextView note = U.tv(c, "", T.SMALL, T.sub, false); note.setTag("note"); note.setPadding(0, 0, 0, T.dp(c, T.S3)); col.addView(note);
    if (!it.shots.isEmpty()) {
      HorizontalScrollView hs = new HorizontalScrollView(c); hs.setHorizontalScrollBarEnabled(false); LinearLayout r = U.row(c);
      for (String s : it.shots) { ImageView iv = Cards.iconView(c, 10, 14); Net.image(iv, s, 600); LinearLayout.LayoutParams p = U.lp(T.dp(c, 150), T.dp(c, 266)); p.setMarginEnd(T.dp(c, T.S2)); r.addView(iv, p); }
      hs.addView(r); col.addView(hs, Cards.gapLp(c));
    }
    if (!it.desc.isEmpty()) {
      col.addView(U.tv(c, "عن التطبيق", T.H2, T.text, true)); col.addView(U.space(c, T.S2));
      TextView d = U.tv(c, it.desc.replace("\r", ""), T.BODY, T.sub, false); d.setLineSpacing(0, 1.4f); d.setMaxLines(8); d.setEllipsize(android.text.TextUtils.TruncateAt.END); col.addView(d);
      TextView more = U.tv(c, "عرض المزيد", T.SMALL + 0.5f, T.accentText, true); more.setPadding(0, T.dp(c, T.S2), 0, T.dp(c, T.S2));
      more.setOnClickListener(v -> { boolean x = d.getMaxLines() == 8; d.setMaxLines(x ? 1000 : 8); more.setText(x ? "عرض أقل" : "عرض المزيد"); }); col.addView(more, Cards.gapLp(c));
    }
    if (!it.minAndroid.isEmpty()) { col.addView(U.tv(c, "يتطلب أندرويد " + it.minAndroid, T.SMALL, T.sub, false)); col.addView(U.space(c, T.S3)); }
    if (!it.versions.isEmpty()) {
      col.addView(U.tv(c, "سجل الإصدارات", T.H2, T.text, true)); col.addView(U.space(c, T.S2));
      for (String[] v : it.versions) {
        LinearLayout b = U.col(c); b.setPadding(T.dp(c, 14), T.dp(c, T.S3), T.dp(c, 14), T.dp(c, T.S3)); b.setBackground(U.bg(c, T.surface, 14, T.line));
        b.addView(U.tv(c, v[0] + (v[1].isEmpty() ? "" : "   ·   " + v[1]), T.BODY, T.text, true));
        if (!v[2].isEmpty()) { b.addView(U.space(c, T.S1)); b.addView(U.tv(c, v[2], T.SMALL, T.sub, false)); }
        col.addView(b, Cards.gapLp(c));
      }
    }
    sv.addView(col); root.addView(sv); updateButtons();
  }
  boolean direct() { return item != null && !item.apk.isEmpty() && Dl.trusted(Net.abs(item.apk)); }
  void updateButtons() {
    if (favBtn != null) favBtn.setText(Fav.is(a, item.slug) ? "في المفضلة ♥" : "حفظ ♡");
    if (dlBtn == null) return;
    Dl.Rec r = Dl.byApp(item.slug, item.version);
    TextView note = root.findViewWithTag("note");
    if (r != null && r.state == Dl.DONE) dlBtn.setText("تثبيت");
    else if (r != null && (r.state == Dl.RUNNING || r.state == Dl.QUEUED)) dlBtn.setText("جارٍ التحميل... (تابعه من تحميلاتي)");
    else if (r != null) dlBtn.setText("استئناف التحميل");
    else dlBtn.setText(direct() ? "تحميل" : "تحميل من صفحة المتجر");
    if (note != null) note.setText(direct() || r != null ? "" : "هذا التطبيق يُحمّل من صفحة المتجر في المتصفح، مع عداد الانتظار المعتاد.");
  }
  void download() {
    Dl.load(a);
    Dl.Rec r = Dl.byApp(item.slug, item.version);
    if (r != null && r.state == Dl.DONE) { Installer.install(a, r); return; }
    if (!direct()) {
      String u = !item.dlPage.isEmpty() ? item.dlPage : Net.HOME + "download/" + item.slug;
      try { a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u))); } catch (Exception e) { Toast.makeText(a, "تعذر فتح المتصفح", Toast.LENGTH_SHORT).show(); }
      return;
    }
    try { Dl.enqueue(a, item); } catch (Exception e) { Toast.makeText(a, "تعذر بدء التحميل", Toast.LENGTH_SHORT).show(); return; }
    a.askNotifPermission(); updateButtons();
    Toast.makeText(a, "بدأ التحميل", Toast.LENGTH_SHORT).show();
    Dl.listeners.add(new Runnable() { public void run() { if (root.isAttachedToWindow()) updateButtons(); else Dl.listeners.remove(this); } });
  }
  void share() {
    Intent i = new Intent(Intent.ACTION_SEND).setType("text/plain");
    i.putExtra(Intent.EXTRA_TEXT, item.name + " على إيبك عربي\n" + (item.pageUrl.isEmpty() ? Net.HOME + "app/" + item.slug : item.pageUrl));
    a.startActivity(Intent.createChooser(i, "مشاركة التطبيق"));
  }
  void fact(LinearLayout r, String k, String v) {
    if (v.isEmpty()) return;
    LinearLayout b = U.col(a); b.setGravity(Gravity.CENTER); b.addView(U.tv(a, v, T.BODY, T.text, true)); b.addView(U.space(a, T.S1)); b.addView(U.tv(a, k, T.TINY, T.sub, false));
    r.addView(b, new LinearLayout.LayoutParams(0, -2, 1));
  }
}
