package com.voltex.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.util.Date;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class VoltexJwtDecodersTest {

    // jjwt picks HS256, HS384 or HS512 from the key length: each must decode.
    @ParameterizedTest
    @ValueSource(ints = {32, 48, 64})
    void decodesJjwtTokensForEveryKeyLength(int keyBytes) {
        String secret =
                java.util.Base64.getEncoder().encodeToString(new byte[keyBytes]).replace('A', 'k');
        String token = Jwts.builder()
                .subject("kevin@gmail.com")
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret)))
                .compact();

        assertThat(VoltexJwtDecoders.fromBase64Secret(secret).decode(token).getSubject())
                .isEqualTo("kevin@gmail.com");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "not base64 at all!", "c2hvcnQ="})
    void missingOrWeakSecretFailsAtStartup(String secret) {
        assertThatThrownBy(() -> VoltexJwtDecoders.fromBase64Secret(secret))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("jwt.secret");
    }

    @Test
    void base64PaddingAndWhitespaceAreTolerated() {
        assertThat(VoltexJwtDecoders.fromBase64Secret(" " + VoltexSecurityAutoConfigurationTest.SECRET + "\n"))
                .isNotNull();
    }
}
