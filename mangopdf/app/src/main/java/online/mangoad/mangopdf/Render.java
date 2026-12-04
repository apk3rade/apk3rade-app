package online.mangoad.mangopdf;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.os.ParcelFileDescriptor;

import java.io.File;

/** Page rasterisation for thumbnails and image export, through the platform renderer. */
public final class Render {
  public static Bitmap page(File f, int index, int targetW) throws Exception {
    try (ParcelFileDescriptor fd = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
         PdfRenderer r = new PdfRenderer(fd)) {
      int i = Math.max(0, Math.min(r.getPageCount() - 1, index));
      PdfRenderer.Page p = r.openPage(i);
      try {
        float s = targetW / (float) p.getWidth();
        int w = Math.max(1, Math.round(p.getWidth() * s));
        int h = Math.max(1, Math.round(p.getHeight() * s));
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        b.eraseColor(Color.WHITE);
        p.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
        return b;
      } finally { p.close(); }
    }
  }

  public static int count(File f) throws Exception {
    try (ParcelFileDescriptor fd = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
         PdfRenderer r = new PdfRenderer(fd)) {
      return r.getPageCount();
    }
  }
}
