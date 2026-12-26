package com.voltex.userservice.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Locks an email address for {@link #LOCK_DURATION} after {@link #MAX_FAILURES} failed logins within that time.
 * It counts unknown addresses too, so a lock says nothing about whether an account exists.
 *
 * <p>The state is in memory, per instance. With several instances, each one counts on its own.
 */
@Component
public class LoginAttemptService {

    static final int MAX_FAILURES = 5;
    static final Duration LOCK_DURATION = Duration.ofMinutes(15);
    private static final int MAX_TRACKED_KEYS = 10_000;

    private final Clock clock;
    private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();

    private record Attempts(int failures, Instant windowStart) {}

    @Autowired
    public LoginAttemptService() {
        this(Clock.systemUTC());
    }

    LoginAttemptService(Clock clock) {
        this.clock = clock;
    }

    public boolean isBlocked(String email) {
        Attempts current = attempts.get(email);
        return current != null && current.failures() >= MAX_FAILURES && !isExpired(current, clock.instant());
    }

    public void loginFailed(String email) {
        Instant now = clock.instant();
        if (attempts.size() >= MAX_TRACKED_KEYS) {
            attempts.values().removeIf(entry -> isExpired(entry, now));
        }
        attempts.compute(email, (key, current) -> {
            if (current == null || isExpired(current, now)) {
                return new Attempts(1, now);
            }
            int failures = current.failures() + 1;
            // The lock runs for the full duration from the failure that reached the limit.
            return new Attempts(failures, failures >= MAX_FAILURES ? now : current.windowStart());
        });
    }

    public void loginSucceeded(String email) {
        attempts.remove(email);
    }

    private static boolean isExpired(Attempts entry, Instant now) {
        return !now.isBefore(entry.windowStart().plus(LOCK_DURATION));
    }
}
