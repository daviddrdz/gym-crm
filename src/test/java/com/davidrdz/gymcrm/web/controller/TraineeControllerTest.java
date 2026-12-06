package com.davidrdz.gymcrm.web.controller;

import com.davidrdz.gymcrm.entity.Trainee;
import com.davidrdz.gymcrm.entity.User;
import com.davidrdz.gymcrm.exception.ConflictException;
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

import java.time.LocalDate;

import static org.hamcrest.Matchers.endsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class TraineeControllerTest {
    private static final String TRAINEES_URL = "/api/v1/trainees";

    @Mock private GymCrmFacade facade;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new TraineeController(facade))
                .addInterceptors(new AuthenticationInterceptor(facade))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    // --- register ---

    @Test
    void shouldRegisterTraineeWithoutAuthentication() throws Exception {
        when(facade.createTrainee(any(Trainee.class))).thenReturn(registered("Jane.Doe", "aB3xY9kLmQ"));

        mockMvc.perform(post(TRAINEES_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName": "Jane", "lastName": "Doe",
                                 "dateOfBirth": "1995-05-20", "address": "Main St 1"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/trainees/Jane.Doe")))
                .andExpect(jsonPath("$.username").value("Jane.Doe"))
                .andExpect(jsonPath("$.password").value("aB3xY9kLmQ"));

        ArgumentCaptor<Trainee> captor = ArgumentCaptor.forClass(Trainee.class);
        verify(facade).createTrainee(captor.capture());
        Trainee sent = captor.getValue();
        assertEquals("Jane", sent.getUser().getFirstName());
        assertEquals("Doe", sent.getUser().getLastName());
        assertEquals(LocalDate.of(1995, 5, 20), sent.getDateOfBirth());
        assertEquals("Main St 1", sent.getAddress());
    }

    @Test
    void shouldAcceptRegistrationWithoutOptionalFields() throws Exception {
        when(facade.createTrainee(any(Trainee.class))).thenReturn(registered("Jane.Doe", "aB3xY9kLmQ"));

        mockMvc.perform(post(TRAINEES_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName": "Jane", "lastName": "Doe"}
                                """))
                .andExpect(status().isCreated());
    }

    @Test
    void shouldRejectMissingRequiredFields() throws Exception {
        mockMvc.perform(post(TRAINEES_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName": " "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Validation failed"))
                .andExpect(jsonPath("$.errors.firstName").exists())
                .andExpect(jsonPath("$.errors.lastName").exists());

        verifyNoInteractions(facade);
    }

    @Test
    void shouldRejectDateOfBirthInTheFuture() throws Exception {
        String tomorrow = LocalDate.now().plusDays(1).toString();

        mockMvc.perform(post(TRAINEES_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName": "Jane", "lastName": "Doe", "dateOfBirth": "%s"}
                                """.formatted(tomorrow)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.dateOfBirth").exists());

        verifyNoInteractions(facade);
    }

    @Test
    void shouldRejectMalformedDate() throws Exception {
        mockMvc.perform(post(TRAINEES_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName": "Jane", "lastName": "Doe", "dateOfBirth": "20/05/1995"}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(facade);
    }

    @Test
    void shouldReturn409WhenNameIsRegisteredAsTrainer() throws Exception {
        when(facade.createTrainee(any(Trainee.class)))
                .thenThrow(new ConflictException("A trainer with the same name is already registered"));

        mockMvc.perform(post(TRAINEES_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName": "Jane", "lastName": "Doe"}
                                """))
                .andExpect(status().isConflict());
    }

    private Trainee registered(String username, String password) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(password);
        Trainee trainee = new Trainee();
        trainee.setUser(user);
        return trainee;
    }
}