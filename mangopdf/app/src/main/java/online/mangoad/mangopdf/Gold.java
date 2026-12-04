package online.mangoad.mangopdf;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.net.Uri;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/** The route from the free build to the paid one: the 25 Gold features and where to get them. */
public final class Gold {
  public static final String STORE = "https://apk3rade.mangoad.online/";
  public static final String LISTING = STORE + "app/online.mangoad.mangopdf.gold";

  public static boolean unlocked() { return BuildConfig.GOLD; }

  public static void sheet(final Activity a) {
    LinearLayout c = Ui.col(a);
    c.setPadding(0, Theme.dp(a, 4), 0, 0);

    TextView lead = Ui.body(a, "النسخة المجانية فيها " + Arabic.num(Feat.count(false))
        + " ميزة تعمل بلا حدود. النسخة الذهبية تضيف " + Arabic.num(Feat.count(true)) + " ميزة:");
    c.addView(lead);
    c.addView(Ui.gap(a, 4));

    List<Feat> gold = Feat.all();
    for (Feat f : gold) {
      if (!f.gold) continue;
      LinearLayout r = Ui.row(a);
      r.setPadding(0, Theme.dp(a, 8), 0, Theme.dp(a, 8));
      r.addView(Ui.icon(a, R.drawable.ic_check, Theme.gold, 18));
      LinearLayout t = Ui.col(a);
      t.setPadding(Theme.dp(a, 10), 0, 0, 0);
      t.addView(Ui.label(a, f.name));
      t.addView(Ui.caption(a, f.desc));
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

    ScrollView sc = new ScrollView(a);
    sc.setVerticalScrollBarEnabled(false);
    sc.addView(c);
    sc.setLayoutParams(new LinearLayout.LayoutParams(-1, Theme.dp(a, 520)));
    Dialog d = Ui.sheet(a, "النسخة الذهبية", sc);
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
    TextView t = Ui.body(a, "«" + tool + "» من ميزات النسخة الذهبية من Mango PDF.");
    c.addView(t);
    c.addView(Ui.gap(a, 4));
    c.addView(Ui.caption(a, "النسخة المجانية فيها " + Arabic.num(Feat.count(false)) + " ميزة تعمل بلا حدود."));
    TextView go = Ui.button(a, "اعرف ما في النسخة الذهبية", 0, false, v -> sheet(a));
    c.addView(go, Ui.lpm(a, -1, -2, 16));
    Ui.sheet(a, tool, c).show();
  }
}
