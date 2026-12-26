package com.suit.sensortest;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ReadingsTest {

    @Test public void threeAxesWithUnit() {
        assertEquals("x 0.12   y 0.31   z 9.78 m/s\u00B2", Readings.format(3, "m/s\u00B2", new float[]{0.12f, 0.31f, 9.78f}));
    }

    @Test public void threeAxesWithoutUnit() {
        assertEquals("x 0.02   y 0.01   z 0.71", Readings.format(3, "", new float[]{0.02f, 0.01f, 0.71f, 0.5f}));
    }

    @Test public void negativeNumbersKeepTheirSign() {
        assertEquals("x -18.40   y 6.20   z -41.70 \u00B5T", Readings.format(3, "\u00B5T", new float[]{-18.4f, 6.2f, -41.7f}));
    }

    @Test public void singleValue() {
        assertEquals("1013.2 hPa", Readings.format(1, "hPa", new float[]{1013.21f}));
        assertEquals("5.0 cm", Readings.format(1, "cm", new float[]{5f, 0f, 0f}));
    }

    @Test public void shortArrayFallsBackToOneValue() {
        assertEquals("3.0 lx", Readings.format(3, "lx", new float[]{3f}));
    }

    @Test public void noDataIsADash() {
        assertEquals("\u2014", Readings.format(3, "m/s\u00B2", null));
        assertEquals("\u2014", Readings.format(1, "lx", new float[0]));
    }

    @Test public void noMinusSignOnZero() {
        assertEquals("x 0.00   y 0.00   z -0.02 m/s\u00B2", Readings.format(3, "m/s\u00B2", new float[]{-0.001f, 0.004f, -0.02f}));
        assertEquals("0.0 lx", Readings.format(1, "lx", new float[]{-0.04f}));
    }

    @Test public void junkValuesAreADash() {
        assertEquals("\u2014", Readings.format(1, "\u00B0C", new float[]{-1.0e30f}));
        assertEquals("\u2014", Readings.format(3, "rad/s", new float[]{0f, Float.NaN, 0f}));
        assertEquals("\u2014", Readings.format(1, "%", new float[]{Float.POSITIVE_INFINITY}));
    }

    @Test public void validLooksOnlyAtTheShownValues() {
        assertEquals(true, Readings.valid(3, new float[]{0.1f, 0.2f, 0.3f, Float.NaN}));
        assertEquals(true, Readings.valid(1, new float[]{22.5f}));
        assertEquals(false, Readings.valid(1, new float[]{-1.0e30f}));
        assertEquals(false, Readings.valid(3, null));
    }

    @Test public void countsPresentSensors() {
        assertEquals(2, Readings.count(new boolean[]{true, false, true}));
        assertEquals(0, Readings.count(new boolean[0]));
        assertEquals(0, Readings.count(null));
    }
}
