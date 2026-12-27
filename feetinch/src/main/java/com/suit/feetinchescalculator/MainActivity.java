package com.suit.feetinchescalculator;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.text.BidiFormatter;
import android.text.TextDirectionHeuristics;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.math.BigInteger;
import java.text.DecimalFormatSymbols;

/** The keypad, the sum and its result, which is worked out after every key. */
public class MainActivity extends BaseActivity {

    private static final int[] PARTS = {4, 8, 16, 32, 64};
    private static final Frac INCH_IN_METRES = Frac.of(254, 10000);

    private final Entry entry = new Entry();
    private SharedPreferences prefs;
    private TextView sum, result, details;
    private ScrollView scroll;
    private Button round, copy;
    private int parts;
    private char point;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setup(R.layout.main_activity);
        prefs = getSharedPreferences("sum", MODE_PRIVATE);
        sum = findViewById(R.id.sum);
        result = findViewById(R.id.result);
        details = findViewById(R.id.details);
        scroll = findViewById(R.id.scroll);
        round = findViewById(R.id.round);
        copy = findViewById(R.id.copy);
        point = new DecimalFormatSymbols(getResources().getConfiguration().getLocales().get(0)).getDecimalSeparator() == ',' ? ',' : '.';
        ((TextView) findViewById(R.id.dot)).setText(String.valueOf(point));
        parts = prefs.getInt("parts", 16);
        restore();
        connect((ViewGroup) findViewById(R.id.root));
        round.setOnClickListener(v -> {
            int i = 0;
            while (i < PARTS.length && PARTS[i] != parts) i++;
            parts = PARTS[(i + 1) % PARTS.length];
            show();
        });
        copy.setOnClickListener(v -> copyResult());
        result.setOnClickListener(v -> copyResult());
        String demo = getIntent().getStringExtra("demo");
        if (demo != null && state == null) { entry.text = demo; entry.carry = null; }
        show();
    }

    @Override
    protected void onPause() {
        save();
        super.onPause();
    }

    private void save() {
        SharedPreferences.Editor e = prefs.edit().putInt("parts", parts).putString("text", entry.text);
        if (entry.carry == null) e.remove("carry");
        else e.putString("carry", entry.carry.v.n + "/" + entry.carry.v.d + "/" + entry.carry.p);
        e.apply();
    }

    private void restore() {
        entry.text = prefs.getString("text", "");
        String c = prefs.getString("carry", null);
        if (c != null) {
            String[] s = c.split("/");
            entry.carry = new Calc.Value(new Frac(new BigInteger(s[0]), new BigInteger(s[1])), Integer.parseInt(s[2]));
        }
        if (entry.carry == null && entry.text.contains("#")) entry.text = "";
    }

    private void connect(ViewGroup group) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View v = group.getChildAt(i);
            if (v instanceof ViewGroup) connect((ViewGroup) v);
            else if (v instanceof Button && v.getTag() instanceof String) v.setOnClickListener(this::press);
        }
    }

    private void press(View v) {
        v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        String k = (String) v.getTag();
        switch (k) {
            case "C": entry.clear(); break;
            case "E": entry.erase(); break;
            case "ft": entry.feet(); break;
            case "in": entry.inches(); break;
            case "=": entry.equals(); break;
            case ".": entry.point(); break;
            case "+": case "-": case "*": case ":": entry.operator(k.charAt(0)); break;
            default:
                if (k.startsWith("f")) entry.fraction(k.substring(1));
                else entry.digit(k.charAt(0));
        }
        save();
        show();
    }

    // ------------------------------------------------------------------ showing it

    /** From the plain form ("5 ft * 2.5") to the form people read, in the language of the phone. */
    private String readable(String s) {
        return (" " + s + " ").replace(" * ", " \u00D7 ").replace(" : ", " \u00F7 ").replace(" - ", " \u2212 ").replace(" -", " \u2212")
                .replace('.', point).trim();
    }

    /** Lines may only break after an operator, never inside a length. */
    private static String unbroken(String s) {
        return s.replace(' ', '\u00A0').replaceAll("\u00A0([+\u2212\u00D7\u00F7])\u00A0", "\u00A0$1 ");
    }

    private String main(Calc.Value v) {
        switch (v.p) {
            case 0: return readable(v.v.decimal(6));
            case 1: return readable(Calc.length(v.v, parts, true));
            case 2: return readable(v.v.over(Frac.of(144, 1)).decimal(3)) + " " + getString(R.string.sq_ft);
            default: return readable(v.v.over(Frac.of(1728, 1)).decimal(3)) + " " + getString(R.string.cu_ft);
        }
    }

    private String more(Calc.Value v) {
        String dot = "  \u00B7  ";
        switch (v.p) {
            case 0: return "";
            case 1: return readable(Calc.length(v.v, parts, false)) + dot + readable(v.v.over(Calc.FOOT).decimal(4) + " ft") + dot
                    + readable(v.v.times(INCH_IN_METRES).decimal(4)) + " m";
            case 2: return readable(v.v.over(Frac.of(1296, 1)).decimal(3)) + " " + getString(R.string.sq_yd) + dot
                    + readable(v.v.times(INCH_IN_METRES).times(INCH_IN_METRES).decimal(3)) + " m\u00B2";
            default: return readable(v.v.over(Frac.of(46656, 1)).decimal(3)) + " " + getString(R.string.cu_yd) + dot
                    + readable(v.v.times(INCH_IN_METRES).times(INCH_IN_METRES).times(INCH_IN_METRES).decimal(3)) + " m\u00B3";
        }
    }

    private boolean rounded(Calc.Value v) { return v.p == 1 && !Calc.exact(v.v, parts); }

    private void show() {
        round.setText(getString(R.string.round_to, BidiFormatter.getInstance().unicodeWrap("1/" + parts + " in", TextDirectionHeuristics.LTR)));
        boolean done = entry.text.equals("#");
        sum.setTextDirection(entry.text.isEmpty() ? View.TEXT_DIRECTION_FIRST_STRONG : View.TEXT_DIRECTION_LTR);
        sum.setText(entry.text.isEmpty() ? getString(R.string.hint, BidiFormatter.getInstance().unicodeWrap(unbroken(readable("5 ft 3 1/2 in + 2 ft 8 in")), TextDirectionHeuristics.LTR))
                : done ? "" : unbroken(readable(entry.carry == null ? entry.text : entry.text.replace("#", plain(entry.carry)))));
        scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
        Calc.Result r = Calc.evaluate(entry.text, entry.carry);
        copy.setEnabled(r.value != null);
        details.setTextDirection(r.value != null ? View.TEXT_DIRECTION_LTR : View.TEXT_DIRECTION_FIRST_STRONG);
        if (r.value != null) {
            result.setText((rounded(r.value) ? "\u2248 " : "") + main(r.value));
            details.setText(more(r.value));
            return;
        }
        result.setText("");
        details.setText(r.problem == Calc.Problem.UNITS ? R.string.need_units : r.problem == Calc.Problem.ZERO ? R.string.zero
                : r.problem == Calc.Problem.IMPOSSIBLE ? R.string.impossible : R.string.empty);
    }

    /** The earlier result inside a new sum. */
    private String plain(Calc.Value v) {
        return v.p == 1 ? Calc.length(v.v, parts, true) : v.p == 0 ? v.v.decimal(6)
                : v.p == 2 ? v.v.over(Frac.of(144, 1)).decimal(3) + " " + getString(R.string.sq_ft)
                : v.v.over(Frac.of(1728, 1)).decimal(3) + " " + getString(R.string.cu_ft);
    }

    private void copyResult() {
        Calc.Result r = Calc.evaluate(entry.text, entry.carry);
        if (r.value == null) return;
        ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name), main(r.value)));
        if (Build.VERSION.SDK_INT < 33) Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show();  // newer phones show their own
    }
}
