package online.mangoad.apk3rade;

import android.Manifest;
import android.app.Activity;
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
  FrameLayout content, shell; LinearLayout nav, topBar, page; View splash;
  TextView barTitle; View backBtn;
  Screen[] tabs = new Screen[5]; int cur = 0; final ArrayList<Screen> stack = new ArrayList<>();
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
    getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    shell = new FrameLayout(this); shell.setBackgroundColor(T.bar);
    page = U.col(this); page.setBackgroundColor(T.bg);
    topBar = U.row(this); topBar.setBackgroundColor(T.bar); topBar.setPadding(T.dp(this, 8), T.dp(this, 10), T.dp(this, 16), T.dp(this, 12));
    backBtn = U.icon(this, R.drawable.ic_back, 0xFFFFFFFF, 24); backBtn.setPadding(T.dp(this, 6), T.dp(this, 6), T.dp(this, 6), T.dp(this, 6));
    backBtn.setVisibility(View.GONE); backBtn.setOnClickListener(v -> onBackPressed());
    topBar.addView(backBtn, U.lp(T.dp(this, 36), T.dp(this, 36)));
    ImageView logo = new ImageView(this); logo.setImageResource(R.drawable.ic_hex); topBar.addView(logo, U.lp(T.dp(this, 30), T.dp(this, 30)));
    barTitle = U.tv(this, "إيبك عربي", 19, 0xFFFFFFFF, true); barTitle.setPadding(T.dp(this, 10), 0, 0, 0);
    topBar.addView(barTitle);
    page.addView(topBar, U.lp(-1, -2));
    content = new FrameLayout(this); page.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
    nav = U.row(this); nav.setBackgroundColor(T.surface);
    int[] ic = {R.drawable.ic_home, R.drawable.ic_search, R.drawable.ic_heart, R.drawable.ic_download, R.drawable.ic_menu};
    String[] nm = {"الرئيسية", "بحث", "المفضلة", "تحميلاتي", "المزيد"};
    for (int i = 0; i < 5; i++) {
      final int k = i; LinearLayout it = U.col(this); it.setGravity(Gravity.CENTER); it.setPadding(0, T.dp(this, 9), 0, T.dp(this, 9));
      ImageView v = U.icon(this, ic[i], T.sub, 24); it.addView(v); TextView t = U.tv(this, nm[i], 11.5f, T.sub, true); t.setPadding(0, T.dp(this, 3), 0, 0); it.addView(t);
      it.setOnClickListener(x -> { stack.clear(); showStackTop(); tab(k); });
      nav.addView(it, new LinearLayout.LayoutParams(0, -2, 1));
    }
    View line = new View(this); line.setBackgroundColor(T.line);
    page.addView(line, U.lp(-1, 1)); page.addView(nav, U.lp(-1, -2));
    shell.addView(page);
    buildSplash();
    setContentView(shell);
    shell.setOnApplyWindowInsetsListener((v, in) -> {
      int top = in.getSystemWindowInsetTop(), bot = in.getSystemWindowInsetBottom();
      page.setPadding(0, top, 0, bot);
      return in;
    });
    tabs[0] = mk(new HomeScreen()); tabs[1] = mk(new SearchScreen()); tabs[2] = mk(new FavScreen()); tabs[3] = mk(new DownloadsScreen()); tabs[4] = mk(new MoreScreen());
    int t0 = getIntent().getIntExtra("tab", b != null ? b.getInt("tab", 0) : savedTab); tab(t0);
    CheckJob.schedule(this);
  }
  Screen mk(Screen s) { s.a = this; return s; }
  void buildSplash() {
    LinearLayout s = U.col(this); s.setGravity(Gravity.CENTER); s.setBackgroundColor(T.bar);
    ImageView h = new ImageView(this); h.setImageResource(R.drawable.ic_hex); s.addView(h, U.lp(T.dp(this, 110), T.dp(this, 110)));
    TextView n = U.tv(this, "إيبك عربي", 28, 0xFFFFFFFF, true); n.setPadding(0, T.dp(this, 18), 0, T.dp(this, 6)); s.addView(n);
    s.addView(U.tv(this, "متجر التطبيقات العربي", 14, 0xFFB7D9C8, false));
    splash = s; shell.addView(s, new FrameLayout.LayoutParams(-1, -1));
    s.post(() -> s.postDelayed(() -> s.animate().alpha(0).setDuration(250).withEndAction(() -> shell.removeView(s)).start(), 450));
  }
  View viewOf(Screen s) { if (s.view == null) s.view = s.create(); return s.view; }
  void tab(int i) {
    if (!stack.isEmpty()) { stack.clear(); }
    Screen old = tabs[cur]; if (old != null && old.view != null) old.onHide();
    cur = i; savedTab = i; showStackTop();
    for (int k = 0; k < nav.getChildCount(); k++) {
      LinearLayout it = (LinearLayout) nav.getChildAt(k); boolean on = k == i;
      ((ImageView) it.getChildAt(0)).setColorFilter(on ? T.accentText : T.sub); ((TextView) it.getChildAt(1)).setTextColor(on ? T.accentText : T.sub);
    }
  }
  void showStackTop() {
    Screen s = stack.isEmpty() ? tabs[cur] : stack.get(stack.size() - 1);
    content.removeAllViews();
    View v = viewOf(s); if (v.getParent() != null) ((ViewGroup) v.getParent()).removeView(v);
    int mw = T.dp(this, T.MAXW), sw = getResources().getDisplayMetrics().widthPixels; content.addView(v, new FrameLayout.LayoutParams(Math.min(mw, sw), -1, Gravity.CENTER_HORIZONTAL));
    backBtn.setVisibility(stack.isEmpty() ? View.GONE : View.VISIBLE);
    refreshTitle(); s.onShow();
  }
  void refreshTitle() {
    Screen s = stack.isEmpty() ? tabs[cur] : stack.get(stack.size() - 1);
    barTitle.setText(s.title == null || s.title.isEmpty() ? "إيبك عربي" : s.title);
  }
  void push(Screen s) {
    Screen prev = stack.isEmpty() ? tabs[cur] : stack.get(stack.size() - 1); prev.onHide();
    s.a = this; stack.add(s); showStackTop();
  }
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
  void askNotifPermission() {
    if (Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED) return;
    if (T.p(this).getBoolean("notif_asked", false)) return;
    T.p(this).edit().putBoolean("notif_asked", true).apply();
    LinearLayout box = U.col(this); box.setPadding(T.dp(this, T.S5), T.dp(this, T.S5), T.dp(this, T.S5), T.dp(this, T.S3)); box.setBackground(U.bg(this, T.surface, 20, 0));
    box.addView(U.tv(this, "نخبرك عند اكتمال التحميل وعند توفر تحديث لتطبيقاتك", T.BODY + 1, T.text, true));
    LinearLayout row = U.row(this); row.setPadding(0, T.dp(this, T.S4), 0, 0);
    final android.app.Dialog d = new android.app.Dialog(this); d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE); d.setContentView(box);
    d.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
    row.addView(U.button(this, "تفعيل الإشعارات", true, v -> { d.dismiss(); requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 7); }), new LinearLayout.LayoutParams(0, -2, 1));
    TextView later = U.button(this, "لاحقاً", false, v -> d.dismiss()); LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2); lp.setMarginStart(T.dp(this, T.S2)); row.addView(later, lp);
    box.addView(row); d.show();
  }
}
