package com.davidrdz.gymcrm.web.controller;

import com.davidrdz.gymcrm.exception.InvalidCredentialsException;
import com.davidrdz.gymcrm.facade.GymCrmFacade;
import com.davidrdz.gymcrm.web.exception.GlobalExceptionHandler;
import com.davidrdz.gymcrm.web.security.AuthenticationInterceptor;
import com.davidrdz.gymcrm.web.security.BasicAuth;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {
    private static final String JANE_AUTH = BasicAuth.header("Jane.Doe", "secret123");
    private static final String VALID_BODY = """
            {"oldPassword": "secret123", "newPassword": "newPass456"}
            """;

    @Mock private GymCrmFacade facade;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new UserController(facade))
                .addInterceptors(new AuthenticationInterceptor(facade))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldChangeOwnPassword() throws Exception {
        mockMvc.perform(put("/api/v1/users/Jane.Doe/password")
                        .header(HttpHeaders.AUTHORIZATION, JANE_AUTH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(content().string(""));

        verify(facade).changePassword("Jane.Doe", "secret123", "newPass456");
    }

    @Test
    void shouldForbidChangingAnotherUsersPassword() throws Exception {
        mockMvc.perform(put("/api/v1/users/Bob.Stone/password")
                        .header(HttpHeaders.AUTHORIZATION, JANE_AUTH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isForbidden());

        verify(facade, never()).changePassword(any(), any(), any());
    }

    @Test
    void shouldRequireAuthentication() throws Exception {
        mockMvc.perform(put("/api/v1/users/Jane.Doe/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(facade);
    }

    @Test
    void shouldRejectBlankNewPassword() throws Exception {
        mockMvc.perform(put("/api/v1/users/Jane.Doe/password")
                        .header(HttpHeaders.AUTHORIZATION, JANE_AUTH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"oldPassword": "secret123", "newPassword": " "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.newPassword").exists());

        verify(facade, never()).changePassword(any(), any(), any());
    }

    @Test
    void shouldReturn401WhenOldPasswordIsWrong() throws Exception {
        doThrow(new InvalidCredentialsException("Invalid username or password"))
                .when(facade).changePassword("Jane.Doe", "wrong", "newPass456");

        mockMvc.perform(put("/api/v1/users/Jane.Doe/password")
                        .header(HttpHeaders.AUTHORIZATION, JANE_AUTH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"oldPassword": "wrong", "newPassword": "newPass456"}
                                """))
                .andExpect(status().isUnauthorized());
    }
}