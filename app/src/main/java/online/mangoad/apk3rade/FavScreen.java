package online.mangoad.apk3rade;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import androidx.recyclerview.widget.*;
import java.util.*;

final class FavScreen extends Screen {
  RecyclerView rv; Adp adp; FrameLayout root;
  @Override boolean top() { return true; }
  @Override View create() {
    root = new FrameLayout(a);
    rv = new RecyclerView(a); rv.setClipToPadding(false); rv.setPadding(T.dp(a, T.S4), T.dp(a, T.S2), T.dp(a, T.S4), T.dp(a, T.S5));
    int cols = Cards.columns(a); rv.setLayoutManager(new GridLayoutManager(a, cols));
    adp = new Adp() {
      int type(Object o) { return 1; }
      View make(int t) { Cards.Row r = new Cards.Row(a); r.setLayoutParams(Cards.rowLp(a)); return r; }
      void bind(View v, Object o, int t) { ((Cards.Row) v).bind(a, (AppItem) o); }
    };
    rv.setAdapter(adp); root.addView(rv);
    return root;
  }
  @Override void onShow() {
    List<AppItem> l = Fav.all(a); adp.set(l);
    root.removeView(root.findViewWithTag("empty"));
    if (l.isEmpty()) {
      TextView t = U.tv(a, "لا توجد تطبيقات مفضلة بعد\nاضغط على القلب بجانب أي تطبيق لحفظه هنا", T.BODY, T.sub, false); t.setGravity(Gravity.CENTER); t.setLineSpacing(0, 1.4f); t.setTag("empty");
      root.addView(t, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));
    }
  }
}
