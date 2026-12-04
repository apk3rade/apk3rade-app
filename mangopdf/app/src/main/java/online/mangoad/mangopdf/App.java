package online.mangoad.mangopdf;

import android.app.Application;

/** Process entry point: loads the PDF engine's resources and the theme before any screen draws. */
public class App extends Application {
  @Override public void onCreate() {
    super.onCreate();
    try { com.tom_roush.pdfbox.android.PDFBoxResourceLoader.init(getApplicationContext()); } catch (Throwable t) { android.util.Log.w("MangoPDF", "pdfbox init", t); }
    Theme.apply(this);
    Thumbs.light(this);
  }
}
