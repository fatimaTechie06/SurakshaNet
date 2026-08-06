package com.fatima.surakshanet01;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.NetworkInfo;
import android.net.wifi.p2p.WifiP2pManager;
import android.util.Log;

/**
 * Receives Wi-Fi Direct system broadcasts and delegates
 * to WiFiDirectManager for state updates.
 *
 * Register in onResume(), unregister in onPause().
 */
public class WiFiDirectBroadcastReceiver extends BroadcastReceiver {

    private static final String TAG = "WifiDirectReceiver";

    private final WiFiDirectManager wifiManager;

    // Optional: surface raw state-changed events to the UI
    public interface StateListener {
        void onWifiDirectEnabled(boolean enabled);
        void onThisDeviceChanged(String deviceName);
    }

    private StateListener stateListener;

    public WiFiDirectBroadcastReceiver(WiFiDirectManager wifiManager) {
        this.wifiManager = wifiManager;
    }

    public void setStateListener(StateListener l) { this.stateListener = l; }

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (action == null) return;

        switch (action) {

            // Wi-Fi Direct enabled/disabled on device
            case WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION: {
                int state = intent.getIntExtra(
                        WifiP2pManager.EXTRA_WIFI_STATE, -1);
                boolean enabled = (state == WifiP2pManager.WIFI_P2P_STATE_ENABLED);
                Log.d(TAG, "Wi-Fi Direct state changed: " + (enabled ? "ON" : "OFF"));
                if (stateListener != null) stateListener.onWifiDirectEnabled(enabled);
                break;
            }

            // Peer list updated
            case WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION: {
                Log.d(TAG, "Peer list changed — requesting updated list");
                wifiManager.requestPeerList();
                break;
            }

            // A connection was formed or lost
            case WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION: {
                NetworkInfo networkInfo = intent.getParcelableExtra(
                        WifiP2pManager.EXTRA_NETWORK_INFO);
                if (networkInfo != null && networkInfo.isConnected()) {
                    Log.d(TAG, "P2P connected — requesting connection info");
                    wifiManager.requestConnectionInfo();
                } else {
                    Log.d(TAG, "P2P disconnected");
                    wifiManager.getConnectionListener_internal();
                }
                break;
            }

            // This device's details changed (name, address)
            case WifiP2pManager.WIFI_P2P_THIS_DEVICE_CHANGED_ACTION: {
                android.net.wifi.p2p.WifiP2pDevice device = intent.getParcelableExtra(
                        WifiP2pManager.EXTRA_WIFI_P2P_DEVICE);
                if (device != null) {
                    Log.d(TAG, "This device: " + device.deviceName);
                    if (stateListener != null)
                        stateListener.onThisDeviceChanged(device.deviceName);
                }
                break;
            }
        }
    }
}
