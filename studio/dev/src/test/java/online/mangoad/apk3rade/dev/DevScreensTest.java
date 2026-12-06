package online.mangoad.apk3rade.dev;

import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;
import android.content.Context;
import android.graphics.*;
import android.net.Uri;
import android.view.View;
import java.io.*;
import java.util.*;
import online.mangoad.core.*;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.*;
import org.robolectric.shadows.ShadowLooper;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w390dp-h844dp-xhdpi")
public class DevScreensTest {

  /** Test-only fake of the developer API: sample apps, a short stats series starting 2026-12-03, reviews. No network. */
  static final class FakeApi implements DevData.Api {
    boolean signed, verified, expired;
    final List<DevData.App> apps = new ArrayList<>();
    FakeApi() {
      DevData.App a = new DevData.App();
      a.id = "1"; a.pkg = "online.mangoad.quran"; a.name = "اقرأ واستمع القرآن"; a.rawStatus = "published"; a.status = "منشور";
      a.version = "2.4"; a.sizeMb = 18.4; a.downloads = 412; a.rating = 4.7; a.ratingCount = 38; a.reviewCount = 3;
      a.category = "إسلاميات"; a.icon = "https://apk3rade.mangoad.online/icons/quran.png"; a.updatedAt = "2026-11-12 09:00:00";
      apps.add(a);
      DevData.App b = new DevData.App();
      b.id = "2"; b.pkg = "online.mangoad.game"; b.name = "شيش بيش أونلاين"; b.rawStatus = "published"; b.status = "منشور";
      b.version = "3.1"; b.sizeMb = 96.0; b.downloads = 96; b.rating = 4.2; b.ratingCount = 9; b.reviewCount = 1; b.category = "ألعاب"; b.updatedAt = "2026-10-30 18:30:00";
      apps.add(b);
      DevData.App c = new DevData.App();
      c.id = "3"; c.pkg = "online.mangoad.awael"; c.name = "صانع الأوائل"; c.rawStatus = "pending"; c.status = "قيد المراجعة";
      c.version = "1.0"; c.downloads = 0; c.category = "تعليم"; c.updatedAt = "2026-12-01 12:00:00";
      apps.add(c);
    }
    public DevData.Session signIn(String email, String password) {
      DevData.Session s = new DevData.Session(); s.email = email; s.name = "مانجو للتطبيقات"; s.token = "fake"; signed = true; return s;
    }
    public void signOut() { signed = false; }
    public boolean hasSession() { return signed; }
    public List<DevData.App> apps() { return apps; }
    public DevData.App app(String pkg) {
      for (DevData.App a : apps) if (a.pkg.equals(pkg)) {
        a.detailed = true; a.description = "المصحف الكامل مع التلاوات ووضع القراءة الليلي.";
        a.shots = new ArrayList<>(Arrays.asList("https://apk3rade.mangoad.online/shots/q1.png", "https://apk3rade.mangoad.online/shots/q2.png", "https://apk3rade.mangoad.online/shots/q3.png", "https://apk3rade.mangoad.online/shots/q4.png"));
        DevData.Ver v1 = new DevData.Ver(); v1.version = a.version; v1.code = 24; v1.sizeMb = a.sizeMb; v1.date = "12 نوفمبر 2026"; v1.current = true;
        DevData.Ver v0 = new DevData.Ver(); v0.version = "2.3"; v0.code = 23; v0.sizeMb = 17.9; v0.date = "4 أكتوبر 2026";
        a.versions = new ArrayList<>(Arrays.asList(v1, v0)); return a;
      }
      return null;
    }
    public DevData.Stats stats(String pkg, String period) {
      DevData.Stats s = new DevData.Stats();
      s.downloads = 412; s.downloadsInPeriod = 412; s.viewsInPeriod = 1900; s.reviewsInPeriod = 2; s.rating = 4.7; s.ratingCount = 38;
      DevData.Day d2 = new DevData.Day(); d2.date = "2026-12-03"; d2.views = 390; d2.downloads = 27; d2.reviews = 1;
      s.daily = new ArrayList<>(Arrays.asList(d2)); return s;
    }
    public List<DevData.Review> reviews(String pkg) {
      List<DevData.Review> l = new ArrayList<>();
      DevData.Review r1 = new DevData.Review(); r1.id = "11"; r1.author = "أحمد محمد"; r1.stars = 5; r1.text = "تطبيق ممتاز وسهل الاستخدام، شكراً لكم."; r1.date = "قبل يومين"; r1.reply = null;
      DevData.Review r2 = new DevData.Review(); r2.id = "12"; r2.author = "سارة علي"; r2.stars = 4; r2.text = "التطبيق يتوقف أحياناً عند فتح السور الطويلة."; r2.date = "قبل 3 أيام"; r2.reply = null;
      DevData.Review r3 = new DevData.Review(); r3.id = "13"; r3.author = "سامي حسن"; r3.stars = 5; r3.text = "أفضل تطبيق قرآن جربته."; r3.date = "قبل أسبوع"; r3.reply = "شكراً لك!";
      l.add(r1); l.add(r2); l.add(r3); return l;
    }
    public void reply(String pkg, String reviewId, String text) { }
    public String uploadImage(String pkg, String folder, String dataUri) { return "https://apk3rade.mangoad.online/" + folder + "/test.webp"; }
    public DevData.Uploaded upload(Context c, String pkg, Uri file, long size, String version, String changelog, DevData.Progress p) { return new DevData.Uploaded(); }
    public void saveListing(String pkg, String title, String description, String category, List<String> shots, String icon) { }
    boolean verifiedAccount, pendingRequest, notEligible; String lastIcon;
    public DevData.Verification verification() {
      DevData.Verification v = new DevData.Verification();
      v.verified = verifiedAccount; v.source = verifiedAccount ? "downloads" : "";
      v.requestStatus = pendingRequest ? "pending" : "none";
      v.requestedAt = pendingRequest ? "2026-12-03 21:10:00" : "";
      v.downloadsTotal = notEligible ? 412 : 12400; v.threshold = 10000;
      v.eligible = !notEligible && !verifiedAccount && !pendingRequest;
      if (pendingRequest) { v.request.put("studio_name", "مانجو للتطبيقات"); v.request.put("website", "https://mangoad.online"); v.request.put("channel", "@mangoad"); v.request.put("notes", "أعمل على تطبيقات عربية منذ 2021."); }
      return v;
    }
    public DevData.Verification submitVerification(String studio, String website, String channel, String notes) throws Exception {
      if (verifiedAccount) throw new DevData.ApiError("already_verified", "حسابك موثّق بالفعل (عضوية فعّالة)، لا حاجة لطلب جديد.");
      DevData.Verification v = verification(); v.requestStatus = "pending"; v.requestedAt = "2026-12-03 23:40:00";
      v.request.clear(); v.request.put("studio_name", studio); v.request.put("channel", channel); if (!website.isEmpty()) v.request.put("website", website); if (!notes.isEmpty()) v.request.put("notes", notes);
      pendingRequest = true; return v;
    }
    public DevData.AppCreated createApp(String name, String pkg, String description, String category) throws Exception {
      if ("com.taken.app".equals(pkg)) throw new DevData.ApiError("package_taken", "اسم الحزمة مستخدم بالفعل، اختر حزمة أخرى.");
      DevData.AppCreated c = new DevData.AppCreated();
      DevData.App a = new DevData.App(); a.id = "40"; a.pkg = pkg; a.name = name; a.category = category; a.rawStatus = "pending"; a.status = "قيد المراجعة";
      a.url = "https://apk3rade.mangoad.online/app/" + pkg;
      c.app = a; c.next = "ارفع ملف APK عبر /dev-api.php?a=upload لتنشيط التطبيق وإرساله للمراجعة."; return c;
    }
    public List<String> categories() { return Arrays.asList("ألعاب", "أدوات", "إسلاميات", "تعليم"); }
    public DevData.Wallet wallet(int page) {
      DevData.Wallet w = new DevData.Wallet(); w.balanceUsd = 3.5; w.balanceEgp = 175; w.egpRate = 50; w.creditUsd = 0; w.withdrawableUsd = 3.5; w.creditTotal = 4.9; w.debitTotal = 1.4; w.payoutsCompleted = 1;
      DevData.Tx t1 = new DevData.Tx(); t1.id = "pr-12"; t1.type = "payout"; t1.direction = "debit"; t1.amountUsd = 1.0; t1.status = "pending"; t1.createdAt = "2 ديسمبر 2026";
      DevData.Tx t2 = new DevData.Tx(); t2.id = "pr-11"; t2.type = "promo"; t2.direction = "debit"; t2.amountUsd = 0.4; t2.status = "completed"; t2.createdAt = "1 ديسمبر 2026";
      DevData.Tx t3 = new DevData.Tx(); t3.id = "topup-9"; t3.type = "topup"; t3.direction = "credit"; t3.amountUsd = 4.9; t3.status = "completed"; t3.createdAt = "30 نوفمبر 2026";
      w.tx.add(t1); w.tx.add(t2); w.tx.add(t3); return w;
    }
    public DevData.Promo promo() {
      DevData.Promo p = new DevData.Promo(); p.wallet = wallet(1);
      int[] d = {1, 7, 14, 30}; double[] pr = {0.15, 0.4, 0.6, 1.0}; String[] lb = {"يوم واحد", "أسبوع", "أسبوعان", "شهر"};
      for (int i = 0; i < 4; i++) { DevData.Plan x = new DevData.Plan(); x.days = d[i]; x.priceUsd = pr[i]; x.label = lb[i]; p.plans.add(x); }
      DevData.PromoApp a1 = new DevData.PromoApp(); a1.appId = 18; a1.pkg = "online.mangoad.quran"; a1.name = "اقرأ واستمع القرآن"; a1.published = true; a1.active = false;
      p.apps.add(a1);
      return p;
    }
    public DevData.PromoBought promoBuy(String pkg, int days) { return new DevData.PromoBought(); }
    public DevData.Membership membership() {
      DevData.Membership m = new DevData.Membership(); m.tier = "lite"; m.label = "عضوية لايت الزرقاء"; m.active = true; m.expiresAt = "2027-01-24T00:00:00+02:00"; m.daysLeft = 52; m.wallet = wallet(1);
      String[] tiers = {"lite", "silver", "gold"}; String[] labels = {"عضوية لايت الزرقاء", "العضوية الذهبية", "العضوية الماستر"}; double[] egp = {49, 99, 199}; double[] usd = {0.98, 1.98, 3.98};
      for (int i = 0; i < 3; i++) { DevData.Tier t = new DevData.Tier(); t.tier = tiers[i]; t.label = labels[i]; t.priceEgp = egp[i]; t.priceUsd = usd[i]; t.days = 90; t.held = i == 0; t.includes.add("علامة التوثيق الزرقاء: تظهر بوضوح بجانب اسمك في المتجر والشات وصفحتك الشخصية."); t.includes.add("إطار أزرق مميز ومريح للعين حول بطاقة ملفك الشخصي وصورتك."); t.includes.add("إزالة الإعلانات من المتجر: تصفح وتحميل من المتجر بالكامل بدون أي إعلانات."); if (i == 2) t.ribbon = "الأقوى والأشمل"; m.tiers.add(t); }
      m.stacking = "شراء نفس العضوية يضيف 90 يوماً، والعضوية الأعلى تبدأ من اليوم."; m.verified = verified;
      if (expired) { m.active = false; m.tier = "none"; m.label = "حساب عادي"; m.expiresAt = "2026-11-12T00:00:00+02:00"; m.daysLeft = 0; for (DevData.Tier t : m.tiers) t.held = false; }
      return m;
    }
    public DevData.MemberBought membershipBuy(String tier) { return new DevData.MemberBought(); }
    public DevData.Payouts payouts() {
      DevData.Payouts p = new DevData.Payouts(); p.wallet = wallet(1);
      DevData.Payout x = new DevData.Payout(); x.id = 3; x.amountUsd = 1.0; x.amountLocal = "50 EGP"; x.method = "فودافون كاش"; x.status = "pending"; x.last4 = "5678"; x.createdAt = "2 ديسمبر 2026"; p.list.add(x);
      return p;
    }
    public DevData.PayoutMade payoutRequest(double usd, String number) { return new DevData.PayoutMade(); }
    public DevData.Room community(long after) {
      DevData.Room r = new DevData.Room(); r.name = "مجتمع المطورين العرب"; r.maxLength = 500; r.keep = 100; r.note = "شات عام واحد يحتفظ بآخر 100 رسالة فقط؛ الأقدم يُحذف تلقائياً."; r.rules.maxLength = 500; r.rules.perMinute = 20; r.rules.minSeconds = 2; r.meId = 7; r.meName = "مانجو للتطبيقات";
      String[][] ms = {{"سامي حسن", "من جرب الإصدار الجديد؟ رفع الصور صار أسرع بكثير.", "إدارة"}, {"منى أحمد", "أي أحد عنده مشكلة مع أندرويد 6؟ وصلتني شكاوى من مستخدمين.", ""}, {"إدارة", "تذكير للزملاء: قواعد الغرفة واضحة، والأسئلة عن المراجعة في الرسائل الخاصة.", ""}, {"مانجو للتطبيقات", "وصلني ردكم، شكراً!", ""}};
      long id = 38;
      for (String[] m : ms) { DevData.CMsg x = new DevData.CMsg(); x.id = id++; x.name = m[0]; x.body = m[1]; x.badge = m[2]; x.createdAt = String.format("2026-12-03T21:%02d:00+02:00", id - 30); x.mine = "مانجو للتطبيقات".equals(m[0]); r.messages.add(x); }
      r.maxId = id; return r;
    }
    public DevData.CMsgSent communitySend(String text) { DevData.CMsgSent s = new DevData.CMsgSent(); DevData.CMsg m = new DevData.CMsg(); m.id = 99; m.body = text; m.mine = true; s.msg = m; return s; }
    public DevData.Inbox inbox() {
      DevData.Inbox b = new DevData.Inbox();
      DevData.Conv c1 = new DevData.Conv(); c1.partnerId = 2; c1.name = "فريق مراجعة إيبك"; c1.badge = "إدارة"; c1.last = "مرحباً مانجو، راجعنا الإصدار 2.5 من اقرأ واستمع القرآن."; c1.lastAt = "2026-12-03T21:41:00+02:00"; c1.unread = 1; c1.canSend = true;
      DevData.Conv c2 = new DevData.Conv(); c2.partnerId = 5; c2.name = "سامي حسن"; c2.last = "شكراً على التوضيح."; c2.lastAt = "2026-12-02T20:12:00+02:00"; c2.canSend = true;
      DevData.Conv c3 = new DevData.Conv(); c3.partnerId = 9; c3.name = "منى أحمد"; c3.last = "وصلني ردكم، شكراً!"; c3.lastAt = "2026-12-01T19:03:00+02:00"; c3.lastMine = true; c3.canSend = true;
      b.convs.add(c1); b.convs.add(c2); b.convs.add(c3); b.unreadTotal = 1; return b;
    }
    public DevData.ChatThread thread(int partnerId, String beforeId) {
      DevData.ChatThread t = new DevData.ChatThread(); t.partner.id = partnerId; t.partner.name = partnerId == 2 ? "فريق مراجعة إيبك" : "سامي حسن"; t.partner.isAdmin = partnerId == 2; t.partner.online = true; t.partner.lastSeen = "متصل الآن";
      String[][] ms = {{"مرحباً مانجو، راجعنا الإصدار 2.5 من اقرأ واستمع القرآن.", "0"}, {"شكراً لكم، هل تريدون تغيير المراجعة؟", "1"}, {"بالطبع. أولوية المراجعة تعتمد على عضويتك.", "0"}};
      long id = 91;
      for (String[] m : ms) { DevData.ChatMsg x = new DevData.ChatMsg(); x.id = id++; x.mine = "1".equals(m[1]); x.text = m[0]; x.status = "read"; x.createdAt = "2026-12-03T21:41:00+02:00"; t.messages.add(x); }
      return t;
    }
    public DevData.ChatMsg chatSend(int partnerId, String text, String replyTo) { DevData.ChatMsg m = new DevData.ChatMsg(); m.id = 99; m.mine = true; m.text = text; return m; }
    public DevData.ChatSettings settings(Boolean allow) { return new DevData.ChatSettings(); }
    public DevData.Ads ads() {
      DevData.Ads x = new DevData.Ads(); x.balance = 240; x.spent = 160; x.topupTotal = 400; x.minTopup = 50; x.currency = "EGP";
      for (double v : new double[]{50, 100, 250, 500}) { DevData.Amount m = new DevData.Amount(); m.amount = v; m.currency = "EGP"; x.amounts.add(m); }
      DevData.AdsTx a1 = new DevData.AdsTx(); a1.kind = "topup"; a1.amount = 250; a1.note = "فودافون كاش"; a1.createdAt = "2026-12-04"; x.history.add(a1);
      DevData.AdsTx a2 = new DevData.AdsTx(); a2.kind = "spend"; a2.amount = 35; a2.note = "اقرأ واستمع القرآن · 3 أيام"; a2.createdAt = "2026-12-05"; x.history.add(a2);
      return x;
    }
    public DevData.PayLink adsTopup(double amount) { DevData.PayLink p = new DevData.PayLink(); p.url = "https://apk3rade.mangoad.online/pay.php?t=demo"; p.amount = amount; return p; }
    public DevData.PriceInfo pricing(String pkg) { DevData.PriceInfo p = new DevData.PriceInfo(); p.pkg = pkg; p.paid = true; p.price = 25; return p; }
    public void setPricing(String pkg, boolean paid, double amount, String currency) { }
    public long communityDelete(long id) { return 99; }
  }


  @Test public void layoutDump() throws Exception {
    DevActivity b = open(2, true); settle(1200);
    DevData.App x = DevData.api.apps().get(0);
    HubScreen h = new HubScreen(x); b.push(h); settle(900);
    h.select(2); settle(1200);
    java.io.PrintStream out = new java.io.PrintStream(new FileOutputStream("/tmp/vis/layout.txt"), true, "UTF-8");
    View root = b.getWindow().getDecorView(); root.measure(View.MeasureSpec.makeMeasureSpec(780, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(1688, View.MeasureSpec.EXACTLY)); root.layout(0,0,780,1688);
    out.println("root " + root.getWidth() + "x" + root.getHeight() + " window=" + b.getWindow().getDecorView().getWidth());
    Object inner = h.inner[2];
    if (inner instanceof HubEdit) {
      HubEdit he = (HubEdit) inner;
      out.println("catList=" + he.catList + " cats=" + (he.cats == null ? "null" : he.cats.getChildCount()) + " sel=" + he.cat);
    }
    dump(out, root, 0);
    out.close();
  }
  static void dump(java.io.PrintStream o, View v, int d) {
    if (d > 14) return;
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < d; i++) sb.append("  ");
    String t = "";
    if (v instanceof android.widget.TextView) { t = " text=\"" + ((android.widget.TextView) v).getText() + "\""; }
    int[] loc = new int[2]; v.getLocationInWindow(loc);
    sb.append(v.getClass().getSimpleName()).append(" w=").append(v.getWidth()).append(" h=").append(v.getHeight())
      .append(" x=").append(loc[0]).append(" y=").append(loc[1]).append(" dir=").append(v.getLayoutDirection()).append(t);
    o.println(sb);
    if (v instanceof android.view.ViewGroup) { android.view.ViewGroup g = (android.view.ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) dump(o, g.getChildAt(i), d + 1); }
  }


  /** Store shots must not show five placeholder tiles: give the sample apps simple, distinct icons. */
  static void seedIcons() {
    int[] bg = {0xFF1B6B43, 0xFF2C4C8F, 0xFF7A4A12};
    int[] art = {online.mangoad.core.R.drawable.ic_play, online.mangoad.core.R.drawable.ic_cube, online.mangoad.core.R.drawable.ic_star_fill};
    for (int i = 0; i < fake.apps.size(); i++) {
      DevData.App ap = fake.apps.get(i);
      String url = "https://apk3rade.mangoad.online/icons/app" + i + ".png";
      ap.icon = url;
      Bitmap bm = Bitmap.createBitmap(240, 240, Bitmap.Config.ARGB_8888);
      Canvas c = new Canvas(bm);
      Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); p.setColor(bg[i % bg.length]);
      c.drawRoundRect(new RectF(0, 0, 240, 240), 54, 54, p);
      android.graphics.drawable.Drawable d = org.robolectric.RuntimeEnvironment.getApplication().getDrawable(art[i % art.length]);
      if (d != null) {
        d = d.mutate(); d.setTint(0xFFFFFFFF); d.setBounds(62, 62, 178, 178); d.draw(c);
      }
      Net.cache.put(url, bm);
    }
    // Screenshot strip: tile 1 is a real store URL fetched over the network at render time, so the render
    // proves the URL -> thumbnail path end to end. The other three are seeded panels, since the sample app
    // has no uploaded screenshots.
    java.util.List<String> sh = new java.util.ArrayList<>();
    sh.add("https://apk3rade.mangoad.online/icon-192.3.png");
    int[] sc = {0xFF2A4F9B, 0xFF1B6B43, 0xFF7A4A12};
    for (int i = 0; i < 3; i++) {
      String u = "https://apk3rade.mangoad.online/screenshots/mock" + i + ".webp";
      Bitmap sb = Bitmap.createBitmap(540, 960, Bitmap.Config.ARGB_8888);
      Canvas scv = new Canvas(sb); Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG);
      sp.setColor(0xFF101412); scv.drawRect(0, 0, 540, 960, sp);
      sp.setColor(sc[i]); scv.drawRoundRect(new RectF(40, 80, 500, 320), 28, 28, sp);
      sp.setColor(0xFF1C221F); scv.drawRoundRect(new RectF(40, 360, 500, 560), 28, 28, sp);
      scv.drawRoundRect(new RectF(40, 600, 330, 760), 28, 28, sp);
      Net.cache.put(u, sb); sh.add(u);
    }
    seededShots = sh;
  }

  static FakeApi fake; static java.util.List<String> seededShots;
  @Before public void setUp() { fake = new FakeApi(); DevData.api = fake; }

  static void settle(int ms) throws Exception { for (int i = 0; i < ms / 100; i++) { ShadowLooper.idleMainLooper(); Thread.sleep(100); } ShadowLooper.idleMainLooper(); }
  static void shot(DevActivity a, String name) throws Exception {
    settle(700); View d = a.getWindow().getDecorView();
    int w = d.getWidth() > 0 ? d.getWidth() : 780, h = d.getHeight() > 0 ? d.getHeight() : 1688;
    d.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)); d.layout(0, 0, w, h);
    Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); d.draw(new Canvas(b));
    File o = new File("/tmp/vis/v2-" + name + ".png"); o.getParentFile().mkdirs(); try (FileOutputStream f = new FileOutputStream(o)) { b.compress(Bitmap.CompressFormat.PNG, 100, f); }
  }
  DevActivity open(int theme, boolean signedIn) {
    if (signedIn) seedIcons();
    android.content.Context c = RuntimeEnvironment.getApplication(); T.p(c).edit().putInt("theme", theme).putString("dev_email", signedIn ? "dev@example.com" : "").putString("dev_name", signedIn ? "مانجو للتطبيقات" : "").apply();
    fake.signed = signedIn;
    DevActivity a = Robolectric.buildActivity(DevActivity.class).create().start().resume().visible().get(); a.insetTop = 56; a.insetBot = 56; a.applyInsets(); return a;
  }
  @Test public void smoke() throws Exception {
    DevActivity a = open(2, false); settle(200); assertNotNull(a.overlay);
    DevActivity b = open(2, true); settle(1200); assertNull(b.overlay);
    for (int i = 0; i < 4; i++) { b.tab(i); settle(600); }
    DevData.App x = DevData.api.apps().get(0);
    HubScreen h = new HubScreen(x); b.push(h); settle(800);
    for (int i = 0; i < 6; i++) { h.select(i); settle(600); }
    b.push(new UploadScreen(x)); settle(300); b.pop();
    b.push(new PendingScreen(x, "2.5")); settle(300); b.pop(); b.pop();
    assertTrue(b.stack.isEmpty());
  }
  /** The narrow phone: 320dp wide. Nothing may clip, and the bottom bar must not wrap. */
  @Test @Config(sdk = 34, qualifiers = "w320dp-h640dp-xhdpi")
  public void renderNarrow() throws Exception {
    assumeTrue(new File("/tmp/vis/RUN").exists());
    DevActivity b = open(2, true); settle(1500); shot(b, "n-apps");
    DevData.App x = DevData.api.apps().get(0);
    if (seededShots != null) { x.shots = new java.util.ArrayList<>(seededShots); x.detailed = true; if (x.description == null || x.description.isEmpty()) x.description = "المصحف الكامل مع التلاوات ووضع القراءة الليلي."; }
    HubScreen h = new HubScreen(x); b.push(h); settle(1200); shot(b, "n-hub");
    h.select(2); settle(900);
    if (h.inner[2] instanceof HubEdit) {
      HubEdit he = (HubEdit) h.inner[2];
      HubEdit.Up failed = new HubEdit.Up(android.net.Uri.parse("file:///sdcard/shots/failed.png"));
      failed.err = "تعذّر الرفع"; he.ups.add(failed); he.shots();
      final android.widget.ScrollView es = he.sc;
      es.post(() -> es.scrollTo(0, 1180)); settle(400); shot(b, "n-hubeditgrid");
      he.ups.clear(); he.shots();
    }
    h.select(4); settle(400); shot(b, "n-hubpromo");
    b.pop(); b.tab(1); settle(600); shot(b, "n-wallet");
    b.tab(2); settle(600); shot(b, "n-messages");
  }
  /** Double text size, the accessibility setting a real user turns on. Nothing may clip or collide. */
  @Test public void renderLargeText() throws Exception {
    assumeTrue(new File("/tmp/vis/RUN").exists());
    org.robolectric.RuntimeEnvironment.setFontScale(2.0f);
    DevActivity b = open(2, true); settle(1500); shot(b, "x-apps");
    DevData.App x = DevData.api.apps().get(0);
    if (seededShots != null) { x.shots = new java.util.ArrayList<>(seededShots); x.detailed = true; if (x.description == null || x.description.isEmpty()) x.description = "المصحف الكامل مع التلاوات ووضع القراءة الليلي."; }
    HubScreen h = new HubScreen(x); b.push(h); settle(1200); shot(b, "x-hub");
    h.select(2); settle(900); shot(b, "x-hubedit");
    h.select(4); settle(400); shot(b, "x-hubpromo");
    h.select(5); settle(900); shot(b, "x-hubreviews");
    b.pop(); b.tab(1); settle(600); shot(b, "x-wallet");
    b.tab(2); settle(600); shot(b, "x-messages");
    ChatThreadScreen xct = new ChatThreadScreen(2, "فريق مراجعة إيبك"); b.push(xct); xct.th = fake.thread(2, null); xct.render(); settle(500); shot(b, "x-thread"); b.pop();
    org.robolectric.RuntimeEnvironment.setFontScale(1.0f);
  }
  /** Community thread at 200% text, plus the hub tiles (edit, chart) at 100% on a real screen. */
  @Test public void appInfo() throws Exception {
    assumeTrue(new File("/tmp/vis/RUN").exists());
    for (int th = 1; th <= 2; th++) {
      org.robolectric.RuntimeEnvironment.setFontScale(th == 2 ? 2.0f : 1.0f);
      DevActivity b = open(2, true); settle(1500);
      DevData.App x = DevData.api.apps().get(0);
      // fixture values for fields the contract defines (cpu_arch, is_offline, is_adfree, created_at, admin_note); test-only
      x.cpuArch = "arm64-v8a"; x.offline = 1; x.adfree = 0; x.createdAt = "2026-10-04 10:00:00"; x.minAndroid = "7.0"; x.url = "https://apk3rade.mangoad.online/app/online.mangoad.quran"; x.youtubeUrl = "https://youtu.be/abc123";
      HubScreen h = new HubScreen(x); b.push(h); settle(1000);
      b.push(new AppInfoScreen(x, h)); settle(1200); shot(b, "z-info" + th + "a");
      AppInfoScreen ai = (AppInfoScreen) b.stack.peek(); x.versions.get(0).notes = "ضبط سرعة الفتح وإصلاح مشكلة التكرار في وضع القراءة الليلي."; /* fixture changelog */ ai.open.add(0); ai.render(); settle(300);
      ((android.widget.ScrollView) ai.view.findViewWithTag("x") == null ? (android.widget.ScrollView) ((android.view.ViewGroup) ai.view).getChildAt(1) : null).scrollTo(0, 100000); settle(300); shot(b, "z-info" + th + "b");
      b.pop(); x.reviewStatus = "rejected"; x.needsAttention = true; x.adminNote = "لقطات الشاشة لا تطابق التطبيق. ارفع لقطات من النسخة الحالية.";
      b.push(new AppInfoScreen(x, h)); settle(1000); shot(b, "z-info" + th + "c"); x.reviewStatus = ""; x.needsAttention = false; x.adminNote = "";
    }
    org.robolectric.RuntimeEnvironment.setFontScale(1.0f);
  }
  @Test public void communityLarge() throws Exception {
    assumeTrue(new File("/tmp/vis/RUN").exists());
    org.robolectric.RuntimeEnvironment.setFontScale(2.0f);
    DevActivity b = open(2, true); settle(1500);
    b.tab(2); MessagesScreen ms = (MessagesScreen) b.tabs[2]; ms.inbox = fake.inbox(); ms.room = fake.community(0); ms.seg = 1; ms.render(); settle(500); shot(b, "y-community200");
    ms.room.meAdmin = true; ms.render(); settle(200); ms.deleteSheet(ms.room.messages.get(1)); settle(400); shot(b, "y-communitydelete200"); b.dismissSheet();
    org.robolectric.RuntimeEnvironment.setFontScale(1.0f);
    DevActivity c = open(2, true); settle(1500);
    DevData.App x = DevData.api.apps().get(0);
    if (seededShots != null) { x.shots = new java.util.ArrayList<>(seededShots); x.detailed = true; }
    HubScreen h = new HubScreen(x); c.push(h); settle(1200); shot(c, "y-hub100");
    for (int th = 1; th <= 2; th++) { }
  }
  /** Icons pass: the two screens that carry the dev-only glyphs, after the icon fixes. */
  @Test public void iconsPass() throws Exception {
    assumeTrue(new File("/tmp/vis/RUN").exists());
    DevActivity b = open(2, true); settle(1500);
    DevData.App x = DevData.api.apps().get(0);
    if (seededShots != null) { x.shots = new java.util.ArrayList<>(seededShots); x.detailed = true; }
    HubScreen h = new HubScreen(x); b.push(h); settle(1200); shot(b, "i-hub"); b.pop();
    b.tab(3); settle(700); shot(b, "i-account");
    b.tab(1); settle(600); shot(b, "i-wallet");
  }
  @Test public void render() throws Exception {
    assumeTrue(new File("/tmp/vis/RUN").exists());
    for (int th = 2; th >= 1; th--) {
      String s = th == 2 ? "d" : "l";
      DevActivity b0 = open(th, false); settle(400); SignInScreen si = (SignInScreen) b0.overlay; shot(b0, s + "-signin");
      si.submit(); settle(200); shot(b0, s + "-signinerror");
      si.email.setText("dev@example.com"); si.pass.setText("secret"); si.setBusy(true); settle(200); shot(b0, s + "-signinloading");
      DevActivity b = open(th, true); settle(1500); shot(b, s + "-apps");
      DevData.App x = DevData.api.apps().get(0);
      if (seededShots != null) { x.shots = new java.util.ArrayList<>(seededShots); x.detailed = true; if (x.description == null || x.description.isEmpty()) x.description = "المصحف الكامل مع التلاوات ووضع القراءة الليلي."; }
      HubScreen h = new HubScreen(x); b.push(h); settle(1200);
      if (h.inner[0] instanceof HubHome) {
        android.widget.LinearLayout hb = ((HubHome) h.inner[0]).body;
        if (hb != null && hb.getParent() instanceof android.widget.ScrollView) {
          final android.widget.ScrollView hv = (android.widget.ScrollView) hb.getParent();
          hv.post(() -> hv.scrollTo(0, 100)); settle(400);
        }
      }
      shot(b, s + "-hub");
      h.select(1); settle(900); shot(b, s + "-hubstats");
      h.select(2); settle(900);
      if (h.inner[2] instanceof HubEdit) {
        HubEdit he = (HubEdit) h.inner[2];
        // one tile in flight, one failed with its retry: the two states the grid has to survive
        HubEdit.Up flying = new HubEdit.Up(android.net.Uri.parse("file:///sdcard/shots/flying.png"));
        HubEdit.Up failed = new HubEdit.Up(android.net.Uri.parse("file:///sdcard/shots/failed.png"));
        failed.err = "تعذّر الرفع";
        he.ups.add(flying); he.ups.add(failed); he.shots();
        final android.widget.ScrollView es = he.sc;
        es.post(() -> es.scrollTo(0, 520)); settle(400);
        shot(b, s + "-hubedit");
        es.post(() -> es.scrollTo(0, 1180)); settle(400);
        shot(b, s + "-hubeditgrid");
        he.ups.clear(); he.shots();
      }
      h.select(3); settle(900); shot(b, s + "-hubversions");
      h.select(4); settle(300); shot(b, s + "-hubpromo");
      if (h.inner[4] instanceof HubPromo && ((HubPromo) h.inner[4]).sc != null) {
        final android.widget.ScrollView ps = ((HubPromo) h.inner[4]).sc;
        ps.post(() -> ps.scrollTo(0, 980)); settle(400); shot(b, s + "-hubpromo2");
        ps.post(() -> ps.scrollTo(0, 1600)); settle(400); shot(b, s + "-hubpromo3");
      }
      h.select(5); settle(900); shot(b, s + "-hubreviews");
      b.pop();
      UploadScreen u = new UploadScreen(x); b.push(u); settle(300); u.onPicked(null, "quran-2-5.apk", 19L << 20); settle(600); u.ver.et.setText("2.5"); u.notes.et.setText("تحسين سرعة البحث وإضافة وضع القراءة الليلي."); shot(b, s + "-upload");
      b.pop(); b.push(new PendingScreen(x, "2.5")); settle(300); shot(b, s + "-pending"); b.pop();
      b.tab(1); WalletScreen ws = (WalletScreen) b.tabs[1]; ws.w = fake.wallet(1); ws.pay = fake.payouts(); ws.render(); settle(500); shot(b, s + "-wallet");
      AdsScreen as = new AdsScreen(); b.push(as); as.ads = fake.ads(); as.chosen = 250; as.render(); settle(500); shot(b, s + "-adscredit");
      as.msg = "تم شحن الرصيد"; as.render(); settle(300); shot(b, s + "-adscreditpaid"); b.pop();
      PricingScreen pg = new PricingScreen(x); b.push(pg); settle(300); pg.paid = true; pg.priceText = "25"; pg.render(); settle(300); shot(b, s + "-pricing"); b.pop();
      PricingScreen pf = new PricingScreen(x); b.push(pf); settle(300); pf.paid = false; pf.priceText = ""; pf.render(); settle(300); shot(b, s + "-pricingfree"); b.pop();
      b.tab(2); MessagesScreen ms = (MessagesScreen) b.tabs[2]; ms.inbox = fake.inbox(); ms.room = fake.community(0); ms.seg = 0; ms.render(); settle(500); shot(b, s + "-messages");
      ms.seg = 1; ms.render(); settle(500); shot(b, s + "-community");
      ms.room.meAdmin = true; ms.render(); settle(200); ms.deleteSheet(ms.room.messages.get(1)); settle(400); shot(b, s + "-communitydelete"); b.dismissSheet();
      ChatThreadScreen ct = new ChatThreadScreen(2, "فريق مراجعة إيبك"); b.push(ct); ct.th = fake.thread(2, null); ct.render(); settle(500); shot(b, s + "-thread"); b.pop();
      b.tab(3); settle(600); shot(b, s + "-account");
      fake.verifiedAccount = false; fake.pendingRequest = false; fake.notEligible = false;
      VerificationScreen vf = new VerificationScreen(); b.push(vf); settle(700); vf.v = fake.verification(); vf.render(); settle(200);
      if (vf.studio != null) { vf.studio.et.setText("استوديو مانجو للتطبيقات"); vf.site.et.setText("https://mangoad.online"); vf.channel.et.setText("@mangoad_dev"); vf.notes.et.setText("أطوّر تطبيقات عربية للأندرويد منذ 2021، وأعمل على تطبيقات القرآن والألعاب."); }
      settle(300); shot(b, s + "-verification"); b.pop();
      fake.pendingRequest = true;
      VerificationScreen vp = new VerificationScreen(); b.push(vp); settle(700); vp.v = fake.verification(); vp.render(); settle(300); shot(b, s + "-verificationpending"); b.pop();
      fake.pendingRequest = false; fake.verifiedAccount = true;
      VerificationScreen vv = new VerificationScreen(); b.push(vv); settle(700); vv.v = fake.verification(); vv.render(); settle(300); shot(b, s + "-verificationdone"); b.pop();
      fake.verifiedAccount = false; fake.notEligible = true;
      VerificationScreen vb = new VerificationScreen(); b.push(vb); settle(700); vb.v = fake.verification(); vb.render(); settle(300); shot(b, s + "-verificationblocked"); b.pop();
      fake.notEligible = false;
      NewAppScreen na = new NewAppScreen(); b.push(na); settle(800); na.name.et.setText("مفكرة المطوّر"); na.pkg.et.setText("online.mangoad.notes"); na.desc.et.setText("مفكرة خفيفة لتتبع أفكار التطبيقات ومهام النشر، مع تنبيهات للمواعيد المهمة."); na.cat = "أدوات"; na.chips(); settle(200); shot(b, s + "-newapp");
      try { na.done = fake.createApp("تطبيق مطابقة", "com.ebek.sweep1", "", na.cat); } catch (Exception ignored) { }
      na.success(); settle(300); shot(b, s + "-newappdone"); b.pop();
      fake.expired = false; fake.verified = false;
      MembershipScreen m1 = new MembershipScreen(); b.push(m1); m1.m = fake.membership(); m1.sel = m1.pickDefault(); m1.render(); settle(400); shot(b, s + "-member"); b.pop();
      fake.expired = true;
      MembershipScreen m2 = new MembershipScreen(); b.push(m2); m2.m = fake.membership(); m2.sel = m2.pickDefault(); m2.render(); settle(400); shot(b, s + "-memberexpired"); b.pop();
      fake.verified = true;
      MembershipScreen m3 = new MembershipScreen(); b.push(m3); m3.m = fake.membership(); m3.sel = m3.pickDefault(); m3.render(); settle(400); shot(b, s + "-memberexpiredverified"); b.pop();
      fake.expired = false; fake.verified = false;
    }
  }
}
