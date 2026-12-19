package com.davidrdz.gymcrm.security;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;

import static org.junit.jupiter.api.Assertions.*;

class ProblemDetailErrorHandlerTest {
    private final ProblemDetailErrorHandler handler = new ProblemDetailErrorHandler();
    private final MockHttpServletRequest request = new MockHttpServletRequest();
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    @Test
    void shouldAnswer401WithBearerChallengeAndHideTheCause() throws Exception {
        handler.commence(request, response, new BadCredentialsException("internal cause"));

        String body = response.getContentAsString();
        assertEquals(401, response.getStatus());
        assertEquals(ProblemDetailErrorHandler.BEARER_CHALLENGE, response.getHeader(HttpHeaders.WWW_AUTHENTICATE));
        assertTrue(response.getContentType().startsWith(MediaType.APPLICATION_PROBLEM_JSON_VALUE));
        assertEquals("Unauthorized", JsonPath.<String>read(body, "$.title"));
        assertEquals(401, JsonPath.<Integer>read(body, "$.status"));
        assertFalse(body.contains("internal cause"));
    }

    @Test
    void shouldAnswer403WithProblemDetail() throws Exception {
        handler.handle(request, response, new AccessDeniedException("denied"));

        String body = response.getContentAsString();
        assertEquals(403, response.getStatus());
        assertEquals("Forbidden", JsonPath.<String>read(body, "$.title"));
        assertEquals("You can only access your own resources", JsonPath.<String>read(body, "$.detail"));
    }
}