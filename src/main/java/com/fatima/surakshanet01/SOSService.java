package com.fatima.surakshanet01;

import android.app.*;
import android.content.Intent;
import android.os.*;
import android.util.Log;
import androidx.core.app.NotificationCompat;
import java.util.*;

public class SOSService extends Service
        implements SocketServer.ServerListener,
        SocketClient.ClientListener {

    private static final String TAG        = "SOSService";
    private static final int    NOTIF_ID   = 1001;
    private static final String CHANNEL_ID = "surakshanet_sos";

    public static final String ACTION_START    = "com.fatima.surakshanet01.SOS_START";
    public static final String ACTION_STOP     = "com.fatima.surakshanet01.SOS_STOP";
    public static final String ACTION_SEND_SOS = "com.fatima.surakshanet01.SEND_SOS";

    public static final String EXTRA_IS_OWNER  = "is_owner";
    public static final String EXTRA_HOST_ADDR = "host_addr";
    public static final String EXTRA_MY_ADDR   = "my_addr";
    public static final String EXTRA_MY_NAME   = "my_name";

    private final Map<String, SendReceive> peers =
            Collections.synchronizedMap(new LinkedHashMap<>());

    private SocketServer socketServer;
    private SocketClient socketClient;

    private String  myAddr;
    private String  myName;
    private boolean isGroupOwner;
    private String  hostAddr;
    private boolean socketsStarted = false;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private static SOSService instance;
    public static SOSService getInstance() { return instance; }
    public Map<String, SendReceive> getPeers() { return peers; }
    public String getMyAddr() { return myAddr; }

    // ── Own MeshListener — receives SOS even when ChatActivity is closed ──

    private final MeshManager.MeshListener sosListener =
            new MeshManager.MeshListener() {
                @Override
                public void onMessageDelivered(String fromSocket,
                                               String rawPayload, int hopCount) {
                    // Chat messages — ChatActivity handles these when open
                }

                @Override
                public void onSOSDelivered(String senderAddress,
                                           long timestamp, int hopCount) {
                    // Ignore SOS we sent ourselves
                    if (myAddr != null && myAddr.equals(senderAddress)) return;

                    Log.d(TAG, "SOS received from " + senderAddress
                            + " hops=" + hopCount);
                    showSOSAlert(senderAddress, timestamp, hopCount);
                }
            };

    // ── SendReceive callback ──────────────────────────────────────────────

    private final SendReceive.Callback socketCallback =
            new SendReceive.Callback() {
                @Override
                public void onMessageReceived(String fromAddress, String message) {
                    Log.d(TAG, "Data from " + fromAddress + ": " + message);
                    MeshManager.getInstance().process(message, fromAddress, peers);
                }

                @Override
                public void onConnectionLost(String fromAddress) {
                    Log.w(TAG, "Lost: " + fromAddress);
                    peers.remove(fromAddress);
                    ConnectionManager.getInstance().removeConnection(fromAddress);
                    ConnectionManager.getInstance().removeSendReceive(fromAddress);
                }
            };

    // ── Lifecycle ─────────────────────────────────────────────────────────

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        createNotificationChannel();

        // Register own SOS listener — stays alive entire service lifetime
        MeshManager.getInstance().addListener(sosListener);
        Log.d(TAG, "Service created — SOS listener registered");
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null || intent.getAction() == null)
            return START_NOT_STICKY;

        switch (intent.getAction()) {

            case ACTION_START:
                isGroupOwner = intent.getBooleanExtra(EXTRA_IS_OWNER, false);
                hostAddr     = intent.getStringExtra(EXTRA_HOST_ADDR);
                myAddr       = intent.getStringExtra(EXTRA_MY_ADDR);
                myName       = intent.getStringExtra(EXTRA_MY_NAME);
                if (myAddr == null) myAddr = Build.MODEL;
                if (myName == null) myName = Build.MODEL;

                Log.d(TAG, "ACTION_START isOwner=" + isGroupOwner
                        + " myAddr=" + myAddr + " host=" + hostAddr);

                startForeground(NOTIF_ID, buildNotification());

                if (!socketsStarted) {
                    socketsStarted = true;
                    startSockets();
                } else {
                    Log.d(TAG, "Sockets already running — skipping restart");
                }
                break;

            case ACTION_STOP:
                Log.d(TAG, "ACTION_STOP");
                stopSockets();
                stopForeground(true);
                stopSelf();
                break;

            case ACTION_SEND_SOS:
                Log.d(TAG, "ACTION_SEND_SOS — peers=" + peers.size());
                broadcastSOS();
                break;
        }

        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public void onDestroy() {
        super.onDestroy();
        MeshManager.getInstance().removeListener(sosListener);
        instance      = null;
        socketsStarted = false;
        stopSockets();
        Log.d(TAG, "Service destroyed");
    }

    // ── Sockets ───────────────────────────────────────────────────────────

    private void startSockets() {
        if (isGroupOwner) {
            Log.d(TAG, "Starting SocketServer on port " + WiFiDirectManager.PORT);
            socketServer = new SocketServer(socketCallback, this);
            socketServer.start();
        } else {
            Log.d(TAG, "Starting SocketClient → " + hostAddr);
            socketClient = new SocketClient(hostAddr, socketCallback, this);
            socketClient.connect();
        }
    }

    private void stopSockets() {
        if (socketServer != null) { socketServer.stop(); socketServer = null; }
        if (socketClient != null) { socketClient.shutdown(); socketClient = null; }
        synchronized (peers) {
            for (SendReceive sr : peers.values()) sr.close();
            peers.clear();
        }
        ConnectionManager.getInstance().closeAll();
        ConnectionManager.getInstance().closeAllSendReceive();
    }

    // ── SOS ───────────────────────────────────────────────────────────────

    private void broadcastSOS() {
        if (peers.isEmpty()) {
            Log.w(TAG, "broadcastSOS — no peers, skipping");
            return;
        }
        String id      = UUID.randomUUID().toString();
        long   ts      = System.currentTimeMillis();
        String payload = "SOS|" + myAddr + "|" + ts;
        MeshManager.getInstance().originate(id, myAddr, "SOS", payload, peers);
        Log.d(TAG, "SOS broadcast to " + peers.size() + " peer(s)");
    }

    public void showSOSAlert(String sender, long timestamp, int hops) {
        mainHandler.post(() -> {
            Intent intent = new Intent(this, SOSActivity.class);
            intent.putExtra(SOSActivity.EXTRA_SENDER,    sender);
            intent.putExtra(SOSActivity.EXTRA_TIMESTAMP, timestamp);
            intent.putExtra(SOSActivity.EXTRA_HOPS,      hops);
            intent.putExtra(SOSActivity.EXTRA_IS_SELF,   false);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_CLEAR_TOP
                    | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            Log.d(TAG, "SOSActivity launched for sender=" + sender);
        });
    }

    // ── SocketServer.ServerListener ───────────────────────────────────────

    @Override
    public void onClientConnected(String clientAddress, SendReceive sr) {
        peers.put(clientAddress, sr);
        ConnectionManager.getInstance().addSendReceive(clientAddress, sr);
        Log.d(TAG, "Client connected: " + clientAddress
                + " | total=" + peers.size());
    }

    @Override
    public void onServerError(String reason) {
        Log.e(TAG, "Server error: " + reason);
    }

    // ── SocketClient.ClientListener ───────────────────────────────────────

    @Override
    public void onConnected(String address, SendReceive sr) {
        peers.put(address, sr);
        ConnectionManager.getInstance().addSendReceive(address, sr);
        Log.d(TAG, "Connected to host: " + address
                + " | total=" + peers.size());
    }

    @Override
    public void onConnectionFailed(String reason) {
        Log.e(TAG, "Connection failed: " + reason);
    }

    // ── Notification ──────────────────────────────────────────────────────

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID, "SurakshaNet Active",
                    NotificationManager.IMPORTANCE_LOW);
            NotificationManager nm =
                    getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(ch);
        }
    }

    private Notification buildNotification() {
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("SurakshaNet Active")
                .setContentText("Mesh network ready · SOS enabled")
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOngoing(true)
                .build();
    }
}