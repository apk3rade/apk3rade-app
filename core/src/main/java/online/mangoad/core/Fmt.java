package online.mangoad.core;

import java.util.Locale;

/** Arabic display formats. No Latin letters, no technical words. */
public final class Fmt {
  public static final String[] MONTHS = {"يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"};
  public static String num(double v) { String s = String.format(Locale.US, "%.1f", v); return s.endsWith(".0") ? s.substring(0, s.length() - 2) : s; }
  public static String mega(double mb) { return mb >= 1024 ? num(mb / 1024) + " جيجا" : num(mb) + " ميجا"; }
  public static String size(AppItem a) {
    try { if (!a.sizeMb.isEmpty()) { double v = Double.parseDouble(a.sizeMb); if (v > 0) return mega(v); } } catch (Exception e) { }
    String s = a.size == null ? "" : a.size.trim(); if (s.isEmpty()) return "";
    String l = s.toUpperCase(Locale.US);
    try {
      double v = Double.parseDouble(l.replaceAll("[^0-9.]", ""));
      if (l.contains("GB")) return mega(v * 1024); if (l.contains("KB")) return mega(v / 1024); if (l.contains("MB")) return mega(v);
    } catch (Exception e) { }
    return "";
  }
  public static String minAndroid(String m) { if (m == null || m.isEmpty()) return ""; String s = m.replaceAll("[^0-9.]", ""); if (s.isEmpty()) return ""; s = s.replaceAll("\\.0+$", ""); return "أندرويد " + s + "+"; }
  public static String date(String iso) {
    try { java.time.OffsetDateTime d = java.time.OffsetDateTime.parse(iso); return d.getDayOfMonth() + " " + MONTHS[d.getMonthValue() - 1]; } catch (Throwable t) { return ""; }
  }
  public static String dateFull(String iso) {
    try { java.time.OffsetDateTime d = java.time.OffsetDateTime.parse(iso); return d.getDayOfMonth() + " " + MONTHS[d.getMonthValue() - 1] + " " + d.getYear(); } catch (Throwable t) { return iso == null ? "" : iso; }
  }
  public static String remaining(long sec) {
    if (sec < 1) sec = 1;
    if (sec < 60) return "متبقي " + sec + (sec == 1 ? " ثانية" : sec == 2 ? " ثانيتان" : sec <= 10 ? " ثوانٍ" : " ثانية");
    long m = (sec + 30) / 60;
    if (m < 60) return "متبقي " + m + (m == 1 ? " دقيقة" : m == 2 ? " دقيقتان" : m <= 10 ? " دقائق" : " دقيقة");
    long h = (m + 30) / 60; return "متبقي " + h + (h == 1 ? " ساعة" : h == 2 ? " ساعتان" : h <= 10 ? " ساعات" : " ساعة");
  }
  public static String count(int n, String one, String two, String few, String many) { return n == 1 ? one : n == 2 ? two : n <= 10 ? n + " " + few : n + " " + many; }
  /** "9 تنزيل" / "1.2 ألف تنزيل" for the store's download counter. */
  public static String downloads(String raw) {
    if (raw == null) return "";
    String s = raw.trim().replace(",", "").replace("\u066C", "");
    if (s.isEmpty()) return "";
    try {
      double v = Double.parseDouble(s);
      if (v <= 0) return "";
      if (v >= 1000000) return num(v / 1000000) + " مليون تنزيل";
      if (v >= 1000) return num(v / 1000) + " ألف تنزيل";
      return ((long) v) + " تنزيل";
    } catch (Exception e) { return s; }
  }
}
