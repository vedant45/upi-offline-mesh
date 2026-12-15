package com.demo.upimesh.service;

public record IngestResult(String outcome, String packetHash, String reason, Long transactionId) {
    public static IngestResult settled(String hash, Long txId) { return new IngestResult("SETTLED", hash, null, txId); }
    public static IngestResult duplicate(String hash) { return new IngestResult("DUPLICATE_DROPPED", hash, null, null); }
    public static IngestResult invalid(String hash, String reason) { return new IngestResult("INVALID", hash, reason, null); }
}