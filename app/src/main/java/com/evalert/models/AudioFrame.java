package com.evalert.models;


public class AudioFrame {
    public final float[] samples;
    public final float rms;
    public final long timestamp;

    public AudioFrame(float[] samples, float rms, long timestamp) {
        this.samples = samples;
        this.rms = rms;
        this.timestamp = timestamp;
    }
}
