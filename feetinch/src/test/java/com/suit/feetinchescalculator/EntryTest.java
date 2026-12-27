package com.suit.feetinchescalculator;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class EntryTest {

    /** Keys separated by spaces: digits, ft, in, fractions such as 1/2, operators, = E C and "." */
    private static Entry keys(String all) {
        Entry e = new Entry();
        for (String k : all.split(" ")) {
            if (k.equals("ft")) e.feet();
            else if (k.equals("in")) e.inches();
            else if (k.equals("=")) e.equals();
            else if (k.equals("E")) e.erase();
            else if (k.equals("C")) e.clear();
            else if (k.equals(".")) e.point();
            else if (k.contains("/")) e.fraction(k);
            else if ("+-*:".contains(k)) e.operator(k.charAt(0));
            else e.digit(k.charAt(0));
        }
        return e;
    }

    private static void typed(String all, String expected) { assertEquals(all, expected, keys(all).text); }

    @Test public void aFullLength() {
        typed("5 ft 3 1/2", "5 ft 3 1/2 in");
        typed("5 ft 3 in", "5 ft 3 in");
        typed("1 2 ft 1 1 1/16 + 6 in", "12 ft 11 1/16 in + 6 in");
        typed("5 ft 1/2", "5 ft 1/2 in");
        typed("1/2", "1/2 in");
        typed("3 in 1/2", "3 1/2 in");
    }

    @Test public void inchesWithoutTheKey() { typed("5 ft 3 + 2 ft", "5 ft 3 in + 2 ft"); }

    @Test public void aSecondFractionReplacesTheFirst() {
        typed("3 1/2 3/4", "3 3/4 in");
        typed("1/2 3/4", "3/4 in");
        typed("5 ft 1/2 3/4", "5 ft 3/4 in");
        typed("2 ft + 5 ft 3 1/2 15/16", "2 ft + 5 ft 3 15/16 in");
    }

    @Test public void keysWithoutASenseDoNothing() {
        typed("ft in + = E", "");
        typed("5 ft ft", "5 ft");
        typed("5 in 7", "5 in");
        typed("5 in ft", "5 in");
        typed("3 . 5 1/2", "3.5");
        typed("3 . 5 in 1/2", "3.5 in");
        typed("1 . 2 . 3", "1.23");
        typed("5 ft 3 ft", "5 ft 3");
    }

    @Test public void zerosAndPoints() {
        typed("0 0 7", "7");
        typed(". 5 ft", "0.5 ft");
        typed("5 . ft", "5 ft");
        typed("5 . + 2", "5 + 2");
        typed("5 ft . 5 in", "5 ft 0.5 in");
        typed("1 2 3 4 5 6 7 8 9 1 2", "123456789");
    }

    @Test public void changingTheOperator() { typed("5 ft + - * 2", "5 ft * 2"); }

    @Test public void erasingGoesBackOneKey() {
        typed("5 ft 3 1/2 E", "5 ft 3");
        typed("5 ft 3 1/2 E E E E", "");
        typed("5 ft + 2 ft = E", "5 ft + 2 ft");
        typed("5 ft C E", "5 ft");
    }

    @Test public void erasingASumFromBefore() {
        String s = "5 ft 3 1/2 in + 12.5 in * 2";
        String[] steps = {"5 ft 3 1/2 in + 12.5 in * ", "5 ft 3 1/2 in + 12.5 in", "5 ft 3 1/2 in + 12.5", "5 ft 3 1/2 in + 12.", "5 ft 3 1/2 in + 12",
                "5 ft 3 1/2 in + 1", "5 ft 3 1/2 in + ", "5 ft 3 1/2 in", "5 ft 3", "5 ft", "5", "", ""};
        for (String step : steps) { s = Entry.shorter(s); assertEquals(step, s); }
        assertEquals("", Entry.shorter("1/2 in"));
        assertEquals("2 ft + ", Entry.shorter("2 ft + 1/2 in"));
        assertEquals("", Entry.shorter("#"));
    }

    @Test public void goingOnWithAResult() {
        Entry e = keys("5 ft + 2 ft = * 2");
        assertEquals("# * 2", e.text);
        assertEquals("14 ft 0 in", Calc.length(Calc.evaluate(e.text, e.carry).value.v, 16, true));
        typed("5 ft = 7", "7");
        typed("5 ft = 1/2", "1/2 in");
        typed("5 ft = .", "0.");
        typed("5 ft = ft", "#");
    }

    @Test public void equalsNeedsAResult() { typed("5 ft + 2 =", "5 ft + 2"); }
}
