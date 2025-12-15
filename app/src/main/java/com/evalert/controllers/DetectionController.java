package com.evalert.controllers;

import android.util.Log;

import com.evalert.models.AudioFrame;
import com.evalert.api.WsClient;

import org.json.JSONArray;
import org.json.JSONObject;

public class DetectionController {

    private final WsClient wsClient;

    public DetectionController(WsClient wsClient) {
        this.wsClient = wsClient;
    }

    public void sendFrame(AudioFrame frame) {
        try {
            JSONObject msg = new JSONObject();
            msg.put("type", "audio_frame");
            msg.put("sample_rate", 16000);
            msg.put("frame_size", frame.samples.length);
            msg.put("hop_size", 160);
            msg.put("timestamp", frame.timestamp);
            msg.put("rms", frame.rms);

            JSONArray audio = new JSONArray();
            for (float s : frame.samples) audio.put(s);
            msg.put("audio", audio);

            wsClient.send(msg.toString());
            Log.d("AUDIO_DETECTIO", frame.toString());
        } catch (Exception e) {
            Log.e("Websocket Error", "Send Frame error", e);
            e.printStackTrace();
        }
    }
}
