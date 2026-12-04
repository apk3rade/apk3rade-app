package online.mangoad.nahw;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class MainActivity extends Activity {
  static final int BG = 0xFFFFF8E7, INK = 0xFF1F2A33, TEAL = 0xFF0F4C5C, GOLD = 0xFFF4A300,
      GOOD = 0xFF2E7D32, GOODBG = 0xFFE3F2E5, BAD = 0xFFC62828, BADBG = 0xFFFBE3E3,
      CARD = 0xFFFFFFFF, LINE = 0xFFE6DCC3, MUTED = 0xFF6B7780;
  static final String STORE = "https://apk3rade.mangoad.online";

  SharedPreferences sp;
  List<Q> all;
  FrameLayout root;

  // quiz state
  List<Q> quiz;
  int pos, score;
  String quizTitle;
  int quizLesson; // -1 mixed, -2 review
  String[] opts;
  boolean answered;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    sp = getSharedPreferences("nahw", MODE_PRIVATE);
    all = Q.load(this);
    root = new FrameLayout(this);
    root.setBackgroundColor(BG);
    root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    setContentView(root);
    home();
  }

  @Override public void onBackPressed() {
    if (quiz != null) { quiz = null; home(); } else super.onBackPressed();
  }

  // ---------- helpers
  int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

  static String ar(int n) {
    String s = String.valueOf(n);
    StringBuilder sb = new StringBuilder();
    for (char ch : s.toCharArray()) sb.append(ch >= '0' && ch <= '9' ? (char) ('٠' + (ch - '0')) : ch);
    return sb.toString();
  }

  TextView tv(String t, int sp_, int color, boolean bold) {
    TextView v = new TextView(this);
    v.setText(t);
    v.setTextSize(sp_);
    v.setTextColor(color);
    v.setGravity(Gravity.START);
    v.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
    if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
    v.setLineSpacing(0, 1.25f);
    return v;
  }

  GradientDrawable box(int fill, int stroke, int radius) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(fill);
    g.setCornerRadius(dp(radius));
    if (stroke != 0) g.setStroke(dp(1), stroke);
    return g;
  }

  LinearLayout card(int fill, int stroke) {
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL);
    l.setBackground(box(fill, stroke, 16));
    l.setPadding(dp(16), dp(14), dp(16), dp(14));
    return l;
  }

  TextView button(String t, int fill, int fg, View.OnClickListener c) {
    TextView v = tv(t, 17, fg, true);
    v.setGravity(Gravity.CENTER);
    v.setBackground(box(fill, 0, 14));
    v.setPadding(dp(16), dp(14), dp(16), dp(14));
    v.setOnClickListener(c);
    return v;
  }

  LinearLayout.LayoutParams lp(int top) {
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    p.topMargin = dp(top);
    return p;
  }

  LinearLayout page() {
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL);
    l.setPadding(dp(18), dp(24), dp(18), dp(28));
    return l;
  }

  void show(LinearLayout content) {
    ScrollView s = new ScrollView(this);
    s.setFillViewport(true);
    s.addView(content);
    root.removeAllViews();
    root.addView(s, new FrameLayout.LayoutParams(-1, -1));
  }

  int lessonCount(int l) { int n = 0; for (Q q : all) if (q.lesson == l) n++; return n; }

  // ---------- home
  void home() {
    quiz = null;
    LinearLayout p = page();
    LinearLayout head = new LinearLayout(this);
    head.setOrientation(LinearLayout.VERTICAL);
    head.setBackground(box(TEAL, 0, 20));
    head.setPadding(dp(20), dp(22), dp(20), dp(22));
    head.addView(tv("نحو الإعدادية", 30, Color.WHITE, true));
    TextView sub = tv("أسئلة وتدريبات نحو للصف الثالث الإعدادي", 15, 0xFFFFE9B0, false);
    head.addView(sub, lp(4));
    p.addView(head, lp(0));

    int answeredN = sp.getInt("answered", 0), correctN = sp.getInt("correct", 0);
    LinearLayout st = card(CARD, LINE);
    st.addView(tv("مستواك", 14, MUTED, false));
    String line = answeredN == 0 ? "لسه ما بدأتش. اختار درس وابدأ."
        : "أجبت عن " + ar(answeredN) + " سؤال، والصح " + ar(correctN) + " (" + ar(Math.round(100f * correctN / answeredN)) + "٪)";
    st.addView(tv(line, 18, INK, true), lp(4));
    p.addView(st, lp(14));

    p.addView(tv("الدروس", 20, INK, true), lp(20));
    for (int i = 0; i < Q.LESSONS.length; i++) {
      final int li = i;
      LinearLayout c = card(CARD, LINE);
      LinearLayout row = new LinearLayout(this);
      row.setOrientation(LinearLayout.HORIZONTAL);
      row.setGravity(Gravity.CENTER_VERTICAL);
      TextView num = tv(ar(i + 1), 18, Color.WHITE, true);
      num.setGravity(Gravity.CENTER);
      num.setBackground(box(GOLD, 0, 20));
      row.addView(num, new LinearLayout.LayoutParams(dp(40), dp(40)));
      LinearLayout col = new LinearLayout(this);
      col.setOrientation(LinearLayout.VERTICAL);
      col.addView(tv(Q.LESSONS[i], 18, INK, true));
      int best = sp.getInt("best" + i, -1);
      String info = ar(lessonCount(i)) + " أسئلة" + (best >= 0 ? " · أفضل نتيجة " + ar(best) + " من " + ar(lessonCount(i)) : "");
      col.addView(tv(info, 14, MUTED, false), lp(2));
      LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, -2, 1f);
      cp.setMarginStart(dp(12));
      row.addView(col, cp);
      c.addView(row);
      c.setOnClickListener(v -> startLesson(li));
      p.addView(c, lp(10));
    }

    p.addView(button("اختبار شامل (١٥ سؤال)", TEAL, Color.WHITE, v -> startMixed()), lp(18));
    Set<String> wr = sp.getStringSet("wrong", new HashSet<String>());
    TextView rev = button("راجع أخطائي (" + ar(wr.size()) + ")", wr.isEmpty() ? 0xFFEDE5CF : GOLD, wr.isEmpty() ? MUTED : INK, v -> startReview());
    p.addView(rev, lp(10));

    LinearLayout ad = card(0xFFFFF1C9, GOLD);
    ad.addView(tv("إعلان", 12, MUTED, true));
    ad.addView(tv("متجر Apk3rade: تطبيقات عربية بتتحمل مباشرة من غير جوجل بلاي.", 15, INK, false), lp(2));
    TextView go = tv("افتح المتجر", 15, TEAL, true);
    go.setPadding(0, dp(8), 0, 0);
    ad.addView(go);
    ad.setOnClickListener(v -> {
      try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(STORE))); } catch (Exception e) { }
    });
    p.addView(ad, lp(22));
    p.addView(tv("من مانجو اد", 12, MUTED, false), lp(14));
    show(p);
  }

  // ---------- quiz
  void startLesson(int l) {
    List<Q> qs = new ArrayList<>();
    for (Q q : all) if (q.lesson == l) qs.add(q);
    Collections.shuffle(qs);
    begin(qs, Q.LESSONS[l], l);
  }

  void startMixed() {
    List<Q> qs = new ArrayList<>(all);
    Collections.shuffle(qs);
    begin(new ArrayList<>(qs.subList(0, Math.min(15, qs.size()))), "اختبار شامل", -1);
  }

  void startReview() {
    Set<String> wr = sp.getStringSet("wrong", new HashSet<String>());
    List<Q> qs = new ArrayList<>();
    for (Q q : all) if (wr.contains(String.valueOf(q.id))) qs.add(q);
    if (qs.isEmpty()) return;
    Collections.shuffle(qs);
    begin(qs, "مراجعة الأخطاء", -2);
  }

  void begin(List<Q> qs, String title, int lesson) {
    quiz = qs; quizTitle = title; quizLesson = lesson; pos = 0; score = 0;
    question();
  }

  void question() {
    answered = false;
    final Q q = quiz.get(pos);
    List<String> o = new ArrayList<>();
    o.add(q.right);
    for (String w : q.wrong) o.add(w);
    Collections.shuffle(o, new Random());
    opts = o.toArray(new String[0]);

    LinearLayout p = page();
    LinearLayout top = new LinearLayout(this);
    top.setOrientation(LinearLayout.HORIZONTAL);
    top.addView(tv(quizTitle, 16, TEAL, true), new LinearLayout.LayoutParams(0, -2, 1f));
    top.addView(tv("سؤال " + ar(pos + 1) + " من " + ar(quiz.size()), 15, MUTED, false));
    p.addView(top, lp(0));

    LinearLayout bar = new LinearLayout(this);
    bar.setBackground(box(0xFFEDE5CF, 0, 4));
    View fill = new View(this);
    fill.setBackground(box(GOLD, 0, 4));
    bar.addView(fill, new LinearLayout.LayoutParams(0, dp(8), (float) (pos + 1) / quiz.size()));
    View rest = new View(this);
    bar.addView(rest, new LinearLayout.LayoutParams(0, dp(8), 1f - (float) (pos + 1) / quiz.size()));
    p.addView(bar, lp(10));

    LinearLayout qc = card(CARD, LINE);
    qc.addView(tv(q.text, 21, INK, true));
    p.addView(qc, lp(16));

    final TextView[] btns = new TextView[4];
    final LinearLayout fb = new LinearLayout(this);
    fb.setOrientation(LinearLayout.VERTICAL);
    for (int i = 0; i < 4; i++) {
      final int idx = i;
      TextView b = tv(opts[i], 18, INK, false);
      b.setBackground(box(CARD, LINE, 14));
      b.setPadding(dp(16), dp(14), dp(16), dp(14));
      b.setOnClickListener(v -> answer(q, idx, btns, fb));
      btns[i] = b;
      p.addView(b, lp(10));
    }
    p.addView(fb, lp(14));
    show(p);
  }

  void answer(Q q, int idx, TextView[] btns, LinearLayout fb) {
    if (answered) return;
    answered = true;
    boolean ok = opts[idx].equals(q.right);
    if (ok) score++;
    Set<String> wr = new HashSet<>(sp.getStringSet("wrong", new HashSet<String>()));
    if (ok) wr.remove(String.valueOf(q.id)); else wr.add(String.valueOf(q.id));
    sp.edit().putStringSet("wrong", wr)
        .putInt("answered", sp.getInt("answered", 0) + 1)
        .putInt("correct", sp.getInt("correct", 0) + (ok ? 1 : 0)).apply();
    for (int i = 0; i < 4; i++) {
      if (opts[i].equals(q.right)) { btns[i].setBackground(box(GOODBG, GOOD, 14)); btns[i].setTypeface(Typeface.DEFAULT_BOLD); }
      else if (i == idx) btns[i].setBackground(box(BADBG, BAD, 14));
    }
    LinearLayout c = card(ok ? GOODBG : BADBG, ok ? GOOD : BAD);
    c.addView(tv(ok ? "إجابة صحيحة" : "إجابة غلط. الصح: " + q.right, 17, ok ? GOOD : BAD, true));
    c.addView(tv(q.expl, 16, INK, false), lp(6));
    fb.addView(c, lp(0));
    boolean last = pos == quiz.size() - 1;
    fb.addView(button(last ? "شوف نتيجتك" : "التالي", TEAL, Color.WHITE, v -> {
      if (last) result(); else { pos++; question(); }
    }), lp(12));
  }

  void result() {
    int n = quiz.size();
    if (quizLesson >= 0 && score > sp.getInt("best" + quizLesson, -1)) sp.edit().putInt("best" + quizLesson, score).apply();
    int pct = Math.round(100f * score / n);
    String msg = pct == 100 ? "ممتاز! كل إجاباتك صح." : pct >= 80 ? "شاطر جدًا. كمّل كده." : pct >= 50 ? "كويس. راجع الأخطاء وجرّب تاني." : "محتاج مراجعة بسيطة. اقرأ الشرح وجرّب تاني.";
    LinearLayout p = page();
    p.setGravity(Gravity.CENTER_HORIZONTAL);
    p.addView(tv("نتيجتك", 20, MUTED, true), lp(30));
    TextView big = tv(ar(score) + " من " + ar(n), 44, TEAL, true);
    big.setGravity(Gravity.CENTER);
    p.addView(big, lp(10));
    TextView pc = tv(ar(pct) + "٪", 22, GOLD, true);
    pc.setGravity(Gravity.CENTER);
    p.addView(pc, lp(2));
    TextView m = tv(msg, 18, INK, false);
    m.setGravity(Gravity.CENTER);
    p.addView(m, lp(16));
    final int ql = quizLesson;
    p.addView(button("جرّب تاني", GOLD, INK, v -> {
      if (ql >= 0) startLesson(ql); else if (ql == -1) startMixed(); else startReview();
    }), lp(30));
    p.addView(button("الرئيسية", TEAL, Color.WHITE, v -> home()), lp(10));
    quiz = null;
    show(p);
  }
}
