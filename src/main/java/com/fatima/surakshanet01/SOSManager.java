package com.fatima.surakshanet01;

import android.content.Context;
import android.content.Intent;
import android.util.Log;
import java.util.Map;
import java.util.UUID;

/**
 * Handles SOS origination and incoming SOS display.
 * Call from any activity that has access to the peer map.
 */
public class SOSManager {

    private static final String TAG = "SOSManager";

    /**
     * Broadcast SOS from this device through the mesh.
     */
    public static void sendSOS(String myAddress,
                               Map<String, SendReceive> peers) {
        String id      = UUID.randomUUID().toString();
        long   ts      = System.currentTimeMillis();
        String payload = "SOS|" + myAddress + "|" + ts;

        MeshManager.getInstance().originate(
                id, myAddress, "SOS", payload, peers);

        Log.d(TAG, "SOS sent — id=" + id
                + " to " + peers.size() + " peer(s)");
    }

    /**
     * Launch SOSActivity for an incoming SOS received from the mesh.
     */
    public static void showIncomingAlert(Context context,
                                         String sender,
                                         long timestamp,
                                         int hops) {
        Intent intent = new Intent(context, SOSActivity.class);
        intent.putExtra(SOSActivity.EXTRA_SENDER,    sender);
        intent.putExtra(SOSActivity.EXTRA_TIMESTAMP, timestamp);
        intent.putExtra(SOSActivity.EXTRA_HOPS,      hops);
        intent.putExtra(SOSActivity.EXTRA_IS_SELF,   false);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        context.startActivity(intent);
    }

    /**
     * Launch SOSActivity confirming that THIS device sent an SOS.
     */
    public static void showSentConfirmation(Context context,
                                            String myAddress) {
        Intent intent = new Intent(context, SOSActivity.class);
        intent.putExtra(SOSActivity.EXTRA_SENDER,    myAddress);
        intent.putExtra(SOSActivity.EXTRA_TIMESTAMP, System.currentTimeMillis());
        intent.putExtra(SOSActivity.EXTRA_HOPS,      0);
        intent.putExtra(SOSActivity.EXTRA_IS_SELF,   true);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }
}
