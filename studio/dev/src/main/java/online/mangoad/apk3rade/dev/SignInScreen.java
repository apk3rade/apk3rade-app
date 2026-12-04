package online.mangoad.apk3rade.dev;

import android.content.Intent;
import android.net.Uri;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import online.mangoad.core.*;

/** Sign-in, v2 (studio-spec final): logo tile, title, gold-bordered focused field, red banner + marked field on error, loading ring that keeps the button's size. */
final class SignInScreen extends DScreen {
  EditText email, pass; TextView eye, btn, banner, passErr; ProgressBar ring; boolean busy, showPass; LinearLayout root, bannerBox;
  @Override View create() {
    ScrollView sv = new ScrollView(a); sv.setBackgroundColor(DT.bg);
    root = U.col(a); root.setPadding(T.dp(a, 24), T.dp(a, 36), T.dp(a, 24), T.dp(a, 28)); sv.addView(root);
    // logo tile
    FrameLayout logo = new FrameLayout(a); logo.setBackground(V.bgd(a, DT.accTint, 26, 0));
    logo.addView(U.icon(a, R.drawable.ic_cube, DT.accText, 34), new FrameLayout.LayoutParams(T.dp(a, 34), T.dp(a, 34), Gravity.CENTER));
    LinearLayout lw = U.col(a); lw.setGravity(Gravity.CENTER_HORIZONTAL); lw.addView(logo, new LinearLayout.LayoutParams(T.dp(a, 88), T.dp(a, 88)));
    TextView nm = V.tv(a, "Apk3rade Studio", 17, DT.text, 700, 24); nm.setGravity(Gravity.CENTER); lw.addView(nm, U.lpm(-1, -2, 10));
    TextView sub = V.tv(a, "لوحة المطور", 13, DT.muted, 500, 18); sub.setGravity(Gravity.CENTER); lw.addView(sub);
    root.addView(lw);
    // title
    TextView t = V.tv(a, "تسجيل الدخول", 24, DT.ink, 700, 32); t.setPadding(0, T.dp(a, 36), 0, 0); root.addView(t);
    root.addView(V.tv(a, "ادخل لإدارة تطبيقاتك ومراجعة تقييماتها.", 14, DT.muted, 400, 22), U.lpm(-1, -2, 6));
    // error banner
    bannerBox = U.col(a); root.addView(bannerBox);
    // email
    root.addView(V.tv(a, "البريد الإلكتروني", 13, DT.muted, 600), U.lpm(-2, -2, 18));
    LinearLayout ew = U.row(a); ew.setBackground(V.bgd(a, DT.surface, 12, DT.line)); ew.setPadding(T.dp(a, 14), 0, T.dp(a, 14), 0);
    email = new EditText(a); email.setTypeface(T.face(400)); email.setTextSize(16); email.setTextColor(DT.text); email.setHintTextColor(DT.muted);
    email.setHint("name@example.com"); email.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
    email.setBackground(null); email.setSingleLine(true); email.setPadding(0, T.dp(a, 15), T.dp(a, 10), T.dp(a, 15)); email.setTextDirection(View.TEXT_DIRECTION_LTR); email.setGravity(Gravity.END);
    ew.addView(email, new LinearLayout.LayoutParams(0, -2, 1));
    ew.addView(U.icon(a, R.drawable.ic_mail, DT.muted, 20), new LinearLayout.LayoutParams(T.dp(a, 20), T.dp(a, 20)));
    root.addView(ew, U.lpm(-1, T.dp(a, 56), 6));
    // password
    root.addView(V.tv(a, "كلمة المرور", 13, DT.muted, 600), U.lpm(-2, -2, 14));
    LinearLayout pw = U.row(a); pw.setBackground(V.bgd(a, DT.surface, 12, DT.line)); pw.setPadding(T.dp(a, 6), 0, T.dp(a, 14), 0);
    eye = U.tvc(a, "👁", 16, DT.muted, 400); eye.setGravity(Gravity.CENTER); eye.setPadding(T.dp(a, 8), 0, T.dp(a, 8), 0);
    eye.setOnClickListener(v -> { showPass = !showPass; pass.setInputType(InputType.TYPE_CLASS_TEXT | (showPass ? 0 : InputType.TYPE_TEXT_VARIATION_PASSWORD)); pass.setSelection(pass.getText().length()); eye.setTextColor(showPass ? DT.accText : DT.muted); });
    pw.addView(eye, new LinearLayout.LayoutParams(T.dp(a, 40), T.dp(a, 44)));
    pass = new EditText(a); pass.setTypeface(T.face(400)); pass.setTextSize(16); pass.setTextColor(DT.text);
    pass.setHint(""); pass.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
    pass.setBackground(null); pass.setSingleLine(true); pass.setPadding(0, T.dp(a, 15), T.dp(a, 10), T.dp(a, 15)); pass.setTextDirection(View.TEXT_DIRECTION_LTR); pass.setGravity(Gravity.END);
    pw.addView(pass, new LinearLayout.LayoutParams(0, -2, 1));
    pw.addView(U.icon(a, R.drawable.ic_lock, DT.muted, 20), new LinearLayout.LayoutParams(T.dp(a, 20), T.dp(a, 20)));
    root.addView(pw, U.lpm(-1, T.dp(a, 56), 6));
    passErr = V.tv(a, "", 12.5f, DT.bad, 500); passErr.setVisibility(View.GONE); passErr.setPadding(0, T.dp(a, 4), 0, 0); root.addView(passErr);
    TextView forgot = V.tv(a, "نسيت كلمة المرور؟", 14, DT.accText, 700); forgot.setGravity(Gravity.END);
    forgot.setOnClickListener(v -> openSite()); U.press(forgot);
    root.addView(forgot, U.lpm(-1, -2, 12));
    // primary
    FrameLayout bw = new FrameLayout(a);
    btn = V.goldBtn(a, "تسجيل الدخول", v -> submit()); bw.addView(btn, new FrameLayout.LayoutParams(-1, T.dp(a, 52)));
    ring = new ProgressBar(a, null, android.R.attr.progressBarStyleSmall); ring.setIndeterminate(true); ring.setVisibility(View.GONE);
    ring.getIndeterminateDrawable().setColorFilter(DT.muted, android.graphics.PorterDuff.Mode.SRC_IN);
    FrameLayout.LayoutParams rp = new FrameLayout.LayoutParams(T.dp(a, 20), T.dp(a, 20), Gravity.CENTER_VERTICAL | Gravity.START); rp.setMarginStart(T.dp(a, 20)); bw.addView(ring, rp);
    root.addView(bw, U.lpm(-1, T.dp(a, 52), 20));
    // divider
    LinearLayout div = U.row(a); div.setPadding(0, T.dp(a, 22), 0, T.dp(a, 18));
    View l1 = new View(a); l1.setBackgroundColor(DT.line); div.addView(l1, new LinearLayout.LayoutParams(0, 1, 1));
    TextView mid = V.tv(a, "ليس لديك حساب؟", 13, DT.muted, 500); mid.setPadding(T.dp(a, 10), 0, T.dp(a, 10), 0); div.addView(mid);
    View l2 = new View(a); l2.setBackgroundColor(DT.line); div.addView(l2, new LinearLayout.LayoutParams(0, 1, 1));
    root.addView(div);
    TextView signup = V.secBtn(a, "أنشئ حساب مطوّر من موقع المتجر ↗", v -> openSite()); root.addView(signup, U.lp(-1, T.dp(a, 52)));
    TextView foot = V.tv(a, "بالمتابعة أنت توافق على شروط المتجر وسياسة الخصوصية.", 12.5f, DT.muted, 400, 18); foot.setGravity(Gravity.CENTER);
    root.addView(foot, U.lpm(-1, -2, 18));
    return sv;
  }
  void openSite() { try { a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(Net.HOME + "developer.php"))); } catch (Throwable t) { } }
  void submit() {
    if (busy) return;
    String e = email.getText().toString().trim(), p = pass.getText().toString();
    bannerBox.removeAllViews(); passErr.setVisibility(View.GONE);
    boolean bad = false;
    if (e.isEmpty()) { bad = true; }
    if (p.isEmpty()) { passErr.setText("كلمة المرور مطلوبة."); passErr.setVisibility(View.VISIBLE); pass.setBackground(V.bgd(a, DT.surface, 12, DT.bad)); bad = true; }
    if (e.isEmpty() || bad) {
      if (e.isEmpty()) email.setBackground(V.bgd(a, DT.surface, 12, DT.bad));
      if (p.isEmpty() || e.isEmpty()) showBanner(p.isEmpty() ? "أدخل بريدك الإلكتروني وكلمة المرور." : "أدخل بريدك الإلكتروني.");
      return;
    }
    busy = true; setBusy(true);
    Net.async(() -> DevData.api.signIn(e, p), new Net.Cb<DevData.Session>() {
      public void ok(DevData.Session s) { busy = false; a.onSignedIn(s); }
      public void fail(String m) { busy = false; setBusy(false); showBanner(m == null || m.isEmpty() ? "تعذّر تسجيل الدخول، حاول مرة أخرى." : m); }
    });
  }
  void showBanner(String msg) {
    bannerBox.removeAllViews();
    LinearLayout b = U.row(a); b.setPadding(T.dp(a, 14), T.dp(a, 12), T.dp(a, 14), T.dp(a, 12)); b.setBackground(V.bgd(a, DT.badT, 12, DT.bad));
    b.addView(U.icon(a, R.drawable.ic_alert, DT.bad, 20), new LinearLayout.LayoutParams(T.dp(a, 20), T.dp(a, 20)));
    TextView tx = V.tv(a, msg, 14, DT.bad, 600, 22); tx.setPadding(T.dp(a, 10), 0, 0, 0); b.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
    bannerBox.addView(b, U.lpm(-1, -2, 16));
  }
  void setBusy(boolean b) {
    btn.setText(b ? "جارٍ تسجيل الدخول…" : "تسجيل الدخول");
    btn.setTextColor(b ? DT.muted : DT.onAcc);
    btn.setBackground(V.bgd(a, b ? DT.elev : DT.acc, 14, 0));
    btn.setClickable(!b);
    if (ring != null) ring.setVisibility(b ? View.VISIBLE : View.GONE);
    email.setEnabled(!b); pass.setEnabled(!b);
  }
}
