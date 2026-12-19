package com.davidrdz.gymcrm.security;

import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TokenRevocationService {
    private static final Duration CLOCK_SKEW = Duration.ofSeconds(60);

    private final Map<String, Instant> revokedUntil = new ConcurrentHashMap<>();
    private final Clock clock;

    public TokenRevocationService(Clock clock) {
        this.clock = clock;
    }

    public void revoke(String tokenId, Instant tokenExpiration) {
        Instant now = clock.instant();
        revokedUntil.put(tokenId, tokenExpiration.plus(CLOCK_SKEW));
        revokedUntil.values().removeIf(until -> !now.isBefore(until));
    }

    public boolean isRevoked(String tokenId) {
        if (tokenId == null) {
            return false;
        }
        Instant until = revokedUntil.get(tokenId);
        return until != null && clock.instant().isBefore(until);
    }
}