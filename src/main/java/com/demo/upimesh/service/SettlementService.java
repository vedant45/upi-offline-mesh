package com.demo.upimesh.service;

import com.demo.upimesh.model.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SettlementService {
    private final AccountRepository accounts;
    private final TransactionRepository transactions;

    public SettlementService(AccountRepository accounts, TransactionRepository transactions) {
        this.accounts = accounts;
        this.transactions = transactions;
    }

    @Transactional
    public Transaction settle(PaymentInstruction p, String packetHash) {
        if (p.getAmount() == null || p.getAmount().signum() <= 0)
            throw new IllegalArgumentException("Amount must be positive");
        if (p.getSender() == null || p.getSender().equals(p.getReceiver()))
            throw new IllegalArgumentException("Invalid sender/receiver");

        Account from = accounts.findById(p.getSender())
                .orElseThrow(() -> new IllegalArgumentException("Unknown sender: " + p.getSender()));
        Account to = accounts.findById(p.getReceiver())
                .orElseThrow(() -> new IllegalArgumentException("Unknown receiver: " + p.getReceiver()));

        if (from.getBalance().compareTo(p.getAmount()) < 0)
            throw new IllegalStateException("REJECTED: insufficient funds");

        from.setBalance(from.getBalance().subtract(p.getAmount()));
        to.setBalance(to.getBalance().add(p.getAmount()));
        accounts.save(from);
        accounts.save(to);

        return transactions.save(new Transaction(packetHash, p.getSender(), p.getReceiver(),
                p.getAmount(), "SETTLED"));
    }
}