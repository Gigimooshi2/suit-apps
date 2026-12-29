package com.suit.headphonealarm;

import android.media.MediaPlayer;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Stops sound players without letting a slow phone audio system freeze the screen. */
final class Players {

    /** Normally stopping takes a few milliseconds. Past this the app moves on and the phone finishes on its own. */
    private static final long WAIT_MS = 300;

    private Players() { }

    /** Stops and frees the player. The caller must drop its own reference first. */
    static void release(MediaPlayer player) {
        CountDownLatch done = new CountDownLatch(1);
        new Thread(() -> {
            try { player.stop(); } catch (RuntimeException ignored) { }
            try { player.release(); } catch (RuntimeException ignored) { }
            done.countDown();
        }, "release-player").start();
        try {
            done.await(WAIT_MS, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
