package com.davidrdz.gymcrm.web.filter;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class RequestLoggingFilterTest {
    private final RequestLoggingFilter filter = new RequestLoggingFilter();
    private final Logger logger = (Logger) LoggerFactory.getLogger(RequestLoggingFilter.class);
    private final ListAppender<ILoggingEvent> appender = new ListAppender<>();
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    @BeforeEach
    void attachAppender() {
        appender.start();
        logger.addAppender(appender);
    }

    @AfterEach
    void detachAppender() {
        logger.detachAppender(appender);
    }

    @Test
    void shouldLogSuccessfulCallAtInfo() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/training-types");

        filter.doFilter(request, response, respondWith(200, "[]"));

        ILoggingEvent event = singleEvent();
        assertEquals(Level.INFO, event.getLevel());
        assertTrue(event.getFormattedMessage().contains("GET /api/v1/training-types"));
        assertTrue(event.getFormattedMessage().contains("response: 200 []"));
    }

    @Test
    void shouldLogClientErrorAtWarnWithResponseMessage() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/trainees/Ghost");

        filter.doFilter(request, response, respondWith(404, "{\"detail\":\"Trainee not found: Ghost\"}"));

        ILoggingEvent event = singleEvent();
        assertEquals(Level.WARN, event.getLevel());
        assertTrue(event.getFormattedMessage().contains("Trainee not found: Ghost"));
    }

    @Test
    void shouldLogServerErrorAtError() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/training-types");

        filter.doFilter(request, response, respondWith(500, "{}"));

        assertEquals(Level.ERROR, singleEvent().getLevel());
    }

    @Test
    void shouldMaskPasswordsInRequestBody() throws Exception {
        MockHttpServletRequest request = jsonRequest("PUT", "/api/v1/users/Jane.Doe/password",
                "{\"oldPassword\":\"secret123\",\"newPassword\":\"newSecret456\"}");

        filter.doFilter(request, response, readBodyAndRespond(200));

        String message = singleEvent().getFormattedMessage();
        assertFalse(message.contains("secret123"));
        assertFalse(message.contains("newSecret456"));
        assertTrue(message.contains("\"oldPassword\":\"***\""));
    }

    @Test
    void shouldMaskGeneratedPasswordInResponseBody() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/trainees");

        filter.doFilter(request, response, respondWith(201, "{\"username\":\"Jane.Doe\",\"password\":\"aB3xY9kLmQ\"}"));

        String message = singleEvent().getFormattedMessage();
        assertFalse(message.contains("aB3xY9kLmQ"));
        assertTrue(message.contains("Jane.Doe"));
    }

    @Test
    void shouldStillSendResponseBodyToClient() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/training-types");

        filter.doFilter(request, response, respondWith(200, "[{\"id\":1}]"));

        assertEquals("[{\"id\":1}]", response.getContentAsString());
    }

    @Test
    void shouldMaskPasswordsInQueryString() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/auth/login");
        request.setQueryString("username=Jane.Doe&password=secret123");

        filter.doFilter(request, response, respondWith(200, ""));

        String message = singleEvent().getFormattedMessage();
        assertFalse(message.contains("secret123"));
        assertTrue(message.contains("password=***"));
        assertTrue(message.contains("username=Jane.Doe"));
    }

    @Test
    void shouldTruncateLongBodies() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/training-types");

        filter.doFilter(request, response, respondWith(200, "x".repeat(2_000)));

        String message = singleEvent().getFormattedMessage();
        assertTrue(message.contains("...(truncated)"));
        assertFalse(message.contains("x".repeat(1_001)));
    }

    @Test
    void shouldMaskTokenInResponseBody() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/auth/login");

        filter.doFilter(request, response, respondWith(200, "{\"token\":\"eyJhbGciOiJIUzI1NiJ9.payload.signature\"}"));

        String message = singleEvent().getFormattedMessage();
        assertFalse(message.contains("eyJhbGciOiJIUzI1NiJ9"));
        assertTrue(message.contains("\"token\":\"***\""));
    }

    @Test
    void shouldMaskPasswordsContainingEscapedQuotes() throws Exception {
        MockHttpServletRequest request = jsonRequest("PUT", "/api/v1/users/Jane.Doe/password",
                "{\"oldPassword\":\"old\",\"newPassword\":\"ab\\\"cd-leak\"}");

        filter.doFilter(request, response, readBodyAndRespond(200));

        String message = singleEvent().getFormattedMessage();
        assertFalse(message.contains("cd-leak"));
        assertTrue(message.contains("\"newPassword\":\"***\""));
    }

    @Test
    void shouldMaskPasswordsInBodiesThatWereTruncated() throws Exception {
        MockHttpServletRequest request = jsonRequest("PUT", "/api/v1/users/Jane.Doe/password",
                "{\"newPassword\":\"" + "p".repeat(2_000) + "\"}");

        filter.doFilter(request, response, readBodyAndRespond(200));

        assertFalse(singleEvent().getFormattedMessage().contains("pppp"));
    }

    private ILoggingEvent singleEvent() {
        assertEquals(1, appender.list.size());
        return appender.list.get(0);
    }

    private MockHttpServletRequest jsonRequest(String method, String uri, String json) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, uri);
        request.setContentType("application/json");
        request.setContent(json.getBytes(StandardCharsets.UTF_8));
        return request;
    }

    private FilterChain respondWith(int status, String body) {
        return (req, res) -> {
            HttpServletResponse httpResponse = (HttpServletResponse) res;
            httpResponse.setStatus(status);
            httpResponse.getWriter().write(body);
        };
    }

    private FilterChain readBodyAndRespond(int status) {
        return (req, res) -> {
            req.getInputStream().readAllBytes();
            ((HttpServletResponse) res).setStatus(status);
        };
    }
}