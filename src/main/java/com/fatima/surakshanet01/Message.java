package com.fatima.surakshanet01;


public class Message {

    public static final int TYPE_SENT     = 0;
    public static final int TYPE_RECEIVED = 1;
    public static final int TYPE_SYSTEM   = 2;
    public static final int TYPE_SOS      = 3;

    private String messageId;
    private String content;
    private String senderAddress;
    private String senderName;
    private long   timestamp;
    private int    type;
    private boolean delivered;

    public Message(String messageId, String content,
                   String senderAddress, String senderName,
                   long timestamp, int type) {
        this.messageId     = messageId;
        this.content       = content;
        this.senderAddress = senderAddress;
        this.senderName    = senderName;
        this.timestamp     = timestamp;
        this.type          = type;
        this.delivered     = false;
    }

    // ── Getters ────────────────────────────────────────────────────────────
    public String getMessageId()     { return messageId; }
    public String getContent()       { return content; }
    public String getSenderAddress() { return senderAddress; }
    public String getSenderName()    { return senderName; }
    public long   getTimestamp()     { return timestamp; }
    public int    getType()          { return type; }
    public boolean isDelivered()     { return delivered; }

    // ── Setters ────────────────────────────────────────────────────────────
    public void setDelivered(boolean delivered) { this.delivered = delivered; }

    /**
     * Wire format sent over sockets:
     * MSG|<messageId>|<senderAddress>|<senderName>|<timestamp>|<content>
     */
    public String toWireFormat() {
        return "MSG|" + messageId + "|" + senderAddress + "|"
                + senderName + "|" + timestamp + "|" + content;
    }

    public static Message fromWireFormat(String raw, String myAddress) {
        try {
            String[] parts = raw.split("\\|", 6);
            if (parts.length < 6 || !parts[0].equals("MSG")) return null;

            String id      = parts[1];
            String sender  = parts[2];
            String name    = parts[3];
            long   ts      = Long.parseLong(parts[4]);
            String content = parts[5];

            int type = sender.equals(myAddress) ? TYPE_SENT : TYPE_RECEIVED;
            return new Message(id, content, sender, name, ts, type);
        } catch (Exception e) {
            return null;
        }
    }

    /** SOS wire format: SOS|<senderId>|<timestamp> */
    public static String buildSOSWire(String senderAddress, long timestamp) {
        return "SOS|" + senderAddress + "|" + timestamp;
    }

    public static boolean isSOSMessage(String raw) {
        return raw != null && raw.startsWith("SOS|");
    }
}
