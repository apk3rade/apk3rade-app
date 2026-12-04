package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.*;

/** إضافات كومانجو: the browser's identity (flat, calm blue) over the store's own surfaces. The store lists; Comango downloads, verifies the signature and installs. */
final class ExtensionsScreen extends Screen {
  static int blue() { return T.dark ? 0xFF5B9CF8 : 0xFF1D5FD0; }
  static int blueTint() { return T.dark ? 0x265B9CF8 : 0x1A1D5FD0; }
  static int blueBand() { return T.dark ? 0xFF0F2038 : 0xFFE4EDFB; }
  List<Ext.Item> items; String err; LinearLayout body; boolean installed, forced;
  ExtensionsScreen() { }
  ExtensionsScreen(List<Ext.Item> fixture, boolean comango) { items = fixture; installed = comango; forced = true; }
  @Override View create() {
    Context c = a; LinearLayout page = U.col(c); page.setBackgroundColor(T.bg);
    page.addView(U.appBar(c, "إضافات كومانجو", () -> a.pop(), 0, null));
    ScrollView sv = new ScrollView(c); body = U.col(c); body.setPadding(T.dp(c, 16), T.dp(c, 4), T.dp(c, 16), T.dp(c, 24)); sv.addView(body);
    page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    installed = installed || Ext.comangoInstalled(c); render();
    if (items == null) Ext.load(new Net.Cb<List<Ext.Item>>() { public void ok(List<Ext.Item> l) { items = l; render(); } public void fail(String e) { err = e; render(); } });
    return page;
  }
  @Override void onShow() { if (view != null) { boolean now = Ext.comangoInstalled(a); if (!forced && now != installed) { installed = now; render(); } } }
  void render() {
    if (body == null) return; Context c = a; body.removeAllViews();
    // identity band
    LinearLayout band = U.row(c); band.setPadding(T.dp(c, 14), T.dp(c, 14), T.dp(c, 14), T.dp(c, 14)); band.setBackground(U.bg(c, blueBand(), 16, 0));
    FrameLayout tile = new FrameLayout(c); tile.setBackground(U.bg(c, 0xFF233750, 14, 0));
    tile.addView(U.icon(c, R.drawable.ic_wolf, 0xFFE6EDF6, 34), new FrameLayout.LayoutParams(T.dp(c, 34), T.dp(c, 34), Gravity.CENTER));
    band.addView(tile, new LinearLayout.LayoutParams(T.dp(c, 48), T.dp(c, 48)));
    LinearLayout bm = U.col(c); bm.setPaddingRelative(T.dp(c, 12), 0, 0, 0);
    bm.addView(Ext.t(c, "كومانجو", 17, T.text, 700, 24));
    bm.addView(Ext.t(c, installed ? "المتصفح مثبّت على جهازك" : "المتصفح غير مثبّت. الإضافات تعمل داخله فقط.", 13, T.muted, 500, 19));
    band.addView(bm, new LinearLayout.LayoutParams(0, -2, 1)); body.addView(band);
    if (!installed) {
      TextView ib = pill("تثبيت كومانجو من المتجر", true, v -> a.push(new DetailScreen(Ext.COMANGO_PKG, null)));
      body.addView(ib, U.lpm(-1, T.dp(c, 48), 10));
    }
    body.addView(Ext.t(c, "تعمل كل إضافة داخل كومانجو. يحمّلها المتصفح بنفسه ويتحقق من توقيعها قبل التثبيت ويرفض أي إضافة غير موقّعة.", 13, T.muted, 400, 20), U.lpm(-2, -2, 12));
    TextView h = Ext.t(c, "الإضافات المتاحة", 17, T.text, 700, 24); body.addView(h, U.lpm(-2, -2, 18));
    if (items == null && err == null) { body.addView(Ext.t(c, "جارٍ التحميل", 14, T.muted, 400), U.lpm(-2, -2, 10)); return; }
    if (items == null) { body.addView(U.errorView(c, "تعذّر تحميل الإضافات", () -> { err = null; render(); Ext.load(new Net.Cb<List<Ext.Item>>() { public void ok(List<Ext.Item> l) { items = l; render(); } public void fail(String e) { err = e; render(); } }); }), U.lp(-1, -2)); return; }
    if (items.isEmpty()) { body.addView(Ext.t(c, "لا توجد إضافات منشورة بعد.", 14, T.muted, 400), U.lpm(-2, -2, 10)); return; }
    for (Ext.Item x : items) body.addView(card(x), U.lpm(-1, -2, 10));
  }
  TextView pill(String s, boolean solid, View.OnClickListener l) {
    Context c = a; TextView t = Ext.t(c, s, 14.5f, solid ? (T.dark ? 0xFF07121F : 0xFFFFFFFF) : blue(), 700);
    t.setGravity(Gravity.CENTER); t.setTextAlignment(View.TEXT_ALIGNMENT_CENTER); t.setPadding(T.dp(c, 16), 0, T.dp(c, 16), 0); t.setMinHeight(T.dp(c, 48));
    t.setBackground(U.bg(c, solid ? blue() : blueTint(), 14, 0)); t.setOnClickListener(l); U.press(t); return t;
  }
  View card(final Ext.Item x) {
    Context c = a; LinearLayout k = U.col(c); k.setPadding(T.dp(c, 14), T.dp(c, 14), T.dp(c, 14), T.dp(c, 14)); k.setBackground(U.bg(c, T.surface, 16, T.line));
    LinearLayout top = U.row(c);
    FrameLayout ic = new FrameLayout(c); ic.setBackground(U.bg(c, 0xFF233750, 12, 0));
    if (!x.icon.isEmpty() && !x.icon.toLowerCase().matches(".*\\.svg(\\?.*)?$")) { ImageView im = new ImageView(c); im.setScaleType(ImageView.ScaleType.FIT_CENTER); Net.image(im, x.icon, 192); ic.addView(im, new FrameLayout.LayoutParams(-1, -1)); }
    else ic.addView(U.icon(c, R.drawable.ic_wolf, 0xFFE6EDF6, 34), new FrameLayout.LayoutParams(T.dp(c, 34), T.dp(c, 34), Gravity.CENTER));
    top.addView(ic, new LinearLayout.LayoutParams(T.dp(c, 52), T.dp(c, 52)));
    LinearLayout m = U.col(c); m.setPaddingRelative(T.dp(c, 12), 0, 0, 0);
    m.addView(Ext.t(c, x.name, 16, T.text, 700, 22));
    String meta = (x.version.isEmpty() ? "" : "الإصدار " + x.version) + (Ext.size(x.size).isEmpty() ? "" : (x.version.isEmpty() ? "" : " · ") + Ext.size(x.size));
    if (!meta.isEmpty()) m.addView(Ext.t(c, meta, 13, T.muted, 500, 18));
    top.addView(m, new LinearLayout.LayoutParams(0, -2, 1)); k.addView(top);
    if (!x.summary.isEmpty()) k.addView(Ext.t(c, x.summary, 13.5f, T.text, 400, 21), U.lpm(-2, -2, 10));
    if (!x.minBrowser.isEmpty()) k.addView(Ext.t(c, "يتطلب كومانجو " + x.minBrowser + " أو أحدث", 12.5f, T.muted, 500, 18), U.lpm(-2, -2, 10));
    if (!x.perms.isEmpty()) {
      k.addView(Ext.t(c, "الأذونات التي تطلبها", 12.5f, T.muted, 500, 18), U.lpm(-2, -2, 10));
      for (String p : x.perms) { TextView t = Ext.t(c, p, 13.5f, T.text, 500, 20); k.addView(t, U.lpm(-2, -2, 3)); }
    }
    LinearLayout acts = U.row(c);
    TextView go = pill(installed ? "تثبيت في كومانجو" : "يلزم تثبيت كومانجو", installed, v -> install(x));
    if (!installed) { go.setAlpha(0.6f); go.setOnClickListener(v -> a.push(new DetailScreen(Ext.COMANGO_PKG, null))); }
    acts.addView(go, new LinearLayout.LayoutParams(0, -2, 1));
    if (!x.url.isEmpty()) { TextView more = pill("التفاصيل", false, v -> a.push(new WebScreen(x.name, x.url))); LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-2, -2); mp.setMarginStart(T.dp(c, 8)); acts.addView(more, mp); }
    k.addView(acts, U.lpm(-1, -2, 12));
    return k;
  }
  /** Hand the https .cgx to Comango only; it downloads the detached .sig and verifies it. The store never installs or verifies. */
  void install(Ext.Item x) {
    if (!Net.trusted(x.cgx)) { Toast.makeText(a, "رابط الإضافة غير موثوق", Toast.LENGTH_SHORT).show(); return; }
    try { Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(x.cgx)); i.setPackage(Ext.COMANGO_PKG); a.startActivity(i); }
    catch (Throwable t) { Toast.makeText(a, "تعذّر فتح كومانجو", Toast.LENGTH_SHORT).show(); }
  }
}
