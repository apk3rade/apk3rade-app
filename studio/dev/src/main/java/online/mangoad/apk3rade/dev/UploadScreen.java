package online.mangoad.apk3rade.dev;

import android.net.Uri;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import online.mangoad.core.*;
import online.mangoad.apk3rade.dev.DevData.*;

/** رفع إصدار جديد (spec screen 8): file card with live progress, version + changelog, honest note, disabled until upload completes. Files over MAX_UPLOAD_BYTES refused up front. */
final class UploadScreen extends DScreen {
  final App app; Uri file; String fileName; long fileSize; float prog; boolean busy, tooBig, done; String fileErr; LinearLayout body; V.Field ver, notes; TextView publish;
  UploadScreen(App x) { app = x; }
  @Override View create() {
    LinearLayout page = U.col(a); page.setBackgroundColor(DT.bg);
    page.addView(U.appBar(a, "رفع إصدار جديد", () -> a.pop(), 0, null));
    LinearLayout ctx = U.row(a); ctx.setPadding(T.dp(a, 16), T.dp(a, 4), T.dp(a, 16), 0);
    ctx.addView(V.iconTile(a, app.name, 40, app.icon), new LinearLayout.LayoutParams(T.dp(a, 40), T.dp(a, 40)));
    LinearLayout cm = U.col(a); cm.setPadding(T.dp(a, 10), 0, 0, 0);
    cm.addView(V.tv(a, app.name, 14, DT.text, 700, 20)); cm.addView(V.tv(a, "الإصدار الحالي المنشور " + V.n(app.version), 12.5f, DT.muted, 500, 18));
    ctx.addView(cm); page.addView(ctx);
    ScrollView sv = new ScrollView(a); body = U.col(a); body.setPadding(T.dp(a, 16), T.dp(a, 12), T.dp(a, 16), T.dp(a, 24)); sv.addView(body); page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    ver = V.field(a, "رقم الإصدار", "", "مثال: 2.5", InputType.TYPE_CLASS_TEXT, 1, 20); ver.et.setTextDirection(View.TEXT_DIRECTION_LTR);
    notes = V.field(a, "ما الجديد في هذا الإصدار", "", "اكتب ما تغيّر", InputType.TYPE_CLASS_TEXT, 4, 2000);
    LinearLayout bar = U.col(a); bar.setBackgroundColor(DT.bg); bar.setPadding(T.dp(a, 16), T.dp(a, 12), T.dp(a, 16), T.dp(a, 12));
    publish = V.goldBtn(a, "إرسال للمراجعة", v -> send()); bar.addView(publish, U.lp(-1, T.dp(a, 52))); page.addView(bar);
    render(); return page;
  }
  @Override void onPicked(Uri u, String name, long size) {
    file = u; fileName = name; fileSize = size; prog = 0; fileErr = null; done = false; tooBig = size > DevData.MAX_UPLOAD_BYTES;
    if (!name.toLowerCase().endsWith(".apk")) fileErr = "الملف غير مقبول، اختر ملف تطبيق بامتداد apk";
    render();
  }
  boolean valid() { return file != null && !tooBig && fileErr == null && !ver.text().isEmpty(); }
  void sync() {
    if (publish == null) return; boolean ok = valid() && !busy;
    if (ok) { publish.setBackground(V.bgd(a, DT.acc, 14, 0)); publish.setTextColor(DT.onAcc); publish.setClickable(true); }
    else V.disabled(publish, a);
    publish.setText(busy ? "جارٍ الرفع " + Math.round(prog * 100) + "%" : "إرسال للمراجعة");
  }
  void render() {
    if (body == null) return; body.removeAllViews();
    body.addView(V.tv(a, "ملف التطبيق", 13, DT.muted, 600));
    if (file == null) {
      LinearLayout dz = U.col(a); dz.setGravity(Gravity.CENTER); android.graphics.drawable.GradientDrawable g = V.bgd(a, DT.accTint, 14, 0); g.setStroke(T.dp(a, 1.5f), DT.acc, T.dp(a, 6), T.dp(a, 4)); dz.setBackground(g);
      dz.addView(U.icon(a, R.drawable.ic_upload, DT.accText, 28)); dz.addView(V.tv(a, "اختر ملف التطبيق", 15, DT.accText, 600, 22), U.lpm(-2, -2, 8));
      dz.setOnClickListener(v -> { if (!busy) a.pick("*/*", this); }); U.press(dz);
      body.addView(dz, U.lpm(-1, T.dp(a, 132), 6));
    } else {
      boolean bad = fileErr != null || tooBig;
      LinearLayout fc = U.col(a); fc.setPadding(T.dp(a, 12), T.dp(a, 12), T.dp(a, 12), T.dp(a, 12)); fc.setBackground(V.bgd(a, DT.surface, 14, bad ? DT.bad : DT.line));
      LinearLayout r = U.row(a);
      FrameLayout tile = new FrameLayout(a); tile.setBackground(V.bgd(a, DT.accTint, 12, 0)); tile.addView(U.icon(a, R.drawable.ic_file, DT.accText, 22), new FrameLayout.LayoutParams(T.dp(a, 22), T.dp(a, 22), Gravity.CENTER));
      r.addView(tile, new LinearLayout.LayoutParams(T.dp(a, 44), T.dp(a, 44)));
      LinearLayout t = U.col(a); t.setPadding(T.dp(a, 12), 0, T.dp(a, 12), 0);
      TextView fn = V.tv(a, fileName, 15, DT.text, 600, 20); fn.setTextDirection(View.TEXT_DIRECTION_LTR); fn.setSingleLine(true); t.addView(fn);
      t.addView(V.tv(a, busy ? V.n(String.format(java.util.Locale.US, "%.1f", fileSize / 1048576.0)) + " ميجا · جارٍ الرفع " + Math.round(prog * 100) + "%" : V.n(String.format(java.util.Locale.US, "%.1f", fileSize / 1048576.0)) + " ميجا", 13, DT.muted, 400, 18));
      r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
      if (!busy && !done) r.addView(U.iconBtn(a, R.drawable.ic_close, DT.muted, 20, v -> { file = null; fileName = null; fileErr = null; tooBig = false; prog = 0; done = false; render(); }));
      fc.addView(r);
      if (busy || prog > 0) { U.Bar b = new U.Bar(a, DT.elev, DT.acc, T.dp(a, 3)); b.set(prog); fc.addView(b, U.lpm(-1, T.dp(a, 6), 10)); }
      if (tooBig) fc.addView(V.tv(a, "هذا الإصدار من التطبيق لا يستطيع رفع ملف بهذا الحجم بعد (الحد " + (DevData.MAX_UPLOAD_BYTES >> 20) + " ميجا). ارفع الملف من لوحة المطوّر في الموقع وضع رابط التنزيل الخارجي.", 13, DT.bad, 500, 20), U.lpm(-1, -2, 10));
      else if (fileErr != null) fc.addView(V.tv(a, fileErr, 13, DT.bad, 500, 20), U.lpm(-1, -2, 10));
      body.addView(fc, U.lpm(-1, -2, 6));
      if (tooBig) body.addView(V.secBtn(a, "فتح لوحة المطوّر في الموقع", v -> { try { a.startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(Net.HOME + "developer.php"))); } catch (Throwable x) { } }), U.lpm(-1, T.dp(a, 48), 10));
    }
    body.addView(ver.root, U.lpm(-1, -2, 16)); body.addView(notes.root, U.lpm(-1, -2, 12));
    body.addView(V.note(a, "لن يُنشر فوراً. بعد الرفع تراجعه الإدارة، ويبقى الإصدار " + V.n(app.version) + " منشوراً حتى الموافقة.", false), U.lpm(-1, -2, 16));
    sync();
  }
  void send() {
    if (busy) return;
    if (file == null) { fileErr = "اختر ملف التطبيق أولاً"; render(); return; }
    if (ver.text().isEmpty()) { ver.error("أدخل رقم الإصدار"); return; }
    if (!valid()) { render(); return; }
    busy = true; fileErr = null; render(); final String v = ver.text(), nt = notes.text(); final Uri f = file; final long sz = fileSize;
    Net.async(() -> DevData.api.upload(a, app.pkg, f, sz, v, nt, p -> Net.main.post(() -> { prog = p; if (body != null) render(); })), new Net.Cb<Uploaded>() {
      public void ok(Uploaded u) { busy = false; a.stack.clear(); a.showTop(); a.push(new PendingScreen(app, u.version.isEmpty() ? v : u.version)); }
      public void fail(String m) { busy = false; prog = 0; done = false; if (m != null && m.contains("الإصدار") && m.contains("أعلى")) ver.error(m); else fileErr = m == null || m.equals("null") ? "تعذّر الرفع" : m; render(); }
    });
  }
}
