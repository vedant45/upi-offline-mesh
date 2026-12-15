package com.demo.upimesh;

import com.demo.upimesh.crypto.HybridCryptoService;
import com.demo.upimesh.model.*;
import com.demo.upimesh.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class IdempotencyConcurrencyTest {
    @Autowired DemoService demo;
    @Autowired BridgeIngestionService ingestion;
    @Autowired AccountRepository accounts;
    @Autowired IdempotencyService idempotency;
    @Autowired HybridCryptoService crypto;

    @BeforeEach
    void reset() {
        idempotency.clear();
        demo.resetData();
    }

    private void assertBalance(String vpa, String expected) {
        assertEquals(0, new BigDecimal(expected).compareTo(accounts.findById(vpa).get().getBalance()),
                "Unexpected balance for " + vpa);
    }

    @Test
    void encryptDecryptRoundTrip() throws Exception {
        PaymentInstruction p = new PaymentInstruction("alice@upi", "bob@upi",
                new BigDecimal("500"), "hash", "nonce-1", System.currentTimeMillis());
        PaymentInstruction d = crypto.decrypt(crypto.encrypt(p));
        assertEquals("alice@upi", d.getSender());
        assertEquals("bob@upi", d.getReceiver());
        assertEquals(0, new BigDecimal("500").compareTo(d.getAmount()));
        assertEquals("nonce-1", d.getNonce());
    }

    @Test
    void tamperedCiphertextIsRejected() throws Exception {
        MeshPacket p = demo.createPacket("alice@upi", "bob@upi", new BigDecimal("500"), "1234");
        byte[] raw = Base64.getDecoder().decode(p.getCiphertext());
        raw[raw.length - 1] ^= 0x01; // flip one bit in the GCM tag
        p.setCiphertext(Base64.getEncoder().encodeToString(raw));

        IngestResult r = ingestion.ingest(p, "bridge-x", 1);
        assertEquals("INVALID", r.outcome());
        assertBalance("alice@upi", "10000");
    }

    @Test
    void singlePacketDeliveredByThreeBridgesSettlesExactlyOnce() throws Exception {
        MeshPacket p = demo.createPacket("alice@upi", "bob@upi", new BigDecimal("500"), "1234");

        int n = 3;
        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch ready = new CountDownLatch(n);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<IngestResult>> futures = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            final String bridge = "bridge-" + i;
            futures.add(pool.submit(() -> {
                ready.countDown();
                go.await();
                return ingestion.ingest(p, bridge, 2);
            }));
        }
        ready.await();
        go.countDown();

        int settled = 0;
        int duplicates = 0;
        for (Future<IngestResult> f : futures) {
            String outcome = f.get(30, TimeUnit.SECONDS).outcome();
            if (outcome.equals("SETTLED")) settled++;
            if (outcome.equals("DUPLICATE_DROPPED")) duplicates++;
        }
        pool.shutdown();

        assertEquals(1, settled);
        assertEquals(2, duplicates);
        assertBalance("alice@upi", "9500");
        assertBalance("bob@upi", "5500");
    }
}