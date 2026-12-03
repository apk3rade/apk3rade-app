package online.mangoad.apk3rade;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.text.*;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import androidx.recyclerview.widget.*;
import java.util.*;

final class SearchScreen extends Screen {
  EditText et; RecyclerView rv; Adp adp; Handler h = new Handler(Looper.getMainLooper()); Runnable pending; int seq;
  @Override boolean top() { return true; }
  @Override View create() {
    Context c = a;
    LinearLayout col = U.col(c); col.setPadding(T.dp(c, T.S4), T.dp(c, T.S2), T.dp(c, T.S4), 0);
    LinearLayout sb = U.row(c); sb.setPadding(T.dp(c, 14), 0, T.dp(c, 14), 0); sb.setBackground(U.bg(c, T.surface, T.RADIUS, T.line));
    sb.addView(U.icon(c, R.drawable.ic_search, T.sub, 20));
    et = new EditText(c); et.setHint("ابحث في المتجر"); et.setHintTextColor(T.sub); et.setTextColor(T.text); et.setTextSize(T.BODY + 1);
    et.setBackground(null); et.setSingleLine(true); et.setImeOptions(EditorInfo.IME_ACTION_SEARCH); et.setTextDirection(View.TEXT_DIRECTION_ANY_RTL);
    et.setPadding(T.dp(c, 10), T.dp(c, 14), T.dp(c, 10), T.dp(c, 14));
    sb.addView(et, new LinearLayout.LayoutParams(0, -2, 1));
    col.addView(sb, Cards.gapLp(c));
    rv = new RecyclerView(c); rv.setClipToPadding(false); rv.setPadding(0, 0, 0, T.dp(c, T.S5));
    int cols = Cards.columns(c); GridLayoutManager gm = new GridLayoutManager(c, cols);
    gm.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() { @Override public int getSpanSize(int p) { return adp.items.get(p) instanceof AppItem ? 1 : cols; } });
    rv.setLayoutManager(gm);
    adp = new Adp() {
      int type(Object o) { return o instanceof AppItem ? 1 : o instanceof String[] ? 3 : 2; }
      View make(int t) {
        if (t == 1) { Cards.Row r = new Cards.Row(a); r.setLayoutParams(Cards.rowLp(a)); return r; }
        FrameLayout f = new FrameLayout(a); f.setLayoutParams(new RecyclerView.LayoutParams(-1, -2)); return f;
      }
      void bind(View v, Object o, int t) {
        if (t == 1) { ((Cards.Row) v).bind(a, (AppItem) o); return; }
        FrameLayout f = (FrameLayout) v; f.removeAllViews();
        if (t == 3) { String[] x = (String[]) o; f.addView(x[0].equals("err") ? U.errorView(a, "تعذر البحث الآن", () -> run(et.getText().toString().trim())) : msg(x[1])); }
        else f.addView(chip((String) o));
      }
    };
    rv.setAdapter(adp);
    col.addView(rv, new LinearLayout.LayoutParams(-1, 0, 1));
    et.addTextChangedListener(new TextWatcher() {
      public void beforeTextChanged(CharSequence s, int a, int b, int d) { }
      public void onTextChanged(CharSequence s, int a, int b, int d) { }
      public void afterTextChanged(Editable e) { schedule(e.toString().trim()); }
    });
    et.setOnEditorActionListener((v, id, ev) -> { String q = et.getText().toString().trim(); Fav.addHistory(a, q); run(q); return true; });
    showHistory();
    return col;
  }
  View msg(String s) { TextView t = U.tv(a, s, T.BODY, T.sub, false); t.setGravity(Gravity.CENTER); t.setPadding(T.dp(a, T.S4), T.dp(a, 40), T.dp(a, T.S4), 0); return t; }
  View chip(String q) {
    LinearLayout r = U.row(a); r.setPadding(T.dp(a, T.S3), T.dp(a, T.S3), T.dp(a, T.S3), T.dp(a, T.S3));
    r.addView(U.icon(a, R.drawable.ic_search, T.sub, 18)); TextView t = U.tv(a, "   " + q, T.BODY, T.text, false); r.addView(t);
    r.setOnClickListener(v -> { et.setText(q); et.setSelection(q.length()); });
    return r;
  }
  void showHistory() {
    List<Object> l = new ArrayList<>(Fav.history(a));
    if (l.isEmpty()) l.add(new String[]{"hint", "اكتب اسم التطبيق وستظهر النتائج أثناء الكتابة"});
    adp.set(l);
  }
  void schedule(String q) {
    if (pending != null) h.removeCallbacks(pending);
    if (q.isEmpty()) { seq++; showHistory(); return; }
    pending = () -> run(q); h.postDelayed(pending, 220);
  }
  void run(String q) {
    if (q.isEmpty()) return;
    final int my = ++seq;
    Net.swr(Api.uSearch(q), new Net.Swr() {
      public void data(String j, boolean cached) {
        if (my != seq) return;
        try {
          List<Object> l = new ArrayList<>();
          for (String s : Fav.history(a)) if (s.startsWith(q) && !s.equals(q)) l.add(s); // suggestions from history
          List<AppItem> r = Api.apps(j); l.addAll(r);
          if (r.isEmpty()) l.add(new String[]{"hint", "لا توجد نتائج لـ «" + q + "»"});
          adp.set(l); for (AppItem it : r) Net.prefetch(it.icon, 160);
        } catch (Exception e) { adp.set(Arrays.asList((Object) new String[]{"err", ""})); }
      }
      public void fail(String e, boolean had) { if (my != seq || had) return; adp.set(Arrays.asList((Object) new String[]{"err", ""})); }
    });
  }
  @Override void onShow() { if (et != null) { et.requestFocus(); ((InputMethodManager) a.getSystemService(Context.INPUT_METHOD_SERVICE)).showSoftInput(et, 0); showHistoryIfEmpty(); } }
  void showHistoryIfEmpty() { if (et.getText().toString().trim().isEmpty()) showHistory(); }
  @Override void onHide() { if (et != null) ((InputMethodManager) a.getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(et.getWindowToken(), 0); }
}
