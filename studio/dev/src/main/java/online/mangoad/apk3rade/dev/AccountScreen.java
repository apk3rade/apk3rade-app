package online.mangoad.apk3rade.dev;

import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.widget.*;
import online.mangoad.core.*;

/** حسابي (spec screen 13): real session profile, money/membership rows, account rows, sign out. Membership data waits on its endpoint. */
final class AccountScreen extends DScreen {
  @Override View create() {
    ScrollView sv = new ScrollView(a); LinearLayout body = U.col(a); body.setPadding(0, 0, 0, T.dp(a, 24)); sv.addView(body);
    LinearLayout head = U.row(a); head.setPadding(T.dp(a, 16), T.dp(a, 14), T.dp(a, 16), T.dp(a, 6));
    head.addView(V.tv(a, "حسابي", 24, DT.text, 700, 30));
    body.addView(head);
    // profile hero
    FrameLayout hero = V.hero(a); LinearLayout hc = U.row(a); hero.addView(hc);
    hc.addView(V.avatar(a, a.session == null ? "" : a.session.name, 64, false), new LinearLayout.LayoutParams(T.dp(a, 64), T.dp(a, 64)));
    LinearLayout m = U.col(a); m.setPadding(T.dp(a, 12), 0, 0, 0);
    m.addView(V.tv(a, a.session == null || a.session.name.isEmpty() ? "مطوّر" : a.session.name, 17, DT.text, 700, 24));
    TextView em = V.tv(a, a.session == null ? "" : a.session.email, 13, DT.muted, 500, 18); em.setTextDirection(View.TEXT_DIRECTION_LTR); m.addView(em);
    hc.addView(m);
    body.addView(hero, lpm(8));
    // money & membership
    body.addView(V.sectionHead(a, "المال والعضوية", null, null), U.lpm(-1, -2, 14));
    body.addView(row(R.drawable.ic_wallet, "المحفظة", "", () -> a.tab(1)));
    body.addView(row(R.drawable.ic_crown, "العضوية", "", () -> a.push(new MembershipScreen())));
    // account
    body.addView(V.sectionHead(a, "الحساب", null, null), U.lpm(-1, -2, 14));
    body.addView(row(R.drawable.ic_shield, "طلب توثيق الحساب", "", () -> a.push(new VerificationScreen())));
    body.addView(row(R.drawable.ic_globe, "لوحة المطوّر في الموقع", "", () -> openSite()));
    body.addView(row(R.drawable.ic_logout, "تسجيل الخروج", "خروج", () -> confirmOut()));
    return sv;
  }
  void openSite() { try { a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(Net.HOME + "developer.php"))); } catch (Throwable t) { } }
  View row(int icon, String label, String val, Runnable act) {
    LinearLayout r = U.row(a); r.setMinimumHeight(T.dp(a, 56)); r.setPadding(T.dp(a, 16), 0, T.dp(a, 16), 0);
    FrameLayout tile = new FrameLayout(a); tile.setBackground(V.bgd(a, DT.elev, 12, 0)); tile.addView(U.icon(a, icon, "خروج".equals(val) ? DT.bad : DT.accText, 20), new FrameLayout.LayoutParams(T.dp(a, 20), T.dp(a, 20), android.view.Gravity.CENTER));
    r.addView(tile, new LinearLayout.LayoutParams(T.dp(a, 40), T.dp(a, 40)));
    TextView t = V.tv(a, label, 15, "خروج".equals(val) ? DT.bad : DT.text, 600); t.setPadding(T.dp(a, 12), 0, 0, 0); r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    r.addView(U.icon(a, R.drawable.ic_chev_left, DT.muted, 18));
    r.setOnClickListener(v -> act.run()); U.press(r);
    return r;
  }
  void confirmOut() {
    LinearLayout box = V.sheetBox(a, "تسجيل الخروج؟");
    box.addView(V.tv(a, "ستحتاج بريدك وكلمة المرور للدخول من جديد.", 14, DT.muted, 400, 22));
    LinearLayout r = U.row(a);
    TextView cancel = V.secBtn(a, "إلغاء", v -> a.dismissSheet());
    TextView out = V.dangerBtn(a, "تسجيل الخروج", v -> { a.dismissSheet(); a.signOut(); });
    r.addView(out, new LinearLayout.LayoutParams(0, -2, 1)); LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, -2, 1); cp.setMarginStart(T.dp(a, 10)); r.addView(cancel, cp);
    box.addView(r, U.lpm(-1, T.dp(a, 52), 14));
    a.showSheet(box);
  }
  LinearLayout.LayoutParams lpm(int top) { LinearLayout.LayoutParams p = U.lpm(-1, -2, top); p.leftMargin = T.dp(a, 16); p.rightMargin = T.dp(a, 16); return p; }
}
