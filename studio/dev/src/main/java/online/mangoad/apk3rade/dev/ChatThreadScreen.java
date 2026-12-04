package online.mangoad.apk3rade.dev;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.*;
import online.mangoad.core.*;
import online.mangoad.apk3rade.dev.DevData.*;

/** Thread with one user or admin: GET chat-thread, POST chat-send. Opening it marks their messages read server-side, exactly like the website. */
final class ChatThreadScreen extends DScreen {
  final int partnerId; final String partnerName; ChatThread th; boolean err; String errMsg; boolean sending; String sendErr;
  LinearLayout rows, wrap; ScrollView sc; EditText input; TextView sendBtn, errLine;
  ChatThreadScreen(int id, String name) { partnerId = id; partnerName = name; }
  @Override View create() {
    LinearLayout page = U.col(a); page.setBackgroundColor(DT.bg);
    page.addView(U.appBar(a, partnerName, () -> a.pop(), 0, null));
    wrap = U.col(a); page.addView(wrap, new LinearLayout.LayoutParams(-1, 0, 1));
    render(); load(); return page;
  }
  void load() { Net.async(() -> DevData.api.thread(partnerId, null), new Net.Cb<ChatThread>() { public void ok(ChatThread t) { th = t; err = false; render(); } public void fail(String e) { err = true; errMsg = e; render(); } }); }
  void render() {
    if (wrap == null) return; wrap.removeAllViews();
    if (th == null) { wrap.addView(err ? U.state(a, R.drawable.ic_wifi_off, true, "تعذّر تحميل المحادثة", errMsg, "إعادة المحاولة", () -> { err = false; render(); load(); }, null, null) : V.tv(a, "جارٍ التحميل", 14, DT.muted, 400), U.lpm(-1, -2, 32)); return; }
    if (!th.partner.lastSeen.isEmpty()) {
      LinearLayout st = U.row(a); st.setPadding(T.dp(a, 16), T.dp(a, 4), T.dp(a, 16), T.dp(a, 4));
      st.addView(V.tv(a, th.partner.lastSeen, 12, th.partner.online ? DT.ok : DT.muted, 500));
      wrap.addView(st);
    }
    sc = new ScrollView(a); rows = U.col(a); rows.setPadding(0, T.dp(a, 8), 0, T.dp(a, 8)); sc.addView(rows); wrap.addView(sc, new LinearLayout.LayoutParams(-1, 0, 1));
    for (ChatMsg m : th.messages) rows.addView(bubble(m));
    if (th.messages.isEmpty()) rows.addView(V.tv(a, "لا توجد رسائل في هذه المحادثة بعد.", 14, DT.muted, 400), U.lpm(-1, -2, 24));
    if (th.canSend) {
      View line = new View(a); line.setBackgroundColor(DT.line); wrap.addView(line, U.lp(-1, 1));
      LinearLayout comp = U.col(a); comp.setBackgroundColor(DT.surface); comp.setPadding(T.dp(a, 12), T.dp(a, 8), T.dp(a, 12), T.dp(a, 10));
      LinearLayout bar = U.row(a);
      input = new EditText(a); input.setTypeface(T.face(400)); input.setTextSize(15); input.setTextColor(DT.text); input.setHintTextColor(DT.muted);
      input.setHint("اكتب رسالة..."); input.setBackground(V.bgd(a, DT.elev, 22, 0)); input.setPadding(T.dp(a, 14), T.dp(a, 10), T.dp(a, 14), T.dp(a, 10)); input.setMaxLines(4);
      bar.addView(input, new LinearLayout.LayoutParams(0, -2, 1));
      sendBtn = U.tvc(a, "↑", 20, DT.onAcc, 700); sendBtn.setGravity(Gravity.CENTER); sendBtn.setBackground(V.bgd(a, DT.acc, 999, 0));
      LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(T.dp(a, 44), T.dp(a, 44)); sp.setMarginStart(T.dp(a, 8)); bar.addView(sendBtn, sp);
      comp.addView(bar);
      errLine = V.tv(a, sendErr == null ? "" : sendErr, 12, DT.bad, 500); comp.addView(errLine);
      wrap.addView(comp);
      sendBtn.setOnClickListener(v -> send());
      if (sending) { sendBtn.setText("…"); V.disabled(sendBtn, a); }
    } else {
      wrap.addView(V.note(a, "لا يمكنك إرسال رسالة لهذا الحساب الآن.", false), U.lpm(-1, -2, 8));
    }
  }
  View bubble(ChatMsg m) {
    LinearLayout row = U.row(a); row.setPadding(T.dp(a, 16), T.dp(a, 3), T.dp(a, 16), T.dp(a, 3));
    TextView b = V.tv(a, m.text, 15, m.mine ? DT.onAcc : DT.text, 400, 22);
    b.setPadding(T.dp(a, 12), T.dp(a, 9), T.dp(a, 12), T.dp(a, 9));
    b.setBackground(V.bgd(a, m.mine ? DT.acc : DT.surface, 16, m.mine ? 0 : DT.line));
    b.setMaxWidth((int) (a.getResources().getDisplayMetrics().widthPixels * 0.76f));
    if (m.mine) row.setGravity(Gravity.END); else row.setGravity(Gravity.START);
    row.addView(b);
    return row;
  }
  void send() {
    if (sending) return;
    final String t = input.getText().toString().trim();
    if (t.isEmpty()) { errLine.setText("اكتب رسالة أولاً"); return; }
    sending = true; sendBtn.setText("…");
    Net.async(() -> DevData.api.chatSend(partnerId, t, null), new Net.Cb<ChatMsg>() {
      public void ok(ChatMsg m) { sending = false; th.messages.add(m); render(); sc.post(() -> sc.fullScroll(View.FOCUS_DOWN)); }
      public void fail(String e) { sending = false; sendErr = e == null ? "تعذّر الإرسال" : e; render(); }
    });
    input.setText("");
  }
}
