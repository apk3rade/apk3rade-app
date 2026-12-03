package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.view.View;

abstract class Screen {
  MainActivity a; View view; String title = "";
  abstract View create();
  void onShow() { }
  void onHide() { }
  boolean onBack() { return false; }
  boolean top() { return false; }
}
