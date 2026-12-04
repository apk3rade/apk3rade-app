package online.mangoad.mangopdf;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import java.io.File;
import java.io.FileOutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Page thumbnails: memory cache, disk cache, one background thread. */
public final class Thumbs {
  private static final LruCache<String, Bitmap> mem = new LruCache<String, Bitmap>(12 * 1024 * 1024) {
    @Override protected int sizeOf(String k, Bitmap b) { return Math.max(1, b.getByteCount()); }
  };
  private static final ExecutorService pool = Executors.newSingleThreadExecutor();
  private static final Handler ui = new Handler(Looper.getMainLooper());

  /** Weak phones keep a small thumbnail memory cache. */
  public static void light(Context c) { if (Ui.lowRam(c)) mem.trimToSize(4 * 1024 * 1024); }

  static File file(Context c, String id, int page, int w) {
    return new File(Files.thumbs(c), id + "-" + page + "-" + w + ".png");
  }

  public static Bitmap cached(Context c, String id, int page, int w) {
    String key = id + ":" + page + ":" + w;
    Bitmap b = mem.get(key);
    if (b != null) return b;
    File f = file(c, id, page, w);
    if (f.exists()) {
      Bitmap d = BitmapFactory.decodeFile(f.getAbsolutePath());
      if (d != null) { mem.put(key, d); return d; }
    }
    return null;
  }

  public static void load(ImageView v, Context c, File pdf, String id, int page, int wPx) {
    v.setImageDrawable(null);
    Bitmap b = cached(c, id, page, wPx);
    if (b != null) { v.setImageBitmap(b); return; }
    v.setTag(id + ":" + page);
    GradientDrawable ph = new GradientDrawable();
    ph.setColor(Theme.dark ? 0xFF221E1A : 0xFFEFE9E0);
    ph.setCornerRadius(Theme.dp(c, 6));
    v.setBackground(ph);
    pool.execute(() -> {
      Bitmap out = null;
      try {
        File f = file(c, id, page, wPx);
        if (f.exists()) out = BitmapFactory.decodeFile(f.getAbsolutePath());
        if (out == null) {
          out = Render.page(pdf, page, wPx);
          try (FileOutputStream o = new FileOutputStream(f)) { out.compress(Bitmap.CompressFormat.PNG, 92, o); }
        }
      } catch (Throwable t) { out = null; }
      final Bitmap bmp = out;
      if (bmp == null) return;
      mem.put(id + ":" + page + ":" + wPx, bmp);
      ui.post(() -> { if ((id + ":" + page).equals(v.getTag())) { v.setBackground(null); v.setImageBitmap(bmp); } });
    });
  }

  public static void drop(Context c, String id) {
    File[] l = Files.thumbs(c).listFiles();
    if (l == null) return;
    for (File f : l) if (f.getName().startsWith(id + "-")) f.delete();
  }
}
