package com.davidrdz.gymcrm.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RevokedTokenValidatorTest {
    private static final Instant NOW = Instant.parse("2026-12-19T10:00:00Z");

    private final TokenRevocationService revocationService = new TokenRevocationService(new MutableClock(NOW));
    private final RevokedTokenValidator validator = new RevokedTokenValidator(revocationService);

    @Test
    void shouldAcceptTokenThatWasNotRevoked() {
        OAuth2TokenValidatorResult result = validator.validate(jwtWithId("token-1"));

        assertFalse(result.hasErrors());
    }

    @Test
    void shouldRejectRevokedToken() {
        revocationService.revoke("token-1", NOW.plusSeconds(1800));

        OAuth2TokenValidatorResult result = validator.validate(jwtWithId("token-1"));

        assertTrue(result.hasErrors());
    }

    private Jwt jwtWithId(String id) {
        return Jwt.withTokenValue("raw-token")
                .header("alg", "HS256")
                .jti(id)
                .build();
    }
}