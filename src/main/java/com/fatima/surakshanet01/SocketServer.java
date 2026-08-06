package com.fatima.surakshanet01;

import android.util.Log;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Runs on the Group Owner device.
 * Accepts incoming client connections.
 */
public class SocketServer {

    private static final String TAG = "SocketServer";

    public interface ServerListener {
        void onClientConnected(String clientAddress, SendReceive sendReceive);
        void onServerError(String reason);
    }

    private final SendReceive.Callback callback;
    private final ServerListener      listener;

    private ServerSocket       serverSocket;
    private ExecutorService    executor = Executors.newCachedThreadPool();
    private volatile boolean   running  = false;

    public SocketServer(SendReceive.Callback callback, ServerListener listener) {
        this.callback = callback;
        this.listener = listener;
    }

    public void start() {
        running = true;
        executor.execute(() -> {
            try {
                serverSocket = new ServerSocket(WiFiDirectManager.PORT);
                Log.d(TAG, "Server started on port " + WiFiDirectManager.PORT);

                while (running) {
                    Socket clientSocket = serverSocket.accept();
                    String addr = clientSocket.getInetAddress().getHostAddress();
                    Log.d(TAG, "Client connected: " + addr);

                    SendReceive sr = new SendReceive(clientSocket, callback, addr);
                    ConnectionManager.getInstance().addConnection(addr, clientSocket);
                    ConnectionManager.getInstance().addSendReceive(addr, sr);
                    sr.start();

                    if (listener != null) listener.onClientConnected(addr, sr);
                }

            } catch (IOException e) {
                if (running) {
                    Log.e(TAG, "Server error: " + e.getMessage());
                    if (listener != null) listener.onServerError(e.getMessage());
                }
            }
        });
    }

    public void stop() {
        running = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed())
                serverSocket.close();
        } catch (IOException ignored) {}
        executor.shutdownNow();
        Log.d(TAG, "Server stopped");
    }
}
