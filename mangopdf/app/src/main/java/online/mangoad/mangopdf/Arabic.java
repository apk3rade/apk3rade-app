package online.mangoad.mangopdf;

/** Small Arabic helpers: Eastern digits, byte sizes, page ranges. */
public final class Arabic {
  static final char[] AR = {'٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩'};

  public static String num(int n) {
    String s = Integer.toString(n);
    StringBuilder b = new StringBuilder();
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      b.append(c >= '0' && c <= '9' ? AR[c - '0'] : c);
    }
    return b.toString();
  }

  public static String plural(int n, String one, String two, String few, String many) {
    if (n == 1) return one;
    if (n == 2) return two;
    if (n >= 3 && n <= 10) return few;
    return many;
  }

  public static String pages(int n) { return num(n) + " " + plural(n, "صفحة", "صفحتان", "صفحات", "صفحة"); }

  /**
   * Normalises Arabic for search. PDFs usually store the shaped presentation forms (U+FE70..U+FEFF)
   * rather than base letters, so both sides are folded back to base letters before comparing.
   */
  private static final char[] FORMS;

  static {
    StringBuilder b = new StringBuilder();
    Object[][] groups = {
        {'\u0621', 1}, {'\u0622', 2}, {'\u0623', 2}, {'\u0624', 2}, {'\u0625', 2}, {'\u0626', 4},
        {'\u0627', 2}, {'\u0628', 4}, {'\u0629', 2}, {'\u062A', 4}, {'\u062B', 4}, {'\u062C', 4},
        {'\u062D', 4}, {'\u062E', 4}, {'\u062F', 2}, {'\u0630', 2}, {'\u0631', 2}, {'\u0632', 2},
        {'\u0633', 4}, {'\u0634', 4}, {'\u0635', 4}, {'\u0636', 4}, {'\u0637', 4}, {'\u0638', 4},
        {'\u0639', 4}, {'\u063A', 4}, {'\u0641', 4}, {'\u0642', 4}, {'\u0643', 4}, {'\u0644', 4},
        {'\u0645', 4}, {'\u0646', 4}, {'\u0647', 4}, {'\u0648', 2}, {'\u0649', 2}, {'\u064A', 4}
    };
    for (Object[] g : groups) {
      char base = (char) g[0];
      int n = (Integer) g[1];
      for (int i = 0; i < n; i++) b.append(base);
    }
    while (b.length() < 0xFEFF - 0xFE80) b.append('\u0644');
    FORMS = b.toString().toCharArray();
  }

  public static String norm(String s) {
    if (s == null) return "";
    StringBuilder b = new StringBuilder(s.length());
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c >= '\uFE80' && c <= '\uFEFC') c = FORMS[c - '\uFE80'];
      else if (c >= '\uFE70' && c <= '\uFE7F') continue;
      if (c >= '\u064B' && c <= '\u0655') continue;
      if (c == '\u0640' || c == '\u200C' || c == '\u200D' || c == '\u200E' || c == '\u200F') continue;
      if (c == '\u0622' || c == '\u0623' || c == '\u0625') c = '\u0627';
      if (c == '\u0649') c = '\u064A';
      if (c == '\u0629') c = '\u0647';
      if (c >= '\u0660' && c <= '\u0669') c = (char) ('0' + (c - '\u0660'));
      if (c >= '\u06F0' && c <= '\u06F9') c = (char) ('0' + (c - '\u06F0'));
      b.append(Character.toLowerCase(c));
    }
    return b.toString();
  }

  /** Arabic-Indic digits typed by an Arabic keyboard, turned back into ASCII digits. */
  public static String digits(String s) {
    if (s == null) return "";
    StringBuilder b = new StringBuilder(s.length());
    for (int i = 0; i < s.length(); i++) {
      char ch = s.charAt(i);
      int k = -1;
      for (int j = 0; j < AR.length; j++) if (AR[j] == ch) k = j;
      if (k >= 0) b.append((char) ('0' + k));
      else if (ch == '\u066B' || ch == '\u060C') b.append(',');
      else b.append(ch);
    }
    return b.toString();
  }
}
