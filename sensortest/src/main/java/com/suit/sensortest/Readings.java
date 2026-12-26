package com.suit.sensortest;

import java.util.Locale;

/** Turns raw sensor numbers into the text shown on screen. */
final class Readings {

    private Readings() { }

    /** Three axes: "x 0.12   y 0.31   z 9.78 m/s²". One value: "1013.2 hPa". No usable data: a dash. */
    static String format(int axes, String unit, float[] v) {
        if (!valid(axes, v)) return "\u2014";
        String tail = unit == null || unit.isEmpty() ? "" : " " + unit;
        if (axes == 3 && v.length >= 3) {
            return "x " + num(v[0], 2) + "   y " + num(v[1], 2) + "   z " + num(v[2], 2) + tail;
        }
        return num(v[0], 1) + tail;
    }

    /** False for missing data and for junk some sensors send (not a number, or absurdly large). */
    static boolean valid(int axes, float[] v) {
        if (v == null || v.length == 0) return false;
        int n = axes == 3 && v.length >= 3 ? 3 : 1;
        for (int i = 0; i < n; i++) {
            if (Float.isNaN(v[i]) || Float.isInfinite(v[i]) || Math.abs(v[i]) > 1e7f) return false;
        }
        return true;
    }

    /** A rounded number without the odd-looking "-0.00". */
    private static String num(float value, int decimals) {
        String s = String.format(Locale.US, "%." + decimals + "f", value);
        return s.startsWith("-") && Float.parseFloat(s) == 0f ? s.substring(1) : s;
    }

    /** How many sensors the phone has. */
    static int count(boolean[] present) {
        int n = 0;
        if (present != null) for (boolean p : present) if (p) n++;
        return n;
    }
}
