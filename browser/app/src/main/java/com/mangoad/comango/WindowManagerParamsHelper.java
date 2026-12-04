package com.mangoad.comango;

import android.view.Window;
import android.view.WindowManager;

final class WindowManagerParamsHelper {
    private WindowManagerParamsHelper() {}
    static void apply(Window w, int width, int x, int y) {
        WindowManager.LayoutParams p = w.getAttributes();
        p.width = width; p.height = WindowManager.LayoutParams.WRAP_CONTENT; p.x = x; p.y = y;
        p.dimAmount = 0.25f;
        w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        w.setAttributes(p);
    }
}
