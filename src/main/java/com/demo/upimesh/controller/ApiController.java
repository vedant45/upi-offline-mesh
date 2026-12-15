package com.demo.upimesh.controller;

import com.demo.upimesh.crypto.ServerKeyHolder;
import com.demo.upimesh.model.*;
import com.demo.upimesh.service.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ApiController {
    public record SendRequest(String sender, String receiver, BigDecimal amount, String pin, String deviceId) {}

    private final ServerKeyHolder keys;
    private final AccountRepository accounts;
    private final TransactionRepository transactions;
    private final DemoService demo;
    private final MeshSimulatorService mesh;
    private final BridgeIngestionService ingestion;

    public ApiController(ServerKeyHolder keys, AccountRepository accounts, TransactionRepository transactions,
                         DemoService demo, MeshSimulatorService mesh, BridgeIngestionService ingestion) {
        this.keys = keys; this.accounts = accounts; this.transactions = transactions;
        this.demo = demo; this.mesh = mesh; this.ingestion = ingestion;
    }

    @GetMapping("/server-key")
    public Map<String, String> serverKey() { return Map.of("publicKey", keys.publicKeyBase64()); }

    @GetMapping("/accounts")
    public List<Account> accounts() { return accounts.findAll(); }

    @GetMapping("/transactions")
    public List<Transaction> transactions() { return transactions.findTop20ByOrderByIdDesc(); }

    @GetMapping("/mesh/state")
    public List<Map<String, Object>> meshState() { return mesh.state(); }

    @PostMapping("/demo/send")
    public ResponseEntity<?> send(@RequestBody SendRequest req) throws Exception {
        MeshPacket p = demo.createPacket(req.sender(), req.receiver(), req.amount(),
                req.pin() == null ? "" : req.pin());
        String device = req.deviceId() == null ? "phone-alice" : req.deviceId();
        mesh.inject(device, p);
        return ResponseEntity.ok(Map.of("packetId", p.getPacketId(), "injectedInto", device, "ttl", p.getTtl()));
    }

    @PostMapping("/mesh/gossip")
    public Map<String, Object> gossip() { return Map.of("transfers", mesh.gossip()); }

    @PostMapping("/mesh/flush")
    public List<Map<String, Object>> flush() { return mesh.flush(); }

    @PostMapping("/mesh/reset")
    public Map<String, String> reset() { mesh.reset(); return Map.of("status", "reset"); }

    @PostMapping("/bridge/ingest")
    public IngestResult ingest(@RequestBody MeshPacket packet,
                               @RequestHeader(value = "X-Bridge-Node-Id", defaultValue = "unknown") String bridgeId,
                               @RequestHeader(value = "X-Hop-Count", defaultValue = "0") int hops) {
        return ingestion.ingest(packet, bridgeId, hops);
    }
}