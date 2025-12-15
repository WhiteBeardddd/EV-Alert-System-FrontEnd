package com.evalert.utils;

import com.evalert.models.AudioFrame;

public class AudioPreprocessor {

    private static final float PRE_EMPHASIS = 0.97f;
    private static final float RMS_THRESHOLD = 0.005f;

    public static AudioFrame process(byte[] pcmFrame) {
        float[] samples = pcm16ToFloat(pcmFrame);

        // Pre-emphasis
        for (int i = samples.length - 1; i > 0; i--) {
            samples[i] = samples[i] - PRE_EMPHASIS * samples[i - 1];
        }

        float rms = computeRMS(samples);
        if (rms < RMS_THRESHOLD) {
            return null; // drop frame
        }

        return new AudioFrame(samples, rms, System.currentTimeMillis());
    }

    private static float computeRMS(float[] samples) {
        float sum = 0f;
        for (float s : samples) sum += s * s;
        return (float) Math.sqrt(sum / samples.length);
    }

    private static float[] pcm16ToFloat(byte[] pcm) {
        float[] out = new float[pcm.length / 2];
        for (int i = 0; i < out.length; i++) {
            short s = (short) ((pcm[i * 2 + 1] << 8) | (pcm[i * 2] & 0xff));
            out[i] = s / 32768f;
        }
        return out;
    }
}
