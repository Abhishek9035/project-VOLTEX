package com.voltex.userservice.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.voltex.userservice.enums.UserRole;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Pure unit tests for {@link JwtService}; fields are injected directly instead of starting a Spring context.
 */
class JwtServiceTest {

    private static final String SECRET = "dm9sdGV4LXRlc3Qtb25seS1zZWNyZXQta2V5LTI1Ni1iaXRzLWxvbmc=";
    private static final String OTHER_SECRET = "b3RoZXItdGVzdC1vbmx5LXNlY3JldC1rZXktMjU2LWJpdHMtbG9uZyE=";

    private JwtService jwtService;

    private static JwtService jwtService(String secret, long expirationMs) {
        JwtService service = new JwtService();
        ReflectionTestUtils.setField(service, "secret", secret);
        ReflectionTestUtils.setField(service, "expiration", expirationMs);
        return service;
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
    void tokenIsValidOnlyForItsOwnSubject() {
        String token = jwtService.generateToken("kevin@gmail.com", UserRole.USER);

        assertThat(jwtService.isTokenValid(token, "kevin@gmail.com")).isTrue();
        assertThat(jwtService.isTokenValid(token, "someone@gmail.com")).isFalse();
    }

    @Test
    void expiredTokenIsRejected() {
        String token = jwtService(SECRET, -1_000).generateToken("kevin@gmail.com", UserRole.USER);

        assertThatThrownBy(() -> jwtService.isTokenValid(token, "kevin@gmail.com"))
                .isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        String forged = jwtService(OTHER_SECRET, 60_000).generateToken("kevin@gmail.com", UserRole.ADMIN);

        assertThatThrownBy(() -> jwtService.extractEmail(forged)).isInstanceOf(SignatureException.class);
    }
}
