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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class TraineeControllerTest {
    private static final String TRAINEES_URL = "/api/v1/trainees";
    private static final String JANE_AUTH = BasicAuth.header("Jane.Doe", "secret123");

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

    // --- get profile ---

    @Test
    void shouldReturnOwnProfileWithSortedTrainers() throws Exception {
        when(facade.findTraineeByUsername("Jane.Doe")).thenReturn(profile());

        mockMvc.perform(get(TRAINEES_URL + "/Jane.Doe").header(HttpHeaders.AUTHORIZATION, JANE_AUTH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Jane"))
                .andExpect(jsonPath("$.dateOfBirth").value("1995-05-20"))
                .andExpect(jsonPath("$.isActive").value(true))
                .andExpect(jsonPath("$.trainers.length()").value(2))
                .andExpect(jsonPath("$.trainers[0].username").value("Anna.Lee"))
                .andExpect(jsonPath("$.trainers[0].specialization.name").value("Yoga"))
                .andExpect(jsonPath("$.trainers[1].username").value("John.Smith"));
    }

    @Test
    void shouldReturn404WhenTraineeDoesNotExist() throws Exception {
        when(facade.findTraineeByUsername("Jane.Doe"))
                .thenThrow(new ResourceNotFoundException("Trainee not found: Jane.Doe"));

        mockMvc.perform(get(TRAINEES_URL + "/Jane.Doe").header(HttpHeaders.AUTHORIZATION, JANE_AUTH))
                .andExpect(status().isNotFound());
    }

    // --- update profile ---

    @Test
    void shouldUpdateOwnProfile() throws Exception {
        when(facade.updateTrainee(eq("Jane.Doe"), any(Trainee.class))).thenReturn(profile());

        mockMvc.perform(put(TRAINEES_URL + "/Jane.Doe")
                        .header(HttpHeaders.AUTHORIZATION, JANE_AUTH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"firstName": "Jane", "lastName": "Doe", "address": "Main St 1", "isActive": false}
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("Jane.Doe"));

        ArgumentCaptor<Trainee> captor = ArgumentCaptor.forClass(Trainee.class);
        verify(facade).updateTrainee(eq("Jane.Doe"), captor.capture());
        assertEquals("Main St 1", captor.getValue().getAddress());
        assertFalse(captor.getValue().getUser().isActive());
    }

    @Test
    void shouldRejectUpdateWithoutIsActive() throws Exception {
        mockMvc.perform(put(TRAINEES_URL + "/Jane.Doe")
                        .header(HttpHeaders.AUTHORIZATION, JANE_AUTH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"firstName": "Jane", "lastName": "Doe"}
                            """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.isActive").exists());

        verify(facade, never()).updateTrainee(any(), any());
    }

    // --- delete profile ---

    @Test
    void shouldDeleteOwnProfile() throws Exception {
        mockMvc.perform(delete(TRAINEES_URL + "/Jane.Doe").header(HttpHeaders.AUTHORIZATION, JANE_AUTH))
                .andExpect(status().isOk())
                .andExpect(content().string(""));

        verify(facade).deleteTrainee("Jane.Doe");
    }

    @Test
    void shouldForbidDeletingAnotherTrainee() throws Exception {
        mockMvc.perform(delete(TRAINEES_URL + "/Bob.Stone").header(HttpHeaders.AUTHORIZATION, JANE_AUTH))
                .andExpect(status().isForbidden());

        verify(facade, never()).deleteTrainee(any());
    }

    // --- change status ---

    @Test
    void shouldDeactivateOwnProfile() throws Exception {
        mockMvc.perform(patch(TRAINEES_URL + "/Jane.Doe/status")
                        .header(HttpHeaders.AUTHORIZATION, JANE_AUTH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"isActive": false}
                            """))
                .andExpect(status().isOk())
                .andExpect(content().string(""));

        verify(facade).changeTraineeStatus("Jane.Doe", false);
    }

    @Test
    void shouldReturn409WhenStatusIsAlreadySet() throws Exception {
        doThrow(new ConflictException("User Jane.Doe is already inactive"))
                .when(facade).changeTraineeStatus("Jane.Doe", false);

        mockMvc.perform(patch(TRAINEES_URL + "/Jane.Doe/status")
                        .header(HttpHeaders.AUTHORIZATION, JANE_AUTH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"isActive": false}
                            """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("User Jane.Doe is already inactive"));
    }

    @Test
    void shouldRejectStatusChangeWithoutIsActive() throws Exception {
        mockMvc.perform(patch(TRAINEES_URL + "/Jane.Doe/status")
                        .header(HttpHeaders.AUTHORIZATION, JANE_AUTH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.isActive").exists());

        verify(facade, never()).changeTraineeStatus(any(), anyBoolean());
    }

    @Test
    void shouldForbidChangingAnotherTraineesStatus() throws Exception {
        mockMvc.perform(patch(TRAINEES_URL + "/Bob.Stone/status")
                        .header(HttpHeaders.AUTHORIZATION, JANE_AUTH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"isActive": false}
                            """))
                .andExpect(status().isForbidden());

        verify(facade, never()).changeTraineeStatus(any(), anyBoolean());
    }

    // --- available trainers ---

    @Test
    void shouldReturnAvailableTrainers() throws Exception {
        when(facade.findUnassignedTrainers("Jane.Doe"))
                .thenReturn(List.of(trainer("Anna.Lee", "Yoga"), trainer("John.Smith", "Fitness")));

        mockMvc.perform(get(TRAINEES_URL + "/Jane.Doe/available-trainers").header(HttpHeaders.AUTHORIZATION, JANE_AUTH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].username").value("Anna.Lee"))
                .andExpect(jsonPath("$[0].specialization.name").value("Yoga"));
    }

// --- update trainers ---

    @Test
    void shouldReplaceTrainersAndReturnNewList() throws Exception {
        List<String> usernames = List.of("John.Smith", "Anna.Lee");
        when(facade.updateTraineeTrainers("Jane.Doe", usernames))
                .thenReturn(List.of(trainer("John.Smith", "Fitness"), trainer("Anna.Lee", "Yoga")));

        mockMvc.perform(put(TRAINEES_URL + "/Jane.Doe/trainers")
                        .header(HttpHeaders.AUTHORIZATION, JANE_AUTH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"trainerUsernames": ["John.Smith", "Anna.Lee"]}
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].username").value("Anna.Lee"))
                .andExpect(jsonPath("$[1].username").value("John.Smith"));
    }

    @Test
    void shouldRejectMissingTrainerList() throws Exception {
        mockMvc.perform(put(TRAINEES_URL + "/Jane.Doe/trainers")
                        .header(HttpHeaders.AUTHORIZATION, JANE_AUTH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.trainerUsernames").exists());

        verify(facade, never()).updateTraineeTrainers(any(), any());
    }

    @Test
    void shouldRejectBlankTrainerUsername() throws Exception {
        mockMvc.perform(put(TRAINEES_URL + "/Jane.Doe/trainers")
                        .header(HttpHeaders.AUTHORIZATION, JANE_AUTH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"trainerUsernames": ["John.Smith", " "]}
                            """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['trainerUsernames[1]']").exists());

        verify(facade, never()).updateTraineeTrainers(any(), any());
    }

    @Test
    void shouldReturn404WhenSomeTrainerDoesNotExist() throws Exception {
        when(facade.updateTraineeTrainers("Jane.Doe", List.of("Ghost.Trainer")))
                .thenThrow(new ResourceNotFoundException("Trainers not found: [Ghost.Trainer]"));

        mockMvc.perform(put(TRAINEES_URL + "/Jane.Doe/trainers")
                        .header(HttpHeaders.AUTHORIZATION, JANE_AUTH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"trainerUsernames": ["Ghost.Trainer"]}
                            """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Trainers not found: [Ghost.Trainer]"));
    }

    // --- trainings ---

    @Test
    void shouldReturnTrainingsUsingAllFilters() throws Exception {
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 3, 31);
        when(facade.findTraineeTrainings("Jane.Doe", from, to, "John", "Fitness"))
                .thenReturn(List.of(training("Morning Run", LocalDate.of(2026, 1, 10), "John", "Smith")));

        mockMvc.perform(get(TRAINEES_URL + "/Jane.Doe/trainings")
                        .header(HttpHeaders.AUTHORIZATION, JANE_AUTH)
                        .param("periodFrom", "2026-01-01")
                        .param("periodTo", "2026-03-31")
                        .param("trainerName", "John")
                        .param("trainingType", "Fitness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].trainingName").value("Morning Run"))
                .andExpect(jsonPath("$[0].trainingDate").value("2026-01-10"))
                .andExpect(jsonPath("$[0].trainingType.name").value("Fitness"))
                .andExpect(jsonPath("$[0].trainingDuration").value(60))
                .andExpect(jsonPath("$[0].trainerName").value("John Smith"));
    }

    @Test
    void shouldPassNullForMissingFilters() throws Exception {
        when(facade.findTraineeTrainings("Jane.Doe", null, null, null, null)).thenReturn(List.of());

        mockMvc.perform(get(TRAINEES_URL + "/Jane.Doe/trainings").header(HttpHeaders.AUTHORIZATION, JANE_AUTH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void shouldRejectMalformedPeriodDate() throws Exception {
        mockMvc.perform(get(TRAINEES_URL + "/Jane.Doe/trainings")
                        .header(HttpHeaders.AUTHORIZATION, JANE_AUTH)
                        .param("periodFrom", "01/01/2026"))
                .andExpect(status().isBadRequest());

        verify(facade, never()).findTraineeTrainings(any(), any(), any(), any(), any());
    }

    @Test
    void shouldReturn400WhenPeriodIsInverted() throws Exception {
        LocalDate from = LocalDate.of(2026, 3, 1);
        LocalDate to = LocalDate.of(2026, 1, 1);
        when(facade.findTraineeTrainings("Jane.Doe", from, to, null, null))
                .thenThrow(new ValidationException("'from' date must not be after 'to' date"));

        mockMvc.perform(get(TRAINEES_URL + "/Jane.Doe/trainings")
                        .header(HttpHeaders.AUTHORIZATION, JANE_AUTH)
                        .param("periodFrom", "2026-03-01")
                        .param("periodTo", "2026-01-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("'from' date must not be after 'to' date"));
    }

    private Trainee profile() {
        Trainee trainee = traineeWithUsername("Jane.Doe");
        trainee.getUser().setFirstName("Jane");
        trainee.getUser().setLastName("Doe");
        trainee.getUser().setActive(true);
        trainee.setDateOfBirth(LocalDate.of(1995, 5, 20));
        trainee.getTrainers().add(trainer("John.Smith", "Fitness"));
        trainee.getTrainers().add(trainer("Anna.Lee", "Yoga"));
        return trainee;
    }

    private Trainer trainer(String username, String specialization) {
        User user = new User();
        user.setUsername(username);
        TrainingType type = new TrainingType();
        type.setId(1L);
        type.setTrainingTypeName(specialization);
        Trainer trainer = new Trainer();
        trainer.setUser(user);
        trainer.setSpecialization(type);
        return trainer;
    }

    private Registered<Trainee> registered(String username, String password) {
        return new Registered<>(traineeWithUsername(username), password);
    }


    private Trainee traineeWithUsername(String username) {
        User user = new User();
        user.setUsername(username);
        Trainee trainee = new Trainee();
        trainee.setUser(user);
        return trainee;
    }

    private Training training(String name, LocalDate date, String trainerFirst, String trainerLast) {
        User trainerUser = new User();
        trainerUser.setFirstName(trainerFirst);
        trainerUser.setLastName(trainerLast);
        Trainer trainer = new Trainer();
        trainer.setUser(trainerUser);

        TrainingType fitness = new TrainingType();
        fitness.setId(1L);
        fitness.setTrainingTypeName("Fitness");

        Training training = new Training();
        training.setTrainingName(name);
        training.setTrainingDate(date);
        training.setTrainingType(fitness);
        training.setTrainingDuration(60);
        training.setTrainer(trainer);
        return training;
    }
}