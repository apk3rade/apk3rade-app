package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

/**
 * Buying a paid app inside the store: price, how to pay (the store's own methods, account and holder),
 * the transfer reference and a picture of the receipt, then the request's status.
 * Nothing about the payment is stored on the phone: the store receives the request and an admin approves it.
 */
final class PurchaseScreen extends Screen {
  final String slug; final String appName; final Runnable onChange;
  Acct.Purchase info; Acct.Method method; String refText = "";
  byte[] proof; String proofMime = "", proofErr = ""; Bitmap thumb;
  boolean sending; String err = "";
  FrameLayout root;

  PurchaseScreen(String slug, String appName, Acct.Purchase info, Runnable onChange) {
    this.slug = slug; this.appName = appName; this.info = info; this.onChange = onChange;
    if (info != null && info.methods.size() == 1) method = info.methods.get(0);
  }

  @Override boolean top() { return true; }

  @Override View create() { root = new FrameLayout(a); title = "شراء " + appName; paint(); return root; }

  void paint() {
    Context c = a; root.removeAllViews();
    LinearLayout page = U.col(c);
    page.addView(U.appBar(c, "", () -> a.pop(), 0, null));
    ScrollView sv = new ScrollView(c); sv.setClipToPadding(false);
    LinearLayout col = U.col(c); col.setPadding(T.dp(c, 16), T.dp(c, 4), T.dp(c, 16), T.dp(c, 28));
    col.addView(header(c));
    if (info == null) { col.addView(U.body(c, "جاري التحميل…"), U.lpm(-1, -2, 20)); }
    else if (info.owned) col.addView(statusCard(c, "owned", "", true), U.lpm(-1, -2, 16));
    else if (info.request != null && !"rejected".equals(info.request.status)) col.addView(statusCard(c, info.request.status, info.request.note, false), U.lpm(-1, -2, 16));
    else {
      if (info.request != null) col.addView(statusCard(c, "rejected", info.request.note, false), U.lpm(-1, -2, 16));
      form(c, col);
    }
    sv.addView(col); page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    root.addView(page);
  }

  View header(Context c) {
    LinearLayout h = U.row(c); h.setGravity(Gravity.CENTER_VERTICAL);
    ImageView ic = Cards.iconView(c, 56);
    if (info != null && !info.icon.isEmpty()) Net.image(ic, info.icon, 200);
    h.addView(ic, new LinearLayout.LayoutParams(T.dp(c, 56), T.dp(c, 56)));
    LinearLayout m = U.col(c); m.setPadding(T.dp(c, 14), 0, 0, 0);
    m.addView(U.tv(c, appName, 18, T.text, 700, 25));
    if (info != null && info.amount > 0) m.addView(U.tv(c, Acct.price(info.amount, info.currency), 22, T.primary, 700, 30), U.lpm(-2, -2, 2));
    h.addView(m, new LinearLayout.LayoutParams(0, -2, 1));
    return h;
  }

  void form(Context c, LinearLayout col) {
    col.addView(U.section(c, "طريقة الدفع", null, 0, null), U.lpm(-1, -2, 20));
    for (final Acct.Method m : info.methods) {
      final boolean on = method != null && method.id.equals(m.id);
      LinearLayout b = U.col(c); b.setPadding(T.dp(c, 14), T.dp(c, 12), T.dp(c, 14), T.dp(c, 12));
      b.setBackground(U.bg(c, on ? T.tint : T.surface, 14, on ? T.primary : T.line));
      LinearLayout top = U.row(c); top.setGravity(Gravity.CENTER_VERTICAL);
      top.addView(U.tv(c, m.label, 15.5f, T.text, 700, 22), new LinearLayout.LayoutParams(0, -2, 1));
      TextView dot = U.tv(c, on ? "●" : "○", 16, on ? T.primary : T.muted, 600); top.addView(dot);
      b.addView(top);
      if (on) {
        b.addView(U.caption(c, "حوّل على الحساب ده"), U.lpm(-1, -2, 8));
        LinearLayout ar = U.row(c); ar.setGravity(Gravity.CENTER_VERTICAL);
        TextView acc = U.tv(c, m.account, 18, T.text, 700, 26); acc.setTextIsSelectable(true); acc.setTextDirection(View.TEXT_DIRECTION_LTR); acc.setGravity(Gravity.START);
        ar.addView(acc, new LinearLayout.LayoutParams(0, -2, 1));
        ar.addView(U.button(c, "نسخ", 1, true, v -> copy(m.account)));
        b.addView(ar, U.lpm(-1, -2, 2));
        if (!m.holder.isEmpty()) { b.addView(U.caption(c, "باسم"), U.lpm(-1, -2, 8)); b.addView(U.tv(c, m.holder, 15, T.text, 600, 22)); }
      }
      b.setOnClickListener(v -> { method = m; paint(); }); U.press(b);
      col.addView(b, U.lpm(-1, -2, 10));
    }
    if (!info.instructions.isEmpty()) {
      LinearLayout ib = U.col(c); ib.setPadding(T.dp(c, 14), T.dp(c, 12), T.dp(c, 14), T.dp(c, 12)); ib.setBackground(U.bg(c, T.surface, 14, T.line));
      ib.addView(U.tv(c, "تعليمات الدفع", 13, T.muted, 600, 18));
      ib.addView(U.tv(c, info.instructions, 14.5f, T.text, 400, 23), U.lpm(-1, -2, 4));
      col.addView(ib, U.lpm(-1, -2, 14));
    }
    col.addView(U.section(c, "بيانات التحويل", null, 0, null), U.lpm(-1, -2, 22));
    final EditText ref = new EditText(c);
    ref.setText(refText); ref.setHint("رقم العملية أو المرجع"); ref.setHintTextColor(T.muted); ref.setTextColor(T.text); ref.setTextSize(15); ref.setTypeface(T.face(400));
    ref.setBackground(null); ref.setSingleLine(true); ref.setInputType(InputType.TYPE_CLASS_TEXT); ref.setPadding(0, 0, 0, 0); ref.setIncludeFontPadding(false);
    ref.addTextChangedListener(new android.text.TextWatcher() {
      public void beforeTextChanged(CharSequence s, int a1, int b1, int c1) { }
      public void onTextChanged(CharSequence s, int a1, int b1, int c1) { refText = s.toString(); }
      public void afterTextChanged(android.text.Editable e) { }
    });
    LinearLayout fb = U.col(c); fb.setPadding(T.dp(c, 14), T.dp(c, 10), T.dp(c, 14), T.dp(c, 10)); fb.setBackground(U.bg(c, T.surface, 14, T.line));
    fb.addView(U.tv(c, "رقم العملية (من 4 إلى 60 حرف)", 12.5f, T.muted, 500, 18));
    fb.addView(ref, U.lpm(-1, T.dp(c, 30), 4));
    col.addView(fb, U.lpm(-1, -2, 10));

    LinearLayout pb = U.row(c); pb.setGravity(Gravity.CENTER_VERTICAL); pb.setPadding(T.dp(c, 14), T.dp(c, 12), T.dp(c, 14), T.dp(c, 12)); pb.setBackground(U.bg(c, T.surface, 14, proofErr.isEmpty() ? T.line : T.danger));
    if (thumb != null) {
      ImageView tv = new ImageView(c); tv.setScaleType(ImageView.ScaleType.CENTER_CROP); tv.setImageBitmap(thumb); tv.setBackground(U.bg(c, T.elevated, 10, T.line)); Cards.round(tv, 10);
      LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(T.dp(c, 56), T.dp(c, 56)); tp.setMarginEnd(T.dp(c, 12)); pb.addView(tv, tp);
    }
    LinearLayout pm = U.col(c);
    pm.addView(U.tv(c, "صورة إيصال التحويل", 15, T.text, 600, 22));
    pm.addView(U.caption(c, proof != null ? "تم اختيار الصورة" : "JPG أو PNG أو WebP، حتى 3 ميجا"));
    pb.addView(pm, new LinearLayout.LayoutParams(0, -2, 1));
    pb.addView(U.button(c, proof != null ? "تغيير" : "اختيار صورة", 1, true, v -> a.pickImage(u -> picked(u))));
    col.addView(pb, U.lpm(-1, -2, 12));
    if (!proofErr.isEmpty()) col.addView(U.tv(c, proofErr, 13.5f, T.danger, 500, 20), U.lpm(-1, -2, 6));

    if (!err.isEmpty()) col.addView(U.tv(c, err, 13.5f, T.danger, 500, 20), U.lpm(-1, -2, 12));
    TextView go = U.button(c, sending ? "بنبعت الطلب…" : "إرسال طلب الشراء", 0, false, v -> submit());
    go.setAlpha(sending ? 0.6f : 1f);
    col.addView(go, U.lpm(-1, T.dp(c, 52), 18));
    col.addView(U.caption(c, "بنراجع التحويل ونفعّل النسخة على حسابك. مش بنحفظ أي بيانات دفع على جهازك."), U.lpm(-1, -2, 10));
  }

  View statusCard(Context c, String st, String note, boolean owned) {
    LinearLayout b = U.col(c); b.setPadding(T.dp(c, 16), T.dp(c, 14), T.dp(c, 16), T.dp(c, 14));
    int accent = "approved".equals(st) || owned ? T.success : "rejected".equals(st) ? T.danger : T.warning;
    b.setBackground(U.bg(c, T.surface, 16, accent));
    String head, sub;
    if (owned || "approved".equals(st)) { head = "تم تفعيل النسخة على حسابك"; sub = "تقدر تحمّلها من صفحة التطبيق."; }
    else if ("rejected".equals(st)) { head = "طلب الشراء اترفض"; sub = "تقدر تبعت طلب جديد ببيانات صحيحة."; }
    else { head = "طلبك قيد المراجعة"; sub = "هنفعّل النسخة على حسابك أول ما نراجع التحويل."; }
    b.addView(U.tv(c, head, 16, T.text, 700, 23));
    b.addView(U.caption(c, sub), U.lpm(-1, -2, 4));
    if (note != null && !note.isEmpty()) {
      b.addView(U.tv(c, "ملاحظة الإدارة", 12.5f, T.muted, 600, 18), U.lpm(-1, -2, 10));
      b.addView(U.tv(c, note, 14.5f, T.text, 400, 22), U.lpm(-1, -2, 2));
    }
    if (!owned && !"rejected".equals(st) && !"approved".equals(st)) {
      TextView rf = U.button(c, "تحديث الحالة", 1, true, v -> refresh());
      b.addView(rf, U.lpm(-2, -2, 12));
    }
    return b;
  }

  void copy(String t) {
    try { ((ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("account", t)); Toast.makeText(a, "تم النسخ", Toast.LENGTH_SHORT).show(); } catch (Throwable e) { }
  }

  void picked(android.net.Uri u) {
    try {
      String[] mime = {""};
      byte[] b = Acct.readProof(a, u, mime);
      Bitmap full = BitmapFactory.decodeByteArray(b, 0, b.length, thumbOpts(b));
      proof = b; proofMime = mime[0]; thumb = full; proofErr = "";
    } catch (Acct.Err e) { proof = null; thumb = null; proofErr = Acct.ar(e.code); }
    paint();
  }

  static BitmapFactory.Options thumbOpts(byte[] b) {
    BitmapFactory.Options o = new BitmapFactory.Options(); o.inJustDecodeBounds = true; BitmapFactory.decodeByteArray(b, 0, b.length, o);
    int s = 1; while (o.outWidth / (s * 2) >= 200 && o.outHeight / (s * 2) >= 200) s *= 2;
    o = new BitmapFactory.Options(); o.inSampleSize = s; return o;
  }

  void submit() {
    if (sending || info == null) return;
    String r = refText.trim();
    err = "";
    if (method == null) { err = Acct.ar("invalid_method"); paint(); return; }
    if (r.length() < 4 || r.length() > 60) { err = Acct.ar("invalid_reference"); paint(); return; }
    if (proof == null) { err = proofErr.isEmpty() ? Acct.ar("proof_required") : proofErr; paint(); return; }
    sending = true; paint();
    final byte[] pf = proof; final String mm = proofMime, mid = method.id;
    Net.async(() -> { try { return Acct.purchaseSubmit(slug, mid, r, pf, mm); } catch (Acct.Err e) { throw new RuntimeException(e.code); } }, new Net.Cb<String>() {
      public void ok(String s) { sending = false; Toast.makeText(a, "تم إرسال طلب الشراء", Toast.LENGTH_SHORT).show(); refresh(); if (onChange != null) onChange.run(); }
      public void fail(String e) {
        sending = false;
        if ("login_required".equals(e)) { a.push(new AuthScreen(false, () -> { })); err = Acct.ar(e); }
        else err = Acct.ar(e);
        if ("pending_exists".equals(e) || "already_owned".equals(e)) refresh(); else paint();
      }
    });
  }

  void refresh() {
    Net.async(() -> { try { return Acct.purchaseInfo(slug); } catch (Acct.Err e) { throw new RuntimeException(e.code); } }, new Net.Cb<Acct.Purchase>() {
      public void ok(Acct.Purchase p) { info = p; err = ""; paint(); if (onChange != null) onChange.run(); }
      public void fail(String e) { err = Acct.ar(e); paint(); }
    });
  }
}
