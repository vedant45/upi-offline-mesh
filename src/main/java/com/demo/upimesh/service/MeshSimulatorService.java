package com.demo.upimesh.service;

import com.demo.upimesh.model.MeshPacket;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
public class MeshSimulatorService {
    private final List<VirtualDevice> devices = List.of(
            new VirtualDevice("phone-alice", false),
            new VirtualDevice("phone-stranger1", false),
            new VirtualDevice("phone-stranger2", false),
            new VirtualDevice("phone-stranger3", false),
            new VirtualDevice("phone-bridge", true));

    private final BridgeIngestionService ingestion;
    private final IdempotencyService idempotency;

    public MeshSimulatorService(BridgeIngestionService ingestion, IdempotencyService idempotency) {
        this.ingestion = ingestion;
        this.idempotency = idempotency;
    }

    public boolean inject(String deviceId, MeshPacket packet) {
        for (VirtualDevice d : devices) {
            if (d.getDeviceId().equals(deviceId)) return d.hold(packet);
        }
        throw new IllegalArgumentException("Unknown device: " + deviceId);
    }

    /** Everyone broadcasts to everyone in range (= all devices). TTL drops by 1 per hop. */
    public synchronized int gossip() {
        Map<VirtualDevice, List<MeshPacket>> snap = new LinkedHashMap<>();
        for (VirtualDevice d : devices) snap.put(d, d.snapshot());

        int transfers = 0;
        for (Map.Entry<VirtualDevice, List<MeshPacket>> e : snap.entrySet()) {
            for (MeshPacket p : e.getValue()) {
                if (p.getTtl() <= 0) continue;
                for (VirtualDevice other : devices) {
                    if (other == e.getKey()) continue;
                    MeshPacket copy = new MeshPacket(p.getPacketId(), p.getTtl() - 1,
                            p.getCreatedAt(), p.getCiphertext());
                    if (other.hold(copy)) transfers++;
                }
            }
        }
        return transfers;
    }

    /** Devices with internet upload everything they hold, in parallel. */
    public List<Map<String, Object>> flush() {
        ExecutorService pool = Executors.newCachedThreadPool();
        try {
            List<CompletableFuture<Map<String, Object>>> futures = new ArrayList<>();
            for (VirtualDevice d : devices) {
                if (!d.isHasInternet()) continue;
                for (MeshPacket p : d.snapshot()) {
                    futures.add(CompletableFuture.supplyAsync(() -> {
                        IngestResult r = ingestion.ingest(p, d.getDeviceId(), 5 - p.getTtl());
                        Map<String, Object> m = new LinkedHashMap<>();
                        m.put("bridge", d.getDeviceId());
                        m.put("packetId", p.getPacketId());
                        m.put("result", r);
                        return m;
                    }, pool));
                }
            }
            List<Map<String, Object>> out = new ArrayList<>();
            for (CompletableFuture<Map<String, Object>> f : futures) out.add(f.join());
            return out;
        } finally {
            pool.shutdown();
        }
    }

    public void reset() {
        devices.forEach(VirtualDevice::clear);
        idempotency.clear();
    }

    public List<Map<String, Object>> state() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (VirtualDevice d : devices) {
            List<MeshPacket> pk = d.snapshot();
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("deviceId", d.getDeviceId());
            m.put("hasInternet", d.isHasInternet());
            m.put("packetCount", pk.size());
            List<Map<String, Object>> list = new ArrayList<>();
            for (MeshPacket p : pk) {
                Map<String, Object> pm = new LinkedHashMap<>();
                pm.put("packetId", p.getPacketId());
                pm.put("ttl", p.getTtl());
                list.add(pm);
            }
            m.put("packets", list);
            out.add(m);
        }
        return out;
    }
}