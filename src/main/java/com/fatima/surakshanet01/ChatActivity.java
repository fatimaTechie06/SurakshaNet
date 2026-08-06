package com.fatima.surakshanet01;

import android.content.IntentFilter;
import android.net.wifi.p2p.WifiP2pManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.*;

public class ChatActivity extends AppCompatActivity
        implements MeshManager.MeshListener {

    private static final String TAG = "ChatActivity";

    public static final String EXTRA_IS_GROUP_OWNER = "is_group_owner";
    public static final String EXTRA_HOST_ADDRESS   = "host_address";
    public static final String EXTRA_MY_ADDRESS     = "my_address";
    public static final String EXTRA_MY_NAME        = "my_name";

    // Mirror of SOSService peers — we READ from here but never own these sockets
    private final Map<String, SendReceive> peers =
            Collections.synchronizedMap(new LinkedHashMap<>());

    private WiFiDirectManager           wifiManager;
    private WiFiDirectBroadcastReceiver wifiReceiver;
    private IntentFilter                wifiFilter;

    // Only non-null if SOSService was not running and we had to start our own
    private SocketServer ownServer;
    private SocketClient ownClient;

    private RecyclerView   rvMessages;
    private MessageAdapter adapter;
    private EditText       etMessage;
    private Button         btnSend;
    private TextView       tvStatus, tvPeerCount;

    private boolean isGroupOwner;
    private String  hostAddress;
    private String  myAddress;
    private String  myName;

    private MessageDatabase db;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    // Only used if ChatActivity owns its own sockets (SOSService not running)
    private final SendReceive.Callback ownSocketCallback =
            new SendReceive.Callback() {
                @Override
                public void onMessageReceived(String fromAddress, String message) {
                    MeshManager.getInstance().process(message, fromAddress, peers);
                }

                @Override
                public void onConnectionLost(String fromAddress) {
                    peers.remove(fromAddress);
                    ConnectionManager.getInstance().removeConnection(fromAddress);
                    ConnectionManager.getInstance().removeSendReceive(fromAddress);
                    mainHandler.post(() -> {
                        updateStatus();
                        showSystem("Peer disconnected: " + fromAddress);
                    });
                }
            };

    // ── Lifecycle ─────────────────────────────────────────────────────────

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        isGroupOwner = getIntent().getBooleanExtra(EXTRA_IS_GROUP_OWNER, false);
        hostAddress  = getIntent().getStringExtra(EXTRA_HOST_ADDRESS);
        myAddress    = getIntent().getStringExtra(EXTRA_MY_ADDRESS);
        myName       = getIntent().getStringExtra(EXTRA_MY_NAME);
        if (myName    == null) myName    = android.os.Build.MODEL;
        if (myAddress == null) myAddress = myName;

        Log.d(TAG, "onCreate role=" + (isGroupOwner ? "OWNER" : "CLIENT")
                + " myAddr=" + myAddress + " host=" + hostAddress);

        // Bind views
        rvMessages  = findViewById(R.id.recyclerMessages);
        etMessage   = findViewById(R.id.etMessage);
        btnSend     = findViewById(R.id.btnSendMessage);
        tvStatus    = findViewById(R.id.tvChatStatus);
        tvPeerCount = findViewById(R.id.tvPeerCountChat);

        // RecyclerView
        adapter = new MessageAdapter();
        LinearLayoutManager llm = new LinearLayoutManager(this);
        llm.setStackFromEnd(true);
        rvMessages.setLayoutManager(llm);
        rvMessages.setAdapter(adapter);

        // Wi-Fi Direct receiver
        wifiManager  = new WiFiDirectManager(this);
        wifiFilter   = new IntentFilter();
        wifiFilter.addAction(WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION);
        wifiFilter.addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION);
        wifiFilter.addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION);
        wifiFilter.addAction(WifiP2pManager.WIFI_P2P_THIS_DEVICE_CHANGED_ACTION);
        wifiReceiver = new WiFiDirectBroadcastReceiver(wifiManager);

        // Register as listener ALONGSIDE SOSService's listener — do NOT reset()
        MeshManager.getInstance().addListener(this);
        Log.d(TAG, "MeshManager listeners after add: "
                + "(ChatActivity registered)");

        // Database + history
        db = MessageDatabase.getInstance(this);
        adapter.setMessages(db.getAllMessages());
        scrollToBottom();

        // Attach to sockets
        attachToSockets();

        btnSend.setOnClickListener(v -> sendMessage());
        etMessage.setOnEditorActionListener((v, id, ev) -> {
            if (id == EditorInfo.IME_ACTION_SEND) { sendMessage(); return true; }
            return false;
        });
    }

    private void attachToSockets() {
        SOSService svc = SOSService.getInstance();

        if (svc != null && !svc.getPeers().isEmpty()) {
            // SOSService has live connections — mirror them
            peers.putAll(svc.getPeers());
            myAddress = svc.getMyAddr() != null ? svc.getMyAddr() : myAddress;
            Log.d(TAG, "Attached to SOSService — peers=" + peers.size());
            mainHandler.post(() -> {
                updateStatus();
                showSystem("Mesh ready — " + peers.size() + " peer(s)");
            });

        } else if (!ConnectionManager.getInstance().getSendReceiveMap().isEmpty()) {
            // Fallback: ConnectionManager has threads even if service ref is null
            peers.putAll(ConnectionManager.getInstance().getSendReceiveMap());
            Log.d(TAG, "Attached via ConnectionManager — peers=" + peers.size());
            mainHandler.post(() -> {
                updateStatus();
                showSystem("Mesh ready — " + peers.size() + " peer(s)");
            });

        } else {
            // No existing sockets — start our own as last resort
            Log.w(TAG, "No SOSService sockets — starting own socket layer");
            if (isGroupOwner) {
                tvStatus.setText("Waiting for peers...");
                ownServer = new SocketServer(ownSocketCallback,
                        new SocketServer.ServerListener() {
                            @Override
                            public void onClientConnected(String addr, SendReceive sr) {
                                peers.put(addr, sr);
                                ConnectionManager.getInstance().addSendReceive(addr, sr);
                                mainHandler.post(() -> {
                                    updateStatus();
                                    showSystem("Peer joined: " + addr);
                                });
                            }
                            @Override
                            public void onServerError(String reason) {
                                mainHandler.post(() ->
                                        tvStatus.setText("Server error: " + reason));
                            }
                        });
                ownServer.start();
            } else {
                tvStatus.setText("Connecting to " + hostAddress + "...");
                ownClient = new SocketClient(hostAddress, ownSocketCallback,
                        new SocketClient.ClientListener() {
                            @Override
                            public void onConnected(String addr, SendReceive sr) {
                                peers.put(addr, sr);
                                ConnectionManager.getInstance().addSendReceive(addr, sr);
                                mainHandler.post(() -> {
                                    updateStatus();
                                    showSystem("Connected to: " + addr);
                                });
                            }
                            @Override
                            public void onConnectionFailed(String reason) {
                                mainHandler.post(() -> {
                                    tvStatus.setText("Failed: " + reason);
                                    Toast.makeText(ChatActivity.this,
                                            reason, Toast.LENGTH_LONG).show();
                                });
                            }
                        });
                ownClient.connect();
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        registerReceiver(wifiReceiver, wifiFilter);

        // Re-register listener in case it was removed
        MeshManager.getInstance().addListener(this);

        // Refresh peer map from SOSService in case new peers joined
        SOSService svc = SOSService.getInstance();
        if (svc != null && !svc.getPeers().isEmpty()) {
            peers.clear();
            peers.putAll(svc.getPeers());
        }
        updateStatus();
    }

    @Override
    protected void onPause() {
        super.onPause();
        unregisterReceiver(wifiReceiver);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        // Remove only ChatActivity's listener — SOSService keeps sosListener
        MeshManager.getInstance().removeListener(this);

        // Only stop sockets we own (not SOSService's)
        if (ownServer != null) { ownServer.stop(); ownServer = null; }
        if (ownClient != null) { ownClient.shutdown(); ownClient = null; }

        // Clear local mirror — don't close SOSService's sockets
        peers.clear();

        // DO NOT call MeshManager.reset() — SOSService still needs its listener
        Log.d(TAG, "onDestroy — listener removed, SOSService sockets preserved");
    }

    // ── Send ──────────────────────────────────────────────────────────────

    private void sendMessage() {
        String text = etMessage.getText().toString().trim();
        if (text.isEmpty()) return;

        // Always get fresh peers from SOSService
        SOSService svc = SOSService.getInstance();
        if (svc != null) {
            peers.clear();
            peers.putAll(svc.getPeers());
        }

        if (peers.isEmpty()) {
            Toast.makeText(this, "No peers connected", Toast.LENGTH_SHORT).show();
            return;
        }

        String id      = UUID.randomUUID().toString();
        long   ts      = System.currentTimeMillis();
        String payload = "MSG|" + id + "|" + myAddress
                + "|" + myName + "|" + ts + "|" + text;

        Message local = new Message(id, text, myAddress, myName,
                ts, Message.TYPE_SENT);
        db.insertMessage(local);
        adapter.addMessage(local);
        scrollToBottom();

        MeshManager.getInstance().originate(id, myAddress, "MSG", payload, peers);
        Log.d(TAG, "Sent: " + text + " to " + peers.size() + " peer(s)");

        etMessage.setText("");
    }

    // ── MeshManager.MeshListener ──────────────────────────────────────────

    @Override
    public void onMessageDelivered(String fromSocket,
                                   String rawPayload, int hopCount) {
        mainHandler.post(() -> {
            Log.d(TAG, "onMessageDelivered payload=" + rawPayload);

            String[] parts = rawPayload.split("\\|", 6);
            if (parts.length < 6 || !"MSG".equals(parts[0])) {
                Log.w(TAG, "Bad MSG payload: " + rawPayload);
                return;
            }

            String msgId      = parts[1];
            String senderAddr = parts[2];
            String senderName = parts[3];
            long   ts;
            try { ts = Long.parseLong(parts[4]); }
            catch (Exception e) { ts = System.currentTimeMillis(); }
            String text = parts[5];

            if (senderAddr.equals(myAddress)) return; // own echo
            if (db.messageExists(msgId)) return;       // duplicate

            Message msg = new Message(msgId, text, senderAddr, senderName,
                    ts, Message.TYPE_RECEIVED);
            db.insertMessage(msg);
            adapter.addMessage(msg);
            scrollToBottom();
        });
    }

    @Override
    public void onSOSDelivered(String senderAddress,
                               long timestamp, int hopCount) {
        // SOSService already shows the full-screen alert.
        // ChatActivity just adds it to the chat log.
        mainHandler.post(() -> {
            String sosId = "sos-" + senderAddress + "-" + timestamp;
            if (db.messageExists(sosId)) return;

            Message sos = new Message(sosId,
                    "SOS FROM: " + senderAddress
                            + " (" + hopCount + " hop(s))",
                    senderAddress, senderAddress,
                    timestamp, Message.TYPE_SOS);
            db.insertMessage(sos);
            adapter.addMessage(sos);
            scrollToBottom();
        });
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    private void updateStatus() {
        int n = peers.size();
        tvStatus.setText(n > 0
                ? "Connected — " + n + " peer(s)" : "No peers connected");
        tvPeerCount.setText(n + " peer(s)");
    }

    private void showSystem(String text) {
        Message sys = new Message(
                UUID.randomUUID().toString(), text,
                "system", "System",
                System.currentTimeMillis(), Message.TYPE_SYSTEM);
        adapter.addMessage(sys);
        scrollToBottom();
    }

    private void scrollToBottom() {
        int n = adapter.getItemCount();
        if (n > 0) rvMessages.scrollToPosition(n - 1);
    }
}
