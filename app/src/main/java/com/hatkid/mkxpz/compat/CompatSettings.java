package com.hatkid.mkxpz.compat;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.widget.CheckBox;
import android.widget.LinearLayout;

import com.hatkid.mkxpz.ui.Ui;

/**
 * RMXP Player: switches for the compatibility fixes, so a problem can be
 * narrowed down on the device (each fix can be turned off on its own).
 */
public final class CompatSettings
{
    private static final String PREFS = "rmxp_player";

    public static final String MIDI = "compat_midi";
    public static final String FLOAT = "compat_float";
    public static final String RUBY18 = "compat_ruby18";
    public static final String FONTS = "compat_fonts";

    private static final String[][] ITEMS = {
        {MIDI, "MIDI-Musik (FluidSynth)"},
        {FLOAT, "Exakte Grafikwerte (Kampf-Fix)"},
        {RUBY18, "Ruby-1.8-Anpassungen (z. B. Spielername)"},
        {FONTS, "Mitgelieferte Schriftarten einbinden"},
    };

    private CompatSettings() {}

    public static boolean on(Context ctx, String key)
    {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(key, true);
    }

    public static void show(final Activity a)
    {
        final SharedPreferences p = a.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(a, 20);
        box.setPadding(pad, pad / 2, pad, 0);
        box.addView(Ui.text(a, "Nur zum Eingrenzen von Problemen ausschalten. "
            + "Gilt ab dem nächsten Spielstart.", 13, Ui.COLOR_TEXT_DIM));
        final CheckBox[] boxes = new CheckBox[ITEMS.length];
        for (int i = 0; i < ITEMS.length; i++) {
            CheckBox c = new CheckBox(a);
            c.setText(ITEMS[i][1]);
            c.setTextColor(Ui.COLOR_TEXT);
            c.setTextSize(15);
            c.setChecked(p.getBoolean(ITEMS[i][0], true));
            boxes[i] = c;
            box.addView(c);
        }
        Ui.dialog(a).setTitle("Kompatibilität")
            .setView(box)
            .setPositiveButton("Speichern", (d, w) -> {
                SharedPreferences.Editor e = p.edit();
                for (int i = 0; i < ITEMS.length; i++)
                    e.putBoolean(ITEMS[i][0], boxes[i].isChecked());
                e.commit();
            })
            .setNegativeButton("Abbrechen", null)
            .show();
    }
}
