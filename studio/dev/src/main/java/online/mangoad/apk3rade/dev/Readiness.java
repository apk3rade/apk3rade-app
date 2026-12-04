package online.mangoad.apk3rade.dev;

import java.util.*;
import online.mangoad.apk3rade.dev.DevData.App;

/** Page readiness: a real score computed from the app's own listing fields, and a named gap for every point missing.
 *  Each gap carries the field it belongs to, so the card can open that field instead of describing it. */
final class Readiness {
  /** One missing item: what it is, the verb that fixes it, and the edit field to open. */
  static final class Gap {
    final String id, label, action;
    Gap(String id, String label, String action) { this.id = id; this.label = label; this.action = action; }
  }
  static final class Score {
    int percent, done, total; final List<Gap> gaps = new ArrayList<>();
    boolean full() { return total > 0 && done >= total; }
  }

  static final int TOTAL = 11;

  static Score of(App a) {
    Score s = new Score(); s.total = TOTAL;
    if (a == null) { s.percent = 0; return s; }
    int done = 0;

    if (a.name != null && a.name.trim().length() >= 3) done++;
    else s.gaps.add(new Gap("name", "اسم التطبيق غير مكتمل", "أضف"));

    if (a.icon != null && !a.icon.isEmpty()) done++;
    else s.gaps.add(new Gap("icon", "لا توجد أيقونة مخصصة", "أضف"));

    int dlen = a.description == null ? 0 : a.description.trim().length();
    if (dlen >= 300) done++;
    else if (dlen == 0) s.gaps.add(new Gap("description", "لا يوجد وصف للتطبيق", "أضف"));
    else s.gaps.add(new Gap("description", "الوصف أقصر من 300 حرف", "حسّن"));

    if (a.category != null && !a.category.isEmpty()) done++;
    else s.gaps.add(new Gap("category", "لم يُختر تصنيف", "أضف"));

    int shots = a.shots == null ? 0 : a.shots.size();
    if (shots >= 1) done++;
    else s.gaps.add(new Gap("shots", "لا توجد لقطات شاشة", "أضف"));
    if (shots >= 3) done++;
    else s.gaps.add(new Gap("shots", "أقل من 3 لقطات شاشة", "أضف"));

    if (a.youtubeUrl != null && !a.youtubeUrl.trim().isEmpty()) done++;
    else s.gaps.add(new Gap("video", "لا يوجد فيديو تعريفي", "أضف"));

    if (a.changelog != null && !a.changelog.trim().isEmpty()) done++;
    else s.gaps.add(new Gap("changelog", "سجل التغييرات فارغ", "أضف"));

    if ("منشور".equals(a.status)) done++;
    else s.gaps.add(new Gap("status", "التطبيق غير منشور بعد", "أكمل"));

    if (a.versions != null && !a.versions.isEmpty()) done++;
    else s.gaps.add(new Gap("version", "لم يُرفع إصدار بعد", "أضف"));

    if (a.downloadLink != null && !a.downloadLink.isEmpty()) done++;
    else s.gaps.add(new Gap("download", "لا يوجد ملف APK مرتبط", "أضف"));

    s.done = done;
    s.percent = Math.round(done * 100f / TOTAL);
    return s;
  }
}
