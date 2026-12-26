package com.voltex.userservice.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class LoginAttemptServiceTest {

    private static final String EMAIL = "kevin@gmail.com";

    private final MutableClock clock = new MutableClock();
    private final LoginAttemptService service = new LoginAttemptService(clock);

    private void fail(int times) {
        for (int i = 0; i < times; i++) {
            service.loginFailed(EMAIL);
        }
    }

    @Test
    void locksAfterMaxFailures() {
        fail(LoginAttemptService.MAX_FAILURES - 1);
        assertThat(service.isBlocked(EMAIL)).isFalse();

        fail(1);
        assertThat(service.isBlocked(EMAIL)).isTrue();
        assertThat(service.isBlocked("other@gmail.com")).isFalse();
    }

    @Test
    void lockExpiresAfterLockDuration() {
        fail(LoginAttemptService.MAX_FAILURES);

        clock.advance(LoginAttemptService.LOCK_DURATION.minusSeconds(1));
        assertThat(service.isBlocked(EMAIL)).isTrue();

        clock.advance(Duration.ofSeconds(1));
        assertThat(service.isBlocked(EMAIL)).isFalse();
    }

    @Test
    void failuresOutsideTheWindowDoNotAddUp() {
        fail(LoginAttemptService.MAX_FAILURES - 1);
        clock.advance(LoginAttemptService.LOCK_DURATION);

        fail(1);
        assertThat(service.isBlocked(EMAIL)).isFalse();
    }

    @Test
    void successfulLoginResetsTheCount() {
        fail(LoginAttemptService.MAX_FAILURES - 1);
        service.loginSucceeded(EMAIL);

        fail(1);
        assertThat(service.isBlocked(EMAIL)).isFalse();
    }
}
