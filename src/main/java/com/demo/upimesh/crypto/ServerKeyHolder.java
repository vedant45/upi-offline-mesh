package com.demo.upimesh.crypto;

import org.springframework.stereotype.Component;
import java.security.*;
import java.util.Base64;

@Component
public class ServerKeyHolder {
    private final KeyPair keyPair;

    public ServerKeyHolder() throws NoSuchAlgorithmException {
        KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
        g.initialize(2048);
        this.keyPair = g.generateKeyPair();
    }
    public PublicKey getPublicKey() { return keyPair.getPublic(); }
    public PrivateKey getPrivateKey() { return keyPair.getPrivate(); }
    public String publicKeyBase64() {
        return Base64.getEncoder().encodeToString(keyPair.getPublic().getEncoded());
    }
}