package online.mangoad.mangopdf;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/** Signatures the user drew once, kept as PNGs inside the app so they can be reused on any document. */
public final class SigStore {
  static File dir(Context c) { File d = new File(c.getFilesDir(), "sigs"); d.mkdirs(); return d; }

  public static List<File> list(Context c) {
    File[] all = dir(c).listFiles();
    List<File> out = new ArrayList<>();
    if (all != null) {
      for (File f : all) if (f.getName().endsWith(".png") && f.length() > 0) out.add(f);
      out.sort(Comparator.comparingLong(File::lastModified).reversed());
    }
    return out;
  }

  public static File save(Context c, Bitmap ink) throws Exception {
    File f = new File(dir(c), "sig-" + System.currentTimeMillis() + ".png");
    try (FileOutputStream o = new FileOutputStream(f)) {
      if (!ink.compress(Bitmap.CompressFormat.PNG, 100, o)) throw new Exception("تعذّر حفظ التوقيع");
    }
    // keep the library small
    List<File> all = list(c);
    for (int i = 12; i < all.size(); i++) all.get(i).delete();
    return f;
  }

  public static Bitmap load(File f) { return BitmapFactory.decodeFile(f.getAbsolutePath()); }

  public static void delete(File f) { if (f != null) f.delete(); }

  public static int count(Context c) { return list(c).size(); }
}
