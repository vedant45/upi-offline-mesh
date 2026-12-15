package com.demo.upimesh.service;

import com.demo.upimesh.crypto.HybridCryptoService;
import com.demo.upimesh.model.MeshPacket;
import com.demo.upimesh.model.PaymentInstruction;
import com.demo.upimesh.model.Transaction;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

/** hash -> claim -> decrypt -> freshness -> settle */
@Service
public class BridgeIngestionService {
    private final HybridCryptoService crypto;
    private final IdempotencyService idempotency;
    private final SettlementService settlement;
    private final long maxAgeMs;

    public BridgeIngestionService(HybridCryptoService crypto, IdempotencyService idempotency,
                                  SettlementService settlement,
                                  @Value("${mesh.packet.max-age-hours:24}") long maxAgeHours) {
        this.crypto = crypto;
        this.idempotency = idempotency;
        this.settlement = settlement;
        this.maxAgeMs = maxAgeHours * 3_600_000L;
    }

    public IngestResult ingest(MeshPacket packet, String bridgeNodeId, int hopCount) {
        if (packet == null || packet.getCiphertext() == null)
            return IngestResult.invalid(null, "Missing ciphertext");

        // [1] hash
        String hash;
        try {
            hash = crypto.hash(packet.getCiphertext());
        } catch (Exception e) {
            return IngestResult.invalid(null, "Malformed ciphertext");
        }

        // [2] atomic claim
        if (!idempotency.claim(hash)) return IngestResult.duplicate(hash);

        // [3] decrypt (GCM tag verifies integrity)
        PaymentInstruction p;
        try {
            p = crypto.decrypt(packet.getCiphertext());
        } catch (Exception e) {
            return IngestResult.invalid(hash, "Decryption/authentication failed (tampered?)");
        }

        // [4] freshness
        long age = System.currentTimeMillis() - p.getSignedAt();
        if (age > maxAgeMs || age < -60_000)
            return IngestResult.invalid(hash, "Stale or future-dated packet");

        // [5] settle
        try {
            Transaction t = settlement.settle(p, hash);
            return IngestResult.settled(hash, t.getId());
        } catch (DataIntegrityViolationException dup) {
            return IngestResult.duplicate(hash); // DB unique index fallback
        } catch (IllegalArgumentException | IllegalStateException e) {
            return IngestResult.invalid(hash, e.getMessage());
        }
    }
}