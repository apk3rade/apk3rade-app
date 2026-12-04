package online.mangoad.mangopdf;

import java.util.ArrayList;
import java.util.List;

/** The tool catalogue shown on the home screen. */
public final class Tool {
  public static final int ORGANIZE = 1, MERGE = 2, SPLIT = 3, WATERMARK = 4, NUMBERS = 5,
      PROTECT = 6, UNPROTECT = 7, COMPRESS = 8, IMAGES = 9, SIGN = 10,
      IMG2PDF = 11, REPAIR = 12, CLEAN = 13;

  public final int id, icon;
  public final String name, desc;
  public final boolean gold;

  Tool(int id, int icon, String name, String desc, boolean gold) {
    this.id = id; this.icon = icon; this.name = name; this.desc = desc; this.gold = gold;
  }

  public static List<Tool> all() {
    List<Tool> l = new ArrayList<>();
    l.add(new Tool(IMG2PDF, R.drawable.ic_image, "صور إلى PDF", "حوّل صورك إلى ملف PDF واحد", false));
    l.add(new Tool(REPAIR, R.drawable.ic_handyman, "إصلاح ملف تالف", "أعد بناء ملف لا يُفتح أو يعطي خطأ", false));
    l.add(new Tool(CLEAN, R.drawable.ic_delete_sweep, "تنظيف الملف", "احذف البيانات الخفية والتعليقات والأكواد", false));
    l.add(new Tool(ORGANIZE, R.drawable.ic_view_agenda, "تنظيم الصفحات", "دوّر، احذف، ورتّب الصفحات", false));
    l.add(new Tool(MERGE, R.drawable.ic_merge_type, "دمج ملفات", "اجمع ملفين أو أكثر في ملف واحد", false));
    l.add(new Tool(SPLIT, R.drawable.ic_content_cut, "تقسيم واستخراج", "خذ صفحات محددة في ملف جديد", false));
    l.add(new Tool(SIGN, R.drawable.ic_draw, "إضافة توقيع", "ارسم توقيعك وضعه على الصفحة", false));
    l.add(new Tool(WATERMARK, R.drawable.ic_branding_watermark, "علامة مائية", "اكتب نصًا على صفحات الملف", false));
    l.add(new Tool(NUMBERS, R.drawable.ic_format_list_numbered, "ترقيم الصفحات", "أرقام في أسفل أو أعلى الصفحة", true));
    l.add(new Tool(PROTECT, R.drawable.ic_lock, "حماية بكلمة سر", "أضف كلمة سر لفتح الملف", true));
    l.add(new Tool(UNPROTECT, R.drawable.ic_lock, "إزالة كلمة السر", "افتح ملفًا محميًا وازل قفله", true));
    l.add(new Tool(COMPRESS, R.drawable.ic_compress, "ضغط الملف", "قلّل الحجم مع الحفاظ على الوضوح", true));
    l.add(new Tool(IMAGES, R.drawable.ic_image, "تصدير صورًا", "حوّل الصفحات إلى صور", true));
    return l;
  }

  public boolean locked() { return gold && !Gold.unlocked(); }
}
