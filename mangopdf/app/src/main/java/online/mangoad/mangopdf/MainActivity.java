package online.mangoad.mangopdf;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.util.List;

/** Home: open a document, resume the last one, and reach every tool. */
public class MainActivity extends BaseActivity {
  private LinearLayout content, recentsBox, lastTile;
  private String query = "";
  private boolean allFiles;
  private TextView lastLabel;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    FrameLayout f = frame();
    ScrollView sc = new ScrollView(this);
    sc.setFillViewport(true);
    sc.setClipToPadding(false);
    sc.setVerticalScrollBarEnabled(false);
    sc.setOverScrollMode(View.OVER_SCROLL_NEVER);
    content = Ui.col(this);
    content.setPadding(Theme.dp(this, 18), 0, Theme.dp(this, 18), 0);
    sc.addView(content, new FrameLayout.LayoutParams(-1, -2));
    f.addView(sc, new FrameLayout.LayoutParams(-1, -1));
    watchInsets(f);
    setContentView(f);
    adaptWidth(content);
    build();
  }

  @Override protected void onResized() {
    adaptWidth(content);
    build();
  }

  @Override protected void onInsets(int top, int bottom) {
    if (content != null) content.setPadding(Theme.dp(this, 18), top + Theme.dp(this, 10), Theme.dp(this, 18), bottom + Theme.dp(this, 28));
  }

  private void build() {
    content.removeAllViews();

    // ---- header
    LinearLayout head = Ui.row(this);
    ImageView logo = new ImageView(this);
    logo.setImageResource(R.mipmap.ic_launcher);
    head.addView(logo, new LinearLayout.LayoutParams(Theme.dp(this, 36), Theme.dp(this, 36)));
    LinearLayout names = Ui.col(this);
    names.setPadding(Theme.dp(this, 2), 0, Theme.dp(this, 12), 0);
    TextView nm = Ui.tv(this, "Mango PDF", 20, Theme.text, 700);
    nm.setSingleLine(true);
    nm.setEllipsize(android.text.TextUtils.TruncateAt.END);
    names.addView(nm);
    TextView sub = Ui.caption(this, "قارئ ومحرر ملفات PDF");
    sub.setSingleLine(true);
    names.addView(sub);
    head.addView(names, new LinearLayout.LayoutParams(0, -2, 1));
    head.addView(Ui.iconBtn(this, Theme.dark ? R.drawable.ic_light_mode : R.drawable.ic_dark_mode, Theme.muted, 22, v -> {
      Theme.setMode(this, Theme.dark ? 1 : 2);
      recreate();
    }));
    head.addView(Ui.iconBtn(this, R.drawable.ic_info, Theme.muted, 22, v -> about()));
    content.addView(head);
    content.addView(Ui.gap(this, 20));

    // ---- open
    LinearLayout open = Ui.row(this);
    open.setPadding(Theme.dp(this, 16), Theme.dp(this, 18), Theme.dp(this, 16), Theme.dp(this, 18));
    open.setBackground(Ui.bg(this, Theme.surface, 20, Theme.line));
    FrameLayout tile = new FrameLayout(this);
    tile.setBackground(Ui.bg(this, Theme.tint, 15, 0));
    tile.addView(Ui.icon(this, R.drawable.ic_picture_as_pdf, Theme.primary, 26), new FrameLayout.LayoutParams(Theme.dp(this, 26), Theme.dp(this, 26), Gravity.CENTER));
    open.addView(tile, new LinearLayout.LayoutParams(Theme.dp(this, 50), Theme.dp(this, 50)));
    LinearLayout txt = Ui.col(this);
    txt.setPadding(0, 0, Theme.dp(this, 12), 0);
    txt.addView(Ui.headline(this, "افتح ملف PDF"));
    txt.addView(Ui.caption(this, "من التنزيلات، أو من أي تطبيق آخر"));
    open.addView(txt, new LinearLayout.LayoutParams(0, -2, 1));
    open.addView(Ui.icon(this, R.drawable.ic_chevron_right, Theme.faint, 22));
    open.setOnClickListener(v -> Files.pick(this, Files.OPEN));
    Ui.press(open);
    Ui.ripple(open, Theme.tint);
    content.addView(open);
    content.addView(Ui.gap(this, 12));

    // ---- two quick tiles
    LinearLayout quick = Ui.row(this);
    lastTile = Ui.col(this);
    lastTile.setPadding(Theme.dp(this, 14), Theme.dp(this, 14), Theme.dp(this, 14), Theme.dp(this, 14));
    lastTile.setBackground(Ui.bg(this, Theme.surface, 16, Theme.line));
    LinearLayout lr = Ui.row(this);
    lr.addView(Ui.icon(this, R.drawable.ic_hourglass_empty, Theme.muted, 18));
    lastTile.addView(lr);
    TextView lastCap = Ui.caption(this, "آخر ملف");
    lastCap.setPadding(0, Theme.dp(this, 8), 0, 0);
    lastTile.addView(lastCap);
    lastLabel = Ui.tv(this, "لا يوجد ملف بعد", 13.5f, Theme.text, 600);
    lastLabel.setSingleLine(true);
    lastLabel.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
    lastLabel.setPadding(0, Theme.dp(this, 2), 0, 0);
    lastTile.addView(lastLabel);
    lastTile.setOnClickListener(v -> resumeLast());
    Ui.press(lastTile); Ui.ripple(lastTile, Theme.tint);
    LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, -1, 1);
    lp1.setMarginEnd(Theme.dp(this, 10));
    quick.addView(lastTile, lp1);

    LinearLayout mergeTile = Ui.col(this);
    mergeTile.setPadding(Theme.dp(this, 14), Theme.dp(this, 14), Theme.dp(this, 14), Theme.dp(this, 14));
    mergeTile.setBackground(Ui.bg(this, Theme.surface, 16, Theme.line));
    mergeTile.addView(Ui.icon(this, R.drawable.ic_merge_type, Theme.muted, 18));
    TextView mt = Ui.tv(this, "دمج ملفين", 14, Theme.text, 600);
    mt.setPadding(0, Theme.dp(this, 8), 0, 0);
    mergeTile.addView(mt);
    mergeTile.setOnClickListener(v -> startTool(Tool.MERGE));
    Ui.press(mergeTile); Ui.ripple(mergeTile, Theme.tint);
    quick.addView(mergeTile, new LinearLayout.LayoutParams(0, -1, 1));
    content.addView(quick);
    content.addView(Ui.gap(this, 24));

    // ---- recents
    LinearLayout rHead = Ui.row(this);
    rHead.addView(Ui.headline(this, "الأخيرة"), new LinearLayout.LayoutParams(0, -2, 1));
    TextView clear = Ui.tv(this, "مسح", 13, Theme.muted, 600);
    clear.setPadding(Theme.dp(this, 8), Theme.dp(this, 4), Theme.dp(this, 8), Theme.dp(this, 4));
    clear.setOnClickListener(v -> confirmClear());
    rHead.addView(clear);
    content.addView(rHead);
    content.addView(Ui.gap(this, 10));
    EditText find = new EditText(this);
    find.setHint("ابحث في ملفاتك");
    find.setHintTextColor(Theme.faint); find.setTextColor(Theme.text); find.setTextSize(14.5f);
    find.setTypeface(Theme.face(400)); find.setSingleLine(true); find.setIncludeFontPadding(false);
    find.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG_RTL);
    find.setPadding(Theme.dp(this, 14), 0, Theme.dp(this, 14), 0);
    find.setBackground(Ui.bg(this, Theme.surface, 12, Theme.line));
    find.setText(query);
    find.addTextChangedListener(new android.text.TextWatcher() {
      public void beforeTextChanged(CharSequence a, int b, int c, int d) { }
      public void onTextChanged(CharSequence a, int b, int c, int d) { }
      public void afterTextChanged(android.text.Editable e) { query = e.toString(); refreshRecents(); }
    });
    content.addView(find, new LinearLayout.LayoutParams(-1, Theme.dp(this, 44)));
    content.addView(Ui.gap(this, 8));
    recentsBox = Ui.col(this);
    content.addView(recentsBox);
    content.addView(Ui.gap(this, 24));

    // ---- tools
    LinearLayout tHead = Ui.row(this);
    tHead.addView(Ui.headline(this, "الأدوات"), new LinearLayout.LayoutParams(0, -2, 1));
    TextView all = Ui.tv(this, Arabic.num(Feat.total()) + " ميزة ›", 13, Theme.primary, 700);
    all.setPadding(Theme.dp(this, 8), Theme.dp(this, 4), Theme.dp(this, 4), Theme.dp(this, 4));
    all.setOnClickListener(v -> startActivity(new Intent(this, ToolsActivity.class)));
    tHead.addView(all);
    content.addView(tHead);
    content.addView(Ui.gap(this, 10));
    View grid = toolsGrid();
    Ui.appear(grid);
    content.addView(grid);
    content.addView(Ui.gap(this, 22));

    if (!Gold.unlocked()) content.addView(goldCard());
    content.addView(Ui.gap(this, 12));
    content.addView(storeBanner());

    TextView foot = Ui.caption(this, "Mango PDF · " + BuildConfig.VERSION_NAME + " · من مانجو اد");
    foot.setGravity(Gravity.CENTER);
    foot.setPadding(0, Theme.dp(this, 22), 0, Theme.dp(this, 8));
    content.addView(foot, new LinearLayout.LayoutParams(-1, -2));
  }

  /** Our own banner for the store: drawn in the app, no ad network, nothing fetched from outside. */
  private View storeBanner() {
    LinearLayout c = Ui.row(this);
    c.setPadding(Theme.dp(this, 14), Theme.dp(this, 12), Theme.dp(this, 14), Theme.dp(this, 12));
    c.setBackground(Ui.bg(this, Theme.goldBg, 16, 0));
    ImageView mark = new ImageView(this);
    mark.setImageResource(R.mipmap.ic_launcher);
    c.addView(mark, new LinearLayout.LayoutParams(Theme.dp(this, 42), Theme.dp(this, 42)));
    LinearLayout col = Ui.col(this);
    col.setPadding(0, 0, Theme.dp(this, 12), 0);
    TextView t = Ui.tv(this, "متجر مانجو اد", 14.5f, Theme.text, 700);
    t.setSingleLine(true);
    col.addView(t);
    TextView s = Ui.tv(this, "كل تطبيقاتنا على المتجر، ومنها Mango PDF", 12, Theme.muted, 400, 17);
    s.setMaxLines(2);
    col.addView(s);
    TextView credit = Ui.tv(this, "Built by Ebek Arabi · Mango Ad", 11, Theme.gold, 600, 16);
    credit.setTextDirection(View.TEXT_DIRECTION_LTR);
    col.addView(credit);
    c.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
    c.addView(Ui.icon(this, R.drawable.ic_chevron_right, Theme.gold, 20));
    c.setOnClickListener(v -> {
      try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(Gold.STORE))); }
      catch (Throwable t2) { Ui.toast(this, Gold.STORE); }
    });
    Ui.press(c);
    Ui.ripple(c, Theme.goldBg);
    return c;
  }

  private View toolsGrid() {
    LinearLayout grid = Ui.col(this);
    List<Tool> tools = Tool.all();
    final int cols = columns();
    for (int i = 0; i < tools.size(); i += cols) {
      LinearLayout row = Ui.row(this);
      row.setGravity(Gravity.TOP);
      row.setBaselineAligned(false);
      for (int k = 0; k < cols; k++) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1);
        if (k < cols - 1) lp.setMarginEnd(Theme.dp(this, 10));
        if (i + k < tools.size()) row.addView(toolCard(tools.get(i + k)), lp);
        else row.addView(new View(this), lp);
      }
      LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
      rp.bottomMargin = Theme.dp(this, 10);
      grid.addView(row, rp);
    }
    return grid;
  }

  private View toolCard(final Tool t) {
    LinearLayout c = Ui.col(this);
    c.setPadding(Theme.dp(this, 14), Theme.dp(this, 14), Theme.dp(this, 14), Theme.dp(this, 14));
    c.setBackground(Ui.bg(this, Theme.surface, 16, Theme.line));
    LinearLayout top = Ui.row(this);
    FrameLayout tile = new FrameLayout(this);
    tile.setBackground(Ui.bg(this, t.locked() ? Theme.goldBg : Theme.tint, 11, 0));
    tile.addView(Ui.icon(this, t.icon, t.locked() ? Theme.gold : Theme.primary, 20), new FrameLayout.LayoutParams(Theme.dp(this, 20), Theme.dp(this, 20), Gravity.CENTER));
    top.addView(tile, new LinearLayout.LayoutParams(Theme.dp(this, 36), Theme.dp(this, 36)));
    top.addView(Ui.spacer(this), new LinearLayout.LayoutParams(0, 1, 1));
    if (t.locked()) top.addView(Ui.badge(this, "ذهبي", 1));
    c.addView(top);
    TextView nm = Ui.tv(this, t.name, 14.5f, Theme.text, 600);
    nm.setPadding(0, Theme.dp(this, 10), 0, 0);
    c.addView(nm);
    TextView d = Ui.caption(this, t.desc);
    d.setPadding(0, Theme.dp(this, 3), 0, 0);
    d.setMaxLines(2);
    c.addView(d);
    c.setOnClickListener(v -> {
      if (t.locked()) Gold.locked(this, t.name);
      else startTool(t.id);
    });
    Ui.press(c);
    Ui.ripple(c, Theme.tint);
    return c;
  }

  private View goldCard() {
    LinearLayout c = Ui.col(this);
    c.setPadding(Theme.dp(this, 16), Theme.dp(this, 16), Theme.dp(this, 16), Theme.dp(this, 16));
    c.setBackground(Ui.bg(this, Theme.goldBg, 18, 0));
    LinearLayout top = Ui.row(this);
    top.addView(Ui.icon(this, R.drawable.ic_workspace_premium, Theme.gold, 20));
    TextView h = Ui.tv(this, "النسخة الذهبية", 15, Theme.text, 700);
    h.setPadding(0, 0, Theme.dp(this, 8), 0);
    top.addView(h);
    c.addView(top);
    TextView p = Ui.tv(this, "٢٥ ميزة إضافية: تعبئة النماذج، ترتيب الكتيّب، الرأس والتذييل، ترقيم بيتس، التوقيعات المحفوظة، وأكثر.", 13, Theme.muted, 400, 20);
    p.setPadding(0, Theme.dp(this, 8), 0, 0);
    c.addView(p);
    TextView b = Ui.tv(this, "اعرف الفرق", 14, Theme.gold, 700);
    b.setPadding(0, Theme.dp(this, 12), 0, 0);
    c.addView(b);
    c.setOnClickListener(v -> Gold.sheet(this));
    Ui.press(c);
    return c;
  }

  private void refreshRecents() {
    if (recentsBox == null) return;
    recentsBox.removeAllViews();
    List<Recents.Item> items = Recents.list(this);
    Recents.Item last = items.isEmpty() ? null : items.get(0);
    if (lastLabel != null) lastLabel.setText(last == null ? "لا يوجد ملف بعد" : trim(last.name, 22));

    if (items.isEmpty()) {
      LinearLayout e = Ui.row(this);
      e.setPadding(Theme.dp(this, 14), Theme.dp(this, 14), Theme.dp(this, 14), Theme.dp(this, 14));
      e.setBackground(Ui.bg(this, Theme.surface, 14, Theme.line));
      e.addView(Ui.icon(this, R.drawable.ic_folder_open, Theme.faint, 18));
      TextView t = Ui.caption(this, "الملفات التي تفتحها تظهر هنا، لتعود إليها بسرعة.");
      t.setPadding(0, 0, Theme.dp(this, 10), 0);
      e.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
      recentsBox.addView(e);
      return;
    }
    String qn = Arabic.norm(query == null ? "" : query.trim());
    if (!qn.isEmpty()) {
      List<Recents.Item> hit = new java.util.ArrayList<>();
      for (Recents.Item it : items) if (Arabic.norm(it.name == null ? "" : it.name).contains(qn)) hit.add(it);
      items = hit;
      if (items.isEmpty()) {
        TextView none = Ui.caption(this, "لا يوجد ملف بهذا الاسم.");
        none.setPadding(Theme.dp(this, 4), Theme.dp(this, 10), 0, Theme.dp(this, 10));
        recentsBox.addView(none);
        return;
      }
    }
    boolean searching = !qn.isEmpty();
    int shown = (searching || allFiles) ? items.size() : Math.min(4, items.size());
    for (int i = 0; i < shown; i++) {
      View rr = recentRow(items.get(i));
      if (i == 0) Ui.appear(rr);
      recentsBox.addView(rr);
      if (i < shown - 1) recentsBox.addView(Ui.divider(this, 66));
    }
    if (!searching && items.size() > 4) {
      TextView more = Ui.tv(this, allFiles ? "عرض أقل" : "عرض كل الملفات (" + Arabic.num(items.size()) + ") ›", 13, Theme.primary, 700);
      more.setPadding(Theme.dp(this, 4), Theme.dp(this, 12), Theme.dp(this, 4), Theme.dp(this, 4));
      more.setOnClickListener(v -> { allFiles = !allFiles; refreshRecents(); });
      recentsBox.addView(more);
    }
  }

  private View recentRow(final Recents.Item it) {
    LinearLayout r = Ui.row(this);
    r.setPadding(0, Theme.dp(this, 8), 0, Theme.dp(this, 8));
    ImageView th = new ImageView(this);
    th.setScaleType(ImageView.ScaleType.FIT_CENTER);
    th.setBackground(Ui.bg(this, Theme.dark ? 0xFF221E1A : 0xFFEFE9E0, 7, 0));
    th.setPadding(Theme.dp(this, 3), Theme.dp(this, 3), Theme.dp(this, 3), Theme.dp(this, 3));
    r.addView(th, new LinearLayout.LayoutParams(Theme.dp(this, 44), Theme.dp(this, 56)));
    File cacheFile = new File(Files.work(this), it.id() + ".pdf");
    if (cacheFile.exists()) Thumbs.load(th, this, cacheFile, it.id(), Math.max(0, it.lastPage), Theme.dp(this, 38));
    LinearLayout c = Ui.col(this);
    c.setPadding(0, 0, Theme.dp(this, 12), 0);
    TextView nm = Ui.tv(this, it.name, 14.5f, Theme.text, 600);
    nm.setMaxLines(1);
    nm.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
    c.addView(nm);
    String meta = Arabic.pages(it.pages) + " · " + Files.human(it.size) + " · " + Files.stamp(it.at);
    TextView md = Ui.caption(this, meta);
    md.setSingleLine(true);
    md.setEllipsize(android.text.TextUtils.TruncateAt.END);
    md.setTextSize(11.5f);
    c.addView(md);
    r.addView(c, new LinearLayout.LayoutParams(0, -2, 1));
    r.addView(Ui.icon(this, R.drawable.ic_chevron_right, Theme.faint, 18));
    r.setOnClickListener(v -> openUri(Uri.parse(it.uri)));
    r.setOnLongClickListener(v -> { recentMenu(it); return true; });
    Ui.press(r);
    return r;
  }

  private void recentMenu(final Recents.Item it) {
    LinearLayout c = Ui.col(this);
    c.addView(Ui.label(this, it.name));
    c.addView(Ui.gap(this, 4));
    c.addView(Ui.caption(this, Arabic.pages(it.pages) + " · " + Files.human(it.size)));
    TextView open = Ui.button(this, "افتح", 0, false, v -> { openUri(Uri.parse(it.uri)); });
    c.addView(open, Ui.lpm(this, -1, -2, 14));
    TextView rm = Ui.tv(this, "إزالة من القائمة", 14, Theme.danger, 600);
    rm.setGravity(Gravity.CENTER);
    rm.setPadding(0, Theme.dp(this, 14), 0, Theme.dp(this, 4));
    rm.setOnClickListener(v -> {
      Recents.remove(this, it.uri);
      Thumbs.drop(this, it.id());
      refreshRecents();
    });
    c.addView(rm, new LinearLayout.LayoutParams(-1, -2));
    Ui.sheet(this, "خيارات الملف", c).show();
  }

  private void confirmClear() {
    LinearLayout c = Ui.col(this);
    c.addView(Ui.body(this, "سيتم مسح قائمة الملفات الأخيرة فقط، ولا تُحذف أي ملفات من جهازك."));
    TextView yes = Ui.button(this, "امسح القائمة", 3, false, v -> {
      for (Recents.Item it : Recents.list(this)) Thumbs.drop(this, it.id());
      Recents.save(this, new java.util.ArrayList<>());
      refreshRecents();
    });
    c.addView(yes, Ui.lpm(this, -1, -2, 14));
    Ui.sheet(this, "مسح القائمة", c).show();
  }

  private void resumeLast() {
    Recents.Item last = Recents.last(this);
    if (last == null) { Files.pick(this, Files.OPEN); return; }
    openUri(Uri.parse(last.uri));
  }

  private void openUri(Uri u) {
    Intent i = new Intent(this, ViewerActivity.class);
    i.setData(u);
    startActivity(i);
  }

  private void about() {
    LinearLayout c = Ui.col(this);
    c.addView(Ui.body(this, "Mango PDF قارئ ومحرر ملفات PDF عربي، يعمل بدون إنترنت. لا يرفع ملفاتك إلى أي مكان: كل القراءة والتعديل على جهازك."));
    c.addView(Ui.gap(this, 8));
    c.addView(Ui.caption(this, "الإصدار " + BuildConfig.VERSION_NAME + (Gold.unlocked() ? " · النسخة الذهبية" : " · النسخة المجانية")));
    TextView credit = Ui.tv(this, "Built by Ebek Arabi · Mango Ad", 12.5f, Theme.muted, 600, 18);
    credit.setTextDirection(View.TEXT_DIRECTION_LTR);
    c.addView(credit);
    c.addView(Ui.caption(this, Gold.STORE));
    Ui.sheet(this, "عن التطبيق", c).show();
  }

  static String trim(String s, int n) { return s != null && s.length() > n ? s.substring(0, n - 1) + "…" : s; }

  @Override protected void onResume() {
    super.onResume();
    refreshRecents();
    if (Ads.allowed()) content.postDelayed(() -> Ads.maybeShow(this), 900);
  }

  @Override protected void onActivityResult(int req, int res, Intent data) {
    super.onActivityResult(req, res, data);
    if (req == Files.OPEN && res == RESULT_OK && data != null && data.getData() != null) {
      Files.keepAccess(this, data);
      openUri(data.getData());
    }
  }
}
