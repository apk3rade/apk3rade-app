package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.recyclerview.widget.*;
import java.util.*;

final class HomeScreen extends Screen {
  RecyclerView rv; Adp adp; LinearLayout header, chips, featured, updateBox; View banner; HorizontalScrollView fs, chipScroll, memScroll; TextView sortLbl;
  LinearLayout memRow;
  String cat = "", sort = "new"; int page = 1; boolean loading, done; int gen; int sortMode = 0;
  final List<AppItem> apps = new ArrayList<>(); final TreeMap<Integer, List<AppItem>> pages = new TreeMap<>(); Object state; // null | "loading" | "empty" | String[] error
  static final Object HEADER = new Object();
  static final String[] SORT_LABEL = {"الأحدث", "الأكثر تحميلاً", "الاسم"};
  final Runnable lis = () -> { if (adp != null) adp.notifyDataSetChanged(); };

  @Override boolean top() { return true; }
  @Override View create() {
    Context c = a;
    header = U.col(c);
    // top bar: wordmark at the start, bell at the end
    LinearLayout bar = U.row(c); bar.setPadding(T.dp(c, 16), T.dp(c, 4), T.dp(c, 16), T.dp(c, 4)); bar.setMinimumHeight(T.dp(c, 56));
    bar.addView(MainActivity.wordmark(c, 34, false)); bar.addView(new View(c), new LinearLayout.LayoutParams(0, 1, 1));
    FrameLayout bell = new FrameLayout(c); bell.setBackground(U.bg(c, T.surface, 14, T.line));
    bell.addView(U.icon(c, R.drawable.ic_bell, T.text, 22), new FrameLayout.LayoutParams(T.dp(c, 22), T.dp(c, 22), Gravity.CENTER));
    bell.setOnClickListener(v -> a.push(new NotifScreen())); U.press(bell); bar.addView(bell, new LinearLayout.LayoutParams(T.dp(c, 48), T.dp(c, 48)));
    header.addView(bar);
    updateBox = U.col(c); updateBox.setPadding(T.dp(c, 16), 0, T.dp(c, 16), 0); header.addView(updateBox);
    // search field
    LinearLayout sb = U.row(c); sb.setPadding(T.dp(c, 16), 0, T.dp(c, 16), 0); sb.setBackground(U.bg(c, T.surface, 14, T.line));
    sb.addView(U.tv(c, "ابحث عن تطبيق أو لعبة", 15, T.muted, 400, 24), new LinearLayout.LayoutParams(0, -2, 1)); sb.addView(U.icon(c, R.drawable.ic_search, T.muted, 20));
    sb.setOnClickListener(v -> a.tab(1)); U.press(sb);
    LinearLayout.LayoutParams sp = U.lp(-1, T.dp(c, 48)); sp.setMargins(T.dp(c, 16), T.dp(c, 8), T.dp(c, 16), T.dp(c, 12)); header.addView(sb, sp);
    // category chips
    chips = U.row(c); chips.setPadding(T.dp(c, 16), 0, T.dp(c, 16), 0);
    chipScroll = new HorizontalScrollView(c); chipScroll.setHorizontalScrollBarEnabled(false); chipScroll.setClipToPadding(false); chipScroll.addView(chips); header.addView(chipScroll, U.lp(-1, T.dp(c, 48)));
    // featured
    banner = AdSlot.create(a); header.addView(banner, U.lpm(-1, -2, 12));
    LinearLayout fh = U.section(c, "مختارات لك", null, 0, null); fh.setPadding(T.dp(c, 16), 0, T.dp(c, 16), 0); fh.setTag("fh"); header.addView(fh, U.lpm(-1, -2, 8));
    featured = U.row(c); featured.setPadding(T.dp(c, 16), 0, T.dp(c, 16), 0);
    fs = new HorizontalScrollView(c); fs.setHorizontalScrollBarEnabled(false); fs.addView(featured); header.addView(fs, U.lpm(-1, -2, 4));
    // member-only apps
    LinearLayout mh = U.section(c, "تطبيقات الأعضاء", "العضويات", 0, v -> a.push(new WebScreen("العضويات", Net.HOME + "ads.php")));
    mh.setPadding(T.dp(c, 16), 0, T.dp(c, 16), 0); mh.setTag("mh"); header.addView(mh, U.lpm(-1, -2, 12));
    memRow = U.row(c); memRow.setPadding(T.dp(c, 16), 0, T.dp(c, 16), 0);
    memScroll = new HorizontalScrollView(c); memScroll.setHorizontalScrollBarEnabled(false); memScroll.addView(memRow); header.addView(memScroll, U.lpm(-1, -2, 4));
    setMembersVisible(false);
    // latest + sort
    LinearLayout lh = U.section(c, "أحدث التطبيقات", SORT_LABEL[0], R.drawable.ic_sort, v -> cycleSort()); lh.setPadding(T.dp(c, 16), 0, T.dp(c, 16), 0); header.addView(lh, U.lpm(-1, -2, 12));
    sortLbl = (TextView) ((LinearLayout) lh.getChildAt(1)).getChildAt(2);
    setFeaturedVisible(false);

    rv = new RecyclerView(c); rv.setClipToPadding(false); rv.setPadding(0, 0, 0, T.dp(c, T.S5));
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
    loadCats(); reload(); loadMembers(); checkSelfUpdate();
    return root;
  }
  @Override void onShow() { Dl.listeners.add(lis); if (adp != null) adp.notifyDataSetChanged(); }
  @Override void onHide() { Dl.listeners.remove(lis); }
  void setFeaturedVisible(boolean on) { fs.setVisibility(on ? View.VISIBLE : View.GONE); View fh = header.findViewWithTag("fh"); if (fh != null) fh.setVisibility(on ? View.VISIBLE : View.GONE); }
  void setMembersVisible(boolean on) { if (memScroll == null) return; memScroll.setVisibility(on ? View.VISIBLE : View.GONE); View mh = header.findViewWithTag("mh"); if (mh != null) mh.setVisibility(on ? View.VISIBLE : View.GONE); }
  /** The store's own member-only row, so the app shows the same apps the site lists as members-only. */
  void loadMembers() {
    Net.swr(Net.HOME, new Net.Swr() {
      public void data(String j, boolean cached) { try { fillMembers(Store.parseMembers(j)); } catch (Exception e) { } }
      public void fail(String e, boolean had) { }
    });
  }
  void fillMembers(List<String[]> rows) {
    if (rows == null || rows.isEmpty() || memRow == null) { setMembersVisible(false); return; }
    memRow.removeAllViews();
    for (String[] r : rows) {
      View v = Cards.memberCard(a, r);
      LinearLayout.LayoutParams p = U.lp(T.dp(a, 250), -2); p.setMarginEnd(T.dp(a, 12)); memRow.addView(v, p);
    }
    setMembersVisible(true);
  }
  View stateView(Object o) {
    if (o instanceof String[]) return U.errorView(a, ((String[]) o)[0], () -> reload());
    if ("loading".equals(o)) return skeleton();
    return U.state(a, R.drawable.ic_search, false, "لا توجد تطبيقات هنا بعد", "جرّب تصنيفاً آخر.", null, null, null, null);
  }
  View skeleton() {
    LinearLayout l = U.col(a);
    for (int i = 0; i < 4; i++) {
      LinearLayout r = U.row(a); r.setPadding(T.dp(a, 16), T.dp(a, 10), T.dp(a, 16), T.dp(a, 10)); r.setMinimumHeight(T.dp(a, 88));
      View ic = new View(a); ic.setBackground(U.bg(a, T.elevated, 12, 0)); r.addView(ic, new LinearLayout.LayoutParams(T.dp(a, 56), T.dp(a, 56)));
      LinearLayout m = U.col(a); m.setPadding(T.dp(a, 12), 0, 0, 0);
      View n1 = new View(a); n1.setBackground(U.bg(a, T.elevated, 6, 0)); m.addView(n1, U.lp(T.dp(a, 150), T.dp(a, 14)));
      View n2 = new View(a); n2.setBackground(U.bg(a, T.elevated, 6, 0)); m.addView(n2, U.lpm(T.dp(a, 100), T.dp(a, 12), 10));
      r.addView(m); l.addView(r);
    }
    return l;
  }
  void render() {
    List<Object> l = new ArrayList<>(); l.add(HEADER); l.addAll(sorted()); if (state != null) l.add(state); adp.set(l);
  }
  List<AppItem> sorted() {
    if (sortMode != 2) return apps; List<AppItem> c = new ArrayList<>(apps); Collections.sort(c, (x, y) -> x.name.compareTo(y.name)); return c;
  }
  void cycleSort() {
    sortMode = (sortMode + 1) % 3; sortLbl.setText(SORT_LABEL[sortMode]); sort = sortMode == 1 ? "popular" : "new";
    if (sortMode == 2) render(); else reload();
  }
  void loadCats() {
    Net.swr(Api.uCats(), new Net.Swr() {
      public void data(String j, boolean cached) { try { List<String> l = Api.cats(j); chips.removeAllViews(); addChip("الكل", ""); for (String s : l) addChip(s, s); } catch (Exception e) { } }
      public void fail(String e, boolean had) { }
    });
  }
  void addChip(String label, String value) {
    Context c = a; boolean on = cat.equals(value);
    TextView t = U.chip(c, label, on, null);
    LinearLayout.LayoutParams p = U.lp(-2, T.dp(c, 36)); p.setMarginEnd(T.dp(c, T.S2)); p.topMargin = T.dp(c, 6);
    t.setOnClickListener(v -> { cat = value; for (int i = 0; i < chips.getChildCount(); i++) { TextView x = (TextView) chips.getChildAt(i); boolean o = x.getText().toString().equals(label); x.setTextColor(o ? T.onPrimary : T.text); x.setTypeface(T.face(o ? 600 : 500)); x.setBackground(U.bg(c, o ? T.primary : T.surface, 999, o ? 0 : T.line)); } reload(); });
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
          List<String[]> pm = new ArrayList<>();
          for (AppItem it : apps) if (it.premium) pm.add(new String[]{it.slug, it.name, it.minTier, it.sizeMb, it.icon});
          if (!pm.isEmpty()) fillMembers(pm);
        } catch (Exception e) { loading = false; if (pages.isEmpty()) { state = new String[]{"تعذر قراءة البيانات"}; render(); } }
      }
      public void fail(String e, boolean had) { loading = false; if (g != gen || had) return; if (pg == 1) { state = new String[]{"لا يوجد اتصال بالإنترنت"}; render(); } }
    });
  }
  void fillFeatured(List<AppItem> l) {
    featured.removeAllViews();
    if (sortMode != 0 || !cat.isEmpty() || l.size() < 3) { setFeaturedVisible(false); return; }
    setFeaturedVisible(true);
    for (int i = 0; i < Math.min(6, l.size()); i++) {
      View f = Cards.featured(a, l.get(i)); LinearLayout.LayoutParams p = U.lp(T.dp(a, 312), T.dp(a, 168)); p.setMarginEnd(T.dp(a, 12)); featured.addView(f, p);
    }
  }
  void checkSelfUpdate() {
    final String own = a.getPackageName();
    Net.async(() -> { String u = Api.uUpdates(Arrays.asList(own)); return Api.apps(Api.MOCK ? Api.mock(u) : Net.getString(u)); }, new Net.Cb<List<AppItem>>() {
      public void ok(List<AppItem> l) {
        updateBox.removeAllViews();
        for (AppItem it : l) {
          if (!own.equals(it.pkg) || !Dl.newer(it.version, BuildConfigInfo.version(a))) continue;
          LinearLayout b = U.row(a); b.setPadding(T.dp(a, 16), T.dp(a, 12), T.dp(a, 16), T.dp(a, 12)); b.setBackground(U.bg(a, T.tint, 16, T.line));
          b.addView(U.tv(a, "يتوفر إصدار جديد من إيبك عربي: " + it.version, 14, T.text, 600, 20), new LinearLayout.LayoutParams(0, -2, 1));
          b.addView(U.smallBtn(a, "تحديث", x -> a.push(new DetailScreen(it.slug, it))));
          updateBox.addView(b, Cards.gapLp(a));
        }
      }
      public void fail(String e) { }
    });
  }
}
