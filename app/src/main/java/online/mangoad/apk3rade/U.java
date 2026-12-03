package online.mangoad.apk3rade;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;

final class U {
  static TextView tv(Context c, String s, float sp, int color, boolean bold) {
    TextView t = new TextView(c);
    t.setText(s); t.setTextSize(sp); t.setTextColor(color);
    if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
    t.setTextDirection(View.TEXT_DIRECTION_ANY_RTL);
    t.setIncludeFontPadding(false);
    return t;
  }
  static GradientDrawable bg(Context c, int fill, float radiusDp, int stroke) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(fill); g.setCornerRadius(T.dp(c, radiusDp));
    if (stroke != 0) g.setStroke(T.dp(c, 1), stroke);
    return g;
  }
  static TextView button(Context c, String s, boolean primary, View.OnClickListener l) {
    TextView t = tv(c, s, 15, primary ? T.onAccent : T.accentText, true);
    t.setGravity(Gravity.CENTER);
    int h = T.dp(c, 14);
    t.setPadding(T.dp(c, 18), h, T.dp(c, 18), h);
    t.setBackground(bg(c, primary ? T.accent : T.chip, 14, 0));
    t.setOnClickListener(l);
    return t;
  }
  static ImageView icon(Context c, int res, int color, int sizeDp) {
    ImageView i = new ImageView(c);
    i.setImageResource(res); i.setColorFilter(color);
    int p = T.dp(c, sizeDp);
    i.setLayoutParams(new ViewGroup.LayoutParams(p, p));
    return i;
  }
  static LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w, h); }
  static LinearLayout col(Context c) { LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); return l; }
  static LinearLayout row(Context c) { LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
  static View space(Context c, int hDp) { View v = new View(c); v.setLayoutParams(lp(1, T.dp(c, hDp))); return v; }
  static View errorView(Context c, String msg, Runnable retry) {
    LinearLayout l = col(c); l.setGravity(Gravity.CENTER); l.setPadding(T.dp(c, 32), T.dp(c, 48), T.dp(c, 32), T.dp(c, 48));
    ImageView h = new ImageView(c); h.setImageResource(R.drawable.ic_hex); l.addView(h, lp(T.dp(c, 84), T.dp(c, 84)));
    TextView a = tv(c, msg, 17, T.text, true); a.setGravity(Gravity.CENTER); a.setPadding(0, T.dp(c, 16), 0, T.dp(c, 6)); l.addView(a);
    TextView b = tv(c, "تأكد من الاتصال بالإنترنت ثم حاول مرة أخرى", 14, T.sub, false); b.setGravity(Gravity.CENTER); l.addView(b);
    l.addView(space(c, 18));
    l.addView(button(c, "إعادة المحاولة", true, v -> retry.run()));
    return l;
  }
  static int tryColor(String s, int d) { try { return Color.parseColor(s); } catch (Exception e) { return d; } }
}
