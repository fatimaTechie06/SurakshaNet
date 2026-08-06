package com.fatima.surakshanet01;

import android.content.Context;
import android.net.wifi.p2p.WifiP2pDevice;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.List;

public class PeerAdapter extends ArrayAdapter<WifiP2pDevice> {

    public PeerAdapter(@NonNull Context context, @NonNull List<WifiP2pDevice> peers) {
        super(context, 0, peers);
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext())
                    .inflate(R.layout.item_peer, parent, false);
        }

        WifiP2pDevice device = getItem(position);
        if (device == null) return convertView;

        TextView tvName    = convertView.findViewById(R.id.tvDeviceName);
        TextView tvAddress = convertView.findViewById(R.id.tvDeviceAddress);
        TextView tvStatus  = convertView.findViewById(R.id.tvDeviceStatus);

        String name = (device.deviceName == null || device.deviceName.isEmpty())
                ? "Unknown Device" : device.deviceName;
        tvName.setText(name);
        tvAddress.setText(device.deviceAddress);

        switch (device.status) {
            case WifiP2pDevice.CONNECTED:
                tvStatus.setText("Connected");
                tvStatus.setTextColor(getContext().getColor(R.color.accent_green));
                break;
            case WifiP2pDevice.INVITED:
                tvStatus.setText("Connecting…");
                tvStatus.setTextColor(getContext().getColor(R.color.accent_orange));
                break;
            case WifiP2pDevice.FAILED:
                tvStatus.setText("Failed");
                tvStatus.setTextColor(getContext().getColor(R.color.accent_red));
                break;
            default:
                tvStatus.setText("Available");
                tvStatus.setTextColor(getContext().getColor(R.color.text_secondary));
        }

        return convertView;
    }
}
