package com.davidrdz.gymcrm.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TokenRevocationServiceTest {
    private static final Instant NOW = Instant.parse("2026-12-19T10:00:00Z");

    private MutableClock clock;
    private TokenRevocationService service;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(NOW);
        service = new TokenRevocationService(clock);
    }

    @Test
    void shouldNotConsiderUnknownTokensRevoked() {
        assertFalse(service.isRevoked("unknown-id"));
    }

    @Test
    void shouldConsiderRevokedTokenRevoked() {
        service.revoke("token-1", NOW.plus(Duration.ofMinutes(30)));

        assertTrue(service.isRevoked("token-1"));
        assertFalse(service.isRevoked("token-2"));
    }

    @Test
    void shouldKeepRevocationDuringTheClockSkewAfterExpiration() {
        service.revoke("token-1", NOW.plus(Duration.ofMinutes(30)));

        clock.advance(Duration.ofMinutes(30).plusSeconds(30));

        assertTrue(service.isRevoked("token-1"));
    }

    @Test
    void shouldForgetRevocationOnceTheTokenCanNoLongerBeAccepted() {
        service.revoke("token-1", NOW.plus(Duration.ofMinutes(30)));

        clock.advance(Duration.ofMinutes(31));

        assertFalse(service.isRevoked("token-1"));
    }

    @Test
    void shouldIgnoreTokensWithoutId() {
        assertFalse(service.isRevoked(null));
    }

    @Test
    void shouldCleanUpExpiredRevocationsWhenRevokingAnotherToken() {
        service.revoke("old-token", NOW.plus(Duration.ofMinutes(1)));
        clock.advance(Duration.ofMinutes(10));

        service.revoke("new-token", NOW.plus(Duration.ofMinutes(40)));

        assertFalse(service.isRevoked("old-token"));
        assertTrue(service.isRevoked("new-token"));
    }
}