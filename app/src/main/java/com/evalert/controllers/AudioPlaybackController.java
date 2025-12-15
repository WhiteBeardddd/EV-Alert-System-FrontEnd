package com.evalert.controllers;


import android.media.AudioFormat;
import android.media.AudioTrack;
import android.media.AudioManager;

public class AudioPlaybackController {

    private final AudioTrack player;
    private boolean isPlaying = false;

    public AudioPlaybackController() {
        int bufferSize = AudioTrack.getMinBufferSize(
                16000,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
        );

        player = new AudioTrack(
                AudioManager.STREAM_MUSIC,
                16000,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize,
                AudioTrack.MODE_STREAM
        );
    }

    public void play(byte[] pcmData) {
        if (pcmData == null || pcmData.length == 0) return;

        new Thread(() -> {
            isPlaying = true;
            player.play();
            player.write(pcmData, 0, pcmData.length);
            player.stop();
            isPlaying = false;
        }).start();
    }

    public void release() {
        player.release();
    }
}

