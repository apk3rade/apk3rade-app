package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.content.Context;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.*;

/** Sign in and create an account, inside the app, against the store's own account. */
final class AuthScreen extends Screen {
  boolean register;
  EditText name, email, pass;
  TextView err, primary, switchLink, titleView, sub;
  View busy;
  final Runnable after;

  AuthScreen(boolean register, Runnable after) { this.register = register; this.after = after; }

  @Override boolean top() { return true; }

  @Override View create() {
    Context c = a;
    LinearLayout page = U.col(c);
    page.addView(U.appBar(c, "", () -> a.pop(), 0, null));
    ScrollView sv = new ScrollView(c); sv.setClipToPadding(false);
    LinearLayout col = U.col(c); col.setPadding(T.dp(c, 24), T.dp(c, 8), T.dp(c, 24), T.dp(c, 24));

    titleView = U.tv(c, "", 24, T.text, 700, 32); col.addView(titleView);
    sub = U.tv(c, "", 15, T.muted, 400, 22); col.addView(sub, U.lpm(-1, -2, 6));

    name = field(c, "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS, false);
    col.addView(fieldBlock(c, "الاسم", name), U.lpm(-1, -2, 20));
    email = field(c, "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, false);
    email.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
    col.addView(fieldBlock(c, "البريد الإلكتروني", email), U.lpm(-1, -2, 14));
    pass = field(c, "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD, false);
    col.addView(fieldBlock(c, "كلمة المرور", pass), U.lpm(-1, -2, 14));

    err = U.tv(c, "", 13.5f, T.danger, 500, 20); err.setVisibility(View.GONE);
    col.addView(err, U.lpm(-1, -2, 12));

    primary = U.button(c, "", 0, false, v -> submit());
    col.addView(primary, U.lpm(-1, T.dp(c, 50), 18));

    switchLink = U.tv(c, "", 14, T.link, 600); switchLink.setGravity(Gravity.CENTER);
    switchLink.setPadding(0, T.dp(c, 16), 0, T.dp(c, 8));
    switchLink.setOnClickListener(v -> { register = !register; paint(); });
    col.addView(switchLink, U.lp(-1, -2));

    if (!register) {
      TextView forgot = U.tv(c, "نسيت كلمة المرور؟", 13.5f, T.muted, 500); forgot.setGravity(Gravity.CENTER);
      forgot.setPadding(0, T.dp(c, 4), 0, T.dp(c, 10));
      forgot.setOnClickListener(v -> a.push(new WebScreen("استعادة كلمة المرور", Net.HOME + "auth.php")));
      col.addView(forgot, U.lp(-1, -2));
    }
    sv.addView(col); page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    paint();
    return page;
  }

  void paint() {
    Context c = a;
    titleView.setText(register ? "إنشاء حساب" : "تسجيل الدخول");
    sub.setText(register ? "حساب واحد على إيبك عربي: يفتح لك نسخ الأعضاء وتقييماتك وتحميلاتك." : "سجّل الدخول بحسابك على إيبك عربي.");
    primary.setText(register ? "إنشاء الحساب" : "دخول");
    switchLink.setText(register ? "عندك حساب بالفعل؟ سجّل الدخول" : "معندكش حساب؟ أنشئ حساب جديد");
    name.setVisibility(register ? View.VISIBLE : View.GONE);
    if (name.getParent() != null) ((View) name.getParent()).setVisibility(register ? View.VISIBLE : View.GONE);
    err.setVisibility(View.GONE);
  }

  EditText field(Context c, String hint, int type, boolean multi) {
    EditText e = new EditText(c);
    e.setHint(hint); e.setHintTextColor(T.muted); e.setTextColor(T.text); e.setTextSize(15); e.setTypeface(T.face(400));
    e.setBackground(null); e.setSingleLine(!multi);
    e.setInputType(type);
    e.setPadding(0, 0, 0, 0); e.setIncludeFontPadding(false);
    e.setImeOptions(EditorInfo.IME_ACTION_NEXT);
    return e;
  }

  /** Label above a bordered field: the same card surface the rest of the app uses. */
  View fieldBlock(Context c, String label, EditText e) {
    LinearLayout b = U.col(c);
    b.setPadding(T.dp(c, 14), T.dp(c, 10), T.dp(c, 14), T.dp(c, 10));
    b.setBackground(U.bg(c, T.surface, 14, T.line));
    b.addView(U.tv(c, label, 12.5f, T.muted, 500, 18));
    b.addView(e, U.lpm(-1, T.dp(c, 30), 4));
    return b;
  }

  void submit() {
    String n = name.getText().toString().trim(), m = email.getText().toString().trim(), p = pass.getText().toString();
    Context c = a;
    if (m.isEmpty() || !m.contains("@")) { show("اكتب بريد إلكتروني صحيح"); return; }
    if (p.length() < 6) { show("كلمة المرور قصيرة"); return; }
    if (register && n.isEmpty()) { show("اكتب اسمك"); return; }
    busy(true);
    Net.async(() -> register ? Acct.register(n, m, p) : Acct.login(m, p), new Net.Cb<Acct.User>() {
      public void ok(Acct.User u) { busy(false); if (after != null) after.run(); a.pop(); Toast.makeText(c, register ? "تم إنشاء الحساب" : "تم تسجيل الدخول", Toast.LENGTH_SHORT).show(); }
      public void fail(String e) { busy(false); show(Acct.ar(e)); }
    });
  }

  void busy(boolean on) {
    primary.setEnabled(!on);
    primary.setText(on ? (register ? "بننشئ الحساب…" : "بندخّل…") : (register ? "إنشاء الحساب" : "دخول"));
    primary.setAlpha(on ? 0.6f : 1f);
    if (on) err.setVisibility(View.GONE);
  }

  void show(String m) { err.setText(m); err.setVisibility(View.VISIBLE); }
}
