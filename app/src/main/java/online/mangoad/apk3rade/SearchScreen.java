package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.text.*;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.util.*;

final class SearchScreen extends Screen {
  EditText et; LinearLayout body; View cancel, clearX; FrameLayout ring; LinearLayout field;
  Handler h = new Handler(Looper.getMainLooper()); Runnable pending; int seq;
  List<AppItem> results = new ArrayList<>(), latest = new ArrayList<>(); String query = "", catFilter = ""; int sortMode = 0; boolean searching;
  static final String[] SORT = {"الأنسب", "الأحدث", "الاسم"};
  final Runnable lis = () -> { if (!query.isEmpty() && !results.isEmpty()) showResults(); };
  @Override boolean top() { return true; }
  @Override View create() {
    Context c = a;
    LinearLayout col = U.col(c);
    LinearLayout top = U.row(c); top.setPadding(T.dp(c, 16), T.dp(c, 8), T.dp(c, 16), T.dp(c, 8));
    ring = new FrameLayout(c); ring.setPadding(T.dp(c, 3), T.dp(c, 3), T.dp(c, 3), T.dp(c, 3));
    field = U.row(c); field.setPadding(T.dp(c, 14), 0, T.dp(c, 6), 0); field.setBackground(U.bg(c, T.surface, 14, T.line));
    field.addView(U.icon(c, R.drawable.ic_search, T.muted, 20));
    et = new EditText(c); et.setHint("ابحث عن تطبيق أو لعبة"); et.setHintTextColor(T.muted); et.setTextColor(T.text); et.setTextSize(15); et.setTypeface(T.face(400));
    et.setBackground(null); et.setSingleLine(true); et.setImeOptions(EditorInfo.IME_ACTION_SEARCH); et.setTextDirection(View.TEXT_DIRECTION_ANY_RTL); et.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
    et.setPadding(T.dp(c, 10), 0, T.dp(c, 10), 0); et.setIncludeFontPadding(false);
    field.addView(et, new LinearLayout.LayoutParams(0, T.dp(c, 48), 1));
    clearX = U.iconBtn(c, R.drawable.ic_close, T.muted, 16, v -> { et.setText(""); }); clearX.setVisibility(View.GONE); field.addView(clearX, new LinearLayout.LayoutParams(T.dp(c, 40), T.dp(c, 40)));
    ring.addView(field, new FrameLayout.LayoutParams(-1, T.dp(c, 48)));
    top.addView(ring, new LinearLayout.LayoutParams(0, -2, 1));
    TextView cn = U.tv(c, "إلغاء", 14, T.link, 600); cn.setPadding(T.dp(c, 12), T.dp(c, 14), T.dp(c, 4), T.dp(c, 14)); cn.setOnClickListener(v -> { et.setText(""); et.clearFocus(); hideKb(); a.tab(0); });
    cancel = cn; cancel.setVisibility(View.GONE); top.addView(cancel);
    col.addView(top);
    ScrollView sv = new ScrollView(c); sv.setFillViewport(true); sv.setClipToPadding(false);
    body = U.col(c); body.setPadding(0, 0, 0, T.dp(c, 24)); sv.addView(body);
    col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    et.setOnFocusChangeListener((v, f) -> focusStyle(f));
    et.addTextChangedListener(new TextWatcher() {
      public void beforeTextChanged(CharSequence s, int a, int b, int d) { }
      public void onTextChanged(CharSequence s, int a, int b, int d) { }
      public void afterTextChanged(Editable e) { String q = e.toString().trim(); clearX.setVisibility(e.length() > 0 ? View.VISIBLE : View.GONE); cancel.setVisibility(e.length() > 0 || et.hasFocus() ? View.VISIBLE : View.GONE); schedule(q); }
    });
    et.setOnEditorActionListener((v, id, ev) -> { String q = et.getText().toString().trim(); Fav.addHistory(a, q); run(q); hideKb(); return true; });
    loadLatest(); showIdle();
    return col;
  }
  void focusStyle(boolean f) {
    ring.setBackground(f ? U.bg(a, T.tint, 17, 0) : null); field.setBackground(U.bg(a, T.surface, 14, f ? T.primary : T.line));
    cancel.setVisibility(f || et.getText().length() > 0 ? View.VISIBLE : View.GONE);
  }
  void loadLatest() {
    Net.swr(Api.uList(1, "", "new"), new Net.Swr() {
      public void data(String j, boolean cached) { try { latest = Api.apps(j); if (query.isEmpty()) showIdle(); else if (!results.isEmpty()) showResults(); } catch (Exception e) { android.util.Log.w("EBEK", "latest", e); } }
      public void fail(String e, boolean had) { }
    });
  }
  LinearLayout.LayoutParams side() { LinearLayout.LayoutParams p = U.lp(-1, -2); p.setMargins(T.dp(a, 16), 0, T.dp(a, 16), 0); return p; }
  void showIdle() {
    body.removeAllViews();
    List<String> hist = Fav.history(a);
    if (!hist.isEmpty()) {
      body.addView(U.section(a, "عمليات بحث سابقة", "مسح", 0, v -> { Fav.clearHistory(a); showIdle(); }), padded());
      for (String q : hist) {
        LinearLayout r = U.row(a); r.setMinimumHeight(T.dp(a, 52)); r.setPadding(T.dp(a, 16), 0, T.dp(a, 4), 0);
        r.addView(U.icon(a, R.drawable.ic_clock, T.muted, 20));
        TextView t = U.tv(a, q, 16, T.text, 400, 22); t.setPadding(T.dp(a, 12), 0, T.dp(a, 12), 0); t.setSingleLine(true); t.setEllipsize(TextUtils.TruncateAt.END); r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        r.addView(U.iconBtn(a, R.drawable.ic_close, T.muted, 16, v -> { Fav.removeHistory(a, q); showIdle(); }));
        r.setOnClickListener(v -> { et.setText(q); et.setSelection(q.length()); Fav.addHistory(a, q); hideKb(); run(q); }); U.press(r);
        body.addView(r);
      }
    }
    if (!latest.isEmpty()) {
      body.addView(U.section(a, "اكتشف", null, 0, null), paddedTop(16));
      LinearLayout g = U.row(a); g.setPadding(T.dp(a, 16), T.dp(a, 4), T.dp(a, 16), 0);
      for (int i = 0; i < Math.min(4, latest.size()); i++) {
        AppItem it = latest.get(i); LinearLayout cell = U.col(a); cell.setGravity(Gravity.CENTER_HORIZONTAL);
        ImageView ic = Cards.iconView(a, 72); Net.image(ic, it.icon, 200); cell.addView(ic, new LinearLayout.LayoutParams(T.dp(a, 72), T.dp(a, 72)));
        TextView n = U.tv(a, it.name, 12, T.text, 500, 16); n.setMaxLines(2); n.setEllipsize(TextUtils.TruncateAt.END); n.setGravity(Gravity.CENTER_HORIZONTAL); n.setTextAlignment(View.TEXT_ALIGNMENT_CENTER); cell.addView(n, U.lpm(T.dp(a, 76), -2, 8));
        cell.setOnClickListener(v -> a.push(new DetailScreen(it.slug, it))); U.press(cell);
        g.addView(cell, new LinearLayout.LayoutParams(0, -2, 1));
      }
      body.addView(g);
    }
    if (hist.isEmpty() && latest.isEmpty()) body.addView(U.state(a, R.drawable.ic_search, false, "ابحث في المتجر", "اكتب اسم التطبيق وستظهر النتائج أثناء الكتابة.", null, null, null, null));
  }
  LinearLayout.LayoutParams padded() { return paddedTop(0); }
  LinearLayout.LayoutParams paddedTop(int top) { LinearLayout.LayoutParams p = U.lp(-1, -2); p.setMargins(T.dp(a, 16), T.dp(a, top), T.dp(a, 16), 0); return p; }
  void hideKb() { try { ((InputMethodManager) a.getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(et.getWindowToken(), 0); } catch (Throwable t) { } }
  void schedule(String q) {
    if (pending != null) h.removeCallbacks(pending);
    if (q.isEmpty()) { seq++; query = ""; results = new ArrayList<>(); showIdle(); return; }
    pending = () -> run(q); h.postDelayed(pending, 250);
  }
  void run(String q) {
    if (q.isEmpty()) return;
    final int my = ++seq; query = q; catFilter = ""; sortMode = 0;
    Net.swr(Api.uSearch(q), new Net.Swr() {
      public void data(String j, boolean cached) {
        if (my != seq) return;
        try { results = Api.apps(j); showResults(); for (AppItem it : results) Net.prefetch(it.icon, 160); }
        catch (Exception e) { showError(q); }
      }
      public void fail(String e, boolean had) { if (my != seq || had) return; showError(q); }
    });
  }
  void showError(String q) { body.removeAllViews(); body.addView(U.errorView(a, "لا يوجد اتصال بالإنترنت", () -> run(q))); }
  List<AppItem> filtered() {
    List<AppItem> l = new ArrayList<>(); for (AppItem it : results) if (catFilter.isEmpty() || catFilter.equals(it.cat)) l.add(it);
    if (sortMode == 1) Collections.sort(l, (x, y) -> y.updated.compareTo(x.updated)); else if (sortMode == 2) Collections.sort(l, (x, y) -> x.name.compareTo(y.name));
    return l;
  }
  void showResults() {
    body.removeAllViews();
    if (results.isEmpty()) {
      body.addView(U.state(a, R.drawable.ic_search, false, "لا توجد نتائج لـ \"" + query + "\"", "تأكد من الكتابة أو جرّب كلمة أخرى.", "مسح البحث", () -> { et.setText(""); et.requestFocus(); }, null, null));
      return;
    }
    List<AppItem> l = filtered(); int n = l.size();
    String cnt = n == 0 ? "لا توجد نتائج" : n == 1 ? "نتيجة واحدة" : n == 2 ? "نتيجتان" : n <= 10 ? n + " نتائج" : n + " نتيجة";
    TextView ct = U.caption(a, cnt); body.addView(ct, paddedTop(4));
    HorizontalScrollView hs = new HorizontalScrollView(a); hs.setHorizontalScrollBarEnabled(false); LinearLayout cr = U.row(a); cr.setPadding(T.dp(a, 16), T.dp(a, 8), T.dp(a, 16), T.dp(a, 8)); hs.addView(cr);
    LinearLayout sc = U.row(a); sc.setPadding(T.dp(a, 14), 0, T.dp(a, 14), 0); sc.setBackground(U.bg(a, T.surface, 999, T.line));
    sc.addView(U.tvc(a, SORT[sortMode], 14, T.text, 500)); sc.addView(U.hspace(a, 6)); sc.addView(U.icon(a, R.drawable.ic_sort, T.text, 16));
    sc.setOnClickListener(v -> { sortMode = (sortMode + 1) % 3; showResults(); }); U.press(sc);
    LinearLayout.LayoutParams scp = U.lp(-2, T.dp(a, 36)); scp.setMarginEnd(T.dp(a, 8)); cr.addView(sc, scp);
    LinkedHashSet<String> cats = new LinkedHashSet<>(); for (AppItem it : results) if (!it.cat.isEmpty()) cats.add(it.cat);
    for (String c : cats) { TextView ch = U.chip(a, c, c.equals(catFilter), v -> { catFilter = c.equals(catFilter) ? "" : c; showResults(); }); LinearLayout.LayoutParams p = U.lp(-2, T.dp(a, 36)); p.setMarginEnd(T.dp(a, 8)); cr.addView(ch, p); }
    body.addView(hs, U.lp(-1, -2));
    for (AppItem it : l) { Cards.Row r = new Cards.Row(a); r.bind(a, it); body.addView(r, U.lp(-1, -2)); }
    List<AppItem> more = new ArrayList<>(); Set<String> have = new HashSet<>(); for (AppItem it : results) have.add(it.slug);
    for (AppItem it : latest) if (!have.contains(it.slug) && more.size() < 3) more.add(it);
    if (!more.isEmpty()) {
      body.addView(U.section(a, "قد يعجبك أيضاً", null, 0, null), paddedTop(12));
      for (AppItem it : more) { Cards.Row r = new Cards.Row(a); r.bind(a, it); body.addView(r, U.lp(-1, -2)); }
    }
  }
  @Override void onShow() {
    Dl.listeners.add(lis);
    if (et != null && query.isEmpty()) { et.requestFocus(); try { ((InputMethodManager) a.getSystemService(Context.INPUT_METHOD_SERVICE)).showSoftInput(et, 0); } catch (Throwable t) { } showIdle(); }
  }
  @Override void onHide() { Dl.listeners.remove(lis); if (et != null) hideKb(); }
}
