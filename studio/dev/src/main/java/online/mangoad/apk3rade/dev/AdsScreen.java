package online.mangoad.apk3rade.dev;

import android.content.Intent;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.*;
import online.mangoad.core.*;
import online.mangoad.apk3rade.dev.DevData.*;

/**
 * رصيد الإعلانات: the balance a developer's ads draw on, and buying more of it from inside the app.
 * Every amount comes from the server; the app never invents a price or a package.
 */
final class AdsScreen extends DScreen {
  LinearLayout body, bar, amountsRow; TextView cta, hint; Ads ads; boolean err, busy;
  String errMsg = "", msg = ""; double chosen;

  @Override View create() {
    LinearLayout page = U.col(a); page.setBackgroundColor(DT.bg);
    page.addView(U.appBar(a, "رصيد الإعلانات", () -> a.pop(), 0, null));
    ScrollView sv = new ScrollView(a); body = U.col(a); body.setPadding(0, 0, 0, T.dp(a, 16)); sv.addView(body);
    page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    bar = U.col(a); bar.setBackgroundColor(DT.bg); bar.setPadding(T.dp(a, 16), T.dp(a, 8), T.dp(a, 16), T.dp(a, 14));
    hint = V.tv(a, "", 12.5f, DT.muted, 500); hint.setGravity(Gravity.CENTER); hint.setPadding(0, 0, 0, T.dp(a, 8)); bar.addView(hint);
    page.addView(bar);
    render(); load();
    return page;
  }

  @Override void onShow() { if (ads != null && !busy) load(); }

  LinearLayout.LayoutParams lpm(int top) { LinearLayout.LayoutParams p = U.lpm(-1, -2, top); p.leftMargin = T.dp(a, 16); p.rightMargin = T.dp(a, 16); return p; }

  void load() {
    Net.async(() -> DevData.api.ads(), new Net.Cb<Ads>() {
      public void ok(Ads x) { ads = x; err = false; if (chosen <= 0 && !x.amounts.isEmpty()) chosen = x.amounts.get(0).amount; render(); }
      public void fail(String e) { err = true; errMsg = e; render(); }
    });
  }

  void render() {
    if (body == null) return; body.removeAllViews();
    if (ads == null) {
      body.addView(err ? U.state(a, R.drawable.ic_wifi_off, true, "تعذّر تحميل الرصيد", errMsg, "إعادة المحاولة", () -> { err = false; render(); load(); }, null, null)
                       : V.tv(a, "جارٍ التحميل", 14, DT.muted, 400), lpm(32));
      if (hint != null) hint.setText("");
      ctaButton(false);
      return;
    }
    FrameLayout hero = V.hero(a); LinearLayout hc = U.col(a); hero.addView(hc);
    hc.addView(V.tv(a, "الرصيد الحالي", 13, DT.muted, 500));
    hc.addView(V.tv(a, V.money(ads.balance, ads.currency), 40, DT.ink, 700, 44), U.lpm(-2, -2, 2));
    if (ads.spent > 0 || ads.topupTotal > 0) {
      LinearLayout kv = U.row(a);
      kv.addView(V.kv(a, "اتشحن", V.money(ads.topupTotal, ads.currency)), new LinearLayout.LayoutParams(0, -2, 1));
      kv.addView(V.kv(a, "اتصرف", V.money(ads.spent, ads.currency)), new LinearLayout.LayoutParams(0, -2, 1));
      hc.addView(kv, U.lpm(-1, -2, 10));
    }
    body.addView(hero, lpm(10));

    body.addView(V.sectionHead(a, "اشحن الرصيد", null, null), lpm(14));
    if (ads.amounts.isEmpty()) {
      body.addView(V.note(a, "الشحن مش متاح دلوقتي. جرّب تاني بعد شوية.", false), lpm(8));
    } else {
      amountsRow = U.row(a);
      for (final Amount m : ads.amounts) {
        boolean on = Math.abs(m.amount - chosen) < 0.001;
        TextView chip = V.tv(a, V.money(m.amount, m.currency), 15, on ? DT.onGold : DT.text, 700);
        chip.setGravity(Gravity.CENTER); chip.setPadding(T.dp(a, 10), T.dp(a, 10), T.dp(a, 10), T.dp(a, 10));
        chip.setBackground(V.bgd(a, on ? DT.gold : DT.elev, 14, on ? 0 : DT.line));
        chip.setOnClickListener(v -> { chosen = m.amount; msg = ""; render(); }); U.press(chip);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, -2, 1); cp.setMarginEnd(T.dp(a, 8)); amountsRow.addView(chip, cp);
      }
      body.addView(amountsRow, lpm(8));
      if (ads.minTopup > 0) body.addView(V.tv(a, "أقل مبلغ للشحن " + V.money(ads.minTopup, ads.currency), 12.5f, DT.muted, 500, 18), lpm(4));
    }

    if (ads.history != null && !ads.history.isEmpty()) {
      body.addView(V.sectionHead(a, "آخر الحركات", null, null), lpm(14));
      for (AdsTx t : ads.history) body.addView(txRow(t));
    }

    ctaButton(!busy && chosen > 0 && !ads.amounts.isEmpty());
    if (hint != null) { hint.setText(msg); hint.setTextColor(msg.startsWith("تم") ? DT.ok : DT.muted); }
  }

  /** The bottom action is rebuilt on every render, so it never keeps a stale disabled listener. */
  void ctaButton(boolean can) {
    if (bar == null) return;
    if (cta != null && cta.getParent() == bar) bar.removeView(cta);
    String label = can ? "اشحن " + V.money(chosen, ads.currency) : (busy ? "بنجهّز الدفع…" : "الشحن مش متاح دلوقتي");
    cta = V.goldBtn(a, label, v -> buy());
    if (!can) V.disabled(cta, a);
    bar.addView(cta, U.lp(-1, T.dp(a, 52)));
  }

  View txRow(AdsTx t) {
    LinearLayout r = U.row(a); r.setMinimumHeight(T.dp(a, 52)); r.setPadding(T.dp(a, 16), T.dp(a, 8), T.dp(a, 16), T.dp(a, 8));
    LinearLayout m = U.col(a);
    m.addView(V.tv(a, "topup".equals(t.kind) ? "شحن رصيد" : "استهلاك إعلانات", 15, DT.text, 600, 20));
    m.addView(V.tv(a, t.note == null || t.note.isEmpty() ? t.createdAt : t.createdAt + " · " + t.note, 12.5f, DT.muted, 500, 18));
    r.addView(m, new LinearLayout.LayoutParams(0, -2, 1));
    r.addView(V.tv(a, ("topup".equals(t.kind) ? "+" : "−") + V.money(t.amount, ads.currency), 15, "topup".equals(t.kind) ? DT.ok : DT.text, 700));
    return r;
  }

  /** One tap: the store's payment page in the browser, then we keep asking until the balance moves. */
  void buy() {
    if (busy || ads == null || chosen <= 0) return;
    busy = true; msg = ""; render();
    final double before = ads.balance, amount = chosen;
    Net.async(() -> DevData.api.adsTopup(amount), new Net.Cb<PayLink>() {
      public void ok(PayLink p) {
        try {
          Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(p.url));
          i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
          a.startActivity(i);
        } catch (Exception e) { busy = false; msg = "مفيش متصفح على الجهاز"; render(); return; }
        msg = "كمّل الدفع في المتصفح، والرصيد هيتضاف هنا لوحده";
        render();
        poll(before + amount, 60);
      }
      public void fail(String e) { busy = false; msg = "الشحن مش متاح دلوقتي"; render(); }
    });
  }

  void poll(final double target, final int left) {
    if (left <= 0) { busy = false; msg = "لسه الدفع ما اتأكدش. لو اتدفع، افتح الشاشة تاني بعد شوية"; render(); return; }
    Net.async(() -> DevData.api.ads(), new Net.Cb<Ads>() {
      public void ok(Ads x) {
        ads = x;
        if (x.balance >= target - 0.001) { busy = false; msg = "تم شحن الرصيد"; render(); return; }
        Net.main.postDelayed(() -> poll(target, left - 1), 3000);
      }
      public void fail(String e) { Net.main.postDelayed(() -> poll(target, left - 1), 4000); }
    });
  }
}
