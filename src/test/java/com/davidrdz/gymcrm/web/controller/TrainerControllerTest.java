package com.davidrdz.gymcrm.web.controller;

import com.davidrdz.gymcrm.entity.Trainee;
import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.TrainingType;
import com.davidrdz.gymcrm.entity.User;
import com.davidrdz.gymcrm.exception.ResourceNotFoundException;
import com.davidrdz.gymcrm.facade.GymCrmFacade;
import com.davidrdz.gymcrm.web.exception.GlobalExceptionHandler;
import com.davidrdz.gymcrm.web.security.AuthenticationInterceptor;
import com.davidrdz.gymcrm.web.security.BasicAuth;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.hamcrest.Matchers.endsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class TrainerControllerTest {
    private static final String TRAINERS_URL = "/api/v1/trainers";
    private static final String JOHN_AUTH = BasicAuth.header("John.Smith", "secret123");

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

    // --- get profile ---

    @Test
    void shouldReturnOwnProfileWithSortedTrainees() throws Exception {
        when(facade.findTrainerByUsername("John.Smith")).thenReturn(profile());

        mockMvc.perform(get(TRAINERS_URL + "/John.Smith").header(HttpHeaders.AUTHORIZATION, JOHN_AUTH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("John"))
                .andExpect(jsonPath("$.specialization.name").value("Fitness"))
                .andExpect(jsonPath("$.isActive").value(true))
                .andExpect(jsonPath("$.trainees.length()").value(2))
                .andExpect(jsonPath("$.trainees[0].username").value("Jane.Doe"))
                .andExpect(jsonPath("$.trainees[1].username").value("Mike.Ross"));
    }

// --- update profile ---

    @Test
    void shouldUpdateOwnProfileIgnoringSpecialization() throws Exception {
        when(facade.updateTrainer(eq("John.Smith"), any(Trainer.class))).thenReturn(profile());

        mockMvc.perform(put(TRAINERS_URL + "/John.Smith")
                        .header(HttpHeaders.AUTHORIZATION, JOHN_AUTH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"firstName": "Johnny", "lastName": "Smith", "specializationId": 3, "isActive": true}
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("John.Smith"));

        ArgumentCaptor<Trainer> captor = ArgumentCaptor.forClass(Trainer.class);
        verify(facade).updateTrainer(eq("John.Smith"), captor.capture());
        assertEquals("Johnny", captor.getValue().getUser().getFirstName());
        assertNull(captor.getValue().getSpecialization());
    }

    @Test
    void shouldRejectTrainerUpdateWithoutIsActive() throws Exception {
        mockMvc.perform(put(TRAINERS_URL + "/John.Smith")
                        .header(HttpHeaders.AUTHORIZATION, JOHN_AUTH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"firstName": "John", "lastName": "Smith"}
                            """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.isActive").exists());

        verify(facade, never()).updateTrainer(any(), any());
    }

    @Test
    void shouldForbidUpdatingAnotherTrainer() throws Exception {
        mockMvc.perform(put(TRAINERS_URL + "/Bob.Stone")
                        .header(HttpHeaders.AUTHORIZATION, JOHN_AUTH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"firstName": "Bob", "lastName": "Stone", "isActive": true}
                            """))
                .andExpect(status().isForbidden());

        verify(facade, never()).updateTrainer(any(), any());
    }

    private Trainer profile() {
        Trainer trainer = registered("John.Smith", "secret123");
        trainer.getUser().setFirstName("John");
        trainer.getUser().setLastName("Smith");
        trainer.getUser().setActive(true);
        TrainingType fitness = new TrainingType();
        fitness.setId(1L);
        fitness.setTrainingTypeName("Fitness");
        trainer.setSpecialization(fitness);
        trainer.getTrainees().add(trainee("Mike.Ross"));
        trainer.getTrainees().add(trainee("Jane.Doe"));
        return trainer;
    }

    private Trainee trainee(String username) {
        User user = new User();
        user.setUsername(username);
        Trainee trainee = new Trainee();
        trainee.setUser(user);
        return trainee;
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
