package online.mangoad.mangopdf;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;

import java.io.File;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Shared plumbing: theme, right-to-left layout, window insets, background jobs and the save flow. */
public abstract class BaseActivity extends Activity {
  public static final ExecutorService POOL = Executors.newFixedThreadPool(2);
  protected int padTop, padBot;
  protected File pendingSave;
  protected String pendingName;
  protected Runnable afterSave;
  protected int pendingTool;
  /** A second document, picture or attachment chosen for a two-file tool. */
  public File otherFile;
  public String otherName;
  public File imageFile;
  public File anyFile;
  public String anyName;
  public Runnable afterOther;
  /** Feature waiting for a document to be picked. */
  protected int pendingFeat;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    Theme.apply(this);
    Theme.rtl(this);
    overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
  }

  @Override public void finish() {
    super.finish();
    overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
  }

  /** Width classes: phone, large phone / small tablet, tablet or unfolded foldable. */
  protected int widthDp() { return getResources().getConfiguration().screenWidthDp; }
  protected int columns() { int w = widthDp(); return w >= 840 ? 4 : w >= 560 ? 3 : 2; }

  /** Keeps reading columns a comfortable width on wide screens and centred, never stretched edge to edge. */
  protected void adaptWidth(View content) {
    android.view.ViewGroup.LayoutParams lp = content.getLayoutParams();
    if (!(lp instanceof FrameLayout.LayoutParams)) return;
    FrameLayout.LayoutParams f = (FrameLayout.LayoutParams) lp;
    int max = Theme.dp(this, 820);
    int screen = getResources().getDisplayMetrics().widthPixels;
    f.width = screen > max ? max : -1;
    f.gravity = android.view.Gravity.CENTER_HORIZONTAL;
    content.setLayoutParams(f);
  }

  @Override public void onConfigurationChanged(android.content.res.Configuration c) {
    super.onConfigurationChanged(c);
    onResized();
  }

  /** Called after a rotation, fold, unfold or window resize. The activity is not recreated. */
  protected void onResized() { }

  protected void watchInsets(View v) {
    v.setOnApplyWindowInsetsListener((x, in) -> {
      padTop = in.getSystemWindowInsetTop();
      padBot = in.getSystemWindowInsetBottom();
      onInsets(padTop, padBot);
      return in;
    });
    v.requestApplyInsets();
  }

  protected void onInsets(int top, int bottom) { }

  /** The document the current screen is showing, if any; tools use it instead of asking for a file. */
  protected File sourceFile() { return null; }
  protected String sourceName() { return null; }
  protected int sourcePage() { return 0; }

  /** Entry point for every tool card: run it on the open document, or ask for one first. */
  public void startTool(int tool) {
    pendingTool = tool;
    if (tool == Tool.IMG2PDF) { Files.pickImages(this, Files.PICK_IMAGES); return; }
    if (tool == Tool.MERGE) { Files.pickMany(this, Files.MERGE_PICK); return; }
    File f = sourceFile();
    if (f != null && f.exists()) { Tools.run(this, tool, f, sourceName(), sourcePage()); return; }
    Files.pick(this, Files.OPEN_TOOL);
  }

  /** Runs a job off the UI thread behind a blocking overlay, then delivers the result on the UI thread. */
  protected interface Done { void ok(Object v); void fail(String msg); }

  protected Runnable job(String msg, Callable<Object> work, Done done) {
    Runnable close = msg == null ? null : Ui.busy(this, msg);
    POOL.execute(() -> {
      Object out = null;
      String err = null;
      try { out = work.call(); }
      catch (Throwable t) { err = t.getMessage() == null ? "حدث خطأ" : t.getMessage(); }
      final Object o = out;
      final String e = err;
      runOnUiThread(() -> {
        if (close != null) close.run();
        if (e != null) { if (done != null) done.fail(e); else Ui.toast(this, e); }
        else if (done != null) done.ok(o);
      });
    });
    return close;
  }

  protected void job(String msg, Callable<Object> work, Runnable ok) {
    job(msg, work, new Done() {
      @Override public void ok(Object v) { ok.run(); }
      @Override public void fail(String m) { error(m); }
    });
  }

  protected void error(String m) {
    Ui.toast(this, m == null || m.isEmpty() ? "حدث خطأ غير متوقع" : m);
  }

  /** Sends a finished file through the system save picker. */
  protected void saveAs(File tmp, String name, Runnable after) {
    pendingSave = tmp;
    pendingName = name;
    afterSave = after;
    Files.saveAs(this, tmp, name, Files.SAVE);
  }

  @Override protected void onActivityResult(int req, int res, Intent data) {
    super.onActivityResult(req, res, data);
    if (req == Files.OPEN_TOOL) {
      if (res != RESULT_OK || data == null || data.getData() == null) return;
      final Uri u = data.getData();
      Files.keepAccess(this, data);
      final int tool = pendingTool;
      final String nm = Files.name(this, u);
      job("جارٍ فتح الملف…", () -> Files.cache(BaseActivity.this, u), new Done() {
        @Override public void ok(Object v) {
          File f = (File) v;
          if (pendingFeat != 0) {
            Feat feat = Feat.by(pendingFeat);
            pendingFeat = 0;
            if (feat != null) { FeatUI.open(BaseActivity.this, feat, f, nm, 0); return; }
          }
          Tools.run(BaseActivity.this, tool, f, nm, 0);
        }
        @Override public void fail(String m) { error(m); }
      });
      return;
    }
    if (req == Files.OPEN_OTHER || req == Files.OPEN_IMG || req == Files.OPEN_ANY) {
      if (res != RESULT_OK || data == null || data.getData() == null) return;
      final Uri u = data.getData();
      Files.keepAccess(this, data);
      final int code = req;
      final String nm = Files.name(this, u);
      job("جارٍ تجهيز الملف…", () -> code == Files.OPEN_OTHER ? Files.cache(this, u) : Files.cacheAny(this, u, nm), new Done() {
        @Override public void ok(Object v) {
          if (code == Files.OPEN_OTHER) { otherFile = (File) v; otherName = nm; }
          else if (code == Files.OPEN_IMG) { imageFile = (File) v; }
          else { anyFile = (File) v; anyName = nm; }
          if (afterOther != null) afterOther.run();
        }
        @Override public void fail(String m) { error(m); }
      });
      return;
    }
    if (req == Files.PICK_IMAGES) {
      if (res != RESULT_OK || data == null) return;
      final java.util.List<Uri> imgs = new java.util.ArrayList<>();
      if (data.getClipData() != null) {
        for (int i = 0; i < data.getClipData().getItemCount(); i++) imgs.add(data.getClipData().getItemAt(i).getUri());
      } else if (data.getData() != null) imgs.add(data.getData());
      if (imgs.isEmpty()) return;
      Files.keepAccess(this, data);
      job("جارٍ تجهيز الصور…", () -> {
        java.util.List<File> fs = new java.util.ArrayList<>();
        for (Uri u : imgs) fs.add(Files.cacheAny(BaseActivity.this, u, Files.name(BaseActivity.this, u)));
        return fs;
      }, new Done() {
        @SuppressWarnings("unchecked")
        @Override public void ok(Object v) { Tools.imagesToPdf(BaseActivity.this, (java.util.List<File>) v); }
        @Override public void fail(String m) { error(m); }
      });
      return;
    }
    if (req == Files.MERGE_PICK) {
      if (res != RESULT_OK || data == null) return;
      final java.util.List<Uri> uris = new java.util.ArrayList<>();
      if (data.getClipData() != null) {
        for (int i = 0; i < data.getClipData().getItemCount(); i++) uris.add(data.getClipData().getItemAt(i).getUri());
      } else if (data.getData() != null) uris.add(data.getData());
      if (uris.isEmpty()) return;
      job("جارٍ تجهيز الملفات…", () -> {
        java.util.List<File> fs = new java.util.ArrayList<>();
        for (Uri u : uris) fs.add(Files.cache(BaseActivity.this, u));
        return fs;
      }, new Done() {
        @SuppressWarnings("unchecked")
        @Override public void ok(Object v) { Tools.merge(BaseActivity.this, (java.util.List<File>) v, uris); }
        @Override public void fail(String m) { error(m); }
      });
      return;
    }
    if (req == Files.SAVE) {
      if (res != RESULT_OK || data == null || data.getData() == null) { Ui.toast(this, "أُلغي الحفظ"); return; }
      File tmp = pendingSave;
      Uri dest = data.getData();
      Runnable after = afterSave;
      if (tmp == null || !tmp.exists()) { error("الملف المؤقت غير موجود"); return; }
      job("جارٍ الحفظ…", () -> { Files.write(getContentResolver(), dest, tmp); return tmp.getAbsolutePath(); }, () -> {
        Ui.toast(this, "تم حفظ الملف");
        if (after != null) after.run();
      });
    }
  }

  protected FrameLayout frame() {
    FrameLayout f = new FrameLayout(this);
    f.setBackgroundColor(Theme.bg);
    return f;
  }
}
