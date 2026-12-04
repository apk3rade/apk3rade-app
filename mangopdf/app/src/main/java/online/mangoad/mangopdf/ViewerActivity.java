package online.mangoad.mangopdf;

import android.app.Activity;
import android.content.Intent;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import java.io.File;

/** Reading and viewing: continuous pages, zoom, search, night mode, and the way into every edit. */
public class ViewerActivity extends BaseActivity implements PdfScroll.L {
  public static final String EXTRA_FILE = "file", EXTRA_NAME = "name";
  public static final int REQ_ORGANIZE = 1201;

  private FrameLayout root;
  PdfScroll scroll;
  private LinearLayout topBar, bottomBar, searchBar;
  private androidx.recyclerview.widget.RecyclerView rail;
  private int insetTop, insetBottom;
  private FrameLayout progressTrack;
  private View progressFill;
  private TextView titleView, pageLabel, zoomLabel, searchCount;
  private EditText searchInput;
  private File pdf;
  private String uriStr, name;
  private Doc.Meta meta;
  private PdfRenderer renderer;
  private ParcelFileDescriptor fd;
  private int count, current;
  private boolean night;
  private String[] texts;
  private int[] hits = new int[0];
  private int hitAt;
  private String query = "";
  private boolean awake;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    night = Theme.p(this).getBoolean("night", false);
    Intent in = getIntent();
    if (in != null && in.getStringExtra(EXTRA_FILE) != null) {
      pdf = new File(in.getStringExtra(EXTRA_FILE));
      name = in.getStringExtra(EXTRA_NAME);
      if (name == null) name = pdf.getName();
    } else if (in != null && in.getData() != null) {
      uriStr = in.getData().toString();
      name = Files.name(this, in.getData());
    }
    build();
    if (in == null || !in.getBooleanExtra("preview", false)) load(null);
  }

  @Override protected void onNewIntent(Intent in) {
    super.onNewIntent(in);
    setIntent(in);
    if (in == null) return;
    Uri u = in.getData();
    if (u == null && in.getParcelableExtra(Intent.EXTRA_STREAM) instanceof Uri) u = in.getParcelableExtra(Intent.EXTRA_STREAM);
    if (u == null) return;
    uriStr = u.toString();
    name = Files.name(this, u);
    pdf = null;
    titleView.setText(name == null ? "ملف PDF" : name);
    load(null);
  }

  private void build() {
    root = frame();
    scroll = new PdfScroll(this);
    scroll.setListener(this);
    scroll.setNight(night);
    root.addView(scroll, new FrameLayout.LayoutParams(-1, -1));

    topBar = Ui.row(this);
    topBar.setBackgroundColor(Theme.bg);
    topBar.addView(Ui.iconBtn(this, R.drawable.ic_arrow_back, Theme.text, 24, v -> finish()));
    titleView = Ui.tv(this, name == null ? "ملف PDF" : name, 15, Theme.text, 600);
    titleView.setSingleLine(true);
    titleView.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
    titleView.setPadding(Theme.dp(this, 4), 0, Theme.dp(this, 8), 0);
    topBar.addView(titleView, new LinearLayout.LayoutParams(0, -2, 1));
    topBar.addView(Ui.iconBtn(this, R.drawable.ic_search, Theme.text, 22, v -> toggleSearch()));
    topBar.addView(Ui.iconBtn(this, R.drawable.ic_dark_mode, Theme.text, 22, v -> toggleNight()));
    topBar.addView(Ui.iconBtn(this, R.drawable.ic_more_vert, Theme.text, 22, v -> more()));
    root.addView(topBar, new FrameLayout.LayoutParams(-1, Theme.dp(this, 56), Gravity.TOP));

    progressTrack = new FrameLayout(this);
    progressTrack.setBackgroundColor(Theme.line);
    progressFill = new View(this);
    progressFill.setBackgroundColor(Theme.primary);
    progressTrack.addView(progressFill, new FrameLayout.LayoutParams(0, -1, Gravity.START));
    FrameLayout.LayoutParams pgp = new FrameLayout.LayoutParams(-1, Theme.dp(this, 3), Gravity.TOP);
    pgp.topMargin = Theme.dp(this, 56);
    root.addView(progressTrack, pgp);

    bottomBar = Ui.row(this);
    bottomBar.setElevation(Theme.dp(this, 8));
    bottomBar.setBackground(Ui.bg(this, Theme.surface, 18, Theme.line));
    bottomBar.setPadding(Theme.dp(this, 6), Theme.dp(this, 6), Theme.dp(this, 6), Theme.dp(this, 6));
    pageLabel = Ui.tv(this, "١ / ١", 13.5f, Theme.text, 600);
    pageLabel.setGravity(Gravity.CENTER);
    pageLabel.setPadding(Theme.dp(this, 12), 0, Theme.dp(this, 12), 0);
    pageLabel.setMinHeight(Theme.dp(this, 40));
    pageLabel.setOnClickListener(v -> jumpSheet());
    bottomBar.addView(pageLabel);
    View sep = new View(this);
    sep.setBackgroundColor(Theme.line);
    bottomBar.addView(sep, new LinearLayout.LayoutParams(1, Theme.dp(this, 22)));
    zoomLabel = Ui.tv(this, "١٠٠٪", 13.5f, Theme.muted, 600);
    zoomLabel.setGravity(Gravity.CENTER);
    zoomLabel.setPadding(Theme.dp(this, 12), 0, Theme.dp(this, 12), 0);
    zoomLabel.setMinHeight(Theme.dp(this, 40));
    zoomLabel.setOnClickListener(v -> scroll.fitWidth());
    bottomBar.addView(zoomLabel);
    bottomBar.addView(Ui.spacer(this), new LinearLayout.LayoutParams(0, 1, 1));
    bottomBar.addView(Ui.iconBtn(this, R.drawable.ic_sticky_note_2, Theme.text, 22, v -> ViewUI.marks(this)));
    bottomBar.addView(Ui.iconBtn(this, R.drawable.ic_tune, Theme.text, 22, v -> ViewUI.reading(this)));
    bottomBar.addView(Ui.iconBtn(this, R.drawable.ic_view_agenda, Theme.text, 22, v -> organize()));
    bottomBar.addView(Ui.iconBtn(this, R.drawable.ic_share, Theme.text, 22, v -> {
      if (pdf != null) Files.share(this, pdf, "مشاركة الملف");
    }));
    FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
    bp.bottomMargin = Theme.dp(this, 12);
    root.addView(bottomBar, bp);

    searchBar = Ui.row(this);
    searchBar.setBackgroundColor(Theme.bg);
    searchBar.setVisibility(View.GONE);
    searchBar.addView(Ui.iconBtn(this, R.drawable.ic_arrow_back, Theme.text, 22, v -> toggleSearch()));
    searchInput = new EditText(this);
    searchInput.setHint("ابحث في النص");
    searchInput.setHintTextColor(Theme.faint);
    searchInput.setTextColor(Theme.text);
    searchInput.setTextSize(15);
    searchInput.setSingleLine(true);
    searchInput.setBackground(null);
    searchInput.setInputType(InputType.TYPE_CLASS_TEXT);
    searchInput.setTextDirection(android.view.View.TEXT_DIRECTION_RTL);
    searchInput.setGravity(android.view.Gravity.RIGHT | android.view.Gravity.CENTER_VERTICAL);
    searchInput.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
    searchInput.setTypeface(Theme.face(400));
    searchInput.setPadding(Theme.dp(this, 6), 0, Theme.dp(this, 6), 0);
    searchInput.addTextChangedListener(new TextWatcher() {
      @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
      @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
      @Override public void afterTextChanged(Editable s) { runSearch(s.toString()); }
    });
    searchBar.addView(searchInput, new LinearLayout.LayoutParams(0, -2, 1));
    searchCount = Ui.tv(this, "", 12, Theme.muted, 600);
    searchBar.addView(searchCount);
    searchBar.addView(Ui.iconBtn(this, R.drawable.ic_format_list_numbered, Theme.text, 20, v -> ViewUI.results(this)));
    searchBar.addView(Ui.iconBtn(this, R.drawable.ic_arrow_upward, Theme.text, 20, v -> step(-1)));
    searchBar.addView(Ui.iconBtn(this, R.drawable.ic_arrow_downward, Theme.text, 20, v -> step(1)));
    root.addView(searchBar, new FrameLayout.LayoutParams(-1, Theme.dp(this, 56), Gravity.TOP));

    applyNightChrome();
    watchInsets(root);
    setContentView(root);
  }

  /** Wide screens (tablet, unfolded foldable) get a page rail beside the reader. */
  private void applyPanes() {
    if (root == null || scroll == null) return;
    boolean wide = widthDp() >= 840 && pdf != null && scroll.pageCount() > 1;
    FrameLayout.LayoutParams sp = (FrameLayout.LayoutParams) scroll.getLayoutParams();
    int w = Theme.dp(this, 132);
    if (wide) {
      if (rail == null) {
        rail = new androidx.recyclerview.widget.RecyclerView(this);
        rail.setLayoutManager(new androidx.recyclerview.widget.LinearLayoutManager(this));
        rail.setClipToPadding(false);
        rail.setBackgroundColor(Theme.surface);
        rail.setOverScrollMode(View.OVER_SCROLL_NEVER);
        root.addView(rail, 1, new FrameLayout.LayoutParams(w, -1, Gravity.START));
      }
      rail.setPadding(Theme.dp(this, 10), insetTop + Theme.dp(this, 62), Theme.dp(this, 10), insetBottom + Theme.dp(this, 90));
      rail.setVisibility(View.VISIBLE);
      final int total = scroll.pageCount();
      final File doc = pdf;
      final String did = Files.hash(doc.getPath());
      rail.setAdapter(new androidx.recyclerview.widget.RecyclerView.Adapter<androidx.recyclerview.widget.RecyclerView.ViewHolder>() {
        @Override public int getItemCount() { return total; }
        @Override public androidx.recyclerview.widget.RecyclerView.ViewHolder onCreateViewHolder(android.view.ViewGroup p, int t) {
          LinearLayout cell = Ui.col(ViewerActivity.this);
          cell.setGravity(Gravity.CENTER_HORIZONTAL);
          cell.setPadding(0, Theme.dp(ViewerActivity.this, 6), 0, Theme.dp(ViewerActivity.this, 6));
          android.widget.ImageView iv = new android.widget.ImageView(ViewerActivity.this);
          iv.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
          cell.addView(iv, new LinearLayout.LayoutParams(Theme.dp(ViewerActivity.this, 96), Theme.dp(ViewerActivity.this, 128)));
          TextView n = Ui.tv(ViewerActivity.this, "", 12, Theme.muted, 600);
          n.setGravity(Gravity.CENTER);
          cell.addView(n, Ui.lpm(ViewerActivity.this, -2, -2, 3));
          cell.setLayoutParams(new androidx.recyclerview.widget.RecyclerView.LayoutParams(-1, -2));
          return new androidx.recyclerview.widget.RecyclerView.ViewHolder(cell) { };
        }
        @Override public void onBindViewHolder(androidx.recyclerview.widget.RecyclerView.ViewHolder h, int i) {
          LinearLayout cell = (LinearLayout) h.itemView;
          Thumbs.load((android.widget.ImageView) cell.getChildAt(0), ViewerActivity.this, doc, did, i, Theme.dp(ViewerActivity.this, 96));
          TextView n = (TextView) cell.getChildAt(1);
          n.setText(Arabic.num(i + 1));
          boolean here = i == current || (scroll.isSpread() && scroll.isBook() && i == (current ^ 1));
          n.setTextColor(here ? Theme.primary : Theme.muted);
          cell.setBackground(here ? Ui.bg(ViewerActivity.this, Theme.tint, 12, 0) : null);
          final int page = i;
          cell.setOnClickListener(v -> scroll.goTo(page));
        }
      });
      sp.setMarginStart(w);
    } else {
      if (rail != null) rail.setVisibility(View.GONE);
      sp.setMarginStart(0);
    }
    scroll.setLayoutParams(sp);
  }

  @Override protected void onResized() {
    applyPanes();
    updateChrome();
  }

  @Override protected void onInsets(int top, int bottom) {
    insetTop = top; insetBottom = bottom;
    topBar.setPadding(Theme.dp(this, 6), top, Theme.dp(this, 6), 0);
    scroll.setPadding(0, top + Theme.dp(this, 56), 0, bottom + Theme.dp(this, 72));
    ViewGroup.LayoutParams tp = topBar.getLayoutParams();
    tp.height = top + Theme.dp(this, 56);
    topBar.setLayoutParams(tp);
    FrameLayout.LayoutParams pg = (FrameLayout.LayoutParams) progressTrack.getLayoutParams();
    pg.topMargin = top + Theme.dp(this, 56);
    progressTrack.setLayoutParams(pg);
    ViewGroup.LayoutParams sp = searchBar.getLayoutParams();
    sp.height = top + Theme.dp(this, 56);
    searchBar.setPadding(Theme.dp(this, 6), top, Theme.dp(this, 6), 0);
    searchBar.setLayoutParams(sp);
    FrameLayout.LayoutParams bp = (FrameLayout.LayoutParams) bottomBar.getLayoutParams();
    bp.bottomMargin = bottom + Theme.dp(this, 12);
    bottomBar.setLayoutParams(bp);
  }

  private void load(final String password) {
    job("جارٍ فتح الملف…", () -> {
      File f = pdf;
      if (f == null) f = Files.cache(ViewerActivity.this, Uri.parse(uriStr));
      if (Doc.needsPassword(f)) {
        if (password == null) throw new NeedPassword();
        File dec = new File(Files.work(ViewerActivity.this), Files.hash(uriStr == null ? f.getPath() : uriStr) + "-open.pdf");
        Doc.decrypt(f, password, dec);
        f = dec;
      }
      Doc.Meta m = Doc.meta(f, null);
      return new Object[]{f, m};
    }, new Done() {
      @Override public void ok(Object v) {
        Object[] a = (Object[]) v;
        pdf = (File) a[0];
        meta = (Doc.Meta) a[1];
        show();
      }
      @Override public void fail(String msg) {
        if (msg != null && msg.contains("NEED_PASSWORD")) { askPassword(); return; }
        if (password != null) { error("كلمة السر غير صحيحة"); askPassword(); return; }
        error("تعذّر فتح الملف: " + msg);
        finish();
      }
    });
  }

  static class NeedPassword extends Exception {
    NeedPassword() { super("NEED_PASSWORD"); }
  }

  private void askPassword() {
    LinearLayout c = Ui.col(this);
    c.addView(Ui.body(this, "هذا الملف محمي بكلمة سر. أدخلها لفتحه."));
    final EditText e = new EditText(this);
    e.setHint("كلمة السر");
    e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
    e.setTextDirection(android.view.View.TEXT_DIRECTION_RTL);
    e.setGravity(android.view.Gravity.RIGHT | android.view.Gravity.CENTER_VERTICAL);
    e.setTextColor(Theme.text);
    e.setHintTextColor(Theme.faint);
    e.setBackground(Ui.bg(this, Theme.surface2, 12, Theme.line));
    e.setPadding(Theme.dp(this, 14), Theme.dp(this, 12), Theme.dp(this, 14), Theme.dp(this, 12));
    c.addView(e, Ui.lpm(this, -1, -2, 12));
    final android.app.Dialog d = Ui.sheet(this, "ملف محمي", c);
    TextView go = Ui.button(this, "افتح", 0, false, v -> { d.dismiss(); load(e.getText().toString()); });
    c.addView(go, Ui.lpm(this, -1, -2, 14));
    d.show();
  }

  private void show() {
    try {
      if (renderer != null) { try { renderer.close(); } catch (Throwable t) { } renderer = null; }
      if (fd != null) { try { fd.close(); } catch (Throwable t) { } fd = null; }
      fd = ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY);
      renderer = new PdfRenderer(fd);
      count = renderer.getPageCount();
      scroll.setDocument(renderer);
      titleView.setText(name);
      if (uriStr != null) {
        Recents.Item it = new Recents.Item();
        it.uri = uriStr; it.name = name; it.pages = count; it.size = pdf.length();
        Recents.add(this, it);
        Recents.Item found = Recents.find(this, uriStr);
        if (found != null && found.lastPage > 0) scroll.scrollToPage(found.lastPage);
      }
      final String did = docId();
      scroll.setMarks(Annots.load(this, did), () -> Annots.save(this, did, scroll.marks()));
      updateChrome();
      applyPanes();
    } catch (Throwable t) {
      error("تعذّر عرض الملف: " + t.getMessage());
    }
  }

  private void updateChrome() {
    pageLabel.setText(Arabic.num(current + 1) + " / " + Arabic.num(count));
    if (rail != null && rail.getVisibility() == View.VISIBLE && rail.getAdapter() != null) {
      rail.getAdapter().notifyDataSetChanged();
      rail.scrollToPosition(Math.max(0, current));
    }
    if (progressFill != null && count > 0) {
      final float frac = (current + 1) / (float) count;
      progressTrack.post(() -> {
        FrameLayout.LayoutParams f = (FrameLayout.LayoutParams) progressFill.getLayoutParams();
        f.width = Math.round(progressTrack.getWidth() * frac);
        progressFill.setLayoutParams(f);
      });
    }
  }

  private void toggleNight() {
    night = !night;
    Theme.p(this).edit().putBoolean("night", night).apply();
    scroll.setNight(night);
    applyNightChrome();
  }

  private void applyNightChrome() {
    int bar = night ? 0xFF1A1714 : Theme.bg;
    int pill = night ? 0xFF26211C : Theme.surface;
    topBar.setBackgroundColor(bar);
    searchBar.setBackgroundColor(bar);
    bottomBar.setBackground(Ui.bg(this, pill, 18, night ? 0xFF3A322B : Theme.line));
    titleView.setTextColor(night ? 0xFFF6F0E9 : Theme.text);
  }

  private void toggleSearch() {
    boolean on = searchBar.getVisibility() == View.VISIBLE;
    searchBar.setVisibility(on ? View.GONE : View.VISIBLE);
    topBar.setVisibility(on ? View.VISIBLE : View.GONE);
    if (!on) { searchInput.requestFocus(); } else { searchInput.setText(""); }
  }

  private void runSearch(final String q) {
    query = q == null ? "" : q.trim();
    if (query.isEmpty()) { searchCount.setText(""); hits = new int[0]; return; }
    if (texts == null) {
      job("جارٍ البحث…", () -> Doc.texts(pdf, null), new Done() {
        @Override public void ok(Object v) { texts = (String[]) v; match(); }
        @Override public void fail(String m) { searchCount.setText("تعذّر البحث"); }
      });
      return;
    }
    match();
  }

  private void match() {
    java.util.List<Integer> found = new java.util.ArrayList<>();
    if (texts != null) {
      String needle = norm(query);
      String flipped = new StringBuilder(needle).reverse().toString();
      for (int i = 0; i < texts.length; i++) {
        if (texts[i] == null) continue;
        String t = norm(texts[i]);
        // Arabic PDFs often store the text in visual order, so both directions are searched.
        if (t.contains(needle) || (flipped.length() > 1 && t.contains(flipped))) found.add(i);
      }
    }
    hits = new int[found.size()];
    for (int i = 0; i < hits.length; i++) hits[i] = found.get(i);
    hitAt = 0;
    if (hits.length == 0) { searchCount.setText("لا نتائج"); return; }
    searchCount.setText(Arabic.num(1) + "/" + Arabic.num(hits.length));
    scroll.scrollToPage(hits[0]);
  }

  private void step(int dir) {
    if (hits.length == 0) return;
    hitAt = ((hitAt + dir) % hits.length + hits.length) % hits.length;
    searchCount.setText(Arabic.num(hitAt + 1) + "/" + Arabic.num(hits.length));
    scroll.scrollToPage(hits[hitAt]);
  }

  static String norm(String s) { return Arabic.norm(s); }

  private void jumpSheet() {
    LinearLayout c = Ui.col(this);
    final TextView label = Ui.label(this, "الصفحة " + Arabic.num(current + 1) + " من " + Arabic.num(count));
    c.addView(label);
    final SeekBar sb = new SeekBar(this);
    sb.setMax(Math.max(0, count - 1));
    sb.setProgress(current);
    sb.setProgressTintList(android.content.res.ColorStateList.valueOf(Theme.primary));
    sb.setThumbTintList(android.content.res.ColorStateList.valueOf(Theme.primary));
    sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
      @Override public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
        label.setText("الصفحة " + Arabic.num(p + 1) + " من " + Arabic.num(count));
      }
      @Override public void onStartTrackingTouch(SeekBar s) { }
      @Override public void onStopTrackingTouch(SeekBar s) { scroll.scrollToPage(s.getProgress()); }
    });
    c.addView(sb, Ui.lpm(this, -1, -2, 8));
    android.widget.HorizontalScrollView hs = new android.widget.HorizontalScrollView(this);
    hs.setHorizontalScrollBarEnabled(false);
    LinearLayout strip = Ui.row(this);
    strip.setPadding(0, Theme.dp(this, 8), 0, Theme.dp(this, 8));
    final android.app.Dialog d = Ui.sheet(this, "انتقل إلى صفحة", c);
    for (int i = 0; i < count; i++) {
      final int idx = i;
      LinearLayout cell = Ui.col(this);
      cell.setGravity(Gravity.CENTER);
      ImageView iv = new ImageView(this);
      iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
      cell.addView(iv, new LinearLayout.LayoutParams(Theme.dp(this, 54), Theme.dp(this, 72)));
      cell.addView(Ui.caption(this, Arabic.num(i + 1)));
      cell.setPadding(Theme.dp(this, 4), Theme.dp(this, 4), Theme.dp(this, 4), Theme.dp(this, 4));
      if (pdf != null) Thumbs.load(iv, this, pdf, Files.hash(pdf.getPath()), i, Theme.dp(this, 54));
      cell.setOnClickListener(v -> { scroll.scrollToPage(idx); d.dismiss(); });
      strip.addView(cell);
    }
    hs.addView(strip);
    c.addView(hs, new LinearLayout.LayoutParams(-1, -2));
    d.show();
  }

  private void organize() {
    if (pdf == null) return;
    Intent i = new Intent(this, OrganizeActivity.class);
    i.putExtra(OrganizeActivity.EXTRA_FILE, pdf.getPath());
    i.putExtra(OrganizeActivity.EXTRA_NAME, name);
    startActivityForResult(i, REQ_ORGANIZE);
  }

  private void more() {
    LinearLayout c = Ui.col(this);
    c.addView(item(R.drawable.ic_draw, "تظليل وقلم", "ظلّل وأضف خطًا أو اكتب بخط يدك", v -> ViewUI.pen(this)));
    c.addView(item(R.drawable.ic_format_list_numbered, "فهرس المستند", "انتقل بين الأقسام", v -> ViewUI.toc(this)));
    c.addView(item(R.drawable.ic_sticky_note_2, "الإشارات المرجعية", "علّم الصفحات وارجع إليها", v -> ViewUI.marks(this)));
    c.addView(item(R.drawable.ic_view_agenda, "شبكة الصفحات", "كل الصفحات في شاشة", v -> ViewUI.grid(this)));
    c.addView(item(R.drawable.ic_content_copy, "نسخ نص الصفحة", null, v -> ViewUI.copyText(this)));
    c.addView(item(R.drawable.ic_share, "مشاركة الصفحة صورة", "أرسل الصفحة كصورة PNG", v -> ViewUI.sharePage(this)));
    c.addView(item(R.drawable.ic_palette, "نسخ الصفحة صورة", null, v -> ViewUI.copyPage(this)));
    c.addView(item(R.drawable.ic_rotate_right, "تدوير الصفحة", "أدر الصفحة الحالية", v -> ViewUI.rotatePage(this)));
    c.addView(item(R.drawable.ic_info, "خصائص المستند", "النوع والمنتج والمقاسات", v -> ViewUI.props(this)));
    c.addView(item(R.drawable.ic_view_agenda, "تنظيم الصفحات", "تدوير، حذف، وترتيب", v -> organize()));
    c.addView(item(R.drawable.ic_save, "حفظ نسخة", "احفظ الملف في مكان آخر", v -> saveAs(pdf, name, () -> Ui.toast(this, "تم الحفظ"))));
    c.addView(item(R.drawable.ic_share, "مشاركة الملف", "أرسل الملف لتطبيق آخر", v -> Files.share(this, pdf, "مشاركة الملف")));
    c.addView(item(R.drawable.ic_open_in_new, "فتح بتطبيق آخر", null, v -> Files.openWith(this, pdf)));
    ScrollView sc = new ScrollView(this);
    sc.setVerticalScrollBarEnabled(false);
    sc.addView(c);
    sc.setLayoutParams(new LinearLayout.LayoutParams(-1, Theme.dp(this, 470)));
    Ui.sheet(this, name, sc).show();
  }

  // ---- used by the reader features
  File doc() { return pdf; }
  String docName() { return name; }
  int pageNo() { return current; }
  int total() { return count; }
  PdfScroll scroller() { return scroll; }
  FrameLayout rootView() { return root; }
  String lastQuery() { return query; }
  boolean awakeOn() { return awake; }
  void setAwake(boolean on) { awake = on; }
  String docId() { return uriStr != null ? Files.hash(uriStr) : Files.hash(pdf == null ? "doc" : pdf.getPath()); }

  void reopen(File f, String nm) {
    Intent i = new Intent(this, ViewerActivity.class);
    i.putExtra(EXTRA_FILE, f.getPath());
    i.putExtra(EXTRA_NAME, nm);
    startActivity(i);
    finish();
  }

  private View item(int icon, String title, String sub, View.OnClickListener l) {
    LinearLayout r = Ui.row(this);
    r.setPadding(0, Theme.dp(this, 13), 0, Theme.dp(this, 13));
    r.addView(Ui.icon(this, icon, Theme.muted, 21));
    LinearLayout c = Ui.col(this);
    c.setPadding(0, 0, Theme.dp(this, 12), 0);
    c.addView(Ui.tv(this, title, 15, Theme.text, 600));
    if (sub != null) c.addView(Ui.caption(this, sub));
    r.addView(c, new LinearLayout.LayoutParams(0, -2, 1));
    r.setOnClickListener(l);
    Ui.press(r);
    return r;
  }

  private void properties() {
    if (meta == null) return;
    LinearLayout c = Ui.col(this);
    row(c, "عدد الصفحات", Arabic.pages(meta.pages));
    row(c, "الحجم", Files.human(pdf.length()));
    row(c, "مقاس الصفحة الأولى", Math.round(meta.w[0]) + " × " + Math.round(meta.h[0]) + " نقطة");
    if (meta.title != null && !meta.title.isEmpty()) row(c, "العنوان", meta.title);
    row(c, "المسار", pdf.getAbsolutePath());
    Ui.sheet(this, "خصائص الملف", c).show();
  }

  private void row(LinearLayout parent, String k, String v) {
    LinearLayout r = Ui.row(this);
    r.setPadding(0, Theme.dp(this, 8), 0, Theme.dp(this, 8));
    r.addView(Ui.caption(this, k), new LinearLayout.LayoutParams(0, -2, 1));
    TextView val = Ui.tv(this, v, 13, Theme.text, 500);
    val.setMaxLines(2);
    r.addView(val, new LinearLayout.LayoutParams(0, -2, 1.4f));
    parent.addView(r);
  }

  @Override public void onPage(int index, int total) {
    current = index;
    count = total;
    updateChrome();
    if (uriStr != null) Recents.progress(this, uriStr, index);
  }

  @Override public void onTap() {
    boolean hidden = topBar.getVisibility() == View.VISIBLE;
    topBar.setVisibility(hidden ? View.GONE : View.VISIBLE);
    progressTrack.setVisibility(hidden ? View.GONE : View.VISIBLE);
    bottomBar.setVisibility(hidden ? View.GONE : View.VISIBLE);
  }

  @Override public void onZoom(int percent, boolean settled) {
    zoomLabel.setText(Arabic.num(percent) + "٪");
  }

  @Override protected void onActivityResult(int req, int res, Intent data) {
    super.onActivityResult(req, res, data);
    if (req == REQ_ORGANIZE && res == Activity.RESULT_OK && data != null) {
      String p = data.getStringExtra(EXTRA_FILE);
      String n = data.getStringExtra(EXTRA_NAME);
      if (p != null) {
        Intent i = new Intent(this, ViewerActivity.class);
        i.putExtra(EXTRA_FILE, p);
        i.putExtra(EXTRA_NAME, n);
        startActivity(i);
      }
    }
  }

  @Override protected void onPause() {
    super.onPause();
    if (uriStr != null) Recents.progress(this, uriStr, current);
  }

  @Override protected void onDestroy() {
    super.onDestroy();
    if (scroll != null) scroll.close();
    if (fd != null) { try { fd.close(); } catch (Throwable t) { } }
  }
}
