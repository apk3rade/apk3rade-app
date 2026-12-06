package online.mangoad.apk3rade.dev;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.Locale;
import online.mangoad.core.T;
import online.mangoad.core.U;

/** UI kit for studio v2: every component from spec section 5, on DT tokens. */
final class V {
  static int dp(Context c, float v) { return T.dp(c, v); }

  static GradientDrawable bgd(Context c, int fill, float rDp, int stroke) {
    GradientDrawable g = new GradientDrawable(); g.setColor(fill); g.setCornerRadius(dp(c, rDp));
    if (stroke != 0) g.setStroke(dp(c, 1), stroke); return g;
  }
  static GradientDrawable heroBg(Context c) {
    GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{DT.heroA, DT.heroB});
    g.setCornerRadius(dp(c, 24)); g.setStroke(dp(c, 1), DT.heroLine); return g;
  }
  static TextView tv(Context c, String s, float sp, int color, int weight) { return U.tv(c, s, sp, color, weight); }
  static TextView tv(Context c, String s, float sp, int color, int weight, float lh) { return U.tv(c, s, sp, color, weight, lh); }

  /** Latin-digit isolation: wraps numbers so they never flip inside Arabic. */
  static String n(long v) { return "‎" + String.format(Locale.US, "%,d", v) + "‎"; }
  static String n(String v) { return "‎" + v + "‎"; }

  // ---- buttons ----
  static TextView goldBtn(Context c, String s, View.OnClickListener l) {
    TextView b = U.tvc(c, s, 16, DT.onAcc, 700); b.setGravity(Gravity.CENTER); b.setTextAlignment(View.TEXT_ALIGNMENT_CENTER); b.setMinHeight(dp(c, 52)); b.setBackground(bgd(c, DT.acc, 14, 0)); if (l != null) { b.setOnClickListener(l); U.press(b); } return b;
  }
  static TextView secBtn(Context c, String s, View.OnClickListener l) {
    TextView b = U.tvc(c, s, 15, DT.text, 600); b.setGravity(Gravity.CENTER); b.setTextAlignment(View.TEXT_ALIGNMENT_CENTER); b.setMinHeight(dp(c, 52)); b.setBackground(bgd(c, 0, 14, DT.line)); if (l != null) { b.setOnClickListener(l); U.press(b); } return b;
  }
  static TextView dangerBtn(Context c, String s, View.OnClickListener l) {
    TextView b = U.tvc(c, s, 15, 0xFFFFFFFF, 700); b.setGravity(Gravity.CENTER); b.setTextAlignment(View.TEXT_ALIGNMENT_CENTER); b.setMinHeight(dp(c, 52)); b.setBackground(bgd(c, DT.destructive, 14, 0)); if (l != null) { b.setOnClickListener(l); U.press(b); } return b;
  }
  static void disabled(TextView b, Context c) { b.setBackground(bgd(c, DT.elev, 14, 0)); b.setTextColor(DT.muted); b.setOnClickListener(null); b.setClickable(false); }

  // ---- pills ----
  static TextView pill(Context c, String s, int fg, int bg) {
    TextView p = U.tvc(c, s, 11.5f, fg, 700); p.setGravity(Gravity.CENTER); p.setPadding(dp(c, 10), dp(c, 4), dp(c, 10), dp(c, 4)); p.setBackground(bgd(c, bg, 999, 0)); return p;
  }
  static TextView statusPill(Context c, String status) {
    if ("منشور".equals(status)) return pill(c, "● منشور", DT.ok, DT.okT);
    if ("مرفوض".equals(status)) return pill(c, "● مرفوض", DT.bad, DT.badT);
    if ("مسودة".equals(status)) return pill(c, "● مسودة", DT.muted, DT.elev);
    return pill(c, "● قيد المراجعة", DT.pend, DT.pendT);
  }
  /** Tier chips: fixed in both themes (spec section 2). */
  static TextView tierChip(Context c, String tier) {
    TextView p = U.tvc(c, tier, 11.5f, 0xFFFFFFFF, 700); p.setGravity(Gravity.CENTER); p.setPadding(dp(c, 10), dp(c, 4), dp(c, 10), dp(c, 4));
    GradientDrawable g;
    if (tier.contains("الماستر") || tier.contains("السوداء")) { g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{0xFFF9D77E, 0xFFE0A62F}); p.setTextColor(0xFF1A1204); }
    else if (tier.contains("الذهبية")) { g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{0xFFE5E7EB, 0xFF9CA3AF}); p.setTextColor(0xFF111111); }
    else { g = new GradientDrawable(); g.setColor(0xFF1D4ED8); }
    g.setCornerRadius(dp(c, 999)); p.setBackground(g); return p;
  }

  // ---- structure ----
  static LinearLayout sectionHead(Context c, String title, String link, View.OnClickListener act) {
    LinearLayout r = U.row(c); r.setMinimumHeight(dp(c, 44)); r.setPadding(dp(c, 16), 0, dp(c, 16), 0);
    TextView t = tv(c, title, 17, DT.text, 700, 22); r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    if (link != null) { TextView a = tv(c, link, 14, DT.accText, 600); if (act != null) { a.setOnClickListener(act); U.press(a); } r.addView(a); }
    return r;
  }
  static FrameLayout hero(Context c) { FrameLayout h = new FrameLayout(c); h.setBackground(heroBg(c)); h.setPadding(dp(c, 18), dp(c, 18), dp(c, 18), dp(c, 16)); return h; }

  /** App icon tile with rounded corners (22% of side), real icon via Net.image, letter fallback. */
  static FrameLayout iconTile(Context c, String name, int sizeDp, String url) {
    FrameLayout f = new FrameLayout(c); int px = dp(c, sizeDp);
    GradientDrawable g = bgd(c, DT.elev, sizeDp * 0.22f, 0); f.setBackground(g); f.setClipToOutline(true);
    // No letter fallback: in Arabic a first letter is often a single stroke and reads as a broken image.
    ImageView ph = U.icon(c, online.mangoad.core.R.drawable.ic_app_placeholder, DT.muted, Math.round(sizeDp * 0.42f));
    ph.setAlpha(0.55f);
    f.addView(ph, new FrameLayout.LayoutParams(-1, -1));
    if (url != null && !url.isEmpty()) { ImageView im = new ImageView(c); im.setScaleType(ImageView.ScaleType.CENTER_CROP); f.addView(im, new FrameLayout.LayoutParams(-1, -1)); online.mangoad.core.Net.image(im, url, 200); }
    f.setLayoutParams(new FrameLayout.LayoutParams(px, px)); return f;
  }

  // ---- charts ----
  /** 110x40 gold sparkline. */
  static final class Spark extends View {
    float[] pts; Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    Spark(Context c, float[] values) { super(c); pts = values; p.setColor(DT.acc); p.setStrokeWidth(dp(c, 2)); p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND); }
    @Override protected void onDraw(Canvas cv) {
      if (pts == null || pts.length < 2) return;
      float max = 0; for (float v : pts) if (v > max) max = v;
      if (max <= 0) return; // no data: draw no line at all rather than a flat or broken one
      float w = getWidth(), h = getHeight(), pad = dp(getContext(), 3);
      Path path = new Path();
      for (int i = 0; i < pts.length; i++) {
        float x = w - pad - (w - 2 * pad) * i / (pts.length - 1); // RTL: newest at the left
        float y = h - pad - (h - 2 * pad) * pts[i] / max;
        if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
      }
      cv.drawPath(path, p);
    }
  }
  /** Gold bar chart with date axis; stub dashes for no-data days. */
  static final class Bars extends View {
    int[] v; boolean[] has; String[] lb; Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), tp = new Paint(Paint.ANTI_ALIAS_FLAG);
    Bars(Context c, int[] values, boolean[] hasData, String[] labels) {
      super(c); v = values; has = hasData; lb = labels;
      tp.setTypeface(T.face(500)); tp.setTextSize(11.5f * c.getResources().getDisplayMetrics().scaledDensity); tp.setColor(DT.muted); tp.setTextAlign(Paint.Align.CENTER);
    }
    @Override protected void onDraw(Canvas cv) {
      float d = getResources().getDisplayMetrics().density; int w = getWidth(), h = getHeight(); float labelH = 22 * d, top = 6 * d;
      int max = 1; for (int x : v) if (x > max) max = x;
      float slot = w / (float) v.length, bw = Math.min(20 * d, slot * 0.6f);
      for (int i = 0; i < v.length; i++) {
        float cx = w - slot * (i + 0.5f); // index 0 is newest: drawn at the left (RTL)
        if (!has[i]) { p.setColor(DT.line); cv.drawRoundRect(cx - bw / 2, h - labelH - 4 * d, cx + bw / 2, h - labelH, 2 * d, 2 * d, p); }
        else { float bh = Math.max(6 * d, (h - labelH - top) * v[i] / max); p.setColor(DT.bar); cv.drawRoundRect(cx - bw / 2, h - labelH - bh, cx + bw / 2, h - labelH, 4 * d, 4 * d, p); }
        if (lb[i] != null && !lb[i].isEmpty()) cv.drawText(lb[i], cx, h - 6 * d, tp);
      }
    }
  }
  /** Rating breakdown: 5 rows, track 6, gold fill. */
  static LinearLayout ratingBars(Context c, int[] counts) {
    LinearLayout col = U.col(c); int max = 1; for (int x : counts) if (x > max) max = x;
    for (int s = 5; s >= 1; s--) {
      LinearLayout r = U.row(c); r.setMinimumHeight(dp(c, 18));
      TextView lb = tv(c, String.valueOf(s), 12, DT.muted, 500); lb.setWidth(dp(c, 14)); r.addView(lb);
      FrameLayout track = new FrameLayout(c); track.setBackground(bgd(c, DT.elev, 9, 0));
      View fill = new View(c); fill.setBackground(bgd(c, DT.acc, 9, 0));
      int w = counts[5 - s] == 0 ? 0 : Math.max(dp(c, 6), 0);
      FrameLayout.LayoutParams fp = new FrameLayout.LayoutParams(0, -1); track.addView(fill, fp);
      final View f = fill; final int cnt = counts[5 - s], m = max;
      track.post(() -> { android.view.ViewGroup.LayoutParams lp2 = f.getLayoutParams(); lp2.width = Math.round(track.getWidth() * (cnt / (float) m)); f.setLayoutParams(lp2); });
      r.addView(track, new LinearLayout.LayoutParams(0, dp(c, 6), 1));
      TextView n = tv(c, String.valueOf(cnt), 12, DT.muted, 500); n.setPadding(dp(c, 8), 0, 0, 0); r.addView(n);
      col.addView(r, new LinearLayout.LayoutParams(-1, dp(c, 18)));
    }
    return col;
  }

  // ---- inputs ----
  static final class Field { public LinearLayout root; public EditText et; public TextView err; String text() { return et.getText().toString().trim(); } void error(String m) { if (err != null) { err.setText(m == null ? "" : m); err.setVisibility(m == null ? View.GONE : View.VISIBLE); } } }
  static Field field(Context c, String label, String val, String hint, int inputType, int lines, int max) {
    Field f = new Field(); f.root = U.col(c);
    TextView lb = tv(c, label, 13, DT.muted, 600); lb.setPadding(0, 0, 0, dp(c, 6)); f.root.addView(lb);
    f.et = new EditText(c); f.et.setTypeface(T.face(400)); f.et.setTextSize(16); f.et.setTextColor(DT.text); f.et.setHintTextColor(DT.muted); f.et.setHint(hint);
    f.et.setBackground(bgd(c, DT.surface, 12, DT.line)); f.et.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));
    f.et.setInputType(lines > 1 ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE : inputType);
    if (lines > 1) { f.et.setMinLines(lines); f.et.setGravity(Gravity.TOP | Gravity.START); f.et.setLineSpacing(0, 1.6f); } else f.et.setSingleLine(true);
    f.et.setText(val); if (max > 0) f.et.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(max)});
    f.root.addView(f.et);
    f.err = tv(c, "", 12.5f, DT.bad, 500); f.err.setVisibility(View.GONE); f.err.setPadding(0, dp(c, 4), 0, 0); f.root.addView(f.err);
    return f;
  }

  // ---- notes ----
  static LinearLayout note(Context c, String s, boolean gold) {
    LinearLayout n = U.row(c); n.setPadding(dp(c, 12), dp(c, 10), dp(c, 12), dp(c, 10)); n.setBackground(bgd(c, gold ? DT.accTint : DT.pendT, 12, 0));
    ImageView ic = U.icon(c, online.mangoad.core.R.drawable.ic_info, gold ? DT.accText : DT.pend, 18); n.addView(ic);    TextView t = tv(c, s, 13, DT.text, 400, 20); t.setPadding(dp(c, 8), 0, 0, 0); n.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    return n;
  }

  // ---- avatar with initials ----
  static FrameLayout avatar(Context c, String name, int sizeDp, boolean shield) {
    FrameLayout f = new FrameLayout(c); f.setBackground(bgd(c, shield ? DT.accTint : DT.elev, 999, 0));
    if (shield) f.addView(U.icon(c, R.drawable.ic_shield, DT.accText, sizeDp / 2), new FrameLayout.LayoutParams(dp(c, sizeDp / 2f), dp(c, sizeDp / 2f), Gravity.CENTER));
    else { int ip = Math.round(sizeDp * 0.56f); ImageView iv = U.icon(c, online.mangoad.core.R.drawable.ic_user, DT.muted, ip); f.addView(iv, new FrameLayout.LayoutParams(dp(c, ip), dp(c, ip), Gravity.CENTER)); }
    int px = dp(c, sizeDp); f.setLayoutParams(new FrameLayout.LayoutParams(px, px)); return f;
  }

  // ---- bottom sheet ----
  static void sheet(DevActivity a, LinearLayout content) {
    a.showSheet(content);
  }
  static LinearLayout sheetBox(Context c, String title) {
    LinearLayout b = U.col(c); b.setPadding(dp(c, 16), dp(c, 8), dp(c, 16), dp(c, 28));
    View grab = new View(c); grab.setBackground(bgd(c, DT.line, 999, 0));
    LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(dp(c, 36), dp(c, 4)); gp.gravity = Gravity.CENTER_HORIZONTAL; gp.bottomMargin = dp(c, 12); b.addView(grab, gp);
    if (title != null) { TextView t = tv(c, title, 20, DT.text, 700, 26); t.setPadding(0, 0, 0, dp(c, 10)); b.addView(t); }
    return b;
  }
  static LinearLayout kv(Context c, String k, String v) { return kv(c, k, v, 0); }
  /** Key-value row used in sheets and cards (قيمة على اليسار، مفتاح على اليمين). */
  static LinearLayout kv(Context c, String k, String v, int vColor) {
    LinearLayout r = U.row(c); r.setMinimumHeight(dp(c, 30));
    TextView kt = tv(c, k, 13, DT.muted, 500); r.addView(kt, new LinearLayout.LayoutParams(0, -2, 1));
    r.addView(tv(c, v, 14, vColor == 0 ? DT.text : vColor, 600)); return r;
  }

  /** Money as the site formats it: whole pounds without decimals, otherwise two. */
  static String money(double v, String cur) {
    String n = Math.abs(v - Math.rint(v)) < 0.005 ? String.valueOf((long) Math.rint(v)) : String.format(Locale.US, "%.2f", v);
    String c = cur == null ? "" : cur.trim();
    if (c.isEmpty() || c.equals("EGP")) c = "\u062c\u0646\u064a\u0647";
    return n + " " + c;
  }
}
