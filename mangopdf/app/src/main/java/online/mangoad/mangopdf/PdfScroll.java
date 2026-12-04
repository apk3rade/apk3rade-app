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

  // pen: when penType >= 0 one finger draws instead of scrolling
  private int penType = -1, penColor = Annots.COLORS[0];
  private java.util.List<Annots.Mark> marks = new java.util.ArrayList<>();
  private Annots.Mark live;
  private int livePage = -1;
  private Runnable onMarks;
  private final Paint penPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final android.graphics.Path penPath = new android.graphics.Path();
  private float panX, panY;

  public void setMarks(java.util.List<Annots.Mark> m, Runnable changed) { marks = m; onMarks = changed; invalidate(); }
  public java.util.List<Annots.Mark> marks() { return marks; }
  public void setPen(int type, int color) { penType = type; penColor = color; live = null; invalidate(); }
  public boolean penOn() { return penType >= 0; }

  public void undoMark() {
    if (!marks.isEmpty()) { marks.remove(marks.size() - 1); invalidate(); if (onMarks != null) onMarks.run(); }
  }

  private void drawMark(Canvas c, Annots.Mark m, int i, float x, float y, float w, float h) {
    if (m.pts.length < 4 && m != live) return;
    penPath.reset();
    for (int k = 0; k + 1 < m.pts.length; k += 2) {
      float px = x + m.pts[k] * w, py = y + m.pts[k + 1] * h;
      if (k == 0) { penPath.moveTo(px, py); penPath.lineTo(px + 0.1f, py); } else penPath.lineTo(px, py);
    }
    penPaint.setStyle(Paint.Style.STROKE);
    penPaint.setStrokeCap(Paint.Cap.ROUND);
    penPaint.setStrokeJoin(Paint.Join.ROUND);
    penPaint.setColor(m.color);
    penPaint.setAlpha(Annots.alpha(m.type));
    penPaint.setStrokeWidth(Math.max(2f, Annots.width(m.type) * h));
    c.drawPath(penPath, penPaint);
  }

  /** Returns true when the event belonged to the pen. */
  private boolean penTouch(MotionEvent e) {
    scaleDetector.onTouchEvent(e);
    int act = e.getActionMasked();
    if (act == MotionEvent.ACTION_POINTER_DOWN) {
      live = null; livePage = -1;
      panX = (e.getX(0) + e.getX(1)) / 2f; panY = (e.getY(0) + e.getY(1)) / 2f;
      invalidate();
      return true;
    }
    if (e.getPointerCount() >= 2) {
      if (act == MotionEvent.ACTION_MOVE && !scaleDetector.isInProgress()) {
        float cx = (e.getX(0) + e.getX(1)) / 2f, cy = (e.getY(0) + e.getY(1)) / 2f;
        offX = clamp(offX - (cx - panX), 0, Math.max(0, contentW + pad * 2 - vw));
        offY = clamp(offY - (cy - panY), 0, Math.max(0, contentH - vh));
        panX = cx; panY = cy;
        invalidate();
        reportPage();
      }
      return true;
    }
    float x = e.getX(), y = e.getY();
    switch (act) {
      case MotionEvent.ACTION_DOWN: {
        livePage = -1;
        for (int i = 0; i < count; i++) {
          float px = left[i] - offX, py = top[i] - offY;
          if (x >= px && x <= px + pw[i] * scale && y >= py && y <= py + ph[i] * scale) { livePage = i; break; }
        }
        if (livePage < 0) return true;
        live = new Annots.Mark();
        live.page = livePage; live.type = penType; live.color = penColor;
        addPoint(x, y);
        invalidate();
        return true;
      }
      case MotionEvent.ACTION_MOVE:
        if (live != null) { addPoint(x, y); invalidate(); }
        return true;
      case MotionEvent.ACTION_UP:
        if (live != null) {
          addPoint(x, y);
          live.pts = Annots.shape(live.type, live.pts);
          if (live.pts.length >= 4 || live.type == Annots.PEN) { marks.add(live); if (onMarks != null) onMarks.run(); }
          live = null; livePage = -1;
          invalidate();
        }
        return true;
      case MotionEvent.ACTION_CANCEL:
        live = null; livePage = -1; invalidate();
        return true;
      default: return true;
    }
  }

  private void addPoint(float x, float y) {
    int i = livePage;
    float u = (x - (left[i] - offX)) / (pw[i] * scale), v = (y - (top[i] - offY)) / (ph[i] * scale);
    u = clamp(u, 0f, 1f); v = clamp(v, 0f, 1f);
    float[] n = java.util.Arrays.copyOf(live.pts, live.pts.length + 2);
    n[n.length - 2] = u; n[n.length - 1] = v;
    live.pts = n;
  }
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
  private float lastX, lastY, downX, pinchX, pinchY;
  private boolean flipDrag;
  private int dragDir;
  private final int slop;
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
    slop = android.view.ViewConfiguration.get(c).getScaledTouchSlop();
    scaleDetector = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
      @Override public boolean onScaleBegin(ScaleGestureDetector d) { pinchX = d.getFocusX(); pinchY = d.getFocusY(); return true; }
      @Override public boolean onScale(ScaleGestureDetector d) {
        applyZoom(zoom * d.getScaleFactor(), d.getFocusX(), d.getFocusY());
        // the content follows the fingers' centre while pinching, so zoom and pan happen together
        float fx = d.getFocusX(), fy = d.getFocusY();
        offX = clamp(offX - (fx - pinchX), 0, Math.max(0, contentW + pad * 2 - vw));
        offY = clamp(offY - (fy - pinchY), 0, Math.max(0, contentH - vh));
        pinchX = fx; pinchY = fy;
        invalidate();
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
    if (Ui.lowRam(getContext())) cache.trimToSize(12 * 1024);   // weak phones keep few rendered pages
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
    final int keep = current;
    if (book) { layoutBook(); return; }
    reflow();
    if (count > 0 && ow > 0 && oh > 0) scrollToPage(keep);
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
    float extraTop = 0;
    if (book) {
      float maxH = 1;
      for (int q = 0; q < count; q++) maxH = Math.max(maxH, ph[q] * scale);
      extraTop = Math.max(0, (vh - getPaddingTop() - getPaddingBottom() - maxH) / 2f - pad);
    }
    float y = pad + getPaddingTop() + extraTop;
    int i = 0;
    while (i < count) {
      int b = spread && i + 1 < count ? i + 1 : -1;
      float rowW = pw[i] * scale + (b >= 0 ? gap + pw[b] * scale : 0);
      float rowH = Math.max(ph[i], b >= 0 ? ph[b] : 0) * scale;
      float x = pad + Math.max(0, (vw - pad * 2 - rowW) / 2f);
      top[i] = y; left[i] = x;
      if (b >= 0) {
        top[b] = y; left[b] = x + pw[i] * scale + gap;
        if (book) { left[b] = x; left[i] = x + pw[b] * scale + gap; } // Arabic book: first page on the right
      }
      contentW = Math.max(contentW, rowW);
      y += rowH + gap;
      i += spread ? 2 : 1;
    }
    contentH = y + pad + getPaddingBottom() + extraTop;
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

  /** Book mode: one page (or an open spread) at a time, turned with a flip. */
  public void setBook(boolean on) {
    book = on;
    if (on) layoutBook(); else { if (spread) setSpread(false); zoomTo(1f); }
  }

  public boolean isBook() { return book; }

  /** Wide screens (landscape, tablet, unfolded foldable) show two pages side by side. */
  private void layoutBook() {
    if (count == 0 || vw == 0) return;
    boolean wide = vw > vh * 1.15f;
    if (spread != wide) { spread = wide; cache.evictAll(); pending.clear(); }
    reflow();
    float h = Math.max(1, ph[Math.max(0, Math.min(count - 1, current))]);
    float hfit = (vh - pad * 2 - getPaddingTop() - getPaddingBottom()) / (h * fit);
    zoom = Math.max(0.3f, Math.min(1f, hfit));
    scale = fit * zoom;
    reflow();
    snapTo(current, false);
    if (listener != null) listener.onZoom(Math.round(zoom * 100), true);
  }

  private android.animation.ValueAnimator turn;
  private int flipFrom = -1, flipTo = -1;
  private float flipT;

  private float bookTy(int i) {
    final float avail = vh - getPaddingTop() - getPaddingBottom();
    return clamp(top[i] - getPaddingTop() - Math.max(pad, (avail - ph[i] * scale) / 2f), 0, Math.max(0, contentH - vh));
  }

  /** The page the finger is turning toward: drawn underneath while the leaf lifts. */
  private int shownPage() { return flipTo >= 0 ? flipTo : current; }

  /** Book mode follows the finger: the leaf folds in step with the drag, then settles or springs back. */
  private void bookDrag(float dragX) {
    if (!flipDrag && Math.abs(dragX) < slop * 1.5f) return;
    int stp = spread ? 2 : 1;
    int dir = dragX > 0 ? 1 : -1;     // Arabic book: drag right = next page
    int target = current + dir * stp;
    if (spread) target &= ~1;
    if (target < 0 || target >= count) {
      if (flipDrag) { flipFrom = flipTo = -1; flipDrag = false; invalidate(); }
      return;
    }
    if (!flipDrag || dir != dragDir) {
      if (turn != null) turn.cancel();
      flipFrom = current; flipTo = target; flipDrag = true; dragDir = dir;
      offY = bookTy(target);
    }
    float w = Math.max(1f, pw[current] * scale);
    flipT = Math.min(1f, Math.abs(dragX) / w);
    invalidate();
  }

  private void finishFlip(boolean commit) {
    if (!flipDrag) return;
    flipDrag = false;
    final int to = flipTo;
    if (commit) { current = to; if (listener != null) listener.onPage(to, count); }
    if (!forceAnim && Ui.calm(getContext())) { flipFrom = flipTo = -1; invalidate(); return; }
    float start = flipT, end = commit ? 1f : 0f;
    turn = android.animation.ValueAnimator.ofFloat(start, end);
    turn.setDuration(Math.round(110 + 260 * Math.abs(end - start)));
    turn.setInterpolator(new android.view.animation.DecelerateInterpolator(1.4f));
    turn.addUpdateListener(an -> { flipT = (float) an.getAnimatedValue(); invalidate(); });
    turn.addListener(new android.animation.AnimatorListenerAdapter() {
      @Override public void onAnimationEnd(android.animation.Animator a) { if (!flipDrag) { flipFrom = flipTo = -1; invalidate(); } }
    });
    turn.start();
  }

  private void snapTo(int index) { snapTo(index, true); }

  private void snapTo(int index, boolean animate) {
    if (count == 0) return;
    int i = Math.max(0, Math.min(count - 1, index));
    if (spread && book) i &= ~1;
    final float ty = bookTy(i);
    if (turn != null) turn.cancel();
    final int from = current;
    if (animate && book && i != from && (forceAnim || !Ui.calm(getContext()))) {
      flipFrom = from; flipTo = i; flipT = 0;
      offY = ty;
      turn = android.animation.ValueAnimator.ofFloat(0f, 1f);
      turn.setDuration(420);
      turn.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
      turn.addUpdateListener(an -> { flipT = (float) an.getAnimatedValue(); invalidate(); });
      turn.addListener(new android.animation.AnimatorListenerAdapter() {
        @Override public void onAnimationEnd(android.animation.Animator a) { flipFrom = flipTo = -1; invalidate(); }
      });
      turn.start();
    } else {
      flipFrom = flipTo = -1;
      offY = ty;
      invalidate();
    }
    if (current != i) { current = i; if (listener != null) listener.onPage(i, count); }
  }

  /** Test hook: hold a page turn at a given point so it can be looked at. */
  public void freezeFlip(float t) { if (turn != null) { turn.removeAllListeners(); turn.cancel(); } flipT = t; invalidate(); }

  public static boolean forceAnim;

  public void setCurrentForTest(int i) { current = i; }

  public void goTo(int i) { if (book) snapTo(i); else scrollToPage(i); }

  public void turnPage(int dir) { snapTo(current + dir * (spread && book ? 2 : 1)); }

  private final Paint flipPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

  private void drawPageAt(Canvas c, int p, RectF r) {
    if (p < 0 || p >= count) return;
    c.drawRect(r, paperPaint);
    Bitmap b = cache.get(p);
    if (b != null) c.drawBitmap(b, null, r, bitmapPaint); else request(p);
  }

  /** The page that is turning: it folds toward the spine, with a shadow on the page below. */
  private void drawFlip(Canvas c) {
    if (flipFrom < 0 || flipTo < 0) return;
    boolean forward = flipTo > flipFrom;
    int moving = forward ? flipFrom : flipTo;     // right-hand page of its row
    int under = forward ? flipTo : flipFrom;
    float s = forward ? 1f - flipT : flipT;       // 1 = flat, 0 = edge on
    int tgt = flipTo;
    float ty = top[tgt] - offY;
    if (!forward) {
      // the page we came from stays underneath while the earlier one unfolds over it
      drawPageAt(c, under, new RectF(left[tgt] - offX, ty, left[tgt] - offX + pw[under] * scale, ty + ph[under] * scale));
      if (spread && under + 1 < count) {
        int u2 = under + 1;
        drawPageAt(c, u2, new RectF(left[tgt + 1 < count ? tgt + 1 : tgt] - offX, ty,
            left[tgt + 1 < count ? tgt + 1 : tgt] - offX + pw[u2] * scale, ty + ph[u2] * scale));
      }
    }
    float w = pw[moving] * scale, h = ph[moving] * scale;
    float spineX = spread ? left[tgt] - offX : left[tgt] - offX + w;
    float x0, x1;
    if (spread) { x0 = spineX; x1 = spineX + w * s; }
    else { x1 = spineX; x0 = spineX - w * s; }
    RectF r = new RectF(Math.min(x0, x1), ty, Math.max(x0, x1), ty + h);
    // shadow cast on what is underneath
    float sh = Math.max(6f, w * 0.10f * (1f - Math.abs(0.5f - flipT) * 2f + 0.15f));
    android.graphics.LinearGradient lg = new android.graphics.LinearGradient(
        spread ? r.right : r.left - sh, 0, spread ? r.right + sh : r.left, 0,
        spread ? 0x55000000 : 0x00000000, spread ? 0x00000000 : 0x55000000, android.graphics.Shader.TileMode.CLAMP);
    flipPaint.setShader(lg);
    c.drawRect(spread ? r.right : r.left - sh, ty, spread ? r.right + sh : r.left, ty + h, flipPaint);
    flipPaint.setShader(null);
    if (r.width() > 1) {
      drawPageAt(c, moving, r);
      // the page curves away from the light as it turns
      android.graphics.LinearGradient g2 = new android.graphics.LinearGradient(r.left, 0, r.right, 0,
          spread ? 0x00000000 : 0x66000000, spread ? 0x66000000 : 0x00000000, android.graphics.Shader.TileMode.CLAMP);
      flipPaint.setShader(g2);
      flipPaint.setAlpha(Math.round(255 * (1f - s) * 0.9f + 40));
      c.drawRect(r, flipPaint);
      flipPaint.setShader(null);
      flipPaint.setAlpha(255);
    }
  }

  /** Page edges stacked behind each page, and the soft shade where pages meet the spine. */
  private void drawBookEdges(Canvas c, float x, float y, float w, float h, boolean spineOnRight) {
    flipPaint.setShader(null);
    flipPaint.setStyle(Paint.Style.FILL);
    for (int k = 3; k >= 1; k--) {
      flipPaint.setColor(k % 2 == 0 ? 0xFFD9D2C8 : 0xFFE9E3DA);
      float off = k * 2.2f;
      c.drawRect(spineOnRight ? x - off : x + w, y + off, spineOnRight ? x : x + w + off, y + h + off, flipPaint);
    }
    float sw = Math.max(10f, w * 0.045f);
    android.graphics.LinearGradient g = spineOnRight
        ? new android.graphics.LinearGradient(x + w - sw, 0, x + w, 0, 0x00000000, 0x33000000, android.graphics.Shader.TileMode.CLAMP)
        : new android.graphics.LinearGradient(x, 0, x + sw, 0, 0x33000000, 0x00000000, android.graphics.Shader.TileMode.CLAMP);
    flipPaint.setShader(g);
    c.drawRect(spineOnRight ? x + w - sw : x, y, spineOnRight ? x + w : x + sw, y + h, flipPaint);
    flipPaint.setShader(null);
  }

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
      int cur = shownPage();
      if (book && !(i == cur || (spread && (i ^ 1) == cur))) continue;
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
      if (book && !spread) drawBookEdges(c, x, y, w, h, true);
      else if (book && spread && (i & 1) == 0) drawBookEdges(c, x, y, w, h, false);
      else if (book && spread) drawBookEdges(c, x, y, w, h, true);
      for (Annots.Mark m : marks) if (m.page == i) drawMark(c, m, i, x, y, w, h);
      if (live != null && live.page == i) {
        if (live.type == Annots.PEN) drawMark(c, live, i, x, y, w, h);
        else {
          Annots.Mark s = new Annots.Mark();
          s.page = i; s.type = live.type; s.color = live.color; s.pts = Annots.shape(live.type, live.pts);
          drawMark(c, s, i, x, y, w, h);
        }
      }
    }
    last = first;
    drawFlip(c);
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
    if (penType >= 0) return penTouch(e);
    scaleDetector.onTouchEvent(e);
    tapDetector.onTouchEvent(e);
    if (tracker == null) tracker = VelocityTracker.obtain();
    tracker.addMovement(e);
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        fling.abortAnimation();
        activeId = e.getPointerId(0);
        lastX = e.getX(); lastY = e.getY(); downX = lastX;
        dragging = true;
        break;
      case MotionEvent.ACTION_POINTER_DOWN:
        dragging = false;
        if (flipDrag) finishFlip(false);
        break;
      case MotionEvent.ACTION_MOVE:
        if (e.getPointerCount() == 1 && !scaleDetector.isInProgress()) {
          int idx = e.findPointerIndex(activeId);
          if (idx >= 0) {
            float x = e.getX(idx), y = e.getY(idx);
            float dx = x - lastX, dy = y - lastY;
            lastX = x; lastY = y;
            if (book && zoom < 1.3f) { bookDrag(x - downX); break; }
            if (Math.abs(dx) > 1 || Math.abs(dy) > 1) {
              offX = clamp(offX - dx, 0, Math.max(0, contentW + pad * 2 - vw));
              offY = clamp(offY - dy, 0, Math.max(0, contentH - vh));
              invalidate();
              if (!book) reportPage();   // in book mode the page only changes through snapTo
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
          if (flipDrag) {
            boolean forward = dragDir > 0;
            float fingerV = -vx;                       // + = finger moving right
            boolean flick = forward ? fingerV > 700 : fingerV < -700;
            boolean back = forward ? fingerV < -700 : fingerV > 700;
            finishFlip(!back && (flipT > 0.4f || flick) && e.getActionMasked() != MotionEvent.ACTION_CANCEL);
            dragging = false; activeId = -1;
            return true;
          }
          if (book && zoom < 1.3f) {
            int next = current;
            int stp = spread ? 2 : 1;
            // An Arabic book turns rightward: swipe right = next page, swipe left = back.
            // vx is the finger's velocity negated, so a rightward swipe has vx < 0.
            float dragX = e.getX() - downX;
            if (vx < -700 || dragX > vw * 0.18f) next = current + stp;
            else if (vx > 700 || dragX < -vw * 0.18f) next = current - stp;
            else if (vy > 700) next = current + stp;
            else if (vy < -700) next = current - stp;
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
