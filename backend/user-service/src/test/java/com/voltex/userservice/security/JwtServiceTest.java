package com.voltex.userservice.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.voltex.userservice.enums.UserRole;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Pure unit tests for {@link JwtService}, without a Spring context.
 */
class JwtServiceTest {

    private static final String SECRET = "dm9sdGV4LXRlc3Qtb25seS1zZWNyZXQta2V5LTI1Ni1iaXRzLWxvbmc=";
    private static final String OTHER_SECRET = "b3RoZXItdGVzdC1vbmx5LXNlY3JldC1rZXktMjU2LWJpdHMtbG9uZyE=";

    private JwtService jwtService;

    private static JwtService jwtService(String secret, long expirationMs) {
        return new JwtService(secret, expirationMs);
    }

    @BeforeEach
    void setUp() {
        jwtService = jwtService(SECRET, 60_000);
    }

    @Test
    void generatedTokenCarriesSubjectAndRole() {
        String token = jwtService.generateToken("kevin@gmail.com", UserRole.ADMIN);

        assertThat(jwtService.extractEmail(token)).isEqualTo("kevin@gmail.com");
        assertThat(jwtService.extractAllClaims(token).get("role", String.class)).isEqualTo("ADMIN");
    }

    @Test
    void generatedTokenCarriesIssuedAt() {
        String token = jwtService.generateToken("kevin@gmail.com", UserRole.USER);

        assertThat(jwtService.extractAllClaims(token).getIssuedAt()).isNotNull();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "not base64 at all!", "c2hvcnQ="})
    void missingOrWeakSecretFailsAtStartup(String secret) {
        assertThatThrownBy(() -> new JwtService(secret, 60_000))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("jwt.secret");
    }

    @Test
    void expiredTokenIsRejected() {
        String token = jwtService(SECRET, -1_000).generateToken("kevin@gmail.com", UserRole.USER);

        assertThatThrownBy(() -> jwtService.extractAllClaims(token)).isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        String forged = jwtService(OTHER_SECRET, 60_000).generateToken("kevin@gmail.com", UserRole.ADMIN);

        assertThatThrownBy(() -> jwtService.extractEmail(forged)).isInstanceOf(SignatureException.class);
    }
}
