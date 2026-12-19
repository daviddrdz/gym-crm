package com.davidrdz.gymcrm.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtLogoutHandlerTest {
    private static final Instant EXPIRATION = Instant.parse("2026-12-19T10:30:00Z");

    @Mock private JwtDecoder jwtDecoder;
    @Mock private TokenRevocationService revocationService;

    private final MockHttpServletRequest request = new MockHttpServletRequest();
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    private JwtLogoutHandler handler;

    @BeforeEach
    void setUp() {
        handler = new JwtLogoutHandler(jwtDecoder, revocationService);
    }

    @Test
    void shouldRevokeTheTokenOfTheRequest() {
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer raw-token");
        when(jwtDecoder.decode("raw-token")).thenReturn(jwt("token-1", EXPIRATION));

        handler.logout(request, response, null);

        verify(revocationService).revoke("token-1", EXPIRATION);
    }

    @Test
    void shouldAcceptTheBearerSchemeInAnyCase() {
        request.addHeader(HttpHeaders.AUTHORIZATION, "bearer raw-token");
        when(jwtDecoder.decode("raw-token")).thenReturn(jwt("token-1", EXPIRATION));

        handler.logout(request, response, null);

        verify(revocationService).revoke("token-1", EXPIRATION);
    }

    @Test
    void shouldDoNothingWithoutAuthorizationHeader() {
        handler.logout(request, response, null);

        verifyNoInteractions(jwtDecoder, revocationService);
    }

    @Test
    void shouldDoNothingForOtherAuthorizationSchemes() {
        request.addHeader(HttpHeaders.AUTHORIZATION, "Basic dXNlcjpwYXNz");

        handler.logout(request, response, null);

        verifyNoInteractions(jwtDecoder, revocationService);
    }

    @Test
    void shouldDoNothingForEmptyBearerToken() {
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer   ");

        handler.logout(request, response, null);

        verifyNoInteractions(jwtDecoder, revocationService);
    }

    @Test
    void shouldIgnoreInvalidTokenWithoutFailing() {
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer garbage");
        when(jwtDecoder.decode("garbage")).thenThrow(new BadJwtException("invalid"));

        handler.logout(request, response, null);

        verifyNoInteractions(revocationService);
    }

    @Test
    void shouldIgnoreTokenWithoutId() {
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer raw-token");
        when(jwtDecoder.decode("raw-token")).thenReturn(jwt(null, EXPIRATION));

        handler.logout(request, response, null);

        verify(revocationService, never()).revoke(any(), any());
    }

    @Test
    void shouldIgnoreTokenWithoutExpiration() {
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer raw-token");
        when(jwtDecoder.decode("raw-token")).thenReturn(jwt("token-1", null));

        handler.logout(request, response, null);

        verify(revocationService, never()).revoke(any(), any());
    }

    private Jwt jwt(String id, Instant expiresAt) {
        Jwt.Builder builder = Jwt.withTokenValue("raw-token")
                .header("alg", "HS256")
                .subject("Jane.Doe");
        if (id != null) {
            builder.jti(id);
        }
        if (expiresAt != null) {
            builder.expiresAt(expiresAt);
        }
        return builder.build();
    }
}