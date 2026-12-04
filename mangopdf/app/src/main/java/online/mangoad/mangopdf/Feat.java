package online.mangoad.mangopdf;

import java.util.ArrayList;
import java.util.List;

/**
 * The 50 features added in 1.1: 25 free in the Lite build, 25 in the Gold build.
 * Each entry is one working tool or one reader feature, not a label.
 */
public final class Feat {
  public static final int KIND_TOOL = 0, KIND_VIEW = 1;

  // free document tools
  public static final int TXT = 101, STATS = 102, ROT_ALL = 103, REVERSE = 104, BLANKS = 105,
      CROP = 106, SPLIT_N = 107, RANGES = 108, STAMP_IMG = 109, TITLE = 110;
  // free reader features
  public static final int TOC = 121, MARKS = 122, GRID = 123, COPY_TEXT = 124, PROPS = 125,
      ROT_PAGE = 126, SHARE_PAGE = 127, COPY_PAGE = 128, FIND_LIST = 129, ZOOM_SET = 130,
      AUTOSCROLL = 131, BRIGHT = 132, AWAKE = 133, ORIENT = 134, SPREAD = 135;
  // gold document tools
  public static final int FORM = 201, FLATTEN = 202, BLANK_IN = 203, INSERT = 204, REPLACE = 205,
      DUPLICATE = 206, NUP = 207, BOOKLET = 208, RESIZE = 209, CROP_SIDES = 210, HEADFOOT = 211,
      BATES = 212, WM_IMAGE = 213, STRIP = 214, NOTE = 215, LINK = 216, FREE_TEXT = 217,
      EXTRACT_IMG = 218, ATTACH = 219, UNATTACH = 220, PERMS = 221, LABELS = 222,
      MERGE_RANGES = 223, SPLIT_SIZE = 224, SIG_LIB = 225;

  public final int id, icon, kind;
  public final String name, desc;
  public final boolean gold;

  private Feat(int id, int icon, String name, String desc, boolean gold, int kind) {
    this.id = id; this.icon = icon; this.name = name; this.desc = desc; this.gold = gold; this.kind = kind;
  }

  public boolean locked() { return gold && !Gold.unlocked(); }

  private static List<Feat> all;

  public static synchronized List<Feat> all() {
    if (all != null) return all;
    List<Feat> l = new ArrayList<>();
    // ---- free tools
    l.add(new Feat(TXT, R.drawable.ic_description, "استخراج النص", "حوّل نص المستند إلى ملف نصي", false, KIND_TOOL));
    l.add(new Feat(STATS, R.drawable.ic_text_fields, "إحصاءات المستند", "الصفحات والكلمات ووقت القراءة", false, KIND_TOOL));
    l.add(new Feat(ROT_ALL, R.drawable.ic_rotate_right, "تدوير كل الصفحات", "أدر الملف كله بضغطة", false, KIND_TOOL));
    l.add(new Feat(REVERSE, R.drawable.ic_swap_vert, "عكس الترتيب", "اقلب ترتيب الصفحات من الآخر", false, KIND_TOOL));
    l.add(new Feat(BLANKS, R.drawable.ic_delete_sweep, "حذف الصفحات الفارغة", "تخلص من الصفحات بلا نص أو صور", false, KIND_TOOL));
    l.add(new Feat(CROP, R.drawable.ic_filter_alt, "قص الهوامش", "قلّم هوامش موحدة من كل الصفحات", false, KIND_TOOL));
    l.add(new Feat(SPLIT_N, R.drawable.ic_grid_view, "تقسيم كل عدد صفحات", "كل ٥ أو ١٠ صفحات في ملف", false, KIND_TOOL));
    l.add(new Feat(RANGES, R.drawable.ic_select_all, "استخراج نطاقات", "مثل ١-٣، ٥، ٨-١٠ في ملف واحد", false, KIND_TOOL));
    l.add(new Feat(STAMP_IMG, R.drawable.ic_image, "إضافة صورة أو شعار", "ضع شعارك على كل الصفحات", false, KIND_TOOL));
    l.add(new Feat(TITLE, R.drawable.ic_drive_file_rename_outline, "عنوان المستند", "غيّر العنوان الذي يظهر للملف", false, KIND_TOOL));
    // ---- free reader features
    l.add(new Feat(TOC, R.drawable.ic_format_list_numbered, "فهرس المستند", "انتقل بين الأقسام من الفهرس", false, KIND_VIEW));
    l.add(new Feat(MARKS, R.drawable.ic_sticky_note_2, "إشارات مرجعية", "علّم صفحاتك وارجع إليها", false, KIND_VIEW));
    l.add(new Feat(GRID, R.drawable.ic_view_agenda, "شبكة الصفحات", "كل الصفحات في شاشة واحدة", false, KIND_VIEW));
    l.add(new Feat(COPY_TEXT, R.drawable.ic_content_copy, "نسخ نص الصفحة", "انسخ نص الصفحة الحالية", false, KIND_VIEW));
    l.add(new Feat(PROPS, R.drawable.ic_info, "خصائص المستند", "النوع والمنتج والإصدار والمقاسات", false, KIND_VIEW));
    l.add(new Feat(ROT_PAGE, R.drawable.ic_rotate_right, "تدوير الصفحة", "أدر الصفحة الحالية وحدها", false, KIND_VIEW));
    l.add(new Feat(SHARE_PAGE, R.drawable.ic_share, "مشاركة الصفحة صورة", "أرسل الصفحة كصورة PNG", false, KIND_VIEW));
    l.add(new Feat(COPY_PAGE, R.drawable.ic_palette, "نسخ الصفحة صورة", "انسخ الصفحة لتلصقها في تطبيق آخر", false, KIND_VIEW));
    l.add(new Feat(FIND_LIST, R.drawable.ic_search, "نتائج البحث", "كل النتائج بمقتطف من كل صفحة", false, KIND_VIEW));
    l.add(new Feat(ZOOM_SET, R.drawable.ic_zoom_in, "نسب التكبير", "٥٠٪ و٧٥٪ و١٠٠٪ وملاءمة العرض", false, KIND_VIEW));
    l.add(new Feat(AUTOSCROLL, R.drawable.ic_arrow_downward, "تمرير تلقائي", "قراءة بلا لمس بسرعة تختارها", false, KIND_VIEW));
    l.add(new Feat(BRIGHT, R.drawable.ic_light_mode, "سطوع الشاشة", "اضبط سطوع القراءة", false, KIND_VIEW));
    l.add(new Feat(AWAKE, R.drawable.ic_visibility, "إبقاء الشاشة مضاءة", "الشاشة لا تنطفئ أثناء القراءة", false, KIND_VIEW));
    l.add(new Feat(ORIENT, R.drawable.ic_sync, "قفل الاتجاه", "ثبّت الشاشة طولي أو عرضي", false, KIND_VIEW));
    l.add(new Feat(SPREAD, R.drawable.ic_layers, "عرض صفحتين", "اقرأ صفحتين جنبًا إلى جنب", false, KIND_VIEW));
    // ---- gold tools
    l.add(new Feat(FORM, R.drawable.ic_handyman, "تعبئة النماذج", "املأ خانات النماذج داخل الملف", true, KIND_TOOL));
    l.add(new Feat(FLATTEN, R.drawable.ic_done_all, "تثبيت النماذج", "حوّل النموذج إلى نص ثابت", true, KIND_TOOL));
    l.add(new Feat(BLANK_IN, R.drawable.ic_add, "إدراج صفحة فارغة", "أضف صفحة في أي موضع", true, KIND_TOOL));
    l.add(new Feat(INSERT, R.drawable.ic_merge_type, "إدراج صفحات من ملف", "أدخل ملفًا آخر داخل الموضع", true, KIND_TOOL));
    l.add(new Feat(REPLACE, R.drawable.ic_refresh, "استبدال صفحة", "بدّل صفحة بصفحة من ملف آخر", true, KIND_TOOL));
    l.add(new Feat(DUPLICATE, R.drawable.ic_content_copy, "تكرار صفحة", "انسخ صفحة عدة مرات", true, KIND_TOOL));
    l.add(new Feat(NUP, R.drawable.ic_build, "عدة صفحات في ورقة", "٢ أو ٤ صفحات في كل ورقة", true, KIND_TOOL));
    l.add(new Feat(BOOKLET, R.drawable.ic_print, "ترتيب الكتيّب", "رتّب الصفحات للطي والطباعة", true, KIND_TOOL));
    l.add(new Feat(RESIZE, R.drawable.ic_fit_screen, "تغيير المقاس", "حوّل الصفحات إلى A4 أو A5 أو Letter", true, KIND_TOOL));
    l.add(new Feat(CROP_SIDES, R.drawable.ic_expand_more, "قص لكل حافة", "نسب مختلفة لكل حافة", true, KIND_TOOL));
    l.add(new Feat(HEADFOOT, R.drawable.ic_sort, "رأس وتذييل", "نص أعلى وأسفل مع رقم الصفحة", true, KIND_TOOL));
    l.add(new Feat(BATES, R.drawable.ic_format_list_numbered, "ترقيم بيتس", "ترقيم قانوني ببادئة وعدد خانات", true, KIND_TOOL));
    l.add(new Feat(WM_IMAGE, R.drawable.ic_branding_watermark, "علامة مائية بصورة", "ختم صورة أو شعار بشفافية", true, KIND_TOOL));
    l.add(new Feat(STRIP, R.drawable.ic_visibility_off, "إزالة التعليقات", "امسح كل الملاحظات والروابط", true, KIND_TOOL));
    l.add(new Feat(NOTE, R.drawable.ic_sticky_note_2, "ملاحظة لاصقة", "أضف ملاحظة قابلة للفتح", true, KIND_TOOL));
    l.add(new Feat(LINK, R.drawable.ic_open_in_new, "إضافة رابط", "اجعل جزءًا من الصفحة يفتح رابطًا", true, KIND_TOOL));
    l.add(new Feat(FREE_TEXT, R.drawable.ic_edit_document, "كتابة على الصفحة", "أضف نصًا في أي مكان", true, KIND_TOOL));
    l.add(new Feat(EXTRACT_IMG, R.drawable.ic_download, "إخراج الصور", "استخرج كل صور الملف", true, KIND_TOOL));
    l.add(new Feat(ATTACH, R.drawable.ic_save, "إرفاق ملف", "احمل ملفًا داخل الـPDF", true, KIND_TOOL));
    l.add(new Feat(UNATTACH, R.drawable.ic_description, "استخراج المرفقات", "أخرج الملفات المرفقة", true, KIND_TOOL));
    l.add(new Feat(PERMS, R.drawable.ic_lock, "صلاحيات الملف", "امنع الطباعة أو النسخ", true, KIND_TOOL));
    l.add(new Feat(LABELS, R.drawable.ic_tune, "ترقيم مخصص", "أرقام رومانية أو حروف", true, KIND_TOOL));
    l.add(new Feat(MERGE_RANGES, R.drawable.ic_layers, "دمج بنطاقات", "اختر نطاقًا من كل ملف", true, KIND_TOOL));
    l.add(new Feat(SPLIT_SIZE, R.drawable.ic_compress, "تقسيم حسب الحجم", "قسّم بحجم أقصى للملف", true, KIND_TOOL));
    l.add(new Feat(SIG_LIB, R.drawable.ic_draw, "مكتبة التوقيعات", "احفظ توقيعك واستخدمه دائمًا", true, KIND_TOOL));
    all = l;
    return all;
  }

  public static Feat by(int id) {
    for (Feat f : all()) if (f.id == id) return f;
    return null;
  }

  public static int count(boolean gold) {
    int n = 0;
    for (Feat f : all()) if (f.gold == gold) n++;
    return n;
  }

  public static int total() { return all().size(); }
}
