package online.mangoad.mangopdf;

import android.content.Context;

import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.pdmodel.PDPage;
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream;
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle;
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Highlights, underlines and pen strokes. They live next to the file (per document) so the
 * original is never touched, and can be written into a copy of the PDF on demand.
 * Points are stored as fractions of the page as it is shown (0..1, y down), so they survive any zoom.
 */
public final class Annots {
  public static final int HIGHLIGHT = 0, UNDERLINE = 1, PEN = 2;
  public static final int[] COLORS = {0xFFFFD60A, 0xFF34C759, 0xFFFF5C93, 0xFF3D9BFF};

  public static final class Mark {
    public int page, type, color;
    public float[] pts = new float[0]; // u0,v0,u1,v1...
  }

  private Annots() { }

  static android.content.SharedPreferences prefs(Context c) { return c.getSharedPreferences("annots", Context.MODE_PRIVATE); }

  public static List<Mark> load(Context c, String docId) {
    List<Mark> out = new ArrayList<>();
    try {
      JSONArray arr = new JSONArray(prefs(c).getString(docId, "[]"));
      for (int i = 0; i < arr.length(); i++) {
        JSONObject j = arr.getJSONObject(i);
        Mark m = new Mark();
        m.page = j.getInt("p"); m.type = j.getInt("t"); m.color = j.getInt("c");
        JSONArray a = j.getJSONArray("x");
        m.pts = new float[a.length()];
        for (int k = 0; k < m.pts.length; k++) m.pts[k] = (float) a.getDouble(k);
        out.add(m);
      }
    } catch (Throwable ignored) { }
    return out;
  }

  public static void save(Context c, String docId, List<Mark> marks) {
    try {
      JSONArray arr = new JSONArray();
      for (Mark m : marks) {
        JSONObject j = new JSONObject();
        j.put("p", m.page); j.put("t", m.type); j.put("c", m.color);
        JSONArray a = new JSONArray();
        for (float f : m.pts) a.put(Math.round(f * 10000f) / 10000.0);
        j.put("x", a);
        arr.put(j);
      }
      prefs(c).edit().putString(docId, arr.toString()).apply();
    } catch (Throwable ignored) { }
  }

  /** Straightens a stroke for the tools that are not freehand. */
  public static float[] shape(int type, float[] pts) {
    if (type == PEN || pts.length < 4) return pts;
    float minU = 9, maxU = -9, sumV = 0;
    int n = pts.length / 2;
    for (int i = 0; i < n; i++) { minU = Math.min(minU, pts[i * 2]); maxU = Math.max(maxU, pts[i * 2]); sumV += pts[i * 2 + 1]; }
    float v = sumV / n;
    return new float[]{minU, v, maxU, v};
  }

  /** Line width as a fraction of page height. */
  public static float width(int type) { return type == HIGHLIGHT ? 0.021f : type == UNDERLINE ? 0.0032f : 0.0034f; }
  public static int alpha(int type) { return type == HIGHLIGHT ? 0x66 : 0xFF; }

  /** Writes every mark into a copy of the PDF as page content, so any reader shows them. */
  public static int writeInto(File in, File out, List<Mark> marks) throws IOException {
    int done = 0;
    try (PDDocument d = Doc.open(in, null)) {
      for (Mark m : marks) {
        if (m.page < 0 || m.page >= d.getNumberOfPages() || m.pts.length < 4) continue;
        PDPage p = d.getPage(m.page);
        PDRectangle box = p.getMediaBox();
        int rot = ((p.getRotation() % 360) + 360) % 360;
        float W = box.getWidth(), H = box.getHeight();
        float pageH = (rot == 90 || rot == 270) ? W : H;
        try (PDPageContentStream cs = new PDPageContentStream(d, p, PDPageContentStream.AppendMode.APPEND, true, true)) {
          PDExtendedGraphicsState gs = new PDExtendedGraphicsState();
          gs.setStrokingAlphaConstant(alpha(m.type) / 255f);
          cs.setGraphicsStateParameters(gs);
          cs.setStrokingColor(((m.color >> 16) & 255) / 255f, ((m.color >> 8) & 255) / 255f, (m.color & 255) / 255f);
          cs.setLineWidth(Math.max(0.8f, width(m.type) * pageH));
          cs.setLineCapStyle(1);
          cs.setLineJoinStyle(1);
          for (int i = 0; i + 1 < m.pts.length; i += 2) {
            float u = m.pts[i], v = m.pts[i + 1], a, b;
            switch (rot) {
              case 90: a = v; b = 1 - u; break;
              case 180: a = 1 - u; b = 1 - v; break;
              case 270: a = 1 - v; b = u; break;
              default: a = u; b = v;
            }
            float x = box.getLowerLeftX() + a * W, y = box.getLowerLeftY() + (1 - b) * H;
            if (i == 0) cs.moveTo(x, y); else cs.lineTo(x, y);
          }
          cs.stroke();
        }
        done++;
      }
      d.save(out);
    }
    return done;
  }
}
