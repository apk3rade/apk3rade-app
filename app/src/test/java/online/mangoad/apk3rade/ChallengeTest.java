package online.mangoad.apk3rade;

import online.mangoad.core.*;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** A host challenge page must never be read as an API answer. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = App.class)
public class ChallengeTest {
  static final byte[] CHALLENGE = ("<html><head><title>One moment, please...</title></head><body>"
      + "<script>var _0x1a2b=['aes.js'];</script></body></html>").getBytes();
  static final byte[] CHALLENGE_OTHER = "\n<!doctype html><html><body><noscript>enable js</noscript></body></html>".getBytes();
  static final byte[] JSON = "{\"updates\":[]}".getBytes();
  static final byte[] JSON_SPACED = "\n  [ {\"a\":1} ]".getBytes();
  static final byte[] BOM_JSON = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF, '{', '}', '\n'};

  @Test public void jsonBodiesAreRecognised() {
    assertTrue(Net.json(JSON));
    assertTrue(Net.json(JSON_SPACED));
    assertTrue(Net.json(BOM_JSON));
    assertFalse(Net.json(CHALLENGE));
    assertFalse(Net.json(CHALLENGE_OTHER));
    assertFalse(Net.json("".getBytes()));
  }

  @Test public void onlyApiUrlsAreHeldToJson() {
    assertTrue(Net.api(Api.uApp("com.mangoad.comango")));
    assertTrue(Net.api(Api.uUpdates(Arrays.asList("com.mangoad.comango"))));
    assertFalse(Net.api(Net.HOME + "blog"));
    assertFalse(Net.api(null));
  }

  @Test public void requestsCarryWhatIsInstalled() {
    String bare = Api.uApp("com.mangoad.comango");
    assertFalse(bare.contains("installed_vc"));
    assertFalse(bare.contains("installed_sha256"));
    String with = Api.uApp("com.mangoad.comango", 60, "abc123");
    assertTrue(with.contains("installed_vc=60"));
    assertTrue(with.contains("installed_sha256=abc123"));
    // a package that is not installed adds nothing rather than a zero or an empty sha
    String half = Api.uApp("com.mangoad.comango", 0, "");
    assertFalse(half.contains("installed_vc"));
    String up = Api.uUpdates(Arrays.asList("a.b", "c.d"), "60,", "sha,");
    assertTrue(up.contains("installed_vc=60%2C") || up.contains("installed_vc=60,"));
    assertTrue(up.contains("installed_sha256=sha%2C") || up.contains("installed_sha256=sha,"));
    assertFalse(Api.uUpdates(Arrays.asList("a.b")).contains("installed_"));
  }

  @Test public void blockedHostIsNoUpdateInfoNotAnException() {
    Net.offline = true;
    assertEquals(Collections.emptyMap(), Api.updates(Arrays.asList("com.mangoad.comango")));
    assertEquals(0, Api.feed("2026-12-01T00:00:00Z").size());
    Net.offline = false;
  }
}
