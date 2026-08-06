package com.fatima.surakshanet01;

import android.content.Intent;
import android.content.IntentFilter;
import android.net.wifi.p2p.WifiP2pInfo;
import android.net.wifi.p2p.WifiP2pManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class OfflineDashboardActivity extends AppCompatActivity {

    private static final String TAG = "Dashboard";

    private WiFiDirectManager           wifiManager;
    private WiFiDirectBroadcastReceiver receiver;
    private IntentFilter                intentFilter;

    private TextView tvStatus;
    private TextView tvPeerCount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_offline_dashboard);

        tvStatus    = findViewById(R.id.tvStatus);
        tvPeerCount = findViewById(R.id.tvPeerCount);

        setupWiFiDirect();

        // SOS button
        Button btnSOS = findViewById(R.id.btnSOS);
        btnSOS.setOnClickListener(v -> triggerSOS());

        // Card listeners
        LinearLayout cardMeshChat   = findViewById(R.id.cardMeshChat);
        LinearLayout cardPeers      = findViewById(R.id.cardPeers);
        LinearLayout cardMedical    = findViewById(R.id.cardMedical);
        LinearLayout cardAI         = findViewById(R.id.cardAI);
        LinearLayout cardSilent     = findViewById(R.id.cardSilent);
        LinearLayout cardEvacuation = findViewById(R.id.cardEvacuation);

        cardMeshChat.setOnClickListener(v -> openChat());
        cardPeers.setOnClickListener(v ->
                startActivity(new Intent(this, PeerListActivity.class)));
        cardMedical.setOnClickListener(v ->
                startActivity(new Intent(this, MedicalActivity.class)));

        cardAI.setOnClickListener(v ->
                startActivity(new Intent(this, AIAssistantActivity.class)));

        cardSilent.setOnClickListener(v ->
                startActivity(new Intent(this, SilentSignalActivity.class)));

        cardEvacuation.setOnClickListener(v ->
                startActivity(new Intent(this, EvacuationActivity.class)));

        // Android 13+ notification permission
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(
                        new String[]{android.Manifest.permission.POST_NOTIFICATIONS},
                        202);
            }
        }
    }

    // ── Wi-Fi Direct setup ────────────────────────────────────────────────

    private void setupWiFiDirect() {
        wifiManager = new WiFiDirectManager(this);
        wifiManager.setConnectionListener(new WiFiDirectManager.ConnectionListener() {
            @Override
            public void onConnected(WifiP2pInfo info) {
                WifiConnectionState.getInstance().setConnected(info);
                runOnUiThread(() -> {
                    refreshConnectionUI();
                    startSOSService(info);
                });
            }

            @Override
            public void onDisconnected() {
                WifiConnectionState.getInstance().setDisconnected();
                runOnUiThread(() -> {
                    refreshConnectionUI();
                    stopSOSService();
                });
            }

            @Override
            public void onConnectionFailed(String reason) {
                Log.e(TAG, "Connection failed: " + reason);
            }
        });

        intentFilter = new IntentFilter();
        intentFilter.addAction(WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION);
        intentFilter.addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION);
        intentFilter.addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION);
        intentFilter.addAction(WifiP2pManager.WIFI_P2P_THIS_DEVICE_CHANGED_ACTION);
        receiver = new WiFiDirectBroadcastReceiver(wifiManager);
    }

    @Override
    protected void onResume() {
        super.onResume();
        registerReceiver(receiver, intentFilter);
        wifiManager.requestConnectionInfo();
        refreshConnectionUI();

        // Auto-start SOSService if we're connected but it died
        WifiConnectionState state = WifiConnectionState.getInstance();
        if (state.isConnected() && SOSService.getInstance() == null) {
            Log.d(TAG, "Connected but SOSService dead — restarting");
            startSOSService(state.getConnectionInfo());
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        unregisterReceiver(receiver);
    }

    // ── SOSService control ────────────────────────────────────────────────

    private void startSOSService(WifiP2pInfo info) {
        String myAddress = info.isGroupOwner
                ? info.groupOwnerAddress.getHostAddress()
                : getLocalP2pIpAddress();
        if (myAddress == null) myAddress = android.os.Build.MODEL;

        Log.d(TAG, "startSOSService — isOwner=" + info.isGroupOwner
                + " myAddr=" + myAddress
                + " host=" + info.groupOwnerAddress.getHostAddress());

        Intent intent = new Intent(this, SOSService.class);
        intent.setAction(SOSService.ACTION_START);
        intent.putExtra(SOSService.EXTRA_IS_OWNER,  info.isGroupOwner);
        intent.putExtra(SOSService.EXTRA_HOST_ADDR,
                info.groupOwnerAddress.getHostAddress());
        intent.putExtra(SOSService.EXTRA_MY_ADDR,   myAddress);
        intent.putExtra(SOSService.EXTRA_MY_NAME,   android.os.Build.MODEL);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
    }

    private void stopSOSService() {
        Intent intent = new Intent(this, SOSService.class);
        intent.setAction(SOSService.ACTION_STOP);
        startService(intent);
    }

    // ── SOS trigger ───────────────────────────────────────────────────────

    private void triggerSOS() {
        WifiConnectionState state = WifiConnectionState.getInstance();
        SOSService svc = SOSService.getInstance();

        boolean hasPeers = svc != null && !svc.getPeers().isEmpty();

        if (!state.isConnected() || !hasPeers) {
            Toast.makeText(this,
                    "No peers connected — connect to peers first",
                    Toast.LENGTH_SHORT).show();
            // Still show local SOS screen for self-signaling
            String self = Build.MODEL;
            Intent alert = new Intent(this, SOSActivity.class);
            alert.putExtra(SOSActivity.EXTRA_SENDER,    self);
            alert.putExtra(SOSActivity.EXTRA_TIMESTAMP, System.currentTimeMillis());
            alert.putExtra(SOSActivity.EXTRA_HOPS,      0);
            alert.putExtra(SOSActivity.EXTRA_IS_SELF,   true);
            startActivity(alert);
            return;
        }

        // Tell SOSService to broadcast
        Intent intent = new Intent(this, SOSService.class);
        intent.setAction(SOSService.ACTION_SEND_SOS);
        startService(intent);
        Log.d(TAG, "SOS command sent to SOSService");

        // Show confirmation on this device
        String myAddress = state.getConnectionInfo().isGroupOwner
                ? state.getConnectionInfo().groupOwnerAddress.getHostAddress()
                : getLocalP2pIpAddress();
        if (myAddress == null) myAddress = Build.MODEL;

        Intent confirm = new Intent(this, SOSActivity.class);
        confirm.putExtra(SOSActivity.EXTRA_SENDER,    myAddress);
        confirm.putExtra(SOSActivity.EXTRA_TIMESTAMP, System.currentTimeMillis());
        confirm.putExtra(SOSActivity.EXTRA_HOPS,      0);
        confirm.putExtra(SOSActivity.EXTRA_IS_SELF,   true);
        startActivity(confirm);
    }

    // ── UI ────────────────────────────────────────────────────────────────

    private void refreshConnectionUI() {
        WifiConnectionState state = WifiConnectionState.getInstance();
        if (state.isConnected()) {
            WifiP2pInfo info = state.getConnectionInfo();
            tvStatus.setText("● Connected — "
                    + (info.isGroupOwner ? "Group Owner" : "Client"));
            tvStatus.setTextColor(getColor(R.color.accent_green));
            tvPeerCount.setText("Peers: "
                    + ConnectionManager.getInstance().getCount());
        } else {
            tvStatus.setText("● No peers connected");
            tvStatus.setTextColor(getColor(R.color.accent_red));
            tvPeerCount.setText("Peers: 0");
        }
    }

    private void openChat() {
        WifiConnectionState state = WifiConnectionState.getInstance();
        if (!state.isConnected()) {
            wifiManager.requestConnectionInfo();
            Toast.makeText(this,
                    "Still checking connection, try again in a moment",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        WifiP2pInfo info = state.getConnectionInfo();
        String myAddress = info.isGroupOwner
                ? info.groupOwnerAddress.getHostAddress()
                : getLocalP2pIpAddress();
        if (myAddress == null) myAddress =
                Build.MODEL.replaceAll("[^a-zA-Z0-9]", "");

        Log.d(TAG, "openChat — isOwner=" + info.isGroupOwner
                + " myAddr=" + myAddress
                + " host=" + info.groupOwnerAddress.getHostAddress());

        Intent intent = new Intent(this, ChatActivity.class);
        intent.putExtra(ChatActivity.EXTRA_IS_GROUP_OWNER, info.isGroupOwner);
        intent.putExtra(ChatActivity.EXTRA_HOST_ADDRESS,
                info.groupOwnerAddress.getHostAddress());
        intent.putExtra(ChatActivity.EXTRA_MY_ADDRESS, myAddress);
        intent.putExtra(ChatActivity.EXTRA_MY_NAME, Build.MODEL);
        startActivity(intent);
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    /**
     * Finds the IP on the Wi-Fi Direct p2p interface specifically.
     * Checks interface name for "p2p" to avoid returning mobile data IP.
     */
    private String getLocalP2pIpAddress() {
        try {
            java.util.Enumeration<java.net.NetworkInterface> ifaces =
                    java.net.NetworkInterface.getNetworkInterfaces();
            while (ifaces.hasMoreElements()) {
                java.net.NetworkInterface iface = ifaces.nextElement();
                String name = iface.getName().toLowerCase();

                // Wi-Fi Direct interface is always p2p-* or wlan1
                if (!name.startsWith("p2p") && !name.equals("wlan1")) continue;

                java.util.Enumeration<java.net.InetAddress> addrs =
                        iface.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    java.net.InetAddress addr = addrs.nextElement();
                    if (!addr.isLoopbackAddress()
                            && addr instanceof java.net.Inet4Address) {
                        Log.d(TAG, "P2P IP found: " + addr.getHostAddress()
                                + " on " + name);
                        return addr.getHostAddress();
                    }
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "IP lookup failed: " + e.getMessage());
        }
        Log.w(TAG, "P2P interface not found — returning null");
        return null;
    }
}