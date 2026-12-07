package com.hatkid.mkxpz.compat;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.KeyEvent;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * RMXP Player: keyboard layout for USB/Bluetooth keyboards.
 *
 * The layout is handed to the engine ("keyBindings" in the launch config),
 * so the physical key events still reach the game unchanged. That matters
 * for games that read the keyboard directly (Win32API GetAsyncKeyState),
 * e.g. the name entry in Pokémon Feuergrün.
 *
 * Keys are stored as SDL scancode names (SDL_GetScancodeName).
 */
public final class KeyLayout
{
    private static final String PREFS = "rmxp_player";
    private static final String KEY = "key_layout";

    /** RGSS buttons in display order, with a German label. */
    public static final String[][] BUTTONS = {
        {"Up", "Hoch"}, {"Down", "Runter"}, {"Left", "Links"}, {"Right", "Rechts"},
        {"C", "Bestätigen (C)"}, {"B", "Abbrechen / Menü (B)"}, {"A", "Taste A (Laufen in vielen Spielen)"},
        {"X", "Taste X"}, {"Y", "Taste Y"}, {"Z", "Taste Z"}, {"L", "Taste L (Seite zurück)"}, {"R", "Taste R (Seite vor)"},
    };

    private KeyLayout() {}

    /** Default layout as requested: Z/Enter/Space confirm, X/Esc cancel, Shift = A, A/S = X/Y. */
    public static Map<String, List<String>> defaults()
    {
        Map<String, List<String>> m = new LinkedHashMap<>();
        m.put("Up", list("Up", "Keypad 8"));
        m.put("Down", list("Down", "Keypad 2"));
        m.put("Left", list("Left", "Keypad 4"));
        m.put("Right", list("Right", "Keypad 6"));
        m.put("C", list("Return", "Space", "Z", "C", "Keypad Enter"));
        m.put("B", list("Escape", "X", "Keypad 0"));
        m.put("A", list("Left Shift", "Right Shift"));
        m.put("X", list("A"));
        m.put("Y", list("S"));
        m.put("Z", list("D"));
        m.put("L", list("Q"));
        m.put("R", list("W"));
        return m;
    }

    public static Map<String, List<String>> load(Context ctx)
    {
        SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String s = p.getString(KEY, null);
        if (s == null)
            return defaults();
        try {
            JSONObject o = new JSONObject(s);
            Map<String, List<String>> m = new LinkedHashMap<>();
            for (String[] b : BUTTONS) {
                JSONArray a = o.optJSONArray(b[0]);
                List<String> keys = new ArrayList<>();
                if (a != null)
                    for (int i = 0; i < a.length(); i++)
                        keys.add(a.getString(i));
                m.put(b[0], keys);
            }
            return m;
        } catch (Exception e) {
            return defaults();
        }
    }

    public static void save(Context ctx, Map<String, List<String>> layout)
    {
        // commit(): the game runs in its own process and reads it right away
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY, toJson(layout).toString()).commit();
    }

    public static void reset(Context ctx)
    {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY).commit();
    }

    public static JSONObject toJson(Context ctx)
    {
        return toJson(load(ctx));
    }

    static JSONObject toJson(Map<String, List<String>> layout)
    {
        JSONObject o = new JSONObject();
        try {
            for (Map.Entry<String, List<String>> e : layout.entrySet())
                o.put(e.getKey(), new JSONArray(e.getValue()));
        } catch (Exception ignored) {}
        return o;
    }

    private static List<String> list(String... keys)
    {
        List<String> l = new ArrayList<>();
        for (String k : keys)
            l.add(k);
        return l;
    }

    /** Android key code -> SDL scancode name (null if not supported). */
    public static String sdlName(int keyCode)
    {
        if (keyCode >= KeyEvent.KEYCODE_A && keyCode <= KeyEvent.KEYCODE_Z)
            return String.valueOf((char) ('A' + keyCode - KeyEvent.KEYCODE_A));
        if (keyCode >= KeyEvent.KEYCODE_0 && keyCode <= KeyEvent.KEYCODE_9)
            return String.valueOf((char) ('0' + keyCode - KeyEvent.KEYCODE_0));
        if (keyCode >= KeyEvent.KEYCODE_F1 && keyCode <= KeyEvent.KEYCODE_F12)
            return "F" + (1 + keyCode - KeyEvent.KEYCODE_F1);
        if (keyCode >= KeyEvent.KEYCODE_NUMPAD_0 && keyCode <= KeyEvent.KEYCODE_NUMPAD_9)
            return "Keypad " + (keyCode - KeyEvent.KEYCODE_NUMPAD_0);
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_UP: return "Up";
            case KeyEvent.KEYCODE_DPAD_DOWN: return "Down";
            case KeyEvent.KEYCODE_DPAD_LEFT: return "Left";
            case KeyEvent.KEYCODE_DPAD_RIGHT: return "Right";
            case KeyEvent.KEYCODE_ENTER: return "Return";
            case KeyEvent.KEYCODE_NUMPAD_ENTER: return "Keypad Enter";
            case KeyEvent.KEYCODE_SPACE: return "Space";
            case KeyEvent.KEYCODE_ESCAPE: return "Escape";
            case KeyEvent.KEYCODE_TAB: return "Tab";
            case KeyEvent.KEYCODE_DEL: return "Backspace";
            case KeyEvent.KEYCODE_FORWARD_DEL: return "Delete";
            case KeyEvent.KEYCODE_SHIFT_LEFT: return "Left Shift";
            case KeyEvent.KEYCODE_SHIFT_RIGHT: return "Right Shift";
            case KeyEvent.KEYCODE_CTRL_LEFT: return "Left Ctrl";
            case KeyEvent.KEYCODE_CTRL_RIGHT: return "Right Ctrl";
            case KeyEvent.KEYCODE_ALT_LEFT: return "Left Alt";
            case KeyEvent.KEYCODE_ALT_RIGHT: return "Right Alt";
            case KeyEvent.KEYCODE_PAGE_UP: return "PageUp";
            case KeyEvent.KEYCODE_PAGE_DOWN: return "PageDown";
            case KeyEvent.KEYCODE_MOVE_HOME: return "Home";
            case KeyEvent.KEYCODE_MOVE_END: return "End";
            case KeyEvent.KEYCODE_INSERT: return "Insert";
            case KeyEvent.KEYCODE_COMMA: return ",";
            case KeyEvent.KEYCODE_PERIOD: return ".";
            case KeyEvent.KEYCODE_MINUS: return "-";
            case KeyEvent.KEYCODE_EQUALS: return "=";
            case KeyEvent.KEYCODE_SEMICOLON: return ";";
            case KeyEvent.KEYCODE_SLASH: return "/";
            case KeyEvent.KEYCODE_BACKSLASH: return "\\";
            case KeyEvent.KEYCODE_APOSTROPHE: return "'";
            case KeyEvent.KEYCODE_LEFT_BRACKET: return "[";
            case KeyEvent.KEYCODE_RIGHT_BRACKET: return "]";
            case KeyEvent.KEYCODE_GRAVE: return "`";
            case KeyEvent.KEYCODE_NUMPAD_ADD: return "Keypad +";
            case KeyEvent.KEYCODE_NUMPAD_SUBTRACT: return "Keypad -";
            case KeyEvent.KEYCODE_NUMPAD_MULTIPLY: return "Keypad *";
            case KeyEvent.KEYCODE_NUMPAD_DIVIDE: return "Keypad /";
            default: return null;
        }
    }
}
