package com.suit.keyboardtester;

import android.view.KeyEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * A full-size PC keyboard and what was pressed on it. Uses only constants of KeyEvent, so it can be unit tested.
 * Places are in key widths and rows, inside one of three blocks: the main keys, the middle keys and the number pad.
 */
final class Board {

    static final int MAIN = 0, NAV = 1, PAD = 2;
    static final float MAIN_WIDTH = 15, NAV_WIDTH = 3, PAD_WIDTH = 4, ROWS = 6.25f;
    /** The extra key left of Z that European keyboards have. */
    static final int ISO_SCAN = 86;

    static final class Key {
        final int block, scan, code;
        final float x, y, h;
        final String name;
        /** What is printed on the key: starts as on a US keyboard, follows the layout of the connected one. */
        String label;
        float w;

        Key(int block, float x, float y, float w, float h, int scan, int code, String label, String name) {
            this.block = block;
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.scan = scan;
            this.code = code;
            this.label = label;
            this.name = name;
        }

        /** Letters, digits and signs of the main block: these differ between countries. */
        boolean printed() { return block == MAIN && name.length() == 1; }

        /** Android answers these keys itself and never passes them to an app. */
        boolean kept() {
            return code == KeyEvent.KEYCODE_META_LEFT || code == KeyEvent.KEYCODE_META_RIGHT || code == KeyEvent.KEYCODE_SYSRQ;
        }
    }

    final List<Key> keys = new ArrayList<>();
    private final Map<Integer, Integer> byScan = new HashMap<>(), byCode = new HashMap<>();

    /** Places in the list of keys. */
    final Set<Integer> tested = new TreeSet<>();
    /** Names of pressed keys that are not in the picture, such as volume keys. */
    final Set<String> other = new LinkedHashSet<>();
    private final Map<Long, Integer> held = new HashMap<>();
    int most;
    boolean iso;

    Board() {
        // rows from the top; the first row stands a quarter row apart
        add(MAIN, 0, 0, 1, 1, KeyEvent.KEYCODE_ESCAPE, "Esc", "Esc");
        for (int i = 0; i < 12; i++) {
            String f = "F" + (i + 1);
            add(MAIN, 2 + i + (i / 4) * .5f, 0, 1, i < 10 ? 59 + i : 77 + i, KeyEvent.KEYCODE_F1 + i, f, f);
        }
        chars("`", 0, 1.25f, 41);
        chars("1234567890-=", 1, 1.25f, 2);
        add(MAIN, 13, 1.25f, 2, 14, KeyEvent.KEYCODE_DEL, "Backspace", "Backspace");
        add(MAIN, 0, 2.25f, 1.5f, 15, KeyEvent.KEYCODE_TAB, "Tab", "Tab");
        chars("QWERTYUIOP[]", 1.5f, 2.25f, 16);
        add(MAIN, 13.5f, 2.25f, 1.5f, 43, KeyEvent.KEYCODE_BACKSLASH, "\\", "\\");
        add(MAIN, 0, 3.25f, 1.75f, 58, KeyEvent.KEYCODE_CAPS_LOCK, "Caps", "Caps Lock");
        chars("ASDFGHJKL;'", 1.75f, 3.25f, 30);
        add(MAIN, 12.75f, 3.25f, 2.25f, 28, KeyEvent.KEYCODE_ENTER, "Enter", "Enter");
        add(MAIN, 0, 4.25f, 2.25f, 42, KeyEvent.KEYCODE_SHIFT_LEFT, "Shift", "Left Shift");
        chars("ZXCVBNM,./", 2.25f, 4.25f, 44);
        add(MAIN, 12.25f, 4.25f, 2.75f, 54, KeyEvent.KEYCODE_SHIFT_RIGHT, "Shift", "Right Shift");
        add(MAIN, 0, 5.25f, 1.25f, 29, KeyEvent.KEYCODE_CTRL_LEFT, "Ctrl", "Left Ctrl");
        add(MAIN, 1.25f, 5.25f, 1.25f, 125, KeyEvent.KEYCODE_META_LEFT, "Win", "Left Win");
        add(MAIN, 2.5f, 5.25f, 1.25f, 56, KeyEvent.KEYCODE_ALT_LEFT, "Alt", "Left Alt");
        add(MAIN, 3.75f, 5.25f, 6.25f, 57, KeyEvent.KEYCODE_SPACE, "Space", "Space");
        add(MAIN, 10, 5.25f, 1.25f, 100, KeyEvent.KEYCODE_ALT_RIGHT, "Alt", "Right Alt");
        add(MAIN, 11.25f, 5.25f, 1.25f, 126, KeyEvent.KEYCODE_META_RIGHT, "Win", "Right Win");
        add(MAIN, 12.5f, 5.25f, 1.25f, 127, KeyEvent.KEYCODE_MENU, "Menu", "Menu");
        add(MAIN, 13.75f, 5.25f, 1.25f, 97, KeyEvent.KEYCODE_CTRL_RIGHT, "Ctrl", "Right Ctrl");

        add(NAV, 0, 0, 1, 99, KeyEvent.KEYCODE_SYSRQ, "PrtSc", "Print Screen");
        add(NAV, 1, 0, 1, 70, KeyEvent.KEYCODE_SCROLL_LOCK, "ScrLk", "Scroll Lock");
        add(NAV, 2, 0, 1, 119, KeyEvent.KEYCODE_BREAK, "Pause", "Pause");
        add(NAV, 0, 1.25f, 1, 110, KeyEvent.KEYCODE_INSERT, "Ins", "Insert");
        add(NAV, 1, 1.25f, 1, 102, KeyEvent.KEYCODE_MOVE_HOME, "Home", "Home");
        add(NAV, 2, 1.25f, 1, 104, KeyEvent.KEYCODE_PAGE_UP, "PgUp", "Page Up");
        add(NAV, 0, 2.25f, 1, 111, KeyEvent.KEYCODE_FORWARD_DEL, "Del", "Delete");
        add(NAV, 1, 2.25f, 1, 107, KeyEvent.KEYCODE_MOVE_END, "End", "End");
        add(NAV, 2, 2.25f, 1, 109, KeyEvent.KEYCODE_PAGE_DOWN, "PgDn", "Page Down");
        add(NAV, 1, 4.25f, 1, 103, KeyEvent.KEYCODE_DPAD_UP, "\u2191", "Up");
        add(NAV, 0, 5.25f, 1, 105, KeyEvent.KEYCODE_DPAD_LEFT, "\u2190", "Left");
        add(NAV, 1, 5.25f, 1, 108, KeyEvent.KEYCODE_DPAD_DOWN, "\u2193", "Down");
        add(NAV, 2, 5.25f, 1, 106, KeyEvent.KEYCODE_DPAD_RIGHT, "\u2192", "Right");

        add(PAD, 0, 1.25f, 1, 69, KeyEvent.KEYCODE_NUM_LOCK, "Num", "Num Lock");
        add(PAD, 1, 1.25f, 1, 98, KeyEvent.KEYCODE_NUMPAD_DIVIDE, "/", "Numpad /");
        add(PAD, 2, 1.25f, 1, 55, KeyEvent.KEYCODE_NUMPAD_MULTIPLY, "*", "Numpad *");
        add(PAD, 3, 1.25f, 1, 74, KeyEvent.KEYCODE_NUMPAD_SUBTRACT, "-", "Numpad -");
        for (int n = 1; n <= 9; n++) {
            int row = (n - 1) / 3, column = (n - 1) % 3;
            add(PAD, column, 4.25f - row, 1, 79 - 4 * row + column, KeyEvent.KEYCODE_NUMPAD_0 + n, String.valueOf(n), "Numpad " + n);
        }
        put(new Key(PAD, 3, 2.25f, 1, 2, 78, KeyEvent.KEYCODE_NUMPAD_ADD, "+", "Numpad +"));
        put(new Key(PAD, 3, 4.25f, 1, 2, 96, KeyEvent.KEYCODE_NUMPAD_ENTER, "Enter", "Numpad Enter"));
        add(PAD, 0, 5.25f, 2, 82, KeyEvent.KEYCODE_NUMPAD_0, "0", "Numpad 0");
        add(PAD, 2, 5.25f, 1, 83, KeyEvent.KEYCODE_NUMPAD_DOT, ".", "Numpad .");
        // last, so that a backslash without a scan code means the usual key
        add(MAIN, 1.25f, 4.25f, 1, ISO_SCAN, KeyEvent.KEYCODE_BACKSLASH, "<", "<");
    }

    private void add(int block, float x, float y, float w, int scan, int code, String label, String name) {
        put(new Key(block, x, y, w, 1, scan, code, label, name));
    }

    private void put(Key k) {
        byScan.put(k.scan, keys.size());
        if (!byCode.containsKey(k.code)) byCode.put(k.code, keys.size());
        keys.add(k);
    }

    private void chars(String chars, float x, float y, int scan) {
        for (int i = 0; i < chars.length(); i++) {
            String c = chars.substring(i, i + 1);
            add(MAIN, x + i, y, 1, scan + i, codeOf(c.charAt(0)), c, c);
        }
    }

    static int codeOf(char c) {
        if (c >= 'A' && c <= 'Z') return KeyEvent.KEYCODE_A + c - 'A';
        if (c >= '0' && c <= '9') return KeyEvent.KEYCODE_0 + c - '0';
        switch (c) {
            case '`': return KeyEvent.KEYCODE_GRAVE;
            case '-': return KeyEvent.KEYCODE_MINUS;
            case '=': return KeyEvent.KEYCODE_EQUALS;
            case '[': return KeyEvent.KEYCODE_LEFT_BRACKET;
            case ']': return KeyEvent.KEYCODE_RIGHT_BRACKET;
            case ';': return KeyEvent.KEYCODE_SEMICOLON;
            case '\'': return KeyEvent.KEYCODE_APOSTROPHE;
            case ',': return KeyEvent.KEYCODE_COMMA;
            case '.': return KeyEvent.KEYCODE_PERIOD;
            case '/': return KeyEvent.KEYCODE_SLASH;
            default: throw new IllegalArgumentException(String.valueOf(c));
        }
    }

    /** The scan code tells the place of the key, whatever the layout. Without one (an on-screen keyboard) the key code has to do. */
    int find(int scan, int code) {
        Integer i = byScan.get(scan);
        if (i == null) i = byCode.get(code);
        return i == null ? -1 : i;
    }

    int find(String name) {
        for (int i = 0; i < keys.size(); i++) if (keys.get(i).name.equals(name)) return i;
        return -1;
    }

    private static long id(int device, int scan, int code) { return ((long) device << 32) | (scan != 0 ? scan : 0x100000 | code); }

    /** Marks the key as pressed; returns its place, or -1 when it is not in the picture. */
    int down(int device, int scan, int code, String nameIfOther) {
        int i = find(scan, code);
        if (i < 0) other.add(nameIfOther);
        else mark(i);
        held.put(id(device, scan, code), i);
        most = Math.max(most, held.size());
        return i;
    }

    void mark(int i) {
        tested.add(i);
        if (keys.get(i).scan == ISO_SCAN) showIso();
    }

    void showIso() {
        iso = true;
        keys.get(find("Left Shift")).w = 1.25f;
    }

    void up(int device, int scan, int code) { held.remove(id(device, scan, code)); }

    void letGo() { held.clear(); }

    boolean isHeld(int i) { return held.containsValue(i); }

    boolean isShown(int i) { return iso || keys.get(i).scan != ISO_SCAN; }

    int count() { return tested.size() + other.size(); }

    void startAgain() {
        tested.clear();
        other.clear();
        held.clear();
        most = 0;
    }

    /** "KEYCODE_VOLUME_UP" becomes "Volume up"; keys Android has no name for are shown by number. */
    static String nameOf(String androidName, int code, int scan) {
        if (code == KeyEvent.KEYCODE_UNKNOWN) return "#" + scan;
        if (!androidName.startsWith("KEYCODE_")) return "#" + code;
        String s = androidName.substring(androidName.startsWith("KEYCODE_MEDIA_") ? 14 : 8).replace('_', ' ').toLowerCase(Locale.ROOT);
        return s.substring(0, 1).toUpperCase(Locale.ROOT) + s.substring(1);
    }
}
