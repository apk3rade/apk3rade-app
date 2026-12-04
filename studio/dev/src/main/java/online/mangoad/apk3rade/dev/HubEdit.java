package online.mangoad.apk3rade.dev;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.text.InputType;
import android.view.View;
import android.widget.*;
import java.io.InputStream;
import java.util.*;
import online.mangoad.core.*;
import online.mangoad.apk3rade.dev.DevData.App;

/** التعديل inside the hub (spec screen 4): name, description, category, screenshots, sticky save. Change goes to review; the live version stays up until approval.
 *  Images are picked from the phone, compressed here and uploaded to dev-api upload-image; save-listing only ever receives the returned URLs. */
final class HubEdit extends DScreen {
  final App app; V.Field name, desc; String cat; List<String> shots = new ArrayList<>(); LinearLayout shotRow, cats; TextView shotCount; View fName, fDesc, fIcon, fCats, fShots; View bodyRoot; static final int MAX_SHOTS = 10; List<String> catList; boolean saving;
  ScrollView sc; FrameLayout iconSlot; String iconUrl; boolean iconChanged, iconBusy;
  /** One image in flight. The tile shows its own state until the server answers with a URL. */
  static final class Up { android.net.Uri uri; String err = ""; Up(android.net.Uri u) { uri = u; } }
  final List<Up> ups = new ArrayList<>();
  final String focus;
  HubEdit(App x) { this(x, null); }
  HubEdit(App x, String f) { app = x; cat = x.category; shots.addAll(x.shots); focus = f; }

  @Override View create() {
    LinearLayout page = U.col(a); page.setBackgroundColor(DT.bg);
    ScrollView sv = new ScrollView(a); sc = sv; LinearLayout body = U.col(a); bodyRoot = body; body.setPadding(T.dp(a, 16), T.dp(a, 14), T.dp(a, 16), T.dp(a, 24)); sv.addView(body);
    page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    // icon: picked from the phone, uploaded to upload-image (folder=icons), then sent to save-listing as icon_url
    LinearLayout icRow = U.row(a);
    iconSlot = V.iconTile(a, app.name, 64, app.icon);
    icRow.addView(iconSlot, new LinearLayout.LayoutParams(T.dp(a, 64), T.dp(a, 64)));
    LinearLayout im = U.col(a); im.setPadding(T.dp(a, 12), 0, 0, 0);
    im.addView(V.tv(a, "أيقونة التطبيق", 13, DT.muted, 600, 18));
    TextView change = V.pill(a, "تغيير الأيقونة", DT.accText, DT.accTint);
    change.setPadding(T.dp(a, 12), T.dp(a, 6), T.dp(a, 12), T.dp(a, 6));
    change.setOnClickListener(v -> a.pick("image/*", this)); U.press(change);
    LinearLayout cr = U.row(a); cr.setPadding(0, T.dp(a, 6), 0, 0); cr.addView(change); im.addView(cr);
    im.addView(V.tv(a, "PNG أو JPG أو WebP، حتى 6 ميجابايت.", 12.5f, DT.muted, 400, 18), U.lpm(-2, -2, 6));
    icRow.addView(im); body.addView(icRow); fIcon = icRow;
    name = V.field(a, "اسم التطبيق", app.name, "", InputType.TYPE_CLASS_TEXT, 1, 80); body.addView(name.root, U.lpm(-1, -2, 16)); fName = name.root;
    desc = V.field(a, "الوصف", app.description, "", InputType.TYPE_CLASS_TEXT, 5, 5000); body.addView(desc.root, U.lpm(-1, -2, 14)); fDesc = desc.root;
    body.addView(V.tv(a, "التصنيف", 13, DT.muted, 600), U.lpm(-2, -2, 14));
    cats = U.row(a); body.addView(cats, U.lpm(-1, -2, 6)); fCats = cats;
    Net.async(() -> DevData.api.categories(), new Net.Cb<List<String>>() { public void ok(List<String> l) { catList = l; chips(); } public void fail(String e) { } });
    LinearLayout sh = U.row(a);
    sh.addView(V.tv(a, "لقطات الشاشة", 13, DT.muted, 600));
    sh.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1));
    shotCount = V.tv(a, "", 12.5f, DT.muted, 500); sh.addView(shotCount);
    body.addView(sh, U.lpm(-1, -2, 16));
    body.addView(V.tv(a, "اسحب لإعادة الترتيب · الصورة الأولى هي الغلاف · 9:16", 12.5f, DT.muted, 400, 18), U.lpm(-1, -2, 4));
    shotRow = U.col(a); body.addView(shotRow, U.lpm(-1, -2, 10)); fShots = shotRow;
    shots();
    TextView link = V.tv(a, "أو الصق رابط صورة", 12.5f, DT.accText, 600);
    link.setPadding(0, T.dp(a, 10), 0, T.dp(a, 6)); link.setOnClickListener(v -> addShotByLink()); U.press(link);
    body.addView(link, U.lpm(-2, -2, 2));
    body.addView(V.note(a, "تعديلات الصفحة تذهب للمراجعة قبل ظهورها، ويبقى المحتوى الحالي ظاهراً حتى الموافقة.", false), U.lpm(-1, -2, 16));
    // sticky save
    LinearLayout bar = U.col(a); bar.setBackgroundColor(DT.bg); bar.setPadding(T.dp(a, 16), T.dp(a, 12), T.dp(a, 16), T.dp(a, 12));
    TextView save = V.goldBtn(a, "حفظ التغييرات", null); save.setOnClickListener(v -> save(save)); bar.addView(save, U.lp(-1, T.dp(a, 52)));
    page.addView(bar);
    if (focus != null) sv.post(() -> {
      View t = "icon".equals(focus) ? fIcon : "name".equals(focus) ? fName : "description".equals(focus) ? fDesc
        : "category".equals(focus) ? fCats : "shots".equals(focus) ? fShots : null;
      if (t == null) return;
      sc.smoothScrollTo(0, bodyRoot.getTop() + t.getTop() - T.dp(a, 12));
    });
    if (!app.detailed) Net.async(() -> DevData.api.app(app.pkg), new Net.Cb<App>() { public void ok(App d) { app.description = d.description; app.shots = d.shots; app.category = d.category; app.detailed = true; desc.et.setText(d.description); cat = d.category; shots = new ArrayList<>(d.shots); chips(); shots(); } public void fail(String e) { } });
    return page;
  }
  void chips() {
    if (cats == null || catList == null) return; cats.removeAllViews();
    HorizontalScrollView hs = new HorizontalScrollView(a); hs.setHorizontalScrollBarEnabled(false); LinearLayout row = U.row(a);
    for (String c : catList) {
      TextView ch = U.tvc(a, c, 13, c.equals(cat) ? DT.onAcc : DT.text, 600); ch.setPadding(T.dp(a, 14), T.dp(a, 8), T.dp(a, 14), T.dp(a, 8));
      ch.setBackground(V.bgd(a, c.equals(cat) ? DT.acc : DT.surface, 999, c.equals(cat) ? 0 : DT.line));
      ch.setOnClickListener(v -> { cat = c; chips(); }); U.press(ch);
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2); p.setMarginEnd(T.dp(a, 8)); row.addView(ch, p);
    }
    cats.addView(row);
  }
  void shots() {
    if (shotRow == null) return; shotRow.removeAllViews();
    if (shotCount != null) shotCount.setText(V.n(shots.size()) + " من " + V.n(MAX_SHOTS));
    int sw = a.getResources().getDisplayMetrics().widthPixels, gap = T.dp(a, 8);
    int tw = (sw - T.dp(a, 32) - gap * 2) / 3, th = tw * 16 / 9;
    LinearLayout row = null; int idx = 0;
    for (int i = 0; i < shots.size(); i++, idx++) {
      if (idx % 3 == 0) { row = U.row(a); shotRow.addView(row, U.lpm(-1, -2, idx == 0 ? 0 : 8)); }
      final int k = i; FrameLayout t = tile(tw, th);
      ImageView im = new ImageView(a); im.setScaleType(ImageView.ScaleType.CENTER_CROP);
      t.addView(im, new FrameLayout.LayoutParams(-1, -1)); Net.image(im, shots.get(i), 200);
      if (i == 0) t.addView(coverPill(), tl(android.view.Gravity.TOP | android.view.Gravity.END, 5));
      t.addView(trashChip(() -> { shots.remove(k); shots(); }), tl(android.view.Gravity.TOP | android.view.Gravity.START, 5));
      t.setOnClickListener(v -> shotSheet(k)); U.press(t);
      row.addView(t, cell(tw, th));
    }
    for (int i = 0; i < ups.size(); i++, idx++) {
      if (idx % 3 == 0) { row = U.row(a); shotRow.addView(row, U.lpm(-1, -2, 8)); }
      final Up up = ups.get(i); FrameLayout t = tile(tw, th);
      LinearLayout c = U.col(a); c.setGravity(android.view.Gravity.CENTER); c.setPadding(T.dp(a, 4), 0, T.dp(a, 4), 0);
      if (up.err.isEmpty()) {
        ProgressBar pb = new ProgressBar(a, null, android.R.attr.progressBarStyleSmall);
        pb.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(DT.acc));
        c.addView(pb, new LinearLayout.LayoutParams(T.dp(a, 20), T.dp(a, 20)));
        c.addView(V.tv(a, "جارٍ الرفع", 11.5f, DT.muted, 600), U.lpm(-2, -2, 6));
      } else {
        t.setBackground(V.bgd(a, DT.badT, 12, DT.bad));
        c.addView(U.icon(a, R.drawable.ic_alert, DT.bad, 20));
        c.addView(V.tv(a, "فشل الرفع", 11.5f, DT.bad, 700), U.lpm(-2, -2, 6));
        TextView re = V.tv(a, "إعادة المحاولة", 11.5f, DT.accText, 700);
        re.setOnClickListener(v -> retry(up)); U.press(re);
        c.addView(re, U.lpm(-2, -2, 6));
        t.setOnClickListener(v -> retry(up));
      }
      t.addView(c, new FrameLayout.LayoutParams(-1, -1));
      t.addView(trashChip(() -> { ups.remove(up); shots(); }), tl(android.view.Gravity.TOP | android.view.Gravity.START, 5));
      row.addView(t, cell(tw, th));
    }
    if (shots.size() + ups.size() < MAX_SHOTS) {
      if (idx % 3 == 0) { row = U.row(a); shotRow.addView(row, U.lpm(-1, -2, 8)); }
      FrameLayout t = new FrameLayout(a); t.setBackground(dashed());
      LinearLayout c = U.col(a); c.setGravity(android.view.Gravity.CENTER);
      c.addView(U.icon(a, R.drawable.ic_plus, DT.muted, 22));
      c.addView(V.tv(a, "إضافة", 11.5f, DT.muted, 600), U.lpm(-2, -2, 4));
      t.addView(c, new FrameLayout.LayoutParams(-1, -1));
      t.setOnClickListener(v -> a.pickMulti("image/*", this)); U.press(t);
      row.addView(t, cell(tw, th));
    }
  }
  FrameLayout tile(int w, int h) { FrameLayout t = new FrameLayout(a); t.setBackground(V.bgd(a, DT.elev, 12, DT.line)); t.setClipToOutline(true); return t; }
  LinearLayout.LayoutParams cell(int w, int h) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h); p.setMarginEnd(T.dp(a, 8)); return p; }
  FrameLayout.LayoutParams tl(int gravity, int m) { FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-2, -2, gravity); p.setMargins(T.dp(a, m), T.dp(a, m), T.dp(a, m), T.dp(a, m)); return p; }
  TextView coverPill() { TextView p = U.tvc(a, "الغلاف", 10.5f, DT.onAcc, 700); p.setPadding(T.dp(a, 7), T.dp(a, 2), T.dp(a, 7), T.dp(a, 2)); p.setBackground(V.bgd(a, DT.acc, 999, 0)); return p; }
  View trashChip(Runnable onTap) {
    FrameLayout f = new FrameLayout(a); f.setBackground(V.bgd(a, 0x99000000, 999, 0));
    f.addView(U.icon(a, R.drawable.ic_trash, 0xFFFFFFFF, 12), new FrameLayout.LayoutParams(T.dp(a, 12), T.dp(a, 12), android.view.Gravity.CENTER));
    f.setOnClickListener(v -> onTap.run());
    FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(T.dp(a, 24), T.dp(a, 24), android.view.Gravity.TOP | android.view.Gravity.START); p.setMargins(T.dp(a, 4), T.dp(a, 4), 0, 0);
    f.setLayoutParams(p); return f;
  }
  android.graphics.drawable.GradientDrawable dashed() {
    android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
    g.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE); g.setCornerRadius(T.dp(a, 12));
    g.setStroke(T.dp(a, 1), DT.line, T.dp(a, 4), T.dp(a, 4)); g.setColor(0); return g;
  }
  /** Same file, sent again. A failed upload keeps its tile and its retry until the server answers. */
  void retry(Up up) {
    if (up.uri == null) { ups.remove(up); shots(); return; }
    up.err = ""; shots();
    Net.async(() -> DevData.api.uploadImage(app.pkg, "screenshots", dataUri(a, up.uri, 900, 85)), new Net.Cb<String>() {
      public void ok(String url) { ups.remove(up); shots.add(url); shots(); }
      public void fail(String e) { up.err = e == null ? "تعذّر الرفع" : e; shots(); }
    });
  }
  /** Tap a tile: move it, or drop it. Reorder is buttons, not a drag, so it works one-handed. */
  void shotSheet(int k) {
    LinearLayout box = V.sheetBox(a, "اللقطة " + V.n(k + 1));
    box.addView(V.tv(a, "ترتيب اللقطات يحدد ترتيب ظهورها في صفحة التطبيق.", 13, DT.muted, 400, 20), U.lpm(-1, -2, 2));
    LinearLayout r1 = U.row(a);
    TextView left = V.secBtn(a, "نقل لليمين", v -> { move(k, -1); a.dismissSheet(); });
    TextView right = V.secBtn(a, "نقل لليسار", v -> { move(k, 1); a.dismissSheet(); });
    r1.addView(left, new LinearLayout.LayoutParams(0, -2, 1));
    LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(0, -2, 1); rp.setMarginStart(T.dp(a, 10)); r1.addView(right, rp);
    box.addView(r1, U.lpm(-1, T.dp(a, 48), 12));
    TextView del = V.dangerBtn(a, "إزالة اللقطة", v -> { shots.remove(k); shots(); a.dismissSheet(); });
    box.addView(del, U.lpm(-1, T.dp(a, 52), 8));
    TextView cancel = V.secBtn(a, "إلغاء", v -> a.dismissSheet());
    box.addView(cancel, U.lpm(-1, T.dp(a, 48), 8));
    a.showSheet(box);
  }
  void move(int k, int d) {
    int j = k + d;
    if (j < 0 || j >= shots.size()) return;
    Collections.swap(shots, k, j); shots();
  }
  /** Secondary path for a developer who already hosts the image somewhere. */
  void addShotByLink() {
    LinearLayout box = V.sheetBox(a, "إضافة رابط صورة");
    box.addView(V.tv(a, "لمن عنده رابط صورة جاهز. الرفع من المعرض هو الطريق الأساسي.", 13, DT.muted, 400, 20), U.lpm(-1, -2, 2));
    V.Field f = V.field(a, "رابط الصورة", "", "https://", InputType.TYPE_TEXT_VARIATION_URI, 1, 500); f.et.setTextDirection(View.TEXT_DIRECTION_LTR);
    box.addView(f.root, U.lpm(-1, -2, 8));
    TextView add = V.goldBtn(a, "إضافة", null);
    add.setOnClickListener(v -> {
      String u = f.text();
      if (!u.startsWith("https://") && !u.startsWith("http://")) { f.error("الرابط يجب أن يبدأ بـ https"); return; }
      if (shots.size() + ups.size() >= MAX_SHOTS) { f.error("الحد " + V.n(MAX_SHOTS) + " لقطات"); return; }
      shots.add(u); shots(); a.dismissSheet();
    });
    box.addView(add, U.lpm(-1, T.dp(a, 52), 12));
    a.showSheet(box);
  }
  void save(TextView btn) {
    if (saving) return;
    if (!ups.isEmpty()) { Toast.makeText(a, "انتظر حتى ينتهي رفع اللقطات", Toast.LENGTH_SHORT).show(); return; }
    String t = name.text(), d = desc.text();
    if (t.isEmpty()) { name.error("أدخل اسم التطبيق"); return; }
    saving = true; V.disabled(btn, a);
    final String c = cat; final List<String> s = new ArrayList<>(shots); final String ic = iconChanged ? iconUrl : null;
    Net.async(() -> { DevData.api.saveListing(app.pkg, t.equals(app.name) ? null : t, d.equals(app.description) ? null : d, c.equals(app.category) ? null : c, s.equals(app.shots) ? null : s, ic); return true; }, new Net.Cb<Boolean>() {
      public void ok(Boolean b) { saving = false; iconChanged = false; app.name = t; app.description = d; app.category = c; app.shots = s; Toast.makeText(a, "تم إرسال التعديلات للمراجعة", Toast.LENGTH_LONG).show(); btn.setBackground(V.bgd(a, DT.acc, 14, 0)); btn.setTextColor(DT.onAcc); }
      public void fail(String e) { saving = false; btn.setBackground(V.bgd(a, DT.acc, 14, 0)); btn.setTextColor(DT.onAcc); Toast.makeText(a, e == null ? "تعذّر الحفظ" : e, Toast.LENGTH_LONG).show(); }
    });
  }

  /** Read a picked image, scale it down to maxSide, encode WebP and wrap it as a data URI for upload-image. */
  static String dataUri(android.content.Context c, Uri u, int maxSide, int quality) throws Exception {
    BitmapFactory.Options probe = new BitmapFactory.Options(); probe.inJustDecodeBounds = true;
    try (InputStream in = c.getContentResolver().openInputStream(u)) { BitmapFactory.decodeStream(in, null, probe); }
    if (probe.outWidth <= 0 || probe.outHeight <= 0) throw new RuntimeException("تعذّر قراءة الصورة");
    int sample = 1, longSide = Math.max(probe.outWidth, probe.outHeight);
    while (longSide / (sample * 2) >= maxSide) sample *= 2;
    BitmapFactory.Options d = new BitmapFactory.Options(); d.inSampleSize = sample;
    Bitmap bm;
    try (InputStream in = c.getContentResolver().openInputStream(u)) { bm = BitmapFactory.decodeStream(in, null, d); }
    if (bm == null) throw new RuntimeException("تعذّر قراءة الصورة");
    int w = bm.getWidth(), h = bm.getHeight(), ls = Math.max(w, h);
    if (ls > maxSide) { float f = maxSide / (float) ls; bm = Bitmap.createScaledBitmap(bm, Math.max(1, Math.round(w * f)), Math.max(1, Math.round(h * f)), true); }
    java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
    bm.compress(Bitmap.CompressFormat.WEBP, quality, bo);
    return "data:image/webp;base64," + android.util.Base64.encodeToString(bo.toByteArray(), android.util.Base64.NO_WRAP);
  }

  /** Icon picked from the phone: 192px WebP, uploaded to folder=icons, then sent to save-listing as icon_url. */
  @Override void onPicked(Uri u, String name, long size) {
    if (u == null || iconBusy) return;
    iconBusy = true;
    Toast.makeText(a, "جارٍ رفع الأيقونة…", Toast.LENGTH_SHORT).show();
    Net.async(() -> DevData.api.uploadImage(app.pkg, "icons", dataUri(a, u, 192, 88)), new Net.Cb<String>() {
      public void ok(String url) {
        iconBusy = false; iconUrl = url; iconChanged = true;
        Toast.makeText(a, "الأيقونة جاهزة، احفظ التغييرات لإرسالها", Toast.LENGTH_LONG).show();
      }
      public void fail(String e) { iconBusy = false; Toast.makeText(a, e == null ? "تعذّر رفع الأيقونة" : e, Toast.LENGTH_LONG).show(); }
    });
  }

  /** Screenshots picked from the gallery: each one uploads on its own and lands as a URL in the strip. */
  @Override void onPickedMany(List<Uri> uris) {
    if (uris == null) return;
    for (Uri u : uris) {
      if (u == null) continue;
      if (shots.size() + ups.size() >= MAX_SHOTS) { Toast.makeText(a, "الحد " + V.n(MAX_SHOTS) + " لقطات", Toast.LENGTH_SHORT).show(); break; }
      final Up up = new Up(u); ups.add(up); shots();
      Net.async(() -> DevData.api.uploadImage(app.pkg, "screenshots", dataUri(a, u, 900, 85)), new Net.Cb<String>() {
        public void ok(String url) { ups.remove(up); shots.add(url); shots(); }
        public void fail(String e) { up.err = e == null ? "تعذّر الرفع" : e; shots(); }
      });
    }
  }
}
