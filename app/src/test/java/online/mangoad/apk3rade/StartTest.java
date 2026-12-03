package online.mangoad.apk3rade;

import online.mangoad.core.*;

import static org.junit.Assert.*;
import android.os.Bundle;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = App.class)
public class StartTest {
  @Test public void launches() {
    MainActivity a = Robolectric.buildActivity(MainActivity.class).create().start().resume().visible().get();
    ShadowLooper.idleMainLooper();
    assertFalse("fatal screen shown", a.fatalShown);
    for (int i = 0; i < 4; i++) { a.tab(i); ShadowLooper.idleMainLooper(); }
    a.push(new WebScreen("t", "https://apk3rade.mangoad.online/blog"));
    a.push(new DetailScreen("x", null));
    ShadowLooper.idleMainLooper();
  }
}
