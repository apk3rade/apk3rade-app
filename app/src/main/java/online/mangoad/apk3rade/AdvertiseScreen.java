package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.content.Context;
import android.graphics.*;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.*;

import java.util.*;

/**
 * «أعلن معنا» — the store's advertisers offer, native.
 * Copy, formats and the request fields mirror the store's own /advertise page; no price is shown or
 * computed anywhere because pricing is the owner's call. The request is posted through Adv, so it
 * lands in the same admin inbox the site's form feeds.
 */
final class AdvertiseScreen extends Screen {
  @Override boolean top() { return true; }

  static final String[][] FORMATS = {
    {"بانر داخل التطبيق", "شريط ثابت داخل شاشة التطبيق يظهر أثناء الاستخدام، ويبقى أمام المستخدم مدة أطول من الإعلان العابر.", "داخل التطبيقات فقط", "banner"},
    {"إعلان بملء الشاشة", "شاشة كاملة عند نقطة انتقال داخل التطبيق مع زر إغلاق واضح. أقوى الصيغ ظهوراً، وعدد مرات ظهوره محدود.", "داخل التطبيقات فقط", "full"},
    {"بانر داخل المقال", "مساحة داخل مقالات المدونة والدليل بين فقرات المحتوى، لجمهور يقرأ عن التطبيقات والأدوات.", "داخل مقالات الموقع", "article"},
    {"العمود الجانبي على الكمبيوتر", "مساحة ثابتة بجانب المحتوى في صفحة التطبيق وصفحة التحميل، تظهر على الشاشات الكبيرة فقط.", "سطح المكتب فقط", "rail"},
  };
  static final String[][] STEPS = {
    {"ترسل الطلب", "تختار الصيغ والتطبيقات وتكتب وسيلة تواصل تتابعها فعلاً."},
    {"نرد بالسعر والمواعيد", "نراجع الطلب ونرد عليك بسعر محدد والمدة المتاحة للصيغة التي اخترتها."},
    {"الحجز بعد الموافقة", "إذا وافقت على السعر والمواعيد نبدأ التجهيز. قبل الموافقة لا يوجد أي التزام."},
  };

  final Set<String> picked = new LinkedHashSet<>();
  final Set<String> pickedApps = new LinkedHashSet<>();
  final List<String> appNames = new ArrayList<>();
  EditText fName, fContact, fCompany, fDates, fBudget, fDetails;
  TextView appSummary, submit, errLine;
  LinearLayout formSlot, chipSlot;
  boolean busy;

  @Override View create() {
    Context c = a;
    LinearLayout page = U.col(c);
    page.addView(U.appBar(c, "أعلن معنا", () -> a.pop(), 0, null));
    ScrollView sv = new ScrollView(c); sv.setClipToPadding(false);
    LinearLayout col = U.col(c); col.setPadding(T.dp(c, 16), 0, T.dp(c, 16), T.dp(c, 28));

    col.addView(hero(c), U.lpm(-1, -2, 4));
    label(col, "الصيغ الإعلانية");
    LinearLayout formats = U.col(c);
    for (int i = 0; i < FORMATS.length; i++) formats.addView(formatCard(c, FORMATS[i]), U.lpm(-1, -2, i == 0 ? 0 : 10));
    col.addView(formats, U.lp(-1, -2));

    label(col, "كيف يسير الطلب");
    LinearLayout steps = U.col(c); steps.setBackground(U.bg(c, T.surface, 16, T.line)); Cards.round(steps, 16);
    for (int i = 0; i < STEPS.length; i++) {
      if (i > 0) steps.addView(U.divider(c, 56));
      steps.addView(stepRow(c, i + 1, STEPS[i][0], STEPS[i][1]));
    }
    col.addView(steps, U.lp(-1, -2));

    label(col, "طلب عرض سعر");
    formSlot = U.col(c); col.addView(formSlot, U.lp(-1, -2));
    formSlot.addView(form(c));

    TextView foot = U.tv(c, "إرسال النموذج طلب عرض سعر فقط. لا يُعد حجزاً، ولا يترتب عليه أي مبلغ. نرد على وسيلة التواصل التي تكتبها أعلاه.", 12.5f, T.muted, 400, 19);
    foot.setPadding(T.dp(c, 4), T.dp(c, 12), T.dp(c, 4), 0);
    col.addView(foot);

    sv.addView(col); page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
    Net.async(Adv::apps, new Net.Cb<List<String>>() {
      public void ok(List<String> l) { appNames.clear(); appNames.addAll(l); if (appSummary != null) appSummary.setText(appLine()); }
      public void fail(String e) { }
    });
    return page;
  }

  void label(LinearLayout col, String s) {
    TextView t = U.tv(a, s, 13, T.muted, 500, 18);
    t.setPadding(T.dp(a, 4), 0, 0, T.dp(a, 8));
    col.addView(t, U.lpm(-2, -2, 22));
  }

  View hero(Context c) {
    LinearLayout box = U.col(c);
    box.setPadding(T.dp(c, 18), T.dp(c, 18), T.dp(c, 18), T.dp(c, 18));
    box.setBackground(U.bg(c, T.tint, 18, 0)); Cards.round(box, 18);
    TextView h = U.tv(c, "أعلن داخل متجر إيبك عربي وفي تطبيقاته", 20, T.text, 700, 28);
    box.addView(h);
    TextView p = U.tv(c, "إعلانك يظهر لجمهور يبحث فعلاً عن تطبيقات أندرويد عربية، وليس لزائر عابر.", 14.5f, T.muted, 400, 22);
    p.setPadding(0, T.dp(c, 8), 0, 0); box.addView(p);
    LinearLayout chipRow = U.row(c); chipRow.setPadding(0, T.dp(c, 14), 0, 0);
    TextView chip = U.tv(c, "لا ننشر أسعاراً جاهزة", 12.5f, T.link, 600, 18);
    chip.setPadding(T.dp(c, 10), T.dp(c, 5), T.dp(c, 10), T.dp(c, 5));
    chip.setBackground(U.bg(c, T.surface, 999, T.line)); chipRow.addView(chip);
    box.addView(chipRow);
    return box;
  }

  View formatCard(Context c, String[] f) {
    LinearLayout card = U.col(c);
    card.setBackground(U.bg(c, T.surface, 16, T.line)); Cards.round(card, 16);
    card.setPadding(T.dp(c, 14), T.dp(c, 14), T.dp(c, 14), T.dp(c, 14));
    Preview pv = new Preview(c, f[3]);
    card.addView(pv, new LinearLayout.LayoutParams(-1, T.dp(c, 200)));
    LinearLayout head = U.row(c); head.setPadding(0, T.dp(c, 12), 0, 0);
    TextView t = U.tv(c, f[0], 16, T.text, 700, 22);
    head.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    TextView scope = U.tv(c, f[2], 11.5f, T.muted, 500, 16);
    scope.setPadding(T.dp(c, 9), T.dp(c, 3), T.dp(c, 9), T.dp(c, 3));
    scope.setBackground(U.bg(c, T.elevated, 999, 0)); head.addView(scope);
    card.addView(head);
    TextView d = U.tv(c, f[1], 13.5f, T.muted, 400, 21);
    d.setPadding(0, T.dp(c, 6), 0, 0); card.addView(d);
    return card;
  }

  View stepRow(Context c, int n, String title, String text) {
    LinearLayout r = U.row(c); r.setPadding(T.dp(c, 14), T.dp(c, 12), T.dp(c, 14), T.dp(c, 12));
    r.setGravity(Gravity.TOP);
    FrameLayout num = new FrameLayout(c); num.setBackground(U.bg(c, T.tint, 999, 0));
    TextView nt = U.tv(c, String.valueOf(n), 14, T.link, 700); nt.setGravity(Gravity.CENTER);
    num.addView(nt, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
    r.addView(num, new LinearLayout.LayoutParams(T.dp(c, 30), T.dp(c, 30)));
    LinearLayout m = U.col(c); m.setPadding(T.dp(c, 12), 0, 0, 0);
    m.addView(U.tv(c, title, 15, T.text, 600, 21));
    TextView d = U.tv(c, text, 13, T.muted, 400, 20); d.setPadding(0, T.dp(c, 3), 0, 0); m.addView(d);
    r.addView(m, new LinearLayout.LayoutParams(0, -2, 1));
    return r;
  }

  EditText field(Context c, String hint, int type, boolean multi) {
    EditText e = new EditText(c);
    e.setHint(hint); e.setHintTextColor(T.muted); e.setTextColor(T.text); e.setTextSize(15); e.setTypeface(T.face(400));
    e.setBackground(null); e.setSingleLine(!multi);
    e.setInputType(type);
    e.setPadding(0, 0, 0, 0); e.setIncludeFontPadding(false);
    e.setImeOptions(EditorInfo.IME_ACTION_NEXT);
    return e;
  }

  View fieldBlock(Context c, String label, EditText e, int heightDp) {
    LinearLayout b = U.col(c);
    b.setPadding(T.dp(c, 14), T.dp(c, 10), T.dp(c, 14), T.dp(c, 10));
    b.setBackground(U.bg(c, T.surface, 14, T.line));
    b.addView(U.tv(c, label, 12.5f, T.muted, 500, 18));
    b.addView(e, U.lpm(-1, T.dp(c, heightDp), 4));
    return b;
  }

  View form(Context c) {
    LinearLayout box = U.col(c);
    fName = field(c, "اسمك أو اسم الشركة", InputType.TYPE_CLASS_TEXT, false);
    fContact = field(c, "email@example.com أو @username", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, false);
    fCompany = field(c, "ما الذي تعلن عنه؟", InputType.TYPE_CLASS_TEXT, false);
    fDates = field(c, "مثال: أسبوعان يبدآن أول الشهر القادم", InputType.TYPE_CLASS_TEXT, false);
    fBudget = field(c, "اتركه فارغاً إن أردت أن نقترح نحن الأنسب", InputType.TYPE_CLASS_TEXT, false);
    fDetails = field(c, "ما الذي تعلن عنه، الجمهور المستهدف، وأي تفاصيل تساعدنا في التسعير.", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE, true);
    fDetails.setGravity(Gravity.TOP | Gravity.START);
    fDetails.setImeOptions(EditorInfo.IME_ACTION_DONE);
    // The store's own form caps these fields; match it so a long paste fails here, not silently on the server.
    fName.setFilters(new InputFilter[]{new InputFilter.LengthFilter(80)});
    fContact.setFilters(new InputFilter[]{new InputFilter.LengthFilter(120)});
    fDetails.setFilters(new InputFilter[]{new InputFilter.LengthFilter(2000)});

    box.addView(fieldBlock(c, "الاسم", fName, 30), U.lp(-1, -2));
    box.addView(fieldBlock(c, "وسيلة التواصل للرد عليك", fContact, 30), U.lpm(-1, -2, 10));
    box.addView(fieldBlock(c, "النشاط أو الموقع (اختياري)", fCompany, 30), U.lpm(-1, -2, 10));
    box.addView(fieldBlock(c, "الفترة المطلوبة (اختياري)", fDates, 30), U.lpm(-1, -2, 10));
    box.addView(fieldBlock(c, "ميزانية تقريبية (اختياري)", fBudget, 30), U.lpm(-1, -2, 10));

    TextView pl = U.tv(c, "الصيغ التي تهمك", 13, T.text, 600, 20);
    pl.setPadding(T.dp(c, 4), T.dp(c, 18), 0, T.dp(c, 8)); box.addView(pl);
    chipSlot = U.col(c); box.addView(chipSlot, U.lp(-1, -2));
    renderChips();

    TextView al = U.tv(c, "التطبيقات التي تريد الظهور فيها", 13, T.text, 600, 20);
    al.setPadding(T.dp(c, 4), T.dp(c, 18), 0, T.dp(c, 8)); box.addView(al);
    LinearLayout apRow = U.row(c);
    apRow.setPadding(T.dp(c, 14), T.dp(c, 12), T.dp(c, 14), T.dp(c, 12));
    apRow.setBackground(U.bg(c, T.surface, 14, T.line)); Cards.round(apRow, 14);
    appSummary = U.tv(c, appLine(), 14, T.muted, 400, 20);
    apRow.addView(appSummary, new LinearLayout.LayoutParams(0, -2, 1));
    apRow.addView(U.icon(c, R.drawable.ic_chev_left, T.muted, 16));
    apRow.setOnClickListener(v -> pickApps());
    U.press(apRow);
    box.addView(apRow, U.lpm(-1, -2, 10));

    box.addView(fieldBlock(c, "تفاصيل الطلب", fDetails, 96), U.lpm(-1, -2, 10));

    errLine = U.tv(c, "", 13, T.danger, 500, 19);
    errLine.setPadding(T.dp(c, 4), T.dp(c, 10), 0, 0); errLine.setVisibility(View.GONE);
    box.addView(errLine);

    submit = U.button(c, "إرسال طلب عرض السعر", 0, false, v -> send());
    box.addView(submit, U.lpm(-1, T.dp(c, 50), 14));
    return box;
  }

  void renderChips() {
    if (chipSlot == null) return;
    Context c = a; chipSlot.removeAllViews();
    LinearLayout row = null; int n = 0;
    for (int i = 0; i < FORMATS.length; i++) {
      final String name = FORMATS[i][0];
      if (row == null) { row = U.row(c); chipSlot.addView(row, U.lpm(-1, -2, n == 0 ? 0 : 8)); n = 0; }
      TextView chip = U.chip(c, name, picked.contains(name), v -> { if (picked.contains(name)) picked.remove(name); else picked.add(name); renderChips(); });
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
      p.setMarginEnd(T.dp(c, 8));
      row.addView(chip, p);
      if (++n == 2) row = null;
    }
  }

  String appLine() {
    if (pickedApps.isEmpty()) return "لم تحدد بعد — اضغط للاختيار";
    if (pickedApps.contains(Adv.ALL_APPS)) return "كل التطبيقات المتاحة";
    if (pickedApps.size() == 1) return pickedApps.iterator().next();
    return pickedApps.size() + " تطبيقات مختارة";
  }

  void pickApps() {
    Context c = a;
    final List<String> all = new ArrayList<>();
    all.add(Adv.ALL_APPS);
    all.addAll(appNames);
    final boolean[] on = new boolean[all.size()];
    for (int i = 0; i < all.size(); i++) on[i] = pickedApps.contains(all.get(i));
    new android.app.AlertDialog.Builder(c)
      .setTitle("التطبيقات التي تريد الظهور فيها")
      .setMultiChoiceItems(all.toArray(new String[0]), on, (d, which, checked) -> on[which] = checked)
      .setNegativeButton("إلغاء", null)
      .setPositiveButton("تم", (d, w) -> {
        pickedApps.clear();
        for (int i = 0; i < all.size(); i++) if (on[i]) pickedApps.add(all.get(i));
        if (appSummary != null) appSummary.setText(appLine());
      })
      .show();
  }

  void send() {
    if (busy) return;
    Context c = a;
    String name = fName.getText().toString().trim();
    String contact = fContact.getText().toString().trim();
    String details = fDetails.getText().toString().trim();
    if (name.isEmpty()) { showErr("اكتب الاسم أو اسم الشركة"); return; }
    if (contact.isEmpty()) { showErr("اكتب وسيلة تواصل نرد عليها"); return; }
    if (picked.isEmpty()) { showErr("اختر صيغة إعلانية واحدة على الأقل"); return; }
    if (details.length() < 10) { showErr("اكتب تفاصيل الطلب"); return; }
    final Adv.Req r = new Adv.Req();
    r.name = name; r.contact = contact;
    r.company = fCompany.getText().toString().trim();
    r.dates = fDates.getText().toString().trim();
    r.budget = fBudget.getText().toString().trim();
    r.details = details;
    r.placements.addAll(picked);
    r.apps.addAll(pickedApps);
    busy = true; hideErr();
    submit.setText("جارٍ الإرسال..."); submit.setAlpha(0.6f);
    Net.async(() -> Adv.submit(r), new Net.Cb<String>() {
      public void ok(String err) {
        busy = false;
        if (err == null) { done(); return; }
        submit.setText("إرسال طلب عرض السعر"); submit.setAlpha(1f); showErr(err);
      }
      public void fail(String e) {
        busy = false;
        submit.setText("إرسال طلب عرض السعر"); submit.setAlpha(1f);
        showErr("لم يصل الطلب. تحقق من الاتصال وحاول مرة أخرى.");
      }
    });
  }

  void showErr(String s) { errLine.setText(s); errLine.setVisibility(View.VISIBLE); }
  void hideErr() { errLine.setVisibility(View.GONE); }

  /** The request is in the admin inbox; the form is replaced so nothing is sent twice. */
  void done() {
    Context c = a;
    formSlot.removeAllViews();
    LinearLayout ok = U.col(c);
    ok.setPadding(T.dp(c, 18), T.dp(c, 20), T.dp(c, 18), T.dp(c, 20));
    ok.setBackground(U.bg(c, T.tint, 18, 0)); Cards.round(ok, 18);
    FrameLayout badge = new FrameLayout(c); badge.setBackground(U.bg(c, T.primary, 999, 0));
    badge.addView(U.icon(c, R.drawable.ic_check, T.onPrimary, 22), new FrameLayout.LayoutParams(T.dp(c, 22), T.dp(c, 22), Gravity.CENTER));
    ok.addView(badge, new LinearLayout.LayoutParams(T.dp(c, 48), T.dp(c, 48)));
    TextView t = U.tv(c, "وصل طلبك إلى إدارة المتجر", 18, T.text, 700, 26);
    t.setPadding(0, T.dp(c, 14), 0, 0); ok.addView(t);
    TextView d = U.tv(c, "الطلب ليس حجزاً: سنرد على وسيلة التواصل التي كتبتها بالسعر والمدة المتاحة.", 14, T.muted, 400, 22);
    d.setPadding(0, T.dp(c, 6), 0, 0); ok.addView(d);
    TextView again = U.button(c, "إرسال طلب آخر", 1, true, v -> { formSlot.removeAllViews(); formSlot.addView(form(c)); });
    LinearLayout.LayoutParams lp = U.lpm(-2, T.dp(c, 36), 14); lp.gravity = Gravity.START;
    ok.addView(again, lp);
    formSlot.addView(ok);
    formSlot.requestLayout();
  }

  /** A to-scale picture of the surface each format really lives on, drawn in the store's own look. */
  static final class Preview extends View {
    final String kind;
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
    Preview(Context c, String kind) { super(c); this.kind = kind; setBackground(U.bg(c, T.elevated, 12, 0)); }

    float d(float v) { return T.dp(getContext(), v); }
    void box(Canvas cv, float l, float t, float r, float b, float rad, int color) {
      p.setStyle(Paint.Style.FILL); p.setColor(color); cv.drawRoundRect(l, t, r, b, rad, rad, p);
    }
    void frame(Canvas cv, float l, float t, float r, float b, float rad, int color) {
      s.setStyle(Paint.Style.STROKE); s.setStrokeWidth(d(1)); s.setStrokeCap(Paint.Cap.BUTT); s.setColor(color);
      cv.drawRoundRect(l, t, r, b, rad, rad, s);
    }
    void dot(Canvas cv, float x, float y, float rad, int color) { p.setStyle(Paint.Style.FILL); p.setColor(color); cv.drawCircle(x, y, rad, p); }

    @Override protected void onDraw(Canvas cv) {
      float w = getWidth(), h = getHeight();
      if ("banner".equals(kind)) appPhone(cv, w, h, true);
      else if ("full".equals(kind)) appPhone(cv, w, h, false);
      else if ("article".equals(kind)) article(cv, w, h);
      else desktop(cv, w, h);
    }

    /** A phone at a real 9:19 ratio. Banner: our own feed, with the ad card where it really sits. Full: the takeover. */
    void appPhone(Canvas cv, float w, float h, boolean banner) {
      float pad = d(9), ph = h - pad * 2, pw = ph * 0.52f;
      float x = (w - pw) / 2, y = pad, ix = x + d(4), iw = pw - d(8), iy = y + d(10);
      box(cv, x, y, x + pw, y + ph, d(13), T.surface);
      frame(cv, x, y, x + pw, y + ph, d(13), T.line);
      box(cv, x + pw / 2 - d(9), y + d(4), x + pw / 2 + d(9), y + d(6), d(2), T.line);
      if (banner) {
        box(cv, ix, iy, ix + d(10), iy + d(10), d(3), T.tint);
        box(cv, ix + d(14), iy + d(1.5f), ix + d(14) + iw * 0.34f, iy + d(4), d(1.5f), T.line);
        box(cv, ix + d(14), iy + d(6), ix + d(14) + iw * 0.20f, iy + d(8), d(1), T.line);
        iy += d(16);
        float bh = iw * 0.62f;                        // creative + caption, as AdSlot draws it
        box(cv, ix, iy, ix + iw, iy + bh, d(6), T.surface);
        frame(cv, ix, iy, ix + iw, iy + bh, d(6), T.line);
        box(cv, ix + d(2), iy + d(2), ix + iw - d(2), iy + bh * 0.64f, d(4), T.tint);
        box(cv, ix + iw * 0.58f, iy + bh * 0.10f, ix + iw * 0.94f, iy + bh * 0.50f, d(3), T.primary);
        box(cv, ix + d(6), iy + bh * 0.74f, ix + d(6) + iw * 0.34f, iy + bh * 0.86f, d(1.5f), T.line);
        box(cv, ix + iw - d(26), iy + bh * 0.72f, ix + iw - d(6), iy + bh * 0.88f, d(3), T.elevated);
        iy += bh + d(7);
        for (int i = 0; i < 3; i++) {
          float ch = d(21);
          if (iy + ch > y + ph - d(15)) break;
          box(cv, ix, iy, ix + iw, iy + ch, d(6), T.bg);
          frame(cv, ix, iy, ix + iw, iy + ch, d(6), T.line);
          box(cv, ix + d(5), iy + d(5.5f), ix + d(15), iy + d(15.5f), d(3), T.tint);
          box(cv, ix + d(19), iy + d(6), ix + d(19) + iw * 0.44f, iy + d(9), d(1.5f), T.line);
          box(cv, ix + d(19), iy + d(11.5f), ix + d(19) + iw * 0.28f, iy + d(14), d(1.2f), T.line);
          iy += ch + d(6);
        }
        // bottom nav
        float ny = y + ph - d(9);
        box(cv, ix, ny - d(4), ix + iw, y + ph - d(4), d(4), T.bg);
        for (int i = 0; i < 4; i++) dot(cv, ix + iw * (0.16f + i * 0.226f), ny + d(1.5f), d(2), i == 0 ? T.primary : T.line);
      } else {
        float ch = (y + ph - iy) * 0.60f;             // creative
        box(cv, ix, iy, ix + iw, iy + ch, d(6), T.tint);
        dot(cv, ix + iw / 2, iy + ch * 0.40f, iw * 0.13f, T.primary);
        box(cv, ix + iw * 0.20f, iy + ch * 0.62f, ix + iw * 0.80f, iy + ch * 0.70f, d(2), T.line);
        box(cv, ix + iw * 0.30f, iy + ch * 0.75f, ix + iw * 0.70f, iy + ch * 0.82f, d(2), T.line);
        // close button: top-END, which is the left side in Arabic
        float cr = d(9), cx = ix + cr + d(3), cy = iy + cr + d(3);
        dot(cv, cx, cy, cr, 0x99000000);
        s.setStyle(Paint.Style.STROKE); s.setStrokeWidth(d(1.5f)); s.setStrokeCap(Paint.Cap.ROUND); s.setColor(0xFFFFFFFF);
        float k = cr * 0.36f;
        cv.drawLine(cx - k, cy - k, cx + k, cy + k, s); cv.drawLine(cx + k, cy - k, cx - k, cy + k, s);
        s.setStrokeCap(Paint.Cap.BUTT);
        // bottom panel: tag, title, one green button
        float py = iy + ch + d(5), pb = y + ph - d(5);
        box(cv, ix, py, ix + iw, pb, d(6), T.elevated);
        box(cv, ix + iw - d(24), py + d(5), ix + iw - d(5), py + d(11), d(3), T.surface);
        box(cv, ix + d(5), py + d(16), ix + iw - d(5), py + d(20), d(2), T.line);
        box(cv, ix + d(5), py + d(24), ix + d(5) + iw * 0.45f, py + d(27), d(1.5f), T.line);
        box(cv, ix + d(5), pb - d(15), ix + iw - d(5), pb - d(3), d(4), T.primary);
      }
    }

    /** A reading page: headline, paragraphs, and the banner sitting in the flow between them. */
    void article(Canvas cv, float w, float h) {
      float pad = d(9), x = pad, y = pad, r = w - pad, b = h - pad;
      box(cv, x, y, r, b, d(10), T.surface);
      frame(cv, x, y, r, b, d(10), T.line);
      float cy = y + d(7);
      for (int i = 0; i < 3; i++) dot(cv, x + d(11) + i * d(6), cy + d(2), d(1.6f), T.line);
      box(cv, x + d(34), cy - d(1), r - d(11), cy + d(5), d(3), T.bg);
      float ix = x + d(13), iw = (r - d(13)) - ix, ty = y + d(19);
      box(cv, ix, ty, ix + iw * 0.84f, ty + d(6), d(2), T.line);
      box(cv, ix, ty + d(9), ix + iw * 0.52f, ty + d(14), d(2), T.line);
      float py = ty + d(21);
      for (int i = 0; i < 4; i++) { float lw = i == 3 ? iw * 0.60f : iw; box(cv, ix, py, ix + lw, py + d(3), d(1.5f), T.line); py += d(6.5f); }
      py += d(4);
      float bh = iw * 0.155f + d(7);
      box(cv, ix, py, ix + iw, py + bh, d(4), T.tint);
      box(cv, ix + iw * 0.60f, py + bh * 0.20f, ix + iw * 0.94f, py + bh * 0.80f, d(2), T.primary);
      box(cv, ix + d(5), py + bh * 0.28f, ix + d(5) + iw * 0.34f, py + bh * 0.44f, d(1.5f), T.line);
      box(cv, ix + d(5), py + bh * 0.56f, ix + d(5) + iw * 0.22f, py + bh * 0.72f, d(1.5f), T.line);
      py += bh + d(6);
      for (int i = 0; i < 3 && py + d(3) < b - d(7); i++) { float lw = i == 2 ? iw * 0.48f : iw; box(cv, ix, py, ix + lw, py + d(3), d(1.5f), T.line); py += d(6.5f); }
    }

    /** A desktop browser: the reading column, and the 300x250 rail in the gutter beside it. */
    void desktop(Canvas cv, float w, float h) {
      float pad = d(9), x = pad, y = pad, r = w - pad, b = h - pad;
      box(cv, x, y, r, b, d(10), T.surface);
      frame(cv, x, y, r, b, d(10), T.line);
      float cy = y + d(7);
      for (int i = 0; i < 3; i++) dot(cv, x + d(11) + i * d(6), cy + d(2), d(1.6f), T.line);
      box(cv, x + d(34), cy - d(1), r - d(11), cy + d(5), d(3), T.bg);
      float top = y + d(18), bot = b - d(11), avail = bot - top;
      float railW = (r - x) * 0.21f, railH = railW * 250f / 300f;
      float colR = r - d(13), colW = (r - x) - d(26) - railW - d(10), colL = colR - colW;
      float py = top;
      box(cv, colR - colW * 0.62f, py, colR, py + d(7), d(2), T.line); py += d(13);
      for (int i = 0; i < 3; i++) { box(cv, colL, py, colR - (i == 2 ? colW * 0.40f : 0), py + d(3), d(1.5f), T.line); py += d(6.5f); }
      py += d(4);
      float hh = avail * 0.28f;
      box(cv, colL, py, colR, py + hh, d(4), T.bg);
      frame(cv, colL, py, colR, py + hh, d(4), T.line);
      box(cv, colR - colW * 0.46f, py + hh * 0.20f, colR - d(4), py + hh * 0.78f, d(3), T.tint);
      py += hh + d(6);
      float chh = avail * 0.20f, cw = (colW - d(8)) / 2;
      for (int i = 0; i < 2; i++) {
        float cx0 = colR - cw - i * (cw + d(8));
        box(cv, cx0, py, cx0 + cw, py + chh, d(4), T.bg);
        frame(cv, cx0, py, cx0 + cw, py + chh, d(4), T.line);
        box(cv, cx0 + cw - d(11), py + d(4), cx0 + cw - d(4), py + d(11), d(2), T.tint);
        box(cv, cx0 + d(4), py + chh * 0.58f, cx0 + cw * 0.62f, py + chh * 0.58f + d(3), d(1.5f), T.line);
        box(cv, cx0 + d(4), py + chh * 0.76f, cx0 + cw * 0.40f, py + chh * 0.76f + d(2.5f), d(1.2f), T.line);
      }
      py += chh + d(7);
      for (int i = 0; py + d(3) < bot - d(1); i++) { box(cv, colL, py, colR - (i % 3 == 2 ? colW * 0.45f : 0), py + d(3), d(1.5f), T.line); py += d(6.5f); }
      // the rail, in the gutter beside the column
      float rx = x + d(11), ry = top + d(8);
      box(cv, rx, ry, rx + railW, ry + railH, d(4), T.tint);
      box(cv, rx + railW * 0.55f, ry + railH * 0.16f, rx + railW * 0.92f, ry + railH * 0.60f, d(3), T.primary);
      box(cv, rx + d(5), ry + railH * 0.70f, rx + d(5) + railW * 0.55f, ry + railH * 0.80f, d(1.5f), T.line);
      box(cv, rx + d(5), ry + railH * 0.85f, rx + d(5) + railW * 0.35f, ry + railH * 0.93f, d(1.5f), T.line);
    }
  }
}
