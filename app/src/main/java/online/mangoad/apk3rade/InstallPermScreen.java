package online.mangoad.apk3rade;

import android.view.Gravity;
import android.view.View;
import android.widget.*;

final class InstallPermScreen extends Screen {
  @Override View create() {
    title = "السماح بالتثبيت";
    LinearLayout l = U.col(a); l.setGravity(Gravity.CENTER); l.setPadding(T.dp(a, T.S6), T.dp(a, T.S5), T.dp(a, T.S6), T.dp(a, T.S5));
    ImageView h = new ImageView(a); h.setImageResource(R.drawable.ic_hex); l.addView(h, U.lp(T.dp(a, 96), T.dp(a, 96)));
    TextView t = U.tv(a, "نحتاج إذنك لتثبيت التطبيقات", T.H2, T.text, true); t.setGravity(Gravity.CENTER); t.setPadding(0, T.dp(a, T.S4), 0, T.dp(a, T.S2)); l.addView(t);
    TextView b = U.tv(a, "أندرويد يطلب منك السماح لإيبك عربي بتثبيت التطبيقات التي تحملها منه. اضغط الزر، فعّل «السماح من هذا المصدر»، وارجع. سنكمل التثبيت تلقائياً.", T.BODY, T.sub, false);
    b.setGravity(Gravity.CENTER); b.setLineSpacing(0, 1.4f); l.addView(b);
    l.addView(U.space(a, T.S5));
    l.addView(U.button(a, "فتح الإعدادات", true, v -> a.startActivity(Installer.settings(a))), U.lp(-1, -2));
    return l;
  }
}
