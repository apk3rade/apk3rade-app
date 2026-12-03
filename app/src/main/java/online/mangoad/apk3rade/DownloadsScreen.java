package online.mangoad.apk3rade;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import androidx.recyclerview.widget.*;
import java.util.*;

final class DownloadsScreen extends Screen {
  RecyclerView rv; Adp adp; FrameLayout root; Runnable lis = this::refresh; boolean shown;
  @Override boolean top() { return true; }
  @Override View create() {
    root = new FrameLayout(a); Dl.load(a);
    rv = new RecyclerView(a); rv.setClipToPadding(false); rv.setPadding(T.dp(a, T.S4), T.dp(a, T.S2), T.dp(a, T.S4), T.dp(a, T.S5));
    rv.setLayoutManager(new GridLayoutManager(a, Cards.columns(a))); rv.setItemAnimator(null);
    adp = new Adp() {
      int type(Object o) { return 1; }
      View make(int t) { LinearLayout b = U.col(a); b.setLayoutParams(Cards.rowLp(a)); return b; }
      void bind(View v, Object o, int t) { fill((LinearLayout) v, (Dl.Rec) o); }
    };
    rv.setAdapter(adp); root.addView(rv); return root;
  }
  @Override void onShow() { shown = true; Dl.listeners.add(lis); refresh(); checkUpdates(); }
  @Override void onHide() { shown = false; Dl.listeners.remove(lis); }
  void checkUpdates() {
    Set<String> pk = new HashSet<>(); synchronized (Dl.class) { for (Dl.Rec r : Dl.recs) if (!r.pkg.isEmpty()) pk.add(r.pkg); }
    if (pk.isEmpty()) return;
    Net.async(() -> Api.updates(pk), new Net.Cb<Map<String, String>>() {
      public void ok(Map<String, String> m) { android.content.SharedPreferences.Editor e = T.p(a).edit(); for (Map.Entry<String, String> x : m.entrySet()) e.putString("latest_" + x.getKey(), x.getValue()); e.apply(); if (shown) refresh(); }
      public void fail(String e) { }
    });
  }
  void refresh() {
    List<Dl.Rec> l; synchronized (Dl.class) { l = new ArrayList<>(Dl.recs); } Collections.reverse(l);
    adp.set(l);
    root.removeView(root.findViewWithTag("empty"));
    if (l.isEmpty()) {
      TextView t = U.tv(a, "لا توجد تحميلات بعد\nما تنزله من المتجر يظهر هنا", T.BODY, T.sub, false); t.setGravity(Gravity.CENTER); t.setLineSpacing(0, 1.4f); t.setTag("empty");
      root.addView(t, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));
    }
  }
  void fill(LinearLayout b, Dl.Rec r) {
    Context c = a; b.removeAllViews();
    b.setPadding(T.dp(c, 14), T.dp(c, 14), T.dp(c, 14), T.dp(c, 14)); b.setBackground(U.bg(c, T.surface, T.RADIUS, T.line));
    LinearLayout top = U.row(c);
    ImageView ic = Cards.iconView(c, 48, 12); Net.image(ic, r.icon, 120); top.addView(ic, new LinearLayout.LayoutParams(T.dp(c, 48), T.dp(c, 48)));
    LinearLayout m = U.col(c); m.setPadding(T.dp(c, T.S3), 0, 0, 0);
    m.addView(U.tv(c, r.name, T.BODY + 0.5f, T.text, true)); m.addView(U.space(c, T.S1));
    boolean ok = r.state == Dl.DONE, fail = r.state == Dl.FAILED, paused = r.state == Dl.PAUSED, queued = r.state == Dl.QUEUED;
    String st = ok ? "تم التحميل · " + r.ver + (r.total > 0 ? " · " + Dl.mb(r.total) : "")
        : fail ? (r.err.isEmpty() ? "فشل التحميل" : r.err) : paused ? "متوقف مؤقتاً · " + pct(r) : queued ? "في الانتظار" : "جارٍ التحميل " + pct(r) + (r.total > 0 ? " · " + Dl.mb(r.done) + " من " + Dl.mb(r.total) : "");
    m.addView(U.tv(c, st, T.SMALL, fail ? 0xFFE5534B : T.sub, false));
    top.addView(m, new LinearLayout.LayoutParams(0, -2, 1)); b.addView(top);
    if (!ok) {
      ProgressBar pb = new ProgressBar(c, null, android.R.attr.progressBarStyleHorizontal); pb.setMax(100);
      pb.setIndeterminate(r.state == Dl.RUNNING && r.total <= 0); if (!pb.isIndeterminate()) pb.setProgress(r.total > 0 ? (int) (r.done * 100 / r.total) : 0);
      pb.setProgressTintList(android.content.res.ColorStateList.valueOf(T.accent)); LinearLayout.LayoutParams p = U.lp(-1, T.dp(c, 6)); p.topMargin = T.dp(c, T.S3); b.addView(pb, p);
    }
    if (ok && Dl.newer(Dl.latest(c, r.pkg), r.ver)) {
      TextView u = U.tv(c, "يتوفر إصدار أحدث: " + Dl.latest(c, r.pkg), T.SMALL, T.accentText, true); u.setPadding(0, T.dp(c, T.S3), 0, 0);
      u.setOnClickListener(v -> a.push(new DetailScreen(r.slug, null))); b.addView(u);
    }
    LinearLayout act = U.row(c); act.setPadding(0, T.dp(c, T.S3), 0, 0);
    if (ok) act.addView(U.button(c, "تثبيت", true, v -> Installer.install(a, r)), new LinearLayout.LayoutParams(0, -2, 1));
    else if (r.state == Dl.RUNNING || queued) act.addView(U.button(c, "إيقاف مؤقت", true, v -> Dl.pause(a, r)), new LinearLayout.LayoutParams(0, -2, 1));
    else act.addView(U.button(c, fail ? "إعادة المحاولة" : "استئناف", true, v -> Dl.resume(a, r)), new LinearLayout.LayoutParams(0, -2, 1));
    TextView d = U.button(c, ok ? "حذف" : "إلغاء", false, v -> Dl.remove(a, r)); LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(-2, -2); dp.setMarginStart(T.dp(c, T.S2)); act.addView(d, dp);
    b.addView(act);
  }
  String pct(Dl.Rec r) { return r.total > 0 ? (int) (r.done * 100 / r.total) + "%" : ""; }
}
