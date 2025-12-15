package com.evalert.controllers;

import android.content.Context;
import android.content.pm.PackageManager;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.AudioTrack;
import android.media.MediaRecorder;
import androidx.core.content.ContextCompat;
import java.io.ByteArrayOutputStream;

//public class PhoneAudioController {
//    private AudioRecord recorder;
//    private AudioTrack player;
//    private boolean isRecording = false;
//    private Boolean isPlaying = false;
//    private final int sampleRate = 16000; // Hz
//    private final int bufferSize;
//    private ByteArrayOutputStream recordedData; // store audio in memory
//
//    public PhoneAudioController(Context context) throws SecurityException {
//        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO)
//                != PackageManager.PERMISSION_GRANTED) {
//            throw new SecurityException("RECORD_AUDIO permission is not granted!");
//        }
//
//        bufferSize = AudioRecord.getMinBufferSize(
//                sampleRate,
//                AudioFormat.CHANNEL_IN_MONO,
//                AudioFormat.ENCODING_PCM_16BIT
//        );
//
//        recorder = new AudioRecord(
//                MediaRecorder.AudioSource.MIC,
//                sampleRate,
//                AudioFormat.CHANNEL_IN_MONO,
//                AudioFormat.ENCODING_PCM_16BIT,
//                bufferSize
//        );
//
//        player = new AudioTrack(
//                android.media.AudioManager.STREAM_MUSIC,
//                sampleRate,
//                AudioFormat.CHANNEL_OUT_MONO,
//                AudioFormat.ENCODING_PCM_16BIT,
//                bufferSize,
//                AudioTrack.MODE_STREAM
//        );
//    }
//
//    public void startListening() {
//        if (isRecording) return;
//
//        isRecording = true;
//        recorder.startRecording();
//        recordedData = new ByteArrayOutputStream();
//
//        new Thread(() -> {
//            byte[] buffer = new byte[bufferSize];
//            while (isRecording) {
//                int read = recorder.read(buffer, 0, buffer.length);
//                if (read > 0) {
//                    recordedData.write(buffer, 0, read); // store audio in memory
//                }
//            }
//            recorder.stop();
//        }).start();
//    }
//
//    public void stopListening() {
//        isRecording = false;
//    }
//
//    public void playback() {
//        if (recordedData == null) return;
//
//        if (isPlaying) { // toggle stop
//            player.stop();
//            isPlaying = false;
//        } else {
//            byte[] audioBytes = recordedData.toByteArray();
//            isPlaying = true;
//            player.play();
//            new Thread(() -> {
//                player.write(audioBytes, 0, audioBytes.length);
//                player.stop();
//                isPlaying = false;
//            }).start();
//        }
//    }
//
//    public void release() {
//        if (recorder != null) {
//            recorder.release();
//            recorder = null;
//        }
//        if (player != null) {
//            player.release();
//            player = null;
//        }
//    }
//}

import android.content.Context;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;

import com.evalert.models.AudioFrame;
import com.evalert.models.PlaybackBuffer;
import com.evalert.utils.AudioPreprocessor;

public class PhoneAudioController {

    public interface FrameListener {
        void onFrame(AudioFrame frame);
    }

    private static final int SAMPLE_RATE = 16000;
    private static final int FRAME_SAMPLES = 400;
    private static final int FRAME_BYTES = FRAME_SAMPLES * 2;
    private final PlaybackBuffer playbackBuffer;
    private final boolean enablePlayback;

    private final AudioRecord recorder;
    private AudioTrack player;
    private final FrameListener listener;

    private boolean isRecording = false;
    private Boolean isPlaying = false;

    public PhoneAudioController(Context context, boolean enablePlayback, FrameListener listener) {
        this.enablePlayback = enablePlayback;
        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            throw new SecurityException("RECORD_AUDIO permission is not granted!");
        }
        if (enablePlayback) {
            playbackBuffer = new PlaybackBuffer(16000 * 2 * 5);
        } else {
            playbackBuffer = null;
        }
        this.listener = listener;

        int bufferSize = AudioRecord.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
        );

        recorder = new AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
        );
                player = new AudioTrack(
                android.media.AudioManager.STREAM_MUSIC,
                SAMPLE_RATE,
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

        new Thread(this::captureLoop).start();
    }
    public byte[] getPlaybackSnapshot() {
        return enablePlayback ? playbackBuffer.snapshot() : null;
    }
    private void captureLoop() {
        byte[] readBuffer = new byte[1024];
        byte[] frameBuffer = new byte[FRAME_BYTES];
        int frameOffset = 0;

        while (isRecording) {
            int read = recorder.read(readBuffer, 0, readBuffer.length);
            if (read <= 0) continue;
            if (enablePlayback) {
                playbackBuffer.write(readBuffer, read); // MIRROR ONLY
            }

            for (int i = 0; i < read; i++) {
                frameBuffer[frameOffset++] = readBuffer[i];

                if (frameOffset == FRAME_BYTES) {
                    AudioFrame frame = AudioPreprocessor.process(frameBuffer);
                    if (frame != null && listener != null) {
                        listener.onFrame(frame);
                    }
                    frameOffset = 0;
                }
            }
        }

        recorder.stop();
    }

    public void stopListening() {
        isRecording = false;
    }

    public void release() {
        recorder.release();
    }
}

