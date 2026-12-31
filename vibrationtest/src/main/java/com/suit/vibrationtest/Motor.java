package com.suit.vibrationtest;

import android.content.Context;
import android.media.AudioAttributes;
import android.os.Build;
import android.os.VibrationAttributes;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;

/** The vibration motor. Everything runs as an alarm: Android mutes other vibrations in battery saver or when touch feedback is off. */
final class Motor {
    private final Vibrator vibrator;

    Motor(Context context) {
        vibrator = Build.VERSION.SDK_INT >= 31
                ? ((VibratorManager) context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE)).getDefaultVibrator()
                : (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
    }

    boolean exists() { return vibrator != null && vibrator.hasVibrator(); }

    boolean hasStrengths() { return exists() && Build.VERSION.SDK_INT >= 26 && vibrator.hasAmplitudeControl(); }

    @SuppressWarnings("deprecation")
    void run(Pattern p, int percent) {
        AudioAttributes alarm = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
        if (Build.VERSION.SDK_INT < 26) {
            vibrator.vibrate(p.times, p.repeat, alarm);
            return;
        }
        VibrationEffect effect = hasStrengths() ? VibrationEffect.createWaveform(p.times, p.strengths(percent), p.repeat)
                : VibrationEffect.createWaveform(p.times, p.repeat);
        if (Build.VERSION.SDK_INT >= 33) vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM));
        else vibrator.vibrate(effect, alarm);
    }

    void stop() { if (vibrator != null) vibrator.cancel(); }
}
