package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

/**
 * One banner slot fed by the store's own ads (app-api.php?a=ads&placement=app_banner).
 * Nothing is drawn until a real ad arrives; with no ads the slot stays invisible and takes no space.
 */
final class AdSlot {
  static View create(MainActivity a) {
    Context c = a;
    final FrameLayout holder = new FrameLayout(c);
    holder.setVisibility(View.GONE);
    Net.async(Acct::ads, new Net.Cb<java.util.List<Acct.Ad>>() {
      public void ok(java.util.List<Acct.Ad> list) {
        if (list == null || list.isEmpty()) { holder.setVisibility(View.GONE); return; }
        Acct.Ad ad = list.get(0);
        fill(a, holder, ad);
        Acct.adView(ad.id);
      }
      public void fail(String e) { holder.setVisibility(View.GONE); }
    });
    return holder;
  }
  /** Flat card: the creative, then one quiet caption row with the ad's own title and a plain "إعلان" label, so the ad never reads as content. */
  static void fill(final MainActivity a, FrameLayout holder, final Acct.Ad ad) {
    final Context c = a; holder.removeAllViews();
    LinearLayout card = U.col(c); card.setBackground(U.bg(c, T.surface, 16, T.line)); Cards.round(card, 16);
    ImageView im = new ImageView(c); im.setScaleType(ImageView.ScaleType.CENTER_CROP); im.setBackgroundColor(T.elevated);
    Net.image(im, ad.image, 1200);
    card.addView(im, new LinearLayout.LayoutParams(-1, T.dp(c, 104)));
    LinearLayout cap = U.row(c); cap.setPadding(T.dp(c, 12), T.dp(c, 8), T.dp(c, 12), T.dp(c, 8)); cap.setMinimumHeight(T.dp(c, 40));
    TextView t = U.tv(c, ad.title.isEmpty() ? "" : ad.title, 13.5f, T.text, 600, 20); t.setSingleLine(true); t.setEllipsize(TextUtils.TruncateAt.END);
    cap.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    TextView tag = U.tv(c, "إعلان", 11.5f, T.muted, 600, 16); tag.setPadding(T.dp(c, 8), T.dp(c, 2), T.dp(c, 8), T.dp(c, 2)); tag.setBackground(U.bg(c, T.elevated, 999, 0));
    cap.addView(tag); card.addView(cap);
    card.setContentDescription("إعلان" + (ad.title.isEmpty() ? "" : ": " + ad.title));
    card.setOnClickListener(v -> {
      Acct.adClick(ad.id);
      try {
        if (Net.trusted(ad.url)) a.push(new WebScreen(ad.title.isEmpty() ? "إعلان" : ad.title, ad.url));
        else a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(ad.url)));
      } catch (Throwable x) { }
    });
    U.press(card); holder.addView(card, new FrameLayout.LayoutParams(-1, -2)); holder.setVisibility(View.VISIBLE);
  }
}
