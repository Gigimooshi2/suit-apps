package com.suit.feetinchescalculator;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CalcTest {

    private static Calc.Value value(String s) {
        Calc.Result r = Calc.evaluate(s, null);
        assertNull(s + " " + r.problem, r.problem);
        return r.value;
    }

    private static void length(String s, String expected) {
        Calc.Value v = value(s);
        assertEquals(s, 1, v.p);
        assertEquals(s, expected, Calc.length(v.v, 16, true));
    }

    private static void problem(String s, Calc.Problem p) { assertEquals(s, p, Calc.evaluate(s, null).problem); }

    @Test public void adding() {
        length("5 ft 3 1/2 in + 2 ft 8 in", "7 ft 11 1/2 in");
        length("7/8 in + 5/16 in", "1 3/16 in");
        length("11 15/16 in + 1/16 in", "1 ft 0 in");
        length("6 ft + 6 in + 1/2 in", "6 ft 6 1/2 in");
    }

    @Test public void takingAway() {
        length("10 ft - 3 ft 4 3/4 in", "6 ft 7 1/4 in");
        length("1 ft - 1 ft 6 in", "-6 in");
        length("3 ft - 3 ft", "0 in");
    }

    @Test public void timesAndDivided() {
        length("3 ft 5 1/4 in * 6", "20 ft 7 1/2 in");
        length("8 ft : 3", "2 ft 8 in");
        length("4 * 16 in", "5 ft 4 in");
        assertEquals("6", value("8 ft : 16 in").v.decimal(4));
        assertEquals(0, value("8 ft : 16 in").p);
    }

    @Test public void timesComesBeforePlus() {
        length("2 ft + 3 * 4 in", "3 ft 0 in");
        length("10 ft - 2 * 1 1/2 in", "9 ft 9 in");
        length("6 ft : 2 + 1 in", "3 ft 1 in");
    }

    @Test public void areasAndVolumes() {
        Calc.Value floor = value("12 ft 6 in * 10 ft");
        assertEquals(2, floor.p);
        assertEquals("125", floor.v.over(Frac.of(144, 1)).decimal(3));
        Calc.Value slab = value("20 ft * 10 ft * 4 in");
        assertEquals(3, slab.p);
        assertEquals("66.667", slab.v.over(Frac.of(1728, 1)).decimal(3));
        assertEquals("2.469", slab.v.over(Frac.of(46656, 1)).decimal(3));
        length("12 ft * 10 ft : 8 ft", "15 ft 0 in");
        assertEquals("170", value("10 ft * 12 ft + 5 ft * 10 ft").v.over(Frac.of(144, 1)).decimal(3));
    }

    @Test public void thirdsStayExact() {
        Calc.Value third = value("1 ft : 3 : 3 : 3");
        assertFalse(Calc.exact(third.v, 64));
        Calc.Result back = Calc.evaluate("# * 27", third);
        assertEquals("1 ft 0 in", Calc.length(back.value.v, 16, true));
        assertTrue(Calc.exact(back.value.v, 16));
    }

    @Test public void rounding() {
        assertEquals("5 1/2 in", Calc.length(Frac.of("5.49"), 16, true));
        assertEquals("1 ft 0 in", Calc.length(Frac.of("11.99"), 16, true));
        assertEquals("12 in", Calc.length(Frac.of("11.99"), 16, false));
        assertEquals("5 31/64 in", Calc.length(Frac.of("5.49"), 64, true));
        assertEquals("0 in", Calc.length(Frac.of("-0.01"), 16, true));
        assertEquals("-3/4 in", Calc.length(Frac.of("-0.75"), 4, true));
    }

    @Test public void amounts() {
        assertEquals(Frac.of(127, 2), value("5 ft 3 1/2 in").v);
        assertEquals(Frac.of(63, 1), value("5 ft 3").v);
        assertEquals(Frac.of(66, 1), value("5.5 ft").v);
        assertEquals(Frac.of(1, 2), value("1/2 in").v);
        assertEquals(Frac.of(121, 2), value("5 ft 1/2 in").v);
        assertEquals(0, value("7").p);
        assertEquals("2.5", value("5 : 2").v.decimal(6));
    }

    @Test public void unfinishedSumsShowWhatIsThere() {
        length("5 ft + ", "5 ft 0 in");
        problem("", Calc.Problem.EMPTY);
    }

    @Test public void whatCannotBeWorkedOut() {
        problem("5 ft + 3", Calc.Problem.UNITS);
        problem("5 ft : 0", Calc.Problem.ZERO);
        problem("2 : 5 ft", Calc.Problem.IMPOSSIBLE);
        problem("2 ft * 2 ft * 2 ft * 2 ft", Calc.Problem.IMPOSSIBLE);
        problem("2 ft * 2 ft + 2 ft", Calc.Problem.IMPOSSIBLE);
    }
}
