package com.davidrdz.gymcrm.web.controller;

import com.davidrdz.gymcrm.exception.InvalidCredentialsException;
import com.davidrdz.gymcrm.facade.GymCrmFacade;
import com.davidrdz.gymcrm.web.exception.GlobalExceptionHandler;
import com.davidrdz.gymcrm.web.security.AuthenticationInterceptor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {
    private static final String LOGIN_URL = "/api/v1/auth/login";

    @Mock private GymCrmFacade facade;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController())
                .addInterceptors(new AuthenticationInterceptor(facade))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldReturn200WithEmptyBodyForValidCredentials() throws Exception {
        mockMvc.perform(get(LOGIN_URL).header(HttpHeaders.AUTHORIZATION, basic("Jane.Doe:secret123")))
                .andExpect(status().isOk())
                .andExpect(content().string(""));

        verify(facade).login("Jane.Doe", "secret123");
    }

    @Test
    void shouldReturn401ForWrongPassword() throws Exception {
        doThrow(new InvalidCredentialsException("Invalid username or password"))
                .when(facade).login("Jane.Doe", "wrong");

        mockMvc.perform(get(LOGIN_URL).header(HttpHeaders.AUTHORIZATION, basic("Jane.Doe:wrong")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid username or password"));
    }

    @Test
    void shouldReturn401WithoutCredentials() throws Exception {
        mockMvc.perform(get(LOGIN_URL))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(HttpHeaders.WWW_AUTHENTICATE));

        verifyNoInteractions(facade);
    }

    private static String basic(String credentials) {
        return "Basic " + Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
    }
}