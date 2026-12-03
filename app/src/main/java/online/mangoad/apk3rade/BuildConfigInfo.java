package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.content.Context;

final class BuildConfigInfo {
  static String version(Context c) { try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; } catch (Exception e) { return ""; } }
}
