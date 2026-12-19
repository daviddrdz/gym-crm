package com.davidrdz.gymcrm.web;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.davidrdz.gymcrm.web.filter.RequestLoggingFilter;
import com.davidrdz.gymcrm.web.filter.TransactionIdFilter;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:securitylog")
@DirtiesContext
class SecurityLoggingIntegrationTest {
    private final Logger rootLogger = (Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME);
    private final MdcCapturingAppender appender = new MdcCapturingAppender();

    @Autowired private MockMvc mockMvc;

    @BeforeEach
    void attachAppender() {
        appender.start();
        rootLogger.addAppender(appender);
    }

    @AfterEach
    void detachAppender() {
        rootLogger.detachAppender(appender);
    }

    @Test
    void shouldLogRejectedRequestsWithTheirTransactionId() throws Exception {
        mockMvc.perform(get("/api/v1/training-types").header(TransactionIdFilter.HEADER, "log-test-401"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(TransactionIdFilter.HEADER, "log-test-401"));

        ILoggingEvent event = requestLogEvents().stream()
                .filter(e -> e.getFormattedMessage().contains("/api/v1/training-types"))
                .findFirst()
                .orElseThrow();
        assertEquals(Level.WARN, event.getLevel());
        assertTrue(event.getFormattedMessage().contains("response: 401"));
        assertEquals("log-test-401", event.getMDCPropertyMap().get(TransactionIdFilter.MDC_KEY));
    }

    @Test
    void shouldNeverLogPasswordsOrTokens() throws Exception {
        String registration = mockMvc.perform(post("/api/v1/trainees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\": \"Log\", \"lastName\": \"Safe\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String username = JsonPath.read(registration, "$.username");
        String password = JsonPath.read(registration, "$.password");
        String registrationToken = JsonPath.read(registration, "$.token");

        String login = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"%s\", \"password\": \"%s\"}".formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String loginToken = JsonPath.read(login, "$.token");

        String logs = appender.list.stream()
                .map(ILoggingEvent::getFormattedMessage)
                .collect(Collectors.joining("\n"));
        assertTrue(logs.contains(username), "Sanity check: the calls must have been logged");
        assertFalse(logs.contains(password));
        assertFalse(logs.contains(registrationToken));
        assertFalse(logs.contains(loginToken));
    }

    private List<ILoggingEvent> requestLogEvents() {
        return appender.list.stream()
                .filter(event -> event.getLoggerName().equals(RequestLoggingFilter.class.getName()))
                .toList();
    }

    private static class MdcCapturingAppender extends ListAppender<ILoggingEvent> {
        @Override
        protected void append(ILoggingEvent event) {
            event.prepareForDeferredProcessing();
            super.append(event);
        }
    }
}