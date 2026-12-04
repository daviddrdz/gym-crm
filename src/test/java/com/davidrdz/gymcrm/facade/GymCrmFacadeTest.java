package com.davidrdz.gymcrm.facade;

import com.davidrdz.gymcrm.entity.Trainee;
import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.model.Training;
import com.davidrdz.gymcrm.model.TrainingType;
import com.davidrdz.gymcrm.service.TraineeService;
import com.davidrdz.gymcrm.service.TrainerService;
import com.davidrdz.gymcrm.service.TrainingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GymCrmFacadeTest {
    private static final String USERNAME = "Jane.Doe";
    private static final String PASSWORD = "secret12345";

    @Mock
    private TrainerService trainerService;
    @Mock
    private TraineeService traineeService;
    @Mock
    private TrainingService trainingService;

    private GymCrmFacade facade;

    @BeforeEach
    void setUp() {
        facade = new GymCrmFacade(trainerService, traineeService, trainingService);
    }

    // --- Trainers ---

    @Test
    void shouldDelegateCreateTrainer() {
        Trainer trainer = new Trainer();
        when(trainerService.create(trainer)).thenReturn(trainer);

        assertSame(trainer, facade.createTrainer(trainer));
        verify(trainerService).create(trainer);
    }

    @Test
    void shouldDelegateMatchTrainerCredentials() {
        when(trainerService.matchCredentials(USERNAME, PASSWORD)).thenReturn(true);

        assertTrue(facade.matchTrainerCredentials(USERNAME, PASSWORD));
    }

    @Test
    void shouldDelegateFindTrainerByUsername() {
        Trainer trainer = new Trainer();
        when(trainerService.findByUsername(USERNAME, PASSWORD)).thenReturn(trainer);

        assertSame(trainer, facade.findTrainerByUsername(USERNAME, PASSWORD));
    }

    @Test
    void shouldDelegateChangeTrainerPassword() {
        facade.changeTrainerPassword(USERNAME, PASSWORD, "newPass123");

        verify(trainerService).changePassword(USERNAME, PASSWORD, "newPass123");
    }

    @Test
    void shouldDelegateUpdateTrainer() {
        Trainer changes = new Trainer();
        Trainer expected = new Trainer();
        when(trainerService.update(USERNAME, PASSWORD, changes)).thenReturn(expected);

        assertSame(expected, facade.updateTrainer(USERNAME, PASSWORD, changes));
    }

    @Test
    void shouldDelegateToggleTrainerActive() {
        when(trainerService.toggleActive(USERNAME, PASSWORD)).thenReturn(true);

        assertTrue(facade.toggleTrainerActive(USERNAME, PASSWORD));
    }

    @Test
    void shouldDelegateFindUnassignedTrainers() {
        Trainer trainer = new Trainer();
        when(trainerService.findUnassignedTrainers(USERNAME, PASSWORD)).thenReturn(List.of(trainer));

        assertEquals(List.of(trainer), facade.findUnassignedTrainers(USERNAME, PASSWORD));
    }

    // --- Trainees ---

    @Test
    void shouldDelegateCreateTrainee() {
        Trainee trainee = new Trainee();
        when(traineeService.create(trainee)).thenReturn(trainee);

        assertSame(trainee, facade.createTrainee(trainee));
        verify(traineeService).create(trainee);
    }

    @Test
    void shouldDelegateMatchTraineeCredentials() {
        when(traineeService.matchCredentials(USERNAME, PASSWORD)).thenReturn(true);
        assertTrue(facade.matchTraineeCredentials(USERNAME, PASSWORD));
    }

    @Test
    void shouldDelegateFindTraineeByUsername() {
        Trainee trainee = new Trainee();
        when(traineeService.findByUsername(USERNAME, PASSWORD)).thenReturn(trainee);
        assertSame(trainee, facade.findTraineeByUsername(USERNAME, PASSWORD));
    }

    @Test
    void shouldDelegateChangeTraineePassword() {
        facade.changeTraineePassword(USERNAME, PASSWORD, "newPass123");
        verify(traineeService).changePassword(USERNAME, PASSWORD, "newPass123");
    }

    @Test
    void shouldDelegateUpdateTrainee() {
        Trainee changes = new Trainee();
        Trainee expected = new Trainee();
        when(traineeService.update(USERNAME, PASSWORD, changes)).thenReturn(expected);
        assertSame(expected, facade.updateTrainee(USERNAME, PASSWORD, changes));
    }

    @Test
    void shouldDelegateToggleTraineeActive() {
        when(traineeService.toggleActive(USERNAME, PASSWORD)).thenReturn(false);
        assertFalse(facade.toggleTraineeActive(USERNAME, PASSWORD));
    }

    @Test
    void shouldDelegateDeleteTrainee() {
        facade.deleteTrainee(USERNAME, PASSWORD);
        verify(traineeService).delete(USERNAME, PASSWORD);
    }

    @Test
    void shouldDelegateUpdateTraineeTrainers() {
        List<String> trainers = List.of("John.Smith", "Anna.Lee");
        facade.updateTraineeTrainers(USERNAME, PASSWORD, trainers);
        verify(traineeService).updateTrainers(USERNAME, PASSWORD, trainers);
    }

    // --- Training ---

    @Test
    void shouldDelegateCreateTraining() {
        TrainingType type = new TrainingType("Cardio");
        LocalDate date = LocalDate.of(2026, 12, 1);
        Duration duration = Duration.ofHours(1);
        Training expected = new Training();
        when(trainingService.create(2L, 1L, "Morning Cardio", type, date, duration))
                .thenReturn(expected);

        Training result = facade.createTraining(2L, 1L, "Morning Cardio", type, date, duration);

        assertSame(expected, result);
        verify(trainingService).create(2L, 1L, "Morning Cardio", type, date, duration);
    }

    @Test
    void shouldDelegateFindTraining() {
        Training training = new Training();
        when(trainingService.findById(1L)).thenReturn(Optional.of(training));
        assertSame(training, facade.findTraining(1L).orElseThrow());
    }

    @Test
    void shouldDelegateFindAllTrainings() {
        Training training = new Training();
        when(trainingService.findAll()).thenReturn(List.of(training));
        assertEquals(1, facade.findAllTrainings().size());
    }
}