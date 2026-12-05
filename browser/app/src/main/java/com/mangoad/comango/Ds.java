package com.mangoad.comango;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.TextView;

/** Design tokens: Comango brand (mango orange, paper, ink) and small view helpers. */
final class Ds {
    private Ds() {}
    static boolean dark;
    static Typeface reg, bold;

    static void init(Context c) {
        if (reg != null) return; setFont(c, false); if (true) return;
        try {
            reg = Typeface.createFromAsset(c.getAssets(), "fonts/plex-regular.ttf");
            bold = Typeface.createFromAsset(c.getAssets(), "fonts/plex-bold.ttf");
        } catch (Throwable e) { reg = Typeface.DEFAULT; bold = Typeface.DEFAULT_BOLD; }
    }

    /** variant 1 = plum glass, variant 2 = noir (AMOLED black + gradient hero card). Both have a light twin. */
    static int variant = 2;
    /** 0 = current Noir home; 1/2/3 = alternative dark home directions (A flat, B dashboard, C editorial). */
    static int homeStyle = 0;
    /** Brand palette: calm blue. Slots 1-3 all carry it; slot 0 keeps the legacy layout paths compiling. */
    static int pal = 3;
    static final int[] P_BG_D = {0, 0xFF0B1017, 0xFF0B1017, 0xFF0B1017}, P_SF_D = {0, 0xFF141B25, 0xFF141B25, 0xFF141B25},
        P_AC_D = {0, 0xFF8AA6C8, 0xFF8AA6C8, 0xFF8AA6C8}, P_TX_D = {0, 0xFFE6ECF4, 0xFFE6ECF4, 0xFFE6ECF4}, P_MU_D = {0, 0xFF8A96A6, 0xFF8A96A6, 0xFF8A96A6},
        P_BG_L = {0, 0xFFF1F4F8, 0xFFF1F4F8, 0xFFF1F4F8}, P_AC_L = {0, 0xFF34597F, 0xFF34597F, 0xFF34597F}, P_TX_L = {0, 0xFF111A24, 0xFF111A24, 0xFF111A24}, P_MU_L = {0, 0xFF5A6878, 0xFF5A6878, 0xFF5A6878};
    static final int[] LOGO = {R.drawable.ic_wolf, R.drawable.ic_wolf, R.drawable.ic_wolf, R.drawable.ic_wolf},
        LOGO_MONO = {R.drawable.ic_wolf, R.drawable.ic_wolf, R.drawable.ic_wolf, R.drawable.ic_wolf};
    /** Logo mark: 4 = wolf (the brand mark, the only mark). Flat single-colour, tinted with the accent. */
    static int mark = 4;
    static final int[] MARKS = {0, R.drawable.ic_wolf, R.drawable.ic_wolf, R.drawable.ic_wolf, R.drawable.ic_wolf};
    static int logo() { return mark > 0 ? MARKS[mark] : LOGO[pal]; }
    static void setLogo(android.widget.ImageView v) {
        v.setImageResource(logo());
        if (mark > 0) v.setColorFilter(primary(), android.graphics.PorterDuff.Mode.SRC_IN); else v.clearColorFilter();
    }
    static int accent = 0;
    static boolean heroCard = true, menuGrid = true, tileCircle = true;
    static final int[][] ACC = {{0xFF8AA6C8, 0xFF8AA6C8, 0xFF5C7C9E}, {0xFF8AA6C8, 0xFF8AA6C8, 0xFF5C7C9E}, {0xFF8AA6C8, 0xFF8AA6C8, 0xFF5C7C9E}, {0xFF8AA6C8, 0xFF8AA6C8, 0xFF5C7C9E}};
    static final int[] ACC_DARK = {0xFF8AA6C8, 0xFF8AA6C8, 0xFF8AA6C8, 0xFF8AA6C8}, ACC_LIGHT = {0xFF34597F, 0xFF34597F, 0xFF34597F, 0xFF34597F};
    static void setFont(Context c, boolean sys) {
        if (sys) { reg = Typeface.DEFAULT; bold = Typeface.DEFAULT_BOLD; return; }
        try { reg = Typeface.createFromAsset(c.getAssets(), "fonts/plex-regular.ttf"); bold = Typeface.createFromAsset(c.getAssets(), "fonts/plex-bold.ttf"); } catch (Throwable e) { reg = Typeface.DEFAULT; bold = Typeface.DEFAULT_BOLD; }
    }
    static boolean noAnim = false;
    static boolean night() { return dark; }
    static int bg() { if (pal > 0) return dark ? P_BG_D[pal] : P_BG_L[pal]; return dark ? (variant == 2 ? 0xFF050507 : 0xFF150B16) : 0xFFFFF4E6; }
    static int surface() { if (pal > 0) return dark ? P_SF_D[pal] : 0xFFFFFFFF; return dark ? (variant == 2 ? 0xFF1B1623 : 0xFF2A1830) : 0xFFFFFFFF; }
    static int field() { if (pal > 0) return dark ? 0x14FFFFFF : 0xFFFFFFFF; return dark ? 0x30FFFFFF : 0xFFFFFFFF; }
    /** Palette slot 0 has no colours of its own; it used to call itself here and overflow the stack. */
    static int text() { if (pal > 0) return dark ? P_TX_D[pal] : P_TX_L[pal]; return dark ? 0xFFE6ECF4 : 0xFF111A24; }
    static int muted() { if (pal > 0) return dark ? P_MU_D[pal] : P_MU_L[pal]; return dark ? 0xFFCDB5C2 : 0xFF6A4B3C; }
    static int primary() { if (pal > 0) return dark ? P_AC_D[pal] : P_AC_L[pal]; return dark ? ACC_DARK[accent] : ACC_LIGHT[accent]; }
    static final int PRESSED = 0xFF2A4A6B, GOLD = 0xFF8AA6C8, DANGER = 0xFFD64535;
    static int divider() { if (pal > 0) return dark ? 0x1FFFFFFF : 0x1F000000; return dark ? 0x22FFFFFF : 0xFFEBD3BA; }
    static int incognito() { return 0xFF101620; }
    /** top bar: light theme uses the mango gradient with white content */
    static boolean heroBar() { return pal == 0 && !dark && variant != 2; }
    static int barFg() { return heroBar() ? 0xFFFFFFFF : text(); }

    static GradientDrawable grad(int[] cols, GradientDrawable.Orientation o, float radiusPx) {
        GradientDrawable g = new GradientDrawable(o, cols); g.setCornerRadius(radiusPx); return g;
    }
    static Drawable rootBg() {
        if (pal > 0) return new android.graphics.drawable.ColorDrawable(bg());
        if (!dark) return grad(new int[]{0xFFF1F4F8, 0xFFE7EDF5}, GradientDrawable.Orientation.TOP_BOTTOM, 0);
        if (variant == 2) return grad(new int[]{0xFF140A12, 0xFF050507, 0xFF050507}, GradientDrawable.Orientation.TOP_BOTTOM, 0);
        return grad(new int[]{0xFF2B0E26, 0xFF150B16, 0xFF0F0A12}, GradientDrawable.Orientation.TOP_BOTTOM, 0);
    }
    static Drawable barBg(Context c) {
        if (heroBar()) return grad(new int[]{ACC[accent][0], ACC[accent][1]}, GradientDrawable.Orientation.LEFT_RIGHT, 0);
        return null;
    }
    /** glass card: translucent fill with a light hairline */
    static GradientDrawable glass(Context c, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        if (pal > 0) { g.setColor(dark ? surface() : 0xFFFFFFFF); g.setStroke(dp(c, 1), dark ? 0x1FFFFFFF : 0x1F000000); }
        else if (dark) { if (variant == 2) { g.setOrientation(GradientDrawable.Orientation.TOP_BOTTOM); g.setColors(new int[]{0x2CFFFFFF, 0x10FFFFFF}); g.setStroke(dp(c, 1), 0x44FFFFFF); } else { g.setColor(0x22FFFFFF); g.setStroke(dp(c, 1), 0x33FFFFFF); } }
        else { g.setColor(0xFFFFFFFF); g.setStroke(dp(c, variant == 2 ? 1 : 1), variant == 2 ? 0xFFDDE4EE : 0xFFDDE4EE); }
        g.setCornerRadius(dp(c, radiusDp)); return g;
    }
    static int dp(Context c, int v) { return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics())); }

    static Drawable icon(Context c, int res, int color) {
        Drawable d = c.getDrawable(res).mutate();
        d.setTint(color);
        return d;
    }

    static GradientDrawable round(int color, int radiusDp, Context c) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color); g.setCornerRadius(dp(c, radiusDp));
        return g;
    }

    /** sp to px, but the user's font scale is capped at 1.3 so chrome never breaks at 200%. */
    static float px(Context c, float sp) {
        android.util.DisplayMetrics m = c.getResources().getDisplayMetrics();
        float fs = c.getResources().getConfiguration().fontScale;
        return sp * m.density * Math.min(fs, 1.3f);
    }

    static TextView text(Context c, String s, int sp, int color, boolean isBold) {
        TextView v = new TextView(c);
        v.setText(s); v.setTextSize(TypedValue.COMPLEX_UNIT_PX, px(c, sp)); v.setTextColor(color);
        v.setTypeface(isBold ? bold : reg);
        // Arabic descenders (jeem, yeh, noon) sit lower than Latin ones: wrapped text needs the font
        // padding back and looser lines, single-line labels are fine with the padding off.
        boolean multi = s != null && s.indexOf('\n') >= 0;
        v.setIncludeFontPadding(multi);
        v.setLineSpacing(0, multi ? 1.3f : 1.18f);
        return v;
    }

    /** Put the app face and palette on a platform dialog, so no dialog falls back to Roboto or stock colours. */
    static void styleDialog(android.app.AlertDialog d) {
        if (d == null) return;
        android.view.Window w = d.getWindow();
        if (w == null) return;
        try { w.setBackgroundDrawable(round(surface(), 26, d.getContext())); } catch (Throwable e) {}
        styleTree(w.getDecorView());
    }

    static void styleTree(View v) {
        if (v == null) return;
        if (v instanceof TextView) {
            TextView t = (TextView) v;
            Typeface cur = t.getTypeface();
            t.setTypeface(cur != null && cur.isBold() ? bold : reg);
            int id = v.getId();
            if (id == android.R.id.button1 || id == android.R.id.button2 || id == android.R.id.button3) {
                t.setTextColor(primary()); t.setAllCaps(false);
            } else {
                t.setTextColor(text());
            }
            CharSequence cs = t.getText();
            if (cs != null && cs.toString().indexOf('\n') >= 0) { t.setIncludeFontPadding(true); t.setLineSpacing(0, 1.3f); }
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) styleTree(g.getChildAt(i));
        }
    }

    static void center(TextView v) { v.setGravity(Gravity.CENTER); }
}
