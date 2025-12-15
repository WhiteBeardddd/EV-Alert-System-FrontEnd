package com.evalert.models;

public class PlaybackBuffer {

    private final byte[] buffer;
    private int writePos = 0;
    private int size = 0;

    public PlaybackBuffer(int capacityBytes) {
        buffer = new byte[capacityBytes];
    }

    public synchronized void write(byte[] data, int length) {
        for (int i = 0; i < length; i++) {
            buffer[writePos] = data[i];
            writePos = (writePos + 1) % buffer.length;
            if (size < buffer.length) size++;
        }
    }

    public synchronized byte[] snapshot() {
        byte[] out = new byte[size];
        int start = (writePos - size + buffer.length) % buffer.length;
        for (int i = 0; i < size; i++) {
            out[i] = buffer[(start + i) % buffer.length];
        }
        return out;
    }

    public synchronized void clear() {
        writePos = 0;
        size = 0;
    }
}
