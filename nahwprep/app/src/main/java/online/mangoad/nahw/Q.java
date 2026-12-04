package online.mangoad.nahw;

import android.content.Context;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/** One question. Option 0 in the file is the right answer; the screen shuffles them. */
public class Q {
  public static final String[] LESSONS = {
    "كان وأخواتها", "إنَّ وأخواتها", "المفعول المطلق", "المفعول لأجله",
    "الحال", "التمييز", "المنادى", "علامات الإعراب الفرعية"
  };
  public int id, lesson;
  public String text, right, expl;
  public String[] wrong = new String[3];

  public static List<Q> load(Context c) {
    List<Q> out = new ArrayList<>();
    try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getAssets().open("questions.txt"), "UTF-8"))) {
      String line;
      int id = 0;
      while ((line = r.readLine()) != null) {
        if (line.trim().isEmpty()) continue;
        String[] p = line.split("\\|");
        if (p.length != 7) continue;
        Q q = new Q();
        q.id = id++;
        q.lesson = Integer.parseInt(p[0]);
        q.text = p[1]; q.right = p[2];
        q.wrong[0] = p[3]; q.wrong[1] = p[4]; q.wrong[2] = p[5];
        q.expl = p[6];
        out.add(q);
      }
    } catch (Exception e) { throw new RuntimeException(e); }
    return out;
  }
}
