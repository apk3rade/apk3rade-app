package online.mangoad.apk3rade.dev;

import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.*;
import online.mangoad.core.*;
import online.mangoad.apk3rade.dev.DevData.*;

/**
 * طلب توثيق الحساب (v1.2 endpoint verification-request): GET for the current status, POST with
 * studio_name, website, channel and notes to submit. The screen has one state per answer the server can give:
 * verified (source downloads or tier), request pending, under the download threshold, or ready to submit.
 * Every server error is shown with the API's own Arabic message, and the screen moves to the state the code implies.
 */
final class VerificationScreen extends DScreen {
  LinearLayout body, form, bar; TextView cta, reason, banner;
  Verification v; boolean err, sending; String errMsg;
  V.Field studio, site, channel, notes;
  boolean rejectSeen;

  @Override View create() {
    LinearLayout page = U.col(a); page.setBackgroundColor(DT.bg);
    page.addView(U.appBar(a, "توثيق الحساب", () -> a.pop(), 0, null));
    ScrollView sv = new ScrollView(a); body = U.col(a); body.setPadding(T.dp(a, 16), 0, T.dp(a, 16), T.dp(a, 24)); sv.addView(body);
    page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    bar = U.col(a); bar.setBackgroundColor(DT.bg); bar.setPadding(T.dp(a, 16), T.dp(a, 10), T.dp(a, 16), T.dp(a, 14));
    View barLine = new View(a); barLine.setBackgroundColor(DT.line); bar.addView(barLine, U.lp(-1, 1));
    reason = V.tv(a, "", 12.5f, DT.bad, 500); reason.setGravity(Gravity.CENTER); reason.setPadding(0, T.dp(a, 6), 0, 0); reason.setVisibility(View.GONE); bar.addView(reason);
    cta = V.goldBtn(a, "إرسال الطلب", null); bar.addView(cta, U.lp(-1, T.dp(a, 52))); page.addView(bar);
    render();
    load();
    return page;
  }

  void load() {
    Net.async(() -> DevData.api.verification(), new Net.Cb<Verification>() {
      public void ok(Verification x) { v = x; err = false; render(); }
      public void fail(String e) { err = true; errMsg = e; render(); }
    });
  }

  /** true while the server says the request is still being reviewed. */
  boolean pending() { return v != null && "pending".equals(v.requestStatus); }
  boolean verified() { return v != null && v.verified; }
  /** true when the account cannot submit yet: not verified, no pending request, and the server says not eligible. */
  /** The download threshold is met when the numbers say so, whatever the server's can_request flag does. */
  boolean reached() { return v != null && v.threshold > 0 && v.downloadsTotal >= v.threshold; }
  boolean blocked() { return v != null && !verified() && !pending() && !v.canRequest && !v.eligible && !reached(); }

  void render() {
    if (body == null) return;
    body.removeAllViews();
    if (v == null) {
      if (err) { body.addView(U.state(a, R.drawable.ic_wifi_off, true, "تعذّر تحميل حالة التوثيق", errMsg, "إعادة المحاولة", () -> { err = false; render(); load(); }, null, null), U.lp(-1, -2)); syncCta(); return; }
      body.addView(V.tv(a, "جارٍ التحميل", 14, DT.muted, 400), U.lpm(-1, -2, 20));
      syncCta(); return;
    }
    // intro
    LinearLayout intro = U.col(a); intro.setPadding(0, T.dp(a, 6), 0, T.dp(a, 4));
    intro.addView(V.tv(a, "علامة موثّق بجانب اسمك", 20, DT.text, 700, 28));
    intro.addView(V.tv(a, "التوثيق يظهر بجانب اسمك في المتجر والشات وصفحة مطوّرك. تراجعه الإدارة بعد إرسال الطلب.", 13.5f, DT.muted, 400, 21), U.lpm(-1, -2, 6));
    body.addView(intro);
    if (banner != null && banner.getVisibility() == View.VISIBLE) body.addView(bannerBox(), U.lpm(-1, -2, 12));
    if (verified()) body.addView(verifiedCard(), U.lpm(-1, -2, 12));
    else if (pending()) body.addView(pendingCard(), U.lpm(-1, -2, 12));
    else if (blocked()) body.addView(thresholdCard(), U.lpm(-1, -2, 12));
    if (!verified() && !pending()) body.addView(formBox(), U.lpm(-1, -2, 12));
    syncCta();
  }

  LinearLayout bannerBox() {
    LinearLayout n = U.row(a); n.setPadding(T.dp(a, 12), T.dp(a, 10), T.dp(a, 12), T.dp(a, 10)); n.setBackground(V.bgd(a, DT.badT, 12, 0));
    n.addView(U.icon(a, R.drawable.ic_alert, DT.bad, 18));
    TextView t = V.tv(a, banner.getText().toString(), 13, DT.text, 400, 20); t.setPadding(T.dp(a, 8), 0, 0, 0); n.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    return n;
  }

  /** The verified state: which source earned it decides the wording, because a tier badge ends with the tier and a download badge does not. */
  LinearLayout verifiedCard() {
    LinearLayout c = U.col(a); c.setPadding(T.dp(a, 14), T.dp(a, 14), T.dp(a, 14), T.dp(a, 14)); c.setBackground(V.bgd(a, DT.pendT, 16, 0));
    LinearLayout top = U.row(a);
    FrameLayout ck = new FrameLayout(a); ck.setBackground(V.bgd(a, DT.pend, 999, 0));
    ck.addView(U.icon(a, R.drawable.ic_check, 0xFFFFFFFF, 18), new FrameLayout.LayoutParams(T.dp(a, 18), T.dp(a, 18), Gravity.CENTER));
    top.addView(ck, new LinearLayout.LayoutParams(T.dp(a, 36), T.dp(a, 36)));
    TextView t = V.tv(a, "حسابك موثّق", 16, DT.text, 700, 22); t.setPadding(T.dp(a, 10), 0, 0, 0); top.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    c.addView(top);
    String line;
    if ("downloads".equals(v.source)) line = "التوثيق عن " + V.n(v.threshold) + " تحميل، ويبقى بعد انتهاء العضوية.";
    else if ("tier".equals(v.source)) line = "التوثيق من العضوية الفعّالة، وينتهي معها.";
    else line = "حسابك موثّق.";
    c.addView(V.tv(a, line, 13, DT.muted, 400, 20), U.lpm(-1, -2, 8));
    if ("tier".equals(v.source) && v.earned) c.addView(V.tv(a, "وصلت أيضاً إلى توثيق التحميلات، فيبقى بعد انتهاء العضوية.", 13, DT.muted, 400, 20), U.lpm(-1, -2, 4));
    return c;
  }

  LinearLayout pendingCard() {
    LinearLayout c = U.col(a); c.setPadding(T.dp(a, 14), T.dp(a, 14), T.dp(a, 14), T.dp(a, 14)); c.setBackground(V.bgd(a, DT.accTint, 16, 0));
    LinearLayout top = U.row(a);
    top.addView(U.icon(a, R.drawable.ic_clock, DT.accText, 22), new LinearLayout.LayoutParams(T.dp(a, 22), T.dp(a, 22)));
    TextView t = V.tv(a, "طلبك قيد المراجعة", 16, DT.text, 700, 22); t.setPadding(T.dp(a, 8), 0, 0, 0); top.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    c.addView(top);
    if (!v.requestedAt.isEmpty()) c.addView(V.tv(a, "أرسلناه في " + DevData.date(v.requestedAt), 13, DT.muted, 400, 20), U.lpm(-1, -2, 6));
    String[][] rows = {{"studio_name", "اسم الاستوديو"}, {"website", "الموقع"}, {"channel", "قناة التواصل"}, {"notes", "ملاحظات"}};
    boolean any = false;
    for (String[] r : rows) { String val = v.request.get(r[0]); if (val == null || val.isEmpty()) continue; any = true; c.addView(V.kv(a, r[1], val), U.lpm(-1, -2, 6)); }
    if (any) c.addView(new View(a), U.lp(-1, 0));
    c.addView(V.tv(a, "سنراسلك على القناة التي أدخلتها عند اكتمال المراجعة.", 13, DT.muted, 400, 20), U.lpm(-1, -2, 8));
    return c;
  }

  LinearLayout thresholdCard() {
    LinearLayout c = U.col(a); c.setPadding(T.dp(a, 14), T.dp(a, 14), T.dp(a, 14), T.dp(a, 14)); c.setBackground(V.bgd(a, DT.elev, 16, 0));
    c.addView(V.tv(a, "لم تصل بعد إلى حد التوثيق المجاني", 15, DT.text, 700, 22));
    c.addView(V.tv(a, V.n(v.downloadsTotal) + " من " + V.n(v.threshold) + " تنزيل", 13, DT.muted, 500, 20), U.lpm(-1, -2, 6));
    U.Bar pb = new U.Bar(a, DT.line, DT.acc, T.dp(a, 4));
    pb.set(v.threshold <= 0 ? 1f : Math.min(1f, v.downloadsTotal / (float) v.threshold));
    c.addView(pb, U.lpm(-1, T.dp(a, 4), 8));
    c.addView(V.tv(a, "التوثيق المجاني يُمنح عند " + V.n(v.threshold) + " تحميل. يمكنك إرسال الطلب بعد الوصول إلى الحد.", 13, DT.muted, 400, 20), U.lpm(-1, -2, 8));
    return c;
  }

  LinearLayout formBox() {
    LinearLayout box = U.col(a);
    studio = V.field(a, "اسم الاستوديو", studio == null ? "" : studio.text(), "الاسم الذي تريد أن يظهر", InputType.TYPE_CLASS_TEXT, 1, 80);
    site = V.field(a, "الموقع", site == null ? "" : site.text(), "https://", InputType.TYPE_TEXT_VARIATION_URI, 1, 200);
    site.et.setTextDirection(View.TEXT_DIRECTION_LTR);
    channel = V.field(a, "قناة التواصل", channel == null ? "" : channel.text(), "تيليجرام أو بريد أو رقم", InputType.TYPE_CLASS_TEXT, 1, 120);
    notes = V.field(a, "ملاحظات", notes == null ? "" : notes.text(), "نبذة عن أعمالك، وما يساعد الإدارة على المراجعة", InputType.TYPE_CLASS_TEXT, 4, 1000);
    box.addView(studio.root, U.lpm(-1, -2, 4));
    box.addView(site.root, U.lpm(-1, -2, 12));
    box.addView(channel.root, U.lpm(-1, -2, 12));
    box.addView(notes.root, U.lpm(-1, -2, 12));
    return box;
  }

  void syncCta() {
    if (cta == null || reason == null) return;
    reason.setVisibility(View.GONE);
    // No action in the verified or pending states: the card above already says it, so the bar goes away
    // rather than showing a wide disabled button that reads as the main action.
    boolean hasAction = v != null && !verified() && !pending();
    if (bar != null) bar.setVisibility(hasAction ? View.VISIBLE : View.GONE);
    if (v == null) { V.disabled(cta, a); cta.setText("إرسال الطلب"); return; }
    if (blocked()) {
      V.disabled(cta, a); cta.setText("إرسال الطلب");
      reason.setText(reached() ? "الإدارة لم تفتح الإرسال لحسابك بعد. تواصل معها من الرسائل."
          : "يُفتح الإرسال عند " + V.n(v.threshold) + " تحميل، ولديك " + V.n(v.downloadsTotal) + ".");
      reason.setVisibility(View.VISIBLE); return;
    }
    if (sending) { V.disabled(cta, a); cta.setText("جارٍ الإرسال…"); return; }
    cta.setText("إرسال الطلب"); cta.setBackground(V.bgd(a, DT.acc, 14, 0)); cta.setTextColor(DT.onAcc); cta.setClickable(true);
    cta.setOnClickListener(x -> submit());
  }

  /** Result carrier so the API error code survives the background call (Net hands back only a message). */
  static final class Res { Verification v; String code = "", msg = ""; }

  void submit() {
    if (sending || v == null || verified() || pending() || blocked()) return;
    final String st = studio.text(), si = site.text(), ch = channel.text(), no = notes.text();
    studio.error(null); site.error(null); channel.error(null);
    if (st.isEmpty()) { studio.error("أدخل اسم الاستوديو"); return; }
    if (!si.isEmpty() && !si.startsWith("http://") && !si.startsWith("https://")) { site.error("الرابط يجب أن يبدأ بـ https"); return; }
    if (ch.isEmpty()) { channel.error("أدخل قناة تواصل"); return; }
    sending = true; banner = null; render();
    Net.async(() -> {
      Res r = new Res();
      try { r.v = DevData.api.submitVerification(st, si, ch, no); }
      catch (DevData.ApiError e) { r.code = e.code == null ? "" : e.code; r.msg = e.getMessage() == null ? "" : e.getMessage(); }
      catch (Throwable t) { r.msg = "تعذّر إرسال الطلب، تحقق من الإنترنت وحاول مرة أخرى"; }
      return r;
    }, new Net.Cb<Res>() {
      public void ok(Res r) {
        sending = false;
        if (r.v != null) { v = r.v; banner = null; render(); Toast.makeText(a, "تم إرسال طلب التوثيق", Toast.LENGTH_LONG).show(); return; }
        onError(r.code, r.msg);
      }
      public void fail(String e) { sending = false; onError("", e); }
    });
  }

  /** The server's Arabic message is the copy; the code decides what the screen does next. */
  void onError(String code, String message) {
    String msg = message == null || message.isEmpty() ? "تعذّر إرسال الطلب، حاول مرة أخرى" : message;
    banner = V.tv(a, msg, 13, DT.text, 400, 20);
    render();
    if ("already_pending".equals(code) || "already_verified".equals(code) || "not_eligible".equals(code) || "forbidden".equals(code)) load();
  }

  LinearLayout.LayoutParams lpm(int top) { LinearLayout.LayoutParams p = U.lpm(-1, -2, top); return p; }
}
