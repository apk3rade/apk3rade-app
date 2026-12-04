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
        holder.removeAllViews();
        FrameLayout card = new FrameLayout(c);
        card.setBackground(U.bg(c, T.surface, 16, T.line)); Cards.round(card, 16);
        ImageView im = new ImageView(c); im.setScaleType(ImageView.ScaleType.CENTER_CROP);
        Net.image(im, ad.image, 1200);
        int h = T.dp(c, 104);
        card.addView(im, new FrameLayout.LayoutParams(-1, h));
        TextView tag = U.tv(c, "إعلان", 10.5f, 0xFFFFFFFF, 600);
        tag.setPadding(T.dp(c, 7), T.dp(c, 2), T.dp(c, 7), T.dp(c, 2));
        tag.setBackground(U.bg(c, 0x99000000, 6, 0));
        FrameLayout.LayoutParams tp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.START); tp.setMargins(T.dp(c, 8), T.dp(c, 8), 0, 0);
        card.addView(tag, tp);
        card.setOnClickListener(v -> {
          Acct.adClick(ad.id);
          try {
            if (Net.trusted(ad.url)) a.push(new WebScreen(ad.title.isEmpty() ? "إعلان" : ad.title, ad.url));
            else a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(ad.url)));
          } catch (Throwable t) { }
        });
        U.press(card);
        holder.addView(card, new LinearLayout.LayoutParams(-1, -2));
        holder.setVisibility(View.VISIBLE);
        Acct.adView(ad.id);
      }
      public void fail(String e) { holder.setVisibility(View.GONE); }
    });
    return holder;
  }
}
