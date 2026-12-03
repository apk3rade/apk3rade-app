package online.mangoad.apk3rade;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.recyclerview.widget.*;
import java.util.*;

final class HomeScreen extends Screen {
  RecyclerView rv; Adp adp; LinearLayout header, chips, featured, updateBox; String cat = "", sort = "new"; int page = 1; boolean loading, done; int gen;
  TextView sNew, sPop; final List<AppItem> apps = new ArrayList<>(); final TreeMap<Integer, List<AppItem>> pages = new TreeMap<>(); Object state; // state: null | "loading" | "empty" | error String[]
  static final Object HEADER = new Object();

  @Override boolean top() { return true; }
  @Override View create() {
    Context c = a;
    header = U.col(c); header.setPadding(0, T.dp(c, T.S2), 0, T.dp(c, T.S2));
    updateBox = U.col(c); header.addView(updateBox);
    LinearLayout sb = U.row(c); sb.setPadding(T.dp(c, 14), T.dp(c, 13), T.dp(c, 14), T.dp(c, 13)); sb.setBackground(U.bg(c, T.surface, T.RADIUS, T.line));
    sb.addView(U.icon(c, R.drawable.ic_search, T.sub, 20)); sb.addView(U.tv(c, "  ابحث في المتجر...", T.BODY, T.sub, false)); sb.setOnClickListener(v -> a.tab(1));
    header.addView(sb, Cards.gapLp(c));
    featured = U.row(c); HorizontalScrollView fs = new HorizontalScrollView(c); fs.setHorizontalScrollBarEnabled(false); fs.addView(featured); fs.setVisibility(View.GONE); fs.setTag("fs");
    header.addView(fs, Cards.gapLp(c));
    chips = U.row(c); HorizontalScrollView hs = new HorizontalScrollView(c); hs.setHorizontalScrollBarEnabled(false); hs.addView(chips); header.addView(hs, Cards.gapLp(c));
    LinearLayout so = U.row(c);
    sNew = U.tv(c, "الأحدث", T.BODY, T.text, true); sPop = U.tv(c, "الأكثر تحميلاً", T.BODY, T.sub, true); sNew.setPadding(0, 0, T.dp(c, T.S5), 0);
    sNew.setOnClickListener(v -> setSort("new")); sPop.setOnClickListener(v -> setSort("popular")); so.addView(sNew); so.addView(sPop);
    header.addView(so);
    rv = new RecyclerView(c); rv.setClipToPadding(false); rv.setPadding(T.dp(c, T.S4), 0, T.dp(c, T.S4), T.dp(c, T.S5));
    int cols = Cards.columns(c); GridLayoutManager gm = new GridLayoutManager(c, cols);
    gm.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() { @Override public int getSpanSize(int p) { return adp.items.get(p) instanceof AppItem ? 1 : cols; } });
    rv.setLayoutManager(gm); rv.setItemViewCacheSize(12);
    adp = new Adp() {
      int type(Object o) { return o == HEADER ? 0 : o instanceof AppItem ? 1 : 2; }
      View make(int t) {
        if (t == 0) { if (header.getParent() != null) ((ViewGroup) header.getParent()).removeView(header); return header; }
        if (t == 1) { Cards.Row r = new Cards.Row(a); r.setLayoutParams(Cards.rowLp(a)); return r; }
        FrameLayout f = new FrameLayout(a); f.setLayoutParams(new RecyclerView.LayoutParams(-1, -2)); return f;
      }
      void bind(View v, Object o, int t) {
        if (t == 1) ((Cards.Row) v).bind(a, (AppItem) o);
        else if (t == 2) { FrameLayout f = (FrameLayout) v; f.removeAllViews(); f.addView(stateView(o)); }
      }
    };
    rv.setAdapter(adp);
    rv.addOnScrollListener(new RecyclerView.OnScrollListener() {
      @Override public void onScrolled(RecyclerView r, int dx, int dy) {
        if (dy > 0 && !loading && !done && gm.findLastVisibleItemPosition() >= adp.getItemCount() - 6) more();
      }
    });
    FrameLayout root = new FrameLayout(c); root.addView(rv);
    loadCats(); reload(); checkSelfUpdate();
    return root;
  }
  View stateView(Object o) {
    if (o instanceof String[]) return U.errorView(a, ((String[]) o)[0], () -> reload());
    if ("loading".equals(o)) { ProgressBar pb = new ProgressBar(a); pb.setPadding(0, T.dp(a, T.S5), 0, T.dp(a, T.S5)); return pb; }
    TextView t = U.tv(a, "لا توجد تطبيقات هنا بعد", T.BODY, T.sub, false); t.setGravity(Gravity.CENTER); t.setPadding(0, T.dp(a, 40), 0, 0); return t;
  }
  void render() {
    List<Object> l = new ArrayList<>(); l.add(HEADER); l.addAll(apps); if (state != null) l.add(state); adp.set(l);
  }
  void setSort(String s) { sort = s; sNew.setTextColor(s.equals("new") ? T.text : T.sub); sPop.setTextColor(s.equals("popular") ? T.text : T.sub); reload(); }
  void loadCats() {
    Net.swr(Api.uCats(), new Net.Swr() {
      public void data(String j, boolean cached) { try { List<String> l = Api.cats(j); chips.removeAllViews(); addChip("الكل", ""); for (String s : l) addChip(s, s); } catch (Exception e) { } }
      public void fail(String e, boolean had) { }
    });
  }
  void addChip(String label, String value) {
    Context c = a; boolean on = cat.equals(value);
    TextView t = U.tv(c, label, T.SMALL + 0.5f, on ? T.onAccent : T.accentText, true);
    t.setPadding(T.dp(c, T.S4), T.dp(c, 9), T.dp(c, T.S4), T.dp(c, 9)); t.setBackground(U.bg(c, on ? T.accent : T.chip, 20, 0));
    LinearLayout.LayoutParams p = U.lp(-2, -2); p.setMarginEnd(T.dp(c, T.S2));
    t.setOnClickListener(v -> { cat = value; for (int i = 0; i < chips.getChildCount(); i++) { TextView x = (TextView) chips.getChildAt(i); boolean o = x.getText().toString().equals(label); x.setTextColor(o ? T.onAccent : T.accentText); x.setBackground(U.bg(c, o ? T.accent : T.chip, 20, 0)); } reload(); });
    chips.addView(t, p);
  }
  void reload() { gen++; page = 1; done = false; loading = false; apps.clear(); pages.clear(); state = "loading"; render(); more(); }
  void more() {
    if (loading) return; loading = true; final int pg = page, g = gen;
    Net.swr(Api.uList(pg, cat, sort), new Net.Swr() {
      public void data(String j, boolean cached) {
        if (g != gen) return;
        try {
          List<AppItem> l = Api.apps(j); loading = false; state = null;
          pages.put(pg, l); apps.clear(); for (List<AppItem> p : pages.values()) apps.addAll(p);
          if (pg == 1) fillFeatured(l);
          if (l.isEmpty() || !new org.json.JSONObject(j).optBoolean("has_more", true)) done = true; else if (page == pg) page = pg + 1;
          if (apps.isEmpty()) state = "empty";
          render(); for (AppItem it : l) Net.prefetch(it.icon, 160);
        } catch (Exception e) { loading = false; if (pages.isEmpty()) { state = new String[]{"تعذر قراءة البيانات"}; render(); } }
      }
      public void fail(String e, boolean had) { loading = false; if (g != gen || had) return; if (pg == 1) { state = new String[]{"تعذر تحميل التطبيقات"}; render(); } }
    });
  }
  void fillFeatured(List<AppItem> l) {
    View fs = header.findViewWithTag("fs"); featured.removeAllViews();
    if (!sort.equals("new") || !cat.isEmpty() || l.size() < 3) { fs.setVisibility(View.GONE); return; }
    fs.setVisibility(View.VISIBLE);
    for (int i = 0; i < Math.min(6, l.size()); i++) {
      AppItem it = l.get(i); LinearLayout b = U.col(a); b.setGravity(Gravity.CENTER_HORIZONTAL); b.setPadding(T.dp(a, T.S3), T.dp(a, T.S3), T.dp(a, T.S3), T.dp(a, T.S3)); b.setBackground(U.bg(a, T.surface, T.RADIUS, T.line));
      ImageView ic = Cards.iconView(a, 72, 18); Net.image(ic, it.icon, 200); b.addView(ic, new LinearLayout.LayoutParams(T.dp(a, 72), T.dp(a, 72)));
      TextView n = U.tv(a, it.name, T.SMALL, T.text, true); n.setSingleLine(true); n.setEllipsize(android.text.TextUtils.TruncateAt.END); n.setGravity(Gravity.CENTER); n.setPadding(0, T.dp(a, T.S2), 0, 0); b.addView(n, new LinearLayout.LayoutParams(T.dp(a, 84), -2));
      b.setOnClickListener(v -> a.push(new DetailScreen(it.slug, it)));
      LinearLayout.LayoutParams p = U.lp(-2, -2); p.setMarginEnd(T.dp(a, T.S2)); featured.addView(b, p);
    }
  }
  void checkSelfUpdate() {
    final String own = a.getPackageName();
    Net.async(() -> { String u = Api.uUpdates(Arrays.asList(own)); return Api.apps(Api.MOCK ? Api.mock(u) : Net.getString(u)); }, new Net.Cb<List<AppItem>>() {
      public void ok(List<AppItem> l) {
        updateBox.removeAllViews();
        for (AppItem it : l) {
          if (!own.equals(it.pkg) || !Dl.newer(it.version, BuildConfigInfo.version(a))) continue;
          LinearLayout b = U.row(a); b.setPadding(T.dp(a, T.S4), T.dp(a, T.S3), T.dp(a, T.S4), T.dp(a, T.S3)); b.setBackground(U.bg(a, T.accent, T.RADIUS, 0));
          b.addView(U.tv(a, "يتوفر إصدار جديد من التطبيق: " + it.version, T.SMALL + 0.5f, T.onAccent, true), new LinearLayout.LayoutParams(0, -2, 1));
          b.addView(U.tv(a, "تحديث", T.SMALL + 0.5f, T.onAccent, true));
          b.setOnClickListener(x -> a.push(new DetailScreen(it.slug, it)));
          updateBox.addView(b, Cards.gapLp(a));
        }
      }
      public void fail(String e) { }
    });
  }
}
