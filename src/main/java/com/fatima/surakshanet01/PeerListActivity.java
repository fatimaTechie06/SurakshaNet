package com.fatima.surakshanet01;

import android.Manifest;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.net.wifi.p2p.WifiP2pDevice;
import android.net.wifi.p2p.WifiP2pInfo;
import android.net.wifi.p2p.WifiP2pManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import java.util.ArrayList;
import java.util.List;

public class PeerListActivity extends AppCompatActivity
        implements WiFiDirectManager.PeerDiscoveryListener,
        WiFiDirectManager.ConnectionListener,
        WiFiDirectBroadcastReceiver.StateListener {

    private static final int PERMISSION_REQUEST = 101;

    private WiFiDirectManager          wifiManager;
    private WiFiDirectBroadcastReceiver receiver;
    private IntentFilter               intentFilter;

    private PeerAdapter   peerAdapter;
    private List<WifiP2pDevice> peerList = new ArrayList<>();

    // Views
    private Button   btnDiscover, btnDisconnect;
    private ListView listPeers;
    private TextView tvDiscoveryStatus, tvNoPeers, tvGroupOwner, tvHostAddress;
    private LinearLayout panelConnected;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_peer_list);

        bindViews();
        setupWiFiDirect();
        setupIntentFilter();
        requestPermissionsIfNeeded();

        peerAdapter = new PeerAdapter(this, peerList);
        listPeers.setAdapter(peerAdapter);

        btnDiscover.setOnClickListener(v -> startDiscovery());
        btnDisconnect.setOnClickListener(v -> wifiManager.disconnect());

        listPeers.setOnItemClickListener((parent, view, position, id) -> {
            WifiP2pDevice device = peerAdapter.getItem(position);
            if (device != null) {
                tvDiscoveryStatus.setText("⏳ Connecting to " + device.deviceName + "…");
                wifiManager.connectTo(device);
            }
        });
    }

    private void bindViews() {
        btnDiscover       = findViewById(R.id.btnDiscover);
        btnDisconnect     = findViewById(R.id.btnDisconnect);
        listPeers         = findViewById(R.id.listPeers);
        tvDiscoveryStatus = findViewById(R.id.tvDiscoveryStatus);
        tvNoPeers         = findViewById(R.id.tvNoPeers);
        tvGroupOwner      = findViewById(R.id.tvGroupOwner);
        tvHostAddress     = findViewById(R.id.tvHostAddress);
        panelConnected    = findViewById(R.id.panelConnected);
    }

    private void setupWiFiDirect() {
        wifiManager = new WiFiDirectManager(this);
        wifiManager.setDiscoveryListener(this);
        wifiManager.setConnectionListener(this);

        receiver = new WiFiDirectBroadcastReceiver(wifiManager);
        receiver.setStateListener(this);
    }

    private void setupIntentFilter() {
        intentFilter = new IntentFilter();
        intentFilter.addAction(WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION);
        intentFilter.addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION);
        intentFilter.addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION);
        intentFilter.addAction(WifiP2pManager.WIFI_P2P_THIS_DEVICE_CHANGED_ACTION);
    }

    // ── Lifecycle ──────────────────────────────────────────────────────────

    @Override
    protected void onResume() {
        super.onResume();
        registerReceiver(receiver, intentFilter);
    }

    @Override
    protected void onPause() {
        super.onPause();
        unregisterReceiver(receiver);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        wifiManager.stopDiscovery();
    }

    // ── Discovery ──────────────────────────────────────────────────────────

    private void startDiscovery() {
        tvDiscoveryStatus.setText("🔍 Scanning for peers…");
        btnDiscover.setEnabled(false);
        wifiManager.startDiscovery();
    }

    // ── PeerDiscoveryListener ──────────────────────────────────────────────

    @Override
    public void onDiscoveryStarted() {
        runOnUiThread(() -> tvDiscoveryStatus.setText("🔍 Discovery active…"));
    }

    @Override
    public void onPeersFound(List<WifiP2pDevice> peers) {
        runOnUiThread(() -> {
            btnDiscover.setEnabled(true);
            peerList.clear();
            peerList.addAll(peers);
            peerAdapter.notifyDataSetChanged();

            if (peers.isEmpty()) {
                listPeers.setVisibility(View.GONE);
                tvNoPeers.setVisibility(View.VISIBLE);
                tvDiscoveryStatus.setText("● No peers found");
            } else {
                listPeers.setVisibility(View.VISIBLE);
                tvNoPeers.setVisibility(View.GONE);
                tvDiscoveryStatus.setText("● " + peers.size() + " peer(s) found — tap to connect");
            }
        });
    }

    @Override
    public void onDiscoveryFailed(String reason) {
        runOnUiThread(() -> {
            btnDiscover.setEnabled(true);
            tvDiscoveryStatus.setText("✗ " + reason);
            Toast.makeText(this, "Discovery failed: " + reason, Toast.LENGTH_LONG).show();
        });
    }

    // ── ConnectionListener ─────────────────────────────────────────────────

    @Override
    public void onConnected(WifiP2pInfo info) {
        WifiConnectionState.getInstance().setConnected(info);
        runOnUiThread(() -> {
            panelConnected.setVisibility(View.VISIBLE);
            tvGroupOwner.setText("Role: " + (info.isGroupOwner ? "Group Owner (Server)" : "Client"));
            if (info.groupOwnerAddress != null) {
                tvHostAddress.setText("Host: " + info.groupOwnerAddress.getHostAddress());
            }
            tvDiscoveryStatus.setText("● Connected to group");
        });
    }

    @Override
    public void onDisconnected() {
        WifiConnectionState.getInstance().setDisconnected();
        runOnUiThread(() -> {
            panelConnected.setVisibility(View.GONE);
            tvDiscoveryStatus.setText("● Disconnected");
            ConnectionManager.getInstance().closeAll();
        });
    }

    @Override
    public void onConnectionFailed(String reason) {
        runOnUiThread(() -> {
            tvDiscoveryStatus.setText("✗ Connection failed: " + reason);
            Toast.makeText(this, "Failed: " + reason, Toast.LENGTH_LONG).show();
        });
    }

    // ── StateListener ──────────────────────────────────────────────────────

    @Override
    public void onWifiDirectEnabled(boolean enabled) {
        runOnUiThread(() -> {
            if (!enabled) {
                tvDiscoveryStatus.setText("⚠ Wi-Fi Direct is OFF");
                Toast.makeText(this, "Please enable Wi-Fi Direct in Settings", Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override
    public void onThisDeviceChanged(String deviceName) {
        runOnUiThread(() ->
                Toast.makeText(this, "This device: " + deviceName, Toast.LENGTH_SHORT).show()
        );
    }

    // ── Permissions ────────────────────────────────────────────────────────

    private void requestPermissionsIfNeeded() {
        List<String> needed = new ArrayList<>();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.NEARBY_WIFI_DEVICES)
                    != PackageManager.PERMISSION_GRANTED) {
                needed.add(Manifest.permission.NEARBY_WIFI_DEVICES);
            }
        } else {
            if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                    != PackageManager.PERMISSION_GRANTED) {
                needed.add(Manifest.permission.ACCESS_FINE_LOCATION);
            }
        }

        if (!needed.isEmpty()) {
            ActivityCompat.requestPermissions(this,
                    needed.toArray(new String[0]), PERMISSION_REQUEST);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST) {
            boolean allGranted = true;
            for (int r : grantResults) {
                if (r != PackageManager.PERMISSION_GRANTED) { allGranted = false; break; }
            }
            if (!allGranted) {
                Toast.makeText(this,
                        "Permissions required for peer discovery", Toast.LENGTH_LONG).show();
            }
        }
    }
}
