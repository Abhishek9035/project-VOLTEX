package com.voltex.security;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.util.Date;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(
        classes = TestApplication.class,
        properties = "jwt.secret=" + VoltexSecurityAutoConfigurationTest.SECRET)
@AutoConfigureMockMvc
class VoltexSecurityAutoConfigurationTest {

    static final String SECRET = "dm9sdGV4LXRlc3Qtb25seS1zZWNyZXQta2V5LTI1Ni1iaXRzLWxvbmc=";
    private static final String OTHER_SECRET = "b3RoZXItdGVzdC1vbmx5LXNlY3JldC1rZXktMjU2LWJpdHMtbG9uZyE=";

    @Autowired
    private MockMvc mockMvc;

    // Signed the same way as user-service's JwtService.
    private static String token(String secret, String role, long expiresInMs) {
        Date now = new Date();
        return Jwts.builder()
                .subject("kevin@gmail.com")
                .claim("role", role)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expiresInMs))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret)))
                .compact();
    }

    @Test
    void healthIsPublic() throws Exception {
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void requestWithoutTokenIsRejected() throws Exception {
        mockMvc.perform(get("/api/whoami")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/whoami")).andExpect(status().isUnauthorized());
    }

    @Test
    void userServiceTokenIsAcceptedAndRoleMapped() throws Exception {
        mockMvc.perform(get("/api/whoami")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(SECRET, "ADMIN", 60_000)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(hasItem("ROLE_ADMIN")));
    }

    @Test
    void expiredTokenIsRejected() throws Exception {
        mockMvc.perform(get("/api/whoami")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(SECRET, "USER", -120_000)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() throws Exception {
        mockMvc.perform(get("/api/whoami")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(OTHER_SECRET, "ADMIN", 60_000)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unsignedTokenIsRejected() throws Exception {
        String unsigned = Jwts.builder()
                .subject("kevin@gmail.com")
                .claim("role", "ADMIN")
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .compact();

        mockMvc.perform(get("/api/whoami").header(HttpHeaders.AUTHORIZATION, "Bearer " + unsigned))
                .andExpect(status().isUnauthorized());
    }
}
