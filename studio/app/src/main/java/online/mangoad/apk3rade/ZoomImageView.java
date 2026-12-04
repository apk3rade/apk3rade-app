package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.content.Context;
import android.graphics.Matrix;
import android.graphics.drawable.Drawable;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.widget.ImageView;

/** Pinch to zoom, drag when zoomed, double tap to toggle. Lets the parent pager scroll only at scale 1. */
final class ZoomImageView extends ImageView {
  final Matrix m = new Matrix(); final float[] v = new float[9];
  float base = 1f, scale = 1f; final ScaleGestureDetector sd; final GestureDetector gd; float lx, ly; int pid = -1;
  ZoomImageView(Context c) {
    super(c); setScaleType(ScaleType.MATRIX);
    sd = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
      @Override public boolean onScale(ScaleGestureDetector d) { zoom(d.getScaleFactor(), d.getFocusX(), d.getFocusY()); return true; }
    });
    gd = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
      @Override public boolean onDoubleTap(MotionEvent e) { if (scale > 1.05f) reset(); else zoom(2.5f, e.getX(), e.getY()); return true; }
    });
  }
  @Override protected void onSizeChanged(int w, int h, int ow, int oh) { super.onSizeChanged(w, h, ow, oh); reset(); }
  @Override public void setImageDrawable(Drawable d) { super.setImageDrawable(d); reset(); }
  @Override public void setImageBitmap(android.graphics.Bitmap b) { super.setImageBitmap(b); reset(); }
  void reset() {
    Drawable d = getDrawable(); if (d == null || getWidth() == 0) return;
    float s = Math.min((float) getWidth() / d.getIntrinsicWidth(), (float) getHeight() / d.getIntrinsicHeight());
    m.reset(); m.postScale(s, s); m.postTranslate((getWidth() - d.getIntrinsicWidth() * s) / 2f, (getHeight() - d.getIntrinsicHeight() * s) / 2f);
    base = s; scale = 1f; setImageMatrix(m);
  }
  void zoom(float f, float fx, float fy) {
    float ns = Math.max(1f, Math.min(5f, scale * f)); f = ns / scale; if (f == 1f) return;
    m.postScale(f, f, fx, fy); scale = ns; clamp(); setImageMatrix(m);
  }
  void clamp() {
    Drawable d = getDrawable(); if (d == null) return;
    m.getValues(v); float w = d.getIntrinsicWidth() * v[Matrix.MSCALE_X], h = d.getIntrinsicHeight() * v[Matrix.MSCALE_Y];
    float x = v[Matrix.MTRANS_X], y = v[Matrix.MTRANS_Y], dx = 0, dy = 0;
    if (w <= getWidth()) dx = (getWidth() - w) / 2f - x; else if (x > 0) dx = -x; else if (x + w < getWidth()) dx = getWidth() - x - w;
    if (h <= getHeight()) dy = (getHeight() - h) / 2f - y; else if (y > 0) dy = -y; else if (y + h < getHeight()) dy = getHeight() - y - h;
    m.postTranslate(dx, dy);
  }
  @Override public boolean onTouchEvent(MotionEvent e) {
    gd.onTouchEvent(e); sd.onTouchEvent(e);
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN: lx = e.getX(); ly = e.getY(); pid = e.getPointerId(0); break;
      case MotionEvent.ACTION_MOVE:
        if (scale > 1.01f && !sd.isInProgress() && e.getPointerCount() == 1) { m.postTranslate(e.getX() - lx, e.getY() - ly); clamp(); setImageMatrix(m); }
        lx = e.getX(); ly = e.getY(); break;
    }
    getParent().requestDisallowInterceptTouchEvent(scale > 1.01f || e.getPointerCount() > 1);
    return true;
  }
}
