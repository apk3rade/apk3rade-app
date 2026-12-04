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
 * Buying a paid app inside the store, as three plain steps: copy the account, transfer the price,
 * then enter the transfer reference and a picture of the receipt. An admin approves the request.
 * Nothing about the payment is stored on the phone.
 */
final class PurchaseScreen extends Screen {
  final String slug; final String appName; final Runnable onChange;
  Acct.Purchase info; Acct.Method method; String refText = "";
  byte[] proof; String proofMime = "", proofErr = ""; Bitmap thumb;
  boolean sending, copied; String err = "";
  FrameLayout root; String lastView = "";

  PurchaseScreen(String slug, String appName, Acct.Purchase info, Runnable onChange) {
    this.slug = slug; this.appName = appName; this.info = info; this.onChange = onChange;
    if (info != null && info.methods.size() == 1) method = info.methods.get(0);
  }

  @Override boolean top() { return true; }

  @Override View create() { root = new FrameLayout(a); title = "شراء " + appName; paint(); return root; }

  boolean refOk() { String r = refText.trim(); return r.length() >= 4 && r.length() <= 60; }
  boolean ready() { return method != null && refOk() && proof != null; }

  void paint() {
    Context c = a; root.removeAllViews();
    String mode = info == null ? "load" : info.owned ? "owned" : info.request != null && !"rejected".equals(info.request.status) ? "status" : "form";
    LinearLayout page = U.col(c);
    page.addView(U.appBar(c, "", () -> a.pop(), 0, null));
    ScrollView sv = new ScrollView(c); sv.setClipToPadding(false); sv.setFillViewport(true);
    LinearLayout col = U.col(c); col.setPadding(T.dp(c, 16), T.dp(c, 4), T.dp(c, 16), T.dp(c, 28));
    col.addView(header(c));
    if (info == null) { ProgressBar pb = new ProgressBar(c); pb.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(T.primary)); FrameLayout f = new FrameLayout(c); f.addView(pb, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER)); col.addView(f, U.lpm(-1, T.dp(c, 160), 20)); }
    else if (mode.equals("owned")) col.addView(statusView(c, "approved", ""), U.lpm(-1, -2, 16));
    else if (mode.equals("status")) col.addView(statusView(c, info.request.status, info.request.note), U.lpm(-1, -2, 16));
    else {
      if (info.request != null) col.addView(rejectedNote(c, info.request.note), U.lpm(-1, -2, 16));
      form(c, col);
    }
    sv.addView(col); page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    if (mode.equals("form")) page.addView(footer(c));
    root.addView(page);
    if (!mode.equals(lastView)) { page.setAlpha(0f); page.animate().alpha(1f).setDuration(180).start(); }
    lastView = mode;
  }

  View header(Context c) {
    LinearLayout h = U.row(c); h.setGravity(Gravity.CENTER_VERTICAL);
    ImageView ic = Cards.iconView(c, 56);
    if (info != null && !info.icon.isEmpty()) Net.image(ic, info.icon, 200);
    ic.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    h.addView(ic, new LinearLayout.LayoutParams(T.dp(c, 56), T.dp(c, 56)));
    LinearLayout m = U.col(c); m.setPaddingRelative(T.dp(c, 14), 0, 0, 0);
    m.addView(U.tv(c, appName, 18, T.text, 700, 25));
    m.addView(U.caption(c, "شراء النسخة الكاملة"), U.lpm(-2, -2, 1));
    h.addView(m, new LinearLayout.LayoutParams(0, -2, 1));
    if (info != null && info.amount > 0) {
      TextView pr = U.tv(c, Acct.price(info.amount, info.currency), 17, T.primary, 700, 24);
      pr.setPadding(T.dp(c, 12), T.dp(c, 6), T.dp(c, 12), T.dp(c, 6)); pr.setBackground(U.bg(c, T.tint, 999, 0));
      h.addView(pr);
    }
    h.setContentDescription(appName + (info != null && info.amount > 0 ? "، السعر " + Acct.price(info.amount, info.currency) : ""));
    return h;
  }

  /** A numbered step: the number turns into a check once the step is done. */
  LinearLayout step(Context c, int n, String title, boolean done, LinearLayout body) {
    LinearLayout card = U.col(c); card.setPadding(T.dp(c, 14), T.dp(c, 14), T.dp(c, 14), T.dp(c, 14));
    card.setBackground(U.bg(c, T.surface, 16, done ? T.success : T.line));
    LinearLayout top = U.row(c); top.setGravity(Gravity.CENTER_VERTICAL);
    FrameLayout badge = new FrameLayout(c); badge.setBackground(U.bg(c, done ? T.success : T.tint, 999, 0));
    if (done) badge.addView(U.icon(c, R.drawable.ic_check, 0xFFFFFFFF, 16), new FrameLayout.LayoutParams(T.dp(c, 16), T.dp(c, 16), Gravity.CENTER));
    else { TextView t = U.tv(c, String.valueOf(n), 14, T.link, 700); t.setGravity(Gravity.CENTER); t.setTextAlignment(View.TEXT_ALIGNMENT_CENTER); badge.addView(t, new FrameLayout.LayoutParams(-1, -1)); }
    top.addView(badge, new LinearLayout.LayoutParams(T.dp(c, 28), T.dp(c, 28)));
    LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, -2, 1); tp.setMarginStart(T.dp(c, 10));
    top.addView(U.tv(c, title, 16, T.text, 700, 23), tp);
    top.setContentDescription("الخطوة " + n + "، " + title + (done ? "، تمت" : ""));
    card.addView(top);
    body.setPadding(0, T.dp(c, 10), 0, 0);
    card.addView(body, U.lp(-1, -2));
    return card;
  }

  void form(Context c, LinearLayout col) {
    col.addView(U.tv(c, "اعمل الخطوات دي بالترتيب، وإحنا هنراجع التحويل ونفعّل النسخة على حسابك.", 14.5f, T.muted, 400, 22), U.lpm(-1, -2, 14));
    // 1: copy the account
    LinearLayout b1 = U.col(c);
    if (info.methods.size() > 1) {
      b1.addView(U.caption(c, "اختار طريقة التحويل"));
      for (final Acct.Method m : info.methods) {
        final boolean on = method != null && method.id.equals(m.id);
        LinearLayout r = U.row(c); r.setGravity(Gravity.CENTER_VERTICAL); r.setMinimumHeight(T.dp(c, 48));
        r.setPadding(T.dp(c, 12), 0, T.dp(c, 12), 0); r.setBackground(U.bg(c, on ? T.tint : 0, 12, on ? T.primary : T.line));
        r.addView(U.tv(c, m.label, 15, T.text, on ? 700 : 500, 22), new LinearLayout.LayoutParams(0, -2, 1));
        r.addView(U.tv(c, on ? "●" : "○", 16, on ? T.primary : T.muted, 600));
        r.setOnClickListener(v -> { method = m; copied = false; paint(); }); U.press(r);
        r.setContentDescription(m.label + (on ? "، مختارة" : ""));
        b1.addView(r, U.lpm(-1, -2, 8));
      }
    }
    if (method != null) {
      b1.addView(U.caption(c, "رقم الحساب (" + method.label + ")"), U.lpm(-1, -2, info.methods.size() > 1 ? 12 : 0));
      TextView acc = U.tv(c, method.account, 24, T.text, 700, 32); acc.setTextIsSelectable(true); acc.setTextDirection(View.TEXT_DIRECTION_LTR); acc.setGravity(Gravity.START);
      acc.setContentDescription("رقم الحساب " + method.account.replaceAll("(.)", "$1 "));
      b1.addView(acc, U.lpm(-1, -2, 2));
      if (!method.holder.isEmpty()) b1.addView(U.tv(c, "باسم: " + method.holder, 14.5f, T.muted, 500, 21), U.lpm(-1, -2, 2));
      final Acct.Method mm = method;
      TextView cp = U.button(c, copied ? "تم نسخ الرقم" : "انسخ الرقم", copied ? 1 : 0, false, v -> { copy(mm.account); copied = true; paint(); });
      cp.setContentDescription(copied ? "تم نسخ الرقم" : "نسخ رقم الحساب");
      b1.addView(cp, U.lpm(-1, T.dp(c, 48), 12));
    } else if (info.methods.isEmpty()) {
      b1.addView(U.body(c, "مفيش طريقة تحويل متاحة دلوقتي، جرّب بعد شوية."));
    }
    col.addView(step(c, 1, "انسخ رقم الحساب", copied, b1), U.lpm(-1, -2, 14));
    // 2: transfer
    LinearLayout b2 = U.col(c);
    b2.addView(U.tv(c, "حوّل " + Acct.price(info.amount, info.currency) + (method != null ? " على الرقم ده من " + method.label : " على الرقم ده"), 15.5f, T.text, 600, 24));
    if (!info.instructions.isEmpty()) b2.addView(U.tv(c, info.instructions, 14.5f, T.muted, 400, 22), U.lpm(-1, -2, 6));
    b2.addView(U.caption(c, "ابعت المبلغ بالظبط، وخلّي إيصال التحويل معاك."), U.lpm(-1, -2, 6));
    col.addView(step(c, 2, "حوّل المبلغ", false, b2), U.lpm(-1, -2, 12));
    // 3: reference and receipt
    LinearLayout b3 = U.col(c);
    final EditText ref = new EditText(c);
    ref.setText(refText); ref.setHint("مثال: 1234567890"); ref.setHintTextColor(T.muted); ref.setTextColor(T.text); ref.setTextSize(16); ref.setTypeface(T.face(400));
    ref.setBackground(null); ref.setSingleLine(true); ref.setInputType(InputType.TYPE_CLASS_TEXT); ref.setPadding(0, 0, 0, 0); ref.setIncludeFontPadding(false);
    ref.setTextDirection(View.TEXT_DIRECTION_LTR); ref.setGravity(Gravity.START);
    final TextView counter = U.tv(c, "", 12, T.muted, 500, 16);
    final boolean[] first = {true};
    ref.addTextChangedListener(new android.text.TextWatcher() {
      public void beforeTextChanged(CharSequence s, int a1, int b1, int c1) { }
      public void onTextChanged(CharSequence s, int a1, int b1, int c1) { refText = s.toString(); counter.setText(refText.trim().length() + " / 60"); counter.setTextColor(refOk() || refText.isEmpty() ? T.muted : T.danger); }
      public void afterTextChanged(android.text.Editable e) { }
    });
    counter.setText(refText.trim().length() + " / 60");
    LinearLayout fb = U.col(c); fb.setPadding(T.dp(c, 14), T.dp(c, 10), T.dp(c, 14), T.dp(c, 10)); fb.setBackground(U.bg(c, T.bg, 14, refOk() ? T.success : T.line));
    LinearLayout fr = U.row(c); fr.addView(U.tv(c, "رقم العملية", 12.5f, T.muted, 600, 18), new LinearLayout.LayoutParams(0, -2, 1)); fr.addView(counter); fb.addView(fr);
    fb.addView(ref, U.lpm(-1, T.dp(c, 32), 4));
    ref.setContentDescription("رقم العملية، من 4 إلى 60 حرف");
    b3.addView(fb, U.lp(-1, -2));
    b3.addView(U.caption(c, "هتلاقيه في رسالة التأكيد بعد التحويل."), U.lpm(-1, -2, 4));
    LinearLayout pb = U.row(c); pb.setGravity(Gravity.CENTER_VERTICAL); pb.setPadding(T.dp(c, 12), T.dp(c, 10), T.dp(c, 12), T.dp(c, 10)); pb.setBackground(U.bg(c, T.bg, 14, !proofErr.isEmpty() ? T.danger : proof != null ? T.success : T.line));
    pb.setMinimumHeight(T.dp(c, 64));
    if (thumb != null) {
      ImageView tv = new ImageView(c); tv.setScaleType(ImageView.ScaleType.CENTER_CROP); tv.setImageBitmap(thumb); tv.setBackground(U.bg(c, T.elevated, 10, T.line)); Cards.round(tv, 10);
      tv.setContentDescription("صورة الإيصال المختارة");
      LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(T.dp(c, 52), T.dp(c, 52)); tp.setMarginEnd(T.dp(c, 12)); pb.addView(tv, tp);
    }
    LinearLayout pm = U.col(c);
    pm.addView(U.tv(c, "صورة الإيصال", 15, T.text, 600, 22));
    pm.addView(U.caption(c, proof != null ? "تم اختيار الصورة" : "صورة واضحة للتحويل، JPG أو PNG أو WebP"));
    pb.addView(pm, new LinearLayout.LayoutParams(0, -2, 1));
    TextView pick = U.button(c, proof != null ? "تغيير" : "اختار صورة", 1, true, v -> a.pickImage(u -> picked(u)));
    pick.setContentDescription(proof != null ? "تغيير صورة الإيصال" : "اختيار صورة الإيصال"); pick.setMinHeight(T.dp(c, 48));
    pb.addView(pick);
    b3.addView(pb, U.lpm(-1, -2, 10));
    if (!proofErr.isEmpty()) { TextView e = U.tv(c, proofErr, 13.5f, T.danger, 500, 20); e.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE); b3.addView(e, U.lpm(-1, -2, 6)); }
    col.addView(step(c, 3, "اكتب رقم العملية وارفع الإيصال", refOk() && proof != null, b3), U.lpm(-1, -2, 12));
    TextView hint = U.tv(c, ready() ? "كله تمام، ابعت الطلب وإحنا هنراجع التحويل." : "لسه ناقص: " + missing(), 13.5f, ready() ? T.success : T.muted, 600, 20);
    col.addView(hint, U.lpm(-1, -2, 12));
    col.addView(U.caption(c, "مش بنحفظ أي بيانات دفع على جهازك."), U.lpm(-1, -2, 6));
  }

  /** Sticky submit bar: it says what is still missing instead of failing silently. */
  View footer(Context c) {
    LinearLayout bar = U.col(c); bar.setBackgroundColor(T.surface);
    View ln = new View(c); ln.setBackgroundColor(T.line); bar.addView(ln, U.lp(-1, 1));
    if (!err.isEmpty()) { TextView e = U.tv(c, err, 13.5f, T.danger, 500, 20); e.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE); e.setPadding(T.dp(c, 16), T.dp(c, 10), T.dp(c, 16), 0); bar.addView(e, U.lp(-1, -2)); }
    String lbl = sending ? "بنبعت الطلب…" : "ابعت طلب الشراء";
    TextView go = U.button(c, lbl, 0, false, v -> submit());
    go.setAlpha(sending ? 0.6f : ready() ? 1f : 0.55f);
    go.setContentDescription(sending ? "بنبعت الطلب" : ready() ? "إرسال طلب الشراء" : "إرسال طلب الشراء، لسه ناقص: " + missing());
    LinearLayout.LayoutParams bp = U.lp(-1, T.dp(c, 52)); bp.setMargins(T.dp(c, 16), T.dp(c, 10), T.dp(c, 16), T.dp(c, 4)); bar.addView(go, bp);
    bp.bottomMargin = T.dp(c, 10);
    return bar;
  }

  String missing() {
    java.util.ArrayList<String> m = new java.util.ArrayList<>();
    if (method == null) m.add("طريقة التحويل");
    if (!refOk()) m.add("رقم العملية");
    if (proof == null) m.add("صورة الإيصال");
    return android.text.TextUtils.join(" و", m);
  }

  View rejectedNote(Context c, String note) {
    LinearLayout b = U.col(c); b.setPadding(T.dp(c, 14), T.dp(c, 12), T.dp(c, 14), T.dp(c, 12)); b.setBackground(U.bg(c, T.dangerBg, 14, T.danger));
    b.addView(U.tv(c, "طلبك اللي فات اترفض", 15, T.danger, 700, 22));
    b.addView(U.tv(c, note != null && !note.isEmpty() ? "ملاحظة الإدارة: " + note : "تقدر تبعت طلب جديد ببيانات صحيحة.", 14.5f, T.text, 400, 22), U.lpm(-1, -2, 4));
    return b;
  }

  /** Status as a clear picture: one big state, the three stages, and the admin's note when there is one. */
  View statusView(Context c, String st, String note) {
    final boolean ok = "approved".equals(st), no = "rejected".equals(st);
    int accent = ok ? T.success : no ? T.danger : T.warning;
    LinearLayout b = U.col(c); b.setGravity(Gravity.CENTER_HORIZONTAL); b.setPadding(T.dp(c, 20), T.dp(c, 28), T.dp(c, 20), T.dp(c, 22));
    b.setBackground(U.bg(c, T.surface, 20, T.line));
    FrameLayout ring = new FrameLayout(c); ring.setBackground(U.bg(c, T.bg, 999, accent));
    ring.addView(U.icon(c, ok ? R.drawable.ic_check : no ? R.drawable.ic_close : R.drawable.ic_clock, accent, 30), new FrameLayout.LayoutParams(T.dp(c, 30), T.dp(c, 30), Gravity.CENTER));
    b.addView(ring, new LinearLayout.LayoutParams(T.dp(c, 72), T.dp(c, 72)));
    String head = ok ? "النسخة اتفعّلت على حسابك" : no ? "الطلب اترفض" : "استلمنا طلبك وبنراجعه";
    String sub = ok ? "تقدر تحمّلها دلوقتي من صفحة التطبيق." : no ? "راجع الملاحظة تحت، وابعت طلب جديد لو حابب." : "أول ما نراجع التحويل هنفعّل النسخة على حسابك. افتح الصفحة دي تاني في أي وقت وشوف الحالة.";
    TextView h = U.tv(c, head, 19, T.text, 700, 27); h.setGravity(Gravity.CENTER); h.setTextAlignment(View.TEXT_ALIGNMENT_CENTER); h.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
    b.addView(h, U.lpm(-1, -2, 14));
    TextView s2 = U.tv(c, sub, 14.5f, T.muted, 400, 22); s2.setGravity(Gravity.CENTER); s2.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
    b.addView(s2, U.lpm(-1, -2, 6));
    if (!no) b.addView(stages(c, ok), U.lpm(-1, -2, 20));
    if (note != null && !note.isEmpty()) {
      LinearLayout nb = U.col(c); nb.setPadding(T.dp(c, 14), T.dp(c, 10), T.dp(c, 14), T.dp(c, 10)); nb.setBackground(U.bg(c, T.bg, 12, T.line));
      nb.addView(U.tv(c, "ملاحظة الإدارة", 12.5f, T.muted, 600, 18));
      nb.addView(U.tv(c, note, 14.5f, T.text, 400, 22), U.lpm(-1, -2, 2));
      b.addView(nb, U.lpm(-1, -2, 18));
    }
    if (no) b.addView(U.button(c, "ابعت طلب جديد", 0, false, v -> { if (info != null) info.request = null; paint(); }), U.lpm(-1, T.dp(c, 48), 18));
    else if (ok) b.addView(U.button(c, "رجوع للتطبيق", 0, false, v -> a.pop()), U.lpm(-1, T.dp(c, 48), 18));
    else b.addView(U.button(c, "حدّث الحالة", 1, false, v -> refresh()), U.lpm(-1, T.dp(c, 48), 18));
    return b;
  }

  View stages(Context c, boolean approved) {
    LinearLayout r = U.row(c); r.setGravity(Gravity.TOP);
    String[] names = {"اتبعت الطلب", "مراجعة التحويل", "تفعيل النسخة"};
    int cur = approved ? 3 : 1; // 0-based index of the stage in progress; all done when approved
    for (int i = 0; i < 3; i++) {
      boolean done = i < cur, now = i == cur;
      LinearLayout s = U.col(c); s.setGravity(Gravity.CENTER_HORIZONTAL);
      FrameLayout d = new FrameLayout(c); d.setBackground(U.bg(c, done ? T.success : T.bg, 999, done ? T.success : now ? T.warning : T.line));
      if (done) d.addView(U.icon(c, R.drawable.ic_check, 0xFFFFFFFF, 12), new FrameLayout.LayoutParams(T.dp(c, 12), T.dp(c, 12), Gravity.CENTER));
      s.addView(d, new LinearLayout.LayoutParams(T.dp(c, 22), T.dp(c, 22)));
      TextView t = U.tv(c, names[i], 12, done ? T.text : now ? T.text : T.muted, now ? 700 : 500, 17); t.setGravity(Gravity.CENTER); t.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
      s.addView(t, U.lpm(-1, -2, 6));
      s.setContentDescription(names[i] + (done ? "، تمت" : now ? "، دلوقتي" : ""));
      r.addView(s, new LinearLayout.LayoutParams(0, -2, 1));
    }
    return r;
  }

  void copy(String t) {
    try { ((ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("account", t)); } catch (Throwable e) { }
  }

  void picked(android.net.Uri u) {
    try {
      String[] mime = {""};
      byte[] b = Acct.readProof(a, u, mime);
      Bitmap full = BitmapFactory.decodeByteArray(b, 0, b.length, thumbOpts(b));
      proof = b; proofMime = mime[0]; thumb = full; proofErr = ""; err = "";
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
    if (!refOk()) { err = Acct.ar("invalid_reference"); paint(); return; }
    if (proof == null) { err = proofErr.isEmpty() ? Acct.ar("proof_required") : proofErr; paint(); return; }
    sending = true; paint();
    final byte[] pf = proof; final String mm = proofMime, mid = method.id;
    Net.async(() -> { try { return Acct.purchaseSubmit(slug, mid, r, pf, mm); } catch (Acct.Err e) { throw new RuntimeException(e.code); } }, new Net.Cb<String>() {
      public void ok(String s) { sending = false; refresh(); if (onChange != null) onChange.run(); }
      public void fail(String e) {
        sending = false;
        if ("login_required".equals(e)) a.push(new AuthScreen(false, () -> { }));
        err = Acct.ar(e);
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
