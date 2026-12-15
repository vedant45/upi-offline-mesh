package com.demo.upimesh.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "transactions",
       uniqueConstraints = @UniqueConstraint(name = "uk_packet_hash", columnNames = "packet_hash"))
public class Transaction {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "packet_hash", nullable = false, length = 64)
    private String packetHash;
    private String sender;
    private String receiver;
    @Column(precision = 15, scale = 2)
    private BigDecimal amount;
    private String status;
    private Instant settledAt;

    public Transaction() {}
    public Transaction(String packetHash, String sender, String receiver, BigDecimal amount, String status) {
        this.packetHash = packetHash; this.sender = sender; this.receiver = receiver;
        this.amount = amount; this.status = status; this.settledAt = Instant.now();
    }
    public Long getId() { return id; }
    public String getPacketHash() { return packetHash; }
    public String getSender() { return sender; }
    public String getReceiver() { return receiver; }
    public BigDecimal getAmount() { return amount; }
    public String getStatus() { return status; }
    public Instant getSettledAt() { return settledAt; }
}