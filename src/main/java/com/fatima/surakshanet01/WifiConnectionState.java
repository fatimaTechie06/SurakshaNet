package com.fatima.surakshanet01;

import android.net.wifi.p2p.WifiP2pInfo;

/**
 * Singleton that survives activity transitions.
 * Holds the last known WifiP2pInfo so any screen can read it.
 */
public class WifiConnectionState {

    private static WifiConnectionState instance;

    private WifiP2pInfo connectionInfo;
    private boolean     isConnected = false;

    private WifiConnectionState() {}

    public static synchronized WifiConnectionState getInstance() {
        if (instance == null) instance = new WifiConnectionState();
        return instance;
    }

    public void setConnected(WifiP2pInfo info) {
        this.connectionInfo = info;
        this.isConnected    = (info != null && info.groupFormed);
    }

    public void setDisconnected() {
        this.connectionInfo = null;
        this.isConnected    = false;
    }

    public WifiP2pInfo getConnectionInfo() { return connectionInfo; }
    public boolean     isConnected()       { return isConnected; }
}
