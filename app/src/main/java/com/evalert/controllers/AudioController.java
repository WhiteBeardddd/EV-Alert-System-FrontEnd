//package com.evalert.controllers;
//
//import android.content.Context;
//import android.media.AudioFormat;
//import android.media.AudioRecord;
//import android.media.MediaRecorder;
//import android.util.Log;
//
//import com.evalert.api.WebSocketManager;
//
//import java.util.concurrent.ExecutorService;
//import java.util.concurrent.Executors;
//
//public class AudioController {
//
//    private static final int SAMPLE_RATE = 16000; // 16kHz
//    private static final int BUFFER_SIZE = AudioRecord.getMinBufferSize(
//            SAMPLE_RATE,
//            AudioFormat.CHANNEL_IN_MONO,
//            AudioFormat.ENCODING_PCM_16BIT
//    );
//
//    private final Context context;
//    private AudioRecord audioRecord;
//    private boolean isRecording = false;
//    private final ExecutorService executor = Executors.newSingleThreadExecutor();
//    private final WebSocketManager webSocketManager;
//
//    public AudioController(Context context) {
//        this.context = context;
//        this.webSocketManager = WebSocketManager.getInstance(context);
//    }
//
//    public void startListening() {
//        if (isRecording) return;
//
//        audioRecord = new AudioRecord(
//                MediaRecorder.AudioSource.MIC,
//                SAMPLE_RATE,
//                AudioFormat.CHANNEL_IN_MONO,
//                AudioFormat.ENCODING_PCM_16BIT,
//                BUFFER_SIZE
//        );
//
//        audioRecord.startRecording();
//        isRecording = true;
//
//        executor.execute(() -> {
//            byte[] buffer = new byte[BUFFER_SIZE];
//            while (isRecording) {
//                int read = audioRecord.read(buffer, 0, BUFFER_SIZE);
//                if (read > 0) {
//                    // Send audio chunk to backend via WebSocket
//                    webSocketManager.sendAudioChunk(buffer, read);
//                }
//            }
//        });
//
//        Log.d("AudioController", "Started listening");
//    }
//
//    public void stopListening() {
//        if (!isRecording) return;
//
//        isRecording = false;
//        audioRecord.stop();
//        audioRecord.release();
//        audioRecord = null;
//
//        Log.d("AudioController", "Stopped listening");
//    }
//}
