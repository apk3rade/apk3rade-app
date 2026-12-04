package online.mangoad.mangopdf;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;

/** Shown after a file has been written: open it, share it, or close. */
public final class DoneSheet {
  public static void show(final Activity a, final File f, final String name, final Runnable close) {
    show(a, f, name, null, close);
  }

  public static void show(final Activity a, final File f, final String name, final String note, final Runnable close) {
    LinearLayout c = Ui.col(a);
    c.addView(Ui.body(a, "الملف جاهز: " + name));
    if (note != null) c.addView(Ui.tv(a, note, 13, Theme.success, 600));
    c.addView(Ui.gap(a, 6));
    TextView open = Ui.button(a, "افتح الملف", 0, false, v -> {
      Intent i = new Intent(a, ViewerActivity.class);
      i.putExtra(ViewerActivity.EXTRA_FILE, f.getAbsolutePath());
      i.putExtra(ViewerActivity.EXTRA_NAME, name);
      a.startActivity(i);
      if (close != null) close.run();
    });
    c.addView(open, Ui.lpm(a, -1, -2, 14));
    TextView share = Ui.button(a, "مشاركة", 2, false, v -> Files.share(a, f, "مشاركة الملف"));
    c.addView(share, Ui.lpm(a, -1, -2, 10));
    TextView done = Ui.tv(a, "تم", 14, Theme.muted, 700);
    done.setGravity(Gravity.CENTER);
    done.setPadding(0, Theme.dp(a, 14), 0, Theme.dp(a, 4));
    final Dialog d = Ui.sheet(a, "تم الحفظ", c);
    done.setOnClickListener(v -> { d.dismiss(); if (close != null) close.run(); });
    c.addView(done, new LinearLayout.LayoutParams(-1, -2));
    d.show();
  }
}
