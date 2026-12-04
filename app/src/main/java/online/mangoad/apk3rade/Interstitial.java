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
    TextView tag = U.tv(c, "إعلان", 11, 0xFFFFFFFF, 600);
    tag.setPadding(T.dp(c, 8), T.dp(c, 3), T.dp(c, 8), T.dp(c, 3));
    tag.setBackground(U.bg(c, 0x99000000, 8, 0));
    FrameLayout.LayoutParams tp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.START); tp.setMargins(T.dp(c, 16), T.dp(c, 44), 0, 0);
    ov.addView(tag, tp);
    final TextView close = U.tv(c, "", 14, 0xFFFFFFFF, 700);
    close.setGravity(Gravity.CENTER); close.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
    close.setBackground(U.bg(c, 0xCC000000, 999, 0x66FFFFFF));
    FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(T.dp(c, 40), T.dp(c, 40), Gravity.TOP | Gravity.END); cp.setMargins(0, T.dp(c, 40), T.dp(c, 16), 0);
    ov.addView(close, cp);
    final boolean[] open = {false};
    close.setOnClickListener(v -> { if (open[0]) ov.setVisibility(View.GONE); if (open[0] && ov.getParent() != null) ((android.view.ViewGroup) ov.getParent()).removeView(ov); });
    ov.setOnClickListener(v -> {
      if (!open[0]) return; // a tap on the creative while the close is still locked does nothing
      Acct.adClick(ad.id);
      try {
        if (Net.trusted(ad.url)) a.push(new WebScreen(ad.title.isEmpty() ? "إعلان" : ad.title, ad.url));
        else a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(ad.url)));
      } catch (Throwable t) { }
      if (ov.getParent() != null) ((android.view.ViewGroup) ov.getParent()).removeView(ov);
    });
    a.shell.addView(ov, new FrameLayout.LayoutParams(-1, -1));
    T.p(c).edit().putLong(PREF + ad.id, System.currentTimeMillis()).apply();
    Acct.adView(ad.id);
    final int[] left = {Math.max(1, ad.seconds)};
    close.setText(String.valueOf(left[0]));
    close.setAlpha(0.75f);
    final android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());
    h.postDelayed(new Runnable() {
      public void run() {
        left[0]--;
        if (left[0] > 0) { close.setText(String.valueOf(left[0])); h.postDelayed(this, 1000); return; }
        open[0] = true; close.setText("✕"); close.setAlpha(1f);
      }
    }, 1000);
  }
}
