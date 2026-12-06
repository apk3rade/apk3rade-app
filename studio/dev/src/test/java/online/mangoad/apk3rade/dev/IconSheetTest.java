package online.mangoad.apk3rade.dev;

import online.mangoad.core.*;

import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.*;

/** Diagnostic sheet: every icon the dev app can draw, at 40dp on the real dark surface, with its name. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w390dp-h844dp-xhdpi")
public class IconSheetTest {
  static final String[] NAMES = {"ic_alert","ic_app_placeholder","ic_bell","ic_chart","ic_chat","ic_check","ic_chev_left","ic_chev_right","ic_clock","ic_close","ic_cube","ic_download","ic_edit","ic_eye","ic_file","ic_globe","ic_grid","ic_home","ic_info","ic_lock","ic_mail","ic_more","ic_notif","ic_pause","ic_play","ic_plus","ic_refresh","ic_reply","ic_search","ic_send","ic_share","ic_sort","ic_star","ic_star_fill","ic_trash","ic_trend","ic_upload","ic_user","ic_wifi_off","ic_bolt","ic_crown","ic_logout","ic_pin","ic_shield","ic_wallet"};
  @Test public void sheet() throws Exception {
    if (!new File("/tmp/vis/RUN").exists()) return;
    android.content.Context c = org.robolectric.RuntimeEnvironment.getApplication();
    T.apply(c);
    LinearLayout grid = new LinearLayout(c); grid.setOrientation(LinearLayout.VERTICAL); grid.setBackgroundColor(DT.bg);
    LinearLayout row = null;
    for (int i = 0; i < NAMES.length; i++) {
      if (i % 6 == 0) { row = new LinearLayout(c); row.setOrientation(LinearLayout.HORIZONTAL); grid.addView(row); }
      int id = c.getResources().getIdentifier(NAMES[i], "drawable", c.getPackageName());
      LinearLayout cell = new LinearLayout(c); cell.setOrientation(LinearLayout.VERTICAL); cell.setGravity(Gravity.CENTER);
      cell.setPadding(6, 6, 6, 6);
      ImageView iv = U.icon(c, id, DT.accText, 40); cell.addView(iv);
      TextView t = U.tv(c, NAMES[i].replace("ic_", ""), 9, DT.muted, 400); cell.addView(t);
      row.addView(cell, new LinearLayout.LayoutParams(120, 150));
    }
    int w = 780, h = 1240;
    grid.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
    grid.layout(0, 0, w, h);
    Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); grid.draw(new Canvas(b));
    try (FileOutputStream f = new FileOutputStream("/tmp/vis/icons.png")) { b.compress(Bitmap.CompressFormat.PNG, 100, f); }
  }
}
