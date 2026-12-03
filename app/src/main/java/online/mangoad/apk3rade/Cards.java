package online.mangoad.apk3rade;

import android.content.Context;
import android.graphics.Outline;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.*;
import androidx.recyclerview.widget.RecyclerView;
import java.util.*;

final class Cards {
  static void round(View v, int radiusDp) {
    final int r = T.dp(v.getContext(), radiusDp);
    v.setClipToOutline(true);
    v.setOutlineProvider(new ViewOutlineProvider() { @Override public void getOutline(View x, Outline o) { o.setRoundRect(0, 0, x.getWidth(), x.getHeight(), r); } });
  }
  static ImageView iconView(Context c, int sizeDp, int radiusDp) {
    ImageView ic = new ImageView(c); ic.setScaleType(ImageView.ScaleType.CENTER_CROP);
    ic.setBackground(U.bg(c, T.chip, radiusDp, 0)); round(ic, radiusDp);
    ic.setLayoutParams(new ViewGroup.LayoutParams(T.dp(c, sizeDp), T.dp(c, sizeDp)));
    return ic;
  }
  /** Fixed-size row: no layout jump while images load. */
  static final class Row extends LinearLayout {
    ImageView ic, heart; TextView name, meta; AppItem item;
    Row(MainActivity a) {
      super(a); setOrientation(HORIZONTAL); setGravity(android.view.Gravity.CENTER_VERTICAL);
      int p = T.dp(a, T.S3); setPadding(p, p, p, p); setBackground(U.bg(a, T.surface, T.RADIUS, T.line));
      ic = iconView(a, 60, 14); addView(ic, new LayoutParams(T.dp(a, 60), T.dp(a, 60)));
      LinearLayout m = U.col(a); m.setPadding(p, 0, p, 0);
      name = U.tv(a, "", T.BODY + 1, T.text, true); name.setSingleLine(true); name.setEllipsize(android.text.TextUtils.TruncateAt.END);
      meta = U.tv(a, "", T.SMALL, T.sub, false); meta.setSingleLine(true);
      m.addView(name); m.addView(U.space(a, T.S1)); m.addView(meta);
      addView(m, new LayoutParams(0, -2, 1));
      heart = new ImageView(a); int hp = T.dp(a, 8); heart.setPadding(hp, hp, hp, hp);
      addView(heart, new LayoutParams(T.dp(a, 40), T.dp(a, 40)));
      setOnClickListener(v -> { if (item != null) a.push(new DetailScreen(item.slug, item)); });
      heart.setOnClickListener(v -> { if (item != null) { Fav.toggle(a, item); bindHeart(a); } });
    }
    void bindHeart(MainActivity a) { boolean f = Fav.is(a, item.slug); heart.setImageResource(f ? R.drawable.ic_heart_fill : R.drawable.ic_heart); heart.setColorFilter(f ? 0xFFE5534B : T.sub); }
    void bind(MainActivity a, AppItem it) {
      item = it; name.setText(it.name);
      meta.setText((it.cat.isEmpty() ? "" : it.cat + "  ·  ") + it.version + (it.size.isEmpty() ? "" : "  ·  " + it.size));
      Net.image(ic, it.icon, 160); bindHeart(a);
    }
  }
  static RecyclerView.LayoutParams rowLp(Context c) { RecyclerView.LayoutParams p = new RecyclerView.LayoutParams(-1, -2); int m = T.dp(c, 5); p.setMargins(0, m, 0, m); return p; }
  static LinearLayout.LayoutParams gapLp(Context c) { LinearLayout.LayoutParams p = U.lp(-1, -2); p.bottomMargin = T.dp(c, T.S3); return p; }
  static int columns(Context c) { float w = Math.min(T.MAXW, c.getResources().getDisplayMetrics().widthPixels / c.getResources().getDisplayMetrics().density); return w >= 900 ? 3 : w >= 600 ? 2 : 1; }
}
