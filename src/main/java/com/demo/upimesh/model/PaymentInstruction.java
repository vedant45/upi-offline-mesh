package com.demo.upimesh.model;

import java.math.BigDecimal;

public class PaymentInstruction {
    private String sender;
    private String receiver;
    private BigDecimal amount;
    private String pinHash;
    private String nonce;
    private long signedAt;

    public PaymentInstruction() {}
    public PaymentInstruction(String sender, String receiver, BigDecimal amount,
                              String pinHash, String nonce, long signedAt) {
        this.sender = sender; this.receiver = receiver; this.amount = amount;
        this.pinHash = pinHash; this.nonce = nonce; this.signedAt = signedAt;
    }
    public String getSender() { return sender; }
    public void setSender(String s) { this.sender = s; }
    public String getReceiver() { return receiver; }
    public void setReceiver(String r) { this.receiver = r; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal a) { this.amount = a; }
    public String getPinHash() { return pinHash; }
    public void setPinHash(String p) { this.pinHash = p; }
    public String getNonce() { return nonce; }
    public void setNonce(String n) { this.nonce = n; }
    public long getSignedAt() { return signedAt; }
    public void setSignedAt(long t) { this.signedAt = t; }
}