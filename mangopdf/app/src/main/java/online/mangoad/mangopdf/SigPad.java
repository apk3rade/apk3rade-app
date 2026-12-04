package online.mangoad.mangopdf;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/** A plain signature pad: freehand ink on a transparent canvas, exported as a bitmap. */
public class SigPad extends View {
  private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final List<Path> paths = new ArrayList<>();
  private Path current;
  private float lastX, lastY;

  public SigPad(Context c) {
    super(c);
    ink.setColor(0xFF111111);
    ink.setStyle(Paint.Style.STROKE);
    ink.setStrokeWidth(Theme.dp(c, 2.6f));
    ink.setStrokeCap(Paint.Cap.ROUND);
    ink.setStrokeJoin(Paint.Join.ROUND);
    setBackgroundColor(Color.TRANSPARENT);
  }

  public boolean isEmpty() { return paths.isEmpty(); }

  public void clear() { paths.clear(); current = null; invalidate(); }

  @Override protected void onDraw(Canvas c) {
    for (Path p : paths) c.drawPath(p, ink);
    if (current != null) c.drawPath(current, ink);
  }

  @Override public boolean onTouchEvent(MotionEvent e) {
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        current = new Path();
        current.moveTo(e.getX(), e.getY());
        lastX = e.getX(); lastY = e.getY();
        paths.add(current);
        invalidate();
        return true;
      case MotionEvent.ACTION_MOVE:
        if (current != null) {
          float x = e.getX(), y = e.getY();
          current.quadTo(lastX, lastY, (lastX + x) / 2, (lastY + y) / 2);
          lastX = x; lastY = y;
          invalidate();
        }
        return true;
      case MotionEvent.ACTION_UP:
      case MotionEvent.ACTION_CANCEL:
        current = null;
        invalidate();
        return true;
    }
    return super.onTouchEvent(e);
  }

  /** Ink only, trimmed to its bounding box, at a fixed pixel height. */
  public Bitmap export(int heightPx) {
    if (paths.isEmpty()) return null;
    float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = 0, maxY = 0;
    android.graphics.RectF b = new android.graphics.RectF();
    for (Path p : paths) {
      p.computeBounds(b, true);
      minX = Math.min(minX, b.left); minY = Math.min(minY, b.top);
      maxX = Math.max(maxX, b.right); maxY = Math.max(maxY, b.bottom);
    }
    float w = Math.max(1, maxX - minX), h = Math.max(1, maxY - minY);
    float pad = h * 0.08f;
    float scale = heightPx / (h + pad * 2);
    int bw = Math.max(1, Math.round((w + pad * 2) * scale));
    Bitmap out = Bitmap.createBitmap(bw, heightPx, Bitmap.Config.ARGB_8888);
    Canvas c = new Canvas(out);
    c.scale(scale, scale);
    c.translate(-minX + pad, -minY + pad);
    for (Path p : paths) c.drawPath(p, ink);
    return out;
  }
}
