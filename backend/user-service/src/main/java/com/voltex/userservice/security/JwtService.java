package com.voltex.userservice.security;

import com.voltex.userservice.enums.UserRole;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private final SecretKey signingKey;
    private final long expiration;

    public JwtService(@Value("${jwt.secret}") String secret, @Value("${jwt.expiration}") long expiration) {
        this.signingKey = signingKey(secret);
        this.expiration = expiration;
    }

    // Build the key once, at startup, so a missing or weak secret stops the service instead of failing later
    // on the first request.
    private static SecretKey signingKey(String secret) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                    "jwt.secret is empty. Set JWT_SECRET to a Base64 key of at least 256 bits (openssl rand -base64 32).");
        }
        try {
            return Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret.trim()));
        } catch (RuntimeException ex) {
            throw new IllegalStateException(
                    "jwt.secret must be Base64 and at least 256 bits (openssl rand -base64 32): " + ex.getMessage(),
                    ex);
        }
    }

    // Generate JWT token
    public String generateToken(String email, UserRole role) {

        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expiration);

        return Jwts.builder()
                .subject(email)
                .claim("role", role.name())
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(signingKey)
                .compact();
    }

    // Extract email from JWT
    public String extractEmail(String token) {
        return extractAllClaims(token).getSubject();
    }

    // Verify the signature and the expiry, then return the claims. Throws JwtException when either fails.
    public Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
