package online.mangoad.apk3rade;

import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.*;

final class MoreScreen extends Screen {
  @Override boolean top() { return true; }
  @Override View create() {
    Context c = a; ScrollView sv = new ScrollView(c);
    LinearLayout col = U.col(c); col.setPadding(T.dp(c, T.S4), T.dp(c, T.S2), T.dp(c, T.S4), T.dp(c, T.S6));
    section(col, "المظهر");
    LinearLayout seg = U.row(c); seg.setBackground(U.bg(c, T.chip, 14, 0)); seg.setPadding(T.dp(c, 4), T.dp(c, 4), T.dp(c, 4), T.dp(c, 4));
    String[] names = {"تلقائي", "فاتح", "داكن"}; int cur = T.p(c).getInt("theme", 0);
    for (int i = 0; i < 3; i++) {
      final int m = i; TextView t = U.tv(c, names[i], T.BODY, i == cur ? T.onAccent : T.accentText, true); t.setGravity(android.view.Gravity.CENTER);
      t.setPadding(0, T.dp(c, T.S3), 0, T.dp(c, T.S3)); if (i == cur) t.setBackground(U.bg(c, T.accent, 11, 0));
      t.setOnClickListener(v -> { T.p(c).edit().putInt("theme", m).apply(); a.recreate(); });
      seg.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    }
    col.addView(seg, Cards.gapLp(c));
    section(col, "حسابك");
    link(col, "تسجيل الدخول / حساب جديد", Net.HOME + "auth.php"); link(col, "حسابي", Net.HOME + "account.php"); link(col, "لوحة المطور", Net.HOME + "developer.php");
    section(col, "المحتوى");
    link(col, "المدونة", Net.HOME + "blog"); link(col, "المجتمع", Net.HOME + "community.php");
    section(col, "عن إيبك عربي");
    link(col, "عن المتجر", Net.HOME + "about"); link(col, "الأسئلة الشائعة", Net.HOME + "faq"); link(col, "تواصل معنا", Net.HOME + "contact"); link(col, "الخصوصية", Net.HOME + "privacy");
    section(col, "التطبيق");
    TextView sh = row("مشاركة إيبك عربي"); sh.setOnClickListener(v -> { Intent i = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "حمّل إيبك عربي، متجر التطبيقات العربي\n" + Net.HOME); a.startActivity(Intent.createChooser(i, "مشاركة")); });
    col.addView(sh, Cards.gapLp(c));
    boolean nOn = T.p(c).getBoolean("notif", true);
    TextView nt = row(nOn ? "إشعارات التحديثات والتطبيقات الجديدة: مفعلة" : "إشعارات التحديثات والتطبيقات الجديدة: متوقفة");
    nt.setOnClickListener(v -> { boolean n = !T.p(c).getBoolean("notif", true); T.p(c).edit().putBoolean("notif", n).apply(); nt.setText(n ? "إشعارات التحديثات والتطبيقات الجديدة: مفعلة" : "إشعارات التحديثات والتطبيقات الجديدة: متوقفة"); });
    col.addView(nt, Cards.gapLp(c));
    TextView cc = row("مسح الذاكرة المؤقتة والصور"); cc.setOnClickListener(v -> { Net.clearCache(); Toast.makeText(c, "تم المسح", Toast.LENGTH_SHORT).show(); }); col.addView(cc, Cards.gapLp(c));
    TextView sh2 = row("مسح سجل البحث"); sh2.setOnClickListener(v -> { Fav.clearHistory(c); Toast.makeText(c, "تم المسح", Toast.LENGTH_SHORT).show(); }); col.addView(sh2, Cards.gapLp(c));
    TextView ver = U.tv(c, "الإصدار " + BuildConfigInfo.version(c), T.SMALL, T.sub, false); ver.setPadding(0, T.dp(c, T.S2), 0, 0); col.addView(ver);
    sv.addView(col); return sv;
  }
  void section(LinearLayout col, String s) { TextView t = U.tv(a, s, T.H2, T.text, true); t.setPadding(0, T.dp(a, T.S3), 0, T.dp(a, T.S3)); col.addView(t); }
  TextView row(String s) { TextView t = U.tv(a, s, T.BODY, T.text, false); t.setPadding(T.dp(a, T.S4), T.dp(a, 15), T.dp(a, T.S4), T.dp(a, 15)); t.setBackground(U.bg(a, T.surface, 14, T.line)); return t; }
  void link(LinearLayout col, String name, String url) { TextView t = row(name); t.setOnClickListener(v -> a.push(new WebScreen(name, url))); col.addView(t, Cards.gapLp(a)); }
}
