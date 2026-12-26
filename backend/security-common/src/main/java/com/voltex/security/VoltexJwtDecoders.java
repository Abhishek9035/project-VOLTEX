package com.voltex.security;

import java.util.Base64;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

/**
 * Builds the decoder for tokens issued by user-service. user-service signs with jjwt, which picks HS256, HS384 or
 * HS512 from the key length, so the same rule is applied here.
 */
public final class VoltexJwtDecoders {

    private VoltexJwtDecoders() {}

    public static JwtDecoder fromBase64Secret(String secret) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                    "jwt.secret is empty. Set JWT_SECRET to the Base64 key user-service uses (at least 256 bits).");
        }
        byte[] key;
        try {
            key = Base64.getDecoder().decode(secret.trim());
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("jwt.secret must be Base64: " + ex.getMessage(), ex);
        }
        MacAlgorithm algorithm = algorithmFor(key.length * 8);
        SecretKey secretKey = new SecretKeySpec(key, algorithm.getName().replace("HS", "HmacSHA"));
        return NimbusJwtDecoder.withSecretKey(secretKey).macAlgorithm(algorithm).build();
    }

    private static MacAlgorithm algorithmFor(int bits) {
        if (bits >= 512) {
            return MacAlgorithm.HS512;
        }
        if (bits >= 384) {
            return MacAlgorithm.HS384;
        }
        if (bits >= 256) {
            return MacAlgorithm.HS256;
        }
        throw new IllegalStateException("jwt.secret is " + bits + " bits. It must be at least 256 bits.");
    }
}
