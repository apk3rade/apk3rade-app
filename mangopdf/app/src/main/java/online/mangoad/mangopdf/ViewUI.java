package online.mangoad.mangopdf;

import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.pm.ActivityInfo;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

/** The reader features added in 1.1: contents, marks, grid, text, pictures, reading comfort. */
public final class ViewUI {
  private ViewUI() { }

  // ------------------------------------------------------------------ contents and marks

  static void toc(final ViewerActivity a) {
    a.job("جارٍ قراءة الفهرس…", () -> Ops.outline(a.doc()), new BaseActivity.Done() {
      @Override public void ok(Object v) {
        @SuppressWarnings("unchecked") final List<Ops.Node> nodes = (List<Ops.Node>) v;
        if (nodes.isEmpty()) { plain(a, "لا فهرس", "هذا الملف لا يحتوي على فهرس داخلي."); return; }
        LinearLayout c = Ui.col(a);
        final Dialog d = Ui.sheet(a, "فهرس المستند", c);
        for (final Ops.Node n : nodes) {
          LinearLayout r = Ui.row(a);
          r.setPadding(Theme.dp(a, 8) * Math.min(6, n.depth), Theme.dp(a, 10), 0, Theme.dp(a, 10));
          TextView t = Ui.tv(a, n.title, 14, Theme.text, n.depth == 0 ? 600 : 400);
          t.setSingleLine(true);
          t.setEllipsize(android.text.TextUtils.TruncateAt.END);
          r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
          if (n.page >= 0) r.addView(Ui.caption(a, Arabic.num(n.page + 1)));
          r.setOnClickListener(x -> { if (n.page >= 0) a.scroller().scrollToPage(n.page); d.dismiss(); });
          Ui.press(r);
          c.addView(r);
          c.addView(Ui.divider(a, 0));
        }
        d.show();
      }
      @Override public void fail(String m) { a.error(m); }
    });
  }

  static void marks(final ViewerActivity a) {
    final String id = a.docId();
    LinearLayout c = Ui.col(a);
    c.addView(Ui.body(a, "الإشارات تُحفظ على جهازك لكل ملف على حدة."));
    List<Integer> all = Marks.list(a, id);
    final Dialog d = Ui.sheet(a, "الإشارات المرجعية", c);
    final boolean on = Marks.has(a, id, a.pageNo());
    TextView toggle = Ui.button(a, on ? "أزل الإشارة عن الصفحة " + Arabic.num(a.pageNo() + 1)
        : "علّم الصفحة " + Arabic.num(a.pageNo() + 1), on ? 2 : 0, false, v -> {
      boolean added = Marks.toggle(a, id, a.pageNo());
      Ui.toast(a, added ? "أُضيفت الإشارة" : "أُزيلت الإشارة");
      d.dismiss();
      marks(a);
    });
    c.addView(toggle, Ui.lpm(a, -1, -2, 12));
    if (all.isEmpty()) c.addView(Ui.caption(a, "لا إشارات بعد في هذا الملف."));
    for (final int p : all) {
      LinearLayout r = Ui.row(a);
      r.setPadding(0, Theme.dp(a, 10), 0, Theme.dp(a, 10));
      r.addView(Ui.icon(a, R.drawable.ic_sticky_note_2, Theme.primary, 18));
      TextView t = Ui.tv(a, "صفحة " + Arabic.num(p + 1), 14, Theme.text, 500);
      t.setPadding(Theme.dp(a, 10), 0, 0, 0);
      r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
      r.addView(Ui.iconBtn(a, R.drawable.ic_close, Theme.muted, 18, v -> { Marks.remove(a, id, p); d.dismiss(); marks(a); }));
      r.setOnClickListener(v -> { a.scroller().scrollToPage(p); d.dismiss(); });
      Ui.press(r);
      c.addView(r);
    }
    d.show();
  }

  static void grid(final ViewerActivity a) {
    LinearLayout c = Ui.col(a);
    ScrollView sc = new ScrollView(a);
    LinearLayout g = Ui.col(a);
    final Dialog d = Ui.sheet(a, "شبكة الصفحات", c);
    int n = a.total();
    int cols = 3;
    for (int i = 0; i < n; i += cols) {
      LinearLayout row = Ui.row(a);
      row.setGravity(Gravity.TOP);
      for (int k = 0; k < cols; k++) {
        int idx = i + k;
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        if (k < cols - 1) lp.setMarginEnd(Theme.dp(a, 8));
        if (idx >= n) { row.addView(new View(a), lp); continue; }
        LinearLayout cell = Ui.col(a);
        cell.setGravity(Gravity.CENTER);
        ImageView iv = new ImageView(a);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setBackground(Ui.bg(a, Theme.dark ? 0xFF221E1A : 0xFFEFE9E0, 8, 0));
        cell.addView(iv, new LinearLayout.LayoutParams(-1, Theme.dp(a, 130)));
        cell.addView(Ui.caption(a, Arabic.num(idx + 1)));
        cell.setPadding(0, 0, 0, Theme.dp(a, 8));
        final int page = idx;
        Thumbs.load(iv, a, a.doc(), Files.hash(a.doc().getPath()), idx, Theme.dp(a, 96));
        cell.setOnClickListener(v -> { a.scroller().scrollToPage(page); d.dismiss(); });
        Ui.press(cell);
        row.addView(cell, lp);
      }
      g.addView(row);
    }
    sc.addView(g);
    sc.setLayoutParams(new LinearLayout.LayoutParams(-1, Theme.dp(a, 420)));
    c.addView(sc);
    d.show();
  }

  // ------------------------------------------------------------------ text and pictures

  static void copyText(final ViewerActivity a) {
    a.job("جارٍ قراءة النص…", () -> Ops.pageText(a.doc(), a.pageNo()), new BaseActivity.Done() {
      @Override public void ok(Object v) {
        String t = (String) v;
        if (t == null || t.trim().isEmpty()) { plain(a, "لا نص", "هذه الصفحة صورة بلا نص قابل للنسخ."); return; }
        ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText("نص الصفحة", t));
        Ui.toast(a, "تم نسخ نص الصفحة");
      }
      @Override public void fail(String m) { a.error(m); }
    });
  }

  static void props(final ViewerActivity a) {
    a.job("جارٍ القراءة…", () -> Ops.info(a.doc()), new BaseActivity.Done() {
      @Override public void ok(Object v) {
        LinearLayout c = Ui.col(a);
        TextView t = Ui.tv(a, (String) v, 13.5f, Theme.text, 400, 22);
        c.addView(t);
        Ui.sheet(a, "خصائص المستند", c).show();
      }
      @Override public void fail(String m) { a.error(m); }
    });
  }

  static void rotatePage(final ViewerActivity a) {
    final File tmp = Files.temp(a, a.docName());
    final int p = a.pageNo();
    a.job("جارٍ التدوير…", () -> { Ops.rotatePage(a.doc(), tmp, p, 90); return tmp; }, () -> a.reopen(tmp, a.docName()));
  }

  static File pagePng(ViewerActivity a, int page) throws Exception {
    File out = new File(Files.work(a), "page-" + (page + 1) + "-" + System.currentTimeMillis() + ".png");
    Bitmap b = Render.page(a.doc(), page, 1600);
    try (FileOutputStream o = new FileOutputStream(out)) { b.compress(Bitmap.CompressFormat.PNG, 100, o); }
    return out;
  }

  static void sharePage(final ViewerActivity a) {
    a.job("جارٍ التجهيز…", () -> pagePng(a, a.pageNo()), new BaseActivity.Done() {
      @Override public void ok(Object v) { Files.shareFile(a, (File) v, "image/png", "مشاركة الصفحة"); }
      @Override public void fail(String m) { a.error(m); }
    });
  }

  static void copyPage(final ViewerActivity a) {
    a.job("جارٍ التجهيز…", () -> pagePng(a, a.pageNo()), new BaseActivity.Done() {
      @Override public void ok(Object v) {
        File f = (File) v;
        ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newUri(a.getContentResolver(), "صفحة PDF", Files.shareUri(a, f)));
        Ui.toast(a, "تم نسخ الصفحة كصورة");
      }
      @Override public void fail(String m) { a.error(m); }
    });
  }

  // ------------------------------------------------------------------ search results

  static void results(final ViewerActivity a) {
    final String q = a.lastQuery();
    if (q == null || q.trim().isEmpty()) { plain(a, "ابحث أولًا", "اكتب كلمة في شريط البحث لعرض النتائج هنا."); return; }
    a.job("جارٍ البحث…", () -> Ops.snippets(a.doc(), q), new BaseActivity.Done() {
      @Override public void ok(Object v) {
        @SuppressWarnings("unchecked") final List<String[]> hits = (List<String[]>) v;
        if (hits.isEmpty()) { plain(a, "لا نتائج", "لم تُعثر على «" + q + "» في نص الملف."); return; }
        LinearLayout c = Ui.col(a);
        final Dialog d = Ui.sheet(a, "نتائج «" + q + "»", c);
        ScrollView sc = new ScrollView(a);
        LinearLayout list = Ui.col(a);
        for (final String[] h : hits) {
          LinearLayout r = Ui.col(a);
          r.setPadding(0, Theme.dp(a, 10), 0, Theme.dp(a, 10));
          r.addView(Ui.tv(a, "صفحة " + Arabic.num(Integer.parseInt(h[0])), 13, Theme.primary, 700));
          TextView t = Ui.caption(a, h[1]);
          t.setMaxLines(3);
          r.addView(t);
          r.setOnClickListener(x -> { a.scroller().scrollToPage(Integer.parseInt(h[0]) - 1); d.dismiss(); });
          Ui.press(r);
          list.addView(r);
          list.addView(Ui.divider(a, 0));
        }
        sc.addView(list);
        sc.setLayoutParams(new LinearLayout.LayoutParams(-1, Theme.dp(a, 400)));
        c.addView(sc);
        d.show();
      }
      @Override public void fail(String m) { a.error(m); }
    });
  }

  // ------------------------------------------------------------------ reading comfort

  static void zoom(final ViewerActivity a) {
    LinearLayout c = Ui.col(a);
    final Dialog d = Ui.sheet(a, "نسب التكبير", c);
    final float[] zooms = {0.5f, 0.75f, 1f, 1.5f, 2f};
    final String[] labels = {"٥٠٪", "٧٥٪", "١٠٠٪", "١٥٠٪", "٢٠٠٪"};
    LinearLayout row = Ui.row(a);
    for (int i = 0; i < zooms.length; i++) {
      final float z = zooms[i];
      TextView t = Ui.tv(a, labels[i], 13, Theme.text, 600);
      t.setGravity(Gravity.CENTER);
      t.setMinHeight(Theme.dp(a, 40));
      t.setPadding(Theme.dp(a, 10), 0, Theme.dp(a, 10), 0);
      t.setBackground(Ui.bg(a, Theme.surface2, 999, Theme.line));
      t.setOnClickListener(v -> { a.scroller().zoomTo(z); d.dismiss(); });
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
      if (i > 0) lp.setMarginStart(Theme.dp(a, 6));
      row.addView(t, lp);
    }
    c.addView(row, Ui.lpm(a, -1, -2, 8));
    TextView fitW = Ui.button(a, "ملاءمة العرض", 1, false, v -> { a.scroller().fitWidth(); d.dismiss(); });
    c.addView(fitW, Ui.lpm(a, -1, -2, 12));
    TextView fitP = Ui.button(a, "ملاءمة الصفحة كاملة", 1, false, v -> { a.scroller().fitPage(); d.dismiss(); });
    c.addView(fitP, Ui.lpm(a, -1, -2, 8));
    d.show();
  }

  static void autoScroll(final ViewerActivity a) {
    LinearLayout c = Ui.col(a);
    final Dialog d = Ui.sheet(a, "التمرير التلقائي", c);
    c.addView(Ui.caption(a, "ينزلق الملف وحده لأسفل. اضغط في أي مكان لإيقافه."));
    final String[] names = {"بطيء", "متوسط", "سريع"};
    final float[] speeds = {40, 90, 180};
    for (int i = 0; i < names.length; i++) {
      final float sp = speeds[i];
      TextView b = Ui.button(a, names[i], 1, false, v -> { a.scroller().setAutoScroll(true, sp); d.dismiss(); Ui.toast(a, "بدأ التمرير"); });
      c.addView(b, Ui.lpm(a, -1, -2, 8));
    }
    if (a.scroller().autoScrollOn()) {
      TextView stop = Ui.button(a, "أوقف التمرير", 3, false, v -> { a.scroller().setAutoScroll(false, 0); d.dismiss(); });
      c.addView(stop, Ui.lpm(a, -1, -2, 10));
    }
    d.show();
  }

  static void brightness(final ViewerActivity a) {
    LinearLayout c = Ui.col(a);
    final Dialog d = Ui.sheet(a, "سطوع الشاشة", c);
    final SeekBar sb = new SeekBar(a);
    sb.setMax(90);
    sb.setProgress(70);
    final float[] value = {0.7f};
    sb.setProgressTintList(android.content.res.ColorStateList.valueOf(Theme.primary));
    sb.setThumbTintList(android.content.res.ColorStateList.valueOf(Theme.primary));
    sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
      @Override public void onProgressChanged(SeekBar s, int p, boolean u) {
        value[0] = Math.max(0.05f, p / 100f);
        applyBrightness(a, value[0]);
      }
      @Override public void onStartTrackingTouch(SeekBar s) { }
      @Override public void onStopTrackingTouch(SeekBar s) { }
    });
    c.addView(sb, Ui.lpm(a, -1, -2, 8));
    c.addView(Ui.caption(a, "السطوع يعود لطبيعته عند إغلاق التطبيق."));
    TextView reset = Ui.button(a, "إرجاع السطوع التلقائي", 2, false, v -> {
      WindowManager.LayoutParams lp = a.getWindow().getAttributes();
      lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;
      a.getWindow().setAttributes(lp);
      d.dismiss();
    });
    c.addView(reset, Ui.lpm(a, -1, -2, 12));
    d.show();
  }

  static void applyBrightness(ViewerActivity a, float v) {
    WindowManager.LayoutParams lp = a.getWindow().getAttributes();
    lp.screenBrightness = v;
    a.getWindow().setAttributes(lp);
  }

  static void awake(final ViewerActivity a) {
    boolean on = a.awakeOn();
    if (on) a.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    else a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    a.setAwake(!on);
    Ui.toast(a, on ? "الشاشة تعود للانطفاء" : "الشاشة ستبقى مضاءة");
  }

  static void orient(final ViewerActivity a) {
    LinearLayout c = Ui.col(a);
    final Dialog d = Ui.sheet(a, "قفل الاتجاه", c);
    String[] names = {"تلقائي", "طولي", "عرضي"};
    int[] modes = {ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED, ActivityInfo.SCREEN_ORIENTATION_LOCKED, ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE};
    for (int i = 0; i < names.length; i++) {
      final int m = modes[i];
      final int idx = i;
      TextView b = Ui.button(a, names[i], 1, false, v -> {
        if (idx == 1) a.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LOCKED);
        else a.setRequestedOrientation(m);
        d.dismiss();
      });
      c.addView(b, Ui.lpm(a, -1, -2, 8));
    }
    d.show();
  }

  private static View penPanel;

  /** The highlighter bar: tool, colour, undo, save a copy with the marks, done. */
  static void pen(final ViewerActivity a) {
    final PdfScroll s = a.scroller();
    final FrameLayout root = a.rootView();
    if (penPanel != null && penPanel.getParent() != null) ((android.view.ViewGroup) penPanel.getParent()).removeView(penPanel);
    final int[] type = {Annots.HIGHLIGHT}, color = {Annots.COLORS[0]};
    final LinearLayout p = Ui.col(a);
    p.setBackground(Ui.bg(a, Theme.surface, 18, Theme.line));
    p.setPadding(Theme.dp(a, 10), Theme.dp(a, 8), Theme.dp(a, 10), Theme.dp(a, 8));
    final LinearLayout r1 = Ui.row(a), r2 = Ui.row(a);
    final String[] names = {"تظليل", "خط تحت", "قلم"};
    final List<TextView> tabs = new java.util.ArrayList<>();
    final Runnable paint = () -> {
      for (int i = 0; i < tabs.size(); i++) {
        boolean on = type[0] == i;
        tabs.get(i).setTextColor(on ? Theme.onPrimary : Theme.text);
        tabs.get(i).setTypeface(Theme.face(on ? 700 : 500));
        tabs.get(i).setBackground(Ui.bg(a, on ? Theme.primary : Theme.surface2, 999, on ? 0 : Theme.line));
      }
      s.setPen(type[0], color[0]);
    };
    for (int i = 0; i < names.length; i++) {
      final int idx = i;
      TextView t = Ui.tv(a, names[i], 13.5f, Theme.text, 500);
      t.setGravity(Gravity.CENTER);
      t.setPadding(Theme.dp(a, 14), 0, Theme.dp(a, 14), 0);
      t.setMinHeight(Theme.dp(a, 36));
      t.setOnClickListener(v -> { type[0] = idx; ViewUI.penRun(paint); });
      tabs.add(t);
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
      if (i > 0) lp.setMarginStart(Theme.dp(a, 8));
      r1.addView(t, lp);
    }
    r1.addView(Ui.spacer(a), new LinearLayout.LayoutParams(0, 1, 1));
    r1.addView(Ui.iconBtn(a, R.drawable.ic_undo, Theme.text, 22, v -> s.undoMark()));
    r1.addView(Ui.iconBtn(a, R.drawable.ic_save, Theme.text, 22, v -> penSave(a)));
    r1.addView(Ui.iconBtn(a, R.drawable.ic_check, Theme.primary, 24, v -> {
      s.setPen(-1, 0);
      root.removeView(p);
      penPanel = null;
    }));
    final List<View> dots = new java.util.ArrayList<>();
    for (int i = 0; i < Annots.COLORS.length; i++) {
      final int ci = i;
      View dot = new View(a);
      dot.setOnClickListener(v -> {
        color[0] = Annots.COLORS[ci];
        for (int k = 0; k < dots.size(); k++) {
          dots.get(k).setBackground(Ui.bg(a, Annots.COLORS[k], 999, k == ci ? Theme.text : 0x00000000));
        }
        ViewUI.penRun(paint);
      });
      dot.setBackground(Ui.bg(a, Annots.COLORS[i], 999, i == 0 ? Theme.text : 0x00000000));
      dots.add(dot);
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Theme.dp(a, 30), Theme.dp(a, 30));
      lp.setMarginEnd(Theme.dp(a, 12));
      r2.addView(dot, lp);
    }
    r2.addView(Ui.tv(a, "إصبعان للتحريك والتكبير", 12, Theme.muted, 400));
    p.addView(r1);
    p.addView(Ui.gap(a, 8));
    p.addView(r2);
    FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
    lp.setMargins(Theme.dp(a, 12), 0, Theme.dp(a, 12), Theme.dp(a, 76));
    root.addView(p, lp);
    penPanel = p;
    paint.run();
  }

  static void penRun(Runnable r) { r.run(); }

  static void penClose(ViewerActivity a) {
    if (penPanel != null) { a.rootView().removeView(penPanel); penPanel = null; }
    a.scroller().setPen(-1, 0);
  }

  static void penSave(final ViewerActivity a) {
    final List<Annots.Mark> marks = new java.util.ArrayList<>(a.scroller().marks());
    if (marks.isEmpty()) { Ui.toast(a, "لا يوجد تظليل بعد"); return; }
    final java.io.File tmp = Files.temp(a, a.docName());
    a.job("جارٍ حفظ التظليل…", () -> { Annots.writeInto(a.doc(), tmp, marks); return tmp; }, () -> {
      String base = a.docName() == null ? "Mango-PDF" : a.docName().replaceAll("(?i)\\.pdf$", "");
      final String nm = base + "-مظلل.pdf";
      a.saveAs(tmp, nm, () -> DoneSheet.show(a, tmp, nm, "التظليل صار جزءًا من الملف", null));
    });
  }

  static void spread(final ViewerActivity a) {
    boolean on = !a.scroller().isSpread();
    a.scroller().setSpread(on);
    Ui.toast(a, on ? "عرض صفحتين" : "عرض صفحة واحدة");
  }

  /** Everything about reading comfort in one sheet. */
  static void reading(final ViewerActivity a) {
    LinearLayout c = Ui.col(a);
    final Dialog d = Ui.sheet(a, "القراءة", c);
    c.addView(row(a, R.drawable.ic_zoom_in, "نسب التكبير", v -> { d.dismiss(); zoom(a); }));
    c.addView(row(a, R.drawable.ic_arrow_downward, "تمرير تلقائي", v -> { d.dismiss(); autoScroll(a); }));
    c.addView(row(a, R.drawable.ic_light_mode, "سطوع الشاشة", v -> { d.dismiss(); brightness(a); }));
    c.addView(row(a, R.drawable.ic_visibility, a.awakeOn() ? "إبقاء الشاشة مضاءة: مفعّل" : "إبقاء الشاشة مضاءة",
        v -> { d.dismiss(); awake(a); }));
    c.addView(row(a, R.drawable.ic_sync, "قفل الاتجاه", v -> { d.dismiss(); orient(a); }));
    c.addView(row(a, R.drawable.ic_draw, "تظليل وقلم", v -> { d.dismiss(); pen(a); }));
    c.addView(row(a, R.drawable.ic_view_agenda, a.scroller().isBook() ? "إنهاء وضع الكتاب" : "وضع الكتاب",
        v -> { d.dismiss(); boolean on = !a.scroller().isBook(); a.scroller().setBook(on);
               Ui.toast(a, on ? "وضع الكتاب: اضغط حافة الصفحة أو اسحب لتقلب" : "عاد التمرير العادي"); }));
    c.addView(row(a, R.drawable.ic_layers, a.scroller().isSpread() ? "عرض صفحة واحدة" : "عرض صفحتين",
        v -> { d.dismiss(); spread(a); }));
    d.show();
  }

  static View row(ViewerActivity a, int icon, String label, View.OnClickListener l) {
    LinearLayout r = Ui.row(a);
    r.setPadding(0, Theme.dp(a, 13), 0, Theme.dp(a, 13));
    r.addView(Ui.icon(a, icon, Theme.muted, 21));
    TextView t = Ui.tv(a, label, 15, Theme.text, 500);
    t.setPadding(Theme.dp(a, 12), 0, 0, 0);
    r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    r.setOnClickListener(l);
    Ui.press(r);
    return r;
  }

  static void plain(ViewerActivity a, String title, String body) {
    LinearLayout c = Ui.col(a);
    c.addView(Ui.body(a, body));
    Ui.sheet(a, title, c).show();
  }
}
