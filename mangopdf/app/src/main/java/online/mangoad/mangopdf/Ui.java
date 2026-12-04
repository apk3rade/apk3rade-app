package online.mangoad.mangopdf;

import android.app.Activity;
import android.app.Dialog;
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

/** Small view toolkit: type scale, buttons, cards, bars, sheets, states. Programmatic UI, no layout XML. */
public final class Ui {

  public static TextView tv(Context c, String s, float sp, int color, int weight, float lhDp) {
    TextView t = new TextView(c);
    t.setText(s); t.setTextSize(sp); t.setTextColor(color); t.setTypeface(Theme.face(weight));
    t.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG_RTL);
    t.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
    t.setIncludeFontPadding(false);
    if (lhDp > 0) t.setLineHeight(Theme.dp(c, lhDp));
    return t;
  }
  public static TextView tv(Context c, String s, float sp, int color, int weight) { return tv(c, s, sp, color, weight, 0); }
  public static TextView title(Context c, String s) { return tv(c, s, 21, Theme.text, 700, 30); }
  public static TextView headline(Context c, String s) { return tv(c, s, 17, Theme.text, 700, 24); }
  public static TextView body(Context c, String s) { return tv(c, s, 15, Theme.muted, 400, 23); }
  public static TextView caption(Context c, String s) { return tv(c, s, 12.5f, Theme.muted, 400, 18); }
  public static TextView label(Context c, String s) { return tv(c, s, 13, Theme.text, 600); }

  public static GradientDrawable bg(int fill, float radiusPx, int stroke, int strokePx) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(fill); g.setCornerRadius(radiusPx);
    if (strokePx > 0) g.setStroke(strokePx, stroke);
    return g;
  }
  public static GradientDrawable bg(Context c, int fill, float radiusDp, int stroke) {
    return bg(fill, Theme.dp(c, radiusDp), stroke, stroke == 0 ? 0 : Theme.dp(c, 1));
  }
  public static void ripple(View v, int color) {
    v.setBackground(new RippleDrawable(ColorStateList.valueOf(color), v.getBackground(), null));
  }
  private static int lowRam = -1;
  /** True on Android Go-class and other memory-tight devices: fewer animations, smaller caches. */
  public static boolean lowRam(Context c) {
    if (lowRam >= 0) return lowRam == 1;
    try {
      android.app.ActivityManager am = (android.app.ActivityManager) c.getApplicationContext().getSystemService(Context.ACTIVITY_SERVICE);
      lowRam = am != null && am.isLowRamDevice() ? 1 : 0;
    } catch (Throwable t) { lowRam = 0; }
    return lowRam == 1;
  }
  public static boolean calm(Context c) {
    try { if (android.provider.Settings.Global.getFloat(c.getContentResolver(), android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f) return true; } catch (Throwable t) { }
    return lowRam(c);
  }
  /** Cheap entrance motion: a short rise-and-fade. Skipped where the user or the device wants calm. */
  public static void appear(View v) { appear(v, 0); }
  public static void appear(View v, long delayMs) {
    if (calm(v.getContext())) return;
    v.setAlpha(0f);
    v.setTranslationY(Theme.dp(v.getContext(), 10));
    v.animate().alpha(1f).translationY(0f).setDuration(180).setStartDelay(delayMs)
        .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
  }
  public static <V extends View> V press(V v) {
    v.setOnTouchListener((x, e) -> {
      try {
        if (!calm(x.getContext())) {
          int a = e.getActionMasked();
          if (a == MotionEvent.ACTION_DOWN) x.animate().scaleX(0.97f).scaleY(0.97f).setDuration(70).start();
          else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) x.animate().scaleX(1f).scaleY(1f).setDuration(70).start();
        }
      } catch (Throwable t) { }
      return false;
    });
    return v;
  }

  /** kind: 0 primary, 1 tonal, 2 outline, 3 danger. small = 38 high pill; else 50 high, radius 15. */
  public static TextView button(Context c, String s, int kind, boolean small, View.OnClickListener l) {
    int fg = kind == 0 ? Theme.onPrimary : kind == 3 ? Theme.danger : kind == 1 ? Theme.primary : Theme.text;
    int fill = kind == 0 ? Theme.primary : kind == 3 ? Theme.dangerBg : kind == 1 ? Theme.tint : 0;
    TextView t = tv(c, s, small ? 14 : 16, fg, 700);
    t.setGravity(Gravity.CENTER); t.setTextAlignment(View.TEXT_ALIGNMENT_CENTER); t.setSingleLine(true);
    t.setPadding(Theme.dp(c, small ? 16 : 22), 0, Theme.dp(c, small ? 16 : 22), 0);
    t.setMinHeight(Theme.dp(c, small ? 38 : 50));
    GradientDrawable g = bg(c, fill, small ? 999 : 15, kind == 2 ? Theme.line : 0);
    t.setBackground(g);
    ripple(t, kind == 0 ? 0x33FFFFFF : 0x22000000);
    t.setOnClickListener(l); press(t);
    return t;
  }
  public static TextView iconText(Context c, int icon, String s, View.OnClickListener l) {
    TextView t = tv(c, s, 14, Theme.primary, 700);
    t.setGravity(Gravity.CENTER);
    t.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, 0, 0);
    t.setOnClickListener(l);
    return t;
  }

  public static ImageView icon(Context c, int res, int color, int sizeDp) {
    ImageView i = new ImageView(c);
    i.setImageResource(res); i.setColorFilter(color);
    i.setLayoutParams(new ViewGroup.LayoutParams(Theme.dp(c, sizeDp), Theme.dp(c, sizeDp)));
    return i;
  }
  public static FrameLayout iconBtn(Context c, int res, int color, int sizeDp, View.OnClickListener l) {
    ImageView i = icon(c, res, color, sizeDp);
    FrameLayout f = new FrameLayout(c);
    f.addView(i, new FrameLayout.LayoutParams(Theme.dp(c, sizeDp), Theme.dp(c, sizeDp), Gravity.CENTER));
    f.setLayoutParams(new ViewGroup.LayoutParams(Theme.dp(c, 48), Theme.dp(c, 48)));
    f.setBackground(bg(c, 0, 999, 0));
    f.setOnClickListener(l); press(f);
    return f;
  }
  public static View divider(Context c, int insetDp) {
    View v = new View(c); v.setBackgroundColor(Theme.line);
    LinearLayout.LayoutParams p = lp(-1, 1); p.setMarginStart(Theme.dp(c, insetDp)); p.setMarginEnd(Theme.dp(c, insetDp));
    v.setLayoutParams(p); return v;
  }
  public static LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w, h); }
  public static LinearLayout.LayoutParams lpm(Context c, int w, int h, int topDp) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h); p.topMargin = Theme.dp(c, topDp); return p; }
  public static LinearLayout col(Context c) { LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); return l; }
  public static LinearLayout row(Context c) { LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
  public static View gap(Context c, int hDp) { View v = new View(c); v.setLayoutParams(lp(1, Theme.dp(c, hDp))); return v; }
  public static View hgap(Context c, int wDp) { View v = new View(c); v.setLayoutParams(lp(Theme.dp(c, wDp), 1)); return v; }
  public static View spacer(Context c) { View v = new View(c); v.setLayoutParams(lp(0, 1)); return v; }

  /** Top app bar, 56 high, back chevron at the start, optional actions at the end. */
  public static LinearLayout appBar(Context c, String title, Runnable back, View... actions) {
    LinearLayout b = row(c);
    b.setMinimumHeight(Theme.dp(c, 56));
    b.setPadding(Theme.dp(c, 6), 0, Theme.dp(c, 6), 0);
    if (back != null) b.addView(iconBtn(c, R.drawable.ic_arrow_back, Theme.text, 24, v -> back.run()));
    TextView t = title(c, title == null ? "" : title);
    t.setSingleLine(true); t.setEllipsize(android.text.TextUtils.TruncateAt.END);
    t.setPadding(Theme.dp(c, back == null ? 12 : 4), 0, Theme.dp(c, 8), 0);
    b.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    for (View a : actions) b.addView(a);
    return b;
  }

  public static TextView badge(Context c, String s, int kind) { // 0 neutral, 1 gold, 2 danger
    TextView t = tv(c, s, 11, kind == 1 ? Theme.gold : kind == 2 ? Theme.danger : Theme.primary, 700);
    t.setGravity(Gravity.CENTER); t.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
    t.setPadding(Theme.dp(c, 8), 0, Theme.dp(c, 8), 0);
    t.setHeight(Theme.dp(c, 21));
    t.setBackground(bg(c, kind == 1 ? Theme.goldBg : kind == 2 ? Theme.dangerBg : Theme.tint, 999, 0));
    return t;
  }

  public static View state(Context c, int icon, boolean error, String title, String text, String btn, Runnable act) {
    LinearLayout l = col(c); l.setGravity(Gravity.CENTER);
    l.setPadding(Theme.dp(c, 32), Theme.dp(c, 40), Theme.dp(c, 32), Theme.dp(c, 40));
    FrameLayout tile = new FrameLayout(c);
    tile.setBackground(bg(c, error ? Theme.dangerBg : Theme.tint, 30, 0));
    tile.addView(icon(c, icon, error ? Theme.danger : Theme.primary, 46), new FrameLayout.LayoutParams(Theme.dp(c, 46), Theme.dp(c, 46), Gravity.CENTER));
    l.addView(tile, new LinearLayout.LayoutParams(Theme.dp(c, 104), Theme.dp(c, 104)));
    TextView a = title(c, title); a.setGravity(Gravity.CENTER); a.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
    l.addView(a, lpm(c, -2, -2, 20));
    if (text != null) { TextView b = body(c, text); b.setGravity(Gravity.CENTER); b.setTextAlignment(View.TEXT_ALIGNMENT_CENTER); l.addView(b, lpm(c, -2, -2, 8)); }
    if (btn != null) l.addView(button(c, btn, 0, false, v -> { try { act.run(); } catch (Throwable t) { } }), lpm(c, -2, -2, 22));
    return l;
  }

  /** Rounded sheet dialog anchored to the bottom, drag handle on top. */
  public static Dialog sheet(Context c, String title, View content) {
    Dialog d = new Dialog(c, android.R.style.Theme_Material_Light_NoActionBar);
    LinearLayout root = col(c);
    root.setBackground(bg(c, Theme.surface, 24, 0));
    root.setPadding(Theme.dp(c, 18), Theme.dp(c, 8), Theme.dp(c, 18), Theme.dp(c, 18));
    View handle = new View(c);
    handle.setBackground(bg(c, Theme.line, 999, 0));
    LinearLayout.LayoutParams hp = lp(Theme.dp(c, 40), Theme.dp(c, 4));
    hp.gravity = Gravity.CENTER_HORIZONTAL;
    root.addView(handle, hp);
    if (title != null) {
      TextView t = title(c, title);
      t.setPadding(0, Theme.dp(c, 14), 0, Theme.dp(c, 6));
      root.addView(t);
    }
    root.addView(content);
    root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    d.setContentView(root);
    if (d.getWindow() != null) d.getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    if (d.getWindow() != null) {
      d.getWindow().setBackgroundDrawable(bg(0x00000000, 0, 0, 0));
      d.getWindow().setLayout(-1, -2);
      d.getWindow().setGravity(Gravity.BOTTOM);
      d.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);
      android.view.WindowManager.LayoutParams at = d.getWindow().getAttributes();
      at.dimAmount = 0.5f;
    }
    return d;
  }

  public static void toast(Context c, String s) { Toast.makeText(c, s, Toast.LENGTH_SHORT).show(); }

  /** Full-screen blocking progress with a label; returns a dismisser. */
  public static Runnable busy(Activity a, String msg) {
    FrameLayout overlay = new FrameLayout(a);
    overlay.setBackgroundColor(Theme.scrim);
    overlay.setClickable(true);
    LinearLayout box = col(a);
    box.setGravity(Gravity.CENTER);
    box.setBackground(bg(a, Theme.surface, 20, 0));
    box.setPadding(Theme.dp(a, 26), Theme.dp(a, 22), Theme.dp(a, 26), Theme.dp(a, 22));
    ProgressBar pb = new ProgressBar(a);
    pb.setIndeterminateTintList(ColorStateList.valueOf(Theme.primary));
    box.addView(pb, new LinearLayout.LayoutParams(Theme.dp(a, 34), Theme.dp(a, 34)));
    TextView t = tv(a, msg, 14, Theme.text, 600);
    t.setGravity(Gravity.CENTER); t.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
    box.addView(t, lpm(a, -2, -2, 12));
    FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER);
    overlay.addView(box, bp);
    ((ViewGroup) a.getWindow().getDecorView()).addView(overlay, new FrameLayout.LayoutParams(-1, -1));
    return () -> { try { ((ViewGroup) overlay.getParent()).removeView(overlay); } catch (Throwable ignored) { } };
  }
}
