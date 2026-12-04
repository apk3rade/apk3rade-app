package online.mangoad.core;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;

/** UI building blocks following the spec: type scale, buttons, chips, badges, states. */
public final class U {
  /** size in sp, weight 400/500/600/700, line height in dp (0 = font default). */
  public static String ld(String s) { if (s == null) return s; StringBuilder b = null; for (int i = 0; i < s.length(); i++) { char ch = s.charAt(i); if (ch >= '\u0660' && ch <= '\u0669' || ch >= '\u06F0' && ch <= '\u06F9') { if (b == null) b = new StringBuilder(s); b.setCharAt(i, (char) ('0' + (ch >= '\u06F0' ? ch - '\u06F0' : ch - '\u0660'))); } } return b == null ? s : b.toString(); }
  public static TextView tv(Context c, String s, float sp, int color, int weight, float lhDp) {
    TextView t = new TextView(c);
    t.setText(ld(s)); t.setTextSize(sp); t.setTextColor(color); t.setTypeface(T.face(weight));
    t.setTextDirection(View.TEXT_DIRECTION_ANY_RTL); t.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
    t.setIncludeFontPadding(false);
    // line height is declared in dp at the design scale, so it must grow with the user's font scale or tall glyphs get clipped
    if (lhDp > 0) {
      float fs = c.getResources().getConfiguration().fontScale;
      t.setLineHeight(Math.round(T.dp(c, lhDp) * Math.max(1f, Math.min(fs, 2.0f))));
    }
    return t;
  }
  public static TextView tv(Context c, String s, float sp, int color, int weight) { return tv(c, s, sp, color, weight, 0); }
  /** Same, but the font scale is capped at 1.15 (nav, chips, badges). */
  public static TextView tvc(Context c, String s, float sp, int color, int weight) {
    TextView t = tv(c, s, sp, color, weight);
    float fs = Math.min(c.getResources().getConfiguration().fontScale, 1.15f);
    t.setTextSize(TypedValue.COMPLEX_UNIT_PX, sp * c.getResources().getDisplayMetrics().density * fs);
    return t;
  }
  public static TextView title(Context c, String s) { return tv(c, s, 20, T.text, 700, 28); }
  public static TextView headline(Context c, String s) { return tv(c, s, 17, T.text, 700, 24); }
  public static TextView body(Context c, String s) { return tv(c, s, 15, T.muted, 400, 24); }
  public static TextView caption(Context c, String s) { return tv(c, s, 13, T.muted, 400, 18); }

  public static GradientDrawable bg(Context c, int fill, float radiusDp, int stroke) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(fill); g.setCornerRadius(T.dp(c, radiusDp));
    if (stroke != 0) g.setStroke(T.dp(c, 1), stroke);
    return g;
  }
  /** Reduced motion: system animation scale 0. */
  public static boolean calm(Context c) { try { return android.provider.Settings.Global.getFloat(c.getContentResolver(), android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f; } catch (Throwable t) { return false; } }
  /** Press feedback: 96% scale in 80 ms. Does not consume the touch. */
  public static <V extends View> V press(V v) {
    v.setOnTouchListener((x, e) -> {
      try {
        if (!calm(x.getContext())) {
          int a = e.getActionMasked();
          if (a == MotionEvent.ACTION_DOWN) x.animate().scaleX(0.96f).scaleY(0.96f).setDuration(80).start();
          else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) x.animate().scaleX(1f).scaleY(1f).setDuration(80).start();
        }
      } catch (Throwable t) { }
      return false;
    });
    return v;
  }
  public static void min48(View v, Context c) { v.setMinimumHeight(T.dp(c, 48)); }

  /** kind: 0 primary, 1 ghost (tint), 2 outline. small = 36 high pill, else 48 high radius 14. */
  public static TextView button(Context c, String s, int kind, boolean small, View.OnClickListener l) {
    int fg = kind == 0 ? T.onPrimary : kind == 1 ? T.link : T.text;
    int fill = kind == 0 ? T.primary : kind == 1 ? T.tint : 0;
    if (small && kind == 1) { fg = T.rowBtnFg; fill = T.rowBtnBg; }
    TextView t = tv(c, s, small ? 14 : 16, fg, 700);
    t.setGravity(Gravity.CENTER); t.setTextAlignment(View.TEXT_ALIGNMENT_CENTER); t.setSingleLine(true);
    t.setPadding(T.dp(c, small ? 16 : 24), 0, T.dp(c, small ? 16 : 24), 0);
    t.setMinHeight(T.dp(c, small ? 36 : 48));
    GradientDrawable g = bg(c, fill, small ? 999 : 14, kind == 2 ? T.line : 0);
    t.setBackground(g); t.setOnClickListener(l); press(t);
    return t;
  }
  public static TextView smallBtn(Context c, String s, View.OnClickListener l) { return button(c, s, 1, true, l); }
  /** Wraps a view so the touch area is at least 48x48 around it. */
  public static FrameLayout hit(Context c, View v, int wDp, int hDp) {
    FrameLayout f = new FrameLayout(c); f.setMinimumHeight(T.dp(c, 48)); f.setMinimumWidth(T.dp(c, 48));
    f.addView(v, new FrameLayout.LayoutParams(wDp > 0 ? T.dp(c, wDp) : -2, hDp > 0 ? T.dp(c, hDp) : -2, Gravity.CENTER));
    return f;
  }
  public static ImageView icon(Context c, int res, int color, int sizeDp) {
    ImageView i = new ImageView(c);
    i.setImageResource(res); i.setColorFilter(color);
    i.setLayoutParams(new ViewGroup.LayoutParams(T.dp(c, sizeDp), T.dp(c, sizeDp)));
    return i;
  }
  /** 48x48 hit area icon button. */
  public static FrameLayout iconBtn(Context c, int res, int color, int sizeDp, View.OnClickListener l) {
    ImageView i = icon(c, res, color, sizeDp);
    FrameLayout f = new FrameLayout(c); f.addView(i, new FrameLayout.LayoutParams(T.dp(c, sizeDp), T.dp(c, sizeDp), Gravity.CENTER));
    f.setLayoutParams(new ViewGroup.LayoutParams(T.dp(c, 48), T.dp(c, 48))); f.setOnClickListener(l); press(f);
    return f;
  }
  public static TextView badge(Context c, String s, int kind) { // 0 normal, 1 gold, 2 danger
    TextView t = tvc(c, s, 11, kind == 1 ? T.goldFg : kind == 2 ? T.danger : T.badgeFg, 600);
    t.setGravity(Gravity.CENTER); t.setTextAlignment(View.TEXT_ALIGNMENT_CENTER); t.setPadding(T.dp(c, 8), 0, T.dp(c, 8), 0); t.setMinHeight(T.dp(c, 20)); t.setHeight(T.dp(c, 20));
    t.setBackground(bg(c, kind == 1 ? T.goldBg : kind == 2 ? T.dangerBg : T.badgeBg, 999, 0));
    return t;
  }
  public static TextView chip(Context c, String s, boolean on, View.OnClickListener l) {
    TextView t = tvc(c, s, 14, on ? T.onPrimary : T.text, on ? 600 : 500);
    t.setGravity(Gravity.CENTER); t.setTextAlignment(View.TEXT_ALIGNMENT_CENTER); t.setHeight(T.dp(c, 36)); t.setPadding(T.dp(c, 14), 0, T.dp(c, 14), 0); t.setSingleLine(true);
    t.setBackground(bg(c, on ? T.primary : T.surface, 999, on ? 0 : T.line)); t.setOnClickListener(l); press(t);
    return t;
  }
  public static View divider(Context c, int insetDp) {
    View v = new View(c); v.setBackgroundColor(T.line);
    LinearLayout.LayoutParams p = lp(-1, 1); p.setMarginStart(T.dp(c, insetDp)); p.setMarginEnd(T.dp(c, insetDp)); v.setLayoutParams(p); return v;
  }
  /** Section header, 40 high: title at the start, optional link at the end. */
  public static LinearLayout section(Context c, String title, String linkText, int linkIcon, View.OnClickListener l) {
    LinearLayout r = row(c); r.setMinimumHeight(T.dp(c, 40));
    r.addView(headline(c, title), new LinearLayout.LayoutParams(0, -2, 1));
    if (linkText != null) {
      LinearLayout k = row(c); k.setMinimumHeight(T.dp(c, 40));
      if (linkIcon != 0) { k.addView(icon(c, linkIcon, T.link, 16)); View sp = new View(c); k.addView(sp, new LinearLayout.LayoutParams(T.dp(c, 4), 1)); }
      k.addView(tv(c, linkText, 14, T.link, 600)); k.setOnClickListener(l); r.addView(k);
    }
    return r;
  }
  public static LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w, h); }
  public static LinearLayout.LayoutParams lpm(int w, int h, int topDp) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h); p.topMargin = T.dpx(topDp); return p; }
  public static LinearLayout col(Context c) { LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); return l; }
  public static LinearLayout row(Context c) { LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
  public static View space(Context c, int hDp) { View v = new View(c); v.setLayoutParams(lp(1, T.dp(c, hDp))); return v; }
  public static View hspace(Context c, int wDp) { View v = new View(c); v.setLayoutParams(lp(T.dp(c, wDp), 1)); return v; }

  /** App bar, 56 high: back chevron at the start (right in RTL), optional action at the end. */
  public static LinearLayout appBar(Context c, String title, Runnable back, int actionIcon, View.OnClickListener action) {
    LinearLayout b = row(c); b.setMinimumHeight(T.dp(c, 56)); b.setPadding(T.dp(c, 4), 0, T.dp(c, 4), 0);
    if (back != null) b.addView(iconBtn(c, R.drawable.ic_chev_right, T.text, 24, v -> back.run()));
    TextView t = title(c, title == null ? "" : title); t.setSingleLine(true); t.setEllipsize(android.text.TextUtils.TruncateAt.END); t.setPadding(T.dp(c, back == null ? 12 : 4), 0, T.dp(c, 12), 0);
    b.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    if (actionIcon != 0) b.addView(iconBtn(c, actionIcon, T.text, 24, action));
    return b;
  }

  /** Empty / error state: centred 112 tile, title 20, text 15, primary button 48. */
  public static View state(Context c, int icon, boolean error, String title, String text, String btn, Runnable act, String link, Runnable linkAct) {
    LinearLayout l = col(c); l.setGravity(Gravity.CENTER); l.setPadding(T.dp(c, 32), T.dp(c, 48), T.dp(c, 32), T.dp(c, 48));
    FrameLayout tile = new FrameLayout(c); tile.setBackground(bg(c, error ? T.dangerBg : T.tint, 32, 0));
    ImageView i = icon(c, icon, error ? T.danger : T.link, 52); tile.addView(i, new FrameLayout.LayoutParams(T.dp(c, 52), T.dp(c, 52), Gravity.CENTER));
    l.addView(tile, new LinearLayout.LayoutParams(T.dp(c, 112), T.dp(c, 112)));
    TextView a = title(c, title); a.setGravity(Gravity.CENTER); a.setTextAlignment(View.TEXT_ALIGNMENT_CENTER); l.addView(a, lpm(-2, -2, 24));
    if (text != null) { TextView b = body(c, text); b.setGravity(Gravity.CENTER); b.setTextAlignment(View.TEXT_ALIGNMENT_CENTER); b.setMaxLines(2); l.addView(b, lpm(-2, -2, 8)); }
    if (btn != null) l.addView(button(c, btn, 0, false, v -> { try { act.run(); } catch (Throwable t) { } }), lpm(-2, -2, 24));
    if (link != null) { TextView k = tv(c, link, 14, T.link, 600); k.setPadding(0, T.dp(c, 14), 0, T.dp(c, 14)); k.setOnClickListener(v -> linkAct.run()); l.addView(k, lpm(-2, -2, 8)); }
    return l;
  }
  public static View errorView(Context c, String msg, Runnable retry) {
    return state(c, R.drawable.ic_wifi_off, true, msg, "تحقق من الشبكة وحاول مرة أخرى.", "إعادة المحاولة", retry, null, null);
  }
  public static int tryColor(String s, int d) { try { return Color.parseColor(s); } catch (Exception e) { return d; } }

  /** Linear progress bar that fills from the start edge (right in RTL). */
  public static final class Bar extends View {
    float f; int track, fill; float radius;
    final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    public Bar(Context c, int track, int fill, float radiusPx) { super(c); this.track = track; this.fill = fill; radius = radiusPx; }
    public void set(float v) { f = Math.max(0, Math.min(1, v)); invalidate(); }
    @Override protected void onDraw(android.graphics.Canvas cv) {
      int w = getWidth(), h = getHeight(); p.setColor(track); cv.drawRoundRect(0, 0, w, h, radius, radius, p);
      if (f <= 0) return; p.setColor(fill); float fw = Math.max(h, w * f); boolean rtl = getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
      if (rtl) cv.drawRoundRect(w - fw, 0, w, h, radius, radius, p); else cv.drawRoundRect(0, 0, fw, h, radius, radius, p);
    }
  }
}
