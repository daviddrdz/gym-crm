package com.davidrdz.gymcrm.web.controller;

import com.davidrdz.gymcrm.exception.ResourceNotFoundException;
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

import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class TrainingControllerTest {
    private static final String TRAININGS_URL = "/api/v1/trainings";
    private static final LocalDate DATE = LocalDate.of(2026, 1, 10);
    private static final String VALID_BODY = """
            {"traineeUsername": "Jane.Doe", "trainerUsername": "John.Smith",
             "trainingName": "Morning Run", "trainingDate": "2026-01-10", "trainingDuration": 60}
            """;

    @Mock private GymCrmFacade facade;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new TrainingController(facade))
                .addInterceptors(new AuthenticationInterceptor(facade))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldLetTraineeAddTraining() throws Exception {
        mockMvc.perform(post(TRAININGS_URL)
                        .header(HttpHeaders.AUTHORIZATION, BasicAuth.header("Jane.Doe", "secret123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(content().string(""));

        verify(facade).createTraining("Jane.Doe", "John.Smith", "Morning Run", DATE, 60);
    }

    @Test
    void shouldLetTrainerAddTraining() throws Exception {
        mockMvc.perform(post(TRAININGS_URL)
                        .header(HttpHeaders.AUTHORIZATION, BasicAuth.header("John.Smith", "secret123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isOk());

        verify(facade).createTraining("Jane.Doe", "John.Smith", "Morning Run", DATE, 60);
    }

    @Test
    void shouldForbidAddingTrainingForOthers() throws Exception {
        mockMvc.perform(post(TRAININGS_URL)
                        .header(HttpHeaders.AUTHORIZATION, BasicAuth.header("Bob.Stone", "secret123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isForbidden());

        verify(facade, never()).createTraining(any(), any(), any(), any(), any());
    }

    @Test
    void shouldRequireAuthentication() throws Exception {
        mockMvc.perform(post(TRAININGS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(facade);
    }

    @Test
    void shouldReportEveryMissingField() throws Exception {
        mockMvc.perform(post(TRAININGS_URL)
                        .header(HttpHeaders.AUTHORIZATION, BasicAuth.header("Jane.Doe", "secret123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.traineeUsername").exists())
                .andExpect(jsonPath("$.errors.trainerUsername").exists())
                .andExpect(jsonPath("$.errors.trainingName").exists())
                .andExpect(jsonPath("$.errors.trainingDate").exists())
                .andExpect(jsonPath("$.errors.trainingDuration").exists());

        verify(facade, never()).createTraining(any(), any(), any(), any(), any());
    }

    @Test
    void shouldRejectNonPositiveDuration() throws Exception {
        mockMvc.perform(post(TRAININGS_URL)
                        .header(HttpHeaders.AUTHORIZATION, BasicAuth.header("Jane.Doe", "secret123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY.replace("\"trainingDuration\": 60", "\"trainingDuration\": 0")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.trainingDuration").exists());
    }

    @Test
    void shouldReturn404WhenTrainerDoesNotExist() throws Exception {
        when(facade.createTraining("Jane.Doe", "John.Smith", "Morning Run", DATE, 60))
                .thenThrow(new ResourceNotFoundException("Trainer not found: John.Smith"));

        mockMvc.perform(post(TRAININGS_URL)
                        .header(HttpHeaders.AUTHORIZATION, BasicAuth.header("Jane.Doe", "secret123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Trainer not found: John.Smith"));
    }
}