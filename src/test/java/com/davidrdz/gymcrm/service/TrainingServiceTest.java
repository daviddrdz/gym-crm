package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.entity.Trainee;
import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.Training;
import com.davidrdz.gymcrm.entity.TrainingType;
import com.davidrdz.gymcrm.exception.InvalidCredentialsException;
import com.davidrdz.gymcrm.repository.TrainerRepository;
import com.davidrdz.gymcrm.repository.TrainingRepository;
import com.davidrdz.gymcrm.repository.TrainingTypeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TrainingServiceTest {
    private static final String TRAINEE = "Jane.Doe";
    private static final String TRAINER = "John.Smith";
    private static final String PASSWORD = "secret12345";
    private static final LocalDate DATE = LocalDate.of(2026, 1, 10);

    @Mock private TrainingRepository trainingRepository;
    @Mock private TrainerRepository trainerRepository;
    @Mock private TrainingTypeRepository trainingTypeRepository;
    @Mock private AuthenticationService authenticationService;

    private TrainingService service;

    @BeforeEach
    void setUp() {
        service = new TrainingService();
        service.setTrainingRepository(trainingRepository);
        service.setTrainerRepository(trainerRepository);
        service.setTrainingTypeRepository(trainingTypeRepository);
        service.setAuthenticationService(authenticationService);
    }

    // --- create ---

    @Test
    void shouldCreateTraining() {
        Trainee trainee = new Trainee();
        Trainer trainer = new Trainer();
        TrainingType fitness = type("Fitness");
        when(authenticationService.authenticateTrainee(TRAINEE, PASSWORD)).thenReturn(trainee);
        when(trainerRepository.findByUsername(TRAINER)).thenReturn(Optional.of(trainer));
        when(trainingTypeRepository.findByName("Fitness")).thenReturn(Optional.of(fitness));
        when(trainingRepository.save(any(Training.class))).thenAnswer(inv -> inv.getArgument(0));

        Training created = service.create(TRAINEE, PASSWORD, TRAINER, "Morning Run", "Fitness", DATE, 60);

        assertSame(trainee, created.getTrainee());
        assertSame(trainer, created.getTrainer());
        assertSame(fitness, created.getTrainingType());
        assertEquals("Morning Run", created.getTrainingName());
        assertEquals(DATE, created.getTrainingDate());
        assertEquals(60, created.getTrainingDuration());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -30})
    void shouldRejectNonPositiveDuration(int duration) {
        when(authenticationService.authenticateTrainee(TRAINEE, PASSWORD)).thenReturn(new Trainee());

        assertThrows(IllegalArgumentException.class,
                () -> service.create(TRAINEE, PASSWORD, TRAINER, "Morning Run", "Fitness", DATE, duration));
        verifyNoInteractions(trainerRepository, trainingRepository);
    }

    @Test
    void shouldRejectBlankTrainingName() {
        when(authenticationService.authenticateTrainee(TRAINEE, PASSWORD)).thenReturn(new Trainee());

        assertThrows(IllegalArgumentException.class,
                () -> service.create(TRAINEE, PASSWORD, TRAINER, " ", "Fitness", DATE, 60));
        verifyNoInteractions(trainerRepository, trainingRepository);
    }

    @Test
    void shouldFailWhenTrainerDoesNotExist() {
        when(authenticationService.authenticateTrainee(TRAINEE, PASSWORD)).thenReturn(new Trainee());
        when(trainerRepository.findByUsername("Ghost.Trainer")).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class,
                () -> service.create(TRAINEE, PASSWORD, "Ghost.Trainer", "Morning Run", "Fitness", DATE, 60));
        verifyNoInteractions(trainingRepository);
    }

    @Test
    void shouldFailWhenTrainingTypeDoesNotExist() {
        when(authenticationService.authenticateTrainee(TRAINEE, PASSWORD)).thenReturn(new Trainee());
        when(trainerRepository.findByUsername(TRAINER)).thenReturn(Optional.of(new Trainer()));
        when(trainingTypeRepository.findByName("Boxing")).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class,
                () -> service.create(TRAINEE, PASSWORD, TRAINER, "Morning Run", "Boxing", DATE, 60));
        verifyNoInteractions(trainingRepository);
    }

    @Test
    void shouldNotCreateTrainingWhenAuthenticationFails() {
        when(authenticationService.authenticateTrainee(TRAINEE, "wrong"))
                .thenThrow(new InvalidCredentialsException("Invalid username or password"));

        assertThrows(InvalidCredentialsException.class,
                () -> service.create(TRAINEE, "wrong", TRAINER, "Morning Run", "Fitness", DATE, 60));
        verifyNoInteractions(trainerRepository, trainingTypeRepository, trainingRepository);
    }

    // --- findTraineeTrainings ---

    @Test
    void shouldDelegateTraineeTrainingsWithFilters() {
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 2, 1);
        List<Training> expected = List.of(new Training());
        when(authenticationService.authenticateTrainee(TRAINEE, PASSWORD)).thenReturn(new Trainee());
        when(trainingRepository.findByTrainee(TRAINEE, from, to, "John", "Fitness")).thenReturn(expected);

        assertSame(expected, service.findTraineeTrainings(TRAINEE, PASSWORD, from, to, "John", "Fitness"));
    }

    @Test
    void shouldTreatBlankFiltersAsAbsent() {
        when(authenticationService.authenticateTrainee(TRAINEE, PASSWORD)).thenReturn(new Trainee());

        service.findTraineeTrainings(TRAINEE, PASSWORD, null, null, " ", "");

        verify(trainingRepository).findByTrainee(TRAINEE, null, null, null, null);
    }

    @Test
    void shouldRejectInvertedDateRange() {
        when(authenticationService.authenticateTrainee(TRAINEE, PASSWORD)).thenReturn(new Trainee());

        assertThrows(IllegalArgumentException.class, () -> service.findTraineeTrainings(
                TRAINEE, PASSWORD, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 1, 1), null, null));
        verifyNoInteractions(trainingRepository);
    }

    @Test
    void shouldNotQueryTraineeTrainingsWhenAuthenticationFails() {
        when(authenticationService.authenticateTrainee(TRAINEE, "wrong"))
                .thenThrow(new InvalidCredentialsException("Invalid username or password"));

        assertThrows(InvalidCredentialsException.class,
                () -> service.findTraineeTrainings(TRAINEE, "wrong", null, null, null, null));
        verifyNoInteractions(trainingRepository);
    }

    // --- findTrainerTrainings ---

    @Test
    void shouldDelegateTrainerTrainingsWithFilters() {
        LocalDate from = LocalDate.of(2026, 1, 1);
        List<Training> expected = List.of(new Training());
        when(authenticationService.authenticateTrainer(TRAINER, PASSWORD)).thenReturn(new Trainer());
        when(trainingRepository.findByTrainer(TRAINER, from, null, "Jane")).thenReturn(expected);

        assertSame(expected, service.findTrainerTrainings(TRAINER, PASSWORD, from, null, "Jane"));
    }

    @Test
    void shouldNotQueryTrainerTrainingsWhenAuthenticationFails() {
        when(authenticationService.authenticateTrainer(TRAINER, "wrong"))
                .thenThrow(new InvalidCredentialsException("Invalid username or password"));

        assertThrows(InvalidCredentialsException.class,
                () -> service.findTrainerTrainings(TRAINER, "wrong", null, null, null));
        verifyNoInteractions(trainingRepository);
    }

    private TrainingType type(String name) {
        TrainingType type = new TrainingType();
        type.setTrainingTypeName(name);
        return type;
    }
}