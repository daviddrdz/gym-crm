package com.davidrdz.gymcrm.security;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CorsConfigTest {
    private static final String ORIGIN = "http://localhost:3000";

    private CorsConfiguration apiConfiguration(List<String> origins) {
        CorsConfigurationSource source = new CorsConfig()
                .corsConfigurationSource(new CorsProperties(origins, Duration.ofHours(1)));
        return source.getCorsConfiguration(new MockHttpServletRequest("GET", "/api/v1/trainees"));
    }

    @Test
    void shouldAllowOnlyConfiguredOrigins() {
        CorsConfiguration configuration = apiConfiguration(List.of(ORIGIN));

        assertEquals(List.of(ORIGIN), configuration.getAllowedOrigins());
    }

    @Test
    void shouldAllowAllApiMethodsAndTheAuthorizationHeader() {
        CorsConfiguration configuration = apiConfiguration(List.of(ORIGIN));

        assertTrue(configuration.getAllowedMethods().containsAll(
                List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")));
        assertTrue(configuration.getAllowedHeaders().contains(HttpHeaders.AUTHORIZATION));
    }

    @Test
    void shouldExposeHeadersTheClientNeedsToRead() {
        CorsConfiguration configuration = apiConfiguration(List.of(ORIGIN));

        assertTrue(configuration.getExposedHeaders().containsAll(
                List.of(HttpHeaders.LOCATION, HttpHeaders.RETRY_AFTER)));
    }

    @Test
    void shouldNotAllowCredentialsBecauseTheTokenTravelsInAHeader() {
        assertNotEquals(Boolean.TRUE, apiConfiguration(List.of(ORIGIN)).getAllowCredentials());
    }

    @Test
    void shouldCachePreflightForTheConfiguredTime() {
        assertEquals(3600L, apiConfiguration(List.of(ORIGIN)).getMaxAge());
    }

    @Test
    void shouldAllowNoOriginWhenNoneIsConfigured() {
        assertTrue(apiConfiguration(List.of()).getAllowedOrigins().isEmpty());
    }

    @Test
    void shouldNotApplyToPathsOutsideTheApi() {
        CorsConfigurationSource source = new CorsConfig()
                .corsConfigurationSource(new CorsProperties(List.of(ORIGIN), Duration.ofHours(1)));

        assertNull(source.getCorsConfiguration(new MockHttpServletRequest("GET", "/actuator/health")));
    }
}