package com.davidrdz.gymcrm.security;

import com.davidrdz.gymcrm.exception.TooManyLoginAttemptsException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class LoginAttemptService {
    private static final Logger log = LoggerFactory.getLogger(LoginAttemptService.class);

    private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();
    private final LoginAttemptProperties properties;
    private final Clock clock;

    public LoginAttemptService(LoginAttemptProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    public void checkNotBlocked(String username) {
        Attempts current = attempts.get(username);
        Instant now = clock.instant();
        if (current != null && isBlocked(current, now)) {
            long retryAfter = secondsUntilUnblocked(current, now);
            log.debug("Login rejected for blocked user {} ({} s left)", username, retryAfter);
            throw new TooManyLoginAttemptsException(retryAfter);
        }
    }

    public void recordFailure(String username) {
        Instant now = clock.instant();
        Attempts updated = attempts.compute(username, (key, current) -> {
            int previous = current == null || isStale(current, now) ? 0 : current.failures();
            return new Attempts(previous + 1, now);
        });
        if (updated.failures() == properties.maxAttempts()) {
            log.warn("User {} blocked for {} after {} failed login attempts",
                    username, properties.blockDuration(), updated.failures());
        }
        attempts.values().removeIf(entry -> isStale(entry, now));
    }

    public void recordSuccess(String username) {
        attempts.remove(username);
    }

    private boolean isStale(Attempts entry, Instant now) {
        return !now.isBefore(expiresAt(entry));
    }

    private boolean isBlocked(Attempts entry, Instant now) {
        return entry.failures() >= properties.maxAttempts() && !isStale(entry, now);
    }

    private long secondsUntilUnblocked(Attempts entry, Instant now) {
        Duration remaining = Duration.between(now, expiresAt(entry));
        return (remaining.toMillis() + 999) / 1000;
    }

    private Instant expiresAt(Attempts entry) {
        return entry.lastFailure().plus(properties.blockDuration());
    }

    private record Attempts(int failures, Instant lastFailure) {
    }
}