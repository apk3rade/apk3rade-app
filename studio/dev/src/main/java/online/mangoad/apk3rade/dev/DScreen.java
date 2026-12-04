package online.mangoad.apk3rade.dev;

import android.net.Uri;
import android.view.View;

abstract class DScreen {
  DevActivity a; View view;
  abstract View create();
  void onShow() { }
  void onPicked(Uri u, String name, long size) { }
  /** Multi-select result from the gallery; the default hands each file to onPicked. */
  void onPickedMany(java.util.List<Uri> uris) { for (Uri u : uris) onPicked(u, null, 0); }
  boolean embedded() { return false; }
}
