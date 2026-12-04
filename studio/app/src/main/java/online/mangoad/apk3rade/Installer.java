package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.widget.Toast;
import androidx.core.content.FileProvider;
import java.io.File;

/** Install flow: if "install unknown apps" is off, explain once natively, open the exact settings page, then continue by itself on return. */
final class Installer {
  static void install(MainActivity a, Dl.Rec r) {
    File f = Dl.file(a, r);
    if (!f.exists()) { Toast.makeText(a, "الملف غير موجود، أعد التحميل", Toast.LENGTH_SHORT).show(); return; }
    if (!a.getPackageManager().canRequestPackageInstalls()) {
      T.p(a).edit().putLong("pending_install", r.id).apply();
      a.push(new InstallPermScreen());
      return;
    }
    launch(a, f);
  }
  static void launch(MainActivity a, File f) {
    try {
      Uri u = FileProvider.getUriForFile(a, a.getPackageName() + ".files", f);
      a.startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(u, "application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
    } catch (Exception e) { Toast.makeText(a, "تعذر فتح المثبت", Toast.LENGTH_SHORT).show(); }
  }
  static Intent settings(MainActivity a) { return new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + a.getPackageName())); }
}
