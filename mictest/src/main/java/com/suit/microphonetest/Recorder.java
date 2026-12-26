package com.suit.microphonetest;

import android.annotation.SuppressLint;
import android.media.AudioDeviceInfo;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;

/** Records up to ten seconds into memory and reports how loud each twentieth of a second was. */
final class Recorder extends Thread {

    interface Listener {
        /** device is an AudioDeviceInfo type, or 0 when Android does not say. */
        void onPiece(double decibels, int device);
        /** length is 0 when the microphone could not be used. */
        void onDone(short[] sound, int length);
    }

    static final int RATE = 44100;
    private static final int SECONDS = 10;
    private static final int PIECE = RATE / 20;

    private final Listener listener;
    private volatile boolean stop;

    Recorder(Listener listener) {
        super("recorder");
        this.listener = listener;
    }

    void finish() { stop = true; }

    @SuppressLint("MissingPermission")  // checked before the recorder is started; without it the length is 0
    @Override
    public void run() {
        short[] all = new short[RATE * SECONDS];
        int length = 0;
        AudioRecord record = null;
        try {
            int min = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
            record = new AudioRecord(MediaRecorder.AudioSource.MIC, RATE, AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT, Math.max(min, PIECE * 8));
            if (record.getState() == AudioRecord.STATE_INITIALIZED) {
                record.startRecording();
                while (!stop && length < all.length) {
                    int got = record.read(all, length, Math.min(PIECE, all.length - length));
                    if (got <= 0) {  // the microphone was taken away; keep what is already there if it is worth hearing
                        if (length < RATE) length = 0;
                        break;
                    }
                    AudioDeviceInfo device = record.getRoutedDevice();
                    listener.onPiece(Levels.decibels(all, length, got), device == null ? 0 : device.getType());
                    length += got;
                }
            }
        } catch (IllegalArgumentException | IllegalStateException | SecurityException | UnsupportedOperationException e) {
            length = 0;
        } finally {
            if (record != null) {
                try { record.stop(); } catch (IllegalStateException ignored) { }
                record.release();
            }
        }
        listener.onDone(all, length);
    }
}
