package online.mangoad.apk3rade.dev;

import android.view.View;
import android.widget.*;
import java.util.Locale;
import online.mangoad.core.*;
import online.mangoad.apk3rade.dev.DevData.*;

/** Shared review/comment rendering (spec component «Comment block»). */
final class ReviewsUi {
  static String stars(int n) { StringBuilder b = new StringBuilder(); for (int i = 0; i < 5; i++) b.append(i < n ? "★" : "☆"); return b.toString(); }
  static View comment(DevActivity a, Review r, App app, Runnable changed) {
    LinearLayout c = U.col(a); c.setPadding(T.dp(a, 16), T.dp(a, 12), T.dp(a, 16), T.dp(a, 12));
    LinearLayout head = U.row(a);
    head.addView(V.avatar(a, r.author, 40, false), new LinearLayout.LayoutParams(T.dp(a, 40), T.dp(a, 40)));
    LinearLayout m = U.col(a); m.setPadding(T.dp(a, 10), 0, T.dp(a, 10), 0);
    m.addView(V.tv(a, r.author, 15, DT.text, 600, 20));
    m.addView(V.tv(a, stars(r.stars), 13, DT.accText, 400, 18));
    head.addView(m, new LinearLayout.LayoutParams(0, -2, 1));
    head.addView(V.tv(a, r.date, 13, DT.muted, 500));
    c.addView(head);
    c.addView(V.tv(a, r.text, 15, DT.text, 400, 24), U.lpm(-1, -2, 8));
    if (r.reply != null) {
      LinearLayout rb = U.col(a); rb.setPadding(T.dp(a, 12), T.dp(a, 10), T.dp(a, 12), T.dp(a, 10)); rb.setBackground(V.bgd(a, DT.elev, 12, 0));
      View bar = new View(a); bar.setBackgroundColor(DT.acc);
      LinearLayout inner = U.row(a); inner.addView(bar, new LinearLayout.LayoutParams(T.dp(a, 3), -1));
      LinearLayout rc = U.col(a); rc.setPadding(T.dp(a, 10), 0, 0, 0);
      rc.addView(V.tv(a, "رُدّك · " + app.name, 12.5f, DT.accText, 700, 18)); rc.addView(V.tv(a, r.reply, 14, DT.text, 400, 22), U.lpm(-2, -2, 2));
      inner.addView(rc, new LinearLayout.LayoutParams(0, -2, 1)); rb.addView(inner);
      c.addView(rb, U.lpm(-1, -2, 8));
      TextView again = V.tv(a, "↩ رد", 13, DT.accText, 700);
      again.setPadding(T.dp(a, 10), T.dp(a, 5), T.dp(a, 10), T.dp(a, 5)); again.setBackground(V.bgd(a, DT.accTint, 999, 0));
      again.setOnClickListener(v -> replySheet(a, app, r, changed)); U.press(again);
      LinearLayout ar = U.row(a); ar.setPadding(0, T.dp(a, 8), 0, 0); ar.addView(again); c.addView(ar);
    } else {
      c.addView(inlineReply(a, app, r, changed), U.lpm(-1, -2, 10));
    }
    return c;
  }
  /** The reply box lives on the review itself: type, watch the count, send. No sheet between the developer and the words. */
  static View inlineReply(DevActivity a, App app, Review r, Runnable changed) {
    LinearLayout box = U.row(a); box.setGravity(android.view.Gravity.CENTER_VERTICAL);
    box.setPadding(T.dp(a, 8), T.dp(a, 6), T.dp(a, 8), T.dp(a, 6)); box.setBackground(V.bgd(a, DT.elev, 12, DT.line));
    EditText et = new EditText(a); et.setHint("اكتب رداً علينا…"); et.setHintTextColor(DT.muted); et.setTextColor(DT.text);
    et.setTextSize(14); et.setBackground(null); et.setMaxLines(3); et.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
    et.setPadding(0, T.dp(a, 6), T.dp(a, 8), T.dp(a, 6)); et.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG_RTL);
    box.addView(et, new LinearLayout.LayoutParams(0, -2, 1));
    TextView count = V.tv(a, "0/500", 12, DT.muted, 500); count.setPadding(T.dp(a, 6), 0, T.dp(a, 8), 0);
    box.addView(count);
    TextView send = U.tvc(a, "↩", 17, DT.onAcc, 700); send.setGravity(android.view.Gravity.CENTER);
    send.setBackground(V.bgd(a, DT.acc, 10, 0));
    box.addView(send, new LinearLayout.LayoutParams(T.dp(a, 40), T.dp(a, 40)));
    final boolean[] busy = {false};
    et.addTextChangedListener(new android.text.TextWatcher() {
      public void beforeTextChanged(CharSequence s2, int st, int c2, int af) { }
      public void onTextChanged(CharSequence s2, int st, int b2, int c2) { }
      public void afterTextChanged(android.text.Editable e) {
        int n = e.length(); count.setText(V.n(n) + "/500");
        if (n > 500) { e.delete(500, n); return; }
        count.setTextColor(n > 0 ? DT.text : DT.muted);
      }
    });
    send.setOnClickListener(v -> {
      String t = et.getText().toString().trim();
      if (t.isEmpty()) { et.setHint("اكتب الرد أولاً"); et.setHintTextColor(DT.bad); return; }
      if (busy[0]) return; busy[0] = true;
      send.setAlpha(0.6f);
      Net.async(() -> { DevData.api.reply(app.pkg, r.id, t); return true; }, new Net.Cb<Boolean>() {
        public void ok(Boolean b) { r.reply = t; if (changed != null) changed.run(); }
        public void fail(String e2) { busy[0] = false; send.setAlpha(1f); et.setHint(e2 == null ? "تعذّر الإرسال" : e2); et.setHintTextColor(DT.bad); }
      });
    });
    return box;
  }
  static void replySheet(DevActivity a, App app, Review r, Runnable changed) {
    LinearLayout box = V.sheetBox(a, "رد على " + r.author);
    V.Field f = V.field(a, "ردك", "", "اكتب رداً مهذباً وواضحاً", 0, 3, 1000);
    box.addView(f.root, U.lpm(-1, -2, 4));
    TextView send = V.goldBtn(a, "إرسال الرد", null);
    send.setOnClickListener(v -> {
      String t = f.text(); if (t.isEmpty()) { f.error("اكتب الرد أولاً"); return; }
      V.disabled(send, a);
      Net.async(() -> { DevData.api.reply(app.pkg, r.id, t); return true; }, new Net.Cb<Boolean>() {
        public void ok(Boolean b) { r.reply = t; a.dismissSheet(); Toast.makeText(a, "تم إرسال الرد", Toast.LENGTH_SHORT).show(); if (changed != null) changed.run(); }
        public void fail(String e) { send.setEnabled(true); f.error(e == null ? "تعذّر الإرسال" : e); send.setBackground(V.bgd(a, DT.acc, 14, 0)); send.setTextColor(DT.onAcc); }
      });
    });
    box.addView(send, U.lpm(-1, T.dp(a, 52), 14));
    a.showSheet(box);
  }
}
