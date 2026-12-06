package online.mangoad.apk3rade.dev;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.util.*;
import online.mangoad.core.*;

/** إيبك عربي ستوديو: sign-in gate, then the v2 shell — 4 bottom tabs (تطبيقاتي، المحفظة، الرسائل، حسابي) + a pushed-screen stack. The app hub keeps the bottom nav visible (spec section 1). */
public final class DevActivity extends Activity {
  static final int ACT_PICK = 43;
  FrameLayout shell, content; LinearLayout page, nav; View navLine; TextView badge;
  final DScreen[] tabs = new DScreen[4]; final ArrayDeque<DScreen> stack = new ArrayDeque<>(); int cur; int insetTop, insetBot; DScreen overlay;
  DevData.Session session;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    Net.init(this); T.apply(this); DT.apply(this);
    shell = new FrameLayout(this); shell.setLayoutDirection(View.LAYOUT_DIRECTION_RTL); setContentView(shell);
    shell.setOnApplyWindowInsetsListener((v, in) -> { insetTop = in.getSystemWindowInsetTop(); insetBot = in.getSystemWindowInsetBottom(); applyInsets(); return in; });
    DevData.onAuthLost = () -> { Toast.makeText(this, "انتهت الجلسة، سجّل الدخول من جديد", Toast.LENGTH_LONG).show(); signOut(); };
    String email = T.p(this).getString("dev_email", "");
    if (email.isEmpty() || !DevData.api.hasSession()) showSignIn(); else { session = new DevData.Session(); session.email = email; session.name = T.p(this).getString("dev_name", ""); buildMain(); }
  }
  void applyInsets() {
    if (page != null) { boolean root = stack.isEmpty(); page.setPadding(0, insetTop, 0, root ? 0 : insetBot); nav.setPadding(0, 0, 0, insetBot); }
    if (overlay != null && overlay.view != null) overlay.view.setPadding(0, insetTop, 0, insetBot);
  }
  void showSignIn() {
    shell.removeAllViews(); page = null; overlay = new SignInScreen(); overlay.a = this; overlay.view = overlay.create(); shell.addView(overlay.view); applyInsets();
  }
  void onSignedIn(DevData.Session s) {
    session = s; T.p(this).edit().putString("dev_email", s.email).putString("dev_name", s.name == null ? "" : s.name).apply(); overlay = null; buildMain();
  }
  void signOut() { try { DevData.api.signOut(); } catch (Throwable t) { } T.p(this).edit().remove("dev_email").remove("dev_name").apply(); session = null; stack.clear(); Arrays.fill(tabs, null); showSignIn(); }

  void buildMain() {
    shell.removeAllViews(); overlay = null;
    page = U.col(this); page.setBackgroundColor(DT.bg);
    content = new FrameLayout(this); page.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
    nav = U.row(this); nav.setBackgroundColor(DT.surface); nav.setGravity(Gravity.TOP);
    int[] ic = {R.drawable.ic_grid, R.drawable.ic_wallet, R.drawable.ic_chat, R.drawable.ic_user};
    String[] nm = {"تطبيقاتي", "المحفظة", "الرسائل", "حسابي"};
    for (int i = 0; i < 4; i++) {
      final int k = i; LinearLayout it = U.col(this); it.setGravity(Gravity.CENTER_HORIZONTAL); it.setPadding(0, T.dp(this, 8), 0, T.dp(this, 8)); it.setMinimumHeight(T.dp(this, 56));
      FrameLayout pill = new FrameLayout(this); pill.addView(U.icon(this, ic[i], DT.muted, 24), new FrameLayout.LayoutParams(T.dp(this, 24), T.dp(this, 24), Gravity.CENTER));
      it.addView(pill, new LinearLayout.LayoutParams(T.dp(this, 56), T.dp(this, 30)));
      TextView t = U.tvc(this, nm[i], 12, DT.muted, 500); t.setGravity(Gravity.CENTER); t.setTextAlignment(View.TEXT_ALIGNMENT_CENTER); t.setPadding(0, T.dp(this, 4), 0, 0);
      // a tab label never wraps: at large font scale a second line would push the bar up and shave the content
      t.setSingleLine(true); t.setEllipsize(android.text.TextUtils.TruncateAt.END); t.setMaxLines(1);
      it.addView(t, new LinearLayout.LayoutParams(-1, -2));
      it.setOnClickListener(x -> { stack.clear(); showTop(); tab(k); }); U.press(it); nav.addView(it, new LinearLayout.LayoutParams(0, -2, 1));
    }
    navLine = new View(this); navLine.setBackgroundColor(DT.line); page.addView(navLine, U.lp(-1, 1)); page.addView(nav, U.lp(-1, -2));
    shell.addView(page);
    tabs[0] = mk(new AppsScreen()); tabs[1] = mk(new WalletScreen()); tabs[2] = mk(new MessagesScreen()); tabs[3] = mk(new AccountScreen());
    tab(0); applyInsets();
  }
  DScreen mk(DScreen s) { s.a = this; return s; }
  View viewOf(DScreen s) { if (s.view == null) s.view = s.create(); return s.view; }
  void showTop() {
    content.removeAllViews(); DScreen s = stack.isEmpty() ? tabs[cur] : stack.peek(); content.addView(viewOf(s)); s.onShow(); applyInsets();
  }
  void tab(int i) {
    cur = i;
    for (int k = 0; k < 4; k++) {
      LinearLayout it = (LinearLayout) nav.getChildAt(k); FrameLayout pill = (FrameLayout) it.getChildAt(0); ImageView iv = (ImageView) pill.getChildAt(0); TextView t = (TextView) it.getChildAt(1);
      boolean on = k == i; iv.setColorFilter(on ? DT.accText : DT.muted); t.setTextColor(on ? DT.accText : DT.muted); t.setTypeface(T.face(on ? 700 : 500));
      pill.setBackground(on ? V.bgd(this, DT.accTint, 999, 0) : null);
    }
    showTop();
  }
  void push(DScreen s) { mk(s); stack.push(s); showTop(); }
  void pop() { if (!stack.isEmpty()) { stack.pop(); showTop(); } }
  @Override public void onBackPressed() { if (overlay instanceof SignInScreen) { super.onBackPressed(); return; } if (!stack.isEmpty()) pop(); else super.onBackPressed(); }

  // ---- bottom sheet host ----
  FrameLayout sheetHost;
  void showSheet(LinearLayout box) {
    dismissSheet();
    sheetHost = new FrameLayout(this); sheetHost.setBackgroundColor(DT.scrim); sheetHost.setOnClickListener(v -> dismissSheet());
    LinearLayout wrap = U.col(this); wrap.setBackground(V.bgd(this, DT.surface, 24, 0)); wrap.setClickable(true);
    if (!DT.dark) wrap.setElevation(T.dp(this, 8));
    wrap.addView(box);
    FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM); sheetHost.addView(wrap, p);
    sheetHost.setPadding(0, insetTop, 0, 0); shell.addView(sheetHost);
  }
  void dismissSheet() { if (sheetHost != null) { shell.removeView(sheetHost); sheetHost = null; } }

  // ---- file picking shared by upload and screenshots ----
  DScreen pickerTarget; boolean pickerMany;
  void pick(String mime, DScreen target) { pick(mime, target, false); }
  void pickMulti(String mime, DScreen target) { pick(mime, target, true); }
  void pick(String mime, DScreen target, boolean many) {
    pickerTarget = target; pickerMany = many;
    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT); i.addCategory(Intent.CATEGORY_OPENABLE); i.setType(mime);
    if (many) i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
    try { startActivityForResult(i, ACT_PICK); } catch (Throwable t) { Toast.makeText(this, "لا يوجد تطبيق لاختيار الملفات", Toast.LENGTH_SHORT).show(); }
  }
  @Override protected void onActivityResult(int req, int res, Intent data) {
    super.onActivityResult(req, res, data);
    if (req == ACT_PICK && res == RESULT_OK && data != null && pickerTarget != null) {
      if (pickerMany) {
        java.util.List<Uri> uris = new java.util.ArrayList<>();
        android.content.ClipData cd = data.getClipData();
        if (cd != null) for (int i = 0; i < cd.getItemCount(); i++) uris.add(cd.getItemAt(i).getUri());
        else if (data.getData() != null) uris.add(data.getData());
        pickerTarget.onPickedMany(uris);
        return;
      }
      Uri u = data.getData(); String name = "file"; long size = 0;
      try (android.database.Cursor c = getContentResolver().query(u, null, null, null, null)) {
        if (c != null && c.moveToFirst()) { int ni = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME), si = c.getColumnIndex(android.provider.OpenableColumns.SIZE); if (ni >= 0) name = c.getString(ni); if (si >= 0) size = c.getLong(si); }
      } catch (Throwable t) { }
      pickerTarget.onPicked(u, name, size);
    }
  }
}
