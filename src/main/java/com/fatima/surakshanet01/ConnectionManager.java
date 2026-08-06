package com.fatima.surakshanet01;

import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ConnectionManager {

    private static ConnectionManager instance;

    private final ConcurrentHashMap<String, Socket>      connections    = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, SendReceive> sendReceiveMap = new ConcurrentHashMap<>();

    private ConnectionManager() {}

    public static synchronized ConnectionManager getInstance() {
        if (instance == null) instance = new ConnectionManager();
        return instance;
    }

    // ── Sockets ───────────────────────────────────────────────────────────

    public void addConnection(String address, Socket socket) {
        if (socket != null) connections.put(address, socket);
        // null socket = address-only registration, skip
    }

    public void removeConnection(String address) {
        Socket s = connections.remove(address);
        if (s != null && !s.isClosed()) {
            try { s.close(); } catch (Exception ignored) {}
        }
    }

    public Socket getSocket(String address) {
        return connections.get(address);
    }

    public int getCount() {
        // Count unique addresses across both maps
        // sendReceiveMap is the reliable count since sockets may be null
        return sendReceiveMap.size();
    }

    public boolean isConnected(String address) {
        Socket s = connections.get(address);
        return s != null && s.isConnected() && !s.isClosed();
    }

    public void closeAll() {
        for (Socket s : connections.values()) {
            try { if (!s.isClosed()) s.close(); }
            catch (Exception ignored) {}
        }
        connections.clear();
    }

    public List<String> getConnectedAddresses() {
        return Collections.unmodifiableList(
                new ArrayList<>(sendReceiveMap.keySet()));
    }

    // ── SendReceive ───────────────────────────────────────────────────────

    public void addSendReceive(String address, SendReceive sr) {
        if (sr != null) sendReceiveMap.put(address, sr);
    }

    public void removeSendReceive(String address) {
        sendReceiveMap.remove(address);
    }

    public Map<String, SendReceive> getSendReceiveMap() {
        return Collections.unmodifiableMap(sendReceiveMap);
    }

    public void closeAllSendReceive() {
        for (SendReceive sr : sendReceiveMap.values()) {
            try { sr.close(); } catch (Exception ignored) {}
        }
        sendReceiveMap.clear();
    }
}