package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import androidx.recyclerview.widget.*;
import java.util.*;

final class DownloadsScreen extends Screen {
  RecyclerView rv; Adp adp; FrameLayout root; LinearLayout seg; Runnable lis = this::refresh; boolean shown; int filter = 0; // 0 all 1 active 2 done
  @Override boolean top() { return true; }
  @Override View create() {
    root = new FrameLayout(a); Dl.load(a);
    LinearLayout col = U.col(a);
    col.addView(U.appBar(a, "التنزيلات", null, 0, null));
    seg = U.row(a); seg.setBackground(U.bg(a, T.elevated, 12, 0)); seg.setPadding(T.dp(a, 3), T.dp(a, 3), T.dp(a, 3), T.dp(a, 3));
    String[] names = {"الكل", "جارٍ", "مكتمل"};
    for (int i = 0; i < 3; i++) { final int k = i; TextView t = U.tv(a, names[i], 15, T.muted, 500); t.setGravity(Gravity.CENTER); t.setTextAlignment(View.TEXT_ALIGNMENT_CENTER); t.setOnClickListener(v -> { filter = k; styleSeg(); refresh(); }); seg.addView(t, new LinearLayout.LayoutParams(0, -1, 1)); }
    LinearLayout.LayoutParams sp = U.lp(-1, T.dp(a, 44)); sp.setMargins(T.dp(a, 16), T.dp(a, 4), T.dp(a, 16), T.dp(a, 8)); col.addView(seg, sp); styleSeg();
    rv = new RecyclerView(a); rv.setClipToPadding(false); rv.setPadding(0, 0, 0, T.dp(a, T.S5));
    rv.setLayoutManager(new LinearLayoutManager(a)); rv.setItemAnimator(null);
    adp = new Adp() {
      int type(Object o) { return o instanceof Dl.Rec ? 1 : 0; }
      View make(int t) { LinearLayout b = U.col(a); b.setLayoutParams(new RecyclerView.LayoutParams(-1, -2)); return b; }
      void bind(View v, Object o, int t) { LinearLayout b = (LinearLayout) v; b.removeAllViews(); if (o instanceof Dl.Rec) fill(b, (Dl.Rec) o); else head(b, (String[]) o); }
    };
    rv.setAdapter(adp); col.addView(rv, new LinearLayout.LayoutParams(-1, 0, 1)); root.addView(col); return root;
  }
  void styleSeg() {
    for (int i = 0; i < 3; i++) { TextView t = (TextView) seg.getChildAt(i); boolean on = i == filter; t.setTextColor(on ? T.text : T.muted); t.setTypeface(T.face(on ? 600 : 500)); t.setBackground(on ? U.bg(a, T.surface, 10, T.line) : null); }
  }
  @Override void onShow() { shown = true; Dl.listeners.add(lis); refresh(); checkUpdates(); }
  @Override void onHide() { shown = false; Dl.listeners.remove(lis); }
  void checkUpdates() {
    List<String> pk = new ArrayList<>(); synchronized (Dl.class) { for (Dl.Rec r : Dl.recs) if (!r.pkg.isEmpty() && !pk.contains(r.pkg)) pk.add(r.pkg); }
    if (pk.isEmpty()) return;
    Net.async(() -> Api.updates(pk, Delta.installedVcCsv(a, pk), Delta.installedShaCsv(a, pk)), new Net.Cb<Map<String, String>>() {
      public void ok(Map<String, String> m) { android.content.SharedPreferences.Editor e = T.p(a).edit(); for (Map.Entry<String, String> x : m.entrySet()) e.putString("latest_" + x.getKey(), x.getValue()); e.apply(); }
      public void fail(String e) { }
    });
  }
  static boolean active(Dl.Rec r) { return r.state != Dl.DONE; }
  void refresh() {
    List<Dl.Rec> all; synchronized (Dl.class) { all = new ArrayList<>(Dl.recs); } Collections.reverse(all);
    List<Object> l = new ArrayList<>(); List<Dl.Rec> run = new ArrayList<>(), wait = new ArrayList<>(), done = new ArrayList<>();
    for (Dl.Rec r : all) { if (r.state == Dl.DONE) done.add(r); else if (r.state == Dl.QUEUED) wait.add(r); else run.add(r); }
    if (filter != 2) { if (!run.isEmpty()) { l.add(new String[]{"جارٍ التنزيل", ""}); l.addAll(run); } if (!wait.isEmpty()) { l.add(new String[]{"في الانتظار", ""}); l.addAll(wait); } }
    if (filter != 1 && !done.isEmpty()) { l.add(new String[]{"مكتمل", "مسح الكل"}); l.addAll(done); }
    adp.set(l);
    root.removeView(root.findViewWithTag("empty"));
    if (all.isEmpty()) {
      View v = U.state(a, R.drawable.ic_download, false, "لا توجد تنزيلات بعد", "التطبيقات التي تحمّلها تظهر هنا لتجدها بسرعة.", "تصفح التطبيقات", () -> a.tab(0), null, null); v.setTag("empty");
      v.setBackgroundColor(T.bg); FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-1, -1); p.topMargin = T.dp(a, 56); root.addView(v, p);
    } else if (l.isEmpty()) {
      TextView t = U.body(a, filter == 1 ? "لا توجد تنزيلات جارية الآن." : "لا توجد تنزيلات مكتملة بعد."); t.setGravity(Gravity.CENTER); t.setTag("empty"); FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER); root.addView(t, p);
    }
  }
  void head(LinearLayout b, String[] h) {
    LinearLayout s = U.section(a, h[0], h[1].isEmpty() ? null : h[1], 0, v -> clearDone()); s.setPadding(T.dp(a, 16), 0, T.dp(a, 16), 0); b.addView(s, U.lpm(-1, -2, 8));
  }
  void clearDone() {
    List<Dl.Rec> d = new ArrayList<>(); synchronized (Dl.class) { for (Dl.Rec r : Dl.recs) if (r.state == Dl.DONE) d.add(r); }
    for (Dl.Rec r : d) Dl.remove(a, r);
  }
  void fill(LinearLayout b, Dl.Rec r) {
    Context c = a;
    LinearLayout row = U.row(c); row.setMinimumHeight(T.dp(c, 76)); row.setPadding(T.dp(c, 16), T.dp(c, 10), T.dp(c, 4), T.dp(c, 10));
    ImageView ic = Cards.iconView(c, 52); Net.image(ic, r.icon, 140); row.addView(ic, new LinearLayout.LayoutParams(T.dp(c, 52), T.dp(c, 52)));
    LinearLayout m = U.col(c); m.setPadding(T.dp(c, 12), 0, T.dp(c, 12), 0);
    TextView nm = U.tv(c, r.name, 16, T.text, 600, 22); nm.setSingleLine(true); nm.setEllipsize(android.text.TextUtils.TruncateAt.END); m.addView(nm);
    boolean ok = r.state == Dl.DONE, fail = r.state == Dl.FAILED, paused = r.state == Dl.PAUSED, queued = r.state == Dl.QUEUED;
    String inst = ok ? Act.installed(a, r.pkg) : null; boolean installed = inst != null && !Dl.newer(r.ver, inst);
    String pct = r.total > 0 ? (int) (r.done * 100 / r.total) + "%" : "";
    if (ok) {
      LinearLayout mr = U.row(c); mr.addView(U.icon(c, R.drawable.ic_check, T.success, 16)); mr.addView(U.hspace(c, 4));
      mr.addView(U.caption(c, installed ? "تم التثبيت" : "تم التنزيل" + (r.total > 0 ? " · " + Dl.mb(r.total) : ""))); m.addView(mr);
    } else if (queued) {
      m.addView(U.caption(c, (r.total > 0 ? Dl.mb(r.total) + " · " : "") + "ينتظر دوره"));
    } else if (fail) {
      TextView e = U.tv(c, r.err.isEmpty() ? "تعذر التنزيل" : r.err, 13, T.danger, 400, 18); e.setMaxLines(2); m.addView(e);
    } else {
      String sp = r.speed > 0 ? " · " + Fmt.num(r.speed / 1048576.0) + " ميجا/ث" : "";
      String psz = Dl.updateSizes(r);
      if (!psz.isEmpty()) m.addView(U.caption(c, psz));
      String info = r.total > 0 ? Fmt.num(r.done / 1048576.0) + " من " + Dl.mb(r.total) + (paused ? " · متوقف مؤقتاً" : sp) : (r.done > 0 ? Dl.mb(r.done) : "جارٍ التحضير") + (paused ? " · متوقف مؤقتاً" : "");
      m.addView(U.caption(c, info));
      U.Bar bar = new U.Bar(c, T.elevated, T.primary, T.dp(c, 3)); bar.set(r.total > 0 ? r.done / (float) r.total : 0.03f); m.addView(bar, U.lpm(-1, T.dp(c, 6), 8));
      if (!paused && r.total > 0 && r.speed > 0) m.addView(U.caption(c, Fmt.remaining((long) ((r.total - r.done) / r.speed))), U.lpm(-2, -2, 6));
    }
    row.addView(m, new LinearLayout.LayoutParams(0, -2, 1));
    if (ok) {
      if (installed) row.addView(wrapEnd(U.smallBtn(c, "فتح", v -> { try { a.startActivity(a.getPackageManager().getLaunchIntentForPackage(r.pkg)); } catch (Throwable t) { } })));
      else { TextView t = U.button(c, "تثبيت", 0, true, v -> Installer.install(a, r)); row.addView(wrapEnd(t)); }
    } else if (queued) row.addView(U.iconBtn(c, R.drawable.ic_close, T.muted, 20, v -> Dl.remove(a, r)));
    else if (fail) row.addView(U.iconBtn(c, R.drawable.ic_refresh, T.link, 20, v -> Dl.resume(a, r)));
    else if (paused) row.addView(U.iconBtn(c, R.drawable.ic_play, T.link, 20, v -> Dl.resume(a, r)));
    else row.addView(U.iconBtn(c, R.drawable.ic_pause, T.muted, 20, v -> Dl.pause(a, r)));
    row.setOnClickListener(v -> { if (!r.slug.isEmpty()) a.push(new DetailScreen(r.slug, null)); });
    row.setOnLongClickListener(v -> { confirmRemove(r); return true; });
    b.addView(row);
  }
  View wrapEnd(View v) { FrameLayout f = U.hit(a, v, 0, 36); f.setPadding(0, 0, T.dp(a, 12), 0); return f; }
  void confirmRemove(Dl.Rec r) {
    android.app.AlertDialog.Builder d = new android.app.AlertDialog.Builder(a); d.setMessage("حذف «" + r.name + "» من التنزيلات؟");
    d.setPositiveButton("حذف", (x, y) -> Dl.remove(a, r)); d.setNegativeButton("إلغاء", null); d.show();
  }
}
