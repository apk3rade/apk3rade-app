package online.mangoad.mangopdf;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** The route from the free build to the paid one: what the Gold build adds, and where to get it. */
public final class Gold {
  public static final String STORE = "https://apk3rade.mangoad.online/";
  public static final String LISTING = STORE + "app/online.mangoad.mangopdf.gold";

  public static boolean unlocked() { return BuildConfig.GOLD; }

  static final String[][] FEATURES = {
      {"دمج بلا حدود", "اجمع أي عدد من ملفات PDF في ملف واحد بالترتيب الذي تريده"},
      {"حماية بكلمة سر", "أضف كلمة سر لفتح الملف، أو أزلها من ملف محمي"},
      {"ضغط الملف", "قلّل حجم الملفات الكبيرة مع الحفاظ على وضوح الصفحات"},
      {"تصدير الصفحات صورًا", "حوّل أي صفحة أو الملف كله إلى صورة PNG أو JPG"},
      {"ترقيم الصفحات", "أرقام صفحات في المكان والشكل اللذين تختارهما"},
      {"علامة مائية كاملة", "تحكم في الموضع والحجم والشفافية والتكرار"},
      {"توقيعات محفوظة", "احفظ توقيعك مرة واحدة واستخدمه في أي ملف"},
      {"بلا توقيع المتجر", "الملفات التي تحفظها تخرج نظيفة بدون سطر «صُنع بواسطة»"},
  };

  public static void sheet(final Activity a) {
    LinearLayout c = Ui.col(a);
    c.setPadding(0, Theme.dp(a, 4), 0, 0);

    TextView lead = Ui.body(a, "النسخة المجانية تعمل بلا حدود في القراءة والتنظيم. النسخة الذهبية تضيف أدوات الملفات الكبيرة:");
    c.addView(lead);

    for (String[] f : FEATURES) {
      LinearLayout r = Ui.row(a);
      r.setPadding(0, Theme.dp(a, 9), 0, Theme.dp(a, 9));
      r.addView(Ui.icon(a, R.drawable.ic_check, Theme.gold, 18));
      LinearLayout t = Ui.col(a);
      t.setPadding(Theme.dp(a, 10), 0, 0, 0);
      t.addView(Ui.label(a, f[0]));
      t.addView(Ui.caption(a, f[1]));
      r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
      c.addView(r);
    }

    c.addView(Ui.gap(a, 6));
    TextView note = Ui.caption(a, "النسخة الذهبية تُحمَّل من صفحة التطبيق في المتجر بعد تفعيل العضوية الذهبية في حسابك، والدفع يتم هناك.");
    note.setLineSpacing(Theme.dp(a, 2), 1f);
    c.addView(note);

    TextView go = Ui.button(a, "افتح صفحة النسخة الذهبية", 0, false, v -> open(a, LISTING));
    c.addView(go, Ui.lpm(a, -1, -2, 16));

    TextView browse = Ui.tv(a, "تصفح المتجر", 14, Theme.primary, 700);
    browse.setGravity(Gravity.CENTER);
    browse.setPadding(0, Theme.dp(a, 14), 0, Theme.dp(a, 4));
    browse.setOnClickListener(v -> open(a, STORE));
    c.addView(browse, new LinearLayout.LayoutParams(-1, -2));

    Dialog d = Ui.sheet(a, "النسخة الذهبية", c);
    d.show();
  }

  static void open(Activity a, String url) {
    try {
      a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
    } catch (Throwable t) { Ui.toast(a, "تعذّر فتح المتصفح"); }
  }

  /** A locked tool tapped in the free build: say what it is and offer the way up. */
  public static void locked(Activity a, String tool) {
    LinearLayout c = Ui.col(a);
    TextView t = Ui.body(a, "«" + tool + "» متاح في النسخة الذهبية من Mango PDF.");
    c.addView(t);
    c.addView(Ui.gap(a, 4));
    c.addView(Ui.caption(a, "باقي الأدوات تعمل في النسخة المجانية بلا حدود."));
    TextView go = Ui.button(a, "اعرف ما في النسخة الذهبية", 0, false, v -> sheet(a));
    c.addView(go, Ui.lpm(a, -1, -2, 16));
    Ui.sheet(a, tool, c).show();
  }
}
