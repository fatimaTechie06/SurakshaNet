package com.fatima.surakshanet01;

import android.util.Log;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class MeshManager {

    private static final String TAG      = "MeshManager";
    private static final int    CAPACITY = 512;

    private static MeshManager instance;

    public static synchronized MeshManager getInstance() {
        if (instance == null) instance = new MeshManager();
        return instance;
    }

    public interface MeshListener {
        void onMessageDelivered(String fromSocketAddress,
                                String rawPayload, int hopCount);
        void onSOSDelivered(String senderAddress,
                            long timestamp, int hopCount);
    }

    // Multiple listeners — SOSService + ChatActivity can both receive
    private final List<MeshListener> listeners =
            Collections.synchronizedList(new ArrayList<>());

    // Seen packet IDs — LRU bounded set to prevent duplicates
    private final Set<String> seen = Collections.newSetFromMap(
            new LinkedHashMap<String, Boolean>(CAPACITY, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(
                        Map.Entry<String, Boolean> eldest) {
                    return size() > CAPACITY;
                }
            }
    );

    private MeshManager() {}

    // ── Listener management ───────────────────────────────────────────────

    public void addListener(MeshListener l) {
        if (l != null && !listeners.contains(l)) {
            listeners.add(l);
            Log.d(TAG, "Listener added: " + l.getClass().getSimpleName()
                    + " total=" + listeners.size());
        }
    }

    public void removeListener(MeshListener l) {
        listeners.remove(l);
        Log.d(TAG, "Listener removed: " + l.getClass().getSimpleName()
                + " total=" + listeners.size());
    }

    /** Clears all listeners and sets exactly one. */
    public void setListener(MeshListener l) {
        listeners.clear();
        if (l != null) listeners.add(l);
    }

    // ── Entry point from SendReceive ──────────────────────────────────────

    public synchronized void process(String raw, String fromSocket,
                                     Map<String, SendReceive> peers) {
        if (raw == null || raw.isEmpty()) return;

        if (raw.startsWith("MESH|")) {
            processMesh(raw, fromSocket, peers);
        } else if (raw.startsWith("MSG|") || raw.startsWith("SOS|")) {
            // Auto-wrap legacy unwrapped packets
            String type = raw.startsWith("SOS|") ? "SOS" : "MSG";
            String id   = makeId(raw, fromSocket);
            String wire = "MESH|" + id + "|" + fromSocket
                    + "|0|7|" + type + "|" + raw;
            processMesh(wire, fromSocket, peers);
        } else {
            Log.w(TAG, "Unknown format, ignoring: " + raw);
        }
    }

    // ── Core mesh processing ──────────────────────────────────────────────

    private void processMesh(String wire, String fromSocket,
                             Map<String, SendReceive> peers) {
        // Format: MESH|<id>|<origin>|<hops>|<ttl>|<type>|<payload>
        String[] p = wire.split("\\|", 7);
        if (p.length < 7) {
            Log.w(TAG, "Malformed MESH packet: " + wire);
            return;
        }

        String id     = p[1];
        String origin = p[2];
        int    hops;
        int    ttl;
        try {
            hops = Integer.parseInt(p[3]);
            ttl  = Integer.parseInt(p[4]);
        } catch (NumberFormatException e) {
            Log.w(TAG, "Bad hop/ttl: " + wire);
            return;
        }
        String type    = p[5];
        String payload = p[6];

        // Drop expired packets
        if (ttl <= 0) {
            Log.d(TAG, "TTL expired, dropping: " + id);
            return;
        }

        // Drop duplicates
        if (seen.contains(id)) {
            Log.d(TAG, "Duplicate, dropping: " + id);
            return;
        }

        seen.add(id);
        Log.d(TAG, "Accepted id=" + id + " type=" + type
                + " hops=" + hops + " from=" + fromSocket);

        // Deliver to listeners — only call the matching callback
        deliverToListeners(type, fromSocket, payload, origin, hops);

        // Forward to all peers except the one it came from
        int    newHops = hops + 1;
        int    newTtl  = ttl  - 1;
        String fwd     = "MESH|" + id + "|" + origin + "|"
                + newHops + "|" + newTtl + "|" + type + "|" + payload;

        int sent = 0;
        synchronized (peers) {
            for (Map.Entry<String, SendReceive> e : peers.entrySet()) {
                if (e.getKey().equals(fromSocket)) continue;
                e.getValue().send(fwd);
                sent++;
            }
        }
        Log.d(TAG, "Forwarded to " + sent + " peer(s), skipped=" + fromSocket);
    }

    private void deliverToListeners(String type, String fromSocket,
                                    String payload, String origin, int hops) {
        List<MeshListener> snapshot;
        synchronized (listeners) {
            snapshot = new ArrayList<>(listeners);
        }

        if ("MSG".equals(type)) {
            for (MeshListener l : snapshot) {
                try {
                    l.onMessageDelivered(fromSocket, payload, hops);
                } catch (Exception e) {
                    Log.e(TAG, "onMessageDelivered error: " + e.getMessage());
                }
            }
        } else if ("SOS".equals(type)) {
            // Parse SOS payload: SOS|<senderAddr>|<timestamp>
            String[] sp     = payload.split("\\|");
            String   sender = sp.length > 1 ? sp[1] : origin;
            long     ts     = sp.length > 2 ? parseLong(sp[2])
                    : System.currentTimeMillis();
            for (MeshListener l : snapshot) {
                try {
                    l.onSOSDelivered(sender, ts, hops);
                } catch (Exception e) {
                    Log.e(TAG, "onSOSDelivered error: " + e.getMessage());
                }
            }
        }
    }

    // ── Originate a new packet from this device ───────────────────────────

    public synchronized void originate(String id, String myAddress,
                                       String type, String payload,
                                       Map<String, SendReceive> peers) {
        seen.add(id);
        String wire = "MESH|" + id + "|" + myAddress
                + "|0|7|" + type + "|" + payload;

        int sent = 0;
        synchronized (peers) {
            for (SendReceive sr : peers.values()) {
                sr.send(wire);
                sent++;
            }
        }
        Log.d(TAG, "Originated type=" + type + " id=" + id
                + " sent to=" + sent + " peer(s)");
    }

    // ── Utility ───────────────────────────────────────────────────────────

    public synchronized void reset() {
        seen.clear();
        listeners.clear();
        Log.d(TAG, "MeshManager reset");
    }

    private String makeId(String raw, String from) {
        return Integer.toHexString((raw + from).hashCode() & 0x7fffffff);
    }

    private long parseLong(String s) {
        try { return Long.parseLong(s.trim()); }
        catch (Exception e) { return System.currentTimeMillis(); }
    }
}