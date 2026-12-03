package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.View;

/** Detail-screen action button (52 high, radius 14). While downloading, a progress fill grows from the start edge inside it. */
final class ProgBtn extends View {
  String label = ""; float frac = 1f; boolean progress; int iconRes; boolean pressedState;
  final Paint bgP = new Paint(Paint.ANTI_ALIAS_FLAG), tp = new Paint(Paint.ANTI_ALIAS_FLAG);
  Drawable icon;
  ProgBtn(Context c) {
    super(c); tp.setTextSize(16 * c.getResources().getDisplayMetrics().scaledDensity); tp.setTypeface(T.face(700)); tp.setTextAlign(Paint.Align.CENTER); tp.setTextLocale(java.util.Locale.US);
    setMinimumHeight(T.dp(c, 52)); U.press(this);
    setOnTouchListener((v, e) -> { int a = e.getActionMasked(); if (a == android.view.MotionEvent.ACTION_DOWN) { pressedState = true; invalidate(); } else if (a == android.view.MotionEvent.ACTION_UP || a == android.view.MotionEvent.ACTION_CANCEL) { pressedState = false; invalidate(); } return false; });
  }
  void set(String label, int iconRes, boolean progress, float frac) { this.label = U.ld(label); this.iconRes = iconRes; this.progress = progress; this.frac = frac; icon = iconRes != 0 ? getContext().getDrawable(iconRes).mutate() : null; invalidate(); }
  @Override protected void onMeasure(int w, int h) { setMeasuredDimension(getDefaultSize(0, w), T.dp(getContext(), 52)); }
  @Override protected void onDraw(Canvas cv) {
    int w = getWidth(), h = getHeight(); float r = T.dp(getContext(), 14); boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
    int fill = pressedState ? T.pressed : T.primary;
    Path clip = new Path(); clip.addRoundRect(0, 0, w, h, r, r, Path.Direction.CW);
    cv.save(); cv.clipPath(clip);
    if (!progress) { bgP.setColor(fill); cv.drawRect(0, 0, w, h, bgP); drawLabel(cv, w, h, T.onPrimary); }
    else {
      bgP.setColor(T.dark ? T.elevated : T.tint); cv.drawRect(0, 0, w, h, bgP); drawLabel(cv, w, h, T.link);
      float fw = w * Math.max(0.02f, Math.min(1f, frac)); float l = rtl ? w - fw : 0, rr = rtl ? w : fw;
      bgP.setColor(fill); cv.save(); cv.clipRect(l, 0, rr, h); cv.drawRect(0, 0, w, h, bgP); drawLabel(cv, w, h, T.onPrimary); cv.restore();
    }
    cv.restore();
  }
  void drawLabel(Canvas cv, int w, int h, int color) {
    tp.setColor(color); float tw = tp.measureText(label); int isz = icon != null ? T.dp(getContext(), 20) : 0, gap = icon != null ? T.dp(getContext(), 8) : 0;
    float total = tw + isz + gap; float cx = w / 2f; float y = h / 2f - (tp.ascent() + tp.descent()) / 2f;
    boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
    // in RTL the icon sits at the end of the text, which is the left side
    float textCx = rtl ? cx + (isz + gap) / 2f : cx - (isz + gap) / 2f; cv.drawText(label, textCx, y, tp);
    if (icon != null) {
      float ix = rtl ? cx - total / 2f : cx + total / 2f - isz; icon.setBounds((int) ix, h / 2 - isz / 2, (int) ix + isz, h / 2 + isz / 2); icon.setTint(color); icon.draw(cv);
    }
  }
}
