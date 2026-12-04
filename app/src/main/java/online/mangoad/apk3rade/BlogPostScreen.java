package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.content.Context;
import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.List;

/** One article: single column, 17sp text on a 30dp line, headings in the app's own weight. The body comes from sanitized blocks, never a WebView. */
final class BlogPostScreen extends Screen {
  Blog.Post post; String err; LinearLayout body; boolean loaded;
  BlogPostScreen(Blog.Post p) { post = p; loaded = !p.body.isEmpty(); }
  @Override View create() {
    Context c = a; LinearLayout page = U.col(c); page.setBackgroundColor(T.bg);
    page.addView(U.appBar(c, "", () -> a.pop(), R.drawable.ic_share, v -> share()));
    ScrollView sv = new ScrollView(c); body = U.col(c); body.setPadding(T.dp(c, 20), T.dp(c, 4), T.dp(c, 20), T.dp(c, 32)); sv.addView(body);
    page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1)); render();
    if (!loaded) load();
    return page;
  }
  void load() { err = null; Blog.post(post.id, new Net.Cb<Blog.Post>() { public void ok(Blog.Post p) { if (p.title.isEmpty()) { p.title = post.title; } post = p; loaded = true; render(); } public void fail(String e) { err = e; render(); } }); }
  void share() { try { String u = post.url.isEmpty() ? Net.HOME + "blog" : post.url; Intent i = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, post.title + "\n" + u); a.startActivity(Intent.createChooser(i, "مشاركة")); } catch (Throwable t) { } }
  void render() {
    if (body == null) return; Context c = a; body.removeAllViews();
    if (!post.category.isEmpty()) body.addView(Ext.t(c, post.category, 13, T.link, 700, 18));
    body.addView(Ext.t(c, post.title, 24, T.text, 700, 34), U.lpm(-2, -2, 6));
    String mt = Blog.meta(post); if (!mt.isEmpty()) body.addView(Ext.t(c, mt, 13, T.muted, 500, 18), U.lpm(-2, -2, 10));
    if (!post.cover.isEmpty()) {
      ImageView im = new ImageView(c); im.setScaleType(ImageView.ScaleType.CENTER_CROP); im.setBackground(U.bg(c, T.elevated, 14, 0)); im.setClipToOutline(true);
      im.setOutlineProvider(new android.view.ViewOutlineProvider() { public void getOutline(View v, android.graphics.Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), T.dp(v.getContext(), 14)); } });
      Net.image(im, post.cover, 1200); body.addView(im, U.lpm(-1, T.dp(c, 190), 16));
    }
    if (!loaded && err == null) { body.addView(Ext.t(c, "جارٍ التحميل", 14, T.muted, 400), U.lpm(-2, -2, 20)); return; }
    if (!loaded) { body.addView(U.errorView(c, "تعذّر تحميل المقال", () -> { render(); load(); }), U.lp(-1, -2)); return; }
    for (Blog.Block b : post.body) addBlock(b);
  }
  /** Spans to styled text: bold stays bold, a link opens in the browser (http and https only, validated by the parser). */
  CharSequence rich(List<Blog.Span> sp) {
    android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder();
    for (final Blog.Span s : sp) {
      int st = sb.length(); sb.append(U.ld(s.x)); int en = sb.length();
      if (s.bold) sb.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), st, en, 0);
      if (!s.href.isEmpty()) {
        sb.setSpan(new android.text.style.ClickableSpan() {
          public void onClick(View v) { try { a.startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(s.href))); } catch (Throwable t) { } }
          public void updateDrawState(android.text.TextPaint p) { p.setColor(T.link); p.setUnderlineText(true); }
        }, st, en, 0);
      }
    }
    return sb;
  }
  TextView rt(List<Blog.Span> sp, float size, int color, float lh) {
    TextView t = Ext.t(a, "", size, color, 400, lh); t.setText(rich(sp)); t.setMovementMethod(android.text.method.LinkMovementMethod.getInstance()); return t;
  }
  void addBlock(Blog.Block b) {
    Context c = a;
    switch (b.type) {
      case "h2": body.addView(Ext.t(c, b.text, 20, T.text, 700, 30), U.lpm(-2, -2, 26)); break;
      case "h3": body.addView(Ext.t(c, b.text, 17.5f, T.text, 700, 28), U.lpm(-2, -2, 20)); break;
      case "ul": case "ol":
        for (int i = 0; i < b.items.size(); i++) {
          LinearLayout r = U.row(c); r.setGravity(Gravity.TOP);
          TextView mk = Ext.t(c, b.type.equals("ol") ? Fmt.num(i + 1) + "." : "\u2022", 17, T.link, 700, 30); mk.setMinWidth(T.dp(c, 24)); r.addView(mk);
          r.addView(rt(b.items.get(i), 17, T.text, 30), new LinearLayout.LayoutParams(0, -2, 1)); body.addView(r, U.lpm(-1, -2, i == 0 ? 12 : 4));
        } break;
      case "quote": {
        LinearLayout q = U.row(c); q.setGravity(Gravity.TOP); View bar = new View(c); bar.setBackgroundColor(T.primary); q.addView(bar, new LinearLayout.LayoutParams(T.dp(c, 3), -1));
        TextView t = Ext.t(c, b.text, 17, T.muted, 500, 30); t.setPaddingRelative(T.dp(c, 14), 0, 0, 0); q.addView(t, new LinearLayout.LayoutParams(0, -2, 1)); body.addView(q, U.lpm(-1, -2, 18)); break; }
      case "img": {
        ImageView im = new ImageView(c); im.setAdjustViewBounds(true); im.setScaleType(ImageView.ScaleType.FIT_CENTER); im.setBackground(U.bg(c, T.elevated, 12, 0)); im.setContentDescription(b.alt.isEmpty() ? null : b.alt);
        im.setClipToOutline(true); im.setOutlineProvider(new android.view.ViewOutlineProvider() { public void getOutline(View v, android.graphics.Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), T.dp(v.getContext(), 12)); } });
        Net.image(im, b.src, 1200); body.addView(im, U.lpm(-1, T.dp(c, 190), 18));
        if (!b.cap.isEmpty()) body.addView(Ext.t(c, b.cap, 13, T.muted, 400, 19), U.lpm(-2, -2, 6)); break; }
      case "table": {
        LinearLayout tb = U.col(c); tb.setBackground(U.bg(c, T.surface, 12, T.line)); Cards.round(tb, 12);
        for (int i = 0; i < b.rows.size(); i++) {
          LinearLayout r = U.row(c); r.setGravity(Gravity.TOP); r.setPadding(T.dp(c, 12), T.dp(c, 10), T.dp(c, 12), T.dp(c, 10)); if (i == 0) r.setBackgroundColor(T.elevated);
          for (int k = 0; k < b.rows.get(i).size(); k++) { TextView t = Ext.t(c, b.rows.get(i).get(k), 14.5f, i == 0 ? T.text : T.muted, i == 0 ? 700 : 400, 21); LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1); if (k > 0) p.setMarginStart(T.dp(c, 10)); r.addView(t, p); }
          if (i > 0) tb.addView(U.divider(c, 0)); tb.addView(r);
        }
        body.addView(tb, U.lpm(-1, -2, 18)); break; }
      default: body.addView(rt(b.spans, 17, T.text, 30), U.lpm(-2, -2, 14));
    }
  }
}
