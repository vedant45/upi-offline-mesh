package com.demo.upimesh.crypto;

import com.demo.upimesh.model.PaymentInstruction;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.security.*;
import java.security.spec.MGF1ParameterSpec;
import java.util.Arrays;
import java.util.Base64;

/** Wire format: [256B RSA-OAEP(AES key)] [12B IV] [AES-GCM ciphertext + 16B tag] */
@Service
public class HybridCryptoService {
    private static final int RSA_BLOCK = 256;
    private static final int IV_LEN = 12;
    private static final int TAG_BITS = 128;

    private final ServerKeyHolder keys;
    private final ObjectMapper mapper;
    private final SecureRandom random = new SecureRandom();

    public HybridCryptoService(ServerKeyHolder keys, ObjectMapper mapper) {
        this.keys = keys;
        this.mapper = mapper;
    }

    /** What the sender's phone does (encrypt with the server's public key). */
    public String encrypt(PaymentInstruction p) throws GeneralSecurityException, IOException {
        byte[] plain = mapper.writeValueAsBytes(p);

        KeyGenerator kg = KeyGenerator.getInstance("AES");
        kg.init(256);
        SecretKey aesKey = kg.generateKey();

        byte[] iv = new byte[IV_LEN];
        random.nextBytes(iv);

        Cipher gcm = Cipher.getInstance("AES/GCM/NoPadding");
        gcm.init(Cipher.ENCRYPT_MODE, aesKey, new GCMParameterSpec(TAG_BITS, iv));
        byte[] ct = gcm.doFinal(plain);

        byte[] wrappedKey = rsa(Cipher.ENCRYPT_MODE, keys.getPublicKey(), aesKey.getEncoded());

        ByteBuffer buf = ByteBuffer.allocate(wrappedKey.length + IV_LEN + ct.length);
        buf.put(wrappedKey).put(iv).put(ct);
        return Base64.getEncoder().encodeToString(buf.array());
    }

    /** What the server does. Throws if the packet was tampered with. */
    public PaymentInstruction decrypt(String base64) throws GeneralSecurityException, IOException {
        byte[] all = Base64.getDecoder().decode(base64);
        if (all.length < RSA_BLOCK + IV_LEN + 16) {
            throw new GeneralSecurityException("Ciphertext too short");
        }
        byte[] wrappedKey = Arrays.copyOfRange(all, 0, RSA_BLOCK);
        byte[] iv = Arrays.copyOfRange(all, RSA_BLOCK, RSA_BLOCK + IV_LEN);
        byte[] ct = Arrays.copyOfRange(all, RSA_BLOCK + IV_LEN, all.length);

        byte[] aesBytes = rsa(Cipher.DECRYPT_MODE, keys.getPrivateKey(), wrappedKey);
        Cipher gcm = Cipher.getInstance("AES/GCM/NoPadding");
        gcm.init(Cipher.DECRYPT_MODE, new SecretKeySpec(aesBytes, "AES"), new GCMParameterSpec(TAG_BITS, iv));
        byte[] plain = gcm.doFinal(ct); // throws AEADBadTagException if tampered
        return mapper.readValue(plain, PaymentInstruction.class);
    }

    /** SHA-256 hex of the raw ciphertext bytes (the idempotency key). */
    public String hash(String base64Ciphertext) {
        return sha256Hex(Base64.getDecoder().decode(base64Ciphertext));
    }

    public static String sha256Hex(byte[] data) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(data);
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private byte[] rsa(int mode, Key key, byte[] data) throws GeneralSecurityException {
        Cipher c = Cipher.getInstance("RSA/ECB/OAEPPadding");
        c.init(mode, key, new OAEPParameterSpec("SHA-256", "MGF1",
                MGF1ParameterSpec.SHA256, PSource.PSpecified.DEFAULT));
        return c.doFinal(data);
    }
}