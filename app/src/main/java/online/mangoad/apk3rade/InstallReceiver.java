package online.mangoad.apk3rade;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;

/** The system's answer to an automatic update: show its confirmation, then say how it went. */
public class InstallReceiver extends BroadcastReceiver {
  @Override public void onReceive(Context c, Intent i) {
    if (i == null || !AutoUpdate.ACTION_INSTALL.equals(i.getAction())) return;
    String pkg = i.getStringExtra("pkg");
    String name = i.getStringExtra("name");
    if (name == null || name.isEmpty()) name = "التطبيق";
    if (pkg == null) pkg = "";
    int status = i.getIntExtra(PackageInstaller.EXTRA_STATUS, -1);
    if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
      Intent confirm = i.getParcelableExtra(Intent.EXTRA_INTENT);
      if (confirm != null) {
        confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try { c.startActivity(confirm); return; } catch (Throwable t) { }
      }
      AutoUpdate.notify(c, pkg, "تحديث " + name, "افتح المتجر واضغط تثبيت لإكمال التحديث");
      return;
    }
    if (status == PackageInstaller.STATUS_SUCCESS) {
      AutoUpdate.notify(c, pkg, "تم تحديث " + name, "التحديث اتثبت على جهازك");
      return;
    }
    String msg = i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
    if (msg == null || msg.isEmpty()) msg = "افتح المتجر واضغط تثبيت";
    AutoUpdate.notify(c, pkg, "تعذر تحديث " + name, msg.length() > 90 ? msg.substring(0, 90) : msg);
  }
}
