package com.demo.upimesh.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/** JVM-local stand-in for Redis SET key NX EX. */
@Service
public class IdempotencyService {
    private final ConcurrentHashMap<String, Instant> seen = new ConcurrentHashMap<>();
    private final long ttlHours;

    public IdempotencyService(@Value("${mesh.idempotency.ttl-hours:24}") long ttlHours) {
        this.ttlHours = ttlHours;
    }

    /** true = first claimer, false = duplicate. Atomic. */
    public boolean claim(String packetHash) {
        return seen.putIfAbsent(packetHash, Instant.now()) == null;
    }

    public void clear() { seen.clear(); }
    public int size() { return seen.size(); }

    @Scheduled(fixedRate = 3_600_000)
    public void evictExpired() {
        Instant cutoff = Instant.now().minus(Duration.ofHours(ttlHours));
        seen.entrySet().removeIf(e -> e.getValue().isBefore(cutoff));
    }
}