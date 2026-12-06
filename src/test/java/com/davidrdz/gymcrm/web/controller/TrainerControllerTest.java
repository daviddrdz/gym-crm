package com.davidrdz.gymcrm.web.controller;

import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.User;
import com.davidrdz.gymcrm.exception.ResourceNotFoundException;
import com.davidrdz.gymcrm.facade.GymCrmFacade;
import com.davidrdz.gymcrm.web.exception.GlobalExceptionHandler;
import com.davidrdz.gymcrm.web.security.AuthenticationInterceptor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.hamcrest.Matchers.endsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class TrainerControllerTest {
    private static final String TRAINERS_URL = "/api/v1/trainers";

    @Mock
    private GymCrmFacade facade;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new TrainerController(facade))
                .addInterceptors(new AuthenticationInterceptor(facade))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    // --- register ---

    @Test
    void shouldRegisterTrainerWithoutAuthentication() throws Exception {
        when(facade.createTrainer(any(Trainer.class))).thenReturn(registered("John.Smith", "abcde12345"));

        mockMvc.perform(post(TRAINERS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"firstName": "John", "lastName": "Smith", "specializationId": 2}
                            """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/trainers/John.Smith")))
                .andExpect(jsonPath("$.username").value("John.Smith"))
                .andExpect(jsonPath("$.password").value("abcde12345"));

        ArgumentCaptor<Trainer> captor = ArgumentCaptor.forClass(Trainer.class);
        verify(facade).createTrainer(captor.capture());
        assertEquals("John", captor.getValue().getUser().getFirstName());
        assertEquals(2L, captor.getValue().getSpecialization().getId());
    }

    @Test
    void shouldRejectMissingSpecialization() throws Exception {
        mockMvc.perform(post(TRAINERS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"firstName": "John", "lastName": "Smith"}
                            """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.specializationId").exists());

        verifyNoInteractions(facade);
    }

    @Test
    void shouldRejectNonPositiveSpecializationId() throws Exception {
        mockMvc.perform(post(TRAINERS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"firstName": "John", "lastName": "Smith", "specializationId": 0}
                            """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.specializationId").exists());
    }

    @Test
    void shouldReturn404ForUnknownSpecialization() throws Exception {
        when(facade.createTrainer(any(Trainer.class)))
                .thenThrow(new ResourceNotFoundException("Training type not found: 99"));

        mockMvc.perform(post(TRAINERS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"firstName": "John", "lastName": "Smith", "specializationId": 99}
                            """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Training type not found: 99"));
    }

    private Trainer registered(String username, String password) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(password);
        Trainer trainer = new Trainer();
        trainer.setUser(user);
        return trainer;
    }
}
