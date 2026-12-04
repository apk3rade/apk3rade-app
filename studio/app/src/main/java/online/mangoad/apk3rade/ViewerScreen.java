package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.recyclerview.widget.*;
import java.util.List;

/** Full-screen screenshot viewer: swipe between images, pinch and double-tap to zoom. */
final class ViewerScreen extends Screen {
  final List<String> urls; final int start;
  ViewerScreen(List<String> urls, int start) { this.urls = urls; this.start = start; }
  @Override View create() {
    title = "لقطات الشاشة";
    FrameLayout f = new FrameLayout(a); f.setBackgroundColor(0xFF000000);
    RecyclerView rv = new RecyclerView(a); LinearLayoutManager lm = new LinearLayoutManager(a, RecyclerView.HORIZONTAL, false); rv.setLayoutManager(lm);
    new PagerSnapHelper().attachToRecyclerView(rv);
    final TextView count = U.tv(a, "", 13, 0xFFFFFFFF, 600); count.setPadding(T.dp(a, 16), T.dp(a, 8), T.dp(a, 16), T.dp(a, 8)); count.setBackground(U.bg(a, 0x99000000, 999, 0));
    rv.setAdapter(new RecyclerView.Adapter<Adp.VH>() {
      public Adp.VH onCreateViewHolder(ViewGroup g, int t) {
        FrameLayout cell = new FrameLayout(a); cell.setLayoutParams(new RecyclerView.LayoutParams(-1, -1));
        ZoomImageView z = new ZoomImageView(a); cell.addView(z, new FrameLayout.LayoutParams(-1, -1));
        ProgressBar pb = new ProgressBar(a); cell.addView(pb, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER)); cell.setTag(pb);
        return new Adp.VH(cell);
      }
      public void onBindViewHolder(Adp.VH h, int p) {
        FrameLayout cell = (FrameLayout) h.itemView; ZoomImageView z = (ZoomImageView) cell.getChildAt(0); View pb = cell.getChildAt(1);
        final String u = Net.abs(urls.get(p)); z.setTag(u); z.setImageDrawable(null); pb.setVisibility(View.VISIBLE);
        Net.pool.execute(() -> {
          try { android.graphics.Bitmap bm = Net.load(u, 1600); Net.main.post(() -> { if (u.equals(z.getTag())) { z.setImageBitmap(bm); pb.setVisibility(View.GONE); } }); }
          catch (Throwable t) { Net.main.post(() -> pb.setVisibility(View.GONE)); }
        });
      }
      public int getItemCount() { return urls.size(); }
    });
    rv.scrollToPosition(start);
    rv.addOnScrollListener(new RecyclerView.OnScrollListener() { @Override public void onScrolled(RecyclerView r, int dx, int dy) { int p = lm.findFirstVisibleItemPosition(); if (p >= 0) count.setText((p + 1) + " / " + urls.size()); } });
    count.setText((start + 1) + " / " + urls.size());
    f.addView(rv, new FrameLayout.LayoutParams(-1, -1)); f.addView(count, new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
    ((FrameLayout.LayoutParams) count.getLayoutParams()).bottomMargin = T.dp(a, 24);
    FrameLayout x = U.iconBtn(a, R.drawable.ic_close, 0xFFFFFFFF, 24, vv -> a.pop()); x.setBackground(U.bg(a, 0x66000000, 999, 0)); FrameLayout.LayoutParams xp = new FrameLayout.LayoutParams(T.dp(a, 48), T.dp(a, 48), Gravity.TOP | Gravity.START); xp.setMargins(T.dp(a, 12), T.dp(a, 12), T.dp(a, 12), 0); f.addView(x, xp);
    return f;
  }
}
