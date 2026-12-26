package com.voltex.security;

import java.util.List;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Minimal service that uses the shared security, as the real services do. */
@SpringBootApplication
class TestApplication {

    @RestController
    static class WhoAmIController {

        @GetMapping("/api/whoami")
        List<String> whoami(Authentication authentication) {
            return authentication.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .toList();
        }
    }
}
