package com.profans.pulseprank;

import android.content.Context;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;

final class PulseHaptics {
    static final int MAX_FREQUENCY = 32;
    private final boolean amplitudeControl;
    private final boolean hasMotor;
    private final Vibrator vibrator;

    PulseHaptics(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            VibratorManager vibratorManager = context.getSystemService(VibratorManager.class);
            this.vibrator = vibratorManager == null ? null : vibratorManager.getDefaultVibrator();
        } else {
            this.vibrator = context.getSystemService(Vibrator.class);
        }
        Vibrator vibrator = this.vibrator;
        hasMotor = vibrator != null && vibrator.hasVibrator();
        amplitudeControl = hasMotor && vibrator.hasAmplitudeControl();
    }

    boolean isAvailable() {
        return this.hasMotor;
    }

    void start(int strength, int frequency, boolean repeat) {
        if (!hasMotor) return;
        if (strength == 0) {
            stop();
            return;
        }
        int period = Math.round(1000f / frequency);
        int maxOn = Math.min(71, Math.round(period * 0.68f));
        int on = amplitudeControl ? maxOn : Math.round(15 + (maxOn - 15) * strength / 100f);
        int amplitude = amplitudeControl
                ? Math.round(10 + strength * 2.45f)
                : VibrationEffect.DEFAULT_AMPLITUDE;
        VibrationEffect effect = repeat
                ? VibrationEffect.createWaveform(new long[] {on, period - on}, new int[] {amplitude, 0}, 0)
                : VibrationEffect.createOneShot(on, amplitude);
        vibrator.vibrate(effect);
    }

    void stop() {
        if (this.hasMotor) {
            this.vibrator.cancel();
        }
    }
}
