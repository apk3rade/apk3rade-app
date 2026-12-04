package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Outline;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.*;
import androidx.recyclerview.widget.RecyclerView;

final class Cards {
  static void round(View v, float radiusDp) {
    final int r = T.dp(v.getContext(), radiusDp);
    v.setClipToOutline(true);
    v.setOutlineProvider(new ViewOutlineProvider() { @Override public void getOutline(View x, Outline o) { o.setRoundRect(0, 0, x.getWidth(), x.getHeight(), r); } });
  }
  /** App icon tile: radius is 22% of its size. */
  static ImageView iconView(Context c, int sizeDp) {
    ImageView ic = new ImageView(c); ic.setScaleType(ImageView.ScaleType.CENTER_CROP);
    float r = sizeDp * 0.22f; ic.setBackground(U.bg(c, T.elevated, r, 0)); round(ic, r);
    ic.setLayoutParams(new ViewGroup.LayoutParams(T.dp(c, sizeDp), T.dp(c, sizeDp)));
    return ic;
  }
  /** App list row: 88 high with tagline, 76 without. One action at the end. */
  static final class Row extends LinearLayout {
    ImageView ic; TextView name, meta, tag; LinearLayout metaRow; TextView btn; AppItem item; MainActivity act;
    Row(MainActivity a) {
      super(a); act = a; setOrientation(HORIZONTAL); setGravity(Gravity.CENTER_VERTICAL);
      setPadding(T.dp(a, 16), T.dp(a, 10), T.dp(a, 16), T.dp(a, 10));
      ic = iconView(a, 56); addView(ic, new LayoutParams(T.dp(a, 56), T.dp(a, 56)));
      LinearLayout m = U.col(a); m.setPadding(T.dp(a, 12), 0, T.dp(a, 12), 0);
      name = U.tv(a, "", 16, T.text, 600, 22); name.setSingleLine(true); name.setEllipsize(android.text.TextUtils.TruncateAt.END);
      meta = U.tv(a, "", 13, T.muted, 400, 18); meta.setSingleLine(true); meta.setEllipsize(android.text.TextUtils.TruncateAt.END);
      metaRow = U.row(a); metaRow.addView(meta, new LayoutParams(-2, -2));
      tag = U.tv(a, "", 13, T.muted, 400, 18); tag.setSingleLine(true); tag.setEllipsize(android.text.TextUtils.TruncateAt.END);
      m.addView(name); m.addView(metaRow); m.addView(tag);
      addView(m, new LayoutParams(0, -2, 1));
      btn = U.smallBtn(a, "", v -> { if (item != null) Act.click(a, item, () -> bindBtn()); });
      addView(U.hit(a, btn, 0, 36), new LayoutParams(-2, -2));
      setOnClickListener(v -> { if (item != null) a.push(new DetailScreen(item.slug, item)); });
      U.press(this);
    }
    void bindBtn() { bindBtn(Act.state(act, item)); }
    void bindBtn(int s) { btn.setText(Act.label(s, Act.pct(act, item))); }
    void bind(MainActivity a, AppItem it) {
      item = it; name.setText(it.name);
      String sz = Fmt.size(it); String m = (it.cat.isEmpty() ? "" : it.cat) + (!it.cat.isEmpty() && !sz.isEmpty() ? " · " : "") + sz;
      meta.setText(m);
      int st = Act.state(a, it);
      while (metaRow.getChildCount() > 1) metaRow.removeViewAt(1);
      if (st == Act.UPDATE || it.isNew) { TextView b = U.badge(a, st == Act.UPDATE ? "تحديث" : "جديد", 0); LayoutParams lp = new LayoutParams(-2, -2); lp.setMarginStart(T.dp(a, 8)); metaRow.addView(b, lp); }
      String t = it.shortDesc.replace("\n", " ").trim();
      tag.setText(t); tag.setVisibility(t.isEmpty() ? View.GONE : View.VISIBLE);
      setMinimumHeight(T.dp(a, t.isEmpty() ? 76 : 88));
      Net.image(ic, it.icon, 160); bindBtn(st);
    }
  }
  static RecyclerView.LayoutParams rowLp(Context c) { return new RecyclerView.LayoutParams(-1, -2); }
  static LinearLayout.LayoutParams gapLp(Context c) { LinearLayout.LayoutParams p = U.lp(-1, -2); p.bottomMargin = T.dp(c, T.S3); return p; }
  static int columns(Context c) { float w = Math.min(T.MAXW, c.getResources().getDisplayMetrics().widthPixels / c.getResources().getDisplayMetrics().density); return w >= 900 ? 2 : 1; }

  /** Featured card 312x168, radius 20, gradient from the app icon's colour. */
  static View featured(MainActivity a, AppItem it) {
    FrameLayout f = new FrameLayout(a); f.setPadding(T.dp(a, 16), T.dp(a, 16), T.dp(a, 16), T.dp(a, 16));
    GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF14382A, 0xFF07130E}); g.setCornerRadius(T.dp(a, 20)); g.setStroke(T.dp(a, 1), T.dark ? T.line : 0x33000000);
    f.setBackground(g);
    ImageView ic = iconView(a, 84); Net.image(ic, it.icon, 240); f.addView(ic, new FrameLayout.LayoutParams(T.dp(a, 84), T.dp(a, 84), Gravity.TOP | Gravity.START));
    LinearLayout t = U.col(a);
    TextView n = U.tv(a, it.name, 19, 0xFFFFFFFF, 700, 26); n.setSingleLine(true); n.setEllipsize(android.text.TextUtils.TruncateAt.END);
    String sz = Fmt.size(it); TextView m = U.tv(a, (it.cat.isEmpty() ? "" : it.cat) + (!it.cat.isEmpty() && !sz.isEmpty() ? " · " : "") + sz, 12.5f, 0xCCFFFFFF, 400, 18);
    t.addView(n); t.addView(m);
    FrameLayout.LayoutParams tp = new FrameLayout.LayoutParams(T.dp(a, 190), -2, Gravity.BOTTOM | Gravity.START); f.addView(t, tp);
    TextView b = U.button(a, "تحميل", 0, true, v -> Act.click(a, it, () -> { }));
    b.setBackground(U.bg(a, T.dark ? T.primary : 0xFF22C55E, 999, 0)); b.setTextColor(0xFF04210F);
    FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.END); f.addView(b, bp);
    f.setOnClickListener(v -> a.push(new DetailScreen(it.slug, it))); U.press(f);
    // gradient from the icon colour once it is loaded
    Net.pool.execute(() -> {
      try {
        Bitmap bm = Net.load(Net.abs(it.icon), 160); if (bm == null) return;
        Bitmap s = Bitmap.createScaledBitmap(bm, 8, 8, true); long r = 0, gr = 0, bl = 0; int k = 0;
        for (int y = 0; y < 8; y++) for (int x = 0; x < 8; x++) { int p = s.getPixel(x, y); r += (p >> 16) & 255; gr += (p >> 8) & 255; bl += p & 255; k++; }
        final int c1 = shade((int) (r / k), (int) (gr / k), (int) (bl / k), 0.42f), c2 = shade((int) (r / k), (int) (gr / k), (int) (bl / k), 0.16f);
        Net.main.post(() -> { try { GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{c1, c2}); d.setCornerRadius(T.dp(a, 20)); d.setStroke(T.dp(a, 1), T.dark ? T.line : 0x33000000); f.setBackground(d); } catch (Throwable x) { } });
      } catch (Throwable t2) { }
    });
    return f;
  }
  static int shade(int r, int g, int b, float k) { return 0xFF000000 | ((int) (r * k) << 16) | ((int) (g * k) << 8) | (int) (b * k); }

  /** Member-only app card for the home row: icon, name, size and the membership it needs. */
  static View memberCard(MainActivity a, String[] r) {
    LinearLayout b = U.col(a);
    b.setPadding(T.dp(a, 14), T.dp(a, 14), T.dp(a, 14), T.dp(a, 14));
    b.setBackground(U.bg(a, T.surface, 16, T.line));
    LinearLayout top = U.row(a);
    ImageView ic = iconView(a, 44); Net.image(ic, r.length > 4 ? r[4] : "", 160);
    top.addView(ic, new LinearLayout.LayoutParams(T.dp(a, 44), T.dp(a, 44)));
    LinearLayout t = U.col(a); t.setPadding(T.dp(a, 10), 0, 0, 0);
    TextView n = U.tv(a, r.length > 1 ? r[1] : "", 15, T.text, 700, 20);
    n.setSingleLine(true); n.setEllipsize(android.text.TextUtils.TruncateAt.END);
    t.addView(n);
    String size = r.length > 3 ? r[3].trim() : "";
    if (!size.isEmpty()) t.addView(U.caption(a, size + " ميجا"), U.lpm(-1, -2, 2));
    top.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    b.addView(top);
    TextView tier = U.tv(a, r.length > 2 && !r[2].isEmpty() ? r[2] : "تتطلب عضوية", 12, T.goldFg, 600, 18);
    tier.setSingleLine(true); tier.setEllipsize(android.text.TextUtils.TruncateAt.END);
    b.addView(tier, U.lpm(-1, -2, 10));
    b.setOnClickListener(v -> a.push(new DetailScreen(r[0], null))); U.press(b);
    return b;
  }
}
