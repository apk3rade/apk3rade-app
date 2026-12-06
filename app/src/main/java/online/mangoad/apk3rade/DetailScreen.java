package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

final class DetailScreen extends Screen {
  String slug; AppItem item; FrameLayout root; ProgBtn btn; Acct.Purchase pi; boolean pAsked;
  TextView why; // one short line under the button when the full size is shown instead of a patch
  boolean primed; // the installed APK has been through one hashing attempt
  boolean paying; // the payment page is open and we are waiting for the store to confirm
  final Runnable lis = () -> { if (btn != null && item != null) updateButton(); };
  DetailScreen(String slug, AppItem preload) { this.slug = slug; this.item = preload; }
  @Override View create() {
    root = new FrameLayout(a); title = item != null ? item.name : "";
    if (item != null) render(); else loading();
    fetch(); return root;
  }
  void loading() { root.removeAllViews(); LinearLayout l = U.col(a); l.addView(U.appBar(a, "", () -> a.pop(), 0, null)); ProgressBar pb = new ProgressBar(a); pb.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(T.primary)); FrameLayout f = new FrameLayout(a); f.addView(pb, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER)); l.addView(f, new LinearLayout.LayoutParams(-1, 0, 1)); root.addView(l); }
  boolean askedInstalled; // the last request carried this phone's installed version
  void fetch() {
    String pkg = item == null ? "" : item.pkg;
    int vc = Delta.installedVc(a, pkg);
    String sha = Delta.installedShaCached(a, pkg);
    if (vc > 0) askedInstalled = true;
    Net.swr(Api.uApp(slug, vc, sha == null ? "" : sha), new Net.Swr() {
      public void data(String j, boolean cached) {
        try {
          item = Api.app(j); title = item.name; render();
          // a deep link does not know the package before the first answer: ask once more now that it does
          if (!askedInstalled && !item.pkg.isEmpty() && Delta.installedVc(a, item.pkg) > 0) { askedInstalled = true; Delta.prime(a, item.pkg, () -> { primed = true; fetch(); }); }
        } catch (Exception e) { if (item == null) showErr(); }
      }
      public void fail(String e, boolean had) { if (item == null) showErr(); }
    });
  }
  void showErr() { root.removeAllViews(); LinearLayout l = U.col(a); l.addView(U.appBar(a, "", () -> a.pop(), 0, null)); l.addView(U.errorView(a, "لا يوجد اتصال بالإنترنت", () -> { loading(); fetch(); }), new LinearLayout.LayoutParams(-1, 0, 1)); root.addView(l); }
  @Override void onShow() { Dl.listeners.add(lis); if (item != null && btn != null) updateButton(); if (pAsked) loadPurchase(); if (paying) Act.waitForOwned(a, slug, 60, () -> { paying = false; loadPurchase(); }); }
  @Override void onHide() { Dl.listeners.remove(lis); }
  LinearLayout.LayoutParams side(int top) { LinearLayout.LayoutParams p = U.lp(-1, -2); p.setMargins(T.dp(a, 16), T.dp(a, top), T.dp(a, 16), 0); return p; }
  void render() {
    Context c = a; AppItem it = item; root.removeAllViews();
    LinearLayout page = U.col(c);
    page.addView(U.appBar(c, "", () -> a.pop(), R.drawable.ic_share, v -> share()));
    ScrollView sv = new ScrollView(c); sv.setClipToPadding(false);
    LinearLayout col = U.col(c); col.setPadding(0, T.dp(c, 4), 0, T.dp(c, 24));
    // header
    LinearLayout head = U.row(c); head.setPadding(T.dp(c, 16), 0, T.dp(c, 16), 0); head.setGravity(Gravity.TOP);
    ImageView ic = Cards.iconView(c, 96); Net.image(ic, it.icon, 300); head.addView(ic, new LinearLayout.LayoutParams(T.dp(c, 96), T.dp(c, 96)));
    LinearLayout m = U.col(c); m.setPadding(T.dp(c, 16), T.dp(c, 4), 0, 0);
    m.addView(U.tv(c, it.name, 22, T.text, 700, 29));
    if (!it.dev.isEmpty()) m.addView(U.tv(c, it.dev, 15, T.link, 600, 22), U.lpm(-2, -2, 2));
    LinearLayout bd = U.row(c);
    boolean mem = isMem();
    if (!it.cat.isEmpty()) bd.addView(U.badge(c, it.cat, 0));
    LinearLayout.LayoutParams gp = U.lp(-2, -2); gp.setMarginStart(T.dp(c, 8)); bd.addView(U.badge(c, pi != null && pi.amount > 0 ? "مدفوع" : mem ? "أعضاء" : "مجاني", 1), gp);
    m.addView(bd, U.lpm(-2, -2, 8));
    String dlc = Fmt.downloads(it.downloads);
    if (!dlc.isEmpty()) m.addView(U.caption(c, dlc), U.lpm(-2, -2, 4));
    head.addView(m, new LinearLayout.LayoutParams(0, -2, 1)); col.addView(head);
    // facts strip
    boolean bigF = c.getResources().getConfiguration().fontScale > 1.3f;
    LinearLayout facts = bigF ? U.col(c) : U.row(c);
    fact(facts, "الحجم", Fmt.size(it)); fact(facts, "الإصدار", it.version); fact(facts, "يعمل على", Fmt.minAndroid(it.minAndroid)); fact(facts, "آخر تحديث", Fmt.date(it.updated));
    LinearLayout fw = U.col(c); View t1 = new View(c); t1.setBackgroundColor(T.line); fw.addView(t1, U.lp(-1, 1)); facts.setPadding(0, T.dp(c, 12), 0, T.dp(c, 12)); fw.addView(facts); View b1 = new View(c); b1.setBackgroundColor(T.line); fw.addView(b1, U.lp(-1, 1));
    LinearLayout.LayoutParams fp = side(20); col.addView(fw, fp);
    if (Act.installed(a, it.pkg) != null) col.addView(autoCard(c), side(12));
    if (item.premium || Store.premiumOnly(item.slug)) { if (!pAsked) { pAsked = true; loadPurchase(); } }
    if (pi != null && pi.owned) col.addView(ownedCard(c), side(16));
    else if (mem && (pi == null || pi.amount <= 0)) col.addView(premiumCard(c), side(16)); // a priced app shows the price card only
    if (pi != null && !pi.owned) { View pc = purchaseCard(c); if (pc != null) col.addView(pc, side(12)); }
    // screenshots
    if (!it.shots.isEmpty()) {
      col.addView(U.section(c, "لقطات الشاشة", null, 0, null), side(16));
      HorizontalScrollView hs = new HorizontalScrollView(c); hs.setHorizontalScrollBarEnabled(false); LinearLayout r = U.row(c); r.setPadding(T.dp(c, 16), T.dp(c, 4), T.dp(c, 16), 0);
      for (int si = 0; si < it.shots.size(); si++) {
        final int idx = si; ImageView iv = new ImageView(c); iv.setScaleType(ImageView.ScaleType.CENTER_CROP); iv.setBackground(U.bg(c, T.elevated, 14, T.line)); Cards.round(iv, 14);
        Net.image(iv, it.shots.get(si), 600); iv.setOnClickListener(v -> a.push(new ViewerScreen(it.shots, idx))); U.press(iv);
        LinearLayout.LayoutParams p = U.lp(T.dp(c, 150), T.dp(c, 266)); p.setMarginEnd(T.dp(c, 12)); r.addView(iv, p);
      }
      hs.addView(r); col.addView(hs, U.lp(-1, -2));
    }
    // about
    if (!it.desc.isEmpty()) {
      col.addView(U.section(c, "عن التطبيق", null, 0, null), side(20));
      TextView d = U.tv(c, it.desc.replace("\r", "").trim(), 15, T.muted, 400, 24); d.setMaxLines(3); d.setEllipsize(TextUtils.TruncateAt.END);
      col.addView(d, side(4));
      TextView more = U.tv(c, "المزيد", 14, T.link, 600, 20); more.setPadding(0, T.dp(c, 14), T.dp(c, 16), T.dp(c, 14));
      more.setOnClickListener(v -> { boolean x = d.getMaxLines() == 3; d.setMaxLines(x ? 10000 : 3); more.setText(x ? "أقل" : "المزيد"); });
      col.addView(more, side(0));
    }
    // what's new
    if (!it.changelog.isEmpty() || !it.versions.isEmpty()) {
      LinearLayout wn = U.row(c); wn.addView(U.headline(c, "ما الجديد"), new LinearLayout.LayoutParams(0, -2, 1)); wn.addView(U.caption(c, "الإصدار " + it.version));
      wn.setMinimumHeight(T.dp(c, 40)); col.addView(wn, side(8));
      if (!it.changelog.isEmpty()) col.addView(U.body(c, it.changelog.replace("\r", "").trim()), side(4));
      for (String[] v : it.versions) {
        LinearLayout b = U.col(c); b.setPadding(T.dp(c, 14), T.dp(c, 12), T.dp(c, 14), T.dp(c, 12)); b.setBackground(U.bg(c, T.surface, 16, T.line));
        String dt = Fmt.dateFull(v[1]); b.addView(U.tv(c, "الإصدار " + v[0] + (dt.isEmpty() ? "" : " · " + dt), 15, T.text, 600, 22));
        if (!v[2].isEmpty()) b.addView(U.caption(c, v[2]), U.lpm(-1, -2, 4));
        col.addView(b, side(12));
      }
    }
    sv.addView(col); page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    // sticky action bar
    LinearLayout bar = U.col(c); bar.setBackgroundColor(T.surface); View ln = new View(c); ln.setBackgroundColor(T.line); bar.addView(ln, U.lp(-1, 1));
    btn = new ProgBtn(c); btn.setOnClickListener(v -> onAction());
    LinearLayout.LayoutParams bp = U.lp(-1, T.dp(c, 52)); bp.setMargins(T.dp(c, 16), T.dp(c, 12), T.dp(c, 16), T.dp(c, 12)); bar.addView(btn, bp);
    why = U.tv(c, "", 12.5f, T.muted, 400, 18); why.setGravity(Gravity.CENTER); why.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
    why.setVisibility(View.GONE);
    LinearLayout.LayoutParams wp = U.lp(-1, -2); wp.setMargins(T.dp(c, 16), 0, T.dp(c, 16), T.dp(c, 10)); bar.addView(why, wp);
    page.addView(bar, U.lp(-1, -2));
    root.addView(page); updateButton();
    // the patch base is the APK the system has installed; hash it once off the main thread, then re-check the button
    Delta.prime(a, it.pkg, () -> { primed = true; if (btn != null && item != null) updateButton(); });
  }
  /** The bottom button: buy while the account does not own a paid app, download or install once it does. */
  void onAction() {
    if (item == null || paying) return;
    if (item.premium && !(pi != null && pi.owned)) {
      if (pi == null) { loadPurchase(); return; }
      if (pi.amount > 0) { buyNow(); return; }
    }
    Act.click(a, item, () -> updateButton(), this);
  }

  /** Pay at the store's gateway, then keep asking until the account owns the app. The manual transfer screen stays as the fallback. */
  void buyNow() {
    if (paying) return;
    paying = true; updateButton();
    Act.pay(a, item,
        () -> Act.waitForOwned(a, slug, 60, () -> { paying = false; loadPurchase(); }),
        () -> { paying = false; updateButton(); openPurchase(); });
  }

  /** The store's own wait, shown where the button is: a big countdown, then the download starts by itself. */
  void countdown(final int secs, final Runnable done) {
    final Context c = a;
    final FrameLayout ov = new FrameLayout(c);
    ov.setBackgroundColor(0xB3000000);
    ov.setOnClickListener(v -> { }); // swallow taps while waiting
    LinearLayout card = U.col(c); card.setGravity(Gravity.CENTER_HORIZONTAL);
    card.setPadding(T.dp(c, 24), T.dp(c, 24), T.dp(c, 24), T.dp(c, 22));
    card.setBackground(U.bg(c, T.surface, 20, T.line));
    final TextView num = U.tv(c, String.valueOf(secs), 44, T.primary, 700, 52); num.setGravity(Gravity.CENTER); num.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
    card.addView(num);
    TextView lbl = U.tv(c, "بنجهّز رابط التنزيل…", 15, T.text, 600, 22); lbl.setGravity(Gravity.CENTER); lbl.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
    card.addView(lbl, U.lpm(-1, -2, 2));
    TextView sub = U.tv(c, "سيبدأ التنزيل تلقائياً بعد انتهاء العداد", 12.5f, T.muted, 400, 20); sub.setGravity(Gravity.CENTER); sub.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
    card.addView(sub, U.lpm(-1, -2, 6));
    final ProgressBar pb = new ProgressBar(c, null, android.R.attr.progressBarStyleHorizontal);
    pb.setMax(secs); pb.setProgress(0); pb.setProgressTintList(android.content.res.ColorStateList.valueOf(T.primary));
    card.addView(pb, U.lpm(-1, T.dp(c, 4), 16));
    FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER); cp.setMargins(T.dp(c, 32), 0, T.dp(c, 32), 0);
    ov.addView(card, cp);
    root.addView(ov, new FrameLayout.LayoutParams(-1, -1));
    final android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());
    final int[] left = {secs};
    h.postDelayed(new Runnable() {
      public void run() {
        left[0]--;
        if (left[0] > 0) {
          num.setText(String.valueOf(left[0])); pb.setProgress(secs - left[0]); h.postDelayed(this, 1000);
        } else {
          root.removeView(ov);
          if (done != null) done.run();
        }
      }
    }, 1000);
  }

  void updateButton() {
    if (item == null || btn == null) return;
    if (Act.preparing.contains(item.slug)) { btn.set("بنجهّز رابط التحميل…", 0, true, 0.35f); return; }
    if (paying) { btn.set("بانتظار تأكيد الدفع…", 0, true, 0.5f); if (why != null) why.setVisibility(View.GONE); return; }
    // a paid app the account does not own: the price and the buy action are the only action on this page
    if (item.premium && !(pi != null && pi.owned)) {
      if (pi == null) { btn.set("بنتأكد من حسابك…", 0, true, 0.5f); if (why != null) why.setVisibility(View.GONE); return; }
      if (pi.amount > 0) {
        btn.set(Acct.price(pi.amount, pi.currency), 0, false, 1); // the price sits where تثبيت sits, like the Play store
        if (why != null) { why.setText("التطبيق ده بيتحمّل بعد الشراء بس"); why.setVisibility(View.VISIBLE); }
        return;
      }
    }
    int s = Act.state(a, item); String sz = Fmt.size(item);
    boolean mem = isMem();
    switch (s) {
      case Act.RUNNING: { Dl.Rec r = Dl.byApp(item.slug, item.version); int p = Act.pct(a, item); btn.set(Act.label(s, p), 0, true, p / 100f); break; }
      case Act.INSTALL: btn.set("تثبيت", 0, false, 1); break;
      case Act.OPEN: btn.set("فتح", 0, false, 1); break;
      case Act.RESUME: btn.set("استئناف التنزيل", R.drawable.ic_download, false, 1); break;
      case Act.UPDATE: btn.set(Act.updateLabel(a, item), R.drawable.ic_download, false, 1); break;
      default: btn.set(mem ? "تحميل للأعضاء" : "تحميل" + (sz.isEmpty() ? "" : " · " + sz), R.drawable.ic_download, false, 1);
    }
    if (why != null) {
      String w = s == Act.UPDATE ? Delta.why(a, item, primed) : "";
      if (w.isEmpty()) why.setVisibility(View.GONE); else { why.setText(w); why.setVisibility(View.VISIBLE); }
    }
  }
  /** Member-only edition that this account has not bought: the button says so. An owned edition downloads like any app. */
  boolean isMem() { return item != null && (item.premium || Store.premiumOnly(item.slug)) && !(pi != null && pi.owned); }
  void loadPurchase() {
    Net.async(() -> { try { return Acct.purchaseInfo(slug); } catch (Acct.Err e) { throw new RuntimeException(e.code); } }, new Net.Cb<Acct.Purchase>() {
      public void ok(Acct.Purchase p) { pi = p; if (item != null) { render(); } }
      public void fail(String e) { }
    });
  }
  /** One switch per app: download its updates in the background, then the system asks once to install. */
  View autoCard(Context c) {
    LinearLayout row = U.row(c); row.setPadding(T.dp(c, 14), T.dp(c, 12), T.dp(c, 14), T.dp(c, 12));
    row.setBackground(U.bg(c, T.surface, 14, T.line)); Cards.round(row, 14);
    LinearLayout m = U.col(c);
    m.addView(U.tv(c, "تحديث تلقائي", 15.5f, T.text, 600, 22));
    m.addView(U.tv(c, "ينزل التحديث في الخلفية على الواي فاي، وأنت توافق على التثبيت", 12.5f, T.muted, 400, 18));
    row.addView(m, new LinearLayout.LayoutParams(0, -2, 1));
    MoreScreen.Sw sw = new MoreScreen.Sw(c, AutoUpdate.on(c, item.pkg));
    row.setOnClickListener(v -> { sw.on = !sw.on; sw.invalidate(); AutoUpdate.setApp(c, item.pkg, sw.on); });
    row.addView(sw);
    return row;
  }
  View ownedCard(Context c) {
    LinearLayout b = U.row(c); b.setGravity(Gravity.CENTER_VERTICAL);
    b.setPadding(T.dp(c, 16), T.dp(c, 14), T.dp(c, 16), T.dp(c, 14));
    b.setBackground(U.bg(c, T.surface, 16, T.success));
    FrameLayout d = new FrameLayout(c); d.setBackground(U.bg(c, T.success, 999, 0));
    d.addView(U.icon(c, R.drawable.ic_check, 0xFFFFFFFF, 16), new FrameLayout.LayoutParams(T.dp(c, 16), T.dp(c, 16), Gravity.CENTER));
    b.addView(d, new LinearLayout.LayoutParams(T.dp(c, 32), T.dp(c, 32)));
    LinearLayout m = U.col(c); m.setPadding(T.dp(c, 12), 0, 0, 0);
    m.addView(U.tv(c, "النسخة دي بتاعتك", 15.5f, T.text, 700, 22));
    m.addView(U.caption(c, "مفعّلة على حسابك، والتحميل مفتوح."), U.lpm(-1, -2, 2));
    b.addView(m, new LinearLayout.LayoutParams(0, -2, 1));
    b.setContentDescription("النسخة دي بتاعتك. مفعّلة على حسابك والتحميل مفتوح.");
    return b;
  }
  /** Buy only when the store says it is open for this app and the account does not own it. */
  View purchaseCard(Context c) {
    if (pi == null) return null;
    boolean pend = pi.pending();
    if (!pend && !pi.canBuy()) return null;
    LinearLayout b = U.col(c);
    b.setPadding(T.dp(c, 16), T.dp(c, 16), T.dp(c, 16), T.dp(c, 16));
    b.setBackground(U.bg(c, T.surface, 16, pend ? T.warning : T.primary));
    if (pend) {
      LinearLayout t = U.row(c); t.setGravity(Gravity.CENTER_VERTICAL);
      t.addView(U.icon(c, R.drawable.ic_clock, T.warning, 20), new LinearLayout.LayoutParams(T.dp(c, 20), T.dp(c, 20)));
      LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, -2, 1); tp.setMarginStart(T.dp(c, 10));
      t.addView(U.tv(c, "طلب شرائك بيتراجع", 15.5f, T.text, 700, 22), tp);
      b.addView(t);
      b.addView(U.caption(c, "أول ما نراجع التحويل هنفعّل النسخة على حسابك."), U.lpm(-1, -2, 4));
      b.addView(U.button(c, "شوف حالة الطلب", 1, false, v -> a.push(new PurchaseScreen(slug, item.name, pi, () -> loadPurchase()))), U.lpm(-1, T.dp(c, 48), 12));
      return b;
    }
    boolean rej = pi.request != null && "rejected".equals(pi.request.status);
    if (rej) {
      b.addView(U.tv(c, "طلبك اللي فات اترفض", 14, T.danger, 700, 20));
      if (!pi.request.note.isEmpty()) b.addView(U.caption(c, pi.request.note), U.lpm(-1, -2, 2));
    }
    LinearLayout top = U.row(c); top.setGravity(Gravity.CENTER_VERTICAL);
    top.addView(U.tv(c, "اشتري النسخة الكاملة", 16, T.text, 700, 23), new LinearLayout.LayoutParams(0, -2, 1));
    top.addView(U.tv(c, Acct.price(pi.amount, pi.currency), 20, T.primary, 700, 28));
    b.addView(top, rej ? U.lpm(-1, -2, 10) : U.lp(-1, -2));
    b.addView(U.caption(c, "الدفع بيتم على صفحة المتجر، والنسخة بتتفعّل على حسابك أول ما الدفع يتأكد. طرق الدفع التانية فيها التحويل اليدوي."), U.lpm(-1, -2, 4));
    TextView buy = U.button(c, "طرق الدفع التانية", 1, false, v -> openPurchase());
    buy.setContentDescription("شراء النسخة بسعر " + Acct.price(pi.amount, pi.currency));
    b.addView(buy, U.lpm(-1, T.dp(c, 50), 14));
    return b;
  }
  void buy() {
    if (Acct.user == null) {
      a.push(new AuthScreen(false, () -> new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> openPurchase())));
      return;
    }
    openPurchase();
  }
  void openPurchase() {
    Net.async(() -> { try { return Acct.purchaseInfo(slug); } catch (Acct.Err e) { throw new RuntimeException(e.code); } }, new Net.Cb<Acct.Purchase>() {
      public void ok(Acct.Purchase p) {
        pi = p; render();
        if (p.owned) { Toast.makeText(a, "النسخة دي مفعّلة على حسابك", Toast.LENGTH_SHORT).show(); return; }
        if (p.canBuy() || p.pending()) a.push(new PurchaseScreen(slug, item == null ? p.name : item.name, p, () -> loadPurchase()));
        else Toast.makeText(a, Acct.ar("not_available"), Toast.LENGTH_SHORT).show();
      }
      public void fail(String e) { Toast.makeText(a, Acct.ar(e), Toast.LENGTH_SHORT).show(); }
    });
  }
  /** Member-only edition: say so, and give the two ways in (log in, or subscribe). */
  View premiumCard(Context c) {
    LinearLayout b = U.col(c);
    b.setPadding(T.dp(c, 16), T.dp(c, 14), T.dp(c, 16), T.dp(c, 14));
    b.setBackground(U.bg(c, T.tint, 16, T.line));
    b.addView(U.tv(c, "نسخة مدفوعة لأعضاء العضوية", 15, T.text, 700, 22));
    String sub = item != null && !item.tierNote.isEmpty() ? item.tierNote : "النسخة الكاملة متاحة لأعضاء العضوية الذهبية أو أعلى. سجّل الدخول بحسابك، أو اشترك الأول.";
    b.addView(U.caption(c, sub), U.lpm(-1, -2, 4));
    LinearLayout r = U.row(c); r.setPadding(0, T.dp(c, 12), 0, 0);
    TextView login = U.button(c, "تسجيل الدخول", 1, true, v -> openStore("تسجيل الدخول", "auth.php"));
    TextView sub2 = U.button(c, "اشترك في العضوية", 0, true, v -> openStore("العضويات", "ads.php"));
    boolean in = Acct.user != null;
    if (!in) r.addView(login, new LinearLayout.LayoutParams(0, -2, 1));
    LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, -2, 1); if (!in) sp.setMarginStart(T.dp(c, 8)); r.addView(sub2, sp);
    b.addView(r);
    return b;
  }
  void openStore(String title, String path) { try { a.push(new WebScreen(title, Net.HOME + path)); } catch (Throwable t) { } }
  void share() {
    try {
      Intent i = new Intent(Intent.ACTION_SEND).setType("text/plain");
      i.putExtra(Intent.EXTRA_TEXT, item.name + " على إيبك عربي\n" + (item.pageUrl.isEmpty() ? Net.HOME + "app/" + item.slug : item.pageUrl));
      a.startActivity(Intent.createChooser(i, "مشاركة التطبيق"));
    } catch (Throwable t) { }
  }
  void fact(LinearLayout r, String k, String v) {
    if (v == null || v.isEmpty()) return;
    if (r.getOrientation() == LinearLayout.VERTICAL) { // large text: one label/value line per fact, nothing truncated
      LinearLayout kv = U.row(a); kv.setMinimumHeight(T.dp(a, 36)); kv.addView(U.tv(a, k, 14, T.muted, 400, 20), new LinearLayout.LayoutParams(0, -2, 1)); kv.addView(U.tv(a, v, 16, T.text, 700, 22));
      if (r.getChildCount() > 0) r.addView(U.divider(a, 0)); r.addView(kv); return;
    }
    if (r.getChildCount() > 0) { View d = new View(a); d.setBackgroundColor(T.line); r.addView(d, U.lp(1, T.dp(a, 40))); }
    LinearLayout b = U.col(a); b.setGravity(Gravity.CENTER_HORIZONTAL);
    TextView tv = U.tv(a, v, 16, T.text, 700, 22); tv.setSingleLine(true); tv.setEllipsize(TextUtils.TruncateAt.END); tv.setGravity(Gravity.CENTER); tv.setTextAlignment(View.TEXT_ALIGNMENT_CENTER); b.addView(tv, new LinearLayout.LayoutParams(-1, -2));
    TextView lb = U.tv(a, k, 12.5f, T.muted, 400, 18); lb.setTextAlignment(View.TEXT_ALIGNMENT_CENTER); lb.setGravity(Gravity.CENTER); b.addView(lb, new LinearLayout.LayoutParams(-1, -2));
    r.addView(b, new LinearLayout.LayoutParams(0, -2, 1));
  }
}
