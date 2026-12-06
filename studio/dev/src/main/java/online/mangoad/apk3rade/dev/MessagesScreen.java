package online.mangoad.apk3rade.dev;

import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.*;
import online.mangoad.core.*;
import online.mangoad.apk3rade.dev.DevData.*;

/** الرسائل (spec 12 + the messages frame): segmented control switches direct messages and the community room without leaving the area. Room name, max length and rate rules all come from GET community. */
final class MessagesScreen extends DScreen {
  int seg; // 0 الرسائل, 1 المجتمع
  LinearLayout body; LinearLayout segRow;
  Inbox inbox; boolean inboxErr; String inboxErrMsg;
  Room room; boolean roomErr; String roomErrMsg;
  boolean sending; String sendErr; boolean loaded; android.os.Handler poll; Runnable tick;
  @Override View create() {
    LinearLayout page = U.col(a); page.setBackgroundColor(DT.bg);
    LinearLayout head = U.row(a); head.setPadding(T.dp(a, 16), T.dp(a, 14), T.dp(a, 16), T.dp(a, 8));
    head.addView(V.tv(a, "الرسائل", 24, DT.text, 700, 30));
    page.addView(head);
    // segmented control: الرسائل | المجتمع
    segRow = U.row(a); segRow.setBackground(V.bgd(a, DT.elev, 12, 0)); segRow.setPadding(T.dp(a, 3), T.dp(a, 3), T.dp(a, 3), T.dp(a, 3));
    LinearLayout segWrap = U.col(a); segWrap.setPadding(T.dp(a, 16), 0, T.dp(a, 16), 0); segWrap.addView(segRow, U.lp(-1, T.dp(a, 44))); page.addView(segWrap);
    body = U.col(a); page.addView(body, new LinearLayout.LayoutParams(-1, 0, 1));
    paintSeg(); render(); load();
    return page;
  }
  @Override void onShow() { if (loaded) load(); }
  /** 15-second refresh of the room while it is visible, newest-known id as `after`. Reads never touch the send rate limiter. */
  void startPoll() {
    stopPoll();
    if (room == null) return;
    poll = new android.os.Handler(android.os.Looper.getMainLooper());
    tick = () -> {
      final long after = room == null ? 0 : room.maxId;
      Net.async(() -> DevData.api.community(after), new Net.Cb<Room>() {
        public void ok(Room r) {
          if (room == null) return;
          boolean added = false;
          for (CMsg m : r.messages) { boolean dup = false; for (CMsg x : room.messages) if (x.id == m.id) { dup = true; break; } if (!dup) { room.messages.add(m); added = true; } }
          if (r.maxId > room.maxId) room.maxId = r.maxId;
          if (added && seg == 1) { render(); listSc.post(() -> listSc.fullScroll(View.FOCUS_DOWN)); }
          if (poll != null && seg == 1) poll.postDelayed(tick, 15000);
        }
        public void fail(String e) { if (poll != null && seg == 1) poll.postDelayed(tick, 15000); }
      });
    };
    poll.postDelayed(tick, 15000);
  }
  void stopPoll() { if (poll != null && tick != null) poll.removeCallbacks(tick); poll = null; }
  void load() {
    loaded = true;
    Net.async(() -> DevData.api.inbox(), new Net.Cb<Inbox>() { public void ok(Inbox x) { inbox = x; inboxErr = false; render(); } public void fail(String e) { inboxErr = true; inboxErrMsg = e; render(); } });
    Net.async(() -> DevData.api.community(0), new Net.Cb<Room>() { public void ok(Room r) { room = r; roomErr = false; render(); } public void fail(String e) { roomErr = true; roomErrMsg = e; render(); } });
  }
  void paintSeg() {
    segRow.removeAllViews();
    String[] labels = {"الرسائل", "المجتمع"};
    for (int i = 0; i < 2; i++) {
      final int k = i; TextView t = U.tvc(a, labels[i], 14, k == seg ? DT.text : DT.muted, 600); t.setGravity(Gravity.CENTER);
      if (k == seg) t.setBackground(V.bgd(a, DT.surface, 10, DT.line));
      t.setOnClickListener(v -> { seg = k; paintSeg(); render(); if (k == 1) startPoll(); else stopPoll(); }); U.press(t);
      segRow.addView(t, new LinearLayout.LayoutParams(0, -1, 1));
    }
  }
  void render() { if (body == null) return; paintSeg(); body.removeAllViews(); if (seg == 0) dms(); else community(); }

  // ---------- direct messages ----------
  void dms() {
    if (inbox == null) { body.addView(inboxErr ? U.state(a, R.drawable.ic_wifi_off, true, "تعذّر تحميل الرسائل", inboxErrMsg, "إعادة المحاولة", () -> { inboxErr = false; render(); load(); }, null, null) : V.tv(a, "جارٍ التحميل", 14, DT.muted, 400), U.lpm(-1, -2, 32)); return; }
    if (!inbox.allowDev) { body.addView(V.note(a, "استقبال رسائل المطورين مغلق من إعدادات حسابك. يمكنك تشغيله من حسابي.", false), U.lpm(-1, -2, 12)); }
    if (inbox.convs.isEmpty()) {
      LinearLayout e = U.col(a); e.setGravity(Gravity.CENTER_HORIZONTAL); e.setPadding(T.dp(a, 32), T.dp(a, 64), T.dp(a, 32), 0);
      FrameLayout art = new FrameLayout(a); art.setBackground(V.bgd(a, DT.accTint, 24, 0)); art.addView(U.icon(a, R.drawable.ic_chat, DT.accText, 36), new FrameLayout.LayoutParams(T.dp(a, 36), T.dp(a, 36), Gravity.CENTER));
      e.addView(art, new LinearLayout.LayoutParams(T.dp(a, 96), T.dp(a, 96)));
      e.addView(V.tv(a, "لا توجد رسائل بعد", 17, DT.text, 700, 24), U.lpm(-2, -2, 16));
      e.addView(V.tv(a, "ستظهر هنا رسائل الإدارة والمستخدمين عن تطبيقاتك.", 14, DT.muted, 400, 22), U.lpm(-2, -2, 6));
      body.addView(e); return;
    }
    ScrollView sv = new ScrollView(a); LinearLayout list = U.col(a); sv.addView(list); body.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    for (Conv c : inbox.convs) list.addView(convRow(c));
    if (inbox.retentionDays > 0) list.addView(V.tv(a, "تُحفظ الرسائل " + V.n(inbox.retentionDays) + " أيام ثم تُحذف تلقائياً.", 12.5f, DT.muted, 400, 18), U.lpm(-1, -2, 14));
  }
  View convRow(Conv c) {
    boolean admin = "إدارة".equals(c.badge);
    LinearLayout r = U.row(a); r.setMinimumHeight(T.dp(a, 72)); r.setPadding(T.dp(a, 16), T.dp(a, 10), T.dp(a, 16), T.dp(a, 10));
    if (admin) r.addView(V.avatar(a, c.name, 44, true), new LinearLayout.LayoutParams(T.dp(a, 44), T.dp(a, 44)));
    else if (!c.avatar.isEmpty()) { FrameLayout f = new FrameLayout(a); ImageView im = new ImageView(a); im.setScaleType(ImageView.ScaleType.CENTER_CROP); f.setClipToOutline(true); f.setBackground(V.bgd(a, DT.elev, 999, 0)); f.addView(im, new FrameLayout.LayoutParams(-1, -1)); Net.image(im, c.avatar, 120); r.addView(f, new LinearLayout.LayoutParams(T.dp(a, 44), T.dp(a, 44))); }
    else r.addView(V.avatar(a, c.name, 44, false), new LinearLayout.LayoutParams(T.dp(a, 44), T.dp(a, 44)));
    LinearLayout m = U.col(a); m.setPadding(T.dp(a, 12), 0, T.dp(a, 12), 0);
    LinearLayout top = U.row(a); top.addView(V.tv(a, c.name, 15, DT.text, 700, 20));
    if (admin) { TextView b = V.pill(a, "رسمي", DT.accText, DT.accTint); LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2); bp.setMarginStart(T.dp(a, 6)); top.addView(b, bp); }
    m.addView(top);
    TextView pv = V.tv(a, (c.lastMine ? "أنت: " : "") + c.last, 14, c.unread > 0 ? DT.text : DT.muted, 400, 20); pv.setSingleLine(true); pv.setEllipsize(android.text.TextUtils.TruncateAt.END); m.addView(pv);
    r.addView(m, new LinearLayout.LayoutParams(0, -2, 1));
    LinearLayout end = U.col(a); end.setGravity(Gravity.END);
    TextView ct = V.tv(a, shortTime(c.lastAt), 12.5f, DT.muted, 500); ct.setSingleLine(true); ct.setGravity(Gravity.END);
    ct.setMinWidth(T.dp(a, 46));
    // the time must never be squeezed: it sizes to its own text at every font scale
    end.addView(ct, new LinearLayout.LayoutParams(-2, -2));
    if (c.unread > 0) { TextView b = V.pill(a, String.valueOf(c.unread), 0xFFFFFFFF, 0xFFDC2626); LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2); bp.topMargin = T.dp(a, 4); end.addView(b, bp); }
    r.addView(end);
    r.setOnClickListener(v -> a.push(new ChatThreadScreen(c.partnerId, c.name))); U.press(r);
    View line = new View(a); line.setBackgroundColor(DT.line);
    LinearLayout wrap = U.col(a); wrap.addView(r); LinearLayout.LayoutParams lp = U.lp(-1, 1); lp.leftMargin = T.dp(a, 16); lp.rightMargin = T.dp(a, 16); wrap.addView(line, lp);
    return wrap;
  }
  static String shortTime(String iso) {
    if (iso == null || iso.length() < 16) return "";
    try {
      String s = iso.substring(11, 16);           // server may send "13:2" as well as "13:20"
      int c = s.indexOf(':'); if (c < 0) return "";
      String h = s.substring(0, c), m = s.substring(c + 1).trim();
      if (m.length() == 1) m = "0" + m;
      return h + ":" + m;
    } catch (Exception e) { return ""; }
  }

  // ---------- community ----------
  EditText input; TextView counter, sendBtn, errLine; LinearLayout rows; ScrollView listSc;
  void community() {
    if (room == null) { body.addView(roomErr ? U.state(a, R.drawable.ic_wifi_off, true, "تعذّر تحميل المجتمع", roomErrMsg, "إعادة المحاولة", () -> { roomErr = false; render(); load(); }, null, null) : V.tv(a, "جارٍ التحميل", 14, DT.muted, 400), U.lpm(-1, -2, 32)); return; }
    // room head
    LinearLayout rh = U.row(a); rh.setPadding(T.dp(a, 16), T.dp(a, 10), T.dp(a, 16), T.dp(a, 10));
    LinearLayout rm = U.col(a);
    rm.addView(V.tv(a, room.name, 16, DT.text, 700, 22));
    rm.addView(V.tv(a, "غرفة واحدة · آخر " + V.n(room.keep) + " رسالة", 12.5f, DT.muted, 500, 18));
    rh.addView(rm, new LinearLayout.LayoutParams(0, -2, 1));
    rh.addView(V.pill(a, "مباشر", DT.ok, DT.okT));
    body.addView(rh);
    listSc = new ScrollView(a); rows = U.col(a); rows.setPadding(0, 0, 0, T.dp(a, 8)); listSc.addView(rows); body.addView(listSc, new LinearLayout.LayoutParams(-1, 0, 1));
    if (room.messages.isEmpty()) {
      LinearLayout e = U.col(a); e.setGravity(Gravity.CENTER_HORIZONTAL); e.setPadding(T.dp(a, 32), T.dp(a, 40), T.dp(a, 32), 0);
      FrameLayout art = new FrameLayout(a); art.setBackground(V.bgd(a, DT.accTint, 24, 0)); art.addView(U.icon(a, R.drawable.ic_chat, DT.accText, 36), new FrameLayout.LayoutParams(T.dp(a, 36), T.dp(a, 36), Gravity.CENTER));
      e.addView(art, new LinearLayout.LayoutParams(T.dp(a, 96), T.dp(a, 96)));
      e.addView(V.tv(a, "لا توجد رسائل في المجتمع", 17, DT.text, 700, 24), U.lpm(-2, -2, 16));
      e.addView(V.tv(a, "كن أول من يكتب في غرفة المطورين، آخر " + V.n(room.keep) + " رسالة تبقى فقط.", 14, DT.muted, 400, 22), U.lpm(-2, -2, 6));
      rows.addView(e);
    }
    for (CMsg m : room.messages) rows.addView(msgRow(m));
    if (!room.note.isEmpty()) rows.addView(V.tv(a, room.note, 12.5f, DT.muted, 400, 18), U.lpm(-1, -2, 10));
    // composer
    LinearLayout comp = U.col(a); comp.setBackgroundColor(DT.surface); comp.setPadding(T.dp(a, 12), T.dp(a, 8), T.dp(a, 12), T.dp(a, 10));
    View line = new View(a); line.setBackgroundColor(DT.line); body.addView(line, U.lp(-1, 1));
    LinearLayout bar = U.row(a);
    input = new EditText(a); input.setTypeface(T.face(400)); input.setTextSize(15); input.setTextColor(DT.text); input.setHintTextColor(DT.muted);
    input.setHint("اكتب في المجتمع..."); input.setBackground(V.bgd(a, DT.elev, 22, 0)); input.setPadding(T.dp(a, 14), T.dp(a, 10), T.dp(a, 14), T.dp(a, 10)); input.setMaxLines(3);
    input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(room.rules.maxLength)});
    bar.addView(input, new LinearLayout.LayoutParams(0, -2, 1));
    sendBtn = U.tvc(a, "↑", 20, DT.onAcc, 700); sendBtn.setGravity(Gravity.CENTER); sendBtn.setBackground(V.bgd(a, DT.acc, 999, 0));
    LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(T.dp(a, 44), T.dp(a, 44)); sp.setMarginStart(T.dp(a, 8)); bar.addView(sendBtn, sp);
    comp.addView(bar);
    LinearLayout meta = U.row(a); meta.setPadding(0, T.dp(a, 6), 0, 0);
    counter = V.tv(a, "0/" + V.n(room.rules.maxLength), 12, DT.muted, 500); meta.addView(counter, new LinearLayout.LayoutParams(0, -2, 1));
    errLine = V.tv(a, "", 12, DT.bad, 500); errLine.setGravity(Gravity.END); meta.addView(errLine);
    comp.addView(meta);
    body.addView(comp);
    input.addTextChangedListener(new TextWatcher() {
      public void beforeTextChanged(CharSequence s, int st, int c, int af) { }
      public void onTextChanged(CharSequence s, int st, int b, int c) { }
      public void afterTextChanged(Editable s) { counter.setText(V.n(s.toString().trim().length()) + "/" + V.n(room.rules.maxLength)); }
    });
    sendBtn.setOnClickListener(v -> sendMsg());
    if (seg == 1 && poll == null) startPoll();
    if (sending) { sendBtn.setText("…"); V.disabled(sendBtn, a); }
    if (sendErr != null && !sendErr.isEmpty()) errLine.setText(sendErr);
  }
  View msgRow(CMsg m) {
    LinearLayout r = U.col(a); r.setPadding(T.dp(a, 16), T.dp(a, 8), T.dp(a, 16), T.dp(a, 8));
    LinearLayout h = U.row(a);
    if (!m.avatar.isEmpty()) { FrameLayout f = new FrameLayout(a); f.setClipToOutline(true); f.setBackground(V.bgd(a, DT.elev, 999, 0)); ImageView im = new ImageView(a); im.setScaleType(ImageView.ScaleType.CENTER_CROP); f.addView(im, new FrameLayout.LayoutParams(-1, -1)); Net.image(im, m.avatar, 120); h.addView(f, new LinearLayout.LayoutParams(T.dp(a, 36), T.dp(a, 36))); }
    else h.addView(V.avatar(a, m.name, 36, false), new LinearLayout.LayoutParams(T.dp(a, 36), T.dp(a, 36)));
    LinearLayout nm = U.row(a); nm.setPadding(T.dp(a, 10), 0, 0, 0);
    nm.addView(V.tv(a, m.mine ? "أنت" : m.name, 14, DT.text, 700, 20));
    if (!m.badge.isEmpty()) { TextView b = V.pill(a, m.badge, "إدارة".equals(m.badge) ? DT.accText : DT.muted, "إدارة".equals(m.badge) ? DT.accTint : DT.elev); LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2); bp.setMarginStart(T.dp(a, 6)); nm.addView(b, bp); }
    h.addView(nm, new LinearLayout.LayoutParams(0, -2, 1));
    TextView mt = V.tv(a, shortTime(m.createdAt), 12, DT.muted, 500); mt.setSingleLine(true); mt.setGravity(Gravity.END);
    LinearLayout.LayoutParams mtp = new LinearLayout.LayoutParams(-2, -2); mtp.setMarginStart(T.dp(a, 8)); h.addView(mt, mtp);
    r.addView(h);
    TextView tx = V.tv(a, m.body, 15, DT.text, 400, 24); tx.setPadding(T.dp(a, 46), T.dp(a, 2), 0, 0); r.addView(tx);
    if (room != null && room.meAdmin && m.id > 0) {
      // admin only, gated on the API's is_admin flag: never inferred from the badge or the name
      r.setOnLongClickListener(v -> { deleteSheet(m); return true; });
    }
    return r;
  }
  /** Delete confirm sheet (spec `communitydelete`): sender + full text, permanent, Cancel is the filled default, delete is the outlined destructive one. */
  void deleteSheet(CMsg m) {
    LinearLayout box = V.sheetBox(a, null);
    LinearLayout head = U.row(a);
    TextView title = V.tv(a, "حذف الرسالة؟", 20, DT.ink, 700, 28); head.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
    FrameLayout tr = new FrameLayout(a); tr.setBackground(V.bgd(a, DT.badT, 999, 0)); tr.addView(U.icon(a, R.drawable.ic_trash, DT.bad, 20), new FrameLayout.LayoutParams(T.dp(a, 20), T.dp(a, 20), Gravity.CENTER));
    head.addView(tr, new LinearLayout.LayoutParams(T.dp(a, 44), T.dp(a, 44)));
    box.addView(head);
    box.addView(V.tv(a, "ستُحذف من الغرفة لكل المطورين.", 14, DT.muted, 400, 22), U.lpm(-2, -2, 6));
    LinearLayout quote = U.col(a); quote.setPadding(T.dp(a, 14), T.dp(a, 12), T.dp(a, 14), T.dp(a, 12)); quote.setBackground(V.bgd(a, DT.elev, 14, 0));
    quote.addView(V.tv(a, m.name + " · " + shortTime(m.createdAt), 12.5f, DT.muted, 600, 18));
    quote.addView(V.tv(a, m.body, 14, DT.text, 400, 22), U.lpm(-2, -2, 4));
    box.addView(quote, U.lpm(-1, -2, 12));
    box.addView(V.tv(a, "الحذف نهائي ولا يمكن التراجع عنه.", 12.5f, DT.muted, 400, 18), U.lpm(-2, -2, 10));
    TextView cancel = V.goldBtn(a, "إلغاء", v -> a.dismissSheet()); box.addView(cancel, U.lpm(-1, T.dp(a, 52), 14));
    TextView del = U.tvc(a, "حذف الرسالة", 15, DT.bad, 700); del.setGravity(Gravity.CENTER); del.setMinHeight(T.dp(a, 52));
    del.setBackground(V.bgd(a, 0, 14, DT.bad));
    del.setOnClickListener(v -> {
      V.disabled(del, a);
      Net.async(() -> DevData.api.communityDelete(m.id), new Net.Cb<Long>() {
        public void ok(Long maxId) { a.dismissSheet(); for (int i = 0; i < room.messages.size(); i++) if (room.messages.get(i).id == m.id) { room.messages.remove(i); break; } if (maxId != null && maxId > 0) room.maxId = maxId; render(); }
        public void fail(String e) { del.setBackground(V.bgd(a, 0, 14, DT.bad)); del.setTextColor(DT.bad); errLine.setText(e == null ? "تعذّر الحذف" : e); a.dismissSheet(); render(); }
      });
    });
    box.addView(del, U.lpm(-1, T.dp(a, 52), 8));
    a.showSheet(box);
  }
  void sendMsg() {
    if (sending || room == null) return;
    final String t = input.getText().toString().trim();
    sendErr = null;
    if (t.isEmpty()) { errLine.setText("اكتب رسالة أولاً"); return; }
    if (t.length() > room.rules.maxLength) { errLine.setText("الحد الأقصى " + V.n(room.rules.maxLength) + " حرفاً"); return; }
    sending = true; sendBtn.setText("…");
    // optimistic row with a sending state until the server answers
    CMsg tmp = new CMsg(); tmp.id = -1; tmp.name = room.meName; tmp.body = t; tmp.mine = true; tmp.createdAt = "";
    LinearLayout pendingRow = (LinearLayout) msgRow(tmp);
    TextView state = V.tv(a, "جارٍ الإرسال…", 11.5f, DT.muted, 500); pendingRow.addView(state);
    rows.addView(pendingRow); listSc.post(() -> listSc.fullScroll(View.FOCUS_DOWN));
    input.setText("");
    Net.async(() -> DevData.api.communitySend(t), new Net.Cb<CMsgSent>() {
      public void ok(CMsgSent s) { sending = false; room.messages.add(s.msg); if (s.room != null && s.room.rules.maxLength > 0) room.rules.maxLength = s.room.rules.maxLength; room.maxId = Math.max(room.maxId, s.msg.id); render(); listSc.post(() -> listSc.fullScroll(View.FOCUS_DOWN)); }
      public void fail(String e) { sending = false; sendErr = e == null ? "تعذّر الإرسال" : e; render(); }
    });
  }
}
