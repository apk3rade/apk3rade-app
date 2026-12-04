package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

/**
 * Full-screen ad from the store's own inventory (a=ads&placement=interstitial).
 * The close button stays disabled for the ad's own seconds, and the ad respects its own
 * frequency_minutes between shows. Nothing is drawn when the list is empty, while a download
 * is running, or while the sign-in screen is on top.
 */
final class Interstitial {
  static final String PREF = "ad_seen_";

  static void maybeShow(final MainActivity a) {
    if (a == null || a.shell == null) return;
    if (downloading()) return;
    if (!a.stack.isEmpty() && a.stack.get(a.stack.size() - 1) instanceof AuthScreen) return;
    Net.async(Acct::interstitials, new Net.Cb<java.util.List<Acct.Ad>>() {
      public void ok(java.util.List<Acct.Ad> list) {
        if (list == null || list.isEmpty()) return;
        long now = System.currentTimeMillis();
        for (Acct.Ad ad : list) {
          long last = T.p(a).getLong(PREF + ad.id, 0L);
          if (ad.every > 0 && last > 0 && now - last < ad.every * 60000L) continue;
          show(a, ad);
          return;
        }
      }
      public void fail(String e) { }
    });
  }

  static boolean downloading() {
    try { Dl.load(T.app); synchronized (Dl.class) { for (Dl.Rec r : Dl.recs) if (r.state == Dl.RUNNING || r.state == Dl.QUEUED) return true; } } catch (Throwable t) { }
    return false;
  }

  static void show(final MainActivity a, final Acct.Ad ad) {
    final Context c = a;
    final FrameLayout ov = new FrameLayout(c);
    ov.setBackgroundColor(0xFF000000);
    ImageView im = new ImageView(c); im.setScaleType(ImageView.ScaleType.CENTER_CROP);
    Net.image(im, ad.image, 1400);
    ov.addView(im, new FrameLayout.LayoutParams(-1, -1));
    // flat bottom panel: the ad's own title, one clear button, and what the close button is waiting for
    LinearLayout panel = U.col(c); panel.setBackgroundColor(0xF2101412); panel.setPadding(T.dp(c, 20), T.dp(c, 16), T.dp(c, 20), T.dp(c, 20) + a.insetBot);
    LinearLayout ph = U.row(c);
    TextView tag = U.tv(c, "إعلان", 12, 0xFFB7C4BC, 600, 18); tag.setPadding(T.dp(c, 10), T.dp(c, 2), T.dp(c, 10), T.dp(c, 2)); tag.setBackground(U.bg(c, 0x26FFFFFF, 999, 0));
    ph.addView(tag); View sp = new View(c); ph.addView(sp, new LinearLayout.LayoutParams(0, 1, 1));
    final TextView wait = U.tv(c, "", 12.5f, 0xFFB7C4BC, 500, 18); ph.addView(wait); panel.addView(ph);
    if (!ad.title.isEmpty()) { TextView tt = U.tv(c, ad.title, 18, 0xFFFFFFFF, 700, 26); tt.setMaxLines(2); tt.setEllipsize(android.text.TextUtils.TruncateAt.END); panel.addView(tt, U.lpm(-2, -2, 10)); }
    final TextView cta = U.tv(c, "فتح الإعلان", 15.5f, 0xFF04210F, 700); cta.setGravity(Gravity.CENTER); cta.setTextAlignment(View.TEXT_ALIGNMENT_CENTER); cta.setMinHeight(T.dp(c, 48));
    cta.setBackground(U.bg(c, 0xFF22C55E, 14, 0)); cta.setAlpha(0.45f); panel.addView(cta, U.lpm(-1, -2, 14));
    ov.addView(panel, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
    final TextView close = U.tv(c, "", 15, 0xFFFFFFFF, 700);
    close.setGravity(Gravity.CENTER); close.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
    close.setBackground(U.bg(c, 0x99000000, 999, 0));
    FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(T.dp(c, 44), T.dp(c, 44), Gravity.TOP | Gravity.END); cp.setMargins(0, T.dp(c, 40), T.dp(c, 16), 0);
    ov.addView(close, cp); close.setContentDescription("إغلاق الإعلان");
    final boolean[] open = {false};
    final Runnable go = () -> {
      if (!open[0]) return;
      Acct.adClick(ad.id);
      try {
        if (Net.trusted(ad.url)) a.push(new WebScreen(ad.title.isEmpty() ? "إعلان" : ad.title, ad.url));
        else a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(ad.url)));
      } catch (Throwable t) { }
      if (ov.getParent() != null) ((android.view.ViewGroup) ov.getParent()).removeView(ov);
    };
    close.setOnClickListener(v -> { if (open[0] && ov.getParent() != null) ((android.view.ViewGroup) ov.getParent()).removeView(ov); });
    cta.setOnClickListener(v -> go.run());
    ov.setOnClickListener(v -> go.run()); // a tap while the close is still locked does nothing
    a.shell.addView(ov, new FrameLayout.LayoutParams(-1, -1));
    T.p(c).edit().putLong(PREF + ad.id, System.currentTimeMillis()).apply();
    Acct.adView(ad.id);
    final int[] left = {Math.max(1, ad.seconds)};
    close.setText(String.valueOf(left[0])); close.setAlpha(0.8f);
    wait.setText("يمكنك الإغلاق بعد " + left[0] + (left[0] == 1 ? " ثانية" : left[0] == 2 ? " ثانيتين" : left[0] <= 10 ? " ثوانٍ" : " ثانية"));
    final android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());
    h.postDelayed(new Runnable() {
      public void run() {
        left[0]--;
        if (left[0] > 0) { close.setText(String.valueOf(left[0])); wait.setText("يمكنك الإغلاق بعد " + left[0] + (left[0] == 1 ? " ثانية" : left[0] == 2 ? " ثانيتين" : left[0] <= 10 ? " ثوانٍ" : " ثانية")); h.postDelayed(this, 1000); return; }
        open[0] = true; close.setText("\u2715"); close.setAlpha(1f); wait.setText("يمكنك الإغلاق الآن"); cta.setAlpha(1f);
      }
    }, 1000);
  }
}
