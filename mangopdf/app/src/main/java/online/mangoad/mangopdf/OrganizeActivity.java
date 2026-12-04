package online.mangoad.mangopdf;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Page organiser: turn, delete, and move pages, then save the result as a new file. */
public class OrganizeActivity extends BaseActivity {
  public static final String EXTRA_FILE = "file", EXTRA_NAME = "name";

  private File src;
  private String name;
  private int[] order, rot;
  private boolean[] gone;
  private final Set<Integer> sel = new LinkedHashSet<>();
  private Adapter adapter;
  private TextView countLabel, moveHint;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    src = new File(getIntent().getStringExtra(EXTRA_FILE));
    name = getIntent().getStringExtra(EXTRA_NAME);
    build();
    job("جارٍ تحميل الصفحات…", () -> {
      Doc.Meta m = Doc.meta(src, null);
      return m;
    }, new Done() {
      @Override public void ok(Object v) {
        Doc.Meta m = (Doc.Meta) v;
        order = new int[m.pages];
        rot = new int[m.pages];
        gone = new boolean[m.pages];
        for (int i = 0; i < m.pages; i++) order[i] = i;
        adapter.notifyDataSetChanged();
        updateCount();
      }
      @Override public void fail(String msg) { error(msg); finish(); }
    });
  }

  private void build() {
    FrameLayout root = frame();
    LinearLayout page = Ui.col(this);
    TextView saveBtn = Ui.tv(this, "حفظ", 15, Theme.primary, 700);
    saveBtn.setPadding(Theme.dp(this, 12), Theme.dp(this, 8), Theme.dp(this, 12), Theme.dp(this, 8));
    saveBtn.setOnClickListener(v -> save());
    LinearLayout bar = Ui.appBar(this, "تنظيم الصفحات", () -> finish(), saveBtn);
    page.addView(bar);
    countLabel = Ui.caption(this, "");
    countLabel.setPadding(Theme.dp(this, 20), 0, Theme.dp(this, 20), Theme.dp(this, 8));
    page.addView(countLabel);

    RecyclerView rv = new RecyclerView(this);
    rv.setLayoutManager(new GridLayoutManager(this, Math.max(3, columns() + 1)));
    rv.setClipToPadding(false);
    rv.setPadding(Theme.dp(this, 14), 0, Theme.dp(this, 14), Theme.dp(this, 90));
    adapter = new Adapter();
    rv.setAdapter(adapter);
    page.addView(rv, new LinearLayout.LayoutParams(-1, 0, 1));
    // Touch arranging: press and hold a page, then drag it to its new place.
    new androidx.recyclerview.widget.ItemTouchHelper(new androidx.recyclerview.widget.ItemTouchHelper.SimpleCallback(
        androidx.recyclerview.widget.ItemTouchHelper.UP | androidx.recyclerview.widget.ItemTouchHelper.DOWN
            | androidx.recyclerview.widget.ItemTouchHelper.LEFT | androidx.recyclerview.widget.ItemTouchHelper.RIGHT, 0) {
      @Override public boolean onMove(@NonNull RecyclerView r, @NonNull RecyclerView.ViewHolder a, @NonNull RecyclerView.ViewHolder t) {
        int from = a.getBindingAdapterPosition(), to = t.getBindingAdapterPosition();
        if (from < 0 || to < 0 || order == null) return false;
        shift(from, to);
        adapter.notifyItemMoved(from, to);
        return true;
      }
      @Override public void onSwiped(@NonNull RecyclerView.ViewHolder v, int d) { }
      @Override public boolean isLongPressDragEnabled() { return true; }
      @Override public void onSelectedChanged(RecyclerView.ViewHolder v, int state) {
        super.onSelectedChanged(v, state);
        if (v != null && state == androidx.recyclerview.widget.ItemTouchHelper.ACTION_STATE_DRAG) {
          v.itemView.animate().scaleX(1.06f).scaleY(1.06f).setDuration(120).start();
          v.itemView.setElevation(Theme.dp(OrganizeActivity.this, 8));
        }
      }
      @Override public void clearView(@NonNull RecyclerView r, @NonNull RecyclerView.ViewHolder v) {
        super.clearView(r, v);
        v.itemView.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
        v.itemView.setElevation(0);
        adapter.notifyDataSetChanged();   // refresh page numbers and selection borders
        updateCount();
      }
    }).attachToRecyclerView(rv);

    root.addView(page, new FrameLayout.LayoutParams(-1, -1));

    LinearLayout actions = Ui.row(this);
    actions.setBackground(Ui.bg(this, Theme.surface, 18, Theme.line));
    actions.setPadding(Theme.dp(this, 6), Theme.dp(this, 6), Theme.dp(this, 6), Theme.dp(this, 6));
    actions.addView(action(R.drawable.ic_rotate_right, "تدوير", v -> rotate()));
    actions.addView(action(R.drawable.ic_delete, "حذف", v -> delete()));
    actions.addView(action(R.drawable.ic_arrow_back, "قدّم", v -> move(-1)));
    actions.addView(action(R.drawable.ic_arrow_forward, "أخّر", v -> move(1)));
    actions.addView(action(R.drawable.ic_select_all, "الكل", v -> selectAll()));
    FrameLayout.LayoutParams ap = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
    ap.bottomMargin = Theme.dp(this, 10);
    root.addView(actions, ap);

    watchInsets(root);
    setContentView(root);
  }

  private View action(int icon, String label, View.OnClickListener l) {
    LinearLayout c = Ui.col(this);
    c.setGravity(Gravity.CENTER);
    c.setPadding(Theme.dp(this, 10), Theme.dp(this, 6), Theme.dp(this, 10), Theme.dp(this, 6));
    c.addView(Ui.icon(this, icon, Theme.text, 20));
    TextView t = Ui.tv(this, label, 12f, Theme.muted, 500, 20);
    t.setSingleLine(true);
    t.setPadding(0, Theme.dp(this, 4), 0, 0);
    c.addView(t);
    c.setOnClickListener(l);
    Ui.press(c);
    return c;
  }

  @Override protected void onInsets(int top, int bottom) {
    if (rootView() != null) rootView().setPadding(0, top, 0, 0);
  }

  private View rootView() { return getWindow().getDecorView(); }

  private void updateCount() {
    int alive = 0;
    if (gone != null) for (boolean g : gone) if (!g) alive++;
    countLabel.setText(Arabic.pages(alive) + (sel.isEmpty() ? " · اضغط لتحديد صفحة، واضغط مطولًا واسحب لتغيير مكانها" : " · محدد " + Arabic.num(sel.size())));
  }

  private int[] selected() {
    List<Integer> l = new ArrayList<>(sel);
    int[] a = new int[l.size()];
    for (int i = 0; i < a.length; i++) a[i] = l.get(i);
    return a;
  }

  private void rotate() {
    if (order == null) return;
    int[] s = sel.isEmpty() ? new int[]{0} : selected();
    for (int i : s) rot[i] = (rot[i] + 90) % 360;
    adapter.notifyDataSetChanged();
    updateCount();
  }

  private void delete() {
    if (order == null) return;
    int[] s = sel.isEmpty() ? new int[]{0} : selected();
    int alive = 0;
    for (boolean g : gone) if (!g) alive++;
    if (alive - s.length < 1) { error("لا يمكن حذف كل الصفحات"); return; }
    for (int i : s) gone[i] = true;
    sel.clear();
    adapter.notifyDataSetChanged();
    updateCount();
  }

  /** Moves one page from index `from` to `to`, sliding the pages between; selection follows the page. */
  private void shift(int from, int to) {
    int o = order[from], r = rot[from];
    boolean g = gone[from];
    int step = to > from ? 1 : -1;
    for (int i = from; i != to; i += step) { order[i] = order[i + step]; rot[i] = rot[i + step]; gone[i] = gone[i + step]; }
    order[to] = o; rot[to] = r; gone[to] = g;
    Set<Integer> ns = new LinkedHashSet<>();
    for (int k : sel) {
      if (k == from) ns.add(to);
      else if (step > 0 && k > from && k <= to) ns.add(k - 1);
      else if (step < 0 && k < from && k >= to) ns.add(k + 1);
      else ns.add(k);
    }
    sel.clear(); sel.addAll(ns);
  }

  private void move(int dir) {
    if (order == null || sel.size() != 1) { Ui.toast(this, "حدّد صفحة واحدة للتحريك"); return; }
    int from = sel.iterator().next();
    int to = from + dir;
    if (to < 0 || to >= order.length) return;
    int o = order[from], r = rot[from];
    boolean g = gone[from];
    order[from] = order[to]; rot[from] = rot[to]; gone[from] = gone[to];
    order[to] = o; rot[to] = r; gone[to] = g;
    sel.clear();
    sel.add(to);
    adapter.notifyDataSetChanged();
    updateCount();
  }

  private void selectAll() {
    if (order == null) return;
    if (sel.size() == order.length) sel.clear();
    else for (int i = 0; i < order.length; i++) sel.add(i);
    adapter.notifyDataSetChanged();
    updateCount();
  }

  private void save() {
    if (order == null) return;
    List<Integer> keep = new ArrayList<>();
    List<Integer> r = new ArrayList<>();
    for (int i = 0; i < order.length; i++) if (!gone[i]) { keep.add(order[i]); r.add(rot[i]); }
    if (keep.isEmpty()) { error("لا توجد صفحات"); return; }
    final int[] ko = new int[keep.size()], kr = new int[keep.size()];
    for (int i = 0; i < ko.length; i++) { ko[i] = keep.get(i); kr[i] = r.get(i); }
    final File tmp = Files.temp(this, name);
    job("جارٍ حفظ النسخة…", () -> { Doc.keep(src, tmp, ko, kr, null); return tmp; }, () -> {
      String outName = name == null ? "mango.pdf" : name.replaceAll("(?i)\\.pdf$", "") + "-منظم.pdf";
      saveAs(tmp, outName, () -> {
        setResult(Activity.RESULT_OK, new Intent().putExtra(EXTRA_FILE, tmp.getAbsolutePath()).putExtra(EXTRA_NAME, outName));
        DoneSheet.show(this, tmp, outName, this::finish);
      });
    });
  }

  class Adapter extends RecyclerView.Adapter<Adapter.H> {
    class H extends RecyclerView.ViewHolder {
      FrameLayout cell;
      ImageView img;
      TextView num;
      View border;
      H(View v) { super(v); cell = (FrameLayout) v; }
    }

    @NonNull @Override public H onCreateViewHolder(@NonNull ViewGroup p, int t) {
      FrameLayout cell = new FrameLayout(OrganizeActivity.this);
      RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(OrganizeActivity.this, 168));
      lp.setMargins(Theme.dp(OrganizeActivity.this, 5), Theme.dp(OrganizeActivity.this, 5), Theme.dp(OrganizeActivity.this, 5), Theme.dp(OrganizeActivity.this, 5));
      cell.setLayoutParams(lp);
      cell.setBackground(Ui.bg(OrganizeActivity.this, Theme.surface, 10, Theme.line));
      H h = new H(cell);
      h.img = new ImageView(OrganizeActivity.this);
      h.img.setScaleType(ImageView.ScaleType.FIT_CENTER);
      h.img.setPadding(Theme.dp(OrganizeActivity.this, 4), Theme.dp(OrganizeActivity.this, 4), Theme.dp(OrganizeActivity.this, 4), Theme.dp(OrganizeActivity.this, 4));
      cell.addView(h.img, new FrameLayout.LayoutParams(-1, -1));
      h.num = Ui.tv(OrganizeActivity.this, "", 11, Theme.text, 700);
      h.num.setGravity(Gravity.CENTER);
      h.num.setBackground(Ui.bg(OrganizeActivity.this, Theme.surface, 999, Theme.line));
      FrameLayout.LayoutParams np = new FrameLayout.LayoutParams(Theme.dp(OrganizeActivity.this, 24), Theme.dp(OrganizeActivity.this, 24), Gravity.BOTTOM | Gravity.END);
      np.setMargins(0, 0, Theme.dp(OrganizeActivity.this, 6), Theme.dp(OrganizeActivity.this, 6));
      cell.addView(h.num, np);
      h.border = new View(OrganizeActivity.this);
      h.border.setBackground(Ui.bg(0x00000000, Theme.dp(OrganizeActivity.this, 10), Theme.primary, Theme.dp(OrganizeActivity.this, 2.5f)));
      h.border.setVisibility(View.GONE);
      cell.addView(h.border, new FrameLayout.LayoutParams(-1, -1));
      return h;
    }

    @Override public void onBindViewHolder(@NonNull H h, final int pos) {
      if (order == null) return;
      final int page = order[pos];
      h.num.setText(Arabic.num(page + 1));
      h.img.setRotation(rot[pos]);
      h.cell.setAlpha(gone[pos] ? 0.35f : 1f);
      h.border.setVisibility(sel.contains(pos) ? View.VISIBLE : View.GONE);
      Thumbs.load(h.img, OrganizeActivity.this, src, Files.hash(src.getPath()), page, Theme.dp(OrganizeActivity.this, 96));
      h.cell.setOnClickListener(v -> {
        if (sel.contains(pos)) sel.remove(pos); else sel.add(pos);
        notifyItemChanged(pos);
        updateCount();
      });
    }

    @Override public int getItemCount() { return order == null ? 0 : order.length; }
  }
}
