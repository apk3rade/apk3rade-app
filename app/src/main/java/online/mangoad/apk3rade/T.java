package online.mangoad.apk3rade;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

final class T {
  static boolean dark;
  static int bg, surface, text, sub, line, accent, accentText, onAccent, bar, chip;
  // type scale (sp) and spacing scale (dp): the only sizes used in the UI
  static final float H1 = 22, H2 = 18, BODY = 15, SMALL = 13, TINY = 11.5f;
  static final int S1 = 4, S2 = 8, S3 = 12, S4 = 16, S5 = 24, S6 = 32, RADIUS = 16, MAXW = 960;
  static SharedPreferences p(Context c) { return c.getSharedPreferences("ebek", Context.MODE_PRIVATE); }
  static void apply(Context c) {
    int mode = p(c).getInt("theme", 0); // 0 system 1 light 2 dark
    boolean sys = (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    dark = mode == 2 || (mode == 0 && sys);
    bar = 0xFF0B3D2E; accent = 0xFF2ECC71; onAccent = 0xFF062A1F;
    if (dark) { bg = 0xFF0E1512; surface = 0xFF17211C; text = 0xFFEAF3EE; sub = 0xFF9DB5A8; line = 0xFF26352D; accentText = 0xFF4FE08A; chip = 0xFF1F2D26; }
    else { bg = 0xFFF3F8F5; surface = 0xFFFFFFFF; text = 0xFF10231A; sub = 0xFF4F6A5C; line = 0xFFDCE8E1; accentText = 0xFF0B7A43; chip = 0xFFE4F1EA; }
  }
  static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }
}
