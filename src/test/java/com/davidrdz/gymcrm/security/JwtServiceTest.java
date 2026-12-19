package com.davidrdz.gymcrm.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {
    private static final JwtProperties PROPERTIES =
            new JwtProperties("test-secret-test-secret-test-secret-01", Duration.ofMinutes(30));
    private static final Instant NOW = Instant.parse("2026-12-18T10:00:00Z");

    private NimbusJwtDecoder decoder;
    private JwtService service;

    @BeforeEach
    void setUp() {
        JwtConfig config = new JwtConfig();
        decoder = config.jwtDecoder(PROPERTIES,
                new RevokedTokenValidator(new TokenRevocationService(Clock.systemUTC())));
        decoder.setJwtValidator(jwt -> OAuth2TokenValidatorResult.success());
        service = new JwtService(config.jwtEncoder(PROPERTIES), PROPERTIES, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void shouldIssueSignedTokenForTheUser() {
        Jwt jwt = decoder.decode(service.generateToken("Jane.Doe"));

        assertEquals("Jane.Doe", jwt.getSubject());
        assertEquals(NOW, jwt.getIssuedAt());
        assertEquals(NOW.plus(Duration.ofMinutes(30)), jwt.getExpiresAt());
    }

    @Test
    void shouldGiveEachTokenItsOwnId() {
        String first = decoder.decode(service.generateToken("Jane.Doe")).getId();
        String second = decoder.decode(service.generateToken("Jane.Doe")).getId();

        assertNotNull(first);
        assertNotEquals(first, second);
    }

    @Test
    void shouldNotExposeSecretInToString() {
        assertFalse(PROPERTIES.toString().contains("test-secret"));
    }
}