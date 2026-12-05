package com.davidrdz.gymcrm.web.security;

import com.davidrdz.gymcrm.exception.ForbiddenException;
import com.davidrdz.gymcrm.exception.InvalidCredentialsException;
import com.davidrdz.gymcrm.facade.GymCrmFacade;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

@Component
public class AuthenticationInterceptor implements HandlerInterceptor {
    public static final String AUTHENTICATED_USERNAME = "authenticatedUsername";

    private static final String BASIC_PREFIX = "Basic ";
    private static final String USERNAME_PATH_VARIABLE = "username";

    private final GymCrmFacade facade;

    public AuthenticationInterceptor(GymCrmFacade facade) {
        this.facade = facade;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (isPublic(handler)) {
            return true;
        }
        Credentials credentials = parseBasicAuthorization(request.getHeader(HttpHeaders.AUTHORIZATION));
        facade.login(credentials.username(), credentials.password());
        ensureOwnResource(request, credentials.username());
        request.setAttribute(AUTHENTICATED_USERNAME, credentials.username());
        return true;
    }

    private boolean isPublic(Object handler) {
        return handler instanceof HandlerMethod method && method.hasMethodAnnotation(PublicEndpoint.class);
    }

    private Credentials parseBasicAuthorization(String header) {
        if (header == null || !header.regionMatches(true, 0, BASIC_PREFIX, 0, BASIC_PREFIX.length())) {
            throw new InvalidCredentialsException("Authentication required");
        }
        String decoded;
        try {
            byte[] bytes = Base64.getDecoder().decode(header.substring(BASIC_PREFIX.length()).trim());
            decoded = new String(bytes, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            throw new InvalidCredentialsException("Malformed Authorization header");
        }
        int separator = decoded.indexOf(':');
        if (separator < 0) {
            throw new InvalidCredentialsException("Malformed Authorization header");
        }
        String username = decoded.substring(0, separator);
        String password = decoded.substring(separator + 1);
        if (username.isBlank() || password.isBlank()) {
            throw new InvalidCredentialsException("Malformed Authorization header");
        }
        return new Credentials(username, password);
    }

    @SuppressWarnings("unchecked")
    private void ensureOwnResource(HttpServletRequest request, String authenticatedUsername) {
        Map<String, String> pathVariables =
                (Map<String, String>) request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
        if (pathVariables == null) {
            return;
        }
        String requestedUsername = pathVariables.get(USERNAME_PATH_VARIABLE);
        if (requestedUsername != null && !requestedUsername.equals(authenticatedUsername)) {
            throw new ForbiddenException("You can only access your own resources");
        }
    }

    private record Credentials(String username, String password) {
        @Override
        public String toString() {
            return "Credentials[username=" + username + ", password=***]";
        }
    }
}