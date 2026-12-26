package com.voltex.userservice.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Limits each client address to {@link #MAX_REQUESTS} login and register requests per {@link #WINDOW}. It slows
 * password guessing across many accounts and mass registration.
 *
 * <p>The state is in memory, per instance. Behind a proxy, {@code getRemoteAddr()} is the proxy address unless
 * the server is set to trust forwarded headers ({@code server.forward-headers-strategy}).
 */
@Component
public class AuthRateLimitFilter extends OncePerRequestFilter {

    static final int MAX_REQUESTS = 20;
    static final Duration WINDOW = Duration.ofMinutes(1);
    private static final int MAX_TRACKED_KEYS = 10_000;
    private static final Set<String> LIMITED_PATHS = Set.of("/api/users/login", "/api/users/register");

    private final Clock clock;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    private record Window(Instant start, int count) {}

    @Autowired
    public AuthRateLimitFilter() {
        this(Clock.systemUTC());
    }

    AuthRateLimitFilter(Clock clock) {
        this.clock = clock;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !HttpMethod.POST.matches(request.getMethod()) || !LIMITED_PATHS.contains(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        Instant now = clock.instant();
        if (windows.size() >= MAX_TRACKED_KEYS) {
            windows.values().removeIf(window -> isExpired(window, now));
        }
        Window window = windows.compute(
                request.getRemoteAddr(),
                (key, current) -> current == null || isExpired(current, now)
                        ? new Window(now, 1)
                        : new Window(current.start(), current.count() + 1));

        if (window.count() > MAX_REQUESTS) {
            long retryAfter = Math.max(
                    1, Duration.between(now, window.start().plus(WINDOW)).toSeconds());
            response.setStatus(429);
            response.setHeader("Retry-After", Long.toString(retryAfter));
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter()
                    .write("{\"status\":429,\"error\":\"Too Many Requests\","
                            + "\"message\":\"Too many requests. Try again later.\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private static boolean isExpired(Window window, Instant now) {
        return !now.isBefore(window.start().plus(WINDOW));
    }
}
