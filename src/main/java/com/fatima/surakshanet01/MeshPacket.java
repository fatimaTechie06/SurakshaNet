package com.fatima.surakshanet01;



/**
 * Wraps every message moving through the mesh.
 *
 * Wire format (pipe-delimited, single line):
 *   MESH|<packetId>|<originAddress>|<hopCount>|<ttl>|<type>|<payload>
 *
 * type   → MSG | SOS | ACK
 * payload→ original wire content (MSG|... or SOS|...)
 */
public class MeshPacket {

    public static final String TYPE_MSG = "MSG";
    public static final String TYPE_SOS = "SOS";
    public static final String TYPE_ACK = "ACK";

    public static final int MAX_TTL      = 7;   // max hops before packet is dropped
    public static final String PREFIX    = "MESH|";

    private final String packetId;
    private final String originAddress;
    private       int    hopCount;
    private       int    ttl;
    private final String type;
    private final String payload;

    public MeshPacket(String packetId, String originAddress,
                      int hopCount, int ttl,
                      String type, String payload) {
        this.packetId      = packetId;
        this.originAddress = originAddress;
        this.hopCount      = hopCount;
        this.ttl           = ttl;
        this.type          = type;
        this.payload       = payload;
    }

    // ── Factory ────────────────────────────────────────────────────────────

    /** Create a brand-new packet originating from this device. */
    public static MeshPacket create(String packetId, String originAddress,
                                    String type, String payload) {
        return new MeshPacket(packetId, originAddress, 0, MAX_TTL, type, payload);
    }

    // ── Serialise ──────────────────────────────────────────────────────────

    public String toWire() {
        return PREFIX + packetId + "|" + originAddress + "|"
                + hopCount + "|" + ttl + "|" + type + "|" + payload;
    }

    public static MeshPacket fromWire(String raw) {
        if (raw == null || !raw.startsWith(PREFIX)) return null;
        try {
            // Strip "MESH|" prefix then split remaining into 6 parts
            String body   = raw.substring(PREFIX.length());
            String[] parts = body.split("\\|", 6);
            if (parts.length < 6) return null;

            String packetId      = parts[0];
            String originAddress = parts[1];
            int    hopCount      = Integer.parseInt(parts[2]);
            int    ttl           = Integer.parseInt(parts[3]);
            String type          = parts[4];
            String payload       = parts[5];

            return new MeshPacket(packetId, originAddress,
                    hopCount, ttl, type, payload);
        } catch (Exception e) {
            return null;
        }
    }

    // ── Forwarding ─────────────────────────────────────────────────────────

    /** Returns a new packet with hopCount+1 and ttl-1 for forwarding. */
    public MeshPacket withIncrementedHop() {
        return new MeshPacket(packetId, originAddress,
                hopCount + 1, ttl - 1, type, payload);
    }

    public boolean isExpired() { return ttl <= 0; }

    // ── Getters ────────────────────────────────────────────────────────────

    public String getPacketId()      { return packetId; }
    public String getOriginAddress() { return originAddress; }
    public int    getHopCount()      { return hopCount; }
    public int    getTtl()           { return ttl; }
    public String getType()          { return type; }
    public String getPayload()       { return payload; }

    public static boolean isMeshPacket(String raw) {
        return raw != null && raw.startsWith(PREFIX);
    }
}
