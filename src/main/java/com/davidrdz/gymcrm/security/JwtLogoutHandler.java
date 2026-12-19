package com.davidrdz.gymcrm.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.stereotype.Component;

@Component
public class JwtLogoutHandler implements LogoutHandler {
    private static final Logger log = LoggerFactory.getLogger(JwtLogoutHandler.class);
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtDecoder jwtDecoder;
    private final TokenRevocationService revocationService;

    public JwtLogoutHandler(JwtDecoder jwtDecoder, TokenRevocationService revocationService) {
        this.jwtDecoder = jwtDecoder;
        this.revocationService = revocationService;
    }

    @Override
    public void logout(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        String token = bearerToken(request);
        if (token == null) {
            log.debug("Logout without a bearer token ignored");
            return;
        }
        try {
            revoke(jwtDecoder.decode(token));
        } catch (JwtException e) {
            log.debug("Logout ignored: the token is invalid, expired or already revoked");
        }
    }

    private void revoke(Jwt jwt) {
        if (jwt.getId() == null || jwt.getExpiresAt() == null) {
            log.warn("Logout ignored: the token of {} has no id or expiration", jwt.getSubject());
            return;
        }
        revocationService.revoke(jwt.getId(), jwt.getExpiresAt());
        log.info("User {} logged out", jwt.getSubject());
    }

    private String bearerToken(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            return null;
        }
        String token = header.substring(BEARER_PREFIX.length()).trim();
        return token.isEmpty() ? null : token;
    }
}