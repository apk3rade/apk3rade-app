package online.mangoad.apk3rade.dev;

import android.content.Context;
import android.content.res.Configuration;
import online.mangoad.core.T;

/**
 * Design tokens v3 (approved direction, 2026-12-04). Green is the primary accent; gold survives only for
 * membership and premium identity. Every screen reads these names, so this file is the single switch.
 */
final class DT {
  static boolean dark;
  /** Primary accent (green). */
  static int acc, accPress, onAcc, accText, accTint;
  /** Premium identity only (membership badge, premium card). Never use for ordinary actions. */
  static int gold, goldPress, onGold, goldText, goldTint;
  static int bg, surface, elev, line, text, muted, ink;
  /** Needs-attention amber (gap markers). Not the premium gold. */
  static int warn, warnText, warnTint;
  static int heroA, heroB, heroLine, ok, okT, pend, pendT, bad, badT, bar, scrim, sk1, sk2, destructive, shadow;
  /** True when the user has turned text size up far enough that fixed rows must stack. */
  static boolean bigText(Context c) { return c.getResources().getConfiguration().fontScale >= 1.3f; }

  static void apply(Context c) {
    int mode = T.p(c).getInt("theme", 0);
    boolean sys = (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    dark = mode == 2 || (mode == 0 && sys);
    // green accent, identical hue in both themes; onAcc is the ink that sits on a filled green button
    acc = 0xFF22C55E; accPress = 0xFF1DB954; onAcc = 0xFF04170B;
    // premium gold, unchanged from v2
    gold = 0xFFF5B942; goldPress = 0xFFE0A62F; onGold = 0xFF1A1204;
    warn = 0xFFFBBF24; warnText = 0xFFFBBF24; warnTint = 0x24FBBF24;
    scrim = 0x99000000;
    if (dark) {
      bg = 0xFF071914; surface = 0xFF0C2419; elev = 0xFF122015; line = 0xFF1B4033; text = 0xFFF3F7F4; muted = 0xFF93ADA3; ink = 0xFFF8FAFC;
      accText = 0xFF4ADE80; accTint = 0x2422C55E; heroA = 0xFF0F3A22; heroB = 0xFF0C2419; heroLine = 0x4722C55E;
      goldText = 0xFFF5B942; goldTint = 0x24F5B942;
      ok = 0xFF4ADE80; okT = 0x244ADE80; pend = 0xFF7DB4FF; pendT = 0x267DB4FF; bad = 0xFFF87171; badT = 0xFF2C1210;
      bar = 0x8C22C55E; sk1 = 0xFF0C2419; sk2 = 0xFF152E24; destructive = 0xFFEF4444; shadow = 0;
    } else {
      bg = 0xFFF6FAF7; surface = 0xFFFFFFFF; elev = 0xFFEDF4EF; line = 0xFFD7E5DB; text = 0xFF0B1A12; muted = 0xFF4A5D53; ink = 0xFF06120C;
      accText = 0xFF15803D; accTint = 0x2222C55E; heroA = 0xFFDCF5E6; heroB = 0xFFFFFFFF; heroLine = 0xFFA7DDBB;
      goldText = 0xFF74490A; goldTint = 0x38F5B942;
      warn = 0xFFB45309; warnText = 0xFFB45309; warnTint = 0x24B45309;
      ok = 0xFF166534; okT = 0xFFDCEFE2; pend = 0xFF1D4ED8; pendT = 0xFFDCE8FD; bad = 0xFFB91C1C; badT = 0xFFFBDADA;
      bar = 0xFF16A34A; sk1 = 0xFFE6EFE9; sk2 = 0xFFF0F6F2; destructive = 0xFFB91C1C; shadow = 0x14103220;
    }
  }
}
