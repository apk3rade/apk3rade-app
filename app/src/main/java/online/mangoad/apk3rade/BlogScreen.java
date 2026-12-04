package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.*;

/** المدونة in the app's own reading style: a calm text list, small cover at the end of each row, no website chrome. */
final class BlogScreen extends Screen {
  List<Blog.Post> posts; String err; LinearLayout body;
  BlogScreen() { }
  BlogScreen(List<Blog.Post> fixture) { posts = fixture; }
  @Override View create() {
    Context c = a; LinearLayout page = U.col(c); page.setBackgroundColor(T.bg);
    page.addView(U.appBar(c, "المدونة", () -> a.pop(), 0, null));
    ScrollView sv = new ScrollView(c); body = U.col(c); body.setPadding(T.dp(c, 20), 0, T.dp(c, 20), T.dp(c, 24)); sv.addView(body);
    page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1)); render();
    if (posts == null) load();
    return page;
  }
  void load() { err = null; Blog.list(new Net.Cb<List<Blog.Post>>() { public void ok(List<Blog.Post> l) { posts = l; render(); } public void fail(String e) { err = e; render(); } }); }
  void render() {
    if (body == null) return; Context c = a; body.removeAllViews();
    if (posts == null && err == null) { body.addView(Ext.t(c, "جارٍ التحميل", 14, T.muted, 400), U.lpm(-2, -2, 16)); return; }
    if (posts == null) { body.addView(U.state(c, R.drawable.ic_wifi_off, true, "تعذّر تحميل المدونة", "تحقق من الشبكة وحاول مرة أخرى.", "إعادة المحاولة", () -> { render(); load(); }, "فتح المدونة في الموقع", () -> a.push(new WebScreen("المدونة", Net.HOME + "blog"))), U.lp(-1, -2)); return; }
    if (posts.isEmpty()) { body.addView(Ext.t(c, "لا توجد مقالات بعد.", 14, T.muted, 400), U.lpm(-2, -2, 16)); return; }
    for (int i = 0; i < posts.size(); i++) { if (i > 0) body.addView(U.divider(c, 0)); body.addView(row(posts.get(i))); }
  }
  View row(final Blog.Post p) {
    Context c = a; LinearLayout r = U.row(c); r.setGravity(Gravity.TOP); r.setPadding(0, T.dp(c, 18), 0, T.dp(c, 18));
    LinearLayout m = U.col(c);
    if (!p.category.isEmpty()) m.addView(Ext.t(c, p.category, 12.5f, T.link, 700, 18));
    TextView t = Ext.t(c, p.title, 17, T.text, 700, 26); t.setMaxLines(3); t.setEllipsize(android.text.TextUtils.TruncateAt.END); m.addView(t, U.lpm(-2, -2, 2));
    if (!p.excerpt.isEmpty()) { TextView e = Ext.t(c, p.excerpt, 14, T.muted, 400, 22); e.setMaxLines(2); e.setEllipsize(android.text.TextUtils.TruncateAt.END); m.addView(e, U.lpm(-2, -2, 4)); }
    String mt = Blog.meta(p); if (!mt.isEmpty()) m.addView(Ext.t(c, mt, 12.5f, T.muted, 500, 18), U.lpm(-2, -2, 8));
    r.addView(m, new LinearLayout.LayoutParams(0, -2, 1));
    if (!p.cover.isEmpty()) {
      ImageView im = new ImageView(c); im.setScaleType(ImageView.ScaleType.CENTER_CROP); im.setBackground(U.bg(c, T.elevated, 12, 0)); im.setClipToOutline(true);
      im.setOutlineProvider(new android.view.ViewOutlineProvider() { public void getOutline(View v, android.graphics.Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), T.dp(v.getContext(), 12)); } });
      Net.image(im, p.cover, 320); LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(T.dp(c, 84), T.dp(c, 84)); ip.setMarginStart(T.dp(c, 14)); r.addView(im, ip);
    }
    r.setOnClickListener(v -> a.push(new BlogPostScreen(p))); U.press(r); return r;
  }
}
