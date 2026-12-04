package com.mangoad.comango;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.view.View;

/**
 * AlertDialog.Builder that keeps the app typeface and palette on every dialog. The plain builder
 * hands the dialog to the platform Material theme, which renders it in Roboto with stock colours,
 * the one place in the app that did not match.
 */
final class Dlg extends AlertDialog.Builder {
    Dlg(Context c) {
        super(c, Ds.night() ? android.R.style.Theme_Material_Dialog_Alert : android.R.style.Theme_Material_Light_Dialog_Alert);
    }

    @Override public Dlg setTitle(CharSequence t) { super.setTitle(t); return this; }
    @Override public Dlg setTitle(int t) { super.setTitle(t); return this; }
    @Override public Dlg setMessage(CharSequence t) { super.setMessage(t); return this; }
    @Override public Dlg setMessage(int t) { super.setMessage(t); return this; }
    @Override public Dlg setView(View v) { super.setView(v); return this; }
    @Override public Dlg setView(int v) { super.setView(v); return this; }
    @Override public Dlg setItems(CharSequence[] items, DialogInterface.OnClickListener l) { super.setItems(items, l); return this; }
    @Override public Dlg setItems(int items, DialogInterface.OnClickListener l) { super.setItems(items, l); return this; }
    @Override public Dlg setSingleChoiceItems(CharSequence[] items, int checked, DialogInterface.OnClickListener l) { super.setSingleChoiceItems(items, checked, l); return this; }
    @Override public Dlg setSingleChoiceItems(int items, int checked, DialogInterface.OnClickListener l) { super.setSingleChoiceItems(items, checked, l); return this; }
    @Override public Dlg setMultiChoiceItems(CharSequence[] items, boolean[] checked, DialogInterface.OnMultiChoiceClickListener l) { super.setMultiChoiceItems(items, checked, l); return this; }
    @Override public Dlg setMultiChoiceItems(int items, boolean[] checked, DialogInterface.OnMultiChoiceClickListener l) { super.setMultiChoiceItems(items, checked, l); return this; }
    @Override public Dlg setPositiveButton(CharSequence t, DialogInterface.OnClickListener l) { super.setPositiveButton(t, l); return this; }
    @Override public Dlg setPositiveButton(int t, DialogInterface.OnClickListener l) { super.setPositiveButton(t, l); return this; }
    @Override public Dlg setNegativeButton(CharSequence t, DialogInterface.OnClickListener l) { super.setNegativeButton(t, l); return this; }
    @Override public Dlg setNegativeButton(int t, DialogInterface.OnClickListener l) { super.setNegativeButton(t, l); return this; }
    @Override public Dlg setNeutralButton(CharSequence t, DialogInterface.OnClickListener l) { super.setNeutralButton(t, l); return this; }
    @Override public Dlg setNeutralButton(int t, DialogInterface.OnClickListener l) { super.setNeutralButton(t, l); return this; }
    @Override public Dlg setCancelable(boolean b) { super.setCancelable(b); return this; }

    @Override public AlertDialog show() {
        AlertDialog d = super.create();
        d.show();
        Ds.styleDialog(d);
        return d;
    }
}
