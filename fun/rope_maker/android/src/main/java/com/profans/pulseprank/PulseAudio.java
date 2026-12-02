package com.profans.pulseprank;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import java.util.HashSet;
import java.util.Set;

final class PulseAudio {
    private int desiredFrequency;
    private final int fast;
    private final int medium;
    private int playingSample;
    private final SoundPool pool;
    private final Set<Integer> ready = new HashSet<>();
    private final int slow;
    private int stream;
    private final int tap;

    PulseAudio(Context context) {
        SoundPool soundPoolBuild = new SoundPool.Builder().setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).setMaxStreams(1).build();
        this.pool = soundPoolBuild;
        soundPoolBuild.setOnLoadCompleteListener((source, sample, status) -> onLoaded(sample, status));
        this.tap = soundPoolBuild.load(context, R.raw.arc_tap, 1);
        this.slow = soundPoolBuild.load(context, R.raw.arc_slow, 1);
        this.medium = soundPoolBuild.load(context, R.raw.arc_medium, 1);
        this.fast = soundPoolBuild.load(context, R.raw.arc_fast, 1);
    }

    private void onLoaded(int sample, int status) {
        if (status != 0) {
            return;
        }
        this.ready.add(sample);
        int rate = this.desiredFrequency;
        if (rate > 0) {
            loop(rate);
        }
    }

    void preview() {
        stop();
        if (this.ready.contains(tap)) {
            this.stream = this.pool.play(this.tap, 0.85f, 0.85f, 1, 0, 1.0f);
        }
    }

    void loop(int frequency) {
        desiredFrequency = frequency;
        int sample = frequency <= 4 ? slow : frequency <= 12 ? medium : fast;
        float sourceFrequency = frequency <= 4 ? 2f : frequency <= 12 ? 8f : 20f;
        if (!ready.contains(sample)) return;
        float rate = frequency / sourceFrequency;
        if (stream != 0 && playingSample == sample) {
            pool.setRate(stream, rate);
            return;
        }
        if (stream != 0) pool.stop(stream);
        playingSample = sample;
        stream = pool.play(sample, 0.78f, 0.78f, 1, -1, rate);
    }

    void stop() {
        this.desiredFrequency = 0;
        this.playingSample = 0;
        int i = this.stream;
        if (i != 0) {
            this.pool.stop(i);
        }
        this.stream = 0;
    }

    void close() {
        stop();
        this.pool.setOnLoadCompleteListener(null);
        this.pool.release();
    }
}
