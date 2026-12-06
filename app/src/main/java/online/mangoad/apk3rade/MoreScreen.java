package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.content.Context;
import android.content.Intent;
import android.graphics.*;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.io.File;

final class MoreScreen extends Screen {
  /** 48x28 switch. On = thumb at the end (left in RTL). */
  static final class Sw extends View {
    boolean on; final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    Sw(Context c, boolean on) { super(c); this.on = on; }
    @Override protected void onMeasure(int w, int h) { setMeasuredDimension(T.dp(getContext(), 48), T.dp(getContext(), 28)); }
    @Override protected void onDraw(Canvas cv) {
      int w = getWidth(), h = getHeight(); p.setStyle(Paint.Style.FILL); p.setColor(on ? T.primary : T.elevated); cv.drawRoundRect(0, 0, w, h, h / 2f, h / 2f, p);
      if (!on) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(T.dp(getContext(), 1)); p.setColor(T.line); cv.drawRoundRect(0.5f, 0.5f, w - 0.5f, h - 0.5f, h / 2f, h / 2f, p); }
      boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL; boolean atRight = rtl ? !on : on; float r = h / 2f - T.dp(getContext(), 3);
      float cx = atRight ? w - h / 2f : h / 2f; p.setStyle(Paint.Style.FILL); p.setColor(on ? (T.dark ? 0xFFFFFFFF : 0xFFFFFFFF) : T.muted); cv.drawCircle(cx, h / 2f, r, p);
    }
  }
  @Override boolean top() { return true; }
  @Override View create() {
    Context c = a;
    LinearLayout page = U.col(c); page.addView(U.appBar(c, "المزيد", null, 0, null));
    ScrollView sv = new ScrollView(c); sv.setClipToPadding(false);
    LinearLayout col = U.col(c); col.setPadding(T.dp(c, 16), 0, T.dp(c, 16), T.dp(c, 24));
    label(col, "الحساب");
    LinearLayout g0 = group(c);
    g0.addView(accountRow(c)); col.addView(g0, U.lp(-1, -2));
    // Comango extensions: the entry exists only while the index answers with at least one extension
    final LinearLayout extSlot = U.col(c); col.addView(extSlot, U.lp(-1, -2));
    java.util.List<Ext.Item> have = Ext.cache; if (have != null && !have.isEmpty()) showExt(extSlot, c);
    else Ext.load(new Net.Cb<java.util.List<Ext.Item>>() { public void ok(java.util.List<Ext.Item> l) { if (!l.isEmpty() && extSlot.getChildCount() == 0) showExt(extSlot, c); } public void fail(String e) { } });
    label(col, "المظهر");
    LinearLayout seg = U.row(c); seg.setBackground(U.bg(c, T.elevated, 12, 0)); seg.setPadding(T.dp(c, 3), T.dp(c, 3), T.dp(c, 3), T.dp(c, 3));
    String[] names = {"تلقائي", "فاتح", "داكن"}; int cur = T.p(c).getInt("theme", 0);
    for (int i = 0; i < 3; i++) {
      final int m = i; boolean on = i == cur; TextView t = U.tv(c, names[i], 15, on ? T.text : T.muted, on ? 600 : 500); t.setGravity(Gravity.CENTER); t.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
      if (on) t.setBackground(U.bg(c, T.surface, 10, T.line));
      t.setOnClickListener(v -> { T.p(c).edit().putInt("theme", m).apply(); a.recreate(); });
      seg.addView(t, new LinearLayout.LayoutParams(0, -1, 1));
    }
    col.addView(seg, U.lp(-1, T.dp(c, 44)));
    label(col, "التنبيهات والتخزين");
    LinearLayout g1 = group(c);
    boolean nOn = T.p(c).getBoolean("notif", true); Sw sw = new Sw(c, nOn);
    LinearLayout r1 = settingRow(c, R.drawable.ic_bell, "إشعارات التحديثات", sw); r1.setOnClickListener(v -> { sw.on = !sw.on; sw.invalidate(); T.p(c).edit().putBoolean("notif", sw.on).apply(); });
    g1.addView(r1); g1.addView(U.divider(c, 16));
    TextView sz = U.tv(c, cacheSize(), 14, T.muted, 400, 20);
    LinearLayout r2 = settingRow(c, R.drawable.ic_trash, "مسح الذاكرة المؤقتة", sz); r2.setOnClickListener(v -> { Net.clearCache(); sz.setText(cacheSize()); Toast.makeText(c, "تم المسح", Toast.LENGTH_SHORT).show(); });
    g1.addView(r2); col.addView(g1, U.lp(-1, -2));
    label(col, "التحديثات");
    LinearLayout g1b = group(c);
    Sw auAll = new Sw(c, AutoUpdate.master(c));
    LinearLayout ra = settingRow(c, R.drawable.ic_refresh, "تحديث تلقائي لكل التطبيقات", auAll);
    ra.setOnClickListener(v -> { auAll.on = !auAll.on; auAll.invalidate(); AutoUpdate.setMaster(c, auAll.on); });
    g1b.addView(ra); g1b.addView(U.divider(c, 16));
    Sw auMob = new Sw(c, AutoUpdate.mobileAllowed(c));
    LinearLayout rb = settingRow(c, R.drawable.ic_download, "التحديث على بيانات الموبايل", auMob);
    rb.setOnClickListener(v -> { auMob.on = !auMob.on; auMob.invalidate(); AutoUpdate.setMobileAllowed(c, auMob.on); });
    g1b.addView(rb); col.addView(g1b, U.lp(-1, -2));
    label(col, "تواصل معنا");
    LinearLayout g2 = group(c);
    g2.addView(link(R.drawable.ic_star, "أعلن معنا", () -> a.push(new AdvertiseScreen()))); g2.addView(U.divider(c, 16));
    g2.addView(link(R.drawable.ic_globe, "زيارة الموقع", () -> a.push(new WebScreen("إيبك عربي", Net.HOME)))); g2.addView(U.divider(c, 16));
    g2.addView(link(R.drawable.ic_info, "الأسئلة الشائعة", () -> a.push(new WebScreen("الأسئلة الشائعة", Net.HOME + "faq")))); g2.addView(U.divider(c, 16));
    g2.addView(link(R.drawable.ic_globe, "المدونة", () -> a.push(new BlogScreen()))); g2.addView(U.divider(c, 16));
    g2.addView(link(R.drawable.ic_chat, "تواصل معنا", () -> a.push(new WebScreen("تواصل معنا", Net.HOME + "contact")))); g2.addView(U.divider(c, 16));
    g2.addView(link(R.drawable.ic_share, "شارك التطبيق مع أصدقائك", () -> { try { Intent i = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "حمّل إيبك عربي، متجر التطبيقات العربي\n" + Net.HOME); a.startActivity(Intent.createChooser(i, "مشاركة")); } catch (Throwable t) { } })); g2.addView(U.divider(c, 16));
    g2.addView(link(R.drawable.ic_star, "قيّم التطبيق", () -> a.push(new DetailScreen(a.getPackageName(), null))));
    col.addView(g2, U.lp(-1, -2));
    label(col, "عن التطبيق");
    LinearLayout g3 = group(c);
    TextView ver = U.tv(c, "الإصدار " + BuildConfigInfo.version(c), 14, T.muted, 400, 20);
    LinearLayout r3 = settingRow(c, R.drawable.ic_info, "عن إيبك عربي", ver); r3.setOnClickListener(v -> a.push(new WebScreen("عن إيبك عربي", Net.HOME + "about"))); g3.addView(r3); g3.addView(U.divider(c, 16));
    g3.addView(link(R.drawable.ic_cube, "سياسة الخصوصية", () -> a.push(new WebScreen("سياسة الخصوصية", Net.HOME + "privacy"))));
    col.addView(g3, U.lp(-1, -2));
    sv.addView(col); page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1)); return page;
  }
  /** Signed out: one way in. Signed in: who you are, and one way out. */
  View accountRow(Context c) {
    final Acct.User u = Acct.user;
    if (u == null) {
      LinearLayout r = settingRow(c, R.drawable.ic_person, "تسجيل الدخول أو إنشاء حساب", U.icon(c, R.drawable.ic_chev_left, T.muted, 16));
      r.setOnClickListener(v -> a.push(new AuthScreen(false, () -> a.tabs[3] = a.mk(new MoreScreen()))));
      return r;
    }
    LinearLayout box = U.col(c);
    LinearLayout top = U.row(c); top.setPadding(T.dp(c, 12), T.dp(c, 12), T.dp(c, 16), T.dp(c, 12));
    FrameLayout av = new FrameLayout(c); av.setBackground(U.bg(c, T.tint, 999, 0));
    av.addView(U.icon(c, R.drawable.ic_person, T.link, 22), new FrameLayout.LayoutParams(T.dp(c, 22), T.dp(c, 22), Gravity.CENTER));
    top.addView(av, new LinearLayout.LayoutParams(T.dp(c, 44), T.dp(c, 44)));
    LinearLayout m = U.col(c); m.setPadding(T.dp(c, 12), 0, T.dp(c, 12), 0);
    m.addView(U.tv(c, u.name.isEmpty() ? "حسابي" : u.name, 16, T.text, 600, 22));
    String line = u.member ? ("عضوية " + planName(u.plan)) : (u.email.isEmpty() ? "حساب مجاني" : u.email);
    m.addView(U.tv(c, line, 12.5f, u.member ? T.gold : T.muted, 500, 18));
    top.addView(m, new LinearLayout.LayoutParams(0, -2, 1));
    box.addView(top);
    box.addView(U.divider(c, 16));
    LinearLayout buys = settingRow(c, R.drawable.ic_cube, "مشترياتي", U.icon(c, R.drawable.ic_chev_left, T.muted, 16));
    buys.setOnClickListener(v -> a.push(new PurchasesScreen()));
    box.addView(buys); box.addView(U.divider(c, 16));
    LinearLayout out = settingRow(c, R.drawable.ic_close, "تسجيل الخروج", null);
    out.setOnClickListener(v -> { Acct.logout(); a.tabs[3] = a.mk(new MoreScreen()); a.tab(3); Toast.makeText(c, "تم تسجيل الخروج", Toast.LENGTH_SHORT).show(); });
    box.addView(out);
    return box;
  }

  static String planName(String plan) {
    if (plan == null) return "";
    switch (plan.toLowerCase(java.util.Locale.US)) {
      case "gold": return "ذهبية";
      case "lite": return "لايت";
      case "silver": return "فضية";
      case "bronze": return "برونزية";
      case "premium": return "مدفوعة";
      default: return plan;
    }
  }

  String cacheSize() {
    long n = 0; for (File d : new File[]{Net.apiDir, Net.imgDir}) { File[] l = d == null ? null : d.listFiles(); if (l != null) for (File x : l) n += x.length(); }
    return n < 100 * 1024 ? "0 ميجا" : Fmt.mega(n / 1048576.0);
  }
  void showExt(LinearLayout slot, Context c) {
    label(slot, "الإضافات"); LinearLayout g = group(c);
    g.addView(link(R.drawable.ic_cube, "إضافات كومانجو", () -> a.push(new ExtensionsScreen()))); slot.addView(g, U.lp(-1, -2));
  }
  void label(LinearLayout col, String s) { TextView t = U.tv(a, s, 13, T.muted, 500, 18); t.setPadding(T.dp(a, 4), 0, 0, T.dp(a, 8)); col.addView(t, U.lpm(-2, -2, 20)); }
  LinearLayout group(Context c) { LinearLayout g = U.col(c); g.setBackground(U.bg(c, T.surface, 16, T.line)); Cards.round(g, 16); return g; }
  LinearLayout settingRow(Context c, int icon, String label, View end) {
    LinearLayout r = U.row(c); r.setMinimumHeight(T.dp(c, 56)); r.setPadding(T.dp(c, 12), 0, T.dp(c, 16), 0);
    FrameLayout tile = new FrameLayout(c); tile.setBackground(U.bg(c, T.tint, 10, 0)); tile.addView(U.icon(c, icon, T.link, 20), new FrameLayout.LayoutParams(T.dp(c, 20), T.dp(c, 20), Gravity.CENTER));
    r.addView(tile, new LinearLayout.LayoutParams(T.dp(c, 36), T.dp(c, 36)));
    TextView t = U.tv(c, label, 16, T.text, 400, 22); t.setPadding(T.dp(c, 12), 0, T.dp(c, 12), 0); r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    if (end != null) r.addView(end); U.press(r); return r;
  }
  View link(int icon, String label, Runnable go) {
    LinearLayout r = settingRow(a, icon, label, U.icon(a, R.drawable.ic_chev_left, T.muted, 16)); r.setOnClickListener(v -> { try { go.run(); } catch (Throwable t) { } }); return r;
  }
}
