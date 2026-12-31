package com.suit.vibrationtest;

/** What the motor is told to do, as Android wants it: times in milliseconds, off and on in turn. */
final class Pattern {
    static final int BUZZ = 0, PULSES = 1, NONSTOP = 2;

    final long[] times;
    /** The place to start over from, or -1 for a pattern that ends. */
    final int repeat;

    private Pattern(long[] times, int repeat) {
        this.times = times;
        this.repeat = repeat;
    }

    static Pattern of(int mode) {
        if (mode == NONSTOP) return new Pattern(new long[]{0, 1000}, 0);
        if (mode == BUZZ) return new Pattern(new long[]{0, 1500}, -1);
        long[] t = new long[12];  // six times 0.25 seconds on, 0.25 off
        for (int i = 1; i < t.length; i++) t[i] = 250;
        return new Pattern(t, -1);
    }

    /** Off, on, off, on: zero or the chosen strength. */
    int[] strengths(int percent) {
        int[] a = new int[times.length];
        for (int i = 1; i < a.length; i += 2) a[i] = amplitude(percent);
        return a;
    }

    /** Android counts the strength from 1 to 255. */
    static int amplitude(int percent) { return Math.max(1, Math.min(255, Math.round(255 * percent / 100f))); }

    /** How long it takes, or -1 when it goes on until it is stopped. */
    long length() {
        if (repeat >= 0) return -1;
        long sum = 0;
        for (long t : times) sum += t;
        return sum;
    }

    /** Whether the motor should be running at this moment; the picture of the phone follows it. */
    boolean isOn(long ms) {
        if (repeat >= 0) return true;
        for (int i = 0; i < times.length; i++) {
            if (ms < times[i]) return i % 2 == 1;
            ms -= times[i];
        }
        return false;
    }
}
