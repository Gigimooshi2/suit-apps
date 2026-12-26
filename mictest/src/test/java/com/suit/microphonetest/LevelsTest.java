package com.suit.microphonetest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class LevelsTest {

    private static final int PIECE = 2205;

    private static short[] tone(double amplitude, double offset) {
        short[] s = new short[PIECE];
        for (int i = 0; i < s.length; i++) s[i] = (short) Math.round(offset + amplitude * Math.sin(2 * Math.PI * 440 * i / 44100));
        return s;
    }

    private static Levels.Verdict run(boolean finished, double... pieces) {
        Levels l = new Levels();
        for (int i = 0; i < Levels.SKIP; i++) l.add(-10);  // the click at the start must not count
        for (double db : pieces) l.add(db);
        return l.verdict(finished);
    }

    private static double[] repeat(double db, int times) {
        double[] d = new double[times];
        java.util.Arrays.fill(d, db);
        return d;
    }

    private static double[] join(double[]... parts) {
        int n = 0;
        for (double[] p : parts) n += p.length;
        double[] out = new double[n];
        n = 0;
        for (double[] p : parts) { System.arraycopy(p, 0, out, n, p.length); n += p.length; }
        return out;
    }

    @Test public void loudnessOfATone() {
        assertEquals(-3.0, Levels.decibels(tone(32767, 0), 0, PIECE), 0.1);
        assertEquals(-23.0, Levels.decibels(tone(3277, 0), 0, PIECE), 0.1);
    }

    @Test public void aConstantOffsetIsNotSound() {
        assertEquals(-23.0, Levels.decibels(tone(3277, 900), 0, PIECE), 0.1);
        assertEquals(Levels.NOTHING, Levels.decibels(tone(0, 900), 0, PIECE), 0);
    }

    @Test public void zerosAreNothing() {
        assertEquals(Levels.NOTHING, Levels.decibels(new short[PIECE], 0, PIECE), 0);
        assertEquals(Levels.NOTHING, Levels.decibels(new short[0], 0, 0), 0);
    }

    @Test public void sharesStayBetweenZeroAndOne() {
        assertEquals(0f, Levels.share(Levels.NOTHING), 0);
        assertEquals(0f, Levels.share(-60), 0);
        assertEquals(0.5f, Levels.share(-33), 0.001);
        assertEquals(1f, Levels.share(-2), 0);
    }

    @Test public void aVoiceInAQuietRoomWorks() {
        assertEquals(Levels.Verdict.WORKS, run(false, join(repeat(-58, 20), repeat(-28, 6))));
    }

    @Test public void aSoftVoiceStillWorks() {
        assertEquals(Levels.Verdict.WORKS, run(false, join(repeat(-62, 20), repeat(-42, 5))));
    }

    @Test public void aFarVoiceOnAQuietMicrophoneWorks() {
        assertEquals(Levels.Verdict.WORKS, run(false, join(repeat(-68, 20), repeat(-50, 5))));
    }

    @Test public void smallChangesInRoomNoiseAreNotAVoice() {
        assertEquals(Levels.Verdict.QUIET, run(true, join(repeat(-56, 40), repeat(-50, 20))));
    }

    @Test public void oneShortCrackleIsNotEnough() {
        assertEquals(Levels.Verdict.LISTENING, run(false, join(repeat(-58, 20), repeat(-28, 2))));
        assertEquals(Levels.Verdict.QUIET, run(true, join(repeat(-58, 20), repeat(-28, 2))));
    }

    @Test public void steadyLoudNoiseWorks() {
        assertEquals(Levels.Verdict.WORKS, run(false, repeat(-25, 12)));
    }

    @Test public void aBlockedMicrophoneIsSilent() {
        assertEquals(Levels.Verdict.LISTENING, run(false, repeat(Levels.NOTHING, 40)));
        assertEquals(Levels.Verdict.SILENT, run(false, repeat(Levels.NOTHING, 80)));
        assertEquals(Levels.Verdict.SILENT, run(true, repeat(-90, 10)));
    }

    @Test public void roomNoiseAloneIsQuiet() {
        assertEquals(Levels.Verdict.QUIET, run(true, repeat(-58, 100)));
    }

    @Test public void theClickAtTheStartDoesNotCount() {
        Levels l = new Levels();
        for (int i = 0; i < Levels.SKIP; i++) l.add(-5);
        for (int i = 0; i < 100; i++) l.add(-60);
        assertEquals(Levels.Verdict.QUIET, l.verdict(true));
        assertTrue(l.loudest() <= -60);
    }

    @Test public void stoppedAtOnce() {
        assertEquals(Levels.Verdict.SILENT, new Levels().verdict(true));
    }
}
