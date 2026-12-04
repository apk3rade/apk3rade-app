package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.view.View;
import android.widget.*;

final class InstallPermScreen extends Screen {
  @Override View create() {
    LinearLayout page = U.col(a); page.addView(U.appBar(a, "", () -> a.pop(), 0, null));
    page.addView(U.state(a, R.drawable.ic_download, false, "نحتاج إذنك لتثبيت التطبيقات", "فعّل «السماح من هذا المصدر» ثم ارجع، وسنكمل التثبيت تلقائياً.", "فتح الإعدادات", () -> a.startActivity(Installer.settings(a)), null, null), new LinearLayout.LayoutParams(-1, 0, 1));
    return page;
  }
}
