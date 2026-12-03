package online.mangoad.core;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Typeface;

/** Design tokens (spec sections 2 to 5). Shared by every screen; reusable by a second app. */
public final class T {
  public static boolean dark;
  public static int bg, surface, elevated, line, primary, pressed, onPrimary, tint, link, text, muted, success, warning, danger, gold, scrim;
  public static int rowBtnBg, rowBtnFg, badgeBg, badgeFg, goldBg, goldFg, dangerBg;
  public static final int S1 = 4, S2 = 8, S3 = 12, S4 = 16, S5 = 24, S6 = 32, MAXW = 960;
  public static Typeface f400 = Typeface.DEFAULT, f500 = Typeface.DEFAULT, f600 = Typeface.DEFAULT_BOLD, f700 = Typeface.DEFAULT_BOLD;
  public static boolean fontsLoaded;
  public static SharedPreferences p(Context c) { return c.getSharedPreferences("ebek", Context.MODE_PRIVATE); }
  public static void fonts(Context c) {
    if (fontsLoaded) return; fontsLoaded = true;
    try { f400 = c.getResources().getFont(R.font.plex_regular); f500 = c.getResources().getFont(R.font.plex_medium); f600 = c.getResources().getFont(R.font.plex_semibold); f700 = c.getResources().getFont(R.font.plex_bold); }
    catch (Throwable t) { android.util.Log.w("EBEK", "fonts", t); }
  }
  public static Typeface face(int w) { return w >= 700 ? f700 : w >= 600 ? f600 : w >= 500 ? f500 : f400; }
  public static void apply(Context c) {
    fonts(c);
    int mode = p(c).getInt("theme", 0); // 0 system 1 light 2 dark
    boolean sys = (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    dark = mode == 2 || (mode == 0 && sys);
    danger = dark ? 0xFFF87171 : 0xFFB91C1C;
    if (dark) {
      bg = 0xFF07130E; surface = 0xFF0F2419; elevated = 0xFF133022; line = 0xFF1F3A2C; primary = 0xFF22C55E; pressed = 0xFF16A34A; onPrimary = 0xFF04210F;
      tint = 0x2422C55E; link = 0xFF6EE79A; text = 0xFFEEF6F1; muted = 0xFF8FA89A; success = 0xFF4ADE80; warning = 0xFFFBBF24; gold = 0xFFF5B942; scrim = 0x8C000000;
      rowBtnBg = tint; rowBtnFg = link; badgeBg = tint; badgeFg = link; goldBg = 0x24F5B942; goldFg = gold; dangerBg = 0x24F87171;
    } else {
      bg = 0xFFF4F8F5; surface = 0xFFFFFFFF; elevated = 0xFFE8F1EA; line = 0xFFD3E2D8; primary = 0xFF15803D; pressed = 0xFF166534; onPrimary = 0xFFFFFFFF;
      tint = 0x1A15803D; link = 0xFF15803D; text = 0xFF0B1F14; muted = 0xFF52695A; success = 0xFF15803D; warning = 0xFFB45309; gold = 0xFFB45309; scrim = 0x73000000;
      rowBtnBg = 0xFF15803D; rowBtnFg = 0xFFFFFFFF; badgeBg = 0xFFDCEFE2; badgeFg = 0xFF14532D; goldBg = 0xFFFDEBC8; goldFg = 0xFF7A3E06; dangerBg = 0x1AB91C1C;
    }
  }
  public static android.content.Context app;
  public static int dpx(float v) { return Math.round(v * android.content.res.Resources.getSystem().getDisplayMetrics().density); }
  public static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }
}
