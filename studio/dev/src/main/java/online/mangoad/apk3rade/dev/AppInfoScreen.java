package online.mangoad.apk3rade.dev;

import android.content.*;
import android.view.View;
import android.widget.*;
import java.util.*;
import online.mangoad.core.*;
import online.mangoad.apk3rade.dev.DevData.*;

/** «بيانات التطبيق»: everything the API returns about one app that the six hub tabs do not show. Read-only, real fields only. */
final class AppInfoScreen extends DScreen {
  final App app; final HubScreen hub; LinearLayout body; final Set<Integer> open = new HashSet<>();
  AppInfoScreen(App x, HubScreen h) { app = x; hub = h; }
  @Override View create() {
    LinearLayout page = U.col(a); page.setBackgroundColor(DT.bg);
    page.addView(U.appBar(a, "بيانات التطبيق", () -> a.pop(), 0, null));
    ScrollView sv = new ScrollView(a); body = U.col(a); body.setPadding(T.dp(a, 16), T.dp(a, 8), T.dp(a, 16), T.dp(a, 24)); sv.addView(body);
    page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    render();
    Net.async(() -> DevData.api.app(app.pkg), new Net.Cb<App>() { public void ok(App d) { copyFrom(d); render(); } public void fail(String e) { } });
    return page;
  }
  void copyFrom(App d) { app.versions = d.versions; app.detailed = true; app.cpuArch = d.cpuArch; app.offline = d.offline; app.adfree = d.adfree; app.createdAt = d.createdAt; app.minAndroid = d.minAndroid; app.youtubeUrl = d.youtubeUrl; app.reviewStatus = d.reviewStatus; app.adminNote = d.adminNote; app.needsAttention = d.needsAttention; app.updatedAt = d.updatedAt; }
  void render() {
    if (body == null) return; body.removeAllViews();
    // header: icon + name
    LinearLayout h = U.row(a); h.setGravity(android.view.Gravity.CENTER_VERTICAL);
    h.addView(V.iconTile(a, app.name, 44, app.icon), new LinearLayout.LayoutParams(T.dp(a, 44), T.dp(a, 44)));
    LinearLayout hm = U.col(a); hm.setPaddingRelative(T.dp(a, 10), 0, 0, 0);
    hm.addView(V.tv(a, app.name, 16.5f, DT.text, 700, 22)); hm.addView(V.tv(a, app.category.isEmpty() ? "بلا تصنيف" : app.category, 12.5f, DT.muted, 500, 18));
    h.addView(hm, new LinearLayout.LayoutParams(0, -2, 1)); body.addView(h);
    // review state
    body.addView(V.sectionHead(a, "حالة المراجعة", null, null), U.lpm(-1, -2, 14));
    String rv = app.reviewStatus == null ? "" : app.reviewStatus;
    boolean rej = rv.equals("rejected") || app.needsAttention;
    LinearLayout st = U.col(a); st.setPadding(T.dp(a, 14), T.dp(a, 12), T.dp(a, 14), T.dp(a, 12)); st.setBackground(V.bgd(a, rej ? DT.badT : DT.surface, 16, rej ? 0 : DT.line));
    LinearLayout sr = U.row(a); sr.setGravity(android.view.Gravity.CENTER_VERTICAL);
    sr.addView(V.tv(a, rej ? "مرفوض، يحتاج تعديلك" : rv.equals("approved") ? "تمت الموافقة" : rv.equals("pending") ? "قيد المراجعة" : app.status, 15, rej ? DT.bad : DT.text, 700, 22), new LinearLayout.LayoutParams(0, -2, 1));
    sr.addView(V.statusPill(a, app.status)); st.addView(sr);
    if (rej) {
      if (!app.adminNote.isEmpty()) { st.addView(V.tv(a, "سبب الرفض", 12.5f, DT.muted, 500, 18), U.lpm(-2, -2, 8)); st.addView(V.tv(a, app.adminNote, 14, DT.text, 400, 22), U.lpm(-2, -2, 2)); }
      st.addView(V.secBtn(a, "تعديل وإعادة الإرسال", v -> { a.pop(); if (hub != null) hub.select(2); }), U.lpm(-1, T.dp(a, 44), 10));
    } else st.addView(V.tv(a, "لا توجد ملاحظات من المراجعة.", 13, DT.muted, 400, 20), U.lpm(-2, -2, 6));
    body.addView(st, U.lpm(-1, -2, 4));
    // identity and links
    body.addView(V.sectionHead(a, "الحزمة والروابط", null, null), U.lpm(-1, -2, 16));
    LinearLayout g = card();
    g.addView(info("اسم الحزمة", app.pkg, true, R.drawable.ic_file, "نسخ", () -> copy("اسم الحزمة", app.pkg)));
    if (!app.url.isEmpty()) { g.addView(sep()); g.addView(info("صفحة التطبيق في المتجر", app.url, true, R.drawable.ic_share, "مشاركة", () -> share(app.url))); }
    if (!app.youtubeUrl.isEmpty()) { g.addView(sep()); g.addView(info("فيديو تعريفي", app.youtubeUrl, true, R.drawable.ic_play, "فتح", () -> view(app.youtubeUrl))); }
    body.addView(g, U.lpm(-1, -2, 4));
    if (!app.url.isEmpty()) body.addView(V.secBtn(a, "فتح الصفحة في المتجر", v -> view(app.url)), U.lpm(-1, T.dp(a, 48), 10));
    // technical
    body.addView(V.sectionHead(a, "المواصفات", null, null), U.lpm(-1, -2, 16));
    LinearLayout t = card();
    List<String[]> rows = new ArrayList<>();
    rows.add(new String[]{"الإصدار الحالي", V.n(app.version)});
    if (app.sizeMb > 0) rows.add(new String[]{"الحجم", V.n(String.format(Locale.US, "%.1f", app.sizeMb)) + " ميجا"});
    if (!app.minAndroid.isEmpty() && !app.minAndroid.equals("null")) rows.add(new String[]{"أقل إصدار أندرويد", V.n(app.minAndroid)});
    if (!app.cpuArch.isEmpty()) rows.add(new String[]{"المعالج", app.cpuArch});
    if (app.offline >= 0) rows.add(new String[]{"يعمل بدون إنترنت", app.offline == 1 ? "نعم" : "لا"});
    if (app.adfree >= 0) rows.add(new String[]{"بدون إعلانات", app.adfree == 1 ? "نعم" : "لا"});
    if (!app.createdAt.isEmpty()) rows.add(new String[]{"تاريخ الإضافة", DevData.date(app.createdAt)});
    if (!app.updatedAt.isEmpty()) rows.add(new String[]{"آخر تحديث", DevData.date(app.updatedAt)});
    rows.add(new String[]{"التنزيلات", V.n(app.downloads)});
    rows.add(new String[]{"التقييم", app.ratingCount == 0 ? "لا تقييمات بعد" : V.n(String.format(Locale.US, "%.1f", app.rating)) + " من " + V.n(app.ratingCount) + " تقييم"});
    for (int i = 0; i < rows.size(); i++) { if (i > 0) t.addView(sep()); t.addView(info(rows.get(i)[0], rows.get(i)[1], false, 0, null, null)); }
    body.addView(t, U.lpm(-1, -2, 4));
    // version history
    body.addView(V.sectionHead(a, "سجل الإصدارات", null, null), U.lpm(-1, -2, 16));
    if (!app.detailed) body.addView(V.tv(a, "جارٍ التحميل", 14, DT.muted, 400), U.lpm(-2, -2, 8));
    else if (app.versions.isEmpty()) body.addView(V.tv(a, "لا توجد إصدارات مسجّلة بعد.", 14, DT.muted, 400), U.lpm(-2, -2, 8));
    else { LinearLayout vl = card(); for (int i = 0; i < app.versions.size(); i++) { if (i > 0) vl.addView(sep()); vl.addView(ver(i, app.versions.get(i))); } body.addView(vl, U.lpm(-1, -2, 4)); }
  }
  LinearLayout card() { LinearLayout c = U.col(a); c.setBackground(V.bgd(a, DT.surface, 16, DT.line)); return c; }
  View sep() { View v = new View(a); v.setBackgroundColor(DT.line); LinearLayout.LayoutParams p = U.lp(-1, 1); p.setMarginStart(T.dp(a, 14)); p.setMarginEnd(T.dp(a, 14)); v.setLayoutParams(p); return v; }
  /** Label above value (always stacked, so nothing collides at large text). An optional action sits at the end. */
  View info(String label, String value, boolean ltr, int icon, String actLabel, Runnable act) {
    LinearLayout r = U.row(a); r.setGravity(android.view.Gravity.CENTER_VERTICAL); r.setPadding(T.dp(a, 14), T.dp(a, 10), T.dp(a, 8), T.dp(a, 10)); r.setMinimumHeight(T.dp(a, 52));
    LinearLayout m = U.col(a);
    m.addView(V.tv(a, label, 12.5f, DT.muted, 500, 18));
    TextView v = V.tv(a, ltr ? value.replaceFirst("^https?://", "") : value, 14.5f, DT.text, 600, 21); if (ltr) { v.setTextDirection(View.TEXT_DIRECTION_LTR); v.setGravity(android.view.Gravity.START); v.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START); }
    m.addView(v, U.lpm(-2, -2, 2));
    r.addView(m, new LinearLayout.LayoutParams(0, -2, 1));
    if (act != null) {
      FrameLayout b = new FrameLayout(a); b.setContentDescription(actLabel); b.addView(U.icon(a, icon, DT.accText, 20), new FrameLayout.LayoutParams(T.dp(a, 20), T.dp(a, 20), android.view.Gravity.CENTER));
      b.setOnClickListener(x -> act.run()); U.press(b); LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(T.dp(a, 48), T.dp(a, 48)); bp.setMarginStart(T.dp(a, 4)); r.addView(b, bp);
    }
    return r;
  }
  /** One version: header row (version · date · size) that expands to the changelog. */
  View ver(int i, Ver v) {
    LinearLayout w = U.col(a);
    LinearLayout r = U.row(a); r.setGravity(android.view.Gravity.CENTER_VERTICAL); r.setPadding(T.dp(a, 14), T.dp(a, 10), T.dp(a, 10), T.dp(a, 10)); r.setMinimumHeight(T.dp(a, 56));
    LinearLayout m = U.col(a);
    m.addView(V.tv(a, "الإصدار " + V.n(v.version) + (v.code > 0 ? " · رقم " + V.n(v.code) : ""), 14.5f, DT.text, 700, 21));
    String meta = v.date + (v.sizeMb > 0 ? (v.date.isEmpty() ? "" : " · ") + V.n(String.format(Locale.US, "%.1f", v.sizeMb)) + " ميجا" : "");
    if (!meta.isEmpty()) m.addView(V.tv(a, meta, 13, DT.muted, 500, 18));
    r.addView(m, new LinearLayout.LayoutParams(0, -2, 1));
    if (v.current) r.addView(V.pill(a, "الحالي", DT.ok, DT.okT));
    boolean has = v.notes != null && !v.notes.isEmpty() && !v.notes.equals("null"), on = open.contains(i);
    if (has) { ImageView ch = U.icon(a, R.drawable.ic_chev_left, DT.muted, 20); ch.setRotation(on ? 90 : 0); LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(T.dp(a, 20), T.dp(a, 20)); cp.setMarginStart(T.dp(a, 8)); r.addView(ch, cp); }
    w.addView(r);
    if (has && on) { TextView n = V.tv(a, v.notes, 13.5f, DT.text, 400, 21); n.setPadding(T.dp(a, 14), 0, T.dp(a, 14), T.dp(a, 12)); w.addView(n); }
    if (has) { r.setOnClickListener(x -> { if (!open.remove(i)) open.add(i); render(); }); U.press(r); }
    return w;
  }
  void copy(String label, String text) { try { ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE); cm.setPrimaryClip(ClipData.newPlainText(label, text)); Toast.makeText(a, "تم النسخ", Toast.LENGTH_SHORT).show(); } catch (Throwable t) { } }
  void share(String url) { try { Intent i = new Intent(Intent.ACTION_SEND); i.setType("text/plain"); i.putExtra(Intent.EXTRA_TEXT, url); a.startActivity(Intent.createChooser(i, "مشاركة")); } catch (Throwable t) { } }
  void view(String url) { try { a.startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))); } catch (Throwable t) { } }
}
