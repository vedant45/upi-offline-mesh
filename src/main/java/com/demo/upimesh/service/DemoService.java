package com.demo.upimesh.service;

import com.demo.upimesh.crypto.HybridCryptoService;
import com.demo.upimesh.model.*;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Service
public class DemoService {
    private final AccountRepository accounts;
    private final TransactionRepository transactions;
    private final HybridCryptoService crypto;
    private final int defaultTtl;

    public DemoService(AccountRepository accounts, TransactionRepository transactions,
                       HybridCryptoService crypto,
                       @Value("${mesh.packet.default-ttl:5}") int defaultTtl) {
        this.accounts = accounts;
        this.transactions = transactions;
        this.crypto = crypto;
        this.defaultTtl = defaultTtl;
    }

    @PostConstruct
    public void resetData() {
        transactions.deleteAll();
        seed("alice@upi", "Alice", "10000.00");
        seed("bob@upi", "Bob", "5000.00");
        seed("carol@upi", "Carol", "3000.00");
        seed("dave@upi", "Dave", "2000.00");
    }

    private void seed(String vpa, String name, String balance) {
        Account a = accounts.findById(vpa).orElseGet(() -> new Account(vpa, name, null));
        a.setBalance(new BigDecimal(balance));
        accounts.save(a);
    }

    /** Pretends to be the sender's offline phone. */
    public MeshPacket createPacket(String sender, String receiver, BigDecimal amount, String pin) throws Exception {
        String pinHash = HybridCryptoService.sha256Hex(pin.getBytes(StandardCharsets.UTF_8));
        PaymentInstruction p = new PaymentInstruction(sender, receiver, amount, pinHash,
                UUID.randomUUID().toString(), System.currentTimeMillis());
        String ct = crypto.encrypt(p);
        return new MeshPacket(UUID.randomUUID().toString(), defaultTtl, System.currentTimeMillis(), ct);
    }
}