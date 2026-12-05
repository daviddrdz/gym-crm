package com.davidrdz.gymcrm.web.security;

import com.davidrdz.gymcrm.exception.ForbiddenException;
import com.davidrdz.gymcrm.exception.InvalidCredentialsException;
import com.davidrdz.gymcrm.facade.GymCrmFacade;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerMapping;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthenticationInterceptorTest {
    @Mock private GymCrmFacade facade;

    private final MockHttpServletRequest request = new MockHttpServletRequest();
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    @Test
    void shouldSkipAuthenticationForPublicEndpoint() throws Exception {
        assertTrue(interceptor().preHandle(request, response, handler("register")));
        verifyNoInteractions(facade);
    }

    @Test
    void shouldRejectMissingAuthorizationHeader() throws Exception {
        HandlerMethod handler = handler("profile");

        assertThrows(InvalidCredentialsException.class,
                () -> interceptor().preHandle(request, response, handler));
        verifyNoInteractions(facade);
    }

    @ParameterizedTest
    @MethodSource("malformedHeaders")
    void shouldRejectMalformedAuthorizationHeader(String header) throws Exception {
        request.addHeader(HttpHeaders.AUTHORIZATION, header);
        HandlerMethod handler = handler("profile");

        assertThrows(InvalidCredentialsException.class,
                () -> interceptor().preHandle(request, response, handler));
        verifyNoInteractions(facade);
    }

    static Stream<String> malformedHeaders() {
        return Stream.of(
                "Bearer some-token",
                "Basic not-base64!!",
                basic("no-separator"),
                basic(":secret123"),
                basic("Jane.Doe:"));
    }

    @Test
    void shouldAuthenticateAndExposeUsername() throws Exception {
        request.addHeader(HttpHeaders.AUTHORIZATION, basic("Jane.Doe:secret123"));

        assertTrue(interceptor().preHandle(request, response, handler("profile")));
        verify(facade).login("Jane.Doe", "secret123");
        assertEquals("Jane.Doe", request.getAttribute(AuthenticationInterceptor.AUTHENTICATED_USERNAME));
    }

    @Test
    void shouldKeepColonsInsidePassword() throws Exception {
        request.addHeader(HttpHeaders.AUTHORIZATION, basic("Jane.Doe:pa:ss"));

        interceptor().preHandle(request, response, handler("profile"));

        verify(facade).login("Jane.Doe", "pa:ss");
    }

    @Test
    void shouldPropagateWrongPassword() throws Exception {
        request.addHeader(HttpHeaders.AUTHORIZATION, basic("Jane.Doe:wrong"));
        doThrow(new InvalidCredentialsException("Invalid username or password"))
                .when(facade).login("Jane.Doe", "wrong");
        HandlerMethod handler = handler("profile");

        assertThrows(InvalidCredentialsException.class,
                () -> interceptor().preHandle(request, response, handler));
    }

    @Test
    void shouldAllowAccessToOwnResource() throws Exception {
        request.addHeader(HttpHeaders.AUTHORIZATION, basic("Jane.Doe:secret123"));
        request.setAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE, Map.of("username", "Jane.Doe"));

        assertTrue(interceptor().preHandle(request, response, handler("profile")));
    }

    @Test
    void shouldForbidAccessToAnotherUsersResource() throws Exception {
        request.addHeader(HttpHeaders.AUTHORIZATION, basic("Jane.Doe:secret123"));
        request.setAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE, Map.of("username", "Bob.Stone"));
        HandlerMethod handler = handler("profile");

        assertThrows(ForbiddenException.class, () -> interceptor().preHandle(request, response, handler));
        assertNull(request.getAttribute(AuthenticationInterceptor.AUTHENTICATED_USERNAME));
    }

    private AuthenticationInterceptor interceptor() {
        return new AuthenticationInterceptor(facade);
    }

    private static String basic(String credentials) {
        return "Basic " + Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
    }

    private HandlerMethod handler(String methodName) throws NoSuchMethodException {
        return new HandlerMethod(new SampleController(), SampleController.class.getMethod(methodName));
    }

    static class SampleController {
        @PublicEndpoint
        public void register() {
        }

        public void profile() {
        }
    }
}