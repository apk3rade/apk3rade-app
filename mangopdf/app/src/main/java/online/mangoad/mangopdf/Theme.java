package online.mangoad.mangopdf;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.view.View;

/** Design tokens for Mango PDF: warm paper in light, deep charcoal in dark, mango as the accent. */
public final class Theme {
  public static boolean dark;
  public static int bg, surface, surface2, line, primary, primaryPressed, onPrimary, tint, text, muted, faint,
      gold, goldBg, danger, dangerBg, success, scrim, pagePaper, readerBg;

  public static final int S1 = 4, S2 = 8, S3 = 12, S4 = 16, S5 = 20, S6 = 28, S7 = 40;

  public static Typeface f400 = Typeface.DEFAULT, f500 = Typeface.DEFAULT, f600 = Typeface.DEFAULT_BOLD, f700 = Typeface.DEFAULT_BOLD;
  static boolean loaded;

  public static SharedPreferences p(Context c) { return c.getSharedPreferences("mangopdf", Context.MODE_PRIVATE); }

  public static void fonts(Context c) {
    if (loaded) return;
    loaded = true;
    try {
      f400 = c.getResources().getFont(R.font.plex_regular);
      f500 = c.getResources().getFont(R.font.plex_medium);
      f600 = c.getResources().getFont(R.font.plex_semibold);
      f700 = c.getResources().getFont(R.font.plex_bold);
    } catch (Throwable t) { android.util.Log.w("MangoPDF", "fonts", t); }
  }

  public static Typeface face(int w) { return w >= 700 ? f700 : w >= 600 ? f600 : w >= 500 ? f500 : f400; }

  public static int mode(Context c) { return p(c).getInt("theme", 0); } // 0 system, 1 light, 2 dark

  public static void setMode(Context c, int m) { p(c).edit().putInt("theme", m).apply(); apply(c); }

  public static void apply(Context c) {
    fonts(c);
    int m = mode(c);
    boolean sysDark = (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    dark = m == 2 || (m == 0 && sysDark);
    if (dark) {
      bg = 0xFF12100E; surface = 0xFF1C1815; surface2 = 0xFF26211C; line = 0xFF352D26;
      primary = 0xFFF98A4B; primaryPressed = 0xFFE0763A; onPrimary = 0xFF2A1206;
      tint = 0x2EF98A4B; text = 0xFFF6F0E9; muted = 0xFFA99B8D; faint = 0xFF6E635A;
      gold = 0xFFF2C265; goldBg = 0x2EF2C265; danger = 0xFFF87171; dangerBg = 0x2EF87171; success = 0xFF4ADE80;
      scrim = 0xB3000000; pagePaper = 0xFF1A1A1A; readerBg = 0xFF0B0A09;
    } else {
      bg = 0xFFFAF7F2; surface = 0xFFFFFFFF; surface2 = 0xFFF1EBE2; line = 0xFFE6DDD1;
      primary = 0xFFE1622B; primaryPressed = 0xFFC4501F; onPrimary = 0xFFFFFFFF;
      tint = 0x1FE1622B; text = 0xFF1A1512; muted = 0xFF6C6157; faint = 0xFF9A8E82;
      gold = 0xFFA9701A; goldBg = 0xFFFBEDD2; danger = 0xFFC0392B; dangerBg = 0x1AC0392B; success = 0xFF2F855A;
      scrim = 0x99000000; pagePaper = 0xFFFFFFFF; readerBg = 0xFFEDE7DE;
    }
  }

  /** Arabic-first app: every screen lays out right to left regardless of the device locale. */
  public static void rtl(Activity a) {
    a.getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    a.getWindow().setStatusBarColor(0);
    a.getWindow().setNavigationBarColor(0);
    boolean light = !dark;
    View d = a.getWindow().getDecorView();
    d.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        | (light ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR : 0));
  }

  public static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }
}
