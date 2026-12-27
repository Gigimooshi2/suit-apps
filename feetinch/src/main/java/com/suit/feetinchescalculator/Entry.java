package com.suit.feetinchescalculator;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** What the keys do to the sum. Every key keeps the sum valid; a key that makes no sense does nothing. */
final class Entry {

    private static final int LONGEST_NUMBER = 9, LONGEST_SUM = 400, STEPS_BACK = 200;
    private static final Pattern NUMBER = Pattern.compile("(?:^| )(\\d+\\.?\\d*)$");
    private static final Pattern FRACTION = Pattern.compile("(?:^|(?<= ))\\d+/\\d+ in$");

    String text = "";
    Calc.Value carry;
    private final Deque<Object[]> before = new ArrayDeque<>();

    /** The amount being typed: everything after the last operator. */
    private String current() {
        int at = -1;
        for (String o : new String[]{" + ", " - ", " * ", " : "}) at = Math.max(at, text.lastIndexOf(o));
        return at < 0 ? text : text.substring(at + 3);
    }

    private boolean endsWithOperator() { return text.endsWith(" ") && !text.isEmpty(); }

    private String number() {
        Matcher m = NUMBER.matcher(current());
        return m.find() ? m.group(1) : null;
    }

    private void change(String to) {
        if (to.equals(text) || to.length() > LONGEST_SUM) return;
        before.push(new Object[]{text, carry});
        if (before.size() > STEPS_BACK) before.removeLast();
        text = to;
    }

    void digit(char c) {
        String now = current(), n = number();
        if (now.equals("#")) change(String.valueOf(c));
        else if (now.endsWith(" in")) return;
        else if (now.endsWith(" ft")) change(text + " " + c);
        else if (n == null) change(text + c);
        else if (n.equals("0")) change(text.substring(0, text.length() - 1) + c);
        else if (n.length() < LONGEST_NUMBER) change(text + c);
    }

    void point() {
        String now = current(), n = number();
        if (now.equals("#")) change("0.");
        else if (now.endsWith(" in")) return;
        else if (now.endsWith(" ft")) change(text + " 0.");
        else if (n == null) change(text + "0.");
        else if (!n.contains(".") && n.length() < LONGEST_NUMBER) change(text + ".");
    }

    private String trimmed() { return text.endsWith(".") ? text.substring(0, text.length() - 1) : text; }

    void feet() { if (number() != null && !current().contains(" ft")) change(trimmed() + " ft"); }

    void inches() { if (number() != null) change(trimmed() + " in"); }

    /** Adds the fraction to the inches; a second fraction replaces the first. */
    void fraction(String f) {
        String now = current(), n = number();
        if (now.equals("#")) change(f + " in");
        else if (FRACTION.matcher(now).find()) change(text.substring(0, text.lastIndexOf(' ', text.length() - 4) + 1) + f + " in");
        else if (now.endsWith(" in")) {
            String size = now.substring(0, now.length() - 3);
            if (!size.substring(size.lastIndexOf(' ') + 1).contains(".")) change(text.substring(0, text.length() - 3) + " " + f + " in");
        } else if (now.endsWith(" ft")) change(text + " " + f + " in");
        else if (n == null) change(text + f + " in");
        else if (!n.contains(".")) change(text + " " + f + " in");
    }

    void operator(char o) {
        if (text.isEmpty()) return;
        if (endsWithOperator()) { change(text.substring(0, text.length() - 3) + " " + o + " "); return; }
        String s = trimmed();
        if (number() != null && current().contains(" ft ")) s += " in";
        change(s + " " + o + " ");
    }

    /** Puts the result in the place of the sum, so the next key goes on with it. */
    void equals() {
        if (text.equals("#")) return;
        Calc.Result r = Calc.evaluate(text, carry);
        if (r.value == null) return;
        Object[] old = {text, carry};
        before.push(old);
        text = "#";
        carry = r.value;
    }

    void clear() { change(""); }

    /** The sum without its last sign, for a sum kept from before (its key presses are not known any more). */
    static String shorter(String s) {
        if (s.matches(".* [-+*:] $")) return s.substring(0, s.length() - 3);
        Matcher f = FRACTION.matcher(s);
        if (f.find()) s = s.substring(0, f.start());
        else if (s.endsWith(" ft") || s.endsWith(" in")) s = s.substring(0, s.length() - 3);
        else if (!s.isEmpty()) s = s.substring(0, s.length() - 1);
        return s.endsWith(" ") && !s.matches(".* [-+*:] $") ? s.substring(0, s.length() - 1) : s;
    }

    /** One key press back. */
    void erase() {
        if (before.isEmpty()) { text = shorter(text); return; }
        Object[] old = before.pop();
        text = (String) old[0];
        carry = (Calc.Value) old[1];
    }
}
