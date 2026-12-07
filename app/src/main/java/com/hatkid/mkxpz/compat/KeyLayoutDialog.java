package com.hatkid.mkxpz.compat;

import android.app.Activity;
import android.app.AlertDialog;
import android.view.Gravity;
import android.view.KeyEvent;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.hatkid.mkxpz.ui.Ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * RMXP Player: editor for the keyboard layout (USB/Bluetooth keyboards).
 * Tap a button to add a key (press it on the keyboard), long-press to clear.
 */
public final class KeyLayoutDialog
{
    private KeyLayoutDialog() {}

    public static void show(final Activity a)
    {
        final Map<String, List<String>> layout = KeyLayout.load(a);
        final LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(a, 16);
        list.setPadding(pad, pad / 2, pad, pad / 2);

        TextView hint = Ui.text(a, "Antippen = Taste hinzufügen (auf der Tastatur drücken), "
            + "lange drücken = Belegung löschen. Gilt für alle Spiele ab dem nächsten Start.", 13, Ui.COLOR_TEXT_DIM);
        list.addView(hint);

        final Runnable[] refresh = new Runnable[1];
        refresh[0] = () -> {
            while (list.getChildCount() > 1)
                list.removeViewAt(1);
            for (final String[] b : KeyLayout.BUTTONS) {
                List<String> keys = layout.get(b[0]);
                String keysText = keys == null || keys.isEmpty() ? "— nicht belegt —" : String.join(", ", keys);
                TextView row = Ui.text(a, b[1] + "\n" + keysText, 15, Ui.COLOR_TEXT);
                row.setPadding(0, Ui.dp(a, 10), 0, Ui.dp(a, 10));
                row.setFocusable(true);
                row.setBackground(Ui.rounded(0x00000000, Ui.dp(a, 6)));
                row.setOnFocusChangeListener((v, f) -> v.setBackground(
                    Ui.rounded(f ? Ui.COLOR_SELECTED : 0x00000000, Ui.dp(a, 6))));
                row.setOnClickListener(v -> capture(a, b, layout, refresh[0]));
                row.setOnLongClickListener(v -> {
                    layout.put(b[0], new ArrayList<>());
                    refresh[0].run();
                    return true;
                });
                list.addView(row);
                list.addView(Ui.divider(a));
            }
        };
        refresh[0].run();

        ScrollView scroll = new ScrollView(a);
        scroll.addView(list);
        Ui.dialog(a).setTitle("Tastatur-Belegung")
            .setView(scroll)
            .setPositiveButton("Speichern", (d, w) -> {
                KeyLayout.save(a, layout);
                Toast.makeText(a, "Tastatur-Belegung gespeichert", Toast.LENGTH_SHORT).show();
            })
            .setNeutralButton("Standard", (d, w) -> {
                KeyLayout.reset(a);
                Toast.makeText(a, "Standardbelegung wiederhergestellt", Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("Abbrechen", null)
            .show();
    }

    private static void capture(final Activity a, final String[] button,
                                final Map<String, List<String>> layout, final Runnable done)
    {
        TextView msg = Ui.text(a, "Drücke jetzt die Taste für\n„" + button[1] + "“", 17, Ui.COLOR_TEXT);
        msg.setGravity(Gravity.CENTER);
        int p = Ui.dp(a, 24);
        msg.setPadding(p, p, p, p);
        final AlertDialog d = Ui.dialog(a).setView(msg).setNegativeButton("Abbrechen", null).create();
        d.setOnKeyListener((dlg, keyCode, event) -> {
            if (event.getAction() != KeyEvent.ACTION_DOWN || keyCode == KeyEvent.KEYCODE_BACK)
                return false;
            String name = KeyLayout.sdlName(keyCode);
            if (name == null) {
                Toast.makeText(a, "Diese Taste wird nicht unterstützt", Toast.LENGTH_SHORT).show();
                return true;
            }
            // a key belongs to one button only
            for (List<String> keys : layout.values())
                keys.remove(name);
            List<String> keys = layout.get(button[0]);
            if (keys == null) {
                keys = new ArrayList<>();
                layout.put(button[0], keys);
            }
            keys.add(name);
            dlg.dismiss();
            done.run();
            return true;
        });
        d.show();
    }
}
