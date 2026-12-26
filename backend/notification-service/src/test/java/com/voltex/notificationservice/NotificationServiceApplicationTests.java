package com.voltex.notificationservice;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class NotificationServiceApplicationTests {

    @Autowired
    private ApplicationContext context;

    @Test
    void contextLoads() {}

    // The shared deny-by-default security from security-common is active.
    @Test
    void sharedSecurityIsActive() {
        assertThat(context.containsBean("voltexSecurityFilterChain")).isTrue();
    }
}
