package com.davidrdz.gymcrm.web.exception;

import com.davidrdz.gymcrm.exception.ConflictException;
import com.davidrdz.gymcrm.exception.ForbiddenException;
import com.davidrdz.gymcrm.exception.InvalidCredentialsException;
import com.davidrdz.gymcrm.exception.ResourceNotFoundException;
import com.davidrdz.gymcrm.exception.TooManyLoginAttemptsException;
import com.davidrdz.gymcrm.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class GlobalExceptionHandlerTest {
    private FailingController controller;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        controller = new FailingController();
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldMapValidationExceptionTo400() throws Exception {
        controller.toThrow = new ValidationException("Username is required");

        mockMvc.perform(get("/fail"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.detail").value("Username is required"))
                .andExpect(jsonPath("$.instance").value("/fail"));
    }

    @Test
    void shouldMapInvalidCredentialsTo401() throws Exception {
        controller.toThrow = new InvalidCredentialsException("Invalid username or password");

        mockMvc.perform(get("/fail"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid username or password"))
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer realm=\"gym-crm\""));
    }

    @Test
    void shouldMapResourceNotFoundTo404() throws Exception {
        controller.toThrow = new ResourceNotFoundException("Trainee not found: Ghost.Trainee");

        mockMvc.perform(get("/fail"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Trainee not found: Ghost.Trainee"));
    }

    @Test
    void shouldMapConflictTo409() throws Exception {
        controller.toThrow = new ConflictException("User Jane.Doe is already inactive");

        mockMvc.perform(get("/fail"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("User Jane.Doe is already inactive"));
    }

    @Test
    void shouldHideInternalDetailsOnUnexpectedError() throws Exception {
        controller.toThrow = new IllegalStateException("Connection to db-prod:5432 refused");

        mockMvc.perform(get("/fail"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail").value("An unexpected error occurred"))
                .andExpect(content().string(not(containsString("db-prod"))));
    }

    @Test
    void shouldTreatPlainIllegalArgumentAsUnexpected() throws Exception {
        controller.toThrow = new IllegalArgumentException("bug somewhere");

        mockMvc.perform(get("/fail"))
                .andExpect(status().isInternalServerError());
    }

    @Test
    void shouldKeepSpringMvcErrorStatuses() throws Exception {
        mockMvc.perform(post("/fail"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void shouldMapForbiddenTo403() throws Exception {
        controller.toThrow = new ForbiddenException("You can only access your own resources");

        mockMvc.perform(get("/fail"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("You can only access your own resources"));
    }

    @Test
    void shouldMapTooManyLoginAttemptsTo429WithRetryAfter() throws Exception {
        controller.toThrow = new TooManyLoginAttemptsException(120);

        mockMvc.perform(get("/fail"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string(HttpHeaders.RETRY_AFTER, "120"))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Too many failed login attempts. Try again in 120 seconds"));
    }

    @RestController
    class FailingController {
        private RuntimeException toThrow;

        @GetMapping("/fail")
        void fail() {
            throw toThrow;
        }
    }
}