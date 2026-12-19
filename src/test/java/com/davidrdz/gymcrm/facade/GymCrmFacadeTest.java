package com.davidrdz.gymcrm.facade;

import com.davidrdz.gymcrm.entity.Trainee;
import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.Training;
import com.davidrdz.gymcrm.entity.TrainingType;
import com.davidrdz.gymcrm.exception.InvalidCredentialsException;
import com.davidrdz.gymcrm.service.AuthenticationService;
import com.davidrdz.gymcrm.service.Registered;
import com.davidrdz.gymcrm.service.TraineeService;
import com.davidrdz.gymcrm.service.TrainerService;
import com.davidrdz.gymcrm.service.TrainingService;
import com.davidrdz.gymcrm.service.TrainingTypeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GymCrmFacadeTest {
    private static final String USERNAME = "Jane.Doe";
    private static final String PASSWORD = "secret12345";

    @Mock private AuthenticationService authenticationService;
    @Mock private TrainerService trainerService;
    @Mock private TraineeService traineeService;
    @Mock private TrainingService trainingService;
    @Mock private TrainingTypeService trainingTypeService;

    private GymCrmFacade facade;

    @BeforeEach
    void setUp() {
        facade = new GymCrmFacade(authenticationService, trainerService, traineeService,
                trainingService, trainingTypeService);
    }

    // --- Users ---

    @Test
    void shouldDelegateChangePassword() {
        facade.changePassword(USERNAME, PASSWORD, "newPass123");
        verify(authenticationService).changePassword(USERNAME, PASSWORD, "newPass123");
    }

    @Test
    void shouldDelegateLogin() {
        when(authenticationService.login(USERNAME, PASSWORD)).thenReturn("jwt-token");

        assertEquals("jwt-token", facade.login(USERNAME, PASSWORD));
    }

    @Test
    void shouldPropagateLoginFailure() {
        when(authenticationService.login(USERNAME, "wrong"))
                .thenThrow(new InvalidCredentialsException("Invalid username or password"));
        assertThrows(InvalidCredentialsException.class, () -> facade.login(USERNAME, "wrong"));
    }

    // --- Issue Token ---

    @Test
    void shouldDelegateIssueToken() {
        when(authenticationService.issueToken(USERNAME)).thenReturn("jwt-token");

        assertEquals("jwt-token", facade.issueToken(USERNAME));
    }

    // --- Training types ---

    @Test
    void shouldDelegateFindAllTrainingTypes() {
        List<TrainingType> expected = List.of(new TrainingType());
        when(trainingTypeService.findAll()).thenReturn(expected);

        assertSame(expected, facade.findAllTrainingTypes());
    }

    // --- Trainers ---

    @Test
    void shouldDelegateCreateTrainer() {
        Trainer trainer = new Trainer();
        Registered<Trainer> expected = new Registered<>(trainer, "abcde12345");
        when(trainerService.create(trainer)).thenReturn(expected);

        assertSame(expected, facade.createTrainer(trainer));
        verify(trainerService).create(trainer);
    }

    @Test
    void shouldDelegateFindTrainerByUsername() {
        Trainer trainer = new Trainer();
        when(trainerService.findByUsername(USERNAME)).thenReturn(trainer);

        assertSame(trainer, facade.findTrainerByUsername(USERNAME));
    }

    @Test
    void shouldDelegateUpdateTrainer() {
        Trainer changes = new Trainer();
        Trainer expected = new Trainer();
        when(trainerService.update(USERNAME, changes)).thenReturn(expected);

        assertSame(expected, facade.updateTrainer(USERNAME, changes));
    }

    @Test
    void shouldDelegateChangeTrainerStatus() {
        facade.changeTrainerStatus(USERNAME, false);
        verify(trainerService).changeStatus(USERNAME, false);
    }

    @Test
    void shouldDelegateFindUnassignedTrainers() {
        Trainer trainer = new Trainer();
        when(trainerService.findUnassignedTrainers(USERNAME)).thenReturn(List.of(trainer));

        assertEquals(List.of(trainer), facade.findUnassignedTrainers(USERNAME));
    }

    // --- Trainees ---

    @Test
    void shouldDelegateCreateTrainee() {
        Trainee trainee = new Trainee();
        Registered<Trainee> expected = new Registered<>(trainee, "abcde12345");
        when(traineeService.create(trainee)).thenReturn(expected);

        assertSame(expected, facade.createTrainee(trainee));
        verify(traineeService).create(trainee);
    }

    @Test
    void shouldDelegateFindTraineeByUsername() {
        Trainee trainee = new Trainee();
        when(traineeService.findByUsername(USERNAME)).thenReturn(trainee);
        assertSame(trainee, facade.findTraineeByUsername(USERNAME));
    }

    @Test
    void shouldDelegateUpdateTrainee() {
        Trainee changes = new Trainee();
        Trainee expected = new Trainee();
        when(traineeService.update(USERNAME, changes)).thenReturn(expected);
        assertSame(expected, facade.updateTrainee(USERNAME, changes));
    }

    @Test
    void shouldDelegateChangeTraineeStatus() {
        facade.changeTraineeStatus(USERNAME, true);
        verify(traineeService).changeStatus(USERNAME, true);
    }

    @Test
    void shouldDelegateDeleteTrainee() {
        facade.deleteTrainee(USERNAME);
        verify(traineeService).delete(USERNAME);
    }

    @Test
    void shouldDelegateUpdateTraineeTrainers() {
        List<String> trainers = List.of("John.Smith", "Anna.Lee");
        List<Trainer> expected = List.of(new Trainer());
        when(traineeService.updateTrainers(USERNAME, trainers)).thenReturn(expected);

        assertSame(expected, facade.updateTraineeTrainers(USERNAME, trainers));
    }

    // --- Trainings ---

    @Test
    void shouldDelegateCreateTraining() {
        LocalDate date = LocalDate.of(2026, 12, 1);
        Training expected = new Training();
        when(trainingService.create(USERNAME, "John.Smith", "Morning Run", date, 60))
                .thenReturn(expected);
        assertSame(expected,
                facade.createTraining(USERNAME, "John.Smith", "Morning Run", date, 60));
    }

    @Test
    void shouldDelegateFindTraineeTrainings() {
        List<Training> expected = List.of(new Training());
        when(trainingService.findTraineeTrainings(USERNAME, null, null, "John", null))
                .thenReturn(expected);
        assertSame(expected, facade.findTraineeTrainings(USERNAME, null, null, "John", null));
    }

    @Test
    void shouldDelegateFindTrainerTrainings() {
        List<Training> expected = List.of(new Training());
        when(trainingService.findTrainerTrainings(USERNAME, null, null, "Jane"))
                .thenReturn(expected);
        assertSame(expected, facade.findTrainerTrainings(USERNAME, null, null, "Jane"));
    }
}