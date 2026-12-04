package online.mangoad.mangopdf;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.pdf.PdfRenderer;
import android.util.LruCache;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.VelocityTracker;
import android.view.View;
import android.widget.OverScroller;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Continuous page viewer: pages stacked vertically, pinch to zoom, drag to scroll, fling,
 * double tap to zoom. Pages are rasterised lazily and kept in a small memory cache.
 */
public class PdfScroll extends View {

  public interface L {
    void onPage(int index, int count);
    void onTap();
    void onZoom(int percent, boolean settled);
  }

  private PdfRenderer renderer;
  private int count;
  private float[] pw = new float[0], ph = new float[0];
  private float[] top = new float[0], left = new float[0];
  private boolean spread, auto, book;
  private float autoSpeed = 60;
  private long autoLast;
  private float zoom = 1f, fit = 1f, scale = 1f;
  private float offX, offY, contentW, contentH;
  private int vw, vh;
  private boolean night;
  private int gap, pad;

  private final LruCache<Integer, Bitmap> cache = new LruCache<Integer, Bitmap>(40 * 1024) {
    @Override protected int sizeOf(Integer k, Bitmap b) { return Math.max(1, b.getByteCount() / 1024); }
  };
  private final Set<Integer> pending = new HashSet<>();
  private final ExecutorService pool = Executors.newSingleThreadExecutor();
  private final Object lock = new Object();

  private final Paint paperPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint bitmapPaint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
  private final Paint hintPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final RectF box = new RectF();
  private final ColorMatrixColorFilter invert = new ColorMatrixColorFilter(new ColorMatrix(new float[]{
      -1, 0, 0, 0, 255,
      0, -1, 0, 0, 255,
      0, 0, -1, 0, 255,
      0, 0, 0, 1, 0}));

  private final ScaleGestureDetector scaleDetector;
  private final GestureDetector tapDetector;
  private final OverScroller fling;
  private VelocityTracker tracker;
  private float lastX, lastY;
  private int activeId = -1;
  private boolean dragging;
  private L listener;
  private int current = 0;
  private Runnable settle;

  public PdfScroll(Context c) {
    super(c);
    setFocusable(true);
    gap = Theme.dp(c, 10);
    pad = Theme.dp(c, 8);
    hintPaint.setColor(Theme.faint);
    hintPaint.setTextSize(Theme.dp(c, 13));
    hintPaint.setTextAlign(Paint.Align.CENTER);
    paperPaint.setColor(Color.WHITE);
    shadowPaint.setColor(0x22000000);
    fling = new OverScroller(c);
    scaleDetector = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
      @Override public boolean onScale(ScaleGestureDetector d) {
        applyZoom(zoom * d.getScaleFactor(), d.getFocusX(), d.getFocusY());
        return true;
      }
      @Override public void onScaleEnd(ScaleGestureDetector d) { queueSettle(); }
    });
    tapDetector = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
      @Override public boolean onSingleTapConfirmed(MotionEvent e) {
        if (book && zoom < 1.3f) {
          float x = e.getX() / Math.max(1, vw);
          // Arabic books turn the other way: the left edge goes forward.
          if (x < 0.25f) { turnPage(1); return true; }
          if (x > 0.75f) { turnPage(-1); return true; }
        }
        if (listener != null) listener.onTap();
        return true;
      }
      @Override public boolean onDoubleTap(MotionEvent e) {
        float target = zoom < 1.6f ? 2.4f : 1f;
        animateZoom(target, e.getX(), e.getY());
        return true;
      }
    });
  }

  public void setListener(L l) { listener = l; }

  public void setDocument(PdfRenderer r) {
    synchronized (lock) {
      renderer = r;
      count = r == null ? 0 : r.getPageCount();
      pw = new float[count];
      ph = new float[count];
      for (int i = 0; i < count; i++) {
        PdfRenderer.Page p = r.openPage(i);
        pw[i] = p.getWidth();
        ph[i] = p.getHeight();
        p.close();
      }
    }
    zoom = 1f;
    cache.evictAll();
    reflow();
    scrollToPage(0);
    if (listener != null && count > 0) listener.onPage(0, count);
  }

  /** Test hook: draw supplied page images instead of rasterising a document. */
  public void setPreview(float[] widths, float[] heights, Bitmap[] pages) {
    count = widths.length;
    int loaded = 0;
    for (Bitmap b : pages) if (b != null) loaded++;
    android.util.Log.i("MangoPDF", "preview pages=" + count + " bitmaps=" + loaded);
    pw = widths; ph = heights;
    for (int i = 0; i < count; i++) if (pages[i] != null) cache.put(i, pages[i]);
    reflow();
    if (listener != null && count > 0) listener.onPage(0, count);
  }

  public int pageCount() { return count; }
  public int currentPage() { return current; }
  public float[] size(int i) { return new float[]{pw[i], ph[i]}; }

  public void setNight(boolean on) {
    night = on;
    paperPaint.setColor(on ? 0xFF101010 : Color.WHITE);
    bitmapPaint.setColorFilter(on ? invert : null);
    hintPaint.setColor(on ? 0xFF7C7268 : Theme.faint);
    invalidate();
  }

  @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
    super.onSizeChanged(w, h, ow, oh);
    vw = w; vh = h;
    reflow();
  }

  private void reflow() {
    if (count == 0) { contentW = contentH = 0; return; }
    float maxPt = 1;
    for (int i = 0; i < count; i++) maxPt = Math.max(maxPt, pw[i]);
    fit = (vw - pad * 2 - (spread ? gap : 0)) / (maxPt * (spread ? 2 : 1));
    scale = fit * zoom;
    top = new float[count];
    left = new float[count];
    contentW = 0;
    float y = pad + getPaddingTop();
    int i = 0;
    while (i < count) {
      int b = spread && i + 1 < count ? i + 1 : -1;
      float rowW = pw[i] * scale + (b >= 0 ? gap + pw[b] * scale : 0);
      float rowH = Math.max(ph[i], b >= 0 ? ph[b] : 0) * scale;
      float x = pad + Math.max(0, (vw - pad * 2 - rowW) / 2f);
      top[i] = y; left[i] = x;
      if (b >= 0) { top[b] = y; left[b] = x + pw[i] * scale + gap; }
      contentW = Math.max(contentW, rowW);
      y += rowH + gap;
      i += spread ? 2 : 1;
    }
    contentH = y + pad + getPaddingBottom();
    offX = clamp(offX, 0, Math.max(0, contentW + pad * 2 - vw));
    offY = clamp(offY, 0, Math.max(0, contentH - vh));
    invalidate();
  }

  private static float clamp(float v, float a, float b) { return v < a ? a : (v > b ? b : v); }

  private void applyZoom(float target, float fx, float fy) {
    float z = clamp(target, 0.6f, 8f);
    if (Math.abs(z - zoom) < 0.001f) return;
    float cx = (offX + fx), cy = (offY + fy);
    float ratio = z / zoom;
    zoom = z;
    float oldScale = scale;
    scale = fit * zoom;
    // keep the point under the fingers in place
    offX = cx * (scale / oldScale) - fx;
    offY = cy * (scale / oldScale) - fy;
    reflow();
    if (listener != null) listener.onZoom(Math.round(zoom * 100), false);
    queueSettle();
  }

  private void animateZoom(final float target, final float fx, final float fy) {
    final float from = zoom;
    final long t0 = System.currentTimeMillis();
    post(new Runnable() {
      @Override public void run() {
        float p = Math.min(1f, (System.currentTimeMillis() - t0) / 220f);
        float e = 1 - (1 - p) * (1 - p);
        applyZoom(from + (target - from) * e, fx, fy);
        if (p < 1f) post(this);
        else queueSettle();
      }
    });
  }

  public void zoomTo(final float z) {
    animateZoom(z, vw / 2f, vh / 2f);
  }

  public void fitWidth() { zoomTo(1f); }

  /** Zooms so one whole page is visible at once. */
  public void fitPage() {
    if (count == 0) return;
    float h = Math.max(1, ph[Math.max(0, Math.min(count - 1, current))]);
    float target = (vh - pad * 2 - getPaddingTop() - getPaddingBottom()) / (h * fit);
    zoomTo(Math.max(0.6f, Math.min(8f, target)));
  }

  public void setSpread(boolean on) {
    spread = on;
    cache.evictAll();
    reflow();
    scrollToPage(current);
    invalidate();
  }

  public boolean isSpread() { return spread; }

  /** Book mode: one whole page at a time, tap the edges or swipe to turn with a slide. */
  public void setBook(boolean on) {
    book = on;
    if (on) { if (spread) setSpread(false); post(() -> { fitPage(); snapTo(current); }); }
    else zoomTo(1f);
  }

  public boolean isBook() { return book; }

  private android.animation.ValueAnimator turn;

  private void snapTo(int index) {
    if (count == 0) return;
    final int i = Math.max(0, Math.min(count - 1, index));
    final float ty = clamp(top[i] - pad - getPaddingTop() - Math.max(0, (vh - ph[i] * scale) / 2f - pad), 0, Math.max(0, contentH - vh));
    if (turn != null) turn.cancel();
    final float from = offY;
    turn = android.animation.ValueAnimator.ofFloat(0f, 1f);
    turn.setDuration(Ui.calm(getContext()) ? 0 : 260);
    turn.addUpdateListener(an -> { offY = from + (ty - from) * (float) an.getAnimatedValue(); invalidate(); });
    turn.start();
    if (current != i) { current = i; if (listener != null) listener.onPage(i, count); }
  }

  public void turnPage(int dir) { snapTo(current + dir); }

  /** Scrolls on its own at the given pixels per second. */
  public void setAutoScroll(boolean on, float pxPerSec) {
    auto = on;
    autoSpeed = pxPerSec;
    autoLast = 0;
    removeCallbacks(tick);
    if (on) postOnAnimation(tick);
  }

  public boolean autoScrollOn() { return auto; }

  private final Runnable tick = new Runnable() {
    @Override public void run() {
      if (!auto || count == 0) return;
      long now = System.currentTimeMillis();
      if (autoLast != 0) {
        float dt = Math.min(0.12f, (now - autoLast) / 1000f);
        offY = clamp(offY + autoSpeed * dt, 0, Math.max(0, contentH - vh));
        reportPage();
        invalidate();
      }
      autoLast = now;
      if (offY < Math.max(0, contentH - vh) - 1) postOnAnimation(this);
      else auto = false;
    }
  };

  private void queueSettle() {
    removeCallbacks(settleRunnable);
    postDelayed(settleRunnable, 200);
  }

  private final Runnable settleRunnable = () -> {
    if (listener != null) listener.onZoom(Math.round(zoom * 100), true);
    int keep = current;
    cache.evictAll();
    pending.clear();
    invalidate();
    if (count > 0) scrollToPage(keep);
  };

  public void scrollToPage(int index) {
    if (count == 0) return;
    int i = Math.max(0, Math.min(count - 1, index));
    offY = clamp(top[i] - pad - getPaddingTop(), 0, Math.max(0, contentH - vh));
    invalidate();
    if (current != i) { current = i; if (listener != null) listener.onPage(i, count); }
  }

  @Override protected void onDraw(Canvas c) {
    c.drawColor(night ? 0xFF0B0A09 : Theme.readerBg);
    if (count == 0) return;
    int first = 0, last = count - 1;
    for (int i = 0; i < count; i++) {
      float y = top[i] - offY;
      if (y + ph[i] * scale > 0) { first = i; break; }
    }
    for (int i = first; i < count; i++) {
      float y = top[i] - offY;
      if (y > vh) break;
      float w = pw[i] * scale, h = ph[i] * scale;
      float x = left[i] - offX;
      box.set(x, y, x + w, y + h);
      c.drawRect(x + 1, y + 2, x + w + 1, y + h + 2, shadowPaint);
      c.drawRect(box, paperPaint);
      Bitmap b = cache.get(i);
      if (b != null) c.drawBitmap(b, null, box, bitmapPaint);
      else {
        request(i);
        c.drawText(Arabic.num(i + 1), x + w / 2f, y + h / 2f, hintPaint);
      }
    }
    last = first;
  }

  private void request(final int i) {
    synchronized (pending) {
      if (pending.contains(i) || cache.get(i) != null || renderer == null) return;
      pending.add(i);
    }
    final float targetScale = Math.min(scale, 3.2f);
    pool.execute(() -> {
      Bitmap out = null;
      try {
        synchronized (lock) {
          if (renderer == null) return;
          PdfRenderer.Page p = renderer.openPage(i);
          try {
            int w = Math.max(1, Math.round(p.getWidth() * targetScale));
            int h = Math.max(1, Math.round(p.getHeight() * targetScale));
            float cap = 2600f / Math.max(w, h);
            if (cap < 1) { w = Math.round(w * cap); h = Math.round(h * cap); }
            out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            out.eraseColor(Color.WHITE);
            p.render(out, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
          } finally { p.close(); }
        }
      } catch (Throwable t) { out = null; }
      final Bitmap b = out;
      post(() -> {
        synchronized (pending) { pending.remove(i); }
        if (b != null) { cache.put(i, b); invalidate(); }
      });
    });
  }

  @Override public boolean onTouchEvent(MotionEvent e) {
    if (count == 0) return false;
    scaleDetector.onTouchEvent(e);
    tapDetector.onTouchEvent(e);
    if (tracker == null) tracker = VelocityTracker.obtain();
    tracker.addMovement(e);
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        fling.abortAnimation();
        activeId = e.getPointerId(0);
        lastX = e.getX(); lastY = e.getY();
        dragging = true;
        break;
      case MotionEvent.ACTION_POINTER_DOWN:
        dragging = false;
        break;
      case MotionEvent.ACTION_MOVE:
        if (e.getPointerCount() == 1 && !scaleDetector.isInProgress()) {
          int idx = e.findPointerIndex(activeId);
          if (idx >= 0) {
            float x = e.getX(idx), y = e.getY(idx);
            float dx = x - lastX, dy = y - lastY;
            lastX = x; lastY = y;
            if (Math.abs(dx) > 1 || Math.abs(dy) > 1) {
              offX = clamp(offX - dx, 0, Math.max(0, contentW + pad * 2 - vw));
              offY = clamp(offY - dy, 0, Math.max(0, contentH - vh));
              invalidate();
              reportPage();
            }
          }
        }
        break;
      case MotionEvent.ACTION_POINTER_UP:
      case MotionEvent.ACTION_UP:
      case MotionEvent.ACTION_CANCEL:
        if (dragging && e.getPointerCount() <= 2) {
          tracker.computeCurrentVelocity(1000);
          int vy = (int) -tracker.getYVelocity(activeId);
          int vx = (int) -tracker.getXVelocity(activeId);
          if (book && zoom < 1.3f) {
            int next = current;
            if (vy > 700) next = current + 1; else if (vy < -700) next = current - 1;
            else { float mid = offY + vh / 2f; for (int i = 0; i < count; i++) if (top[i] <= mid) next = i; }
            snapTo(next);
            dragging = false; activeId = -1;
            return true;
          }
          fling.fling((int) offX, (int) offY, vx, vy, 0, Math.max(0, (int) (contentW + pad * 2 - vw)), 0, Math.max(0, (int) (contentH - vh)));
          postInvalidateOnAnimation();
        }
        dragging = false;
        activeId = -1;
        break;
    }
    return true;
  }

  @Override public void computeScroll() {
    if (fling.computeScrollOffset()) {
      offX = fling.getCurrX();
      offY = fling.getCurrY();
      invalidate();
      reportPage();
      postInvalidateOnAnimation();
    }
  }

  private void reportPage() {
    if (count == 0) return;
    float mid = offY + vh / 2f;
    int best = 0;
    for (int i = 0; i < count; i++) if (top[i] <= mid) best = i;
    if (best != current) { current = best; if (listener != null) listener.onPage(best, count); }
  }

  public void close() {
    synchronized (lock) {
      try { if (renderer != null) renderer.close(); } catch (Throwable t) { }
      renderer = null;
    }
    cache.evictAll();
    pool.shutdownNow();
  }
}
