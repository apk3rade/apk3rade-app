package online.mangoad.mangopdf;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.util.List;

/** The full catalogue: every free and Gold tool in one list. */
public class ToolsActivity extends BaseActivity {
  public static final String EXTRA_FILE = "file", EXTRA_NAME = "name";

  private File pdf;
  private String name;
  private LinearLayout content;
  private int filter; // 0 all, 1 free, 2 gold

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    Intent in = getIntent();
    if (in != null && in.getStringExtra(EXTRA_FILE) != null) {
      pdf = new File(in.getStringExtra(EXTRA_FILE));
      name = in.getStringExtra(EXTRA_NAME);
      if (name == null) name = pdf.getName();
    }
    FrameLayout f = frame();
    ScrollView sc = new ScrollView(this);
    sc.setFillViewport(true);
    sc.setClipToPadding(false);
    sc.setVerticalScrollBarEnabled(false);
    content = Ui.col(this);
    content.setPadding(Theme.dp(this, 18), 0, Theme.dp(this, 18), 0);
    sc.addView(content);
    f.addView(sc, new FrameLayout.LayoutParams(-1, -1));
    watchInsets(f);
    setContentView(f);
    adaptWidth(content);
    build();
  }

  @Override protected void onInsets(int top, int bottom) {
    if (content != null) content.setPadding(Theme.dp(this, 18), top + Theme.dp(this, 8), Theme.dp(this, 18), bottom + Theme.dp(this, 26));
  }

  @Override protected void onResized() { adaptWidth(content); }

  @Override protected File sourceFile() { return pdf; }
  @Override protected String sourceName() { return name; }

  private void build() {
    content.removeAllViews();
    content.addView(Ui.appBar(this, "الأدوات", this::finish));
    content.addView(Ui.gap(this, 6));
    content.addView(Ui.headline(this, Arabic.num(Feat.total()) + " ميزة في Mango PDF"));
    content.addView(Ui.gap(this, 4));
    content.addView(Ui.body(this, "مجانية: " + Arabic.num(Feat.count(false)) + " · ذهبية: " + Arabic.num(Feat.count(true))
        + (pdf == null ? " · اختر ملفًا عند فتح أي أداة" : " · تعمل على: " + trim(name))));
    content.addView(Ui.gap(this, 14));

    LinearLayout chips = Ui.row(this);
    String[] labels = {"الكل", "مجاني", "ذهبي"};
    for (int i = 0; i < labels.length; i++) {
      final int idx = i;
      TextView t = Ui.tv(this, labels[i], 13.5f, filter == i ? Theme.onPrimary : Theme.text, filter == i ? 700 : 500);
      t.setGravity(Gravity.CENTER);
      t.setPadding(Theme.dp(this, 16), 0, Theme.dp(this, 16), 0);
      t.setMinHeight(Theme.dp(this, 38));
      t.setBackground(Ui.bg(this, filter == i ? Theme.primary : Theme.surface2, 999, filter == i ? 0 : Theme.line));
      t.setOnClickListener(v -> { filter = idx; build(); });
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
      if (i > 0) lp.setMarginStart(Theme.dp(this, 8));
      chips.addView(t, lp);
    }
    content.addView(chips);
    content.addView(Ui.gap(this, 16));

    if (filter != 2) {
      int freeTools = 0;
      for (Feat f : Feat.all()) if (!f.gold && f.kind == Feat.KIND_TOOL) freeTools++;
      content.addView(section("الأدوات المجانية", Tool.all().size() + freeTools));
      for (Tool t : Tool.all()) content.addView(row(t.icon, t.name, t.desc, false, v -> startTool(t.id)));
      for (Feat f : Feat.all()) {
        if (f.gold || f.kind != Feat.KIND_TOOL) continue;
        content.addView(row(f.icon, f.name, f.desc, false, v -> open(f)));
      }
      content.addView(Ui.gap(this, 18));
    }
    if (filter != 1) {
      content.addView(section("أدوات النسخة الذهبية", Feat.count(true)));
      for (Feat f : Feat.all()) {
        if (!f.gold || f.kind != Feat.KIND_TOOL) continue;
        content.addView(row(f.icon, f.name, f.desc, true, v -> open(f)));
      }
      content.addView(Ui.gap(this, 18));
    }
    content.addView(Ui.caption(this, "ميزات القراءة (الفهرس، الإشارات، الشبكة، التكبير، التمرير التلقائي، السطوع، الاتجاه، عرض صفحتين) تجدها داخل القارئ من زر الإعدادات."));
    content.addView(Ui.gap(this, 20));
  }

  private View section(String title, int count) {
    LinearLayout r = Ui.row(this);
    r.addView(Ui.tv(this, title, 15, Theme.text, 700), new LinearLayout.LayoutParams(0, -2, 1));
    r.addView(Ui.badge(this, Arabic.num(count), 0));
    LinearLayout wrap = Ui.col(this);
    wrap.addView(r);
    wrap.addView(Ui.gap(this, 8));
    return wrap;
  }

  private int shown;

  private View row(int icon, String title, String sub, boolean gold, View.OnClickListener l) {
    LinearLayout r = Ui.row(this);
    r.setPadding(Theme.dp(this, 12), Theme.dp(this, 12), Theme.dp(this, 12), Theme.dp(this, 12));
    r.setBackground(Ui.bg(this, Theme.surface, 14, Theme.line));
    FrameLayout tile = new FrameLayout(this);
    tile.setBackground(Ui.bg(this, gold && !Gold.unlocked() ? Theme.goldBg : Theme.tint, 11, 0));
    tile.addView(Ui.icon(this, icon, gold && !Gold.unlocked() ? Theme.gold : Theme.primary, 20),
        new FrameLayout.LayoutParams(Theme.dp(this, 20), Theme.dp(this, 20), Gravity.CENTER));
    r.addView(tile, new LinearLayout.LayoutParams(Theme.dp(this, 38), Theme.dp(this, 38)));
    LinearLayout t = Ui.col(this);
    t.setPadding(Theme.dp(this, 12), 0, 0, 0);
    TextView nm = Ui.tv(this, title, 14.5f, Theme.text, 600);
    t.addView(nm);
    TextView d = Ui.caption(this, sub);
    d.setMaxLines(2);
    t.addView(d);
    r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    if (gold) r.addView(Ui.badge(this, "ذهبي", 1));
    r.setOnClickListener(l);
    Ui.press(r);
    Ui.ripple(r, Theme.tint);
    if (shown < 8) Ui.appear(r, shown++ * 24L);   // a light stagger for the first screenful, then plain
    LinearLayout wrap = Ui.col(this);
    wrap.addView(r);
    wrap.addView(Ui.gap(this, 8));
    return wrap;
  }

  private void open(Feat f) {
    if (f.locked()) { Gold.locked(this, f.name); return; }
    if (pdf == null || !pdf.exists()) { pendingFeat = f.id; Files.pick(this, Files.OPEN_TOOL); return; }
    FeatUI.open(this, f, pdf, name, 0);
  }

  static String trim(String s) { return s != null && s.length() > 24 ? s.substring(0, 23) + "…" : s; }
}
