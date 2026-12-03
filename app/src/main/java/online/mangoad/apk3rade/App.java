package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.app.Application;
import java.io.*;

public class App extends Application {
  static File crashFile(android.content.Context c) { return new File(c.getFilesDir(), "crash.txt"); }
  @Override public void onCreate() {
    super.onCreate();
    final Thread.UncaughtExceptionHandler old = Thread.getDefaultUncaughtExceptionHandler();
    Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
      try (PrintWriter w = new PrintWriter(new FileWriter(crashFile(this)))) {
        w.println("thread: " + t.getName()); w.println("version: " + BuildConfigInfo.version(this) + "  android: " + android.os.Build.VERSION.SDK_INT + "  device: " + android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL);
        e.printStackTrace(w);
      } catch (Throwable x) { }
      if (old != null) old.uncaughtException(t, e); else System.exit(2);
    });
  }
}
