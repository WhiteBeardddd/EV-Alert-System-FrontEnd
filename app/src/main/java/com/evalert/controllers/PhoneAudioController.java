package com.evalert.controllers;

import android.content.Context;
import android.content.pm.PackageManager;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.AudioTrack;
import android.media.MediaRecorder;
import androidx.core.content.ContextCompat;
import java.io.ByteArrayOutputStream;
import android.util.Log;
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

    private volatile boolean isPaused = false;

    private final int sampleRate = 16000; // Hz: Standard for speech recognition
    private final int bufferSize;
    private ByteArrayOutputStream recordedData; // Stores audio data in memory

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

        bufferSize = AudioRecord.getMinBufferSize(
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

        try {
            while (isRecording) {
                int read = recorder.read(readBuffer, 0, readBuffer.length);
                if (read <= 0) continue;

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
        } catch (Exception e) {
            Log.e("PhoneAudioController", "PhoneAudioControllerError", e);
        } finally {
            recorder.stop();
        }
    }

    public void stopListening() {
        isRecording = false;  // tell the thread to exit
        if (recorder.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING) {
            recorder.stop();  // force stop the recorder
        }
    }

    public void pauseListening() {
        isPaused = true;
    }


    public void resumeListening() {
        isPaused = false;
    }

    public void playback() {
        if (recordedData == null || recordedData.size() == 0) return;

        if (isPlaying) { // Stop playback
            player.stop();
            isPlaying = false;
        } else { // Start playback
            byte[] audioBytes = recordedData.toByteArray();
            isPlaying = true;
            player.play();
            new Thread(() -> {
                player.write(audioBytes, 0, audioBytes.length);

                // Need to ensure the player is in a state we can stop it safely
                if (player.getPlayState() == AudioTrack.PLAYSTATE_PLAYING ||
                        player.getPlayState() == AudioTrack.PLAYSTATE_STOPPED) {
                    player.stop();
                }
                isPlaying = false;
            }).start();
        }
    }

    /**
     * Clears all recorded audio data from memory.
     */
    public void clearRecordedData() {
        if (recordedData != null) {
            recordedData.reset();
            recordedData = null;
        }
    }

    /**
     * Releases hardware resources. Should be called in onDestroy().
     */
    public void release() {
        recorder.release();
    }
    public boolean getIsPlaying() {
        return isPlaying;
    }
}

