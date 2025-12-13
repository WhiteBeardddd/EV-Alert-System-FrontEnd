package com.evalert.controllers;

import android.content.Context;
import android.content.pm.PackageManager;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.AudioTrack;
import android.media.MediaRecorder;
import androidx.core.content.ContextCompat;
import java.io.ByteArrayOutputStream;

public class PhoneAudioController {

    // Audio Hardware and State Variables
    private AudioRecord recorder;
    private AudioTrack player;

    // Volatile keywords ensure threads see the most up-to-date state
    private volatile boolean isListening = false; // Controls the main recording thread loop
    private volatile boolean isPaused = false;   // Controls if read() is happening
    private volatile Boolean isPlaying = false;  // Controls playback state

    private final int sampleRate = 16000; // Hz: Standard for speech recognition
    private final int bufferSize;
    private ByteArrayOutputStream recordedData; // Stores audio data in memory

    /**
     * Constructor: Initializes AudioRecord and AudioTrack instances.
     */
    public PhoneAudioController(Context context) throws SecurityException {
        // Permission check is crucial before initializing hardware
        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            throw new SecurityException("RECORD_AUDIO permission is not granted!");
        }

        // Calculate minimum required buffer size
        bufferSize = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
        );

        // Initialize the Audio Recorder
        recorder = new AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
        );

        // Initialize the Audio Player
        player = new AudioTrack(
                android.media.AudioManager.STREAM_MUSIC,
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize,
                AudioTrack.MODE_STREAM
        );
    }

    /**
     * Starts the audio recording loop on a new thread.
     * Only clears data if starting fresh (i.e., recordedData is null).
     */
    public void startListening() {
        if (isListening) return; // Already running

        isListening = true;
        isPaused = false;

        // Only clear previous data if it's a fresh start
        if (recordedData == null) {
            recordedData = new ByteArrayOutputStream();
        }

        recorder.startRecording();

        new Thread(() -> {
            byte[] buffer = new byte[bufferSize];
            while (isListening) {
                if (!isPaused) {
                    // Read audio data and write to memory
                    int read = recorder.read(buffer, 0, buffer.length);
                    if (read > 0) {
                        recordedData.write(buffer, 0, read);
                    }
                } else {
                    // Sleep to prevent a busy-wait loop while paused
                    try {
                        Thread.sleep(100);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
            }

            // Final step: Stop the hardware when the loop terminates
            if (recorder.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING) {
                recorder.stop();
            }
        }).start();
    }

    /**
     * Stops the recording process and terminates the listening thread.
     */
    public void stopListening() {
        isListening = false; // Breaks the while loop
        isPaused = false;    // Reset pause state
    }

    /**
     * Pauses the recording by preventing data read/write, keeping hardware active.
     */
    public void pauseListening() {
        isPaused = true;
    }

    /**
     * Resumes the recording by allowing data read/write.
     */
    public void resumeListening() {
        isPaused = false;
    }

    /**
     * Toggles playback of the recorded audio.
     */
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
        if (recorder != null) {
            recorder.release();
            recorder = null;
        }
        if (player != null) {
            player.release();
            player = null;
        }
    }

    /**
     * Getter for the current playback status.
     */
    public Boolean getIsPlaying() {
        return isPlaying;
    }

    /**
     * Getter for the current listening status.
     */
    public Boolean getIsListening() {
        return isListening;
    }
}