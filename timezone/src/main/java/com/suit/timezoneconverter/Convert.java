package com.suit.timezoneconverter;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.Locale;
import java.util.TimeZone;

/** The time zone arithmetic: no Android classes, so it can be unit tested. */
final class Convert {

    private static final int MINUTE = 60_000;

    private Convert() { }

    /** The moment when clocks in this zone show the given date and time. Month is 0 to 11. */
    static long millis(TimeZone zone, int year, int month, int day, int hour, int minute) {
        Calendar c = new GregorianCalendar(zone, Locale.US);
        c.clear();
        c.set(year, month, day, hour, minute, 0);
        return c.getTimeInMillis();
    }

    /** {year, month (0 to 11), day, hour, minute} on the clocks of this zone at that moment. */
    static int[] fields(TimeZone zone, long millis) {
        Calendar c = new GregorianCalendar(zone, Locale.US);
        c.setTimeInMillis(millis);
        return new int[]{c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH),
                c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE)};
    }

    /** How many minutes the second zone is ahead of the first at that moment (negative: behind). */
    static int aheadMinutes(TimeZone from, TimeZone to, long millis) {
        return (to.getOffset(millis) - from.getOffset(millis)) / MINUTE;
    }

    /** +1 when it is already the next day in the second zone, -1 when it is still the day before, otherwise 0. */
    static int dayShift(TimeZone from, TimeZone to, long millis) {
        long a = Math.floorDiv(millis + from.getOffset(millis), 86_400_000L);
        long b = Math.floorDiv(millis + to.getOffset(millis), 86_400_000L);
        return (int) (b - a);
    }

    /** "+14:00", "-3:30" or "0:00". */
    static String hours(int minutes) {
        int abs = Math.abs(minutes);
        return sign(minutes) + String.format(Locale.US, "%d:%02d", abs / 60, abs % 60);
    }

    /** "GMT", "GMT-5" or "GMT+5:30" at that moment, so daylight saving time is included. */
    static String gmt(TimeZone zone, long millis) {
        int minutes = zone.getOffset(millis) / MINUTE;
        if (minutes == 0) return "GMT";
        int abs = Math.abs(minutes);
        return "GMT" + (abs % 60 == 0 ? sign(minutes) + abs / 60 : hours(minutes));
    }

    private static String sign(int minutes) { return minutes > 0 ? "+" : minutes < 0 ? "-" : ""; }
}
