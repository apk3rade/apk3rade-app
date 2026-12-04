package online.mangoad.mangopdf;

import android.app.Dialog;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A small declarative form engine: every tool is a list of fields plus one run function. */
public final class Forms {
  static final int TEXT = 0, NUM = 1, CHOICE = 2, CHECK = 3, INFO = 4;

  public static final class Field {
    final int kind;
    final String key, label, hint, def;
    final String[] options, values;
    Field(int kind, String key, String label, String hint, String def, String[] options, String[] values) {
      this.kind = kind; this.key = key; this.label = label; this.hint = hint; this.def = def;
      this.options = options; this.values = values;
    }
  }

  public static final class Spec {
    final String title;
    final List<Field> fields = new ArrayList<>();
    String lead;

    public Spec(String title) { this.title = title; }

    public Spec lead(String s) { lead = s; return this; }
    public Spec text(String key, String label, String hint, String def) {
      fields.add(new Field(TEXT, key, label, hint, def, null, null)); return this;
    }
    public Spec num(String key, String label, String def) {
      fields.add(new Field(NUM, key, label, null, def, null, null)); return this;
    }
    public Spec choice(String key, String label, String[] options, String[] values, String def) {
      fields.add(new Field(CHOICE, key, label, null, def, options, values)); return this;
    }
    public Spec check(String key, String label, boolean on) {
      fields.add(new Field(CHECK, key, label, null, on ? "1" : "0", null, null)); return this;
    }
    public Spec info(String text) { fields.add(new Field(INFO, null, text, null, null, null, null)); return this; }
  }

  public static final class Val {
    final Map<String, String> map = new HashMap<>();
    public String text(String k) { String v = map.get(k); return v == null ? "" : v; }
    public int num(String k, int def) {
      String v = text(k).trim();
      try { return Integer.parseInt(Arabic.digits(v)); } catch (Exception e) { return def; }
    }
    public float dec(String k, float def) {
      String v = text(k).trim().replace('٫', '.').replace(',', '.');
      try { return Float.parseFloat(Arabic.digits(v)); } catch (Exception e) { return def; }
    }
    public boolean on(String k) { return "1".equals(map.get(k)); }
    public int pick(String k, int def) {
      try { return Integer.parseInt(map.get(k)); } catch (Exception e) { return def; }
    }
  }

  public interface Run { void run(BaseActivity a, Val v, File src, String name) throws Exception; }

  public static void open(final BaseActivity a, final Spec s, final File src, final String name,
                          final int page, final Run r) {
    LinearLayout c = Ui.col(a);
    if (s.lead != null) { c.addView(Ui.body(a, s.lead)); c.addView(Ui.gap(a, 6)); }

    final Map<String, EditText> edits = new HashMap<>();
    final Map<String, int[]> choices = new HashMap<>();
    final Map<String, boolean[]> checks = new HashMap<>();

    for (Field f : s.fields) {
      switch (f.kind) {
        case INFO: {
          TextView t = Ui.caption(a, f.label);
          t.setPadding(0, Theme.dp(a, 6), 0, Theme.dp(a, 6));
          c.addView(t);
          break;
        }
        case CHOICE: {
          TextView l = Ui.label(a, f.label);
          l.setPadding(0, Theme.dp(a, 14), 0, Theme.dp(a, 6));
          c.addView(l);
          int[] vals = new int[f.values.length];
          for (int i = 0; i < vals.length; i++) vals[i] = i;
          int[] holder = new int[1];
          int start = 0;
          for (int i = 0; i < f.values.length; i++) if (f.values[i].equals(f.def)) start = i;
          holder[0] = start;
          c.addView(Tools.chips(a, f.options, vals, holder, start));
          choices.put(f.key, holder);
          break;
        }
        case CHECK: {
          final boolean[] on = {"1".equals(f.def)};
          TextView t = Ui.tv(a, f.label, 14, on[0] ? Theme.onPrimary : Theme.text, 600);
          t.setPadding(Theme.dp(a, 14), Theme.dp(a, 12), Theme.dp(a, 14), Theme.dp(a, 12));
          t.setBackground(Ui.bg(a, on[0] ? Theme.primary : Theme.surface2, 12, on[0] ? 0 : Theme.line));
          t.setOnClickListener(v -> {
            on[0] = !on[0];
            t.setTextColor(on[0] ? Theme.onPrimary : Theme.text);
            t.setBackground(Ui.bg(a, on[0] ? Theme.primary : Theme.surface2, 12, on[0] ? 0 : Theme.line));
          });
          c.addView(t, Ui.lpm(a, -1, -2, 10));
          checks.put(f.key, on);
          break;
        }
        default: {
          TextView l = Ui.label(a, f.label);
          l.setPadding(0, Theme.dp(a, 14), 0, Theme.dp(a, 6));
          c.addView(l);
          EditText e = Tools.field(a, f.hint == null ? "" : f.hint, f.def,
              f.kind == NUM ? InputType.TYPE_CLASS_NUMBER : InputType.TYPE_CLASS_TEXT);
          c.addView(e, new LinearLayout.LayoutParams(-1, -2));
          edits.put(f.key, e);
          break;
        }
      }
    }

    final Dialog d = Ui.sheet(a, s.title, c);
    TextView go = Ui.button(a, "تنفيذ", 0, false, v -> {
      Val val = new Val();
      for (Map.Entry<String, EditText> e : edits.entrySet()) val.map.put(e.getKey(), e.getValue().getText().toString());
      for (Map.Entry<String, int[]> e : choices.entrySet()) {
        Field fd = null;
        for (Field f : s.fields) if (f.kind == CHOICE && f.key.equals(e.getKey())) fd = f;
        val.map.put(e.getKey(), fd == null ? "0" : fd.values[Math.max(0, Math.min(fd.values.length - 1, e.getValue()[0]))]);
      }
      for (Map.Entry<String, boolean[]> e : checks.entrySet()) val.map.put(e.getKey(), e.getValue()[0] ? "1" : "0");
      d.dismiss();
      try { r.run(a, val, src, name); }
      catch (Throwable t) { a.error(t.getMessage() == null ? "حدث خطأ" : t.getMessage()); }
    });
    c.addView(go, Ui.lpm(a, -1, -2, 18));
    d.show();
  }

  static TextView note(BaseActivity a, String s) {
    TextView t = Ui.caption(a, s);
    t.setGravity(Gravity.START);
    t.setPadding(0, Theme.dp(a, 8), 0, 0);
    return t;
  }
}
