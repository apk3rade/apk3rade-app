package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
  FrameLayout content, shell; LinearLayout nav, page; View splash;
  Screen[] tabs = new Screen[4]; int cur = 0; final ArrayList<Screen> stack = new ArrayList<>();
  static int savedTab = 0;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    try { setup(b); } catch (Throwable t) { fatal(t); }
  }
  /** Native error screen with the exception text and a copy button, instead of a silent close. */
  boolean fatalShown;
  void fatal(Throwable t) {
    fatalShown = true; android.util.Log.e("EBEK", "fatal", t);
    java.io.StringWriter sw = new java.io.StringWriter(); t.printStackTrace(new java.io.PrintWriter(sw));
    showTrace("حدث خطأ أثناء تشغيل التطبيق", sw.toString());
  }
  void showTrace(String head, String trace) {
    try {
      ScrollView sv = new ScrollView(this); sv.setBackgroundColor(0xFF0B3D2E);
      LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); int p = (int) (16 * getResources().getDisplayMetrics().density); l.setPadding(p, p * 2, p, p);
      TextView h = new TextView(this); h.setText(head); h.setTextColor(0xFFFFFFFF); h.setTextSize(20); h.setTypeface(android.graphics.Typeface.DEFAULT_BOLD); l.addView(h);
      TextView s = new TextView(this); s.setText("انسخ النص التالي وأرسله لنا:"); s.setTextColor(0xFFB7D9C8); s.setPadding(0, p / 2, 0, p / 2); l.addView(s);
      TextView t = new TextView(this); t.setText(trace); t.setTextColor(0xFFFFFFFF); t.setTextSize(11); t.setTextIsSelectable(true); t.setTextDirection(View.TEXT_DIRECTION_LTR); l.addView(t);
      Button copy = new Button(this); copy.setText("نسخ"); copy.setOnClickListener(v -> { ((android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(android.content.ClipData.newPlainText("trace", head + "\n" + trace)); Toast.makeText(this, "تم النسخ", Toast.LENGTH_SHORT).show(); });
      l.addView(copy);
      Button go = new Button(this); go.setText("محاولة المتابعة"); go.setOnClickListener(v -> { App.crashFile(this).delete(); recreate(); }); l.addView(go);
      sv.addView(l); setContentView(sv);
    } catch (Throwable x) { }
  }
  void setup(Bundle b) {
    java.io.File cf = App.crashFile(this);
    if (cf.exists()) { String tr; try { tr = new String(java.nio.file.Files.readAllBytes(cf.toPath()), "UTF-8"); } catch (Exception e) { tr = "?"; } showTrace("التطبيق أغلق في المرة السابقة", tr); return; }
    T.apply(this); Net.init(this);
    Acct.load(this);
    Net.async(Acct::me, new Net.Cb<Acct.User>() { public void ok(Acct.User u) { } public void fail(String e) { } });
    getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    try { androidx.core.view.WindowCompat.setDecorFitsSystemWindows(getWindow(), false); } catch (Throwable t) { }
    getWindow().setStatusBarColor(0); getWindow().setNavigationBarColor(0);
    getWindow().getDecorView().setBackgroundColor(T.bg);
    shell = new FrameLayout(this); shell.setBackgroundColor(T.bg);
    page = U.col(this); page.setBackgroundColor(T.bg);
    content = new FrameLayout(this); page.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
    nav = U.row(this); nav.setBackgroundColor(T.surface); nav.setGravity(Gravity.TOP);
    int[] ic = {R.drawable.ic_home, R.drawable.ic_search, R.drawable.ic_download, R.drawable.ic_more};
    String[] nm = {"الرئيسية", "بحث", "التنزيلات", "المزيد"};
    for (int i = 0; i < 4; i++) {
      final int k = i; LinearLayout it = U.col(this); it.setGravity(Gravity.CENTER_HORIZONTAL); it.setPadding(0, T.dp(this, 8), 0, T.dp(this, 8)); it.setMinimumHeight(T.dp(this, 56));
      FrameLayout pill = new FrameLayout(this); ImageView v = U.icon(this, ic[i], T.muted, 24); pill.addView(v, new FrameLayout.LayoutParams(T.dp(this, 24), T.dp(this, 24), Gravity.CENTER));
      it.addView(pill, new LinearLayout.LayoutParams(T.dp(this, 56), T.dp(this, 30)));
      TextView t = U.tvc(this, nm[i], 12, T.muted, 500); t.setGravity(Gravity.CENTER); t.setPadding(0, T.dp(this, 4), 0, 0); it.addView(t, new LinearLayout.LayoutParams(-2, -2));
      it.setOnClickListener(x -> tab(k)); U.press(it);
      nav.addView(it, new LinearLayout.LayoutParams(0, -2, 1));
    }
    badge = U.tvc(this, "", 11, 0xFFFFFFFF, 700); badge.setGravity(Gravity.CENTER); badge.setBackground(U.bg(this, 0xFFE5484D, 999, 0)); badge.setVisibility(View.GONE);
    FrameLayout dlPill = (FrameLayout) ((LinearLayout) nav.getChildAt(2)).getChildAt(0);
    FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(T.dp(this, 18), T.dp(this, 18), Gravity.TOP | Gravity.END); bp.topMargin = -T.dp(this, 4); dlPill.addView(badge, bp);
    View line = new View(this); line.setBackgroundColor(T.line); navLine = line;
    page.addView(line, U.lp(-1, 1)); page.addView(nav, U.lp(-1, -2));
    shell.addView(page);
    shell.setOnApplyWindowInsetsListener((v, in) -> {
      int top = in.getSystemWindowInsetTop(), bot = in.getSystemWindowInsetBottom();
      insetTop = top; insetBot = bot; applyInsets();
      return in;
    });
    tabs[0] = mk(new HomeScreen()); tabs[1] = mk(new SearchScreen()); tabs[2] = mk(new DownloadsScreen()); tabs[3] = mk(new MoreScreen());
    buildSplash();
    setContentView(shell);
    int t0 = getIntent().getIntExtra("tab", b != null ? b.getInt("tab", 0) : savedTab); tab(Math.max(0, Math.min(3, t0)));
    Dl.load(this); Dl.listeners.add(badgeLis); badgeLis.run();
    CheckJob.schedule(this);
  }
  int insetTop, insetBot;
  void applyInsets() { boolean root = stack.isEmpty(); page.setPadding(0, insetTop, 0, root ? 0 : insetBot); nav.setPadding(0, 0, 0, insetBot); nav.setVisibility(root ? View.VISIBLE : View.GONE); if (navLine != null) navLine.setVisibility(root ? View.VISIBLE : View.GONE); }
  View navLine;
  TextView badge;
  final Runnable badgeLis = () -> {
    try { int n = 0; synchronized (Dl.class) { for (Dl.Rec r : Dl.recs) if (r.state == Dl.RUNNING || r.state == Dl.QUEUED) n++; } if (badge != null) { badge.setText(String.valueOf(n)); badge.setVisibility(n > 0 ? View.VISIBLE : View.GONE); } } catch (Throwable t) { }
  };
  @Override protected void onDestroy() {
    // hide the visible screen so its listeners (Dl.listeners) do not leak across recreate/destroy
    try { Screen vis = stack.isEmpty() ? (cur >= 0 && cur < tabs.length ? tabs[cur] : null) : stack.get(stack.size() - 1); if (vis != null && vis.view != null) vis.onHide(); } catch (Throwable t) { }
    Dl.listeners.remove(badgeLis); super.onDestroy();
  }
  void bars(boolean darkTheme) {
    try { androidx.core.view.WindowInsetsControllerCompat c = androidx.core.view.WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()); c.setAppearanceLightStatusBars(!darkTheme); c.setAppearanceLightNavigationBars(!darkTheme); } catch (Throwable t) { }
  }
  Screen mk(Screen s) { s.a = this; return s; }
  /** Splash (spec 8.1): always dark, mark 128, wordmark, descriptor, 4px progress, 1 second at most. */
  void buildSplash() {
    bars(true);
    FrameLayout s = new FrameLayout(this);
    android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(); g.setGradientType(android.graphics.drawable.GradientDrawable.RADIAL_GRADIENT);
    g.setGradientRadius(T.dp(this, 360)); g.setGradientCenter(0.5f, 0.45f); g.setColors(new int[]{0xFF0C2E1B, 0xFF07130E}); s.setBackground(g);
    LinearLayout col = U.col(this); col.setGravity(Gravity.CENTER_HORIZONTAL);
    ImageView h = new ImageView(this); h.setImageResource(R.drawable.brand_mark);
    col.addView(h, new LinearLayout.LayoutParams(T.dp(this, 128), T.dp(this, 128)));
    col.addView(wordmark(this, 64, true), U.lpm(-2, -2, 28));
    TextView d = U.tv(this, "متجر التطبيقات العربي", 14, 0xFF8FA89A, 400, 20); col.addView(d, U.lpm(-2, -2, 12));
    FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER); cp.bottomMargin = T.dp(this, 40); s.addView(col, cp);
    final U.Bar bar = new U.Bar(this, 0xFF133022, 0xFF22C55E, T.dp(this, 2));
    FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(T.dp(this, 140), T.dp(this, 4), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL); bp.bottomMargin = T.dp(this, 56); s.addView(bar, bp);
    splash = s; shell.addView(s, new FrameLayout.LayoutParams(-1, -1));
    boolean calm = U.calm(this);
    android.animation.ValueAnimator va = android.animation.ValueAnimator.ofFloat(0, 1); va.setDuration(calm ? 1 : 800); va.addUpdateListener(x -> bar.set((float) x.getAnimatedValue()));
    va.start();
    s.postDelayed(() -> { try { bars(T.dark); s.animate().alpha(0).setDuration(calm ? 0 : 200).withEndAction(() -> { shell.removeView(s); Interstitial.maybeShow(this); }).start(); } catch (Throwable t) { shell.removeView(s); } }, calm ? 50 : 800);
  }
  /** Brand wordmark (vector, supplied by the designer). */
  static android.widget.ImageView wordmark(android.content.Context c, float heightDp, boolean onDark) {
    android.widget.ImageView v = new android.widget.ImageView(c);
    v.setImageResource(onDark || T.dark ? R.drawable.brand_wordmark_dark : R.drawable.brand_wordmark_light);
    v.setAdjustViewBounds(true); v.setScaleType(android.widget.ImageView.ScaleType.FIT_START);
    v.setLayoutParams(new LinearLayout.LayoutParams((int) (T.dp(c, heightDp) * 3750f / 1560f), T.dp(c, heightDp)));
    return v;
  }
  View viewOf(Screen s) {
    if (s.view == null) {
      try { s.view = s.create(); }
      catch (Throwable t) { android.util.Log.e("EBEK", "screen create", t); s.view = U.errorView(this, "تعذر فتح هذه الصفحة", () -> { s.view = null; showStackTop(); }); }
    }
    return s.view;
  }
  void tab(int i) {
    if (!stack.isEmpty()) {
      // only the top of the stack is visible (push hides the previous one); hide it before dropping the stack
      try { Screen top = stack.get(stack.size() - 1); if (top.view != null) top.onHide(); } catch (Throwable t) { }
      stack.clear();
    } else {
      Screen old = tabs[cur]; try { if (old != null && old.view != null) old.onHide(); } catch (Throwable t) { }
    }
    cur = i; savedTab = i; showStackTop();
    for (int k = 0; k < nav.getChildCount(); k++) {
      LinearLayout it = (LinearLayout) nav.getChildAt(k); boolean on = k == i;
      FrameLayout pill = (FrameLayout) it.getChildAt(0);
      pill.setBackground(on ? U.bg(this, T.tint, 999, 0) : null);
      ((ImageView) pill.getChildAt(0)).setColorFilter(on ? T.link : T.muted);
      TextView t = (TextView) it.getChildAt(1); t.setTextColor(on ? T.link : T.muted); t.setTypeface(T.face(on ? 700 : 500));
    }
  }
  void showStackTop() { showTop(false); }
  void showTop(boolean animate) {
    Screen s = stack.isEmpty() ? tabs[cur] : stack.get(stack.size() - 1);
    content.removeAllViews();
    View v = viewOf(s); if (v.getParent() != null) ((ViewGroup) v.getParent()).removeView(v);
    int mw = T.dp(this, T.MAXW), sw = getResources().getDisplayMetrics().widthPixels; content.addView(v, new FrameLayout.LayoutParams(Math.min(mw, sw), -1, Gravity.CENTER_HORIZONTAL));
    applyInsets();
    if (animate && !U.calm(this)) { v.setTranslationX(sw); v.animate().translationX(0).setDuration(220).start(); } else v.setTranslationX(0);
    try { s.onShow(); } catch (Throwable t) { android.util.Log.e("EBEK", "onShow", t); }
  }
  void refreshTitle() { }
  void push(Screen s) {
    Screen prev = stack.isEmpty() ? tabs[cur] : stack.get(stack.size() - 1); try { prev.onHide(); } catch (Throwable t) { }
    s.a = this; stack.add(s); showTop(true);
  }
  void pop() { onBackPressed(); }
  @Override public void onBackPressed() {
    Screen s = stack.isEmpty() ? tabs[cur] : stack.get(stack.size() - 1);
    if (s.onBack()) return;
    if (!stack.isEmpty()) { s.onHide(); stack.remove(stack.size() - 1); showStackTop(); return; }
    if (cur != 0) { tab(0); return; }
    super.onBackPressed();
  }
  @Override protected void onNewIntent(android.content.Intent i) { super.onNewIntent(i); setIntent(i); if (i.hasExtra("tab")) tab(i.getIntExtra("tab", 0)); }
  @Override protected void onResume() {
    super.onResume();
    long pid = T.p(this).getLong("pending_install", 0);
    if (pid != 0 && getPackageManager().canRequestPackageInstalls()) {
      T.p(this).edit().putLong("pending_install", 0).apply();
      if (!stack.isEmpty() && stack.get(stack.size() - 1) instanceof InstallPermScreen) { stack.remove(stack.size() - 1); showStackTop(); }
      Dl.load(this); Dl.Rec r = Dl.find(pid); if (r != null) Installer.install(this, r);
    }
  }
  @Override protected void onSaveInstanceState(Bundle o) { super.onSaveInstanceState(o); o.putInt("tab", cur); }
  @Override public void onConfigurationChanged(Configuration c) { super.onConfigurationChanged(c); if (T.p(this).getInt("theme", 0) == 0) recreate(); }
  /** The system picker hands back one image the user chose: no storage permission is needed or asked. */
  static final int PICK = 4711; java.util.function.Consumer<android.net.Uri> pickCb;
  void pickImage(java.util.function.Consumer<android.net.Uri> cb) {
    pickCb = cb;
    try { Intent i = new Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE); startActivityForResult(Intent.createChooser(i, "اختار صورة الإيصال"), PICK); }
    catch (Throwable t) { pickCb = null; Toast.makeText(this, "لا يوجد تطبيق لاختيار الصور", Toast.LENGTH_SHORT).show(); }
  }
  @Override protected void onActivityResult(int req, int res, Intent data) {
    super.onActivityResult(req, res, data);
    if (req == PICK && res == RESULT_OK && data != null && data.getData() != null && pickCb != null) { java.util.function.Consumer<android.net.Uri> cb = pickCb; pickCb = null; cb.accept(data.getData()); }
  }
  void askNotifPermission() {
    if (Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED) return;
    if (T.p(this).getBoolean("notif_asked", false)) return;
    T.p(this).edit().putBoolean("notif_asked", true).apply();
    LinearLayout box = U.col(this); box.setPadding(T.dp(this, 24), T.dp(this, 24), T.dp(this, 24), T.dp(this, 16)); box.setBackground(U.bg(this, T.surface, 24, T.line));
    box.addView(U.tv(this, "نخبرك عند اكتمال التنزيل وعند توفر تحديث لتطبيقاتك", 17, T.text, 700, 26));
    LinearLayout row = U.row(this);
    final android.app.Dialog d = new android.app.Dialog(this); d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE); d.setContentView(box);
    d.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
    row.addView(U.button(this, "تفعيل الإشعارات", 0, false, v -> { d.dismiss(); requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 7); }), new LinearLayout.LayoutParams(0, -2, 1));
    TextView later = U.button(this, "لاحقاً", 2, false, v -> d.dismiss()); LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2); lp.setMarginStart(T.dp(this, 8)); row.addView(later, lp);
    box.addView(row, U.lpm(-1, -2, 20)); d.show();
  }
}
