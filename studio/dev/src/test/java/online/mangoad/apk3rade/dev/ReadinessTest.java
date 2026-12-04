package online.mangoad.apk3rade.dev;

import static org.junit.Assert.*;
import org.junit.Test;

/** The readiness score is computed from the listing fields, so a full listing must score 100 and an empty one 0. */
public class ReadinessTest {
  static String repeat(String s, int n) { StringBuilder b = new StringBuilder(); for (int i = 0; i < n; i++) b.append(s); return b.toString(); }

  @Test public void fullListingScores100() {
    DevData.App a = new DevData.App();
    a.name = "مفكرة المطور"; a.icon = "https://apk3rade.mangoad.online/icons/a.webp";
    a.description = repeat("وصف ", 80); a.category = "أدوات";
    a.shots.add("https://apk3rade.mangoad.online/screenshots/1.webp");
    a.shots.add("https://apk3rade.mangoad.online/screenshots/2.webp");
    a.shots.add("https://apk3rade.mangoad.online/screenshots/3.webp");
    a.youtubeUrl = "https://youtu.be/abc"; a.changelog = "أول إصدار"; a.status = "منشور";
    a.versions.add(new DevData.Ver()); a.downloadLink = "https://apk3rade.mangoad.online/get/a.apk";
    Readiness.Score s = Readiness.of(a);
    assertEquals(11, s.done); assertEquals(100, s.percent); assertTrue(s.gaps.isEmpty()); assertTrue(s.full());
  }

  @Test public void emptyListingScores0AndNamesEveryGap() {
    Readiness.Score s = Readiness.of(new DevData.App());
    assertEquals(0, s.done); assertEquals(0, s.percent);
    assertEquals(Readiness.TOTAL, s.gaps.size());
    for (Readiness.Gap g : s.gaps) { assertFalse(g.label.isEmpty()); assertFalse(g.action.isEmpty()); assertFalse(g.id.isEmpty()); }
  }

  @Test public void shortDescriptionIsNamedAsShortNotMissing() {
    DevData.App a = new DevData.App();
    a.description = "وصف قصير";
    Readiness.Score s = Readiness.of(a);
    Readiness.Gap desc = null;
    for (Readiness.Gap g : s.gaps) if ("description".equals(g.id)) desc = g;
    assertNotNull(desc); assertEquals("حسّن", desc.action);
  }
}
