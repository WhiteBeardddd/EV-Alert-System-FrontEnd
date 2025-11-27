package com.evalert.controllers;

import android.content.Context;
import android.content.pm.PackageManager;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.AudioTrack;
import android.media.MediaRecorder;

import androidx.core.content.ContextCompat;

public class PhoneAudioController {
    private AudioRecord recorder;
    private AudioTrack player;
    private boolean isRecording = false;

    private final int sampleRate = 44100; // Hz
    private final int bufferSize;

    public PhoneAudioController(Context context ) throws SecurityException
    {
        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            throw new SecurityException("RECORD_AUDIO permission is not granted!");
        }

        // Determine minimum buffer size for AudioRecord
        bufferSize = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
        );

        // Initialize AudioRecord for mic input
        recorder = new AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
        );

        // Initialize AudioTrack for playback
        player = new AudioTrack(
                android.media.AudioManager.STREAM_MUSIC,
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize,
                AudioTrack.MODE_STREAM
        );
    }

    public void startListening() {
        if (isRecording) return;

        isRecording = true;
        recorder.startRecording();
        player.play();

        new Thread(() -> {
            byte[] buffer = new byte[bufferSize];
            while (isRecording) {
                int read = recorder.read(buffer, 0, buffer.length);
                if (read > 0) {
                    player.write(buffer, 0, read);
                }
            }
            recorder.stop();
            player.stop();
        }).start();
    }

    public void stopListening() {
        isRecording = false;
    }

    public void release() {
        if (recorder != null) {
            recorder.release();
            recorder = null;
        }
        if (player != null) {
            player.release();
            player = null;
        }
    }
}
