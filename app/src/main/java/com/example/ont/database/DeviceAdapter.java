package com.example.ont.database;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ont.R;
import com.example.ont.database.Device;

import java.util.List;

public class DeviceAdapter extends RecyclerView.Adapter<DeviceAdapter.DeviceViewHolder> {

    private final List<Device> deviceList;
    private final OnDeviceClickListener listener;

    public interface OnDeviceClickListener {
        void onDeviceClick(Device device);
        void onDeviceLongClick(Device device);
    }

    public DeviceAdapter(List<Device> deviceList, OnDeviceClickListener listener) {
        this.deviceList = deviceList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public DeviceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_device, parent, false);
        return new DeviceViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DeviceViewHolder holder, int position) {
        Device device = deviceList.get(position);
        holder.deviceMake.setText(device.getMake());
        holder.deviceModel.setText(device.getModel());

        holder.itemView.setOnClickListener(v -> listener.onDeviceClick(device));
        holder.itemView.setOnLongClickListener(v -> {
            listener.onDeviceLongClick(device);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return deviceList.size();
    }

    static class DeviceViewHolder extends RecyclerView.ViewHolder {
        TextView deviceMake, deviceModel;

        public DeviceViewHolder(@NonNull View itemView) {
            super(itemView);
            deviceMake = itemView.findViewById(R.id.deviceMake);
            deviceModel = itemView.findViewById(R.id.deviceModel);
        }
    }
}
