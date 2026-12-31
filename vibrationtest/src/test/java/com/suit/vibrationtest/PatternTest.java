package com.suit.vibrationtest;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PatternTest {

    @Test public void oneBuzz() {
        Pattern p = Pattern.of(Pattern.BUZZ);
        assertEquals(1500, p.length());
        assertTrue(p.isOn(0));
        assertTrue(p.isOn(1499));
        assertFalse(p.isOn(1500));
        assertArrayEquals(new int[]{0, 255}, p.strengths(100));
    }

    @Test public void sixPulses() {
        Pattern p = Pattern.of(Pattern.PULSES);
        assertEquals(2750, p.length());
        int pulses = 0;
        boolean was = false;
        for (long t = 0; t < 3000; t += 10) {
            if (p.isOn(t) && !was) pulses++;
            was = p.isOn(t);
        }
        assertEquals(6, pulses);
        assertTrue(p.isOn(100));
        assertFalse(p.isOn(300));
        assertTrue(p.isOn(600));
        int[] a = p.strengths(50);
        for (int i = 0; i < a.length; i++) assertEquals(i % 2 == 0 ? 0 : 128, a[i]);
    }

    @Test public void nonstopNeverEnds() {
        Pattern p = Pattern.of(Pattern.NONSTOP);
        assertEquals(-1, p.length());
        assertEquals(0, p.repeat);
        assertTrue(p.isOn(10_000_000));
    }

    @Test public void strengthStaysInAndroidsRange() {
        assertEquals(255, Pattern.amplitude(100));
        assertEquals(26, Pattern.amplitude(10));
        assertEquals(1, Pattern.amplitude(0));
        assertEquals(255, Pattern.amplitude(200));
    }
}
