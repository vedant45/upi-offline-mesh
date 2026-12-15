package com.demo.upimesh.service;

import com.demo.upimesh.model.MeshPacket;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class VirtualDevice {
    private final String deviceId;
    private final boolean hasInternet;
    private final Map<String, MeshPacket> held = new LinkedHashMap<>();

    public VirtualDevice(String deviceId, boolean hasInternet) {
        this.deviceId = deviceId;
        this.hasInternet = hasInternet;
    }
    public String getDeviceId() { return deviceId; }
    public boolean isHasInternet() { return hasInternet; }

    public synchronized boolean hold(MeshPacket p) { return held.putIfAbsent(p.getPacketId(), p) == null; }
    public synchronized List<MeshPacket> snapshot() { return new ArrayList<>(held.values()); }
    public synchronized void clear() { held.clear(); }
}