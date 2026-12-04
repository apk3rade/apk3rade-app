package online.mangoad.mangopdf;

import static org.junit.Assert.assertEquals;

import android.graphics.Bitmap;
import android.view.MotionEvent;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** Book mode turns like an Arabic book: swipe right = next page, swipe left = back. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = App.class)
public class BookSwipeTest {
  PdfScroll scroll;
  static final int W = 1080, H = 2220;

  @Before public void setup() {
    RuntimeEnvironment.setQualifiers("w360dp-h740dp-xxhdpi");
    Theme.setMode(RuntimeEnvironment.getApplication(), 1);
    scroll = new PdfScroll(RuntimeEnvironment.getApplication());
    int n = 5;
    Bitmap[] bm = new Bitmap[n];
    float[] ws = new float[n], hs = new float[n];
    for (int i = 0; i < n; i++) {
      bm[i] = Bitmap.createBitmap(60, 85, Bitmap.Config.ARGB_8888);
      ws[i] = 595; hs[i] = 842;
    }
    scroll.measure(android.view.View.MeasureSpec.makeMeasureSpec(W, android.view.View.MeasureSpec.EXACTLY),
        android.view.View.MeasureSpec.makeMeasureSpec(H, android.view.View.MeasureSpec.EXACTLY));
    scroll.layout(0, 0, W, H);
    scroll.setPreview(ws, hs, bm);
    scroll.setCurrentForTest(0);
    scroll.setBook(true);
  }

  /** A horizontal swipe from (x0,y) to (x1,y) spread over the given milliseconds. */
  private void swipe(float x0, float x1, long millis) {
    long t0 = 1000;
    scroll.onTouchEvent(MotionEvent.obtain(t0, t0, MotionEvent.ACTION_DOWN, x0, 1100, 0));
    int steps = 6;
    for (int i = 1; i <= steps; i++) {
      long t = t0 + millis * i / (steps + 1);
      float x = x0 + (x1 - x0) * i / (steps + 1);
      scroll.onTouchEvent(MotionEvent.obtain(t0, t, MotionEvent.ACTION_MOVE, x, 1100, 0));
    }
    scroll.onTouchEvent(MotionEvent.obtain(t0, t0 + millis, MotionEvent.ACTION_UP, x1, 1100, 0));
  }

  @Test public void swipeRightGoesToTheNextPage() {
    swipe(250, 850, 90);                       // fast flick rightward
    assertEquals(1, scroll.currentPage());
  }

  @Test public void swipeLeftGoesBack() {
    scroll.setCurrentForTest(2);
    swipe(850, 250, 90);                       // fast flick leftward
    assertEquals(1, scroll.currentPage());
  }

  @Test public void slowDragPastThresholdStillTurns() {
    swipe(200, 700, 4000);                     // slow but far: no fling velocity
    assertEquals(1, scroll.currentPage());
  }

  @Test public void smallDragStays() {
    swipe(500, 560, 1500);                     // short accidental drag
    assertEquals(0, scroll.currentPage());
  }

  @Test public void spreadTurnsTwoPages() {
    RuntimeEnvironment.setQualifiers("w800dp-h500dp-xhdpi");
    scroll.measure(android.view.View.MeasureSpec.makeMeasureSpec(1600, android.view.View.MeasureSpec.EXACTLY),
        android.view.View.MeasureSpec.makeMeasureSpec(1000, android.view.View.MeasureSpec.EXACTLY));
    scroll.layout(0, 0, 1600, 1000);
    scroll.setBook(true);
    scroll.setCurrentForTest(0);
    swipe(300, 1300, 90);
    assertEquals(2, scroll.currentPage());
  }

  @Test public void pageFollowsTheFingerThenSettles() {
    long t0 = 1000;
    scroll.onTouchEvent(MotionEvent.obtain(t0, t0, MotionEvent.ACTION_DOWN, 300, 1100, 0));
    scroll.onTouchEvent(MotionEvent.obtain(t0, t0 + 50, MotionEvent.ACTION_MOVE, 500, 1100, 0));
    scroll.onTouchEvent(MotionEvent.obtain(t0, t0 + 100, MotionEvent.ACTION_MOVE, 600, 1100, 0));
    assertEquals("page does not change while the finger is still down", 0, scroll.currentPage());
    scroll.onTouchEvent(MotionEvent.obtain(t0, t0 + 2000, MotionEvent.ACTION_UP, 600, 1100, 0));
    assertEquals(1, scroll.currentPage());
  }

  @Test public void releasedEarlySpringsBack() {
    long t0 = 1000;
    scroll.onTouchEvent(MotionEvent.obtain(t0, t0, MotionEvent.ACTION_DOWN, 300, 1100, 0));
    scroll.onTouchEvent(MotionEvent.obtain(t0, t0 + 400, MotionEvent.ACTION_MOVE, 360, 1100, 0));
    scroll.onTouchEvent(MotionEvent.obtain(t0, t0 + 800, MotionEvent.ACTION_MOVE, 380, 1100, 0));
    scroll.onTouchEvent(MotionEvent.obtain(t0, t0 + 3000, MotionEvent.ACTION_UP, 380, 1100, 0));
    assertEquals(0, scroll.currentPage());
  }

  @Test public void noTurnPastTheCovers() {
    swipe(850, 250, 90);          // swipe left on the first page: nothing before it
    assertEquals(0, scroll.currentPage());
  }
}
