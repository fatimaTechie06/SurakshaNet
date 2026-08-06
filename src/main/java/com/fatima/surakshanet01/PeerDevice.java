
package com.fatima.surakshanet01;

public class PeerDevice {

    public static final int STATUS_AVAILABLE    = 0;
    public static final int STATUS_CONNECTED    = 1;
    public static final int STATUS_CONNECTING   = 2;
    public static final int STATUS_FAILED       = 3;

    private String deviceName;
    private String deviceAddress;
    private int    status;
    private boolean isGroupOwner;

    public PeerDevice(String deviceName, String deviceAddress) {
        this.deviceName    = deviceName;
        this.deviceAddress = deviceAddress;
        this.status        = STATUS_AVAILABLE;
        this.isGroupOwner  = false;
    }

    // Getters
    public String getDeviceName()    { return deviceName; }
    public String getDeviceAddress() { return deviceAddress; }
    public int    getStatus()        { return status; }
    public boolean isGroupOwner()    { return isGroupOwner; }

    // Setters
    public void setStatus(int status)          { this.status = status; }
    public void setGroupOwner(boolean owner)   { this.isGroupOwner = owner; }

    public String getStatusLabel() {
        switch (status) {
            case STATUS_CONNECTED:  return "Connected";
            case STATUS_CONNECTING: return "Connecting...";
            case STATUS_FAILED:     return "Failed";
            default:                return "Available";
        }
    }

    @Override
    public String toString() {
        return deviceName + " [" + deviceAddress + "]";
    }
}
