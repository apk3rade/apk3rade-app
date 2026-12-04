package online.mangoad.mangopdf;

import android.app.Dialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** The tools themselves: each one builds its own small form, runs on a background thread, then saves. */
public final class Tools {

  public static void run(final BaseActivity a, int tool, File src, String name, int page) {
    switch (tool) {
      case Tool.ORGANIZE: organize(a, src, name); break;
      case Tool.SPLIT: split(a, src, name); break;
      case Tool.WATERMARK: watermark(a, src, name); break;
      case Tool.NUMBERS: numbers(a, src, name); break;
      case Tool.PROTECT: protect(a, src, name); break;
      case Tool.UNPROTECT: unprotect(a, src, name); break;
      case Tool.COMPRESS: compress(a, src, name); break;
      case Tool.IMAGES: images(a, src, name, page); break;
      case Tool.SIGN: sign(a, src, name, page); break;
      case Tool.REPAIR: repair(a, src, name); break;
      case Tool.CLEAN: clean(a, src, name); break;
      default: break;
    }
  }

  // ---------------------------------------------------------------- shared widgets

  static EditText field(BaseActivity a, String hint, String prefill, int type) {
    EditText e = new EditText(a);
    e.setHint(hint);
    e.setHintTextColor(Theme.faint);
    e.setTextColor(Theme.text);
    e.setTextSize(15);
    e.setTypeface(Theme.face(400));
    e.setInputType(type);
    e.setTextDirection(android.view.View.TEXT_DIRECTION_RTL);
    e.setGravity(android.view.Gravity.RIGHT | android.view.Gravity.CENTER_VERTICAL);
    e.setBackground(Ui.bg(a, Theme.surface2, 12, Theme.line));
    e.setPadding(Theme.dp(a, 14), Theme.dp(a, 12), Theme.dp(a, 14), Theme.dp(a, 12));
    if (prefill != null) e.setText(prefill);
    return e;
  }

  static LinearLayout chips(BaseActivity a, String[] labels, final int[] value, final int[] holder, int start) {
    LinearLayout row = Ui.row(a);
    final List<TextView> all = new ArrayList<>();
    for (int i = 0; i < labels.length; i++) {
      final int idx = i;
      TextView t = Ui.tv(a, labels[i], 13.5f, i == start ? Theme.onPrimary : Theme.text, i == start ? 700 : 500);
      t.setGravity(Gravity.CENTER);
      t.setPadding(Theme.dp(a, 14), 0, Theme.dp(a, 14), 0);
      t.setMinHeight(Theme.dp(a, 38));
      t.setBackground(Ui.bg(a, i == start ? Theme.primary : Theme.surface2, 999, i == start ? 0 : Theme.line));
      t.setOnClickListener(v -> {
        holder[0] = value[idx];
        for (int k = 0; k < all.size(); k++) {
          boolean on = k == idx;
          TextView x = all.get(k);
          x.setTextColor(on ? Theme.onPrimary : Theme.text);
          x.setTypeface(Theme.face(on ? 700 : 500));
          x.setBackground(Ui.bg(a, on ? Theme.primary : Theme.surface2, 999, on ? 0 : Theme.line));
        }
      });
      all.add(t);
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
      if (i > 0) lp.setMarginStart(Theme.dp(a, 8));
      row.addView(t, lp);
    }
    return row;
  }

  static TextView primary(BaseActivity a, String label, View.OnClickListener l) {
    return Ui.button(a, label, 0, false, l);
  }

  static void sheetRow(LinearLayout parent, BaseActivity a, String label, View v) {
    TextView t = Ui.label(a, label);
    t.setPadding(0, Theme.dp(a, 14), 0, Theme.dp(a, 6));
    parent.addView(t);
    parent.addView(v);
  }

  // ---------------------------------------------------------------- merge

  public static void merge(final BaseActivity a, final List<File> files, final List<Uri> uris) {
    if (files.size() < 2) { a.error("اختر ملفين على الأقل"); return; }
    if (!Gold.unlocked() && files.size() > 2) {
      Gold.locked(a, "دمج أكثر من ملفين");
      return;
    }
    LinearLayout c = Ui.col(a);
    c.addView(Ui.body(a, "سيتم دمج الملفات بالترتيب التالي. الملف الأول في الأعلى."));
    final List<File> order = new ArrayList<>(files);
    final LinearLayout list = Ui.col(a);
    c.addView(list, Ui.lpm(a, -1, -2, 8));
    final Runnable[] redraw = new Runnable[1];
    redraw[0] = () -> {
      list.removeAllViews();
      for (int i = 0; i < order.size(); i++) {
        final int idx = i;
        LinearLayout r = Ui.row(a);
        r.setPadding(0, Theme.dp(a, 8), 0, Theme.dp(a, 8));
        r.addView(Ui.tv(a, Arabic.num(i + 1), 13, Theme.muted, 700), new LinearLayout.LayoutParams(Theme.dp(a, 26), -2));
        r.addView(Ui.icon(a, R.drawable.ic_picture_as_pdf, Theme.primary, 18));
        String nm = i < uris.size() ? Files.name(a, uris.get(idx)) : order.get(idx).getName();
        TextView t = Ui.tv(a, nm, 14, Theme.text, 500);
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        t.setPadding(Theme.dp(a, 8), 0, 0, 0);
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        if (i > 0) r.addView(Ui.iconBtn(a, R.drawable.ic_arrow_upward, Theme.muted, 18, v -> {
          File f = order.remove(idx);
          order.add(idx - 1, f);
          redraw[0].run();
        }));
        list.addView(r);
      }
    };
    redraw[0].run();

    final Dialog d = Ui.sheet(a, "دمج الملفات", c);
    TextView go = primary(a, "ادمج الآن", v -> {
      d.dismiss();
      final File tmp = Files.temp(a, "دمج");
      a.job("جارٍ الدمج…", () -> { Doc.merge(order, tmp); return tmp; }, () -> {
        final String nm = "Mango-PDF-مدموج.pdf";
        a.saveAs(tmp, nm, () -> DoneSheet.show(a, tmp, nm, null));
      });
    });
    c.addView(go, Ui.lpm(a, -1, -2, 16));
    d.show();
  }

  // ---------------------------------------------------------------- organize

  static void organize(BaseActivity a, File src, String name) {
    Intent i = new Intent(a, OrganizeActivity.class);
    i.putExtra(OrganizeActivity.EXTRA_FILE, src.getPath());
    i.putExtra(OrganizeActivity.EXTRA_NAME, name);
    a.startActivity(i);
  }

  // ---------------------------------------------------------------- split

  static void split(final BaseActivity a, final File src, final String name) {
    final Doc.Meta[] m = new Doc.Meta[1];
    a.job("جارٍ قراءة الملف…", () -> Doc.meta(src, null), new BaseActivity.Done() {
      @Override public void ok(Object v) {
        m[0] = (Doc.Meta) v;
        form(a, src, name, m[0]);
      }
      @Override public void fail(String msg) { a.error(msg); }
    });
  }

  private static void form(final BaseActivity a, final File src, final String name, final Doc.Meta meta) {
    LinearLayout c = Ui.col(a);
    c.addView(Ui.body(a, "الملف " + Arabic.pages(meta.pages) + ". اكتب نطاق الصفحات الذي تريده."));
    LinearLayout row = Ui.row(a);
    final EditText from = field(a, "من", "1", InputType.TYPE_CLASS_NUMBER);
    final EditText to = field(a, "إلى", Integer.toString(meta.pages), InputType.TYPE_CLASS_NUMBER);
    row.addView(from, new LinearLayout.LayoutParams(0, -2, 1));
    row.addView(Ui.hgap(a, 10));
    row.addView(to, new LinearLayout.LayoutParams(0, -2, 1));
    sheetRow(c, a, "من صفحة إلى صفحة", row);
    final int[] each = {0};
    final boolean gold = Gold.unlocked();
    final TextView eachBtn = Ui.tv(a, "صفحة واحدة لكل ملف" + (gold ? "" : " · ذهبي"), 13.5f, gold ? Theme.text : Theme.gold, 600);
    eachBtn.setPadding(Theme.dp(a, 14), Theme.dp(a, 12), Theme.dp(a, 14), Theme.dp(a, 12));
    eachBtn.setBackground(Ui.bg(a, Theme.surface2, 12, Theme.line));
    eachBtn.setOnClickListener(v -> {
      if (!gold) { Gold.locked(a, "تقسيم كل صفحة في ملف"); return; }
      each[0] = each[0] == 0 ? 1 : 0;
      eachBtn.setBackground(Ui.bg(a, each[0] == 1 ? Theme.tint : Theme.surface2, 12, each[0] == 1 ? Theme.primary : Theme.line));
    });
    c.addView(eachBtn, Ui.lpm(a, -1, -2, 10));

    final Dialog d = Ui.sheet(a, "تقسيم واستخراج", c);
    TextView go = primary(a, "استخرج", v -> {
      int f, t;
      try { f = Integer.parseInt(from.getText().toString().trim()); } catch (Exception e) { f = 1; }
      try { t = Integer.parseInt(to.getText().toString().trim()); } catch (Exception e) { t = meta.pages; }
      f = Math.max(1, Math.min(meta.pages, f));
      t = Math.max(f, Math.min(meta.pages, t));
      final int ff = f, tt = t;
      d.dismiss();
      if (each[0] == 1) {
        final File zip = new File(Files.work(a), "Mango-PDF-صفحات.zip");
        a.job("جارٍ التقسيم…", () -> {
          try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(zip))) {
            for (int i = ff; i <= tt; i++) {
              File one = new File(Files.work(a), "p" + i + ".pdf");
              Doc.keep(src, one, new int[]{i - 1}, new int[]{0}, null);
              z.putNextEntry(new ZipEntry("page-" + i + ".pdf"));
              byte[] b = new byte[(int) one.length()];
              try (java.io.FileInputStream in = new java.io.FileInputStream(one)) { in.read(b); }
              z.write(b);
              z.closeEntry();
              one.delete();
            }
          }
          return zip;
        }, () -> {
          final String nm = "Mango-PDF-صفحات.zip";
          Files.saveAsMime(a, nm, "application/zip", Files.SAVE);
          a.pendingSave = zip;
          a.pendingName = nm;
          a.afterSave = () -> DoneSheet.show(a, zip, nm, null);
        });
        return;
      }
      final File tmp = Files.temp(a, name);
      a.job("جارٍ الاستخراج…", () -> {
        int n = tt - ff + 1;
        int[] order = new int[n], rot = new int[n];
        for (int i = 0; i < n; i++) order[i] = ff - 1 + i;
        Doc.keep(src, tmp, order, rot, null);
        return tmp;
      }, () -> {
        String base = name == null ? "Mango-PDF" : name.replaceAll("(?i)\\.pdf$", "");
        final String nm = base + "-صفحات-" + ff + "-" + tt + ".pdf";
        a.saveAs(tmp, nm, () -> DoneSheet.show(a, tmp, nm, null));
      });
    });
    c.addView(go, Ui.lpm(a, -1, -2, 16));
    d.show();
  }

  // ---------------------------------------------------------------- watermark

  static void watermark(final BaseActivity a, final File src, final String name) {
    LinearLayout c = Ui.col(a);
    final EditText text = field(a, "نص العلامة المائية", "", InputType.TYPE_CLASS_TEXT);
    sheetRow(c, a, "النص", text);
    final int[] opacity = {18};
    final TextView opLabel = Ui.caption(a, "الشفافية " + Arabic.num(18) + "٪");
    SeekBar sb = new SeekBar(a);
    sb.setMax(60);
    sb.setProgress(18);
    sb.setProgressTintList(android.content.res.ColorStateList.valueOf(Theme.primary));
    sb.setThumbTintList(android.content.res.ColorStateList.valueOf(Theme.primary));
    sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
      @Override public void onProgressChanged(SeekBar s, int p, boolean u) { opacity[0] = Math.max(4, p); opLabel.setText("الشفافية " + Arabic.num(opacity[0]) + "٪"); }
      @Override public void onStartTrackingTouch(SeekBar s) { }
      @Override public void onStopTrackingTouch(SeekBar s) { }
    });
    c.addView(opLabel, Ui.lpm(a, -1, -2, 12));
    c.addView(sb);
    final boolean gold = Gold.unlocked();
    final int[] tile = {0};
    final TextView tileBtn = Ui.tv(a, "تكرار العلامة على الصفحة" + (gold ? "" : " · ذهبي"), 13.5f, gold ? Theme.text : Theme.gold, 600);
    tileBtn.setPadding(Theme.dp(a, 14), Theme.dp(a, 12), Theme.dp(a, 14), Theme.dp(a, 12));
    tileBtn.setBackground(Ui.bg(a, Theme.surface2, 12, Theme.line));
    tileBtn.setOnClickListener(v -> {
      if (!gold) { Gold.locked(a, "تكرار العلامة المائية"); return; }
      tile[0] = tile[0] == 0 ? 1 : 0;
      tileBtn.setBackground(Ui.bg(a, tile[0] == 1 ? Theme.tint : Theme.surface2, 12, tile[0] == 1 ? Theme.primary : Theme.line));
    });
    c.addView(tileBtn, Ui.lpm(a, -1, -2, 10));

    final Dialog d = Ui.sheet(a, "علامة مائية", c);
    TextView go = primary(a, "أضف العلامة", v -> {
      final String s = text.getText().toString().trim();
      if (s.isEmpty()) { a.error("اكتب نص العلامة أولًا"); return; }
      d.dismiss();
      final File tmp = Files.temp(a, name);
      a.job("جارٍ الإضافة…", () -> {
        Doc.watermark(a, src, tmp, s, opacity[0] / 100f, 0.55f, tile[0] == 1, 0, 9999, null);
        return tmp;
      }, () -> {
        String base = name == null ? "Mango-PDF" : name.replaceAll("(?i)\\.pdf$", "");
        final String nm = base + "-علامة.pdf";
        a.saveAs(tmp, nm, () -> DoneSheet.show(a, tmp, nm, null));
      });
    });
    c.addView(go, Ui.lpm(a, -1, -2, 16));
    d.show();
  }

  // ---------------------------------------------------------------- page numbers

  static void numbers(final BaseActivity a, final File src, final String name) {
    LinearLayout c = Ui.col(a);
    final String[] pat = {"{n}"};
    final String[] pats = {"١", "١ / ٢٤", "صفحة ١"};
    final String[] patVals = {"{n}", "{n} / {t}", "صفحة {n}"};
    final int[] pv = new int[1];
    LinearLayout p = Ui.row(a);
    final List<TextView> all = new ArrayList<>();
    for (int i = 0; i < pats.length; i++) {
      final int idx = i;
      TextView t = Ui.tv(a, pats[i], 13.5f, i == 0 ? Theme.onPrimary : Theme.text, i == 0 ? 700 : 500);
      t.setGravity(Gravity.CENTER);
      t.setPadding(Theme.dp(a, 14), 0, Theme.dp(a, 14), 0);
      t.setMinHeight(Theme.dp(a, 38));
      t.setBackground(Ui.bg(a, i == 0 ? Theme.primary : Theme.surface2, 999, i == 0 ? 0 : Theme.line));
      t.setOnClickListener(v -> {
        pat[0] = patVals[idx];
        for (int k = 0; k < all.size(); k++) {
          boolean on = k == idx;
          TextView x = all.get(k);
          x.setTextColor(on ? Theme.onPrimary : Theme.text);
          x.setBackground(Ui.bg(a, on ? Theme.primary : Theme.surface2, 999, on ? 0 : Theme.line));
        }
      });
      all.add(t);
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
      if (i > 0) lp.setMarginStart(Theme.dp(a, 8));
      p.addView(t, lp);
    }
    sheetRow(c, a, "شكل الرقم", p);
    final int[] pos = {Doc.POS_BOTTOM_CENTER};
    c.addView(Ui.label(a, "الموضع").getClass() == null ? null : null);
    TextView posLabel = Ui.label(a, "الموضع");
    posLabel.setPadding(0, Theme.dp(a, 14), 0, Theme.dp(a, 6));
    c.addView(posLabel);
    c.addView(chips(a, new String[]{"أسفل الوسط", "أسفل اليمين", "أسفل اليسار"}, new int[]{Doc.POS_BOTTOM_CENTER, Doc.POS_BOTTOM_START, Doc.POS_BOTTOM_END}, pos, 0));
    final Dialog d = Ui.sheet(a, "ترقيم الصفحات", c);
    TextView go = primary(a, "أضف الأرقام", v -> {
      d.dismiss();
      final File tmp = Files.temp(a, name);
      a.job("جارٍ الترقيم…", () -> { Doc.numbers(a, src, tmp, pat[0], pos[0], 0, 9999, null); return tmp; },
          () -> {
            String base = name == null ? "Mango-PDF" : name.replaceAll("(?i)\\.pdf$", "");
            final String nm = base + "-مرقّم.pdf";
            a.saveAs(tmp, nm, () -> DoneSheet.show(a, tmp, nm, null));
          });
    });
    c.addView(go, Ui.lpm(a, -1, -2, 16));
    d.show();
  }

  // ---------------------------------------------------------------- protect

  static void protect(final BaseActivity a, final File src, final String name) {
    LinearLayout c = Ui.col(a);
    c.addView(Ui.body(a, "سيطلب التطبيق هذه الكلمة عند فتح الملف. احفظها في مكان آمن."));
    final EditText p1 = field(a, "كلمة السر", "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
    final EditText p2 = field(a, "تأكيد كلمة السر", "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
    sheetRow(c, a, "كلمة السر", p1);
    sheetRow(c, a, "التأكيد", p2);
    final Dialog d = Ui.sheet(a, "حماية بكلمة سر", c);
    TextView go = primary(a, "احمِ الملف", v -> {
      String s1 = p1.getText().toString(), s2 = p2.getText().toString();
      if (s1.length() < 4) { a.error("اجعل الكلمة ٤ أحرف على الأقل"); return; }
      if (!s1.equals(s2)) { a.error("الكلمتان غير متطابقتين"); return; }
      d.dismiss();
      final File tmp = Files.temp(a, name);
      a.job("جارٍ الحماية…", () -> { Doc.protect(src, tmp, s1, s1, null); return tmp; }, () -> {
        String base = name == null ? "Mango-PDF" : name.replaceAll("(?i)\\.pdf$", "");
        final String nm = base + "-محمي.pdf";
        a.saveAs(tmp, nm, () -> DoneSheet.show(a, tmp, nm, null));
      });
    });
    c.addView(go, Ui.lpm(a, -1, -2, 16));
    d.show();
  }

  static void unprotect(final BaseActivity a, final File src, final String name) {
    LinearLayout c = Ui.col(a);
    c.addView(Ui.body(a, "أدخل كلمة السر الحالية لإزالة القفل عن الملف."));
    final EditText p1 = field(a, "كلمة السر", "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
    sheetRow(c, a, "كلمة السر", p1);
    final Dialog d = Ui.sheet(a, "إزالة كلمة السر", c);
    TextView go = primary(a, "أزل القفل", v -> {
      final String s1 = p1.getText().toString();
      d.dismiss();
      final File tmp = Files.temp(a, name);
      a.job("جارٍ إزالة القفل…", () -> { Doc.unprotect(src, tmp, s1); return tmp; }, new BaseActivity.Done() {
        @Override public void ok(Object v) {
          String base = name == null ? "Mango-PDF" : name.replaceAll("(?i)\\.pdf$", "");
          final String nm = base + "-بلا-قفل.pdf";
          a.saveAs(tmp, nm, () -> DoneSheet.show(a, tmp, nm, null));
        }
        @Override public void fail(String msg) { a.error("كلمة السر غير صحيحة أو الملف غير محمي"); }
      });
    });
    c.addView(go, Ui.lpm(a, -1, -2, 16));
    d.show();
  }

  // ---------------------------------------------------------------- compress

  static void compress(final BaseActivity a, final File src, final String name) {
    LinearLayout c = Ui.col(a);
    c.addView(Ui.body(a, "الحجم الحالي " + Files.human(src.length()) + ". اختر درجة الضغط."));
    final int[] level = {0};
    final int[][] cfg = {{1600, 78}, {1200, 62}, {900, 45}};
    TextView l = Ui.label(a, "الدرجة");
    l.setPadding(0, Theme.dp(a, 14), 0, Theme.dp(a, 6));
    c.addView(l);
    c.addView(chips(a, new String[]{"متوسط", "قوي", "أقصى"}, new int[]{0, 1, 2}, level, 0));
    final Dialog d = Ui.sheet(a, "ضغط الملف", c);
    TextView go = primary(a, "اضغط", v -> {
      d.dismiss();
      final File tmp = Files.temp(a, name);
      a.job("جارٍ الضغط…", () -> {
        Doc.compress(src, tmp, cfg[level[0]][0], cfg[level[0]][1], null);
        return tmp;
      }, () -> {
        String base = name == null ? "Mango-PDF" : name.replaceAll("(?i)\\.pdf$", "");
        final String nm = base + "-مضغوط.pdf";
        long before = src.length(), after = tmp.length();
        String note = after < before
            ? "من " + Files.human(before) + " إلى " + Files.human(after) + " (" + Math.round(100 - after * 100.0 / before) + "٪ أقل)"
            : "الملف كان مضغوطًا بالفعل، والحجم لم يقل";
        a.saveAs(tmp, nm, () -> DoneSheet.show(a, tmp, nm, note, null));
      });
    });
    c.addView(go, Ui.lpm(a, -1, -2, 16));
    d.show();
  }

  // ---------------------------------------------------------------- image to pdf, repair, clean

  static void imagesToPdf(final BaseActivity a, final List<File> imgs) {
    LinearLayout c = Ui.col(a);
    c.addView(Ui.body(a, "سيصبح كل ملف صورة صفحة. الترتيب الحالي: الأولى في الأعلى."));
    final List<File> order = new ArrayList<>(imgs);
    final LinearLayout list = Ui.col(a);
    c.addView(list, Ui.lpm(a, -1, -2, 8));
    final Runnable[] redraw = new Runnable[1];
    redraw[0] = () -> {
      list.removeAllViews();
      for (int i = 0; i < order.size(); i++) {
        final int idx = i;
        LinearLayout r = Ui.row(a);
        r.setPadding(0, Theme.dp(a, 8), 0, Theme.dp(a, 8));
        r.addView(Ui.tv(a, Arabic.num(i + 1), 13, Theme.muted, 700), new LinearLayout.LayoutParams(Theme.dp(a, 26), -2));
        r.addView(Ui.icon(a, R.drawable.ic_image, Theme.primary, 18));
        TextView t = Ui.tv(a, order.get(idx).getName().replaceFirst("^[0-9a-f]+-", ""), 14, Theme.text, 500);
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        t.setPadding(Theme.dp(a, 8), 0, 0, 0);
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        if (i > 0) r.addView(Ui.iconBtn(a, R.drawable.ic_arrow_upward, Theme.muted, 18, v -> {
          File f = order.remove(idx);
          order.add(idx - 1, f);
          redraw[0].run();
        }));
        list.addView(r);
      }
    };
    redraw[0].run();
    final int[] fit = {0};
    c.addView(Ui.label(a, "مقاس الصفحة"), Ui.lpm(a, -2, -2, 10));
    c.addView(chips(a, new String[]{"مثل الصورة", "A4"}, new int[]{0, 1}, fit, 0), Ui.lpm(a, -2, -2, 6));
    final Dialog d = Ui.sheet(a, "صور إلى PDF", c);
    TextView go = primary(a, "أنشئ الملف", v -> {
      d.dismiss();
      final File tmp = Files.temp(a, "صور");
      a.job("جارٍ إنشاء الملف…", () -> { Ops.imagesToPdf(order, tmp, fit[0] == 1); return tmp; }, () -> {
        final String nm = "Mango-PDF-صور.pdf";
        a.saveAs(tmp, nm, () -> DoneSheet.show(a, tmp, nm, Arabic.pages(order.size()) + " من الصور", null));
      });
    });
    c.addView(go, Ui.lpm(a, -1, -2, 16));
    d.show();
  }

  static void repair(final BaseActivity a, final File src, final String name) {
    LinearLayout c = Ui.col(a);
    c.addView(Ui.body(a, "سيحاول التطبيق قراءة الملف مهما كان تالفًا، ويعيد بناء هيكله في ملف جديد. الأصل لا يتغير."));
    final Dialog d = Ui.sheet(a, "إصلاح ملف تالف", c);
    TextView go = primary(a, "أصلح الآن", v -> {
      d.dismiss();
      final File tmp = Files.temp(a, name);
      final int[] res = new int[2];
      a.job("جارٍ الإصلاح…", () -> { int[] r = Ops.repair(src, tmp); res[0] = r[0]; res[1] = r[1]; return tmp; }, () -> {
        String base = name == null ? "Mango-PDF" : name.replaceAll("(?i)\\.pdf$", "");
        final String nm = base + "-مُصلح.pdf";
        String note = "تم إنقاذ " + Arabic.pages(res[0]) + (res[1] > 0 ? "، وتعذّرت " + Arabic.pages(res[1]) : "");
        a.saveAs(tmp, nm, () -> DoneSheet.show(a, tmp, nm, note, null));
      });
    });
    c.addView(go, Ui.lpm(a, -1, -2, 16));
    d.show();
  }

  static void clean(final BaseActivity a, final File src, final String name) {
    LinearLayout c = Ui.col(a);
    c.addView(Ui.body(a, "يحذف اسم المؤلف والبرنامج والتواريخ، والتعليقات، والأكواد المضمّنة، وإجراءات الفتح التلقائي. المحتوى المرئي يبقى كما هو."));
    final Dialog d = Ui.sheet(a, "تنظيف الملف", c);
    TextView go = primary(a, "نظّف", v -> {
      d.dismiss();
      final File tmp = Files.temp(a, name);
      final int[] n = new int[1];
      a.job("جارٍ التنظيف…", () -> { n[0] = Ops.clean(src, tmp); return tmp; }, () -> {
        String base = name == null ? "Mango-PDF" : name.replaceAll("(?i)\\.pdf$", "");
        final String nm = base + "-نظيف.pdf";
        String note = "حُذف " + Arabic.num(n[0]) + " من العناصر الخفية";
        a.saveAs(tmp, nm, () -> DoneSheet.show(a, tmp, nm, note, null));
      });
    });
    c.addView(go, Ui.lpm(a, -1, -2, 16));
    d.show();
  }

  // ---------------------------------------------------------------- images

  static void images(final BaseActivity a, final File src, final String name, final int page) {
    LinearLayout c = Ui.col(a);
    final int[] fmt = {0};
    TextView l = Ui.label(a, "الصيغة");
    l.setPadding(0, 0, 0, Theme.dp(a, 6));
    c.addView(l);
    c.addView(chips(a, new String[]{"PNG", "JPG"}, new int[]{0, 1}, fmt, 0));
    final int[] scope = {0};
    TextView l2 = Ui.label(a, "الصفحات");
    l2.setPadding(0, Theme.dp(a, 14), 0, Theme.dp(a, 6));
    c.addView(l2);
    c.addView(chips(a, new String[]{"كل الصفحات", "الصفحة الحالية"}, new int[]{0, 1}, scope, 0));
    final Dialog d = Ui.sheet(a, "تصدير صورًا", c);
    TextView go = primary(a, "صدّر", v -> {
      d.dismiss();
      if (scope[0] == 1) {
        final File out = new File(Files.work(a), "Mango-PDF-صفحة-" + (page + 1) + (fmt[0] == 0 ? ".png" : ".jpg"));
        a.job("جارٍ التصدير…", () -> {
          Bitmap b = Render.page(src, page, 1600);
          try (FileOutputStream o = new FileOutputStream(out)) {
            b.compress(fmt[0] == 0 ? Bitmap.CompressFormat.PNG : Bitmap.CompressFormat.JPEG, 92, o);
          }
          return out;
        }, () -> {
          final String nm = "Mango-PDF-صفحة-" + (page + 1) + (fmt[0] == 0 ? ".png" : ".jpg");
          Files.saveAsMime(a, nm, fmt[0] == 0 ? "image/png" : "image/jpeg", Files.SAVE);
          a.pendingSave = out; a.pendingName = nm; a.afterSave = () -> DoneSheet.show(a, out, nm, null);
        });
        return;
      }
      final File zip = new File(Files.work(a), "Mango-PDF-صور.zip");
      a.job("جارٍ التصدير…", () -> {
        int n = Render.count(src);
        try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(zip))) {
          for (int i = 0; i < n; i++) {
            Bitmap b = Render.page(src, i, 1600);
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            b.compress(fmt[0] == 0 ? Bitmap.CompressFormat.PNG : Bitmap.CompressFormat.JPEG, 92, bo);
            z.putNextEntry(new ZipEntry("page-" + (i + 1) + (fmt[0] == 0 ? ".png" : ".jpg")));
            z.write(bo.toByteArray());
            z.closeEntry();
            b.recycle();
          }
        }
        return zip;
      }, () -> {
        final String nm = "Mango-PDF-صور.zip";
        Files.saveAsMime(a, nm, "application/zip", Files.SAVE);
        a.pendingSave = zip; a.pendingName = nm; a.afterSave = () -> DoneSheet.show(a, zip, nm, null);
      });
    });
    c.addView(go, Ui.lpm(a, -1, -2, 16));
    d.show();
  }

  // ---------------------------------------------------------------- sign

  static void sign(final BaseActivity a, final File src, final String name, final int page) {
    LinearLayout c = Ui.col(a);
    c.addView(Ui.caption(a, "ارسم توقيعك داخل المربع، ثم اختر موضعه على الصفحة " + Arabic.num(page + 1) + "."));
    final SigPad pad = new SigPad(a);
    FrameLayout box = new FrameLayout(a);
    box.setBackground(Ui.bg(a, Theme.dark ? 0xFF23201C : 0xFFFFFFFF, 14, Theme.line));
    box.addView(pad, new FrameLayout.LayoutParams(-1, -1));
    c.addView(box, Ui.lpm(a, -1, 150, 10));
    TextView clear = Ui.tv(a, "امسح", 13, Theme.primary, 700);
    clear.setPadding(0, Theme.dp(a, 10), 0, 0);
    clear.setOnClickListener(v -> pad.clear());
    c.addView(clear);
    final int[] pos = {Doc.POS_BOTTOM_START};
    TextView l = Ui.label(a, "الموضع");
    l.setPadding(0, Theme.dp(a, 10), 0, Theme.dp(a, 6));
    c.addView(l);
    c.addView(chips(a, new String[]{"أسفل اليمين", "أسفل الوسط", "أسفل اليسار"}, new int[]{Doc.POS_BOTTOM_START, Doc.POS_BOTTOM_CENTER, Doc.POS_BOTTOM_END}, pos, 0));
    final Dialog d = Ui.sheet(a, "إضافة توقيع", c);
    TextView go = primary(a, "أضف التوقيع", v -> {
      final Bitmap ink = pad.export(360);
      if (ink == null) { a.error("ارسم التوقيع أولًا"); return; }
      d.dismiss();
      final File tmp = Files.temp(a, name);
      a.job("جارٍ الإضافة…", () -> {
        float[] an = Doc.anchor(pos[0]);
        Doc.stamp(src, tmp, ink, 0.30f, an[0], Math.max(an[1], 0.07f), 0, 1f, page, page, null);
        return tmp;
      }, () -> {
        String base = name == null ? "Mango-PDF" : name.replaceAll("(?i)\\.pdf$", "");
        final String nm = base + "-موقّع.pdf";
        a.saveAs(tmp, nm, () -> DoneSheet.show(a, tmp, nm, null));
      });
    });
    c.addView(go, Ui.lpm(a, -1, -2, 14));
    d.show();
  }
}
