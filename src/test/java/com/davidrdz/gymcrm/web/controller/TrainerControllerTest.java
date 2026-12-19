package com.davidrdz.gymcrm.web.controller;

import com.davidrdz.gymcrm.entity.Trainee;
import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.Training;
import com.davidrdz.gymcrm.entity.TrainingType;
import com.davidrdz.gymcrm.entity.User;
import com.davidrdz.gymcrm.exception.ConflictException;
import com.davidrdz.gymcrm.exception.ResourceNotFoundException;
import com.davidrdz.gymcrm.exception.ValidationException;
import com.davidrdz.gymcrm.facade.GymCrmFacade;
import com.davidrdz.gymcrm.service.Registered;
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

import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.endsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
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

    // --- change status ---

    @Test
    void shouldDeactivateOwnTrainerProfile() throws Exception {
        mockMvc.perform(patch(TRAINERS_URL + "/John.Smith/status")
                        .header(HttpHeaders.AUTHORIZATION, JOHN_AUTH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"isActive": false}
                            """))
                .andExpect(status().isOk());

        verify(facade).changeTrainerStatus("John.Smith", false);
    }

    @Test
    void shouldReturn409WhenTrainerStatusIsAlreadySet() throws Exception {
        doThrow(new ConflictException("User John.Smith is already inactive"))
                .when(facade).changeTrainerStatus("John.Smith", false);

        mockMvc.perform(patch(TRAINERS_URL + "/John.Smith/status")
                        .header(HttpHeaders.AUTHORIZATION, JOHN_AUTH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"isActive": false}
                            """))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldRejectTrainerStatusChangeWithoutIsActive() throws Exception {
        mockMvc.perform(patch(TRAINERS_URL + "/John.Smith/status")
                        .header(HttpHeaders.AUTHORIZATION, JOHN_AUTH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verify(facade, never()).changeTrainerStatus(any(), anyBoolean());
    }

    @Test
    void shouldForbidChangingAnotherTrainersStatus() throws Exception {
        mockMvc.perform(patch(TRAINERS_URL + "/Bob.Stone/status")
                        .header(HttpHeaders.AUTHORIZATION, JOHN_AUTH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"isActive": false}
                            """))
                .andExpect(status().isForbidden());

        verify(facade, never()).changeTrainerStatus(any(), anyBoolean());
    }

    // --- trainings ---

    @Test
    void shouldReturnTrainerTrainingsUsingAllFilters() throws Exception {
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 3, 31);
        when(facade.findTrainerTrainings("John.Smith", from, to, "Jane"))
                .thenReturn(List.of(training("Morning Run", LocalDate.of(2026, 1, 10), "Jane", "Doe")));

        mockMvc.perform(get(TRAINERS_URL + "/John.Smith/trainings")
                        .header(HttpHeaders.AUTHORIZATION, JOHN_AUTH)
                        .param("periodFrom", "2026-01-01")
                        .param("periodTo", "2026-03-31")
                        .param("traineeName", "Jane"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].trainingName").value("Morning Run"))
                .andExpect(jsonPath("$[0].trainingDate").value("2026-01-10"))
                .andExpect(jsonPath("$[0].trainingType.name").value("Fitness"))
                .andExpect(jsonPath("$[0].trainingDuration").value(60))
                .andExpect(jsonPath("$[0].traineeName").value("Jane Doe"));
    }

    @Test
    void shouldPassNullForMissingTrainerTrainingFilters() throws Exception {
        when(facade.findTrainerTrainings("John.Smith", null, null, null)).thenReturn(List.of());

        mockMvc.perform(get(TRAINERS_URL + "/John.Smith/trainings").header(HttpHeaders.AUTHORIZATION, JOHN_AUTH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void shouldReturn400WhenTrainerPeriodIsInverted() throws Exception {
        LocalDate from = LocalDate.of(2026, 3, 1);
        LocalDate to = LocalDate.of(2026, 1, 1);
        when(facade.findTrainerTrainings("John.Smith", from, to, null))
                .thenThrow(new ValidationException("'from' date must not be after 'to' date"));

        mockMvc.perform(get(TRAINERS_URL + "/John.Smith/trainings")
                        .header(HttpHeaders.AUTHORIZATION, JOHN_AUTH)
                        .param("periodFrom", "2026-03-01")
                        .param("periodTo", "2026-01-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("'from' date must not be after 'to' date"));
    }

    @Test
    void shouldForbidReadingAnotherTrainersTrainings() throws Exception {
        mockMvc.perform(get(TRAINERS_URL + "/Bob.Stone/trainings").header(HttpHeaders.AUTHORIZATION, JOHN_AUTH))
                .andExpect(status().isForbidden());

        verify(facade, never()).findTrainerTrainings(any(), any(), any(), any());
    }

    private Trainer profile() {
        Trainer trainer = trainerWithUsername("John.Smith");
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

    private Registered<Trainer> registered(String username, String password) {
        return new Registered<>(trainerWithUsername(username), password);
    }

    private Trainer trainerWithUsername(String username) {
        User user = new User();
        user.setUsername(username);
        Trainer trainer = new Trainer();
        trainer.setUser(user);
        return trainer;
    }

    private Training training(String name, LocalDate date, String traineeFirst, String traineeLast) {
        User traineeUser = new User();
        traineeUser.setFirstName(traineeFirst);
        traineeUser.setLastName(traineeLast);
        Trainee trainee = new Trainee();
        trainee.setUser(traineeUser);

        TrainingType fitness = new TrainingType();
        fitness.setId(1L);
        fitness.setTrainingTypeName("Fitness");

        Training training = new Training();
        training.setTrainingName(name);
        training.setTrainingDate(date);
        training.setTrainingType(fitness);
        training.setTrainingDuration(60);
        training.setTrainee(trainee);
        return training;
    }
}
