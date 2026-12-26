package com.suit.microphonetest;

/** Judges what the microphone picked up. No Android classes, so it can be unit tested. */
final class Levels {

    enum Verdict { LISTENING, WORKS, QUIET, SILENT }

    /** Nothing at all: every sample is zero. */
    static final double NOTHING = -120;
    /** Below this only digital noise is left: the microphone is blocked or switched off. */
    private static final double BLOCKED = -80;
    /** A voice or a tap near the phone is louder than this. */
    private static final double VOICE = -52;
    /** Loud enough to count even when the room is noisy all the time. */
    private static final double LOUD = -30;
    /** A voice stands out from the quietest moment by this much. */
    private static final double RISE = 10;
    /** Pieces of 50 ms: the first ones hold the click of the microphone switching on. */
    static final int SKIP = 4;
    private static final int NEEDED = 4;
    private static final int LOUD_NEEDED = 10;
    /** After four seconds without a voice it is time to say so. */
    private static final int PATIENCE = 80;

    private int seen;
    private double quietest = 0;
    private double loudest = NOTHING;
    private final double[] heard = new double[4096];

    /** Loudness of a piece of sound in decibels: 0 is the loudest possible. */
    static double decibels(short[] sound, int from, int count) {
        if (count <= 0) return NOTHING;
        double sum = 0, mean = 0;
        for (int i = from; i < from + count; i++) mean += sound[i];
        mean /= count;  // some microphones have a constant offset, which is not sound
        for (int i = from; i < from + count; i++) sum += (sound[i] - mean) * (sound[i] - mean);
        double rms = Math.sqrt(sum / count);
        return rms < 0.01 ? NOTHING : Math.max(NOTHING, 20 * Math.log10(rms / 32768));
    }

    /** 0 to 1 for the picture and the percentage: -60 dB and below is empty, -6 dB and above is full. */
    static float share(double db) {
        return (float) Math.max(0, Math.min(1, (db + 60) / 54));
    }

    void add(double db) {
        seen++;
        if (seen <= SKIP || seen - SKIP > heard.length) return;
        heard[seen - SKIP - 1] = db;
        quietest = Math.min(quietest, db);
        loudest = Math.max(loudest, db);
    }

    double loudest() { return loudest; }

    /** While the test runs it stays LISTENING for four seconds before it gives a bad verdict. */
    Verdict verdict(boolean finished) {
        int count = Math.max(0, Math.min(seen - SKIP, heard.length));
        int voice = 0, loud = 0;
        for (int i = 0; i < count; i++) {
            if (heard[i] >= VOICE && heard[i] >= quietest + RISE) voice++;
            if (heard[i] >= LOUD) loud++;
        }
        if (voice >= NEEDED || loud >= LOUD_NEEDED) return Verdict.WORKS;
        if (!finished && count < PATIENCE) return Verdict.LISTENING;
        return loudest < BLOCKED ? Verdict.SILENT : Verdict.QUIET;
    }
}
