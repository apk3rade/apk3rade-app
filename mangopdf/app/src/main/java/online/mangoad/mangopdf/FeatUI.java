package online.mangoad.mangopdf;

import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Every feature in the catalogue, wired to its form and its engine. */
public final class FeatUI {

  private FeatUI() { }

  public static void open(BaseActivity a, Feat f, File src, String name, int page) {
    if (src == null || !src.exists()) { a.error("افتح ملفًا أولًا"); return; }
    switch (f.id) {
      // ------------------------------------------------------------ free tools
      case Feat.TXT: txt(a, src, name); break;
      case Feat.STATS: stats(a, src); break;
      case Feat.ROT_ALL: rotAll(a, src, name); break;
      case Feat.REVERSE: reverse(a, src, name); break;
      case Feat.BLANKS: blanks(a, src, name); break;
      case Feat.CROP: crop(a, src, name); break;
      case Feat.SPLIT_N: splitN(a, src, name); break;
      case Feat.RANGES: ranges(a, src, name); break;
      case Feat.STAMP_IMG: stampImage(a, src, name, page); break;
      case Feat.TITLE: title(a, src, name); break;
      // ------------------------------------------------------------ gold tools
      case Feat.FORM: form(a, src, name); break;
      case Feat.FLATTEN: flatten(a, src, name); break;
      case Feat.BLANK_IN: blankIn(a, src, name, page); break;
      case Feat.INSERT: insert(a, src, name, page); break;
      case Feat.REPLACE: replace(a, src, name, page); break;
      case Feat.DUPLICATE: duplicate(a, src, name, page); break;
      case Feat.NUP: nup(a, src, name); break;
      case Feat.BOOKLET: booklet(a, src, name); break;
      case Feat.RESIZE: resize(a, src, name); break;
      case Feat.CROP_SIDES: cropSides(a, src, name); break;
      case Feat.HEADFOOT: headFoot(a, src, name); break;
      case Feat.BATES: bates(a, src, name); break;
      case Feat.WM_IMAGE: wmImage(a, src, name); break;
      case Feat.STRIP: strip(a, src, name); break;
      case Feat.NOTE: note(a, src, name, page); break;
      case Feat.LINK: link(a, src, name, page); break;
      case Feat.FREE_TEXT: freeText(a, src, name, page); break;
      case Feat.EXTRACT_IMG: extractImages(a, src, name); break;
      case Feat.ATTACH: attach(a, src, name); break;
      case Feat.UNATTACH: unattach(a, src, name); break;
      case Feat.PERMS: perms(a, src, name); break;
      case Feat.LABELS: labels(a, src, name); break;
      case Feat.MERGE_RANGES: mergeRanges(a, src, name); break;
      case Feat.SPLIT_SIZE: splitSize(a, src, name); break;
      case Feat.SIG_LIB: sigLib(a, src, name, page); break;
      default: a.error("هذه الميزة داخل القارئ"); break;
    }
  }

  // ------------------------------------------------------------------ helpers

  static String base(String name) {
    return name == null ? "Mango-PDF" : name.replaceAll("(?i)\\.pdf$", "");
  }

  static void save(BaseActivity a, File tmp, String name, String suffix) {
    final String nm = base(name) + suffix + ".pdf";
    a.saveAs(tmp, nm, () -> DoneSheet.show(a, tmp, nm, null));
  }

  static void saveNote(BaseActivity a, File tmp, String name, String suffix, String note) {
    final String nm = base(name) + suffix + ".pdf";
    a.saveAs(tmp, nm, () -> DoneSheet.show(a, tmp, nm, note, null));
  }

  static void saveZip(BaseActivity a, File zip, String nm) {
    Files.saveAsMime(a, nm, "application/zip", Files.SAVE);
    a.pendingSave = zip;
    a.pendingName = nm;
    a.afterSave = () -> DoneSheet.show(a, zip, nm, null);
  }

  static void saveText(BaseActivity a, File txt, String nm) {
    Files.saveAsMime(a, nm, "text/plain", Files.SAVE);
    a.pendingSave = txt;
    a.pendingName = nm;
    a.afterSave = () -> DoneSheet.show(a, txt, nm, null);
  }

  static void askOther(BaseActivity a, Runnable after) {
    a.afterOther = after;
    Files.pick(a, Files.OPEN_OTHER);
  }

  static void askImage(BaseActivity a, Runnable after) {
    a.afterOther = after;
    Files.pickImage(a, Files.OPEN_IMG);
  }

  static void askAny(BaseActivity a, Runnable after) {
    a.afterOther = after;
    Files.pickAny(a, Files.OPEN_ANY);
  }

  static void run(BaseActivity a, String msg, java.util.concurrent.Callable<Object> work, Runnable ok) {
    a.job(msg, work, ok);
  }

  static void run(BaseActivity a, String msg, java.util.concurrent.Callable<Object> work, BaseActivity.Done done) {
    a.job(msg, work, done);
  }

  static void message(BaseActivity a, String title, String body) {
    LinearLayout c = Ui.col(a);
    c.addView(Ui.body(a, body));
    Ui.sheet(a, title, c).show();
  }

  // ------------------------------------------------------------------ free tools

  static void txt(final BaseActivity a, final File src, final String name) {
    final File outFile = new File(Files.work(a), "text-" + System.currentTimeMillis() + ".txt");
    run(a, "جارٍ استخراج النص…", () -> {
      String[] t = Doc.texts(src, null);
      StringBuilder b = new StringBuilder();
      for (int i = 0; i < t.length; i++) {
        b.append("— صفحة ").append(Arabic.num(i + 1)).append(" —\n");
        b.append(t[i] == null ? "" : t[i].trim()).append("\n\n");
      }
      try (FileOutputStream o = new FileOutputStream(outFile)) { o.write(b.toString().getBytes("UTF-8")); }
      return outFile;
    }, () -> saveText(a, outFile, base(name) + ".txt"));
  }

  /** Newest file with the given prefix; small helper so the job can stay a Callable. */
  static String latest(BaseActivity a, String prefix, String suffix) {
    File[] all = Files.work(a).listFiles();
    File best = null;
    if (all != null) for (File f : all) {
      if (f.getName().startsWith(prefix) && f.getName().endsWith(suffix)) {
        if (best == null || f.lastModified() > best.lastModified()) best = f;
      }
    }
    return best == null ? prefix + suffix : best.getName();
  }

  static void stats(final BaseActivity a, final File src) {
    run(a, "جارٍ الحساب…", () -> Ops.stats(src), new BaseActivity.Done() {
      @Override public void ok(Object v) { statsShow(a, (int[]) v); }
      @Override public void fail(String m) { a.error(m); }
    });
  }

  static void statsShow(final BaseActivity a, int[] s) {
    LinearLayout c = Ui.col(a);
    line(a, c, "الصفحات", Arabic.num(s[0]));
    line(a, c, "الكلمات", Arabic.num(s[1]));
    line(a, c, "الأحرف", Arabic.num(s[2]));
    line(a, c, "وقت القراءة", Arabic.num(s[3]) + " دقيقة تقريبًا");
    Ui.sheet(a, "إحصاءات المستند", c).show();
  }

  static void line(BaseActivity a, LinearLayout c, String k, String v) {
    LinearLayout r = Ui.row(a);
    r.setPadding(0, Theme.dp(a, 8), 0, Theme.dp(a, 8));
    r.addView(Ui.caption(a, k), new LinearLayout.LayoutParams(0, -2, 1));
    r.addView(Ui.tv(a, v, 13, Theme.text, 600), new LinearLayout.LayoutParams(0, -2, 1.3f));
    c.addView(r);
  }

  static void rotAll(final BaseActivity a, final File src, final String name) {
    Forms.Spec s = new Forms.Spec("تدوير كل الصفحات")
        .choice("deg", "الاتجاه", new String[]{"٩٠° يمين", "٩٠° يسار", "١٨٠°"}, new String[]{"90", "-90", "180"}, "90");
    Forms.open(a, s, src, name, 0, (act, v, f, nm) -> {
      final File tmp = Files.temp(act, nm);
      run(act, "جارٍ التدوير…", () -> { Ops.rotateAll(f, tmp, v.num("deg", 90)); return tmp; }, () -> save(act, tmp, nm, "-مدوّر"));
    });
  }

  static void reverse(final BaseActivity a, final File src, final String name) {
    final File tmp = Files.temp(a, name);
    run(a, "جارٍ العكس…", () -> { Ops.reverse(src, tmp); return tmp; }, () -> save(a, tmp, name, "-معكوس"));
  }

  static void blanks(final BaseActivity a, final File src, final String name) {
    run(a, "جارٍ الفحص…", () -> Ops.blankPages(src), new BaseActivity.Done() {
      @Override public void ok(Object v) {
        int[] b = (int[]) v;
        if (b.length == 0) { message(a, "لا صفحات فارغة", "كل الصفحات بها نص أو صور."); return; }
        final File tmp = Files.temp(a, name);
        run(a, "جارٍ الحذف…", () -> { int n = Ops.dropBlanks(src, tmp); return n; }, new BaseActivity.Done() {
          @Override public void ok(Object n) {
            int removed = (Integer) n;
            saveNote(a, tmp, name, "-بلا-فارغ", "حُذفت " + Arabic.num(removed) + " صفحة فارغة");
          }
          @Override public void fail(String m) { a.error(m); }
        });
      }
      @Override public void fail(String m) { a.error(m); }
    });
  }

  static void crop(final BaseActivity a, final File src, final String name) {
    Forms.Spec s = new Forms.Spec("قص الهوامش")
        .lead("سيُقص نفس الهامش من كل الحواف في كل الصفحات.")
        .num("pt", "الهامش بالنقاط (٧٢ نقطة = ٢٫٥ سم)", "24");
    Forms.open(a, s, src, name, 0, (act, v, f, nm) -> {
      final File tmp = Files.temp(act, nm);
      run(act, "جارٍ القص…", () -> { Ops.cropMargins(f, tmp, Math.max(1, v.num("pt", 24))); return tmp; }, () -> save(act, tmp, nm, "-مقصوص"));
    });
  }

  static void splitN(final BaseActivity a, final File src, final String name) {
    Forms.Spec s = new Forms.Spec("تقسيم كل عدد صفحات")
        .lead("كل مجموعة تصبح ملفًا مستقلًا داخل ملف مضغوط.")
        .num("n", "عدد الصفحات في كل ملف", "5");
    Forms.open(a, s, src, name, 0, (act, v, f, nm) -> {
      final File zip = new File(Files.work(act), "split-" + System.currentTimeMillis() + ".zip");
      final int n = Math.max(1, v.num("n", 5));
      run(act, "جارٍ التقسيم…", () -> { Ops.splitEvery(f, zip, n); return zip; },
          () -> saveZip(act, zip, base(nm) + "-كل-" + n + ".zip"));
    });
  }

  static void ranges(final BaseActivity a, final File src, final String name) {
    Forms.Spec s = new Forms.Spec("استخراج نطاقات")
        .lead("اكتب الصفحات التي تريدها في ملف جديد.")
        .text("spec", "النطاق", "مثال: ١-٣، ٥، ٨-١٠", "");
    Forms.open(a, s, src, name, 0, (act, v, f, nm) -> {
      final int pages = Doc.meta(f, null).pages;
      final int[] idx = Ops.parseRanges(v.text("spec"), pages);
      final File tmp = Files.temp(act, nm);
      run(act, "جارٍ الاستخراج…", () -> { Ops.keepRanges(f, tmp, idx); return tmp; },
          () -> saveNote(act, tmp, nm, "-نطاق", Arabic.pages(idx.length)));
    });
  }

  static void stampImage(final BaseActivity a, final File src, final String name, final int page) {
    askImage(a, () -> {
      final File img = a.imageFile;
      if (img == null) return;
      Forms.Spec s = new Forms.Spec("إضافة صورة أو شعار")
          .choice("size", "الحجم", new String[]{"صغير", "متوسط", "كبير"}, new String[]{"0.18", "0.3", "0.45"}, "0.3")
          .choice("pos", "الموضع", new String[]{"أسفل اليمين", "أسفل الوسط", "أعلى اليمين", "الوسط"},
              new String[]{"1", "2", "3", "0"}, "1")
          .choice("scope", "الصفحات", new String[]{"كل الصفحات", "الصفحة الحالية"}, new String[]{"0", "1"}, "0");
      Forms.open(a, s, src, name, page, (act, v, f, nm) -> {
        final Bitmap b = Ops.decode(img);
        if (b == null) { act.error("تعذّرت قراءة الصورة"); return; }
        final File tmp = Files.temp(act, nm);
        final float w = v.dec("size", 0.3f);
        final int pos = v.pick("pos", 1);
        final int scope = v.pick("scope", 0);
        run(act, "جارٍ الإضافة…", () -> {
          float[] an = Doc.anchor(pos);
          Ops.stampImage(f, tmp, b, w, an[0], an[1], scope == 0 ? 0 : page, scope == 0 ? 9999 : page);
          return tmp;
        }, () -> save(act, tmp, nm, "-بشعار"));
      });
    });
  }

  static void title(final BaseActivity a, final File src, final String name) {
    Forms.Spec s = new Forms.Spec("عنوان المستند")
        .lead("العنوان يظهر في برامج القراءة وفي قائمة الملفات.")
        .text("t", "العنوان", "اكتب عنوانًا", "");
    Forms.open(a, s, src, name, 0, (act, v, f, nm) -> {
      final String t = v.text("t").trim();
      if (t.isEmpty()) { act.error("اكتب العنوان أولًا"); return; }
      final File tmp = Files.temp(act, nm);
      run(act, "جارٍ الحفظ…", () -> { Doc.setTitle(f, tmp, t, null); return tmp; }, () -> save(act, tmp, nm, "-عنوان"));
    });
  }

  // ------------------------------------------------------------------ gold tools

  static void form(final BaseActivity a, final File src, final String name) {
    run(a, "جارٍ قراءة النموذج…", () -> Ops.formFields(src), new BaseActivity.Done() {
      @Override public void ok(Object v) {
        @SuppressWarnings("unchecked") final List<String> names = (List<String>) v;
        if (names.isEmpty()) { message(a, "لا يوجد نموذج", "هذا الملف لا يحتوي على خانات نموذج قابلة للتعبئة."); return; }
        Forms.Spec s = new Forms.Spec("تعبئة النموذج")
            .lead("املأ الخانات الفارغة. الخانات غير المدخلة تبقى كما هي.");
        int shown = 0;
        for (String n : names) {
          if (shown++ >= 14) break;
          s.text(n, n, "", "");
        }
        s.check("__flat", "ثبّت النموذج بعد التعبئة", false);
        Forms.open(a, s, src, name, 0, (act, vv, f, nm) -> {
          final Map<String, String> vals = new HashMap<>();
          for (String n : names) {
            String x = vv.text(n);
            if (x != null && !x.isEmpty()) vals.put(n, x);
          }
          if (vals.isEmpty()) { act.error("لم تكتب أي قيمة"); return; }
          final File tmp = Files.temp(act, nm);
          final boolean flat = vv.on("__flat");
          run(act, "جارٍ التعبئة…", () -> Ops.fillForm(act, f, tmp, vals, flat), new BaseActivity.Done() {
            @Override public void ok(Object filled) {
              saveNote(act, tmp, nm, "-معبأ", "تمت تعبئة " + Arabic.num((Integer) filled) + " خانة");
            }
            @Override public void fail(String m) { act.error(m); }
          });
        });
      }
      @Override public void fail(String m) { a.error(m); }
    });
  }

  static void flatten(final BaseActivity a, final File src, final String name) {
    final File tmp = Files.temp(a, name);
    run(a, "جارٍ التثبيت…", () -> { Ops.flatten(src, tmp); return tmp; }, () -> save(a, tmp, name, "-مثبّت"));
  }

  static void blankIn(final BaseActivity a, final File src, final String name, final int page) {
    Forms.Spec s = new Forms.Spec("إدراج صفحة فارغة")
        .num("at", "بعد أي صفحة؟ (٠ = قبل الأولى)", Integer.toString(page + 1))
        .choice("size", "المقاس", new String[]{"A4", "A5", "Letter"}, new String[]{"A4", "A5", "Letter"}, "A4");
    Forms.open(a, s, src, name, page, (act, v, f, nm) -> {
      final File tmp = Files.temp(act, nm);
      final int at = v.num("at", 1);
      final String sz = v.text("size");
      run(act, "جارٍ الإدراج…", () -> { Ops.insertBlank(f, tmp, at, sz); return tmp; }, () -> save(act, tmp, nm, "-صفحة-فارغة"));
    });
  }

  static void insert(final BaseActivity a, final File src, final String name, final int page) {
    askOther(a, () -> {
      final File other = a.otherFile;
      if (other == null) return;
      Forms.Spec s = new Forms.Spec("إدراج صفحات من ملف")
          .lead("سيتم إدخال كل صفحات الملف الثاني: " + (a.otherName == null ? "" : a.otherName))
          .num("at", "قبل أي صفحة؟ (٠ = في النهاية)", Integer.toString(page + 1));
      Forms.open(a, s, src, name, page, (act, v, f, nm) -> {
        final File tmp = Files.temp(act, nm);
        final int at = v.num("at", 1);
        run(act, "جارٍ الإدراج…", () -> { Ops.insertFrom(f, other, tmp, at); return tmp; }, () -> save(act, tmp, nm, "-مدمج-داخلي"));
      });
    });
  }

  static void replace(final BaseActivity a, final File src, final String name, final int page) {
    askOther(a, () -> {
      final File other = a.otherFile;
      if (other == null) return;
      Forms.Spec s = new Forms.Spec("استبدال صفحة")
          .num("at", "صفحة الملف الحالي", Integer.toString(page + 1))
          .num("from", "صفحة الملف الثاني", "1");
      Forms.open(a, s, src, name, page, (act, v, f, nm) -> {
        final File tmp = Files.temp(act, nm);
        final int at = v.num("at", 1) - 1, from = v.num("from", 1) - 1;
        run(act, "جارٍ الاستبدال…", () -> { Ops.replacePage(f, other, from, tmp, at); return tmp; }, () -> save(act, tmp, nm, "-مستبدل"));
      });
    });
  }

  static void duplicate(final BaseActivity a, final File src, final String name, final int page) {
    Forms.Spec s = new Forms.Spec("تكرار صفحة")
        .num("p", "الصفحة", Integer.toString(page + 1))
        .num("times", "عدد النسخ", "1");
    Forms.open(a, s, src, name, page, (act, v, f, nm) -> {
      final File tmp = Files.temp(act, nm);
      final int p = v.num("p", 1) - 1, t = v.num("times", 1);
      run(act, "جارٍ التكرار…", () -> { Ops.duplicate(f, tmp, p, t); return tmp; }, () -> save(act, tmp, nm, "-مكرر"));
    });
  }

  static void nup(final BaseActivity a, final File src, final String name) {
    Forms.Spec s = new Forms.Spec("عدة صفحات في ورقة")
        .choice("per", "الصفحات في الورقة", new String[]{"٢", "٤"}, new String[]{"2", "4"}, "2");
    Forms.open(a, s, src, name, 0, (act, v, f, nm) -> {
      final File tmp = Files.temp(act, nm);
      final int per = v.num("per", 2);
      run(act, "جارٍ الترتيب…", () -> { Ops.nup(f, tmp, per); return tmp; }, () -> save(act, tmp, nm, "-" + per + "-بورقة"));
    });
  }

  static void booklet(final BaseActivity a, final File src, final String name) {
    final File tmp = Files.temp(a, name);
    run(a, "جارٍ ترتيب الكتيّب…", () -> { Ops.booklet(src, tmp); return tmp; }, () -> save(a, tmp, name, "-كتيّب"));
  }

  static void resize(final BaseActivity a, final File src, final String name) {
    Forms.Spec s = new Forms.Spec("تغيير المقاس")
        .choice("size", "المقاس الجديد", new String[]{"A4", "A5", "Letter", "A3"}, new String[]{"A4", "A5", "Letter", "A3"}, "A4");
    Forms.open(a, s, src, name, 0, (act, v, f, nm) -> {
      final File tmp = Files.temp(act, nm);
      final String sz = v.text("size");
      run(act, "جارٍ التغيير…", () -> { Ops.resize(f, tmp, sz); return tmp; }, () -> save(act, tmp, nm, "-" + sz));
    });
  }

  static void cropSides(final BaseActivity a, final File src, final String name) {
    Forms.Spec s = new Forms.Spec("قص لكل حافة")
        .lead("نسبة مئوية من كل حافة، مثل ٥ أو ١٢٫٥.")
        .num("l", "اليمين ٪", "0").num("t", "أعلى ٪", "0").num("r", "اليسار ٪", "0").num("b", "أسفل ٪", "0");
    Forms.open(a, s, src, name, 0, (act, v, f, nm) -> {
      final File tmp = Files.temp(act, nm);
      final float l = v.dec("l", 0) / 100f, t = v.dec("t", 0) / 100f, r = v.dec("r", 0) / 100f, b = v.dec("b", 0) / 100f;
      if (l + r + t + b == 0) { act.error("اختر نسبة أكبر من صفر"); return; }
      run(act, "جارٍ القص…", () -> { Ops.cropSides(f, tmp, l, t, r, b); return tmp; }, () -> save(act, tmp, nm, "-مقصوص-جوانب"));
    });
  }

  static void headFoot(final BaseActivity a, final File src, final String name) {
    Forms.Spec s = new Forms.Spec("رأس وتذييل")
        .lead("استخدم {n} لرقم الصفحة، و{t} للعدد الكلي، و{date} للتاريخ.")
        .text("h", "نص الرأس", "مثال: تقرير شهري", "")
        .text("f", "نص التذييل", "مثال: صفحة {n} من {t}", "")
        .choice("hp", "موضع الرأس", new String[]{"يمين", "يسار", "وسط"}, new String[]{"0", "1", "2"}, "0")
        .choice("fp", "موضع التذييل", new String[]{"يمين", "يسار", "وسط"}, new String[]{"0", "1", "2"}, "2");
    Forms.open(a, s, src, name, 0, (act, v, f, nm) -> {
      if (v.text("h").trim().isEmpty() && v.text("f").trim().isEmpty()) { act.error("اكتب نص الرأس أو التذييل"); return; }
      final File tmp = Files.temp(act, nm);
      final String h = v.text("h"), ft = v.text("f");
      final int hp = v.pick("hp", 0), fp = v.pick("fp", 2);
      run(act, "جارٍ الإضافة…", () -> { Ops.headerFooter(act, f, tmp, h, ft, hp, fp); return tmp; }, () -> save(act, tmp, nm, "-رأس-وتذييل"));
    });
  }

  static void bates(final BaseActivity a, final File src, final String name) {
    Forms.Spec s = new Forms.Spec("ترقيم بيتس")
        .text("prefix", "البادئة", "مثال: ABC-", "ABC-")
        .num("start", "أول رقم", "1")
        .num("digits", "عدد الخانات", "6")
        .choice("pos", "الموضع", new String[]{"أسفل اليمين", "أسفل اليسار", "أسفل الوسط"}, new String[]{"0", "1", "2"}, "0");
    Forms.open(a, s, src, name, 0, (act, v, f, nm) -> {
      final File tmp = Files.temp(act, nm);
      final String pre = v.text("prefix");
      final int start = v.num("start", 1), digits = v.num("digits", 6), pos = v.pick("pos", 0);
      run(act, "جارٍ الترقيم…", () -> { Ops.bates(act, f, tmp, pre, start, digits, pos); return tmp; }, () -> save(act, tmp, nm, "-بيتس"));
    });
  }

  static void wmImage(final BaseActivity a, final File src, final String name) {
    askImage(a, () -> {
      final File img = a.imageFile;
      if (img == null) return;
      Forms.Spec s = new Forms.Spec("علامة مائية بصورة")
          .num("op", "الشفافية ٪", "15")
          .check("tile", "تكرار على الصفحة", false);
      Forms.open(a, s, src, name, 0, (act, v, f, nm) -> {
        final Bitmap b = Ops.decode(img);
        if (b == null) { act.error("تعذّرت قراءة الصورة"); return; }
        final File tmp = Files.temp(act, nm);
        final float op = Math.max(2, Math.min(80, v.dec("op", 15))) / 100f;
        final boolean tile = v.on("tile");
        run(act, "جارٍ الإضافة…", () -> { Ops.watermarkImage(act, f, tmp, b, op, tile); return tmp; }, () -> save(act, tmp, nm, "-علامة-صورة"));
      });
    });
  }

  static void strip(final BaseActivity a, final File src, final String name) {
    final File tmp = Files.temp(a, name);
    run(a, "جارٍ الإزالة…", () -> { int n = Ops.stripAnnots(src, tmp); return n; }, new BaseActivity.Done() {
      @Override public void ok(Object v) {
        saveNote(a, tmp, name, "-نظيف", "أُزيلت " + Arabic.num((Integer) v) + " ملاحظة");
      }
      @Override public void fail(String m) { a.error(m); }
    });
  }

  static void note(final BaseActivity a, final File src, final String name, final int page) {
    Forms.Spec s = new Forms.Spec("ملاحظة لاصقة")
        .text("t", "نص الملاحظة", "اكتب الملاحظة", "")
        .num("p", "الصفحة", Integer.toString(page + 1))
        .choice("pos", "الموضع", new String[]{"أعلى اليمين", "أعلى اليسار", "وسط"}, new String[]{"0.85,0.9", "0.15,0.9", "0.5,0.5"}, "0.85,0.9");
    Forms.open(a, s, src, name, page, (act, v, f, nm) -> {
      final String t = v.text("t").trim();
      if (t.isEmpty()) { act.error("اكتب نص الملاحظة"); return; }
      final File tmp = Files.temp(act, nm);
      final int p = v.num("p", 1) - 1;
      final String[] xy = v.text("pos").split(",");
      final float x = Float.parseFloat(xy[0]), y = Float.parseFloat(xy[1]);
      run(act, "جارٍ الإضافة…", () -> { Ops.addNote(f, tmp, t, p, x, y); return tmp; }, () -> save(act, tmp, nm, "-ملاحظة"));
    });
  }

  static void link(final BaseActivity a, final File src, final String name, final int page) {
    Forms.Spec s = new Forms.Spec("إضافة رابط")
        .text("url", "الرابط", "https://", "https://")
        .num("p", "الصفحة", Integer.toString(page + 1))
        .choice("pos", "الموضع", new String[]{"أعلى", "وسط", "أسفل"}, new String[]{"0.88", "0.5", "0.12"}, "0.5");
    Forms.open(a, s, src, name, page, (act, v, f, nm) -> {
      String url = v.text("url").trim();
      if (!url.startsWith("http")) url = "https://" + url;
      final String u = url;
      final File tmp = Files.temp(act, nm);
      final int p = v.num("p", 1) - 1;
      final float y = Float.parseFloat(v.text("pos"));
      run(act, "جارٍ الإضافة…", () -> { Ops.addLink(f, tmp, u, p, 0.5f, y, 0.6f, 0.08f); return tmp; }, () -> save(act, tmp, nm, "-رابط"));
    });
  }

  static void freeText(final BaseActivity a, final File src, final String name, final int page) {
    Forms.Spec s = new Forms.Spec("كتابة على الصفحة")
        .text("t", "النص", "اكتب ما تريد إضافته", "")
        .num("p", "الصفحة", Integer.toString(page + 1))
        .choice("size", "الحجم", new String[]{"صغير", "متوسط", "كبير"}, new String[]{"0.12", "0.2", "0.3"}, "0.2")
        .choice("pos", "الموضع", new String[]{"وسط", "أعلى", "أسفل", "أعلى اليمين"}, new String[]{"0.5,0.5", "0.5,0.9", "0.5,0.12", "0.75,0.9"}, "0.5,0.5")
        .choice("color", "اللون", new String[]{"أسود", "أحمر", "أزرق"}, new String[]{"0", "1", "2"}, "0");
    Forms.open(a, s, src, name, page, (act, v, f, nm) -> {
      final String t = v.text("t").trim();
      if (t.isEmpty()) { act.error("اكتب النص أولًا"); return; }
      final File tmp = Files.temp(act, nm);
      final int p = v.num("p", 1) - 1;
      final float size = v.dec("size", 0.2f);
      final String[] xy = v.text("pos").split(",");
      final float x = Float.parseFloat(xy[0]), y = Float.parseFloat(xy[1]);
      final int ci = v.pick("color", 0);
      final int color = ci == 1 ? 0xFFC62828 : ci == 2 ? 0xFF1565C0 : Color.BLACK;
      run(act, "جارٍ الكتابة…", () -> { Ops.freeText(act, f, tmp, t, p, x, y, size, color); return tmp; }, () -> save(act, tmp, nm, "-مكتوب"));
    });
  }

  static void extractImages(final BaseActivity a, final File src, final String name) {
    final File zip = new File(Files.work(a), "imgs-" + System.currentTimeMillis() + ".zip");
    run(a, "جارٍ استخراج الصور…", () -> Ops.extractImages(src, zip), new BaseActivity.Done() {
      @Override public void ok(Object v) {
        int n = (Integer) v;
        if (n == 0) { message(a, "لا صور", "هذا الملف لا يحتوي على صور مدمجة."); return; }
        saveZip(a, zip, base(name) + "-صور-" + n + ".zip");
      }
      @Override public void fail(String m) { a.error(m); }
    });
  }

  static void attach(final BaseActivity a, final File src, final String name) {
    askAny(a, () -> {
      final File payload = a.anyFile;
      if (payload == null) return;
      final File tmp = Files.temp(a, name);
      final String nm2 = a.anyName;
      run(a, "جارٍ الإرفاق…", () -> { Ops.attach(src, tmp, payload, nm2); return tmp; },
          () -> saveNote(a, tmp, name, "-مع-مرفق", "أُرفق: " + nm2));
    });
  }

  static void unattach(final BaseActivity a, final File src, final String name) {
    final File zip = new File(Files.work(a), "att-" + System.currentTimeMillis() + ".zip");
    run(a, "جارٍ الاستخراج…", () -> Ops.extractAttachments(src, zip), new BaseActivity.Done() {
      @Override public void ok(Object v) {
        int n = (Integer) v;
        if (n == 0) { message(a, "لا مرفقات", "هذا الملف لا يحتوي على ملفات مرفقة."); return; }
        saveZip(a, zip, base(name) + "-مرفقات.zip");
      }
      @Override public void fail(String m) { a.error(m); }
    });
  }

  static void perms(final BaseActivity a, final File src, final String name) {
    Forms.Spec s = new Forms.Spec("صلاحيات الملف")
        .lead("الملف يفتح بلا كلمة سر، لكن البرامج تحترم المنع. كلمة المالك تحمي التغيير.")
        .text("owner", "كلمة سر المالك", "٤ أحرف على الأقل", "")
        .check("print", "السماح بالطباعة", true)
        .check("copy", "السماح بنسخ النص", true);
    Forms.open(a, s, src, name, 0, (act, v, f, nm) -> {
      final String pw = v.text("owner").trim();
      if (pw.length() < 4) { act.error("اجعل كلمة المالك ٤ أحرف على الأقل"); return; }
      final File tmp = Files.temp(act, nm);
      final boolean pr = v.on("print"), cp = v.on("copy");
      run(act, "جارٍ التطبيق…", () -> { Ops.permissions(f, tmp, pw, pr, cp); return tmp; }, () -> save(act, tmp, nm, "-صلاحيات"));
    });
  }

  static void labels(final BaseActivity a, final File src, final String name) {
    Forms.Spec s = new Forms.Spec("ترقيم مخصص")
        .choice("style", "الشكل", new String[]{"أرقام", "روماني", "حروف"}, new String[]{"decimal", "roman", "letters"}, "decimal")
        .num("start", "أول رقم", "1");
    Forms.open(a, s, src, name, 0, (act, v, f, nm) -> {
      final File tmp = Files.temp(act, nm);
      final String st = v.text("style");
      final int start = v.num("start", 1);
      run(act, "جارٍ الترقيم…", () -> { Ops.pageLabels(f, tmp, st, start); return tmp; }, () -> save(act, tmp, nm, "-ترقيم"));
    });
  }

  static void mergeRanges(final BaseActivity a, final File src, final String name) {
    askOther(a, () -> {
      final File other = a.otherFile;
      if (other == null) return;
      Forms.Spec s = new Forms.Spec("دمج بنطاقات")
          .lead("نطاق من الملف الحالي ونطاق من: " + (a.otherName == null ? "الملف الثاني" : a.otherName))
          .text("a", "نطاق الملف الحالي", "مثال: ١-٣", "1-3")
          .text("b", "نطاق الملف الثاني", "مثال: ١،٣-٤", "1");
      Forms.open(a, s, src, name, 0, (act, v, f, nm) -> {
        final int pa = Doc.meta(f, null).pages, pb = Doc.meta(other, null).pages;
        final int[] ra = Ops.parseRanges(v.text("a"), pa);
        final int[] rb = Ops.parseRanges(v.text("b"), pb);
        final File tmp = Files.temp(act, nm);
        final List<File> ins = new ArrayList<>();
        ins.add(f); ins.add(other);
        final List<int[]> rs = new ArrayList<>();
        rs.add(ra); rs.add(rb);
        run(act, "جارٍ الدمج…", () -> { Ops.mergeRanges(ins, rs, tmp); return tmp; },
            () -> saveNote(act, tmp, nm, "-دمج-نطاقات", Arabic.pages(ra.length + rb.length)));
      });
    });
  }

  static void splitSize(final BaseActivity a, final File src, final String name) {
    Forms.Spec s = new Forms.Spec("تقسيم حسب الحجم")
        .num("mb", "أقصى حجم للملف (ميجابايت)", "5");
    Forms.open(a, s, src, name, 0, (act, v, f, nm) -> {
      final File zip = new File(Files.work(act), "size-" + System.currentTimeMillis() + ".zip");
      final long max = (long) (Math.max(1, v.dec("mb", 5)) * 1024 * 1024);
      run(act, "جارٍ التقسيم…", () -> { Ops.splitBySize(f, zip, max); return zip; }, () -> saveZip(act, zip, base(nm) + "-حسب-الحجم.zip"));
    });
  }

  static void sigLib(final BaseActivity a, final File src, final String name, final int page) {
    LinearLayout c = Ui.col(a);
    c.addView(Ui.body(a, "توقيعاتك المحفوظة. اختر واحدًا ليُضاف إلى الصفحة " + Arabic.num(page + 1) + "."));
    List<File> sigs = SigStore.list(a);
    if (sigs.isEmpty()) c.addView(Ui.caption(a, "لا توجد توقيعات محفوظة بعد."));
    android.widget.HorizontalScrollView hs = new android.widget.HorizontalScrollView(a);
    hs.setHorizontalScrollBarEnabled(false);
    LinearLayout strip = Ui.row(a);
    final Dialog d = Ui.sheet(a, "مكتبة التوقيعات", c);
    for (final File s : sigs) {
      FrameLayout cell = new FrameLayout(a);
      cell.setBackground(Ui.bg(a, Theme.dark ? 0xFF23201C : 0xFFFFFFFF, 12, Theme.line));
      ImageView iv = new ImageView(a);
      iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
      Bitmap b = SigStore.load(s);
      if (b != null) iv.setImageBitmap(b);
      cell.addView(iv, new FrameLayout.LayoutParams(Theme.dp(a, 120), Theme.dp(a, 64), Gravity.CENTER));
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Theme.dp(a, 130), Theme.dp(a, 76));
      lp.setMarginEnd(Theme.dp(a, 10));
      cell.setOnClickListener(v -> {
        d.dismiss();
        stampSig(a, src, name, page, s);
      });
      strip.addView(cell, lp);
    }
    hs.addView(strip);
    if (!sigs.isEmpty()) c.addView(hs, Ui.lpm(a, -1, -2, 10));
    TextView add = Ui.button(a, "ارسم توقيعًا جديدًا", 1, false, v -> {
      d.dismiss();
      newSignature(a, src, name, page);
    });
    c.addView(add, Ui.lpm(a, -1, -2, 14));
    d.show();
  }

  static void newSignature(final BaseActivity a, final File src, final String name, final int page) {
    LinearLayout c = Ui.col(a);
    final SigPad pad = new SigPad(a);
    FrameLayout box = new FrameLayout(a);
    box.setBackground(Ui.bg(a, Theme.dark ? 0xFF23201C : 0xFFFFFFFF, 14, Theme.line));
    box.addView(pad, new FrameLayout.LayoutParams(-1, -1));
    c.addView(box, Ui.lpm(a, -1, 150, 8));
    final Dialog d = Ui.sheet(a, "توقيع جديد", c);
    TextView go = Ui.button(a, "احفظ واستخدم", 0, false, v -> {
      Bitmap ink = pad.export(360);
      if (ink == null) { a.error("ارسم التوقيع أولًا"); return; }
      try {
        File f = SigStore.save(a, ink);
        d.dismiss();
        stampSig(a, src, name, page, f);
      } catch (Exception e) { a.error("تعذّر حفظ التوقيع"); }
    });
    c.addView(go, Ui.lpm(a, -1, -2, 14));
    d.show();
  }

  static void stampSig(final BaseActivity a, final File src, final String name, final int page, final File sig) {
    final Bitmap ink = SigStore.load(sig);
    if (ink == null) { a.error("تعذّر قراءة التوقيع"); return; }
    final File tmp = Files.temp(a, name);
    run(a, "جارٍ الإضافة…", () -> {
      float[] an = Doc.anchor(Doc.POS_BOTTOM_START);
      Ops.stampImage(src, tmp, ink, 0.28f, an[0], an[1], page, page);
      return tmp;
    }, () -> save(a, tmp, name, "-موقّع"));
  }
}
