package com.fatima.surakshanet01;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.net.wifi.p2p.*;
import android.os.Build;
import android.util.Log;
import androidx.core.content.ContextCompat;
import java.util.ArrayList;
import java.util.List;

/**
 * Central controller for all Wi-Fi Direct operations.
 * Wraps WifiP2pManager and exposes clean callbacks.
 */
public class WiFiDirectManager {

    private static final String TAG  = "WiFiDirectManager";
    public  static final int    PORT = 8888;

    private final Context            context;
    private final WifiP2pManager     manager;
    private final WifiP2pManager.Channel channel;

    private List<WifiP2pDevice>      discoveredPeers = new ArrayList<>();
    private WifiP2pInfo              connectionInfo;
    private boolean                  isDiscovering   = false;

    // ── Callbacks ──────────────────────────────────────────────────────────

    public interface PeerDiscoveryListener {
        void onPeersFound(List<WifiP2pDevice> peers);
        void onDiscoveryStarted();
        void onDiscoveryFailed(String reason);
    }

    public interface ConnectionListener {
        void onConnected(WifiP2pInfo info);
        void onDisconnected();
        void onConnectionFailed(String reason);
    }

    private PeerDiscoveryListener discoveryListener;
    private ConnectionListener    connectionListener;

    // ── Constructor ────────────────────────────────────────────────────────

    public WiFiDirectManager(Context context) {
        this.context = context.getApplicationContext();
        manager = (WifiP2pManager) context.getSystemService(Context.WIFI_P2P_SERVICE);
        channel = manager.initialize(context, context.getMainLooper(), () -> 
            Log.w(TAG, "Wi-Fi Direct channel disconnected")
        );
    }

    // ── Listeners ──────────────────────────────────────────────────────────

    public void setDiscoveryListener(PeerDiscoveryListener l) { this.discoveryListener = l; }
    public void setConnectionListener(ConnectionListener l)   { this.connectionListener = l; }

    // ── Peer Discovery ─────────────────────────────────────────────────────

    @SuppressLint("MissingPermission")
    public void startDiscovery() {
        if (!hasLocationPermission()) {
            if (discoveryListener != null)
                discoveryListener.onDiscoveryFailed("Location/Nearby permission not granted");
            return;
        }

        manager.discoverPeers(channel, new WifiP2pManager.ActionListener() {
            @Override
            public void onSuccess() {
                isDiscovering = true;
                Log.d(TAG, "Peer discovery started");
                if (discoveryListener != null) discoveryListener.onDiscoveryStarted();
            }

            @Override
            public void onFailure(int reason) {
                isDiscovering = false;
                String msg = failureReason(reason);
                Log.e(TAG, "Discovery failed: " + msg);
                if (discoveryListener != null) discoveryListener.onDiscoveryFailed(msg);
            }
        });
    }

    public void stopDiscovery() {
        manager.stopPeerDiscovery(channel, new WifiP2pManager.ActionListener() {
            @Override public void onSuccess() { isDiscovering = false; }
            @Override public void onFailure(int r) { Log.w(TAG, "stopDiscovery failed: " + r); }
        });
    }

    /**
     * Called by BroadcastReceiver when WIFI_P2P_PEERS_CHANGED_ACTION fires.
     */
    @SuppressLint("MissingPermission")
    public void requestPeerList() {
        if (!hasLocationPermission()) return;

        manager.requestPeers(channel, peerList -> {
            discoveredPeers = new ArrayList<>(peerList.getDeviceList());
            Log.d(TAG, "Peers found: " + discoveredPeers.size());
            if (discoveryListener != null)
                discoveryListener.onPeersFound(discoveredPeers);
        });
    }

    // ── Connection ─────────────────────────────────────────────────────────

    @SuppressLint("MissingPermission")
    public void connectTo(WifiP2pDevice device) {
        if (!hasLocationPermission()) {
            if (connectionListener != null)
                connectionListener.onConnectionFailed("Location/Nearby permission not granted");
            return;
        }

        WifiP2pConfig config = new WifiP2pConfig();
        config.deviceAddress = device.deviceAddress;
        // WpsInfo.DISPLAY or WpsInfo.PBC
        config.wps.setup = android.net.wifi.WpsInfo.PBC;

        manager.connect(channel, config, new WifiP2pManager.ActionListener() {
            @Override
            public void onSuccess() {
                Log.d(TAG, "Connect initiated to: " + device.deviceName);
            }
            @Override
            public void onFailure(int reason) {
                String msg = failureReason(reason);
                Log.e(TAG, "Connect failed: " + msg);
                if (connectionListener != null)
                    connectionListener.onConnectionFailed(msg);
            }
        });
    }

    public void disconnect() {
        manager.removeGroup(channel, new WifiP2pManager.ActionListener() {
            @Override
            public void onSuccess() {
                Log.d(TAG, "Disconnected from group");
                if (connectionListener != null) connectionListener.onDisconnected();
            }
            @Override
            public void onFailure(int reason) {
                Log.w(TAG, "Disconnect failed: " + reason);
            }
        });
    }

    /**
     * Called by BroadcastReceiver when WIFI_P2P_CONNECTION_CHANGED_ACTION fires.
     */
    public void requestConnectionInfo() {
        manager.requestConnectionInfo(channel, info -> {
            connectionInfo = info;
            if (info != null && info.groupFormed) {
                // ← ADD THIS LINE
                WifiConnectionState.getInstance().setConnected(info);
                Log.d(TAG, "Group formed. Owner: " + info.isGroupOwner
                        + " | Host: " + info.groupOwnerAddress.getHostAddress());
                if (connectionListener != null) connectionListener.onConnected(info);
            } else {
                // ← ADD THIS LINE
                WifiConnectionState.getInstance().setDisconnected();
                if (connectionListener != null) connectionListener.onDisconnected();
            }
        });
    }

    // ── Getters ────────────────────────────────────────────────────────────

    public List<WifiP2pDevice> getDiscoveredPeers() { return discoveredPeers; }
    public WifiP2pInfo         getConnectionInfo()  { return connectionInfo; }
    public boolean             isDiscovering()      { return isDiscovering; }
    public WifiP2pManager      getManager()         { return manager; }
    public WifiP2pManager.Channel getChannel()      { return channel; }

    /** Called by BroadcastReceiver on disconnect event. */
    public void getConnectionListener_internal() {
        WifiConnectionState.getInstance().setDisconnected();
        if (connectionListener != null) connectionListener.onDisconnected();
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private boolean hasLocationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(context,
                    Manifest.permission.NEARBY_WIFI_DEVICES) == PackageManager.PERMISSION_GRANTED;
        }
        return ContextCompat.checkSelfPermission(context,
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private String failureReason(int code) {
        switch (code) {
            case WifiP2pManager.P2P_UNSUPPORTED: return "Wi-Fi Direct not supported";
            case WifiP2pManager.ERROR:            return "Internal error";
            case WifiP2pManager.BUSY:             return "System busy — try again";
            default:                              return "Unknown error (" + code + ")";
        }
    }
}
