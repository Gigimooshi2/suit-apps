package com.suit.timezoneconverter;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.TimeZone;

public class ConvertTest {

    private static final TimeZone NY = TimeZone.getTimeZone("America/New_York");
    private static final TimeZone LA = TimeZone.getTimeZone("America/Los_Angeles");
    private static final TimeZone LONDON = TimeZone.getTimeZone("Europe/London");
    private static final TimeZone TOKYO = TimeZone.getTimeZone("Asia/Tokyo");
    private static final TimeZone INDIA = TimeZone.getTimeZone("Asia/Kolkata");
    private static final TimeZone NEPAL = TimeZone.getTimeZone("Asia/Kathmandu");
    private static final TimeZone UTC = TimeZone.getTimeZone("UTC");

    private static int[] convert(TimeZone a, TimeZone b, int y, int mo, int d, int h, int mi) {
        return Convert.fields(b, Convert.millis(a, y, mo, d, h, mi));
    }

    @Test public void newYorkAfternoonIsNextMorningInTokyo() {
        assertArrayEquals(new int[]{2027, 0, 15, 5, 0}, convert(NY, TOKYO, 2027, 0, 14, 15, 0));
        assertEquals(1, Convert.dayShift(NY, TOKYO, Convert.millis(NY, 2027, 0, 14, 15, 0)));
    }

    @Test public void tokyoMorningIsTheDayBeforeInLosAngeles() {
        assertArrayEquals(new int[]{2026, 11, 31, 16, 30}, convert(TOKYO, LA, 2027, 0, 1, 9, 30));
        assertEquals(-1, Convert.dayShift(TOKYO, LA, Convert.millis(TOKYO, 2027, 0, 1, 9, 30)));
    }

    @Test public void sameDay() {
        assertEquals(0, Convert.dayShift(NY, LONDON, Convert.millis(NY, 2027, 0, 14, 9, 0)));
    }

    @Test public void halfHourAndQuarterHourZones() {
        assertArrayEquals(new int[]{2027, 0, 14, 17, 30}, convert(UTC, INDIA, 2027, 0, 14, 12, 0));
        assertArrayEquals(new int[]{2027, 0, 14, 17, 45}, convert(UTC, NEPAL, 2027, 0, 14, 12, 0));
    }

    @Test public void theWeeksWhenOnlyAmericaHasChangedItsClocks() {
        // 2027: US clocks change on 14 March, UK clocks on 28 March.
        assertEquals(300, Convert.aheadMinutes(NY, LONDON, Convert.millis(NY, 2027, 2, 10, 12, 0)));
        assertEquals(240, Convert.aheadMinutes(NY, LONDON, Convert.millis(NY, 2027, 2, 20, 12, 0)));
        assertEquals(300, Convert.aheadMinutes(NY, LONDON, Convert.millis(NY, 2027, 3, 5, 12, 0)));
    }

    @Test public void aTimeSkippedInSpringMovesForward() {
        assertArrayEquals(new int[]{2027, 2, 14, 3, 30}, convert(NY, NY, 2027, 2, 14, 2, 30));
    }

    @Test public void leapDay() {
        assertArrayEquals(new int[]{2028, 1, 29, 8, 0}, convert(NY, TOKYO, 2028, 1, 28, 18, 0));
    }

    @Test public void hourTexts() {
        assertEquals("+14:00", Convert.hours(840));
        assertEquals("-3:30", Convert.hours(-210));
        assertEquals("+5:45", Convert.hours(345));
        assertEquals("-0:30", Convert.hours(-30));
        assertEquals("0:00", Convert.hours(0));
    }

    @Test public void gmtTexts() {
        long winter = Convert.millis(UTC, 2027, 0, 14, 12, 0), summer = Convert.millis(UTC, 2027, 6, 14, 12, 0);
        assertEquals("GMT-5", Convert.gmt(NY, winter));
        assertEquals("GMT-4", Convert.gmt(NY, summer));
        assertEquals("GMT", Convert.gmt(LONDON, winter));
        assertEquals("GMT+1", Convert.gmt(LONDON, summer));
        assertEquals("GMT+5:30", Convert.gmt(INDIA, winter));
    }

    @Test public void thereAndBackAgain() {
        for (int h = 0; h < 24; h++) {
            long t = Convert.millis(INDIA, 2027, 5, 1, h, 15);
            int[] la = Convert.fields(LA, t);
            assertEquals(t, Convert.millis(LA, la[0], la[1], la[2], la[3], la[4]));
        }
    }
}
