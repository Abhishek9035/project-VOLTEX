package com.voltex.userservice.security;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.ServletException;
import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class AuthRateLimitFilterTest {

    private final MutableClock clock = new MutableClock();
    private final AuthRateLimitFilter filter = new AuthRateLimitFilter(clock);

    private MockHttpServletResponse send(String method, String path, String remoteAddr)
            throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        request.setRemoteAddr(remoteAddr);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response;
    }

    @Test
    void returns429AfterLimitAndRecoversAfterWindow() throws Exception {
        for (int i = 0; i < AuthRateLimitFilter.MAX_REQUESTS; i++) {
            assertThat(send("POST", "/api/users/login", "10.0.0.1").getStatus()).isEqualTo(200);
        }

        MockHttpServletResponse limited = send("POST", "/api/users/register", "10.0.0.1");
        assertThat(limited.getStatus()).isEqualTo(429);
        assertThat(limited.getHeader("Retry-After")).isNotNull();
        assertThat(limited.getContentAsString()).contains("\"status\":429");

        // Another client is not affected.
        assertThat(send("POST", "/api/users/login", "10.0.0.2").getStatus()).isEqualTo(200);

        clock.advance(AuthRateLimitFilter.WINDOW);
        assertThat(send("POST", "/api/users/login", "10.0.0.1").getStatus()).isEqualTo(200);
    }

    @Test
    void doesNotLimitOtherEndpoints() throws Exception {
        for (int i = 0; i <= AuthRateLimitFilter.MAX_REQUESTS; i++) {
            assertThat(send("GET", "/api/users/1", "10.0.0.1").getStatus()).isEqualTo(200);
        }
    }
}
