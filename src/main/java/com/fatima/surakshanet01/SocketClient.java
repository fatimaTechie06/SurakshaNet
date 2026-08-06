package com.fatima.surakshanet01;

import android.util.Log;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SocketClient {

    private static final String TAG        = "SocketClient";
    private static final int    TIMEOUT_MS = 8000;
    private static final int    MAX_RETRY  = 5;
    private static final int    RETRY_MS   = 2000;

    public interface ClientListener {
        void onConnected(String hostAddress, SendReceive sendReceive);
        void onConnectionFailed(String reason);
    }

    private final String               hostAddress;
    private final SendReceive.Callback callback;
    private final ClientListener       listener;
    private ExecutorService            executor;

    public SocketClient(String hostAddress,
                        SendReceive.Callback callback,
                        ClientListener listener) {
        this.hostAddress = hostAddress;
        this.callback    = callback;
        this.listener    = listener;
    }

    public void connect() {
        executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            for (int attempt = 1; attempt <= MAX_RETRY; attempt++) {
                Log.d(TAG, "Connect attempt " + attempt
                        + "/" + MAX_RETRY + " → " + hostAddress);
                try {
                    Socket socket = new Socket();
                    socket.setReuseAddress(true);
                    socket.setKeepAlive(true);
                    socket.setSoTimeout(0);
                    socket.connect(
                            new InetSocketAddress(hostAddress, WiFiDirectManager.PORT),
                            TIMEOUT_MS);

                    String addr = socket.getInetAddress().getHostAddress();
                    Log.d(TAG, "Connected to: " + addr);

                    // Fixed: constructor argument order (Socket, Callback, String)
                    SendReceive sr = new SendReceive(socket, callback, addr);
                    sr.start();

                    ConnectionManager.getInstance().addConnection(addr, socket);
                    ConnectionManager.getInstance().addSendReceive(addr, sr);

                    if (listener != null) listener.onConnected(addr, sr);
                    return;

                } catch (IOException e) {
                    Log.w(TAG, "Attempt " + attempt + " failed: " + e.getMessage());
                    if (attempt < MAX_RETRY) {
                        try { Thread.sleep(RETRY_MS); }
                        catch (InterruptedException ignored) { return; }
                    }
                }
            }
            if (listener != null)
                listener.onConnectionFailed(
                        "Could not connect to " + hostAddress
                                + " after " + MAX_RETRY + " attempts");
        });
    }

    public void shutdown() {
        if (executor != null) executor.shutdownNow();
    }
}
