package com.fatima.surakshanet01;

import android.util.Log;
import java.io.*;
import java.net.Socket;

/**
 * Runs on a background thread for one socket connection.
 * Reads incoming lines and notifies a Callback.
 */
public class SendReceive extends Thread {

    private static final String TAG = "SendReceive";

    public interface Callback {
        void onMessageReceived(String fromAddress, String message);
        void onConnectionLost(String fromAddress);
    }

    private final Socket   socket;
    private final Callback callback;
    private final String   peerAddress;

    private BufferedReader reader;
    private PrintWriter    writer;

    private volatile boolean running = true;

    public SendReceive(Socket socket, Callback callback, String peerAddress) {
        this.socket      = socket;
        this.callback    = callback;
        this.peerAddress = peerAddress;

        try {
            reader = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), "UTF-8"));
            writer = new PrintWriter(
                    new OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true);
        } catch (IOException e) {
            Log.e(TAG, "Stream setup failed: " + e.getMessage());
        }
    }

    @Override
    public void run() {
        Log.d(TAG, "Read loop started for " + peerAddress);
        try {
            String line;
            while (running && (line = reader.readLine()) != null) {
                if (callback != null) {
                    callback.onMessageReceived(peerAddress, line);
                }
            }
        } catch (IOException e) {
            if (running) {
                Log.e(TAG, "Read error from " + peerAddress + ": " + e.getMessage());
                if (callback != null) {
                    callback.onConnectionLost(peerAddress);
                }
            }
        } finally {
            close();
        }
        Log.d(TAG, "Read loop ended for " + peerAddress);
    }

    /** Thread-safe: call from any thread to send a line to this peer. */
    public void send(String message) {
        new Thread(() -> {
            if (writer != null && !socket.isClosed()) {
                writer.println(message);
                Log.d(TAG, "Sent to " + peerAddress + ": " + message);
            }
        }).start();
    }

    public void close() {
        running = false;
        try { if (socket != null && !socket.isClosed()) socket.close(); }
        catch (IOException ignored) {}
    }

    public String getPeerAddress() { return peerAddress; }
}
