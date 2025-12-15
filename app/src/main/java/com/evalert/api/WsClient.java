package com.evalert.api;


import android.util.Log;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

import java.util.concurrent.TimeUnit;

public class WsClient {

    public interface Listener {
        void onConnected();
        void onDisconnected();
        void onMessage(String text);
        void onError(Throwable t);
    }

    private static final String TAG = "WsClient";

    private final OkHttpClient client;
    private final Request request;
    private WebSocket webSocket;
    private Listener listener;

    public WsClient(String url) {
        client = new OkHttpClient.Builder()
                .pingInterval(10, TimeUnit.SECONDS)
                .build();

        request = new Request.Builder()
                .url(url)
                .build();
    }

    public void connect(Listener listener) {
        this.listener = listener;
        webSocket = client.newWebSocket(request, socketListener);
    }

    public void send(String message) {
        if (webSocket != null) {
            webSocket.send(message);
        }
    }

    public void close() {
        if (webSocket != null) {
            webSocket.close(1000, "client_close");
            webSocket = null;
        }
    }

    private final WebSocketListener socketListener = new WebSocketListener() {

        @Override
        public void onOpen(WebSocket webSocket, okhttp3.Response response) {
            Log.d(TAG, "Connected");
            if (listener != null) listener.onConnected();
        }

        @Override
        public void onMessage(WebSocket webSocket, String text) {
            if (listener != null) listener.onMessage(text);
        }

        @Override
        public void onClosing(WebSocket webSocket, int code, String reason) {
            Log.d(TAG, "Closing: " + reason);
            if (listener != null) listener.onDisconnected();
        }

        @Override
        public void onFailure(WebSocket webSocket, Throwable t, okhttp3.Response response) {
            Log.e(TAG, "WS Error", t);
            if (listener != null) listener.onError(t);
        }
    };
}

