package online.mangoad.apk3rade.dev;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import online.mangoad.core.*;
import online.mangoad.apk3rade.dev.DevData.*;

/** Developer-app building blocks (spec: apk3rade-dev-app-spec section 2). Everything else comes from :core. */
final class DevUi {
  static int a(int color, int alpha) { return (color & 0xFFFFFF) | (alpha << 24); }

  static View stripe(Context c) { View v = new View(c); v.setBackgroundColor(DT.acc); v.setLayoutParams(U.lp(-1, T.dp(c, 4))); return v; }

  static TextView roleBadge(Context c) {
    TextView t = U.tvc(c, "لوحة المطوّر", 12, DT.accText, 700); t.setGravity(Gravity.CENTER); t.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
    t.setPadding(T.dp(c, 10), 0, T.dp(c, 10), 0); t.setHeight(T.dp(c, 24)); t.setBackground(U.bg(c, DT.accTint, 999, 0)); return t;
  }

  /** Status badge, 22 high, with a 6dp dot. */
  static View status(Context c, String st) {
    int fg = st.equals("منشور") ? T.success : st.equals("قيد المراجعة") ? T.warning : st.equals("مرفوض") ? T.danger : T.muted;
    int bg;
    if (T.dark) bg = st.equals("مسودة") ? T.elevated : a(fg, 0x24);
    else bg = st.equals("منشور") ? 0xFFDCEFE2 : st.equals("قيد المراجعة") ? 0xFFFDEBC8 : st.equals("مرفوض") ? 0xFFFBDADA : T.elevated;
    LinearLayout r = U.row(c); r.setPadding(T.dp(c, 8), 0, T.dp(c, 8), 0); r.setMinimumHeight(T.dp(c, 22)); r.setBackground(U.bg(c, bg, 999, 0));
    View dot = new View(c); dot.setBackground(U.bg(c, fg, 999, 0)); r.addView(dot, new LinearLayout.LayoutParams(T.dp(c, 6), T.dp(c, 6)));
    TextView t = U.tvc(c, st, 12, fg, 700); t.setPadding(T.dp(c, 6), 0, 0, 0); r.addView(t);
    return r;
  }

  static LinearLayout kpi(Context c, String value, String label, String delta) {
    LinearLayout k = U.col(c); k.setPadding(T.dp(c, 12), T.dp(c, 12), T.dp(c, 12), T.dp(c, 12)); k.setBackground(U.bg(c, T.surface, 14, T.line));
    k.addView(U.tv(c, value, 20, T.text, 700, 26));
    TextView l = U.tv(c, label, 12.5f, T.muted, 400, 18); k.addView(l);
    if (delta != null) k.addView(U.tv(c, delta, 12.5f, T.success, 600, 18));
    return k;
  }

  static LinearLayout stars(Context c, int n, int sizeDp) {
    LinearLayout r = U.row(c);
    for (int i = 0; i < 5; i++) { ImageView s = U.icon(c, R.drawable.ic_star_fill, DT.acc, sizeDp); s.setAlpha(i < n ? 1f : 0.25f); r.addView(s); }
    return r;
  }

  static View avatar(Context c, String name, int sizeDp) {
    TextView t = U.tvc(c, name.isEmpty() ? "؟" : name.substring(0, 1), sizeDp / 2.6f, T.link, 700); t.setGravity(Gravity.CENTER); t.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
    t.setBackground(U.bg(c, T.tint, 999, 0)); t.setLayoutParams(new LinearLayout.LayoutParams(T.dp(c, sizeDp), T.dp(c, sizeDp))); return t;
  }

  /** App icon tile with the first letter (the real API will supply an icon URL). */
  static View iconTile(Context c, String name, int sizeDp, String url) {
    FrameLayout f = new FrameLayout(c); final float r = T.dp(c, sizeDp * 0.22f);
    TextView t = U.tvc(c, name.isEmpty() ? "؟" : name.substring(0, 1), sizeDp / 2.2f, T.link, 700); t.setGravity(Gravity.CENTER); t.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
    f.addView(t, new FrameLayout.LayoutParams(-1, -1));
    if (url != null && !url.isEmpty()) { ImageView iv = new ImageView(c); iv.setScaleType(ImageView.ScaleType.CENTER_CROP); f.addView(iv, new FrameLayout.LayoutParams(-1, -1)); Net.image(iv, url, 200); }
    f.setBackground(U.bg(c, T.elevated, sizeDp * 0.22f, 0)); f.setClipToOutline(true);
    f.setOutlineProvider(new android.view.ViewOutlineProvider() { public void getOutline(View v, android.graphics.Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), r); } });
    f.setLayoutParams(new LinearLayout.LayoutParams(T.dp(c, sizeDp), T.dp(c, sizeDp))); return f;
  }

  static final class Field {
    LinearLayout root; EditText et; TextView err, count; int max;
    String text() { return et.getText().toString().trim(); }
    void error(String m) {
      err.setText(m == null ? "" : m); err.setVisibility(m == null ? View.GONE : View.VISIBLE);
      et.setBackground(U.bg(et.getContext(), T.surface, 12, m == null ? (et.hasFocus() ? T.primary : T.line) : T.danger));
    }
  }

  /** Text field (spec 2): label 13/600, 52 high (textarea min 104), radius 12, focus primary border, error under it. */
  static Field field(Context c, String label, String value, String hint, int inputType, int minLines, int max) {
    Field f = new Field(); f.max = max;
    f.root = U.col(c);
    f.root.addView(U.tv(c, label, 13, T.muted, 600, 18), U.lp(-2, -2));
    f.et = new EditText(c); f.et.setText(value == null ? "" : value); f.et.setHint(hint); f.et.setHintTextColor(T.muted); f.et.setTextColor(T.text); f.et.setTextSize(16);
    f.et.setTypeface(T.face(400)); f.et.setInputType(inputType | (minLines > 1 ? InputType.TYPE_TEXT_FLAG_MULTI_LINE : 0)); f.et.setTextDirection(View.TEXT_DIRECTION_ANY_RTL); f.et.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
    f.et.setIncludeFontPadding(false); f.et.setBackground(U.bg(c, T.surface, 12, T.line));
    if (minLines > 1) { f.et.setMinLines(4); f.et.setGravity(Gravity.TOP | Gravity.START); f.et.setLineSpacing(0, 1.3f); f.et.setPadding(T.dp(c, 14), T.dp(c, 12), T.dp(c, 14), T.dp(c, 12)); f.et.setMinHeight(T.dp(c, 104)); }
    else { f.et.setSingleLine(true); f.et.setGravity(Gravity.CENTER_VERTICAL | Gravity.START); f.et.setPadding(T.dp(c, 14), 0, T.dp(c, 14), 0); f.et.setMinHeight(T.dp(c, 52)); f.et.setHeight(T.dp(c, 52)); }
    f.et.setOnFocusChangeListener((v, has) -> f.error(f.err.getVisibility() == View.VISIBLE ? f.err.getText().toString() : null));
    f.root.addView(f.et, U.lpm(-1, -2, 6));
    f.err = U.tv(c, "", 13, T.danger, 500, 18); f.err.setVisibility(View.GONE); f.root.addView(f.err, U.lpm(-2, -2, 4));
    if (max > 0) {
      f.count = U.tv(c, "", 12, T.muted, 400, 16); f.root.addView(f.count, U.lpm(-2, -2, 4));
      f.et.addTextChangedListener(new android.text.TextWatcher() {
        public void beforeTextChanged(CharSequence s, int a, int b, int d) { } public void onTextChanged(CharSequence s, int a, int b, int d) { }
        public void afterTextChanged(android.text.Editable s) { f.count.setText(s.length() + " / " + f.max); }
      });
      f.count.setText(f.et.getText().length() + " / " + max);
    }
    return f;
  }

  static LinearLayout.LayoutParams gap(Context c, int topDp) { return U.lpm(-1, -2, topDp); }

  /** 7 bars, radius 6, highlighted bar in primary, day labels below. No grid lines. */
  static final class Bars extends View {
    int[] v; boolean[] has; String[] days; Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
    Bars(Context c, int[] values, boolean[] hasData, String[] labels) { super(c); v = values; has = hasData; days = labels; tp.setTypeface(T.face(400)); tp.setTextSize(11.5f * c.getResources().getDisplayMetrics().scaledDensity); tp.setColor(T.muted); tp.setTextAlign(Paint.Align.CENTER); }
    @Override protected void onDraw(Canvas cv) {
      float d = getResources().getDisplayMetrics().density; int w = getWidth(), h = getHeight(); float labelH = 24 * d, top = 8 * d;
      int max = 1, hi = 0; for (int i = 0; i < v.length; i++) if (v[i] > max) { max = v[i]; hi = i; }
      float slot = w / (float) v.length, bw = Math.min(28 * d, slot * 0.55f);
      for (int i = 0; i < v.length; i++) {
        float cx = w - slot * (i + 0.5f); float bh = Math.max(6 * d, (h - labelH - top) * v[i] / max);
        if (!has[i]) { p.setColor(T.line); cv.drawRoundRect(cx - bw / 2, h - labelH - 4 * d, cx + bw / 2, h - labelH, 2 * d, 2 * d, p); cv.drawText(days[i], cx, h - 6 * d, tp); continue; }
        p.setColor(i == hi && max > 1 ? T.primary : T.elevated); cv.drawRoundRect(cx - bw / 2, h - labelH - bh, cx + bw / 2, h - labelH, 6 * d, 6 * d, p);
        cv.drawText(days[i], cx, h - 6 * d, tp);
      }
    }
  }
}
