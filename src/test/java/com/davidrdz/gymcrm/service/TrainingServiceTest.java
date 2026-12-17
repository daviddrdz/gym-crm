package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.entity.Trainee;
import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.Training;
import com.davidrdz.gymcrm.entity.TrainingType;
import com.davidrdz.gymcrm.exception.ResourceNotFoundException;
import com.davidrdz.gymcrm.repository.TrainingRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TrainingServiceTest {
    private static final String TRAINEE = "Jane.Doe";
    private static final String TRAINER = "John.Smith";
    private static final LocalDate DATE = LocalDate.of(2026, 1, 10);

    @Mock private TrainingRepository trainingRepository;
    @Mock private TraineeService traineeService;
    @Mock private TrainerService trainerService;

    private TrainingService service;

    @BeforeEach
    void setUp() {
        service = new TrainingService();
        service.setTrainingRepository(trainingRepository);
        service.setTraineeService(traineeService);
        service.setTrainerService(trainerService);
        service.setMeterRegistry(new SimpleMeterRegistry());
    }

    // --- create ---

    @Test
    void shouldCreateTrainingWithTrainerSpecializationAsType() {
        Trainee trainee = new Trainee();
        Trainer trainer = new Trainer();
        TrainingType fitness = type("Fitness");
        trainer.setSpecialization(fitness);
        when(traineeService.findByUsername(TRAINEE)).thenReturn(trainee);
        when(trainerService.findByUsername(TRAINER)).thenReturn(trainer);
        when(trainingRepository.save(any(Training.class))).thenAnswer(inv -> inv.getArgument(0));

        Training created = service.create(TRAINEE, TRAINER, "Morning Run", DATE, 60);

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
        assertThrows(IllegalArgumentException.class,
                () -> service.create(TRAINEE, TRAINER, "Morning Run", DATE, duration));
        verifyNoInteractions(traineeService, trainerService, trainingRepository);
    }

    @Test
    void shouldRejectBlankTrainingName() {
        assertThrows(IllegalArgumentException.class,
                () -> service.create(TRAINEE, TRAINER, " ", DATE, 60));
        verifyNoInteractions(traineeService, trainerService, trainingRepository);
    }

    @Test
    void shouldNotCreateTrainingWhenTraineeDoesNotExist() {
        when(traineeService.findByUsername("Ghost.Trainee"))
                .thenThrow(new ResourceNotFoundException("Trainee not found: Ghost.Trainee"));
        assertThrows(ResourceNotFoundException.class,
                () -> service.create("Ghost.Trainee", TRAINER, "Morning Run", DATE, 60));
        verifyNoInteractions(trainerService, trainingRepository);
    }

    @Test
    void shouldNotCreateTrainingWhenTrainerDoesNotExist() {
        when(trainerService.findByUsername("Ghost.Trainer"))
                .thenThrow(new ResourceNotFoundException("Trainer not found: Ghost.Trainer"));
        assertThrows(ResourceNotFoundException.class,
                () -> service.create(TRAINEE, "Ghost.Trainer", "Morning Run", DATE, 60));
        verifyNoInteractions(trainingRepository);
    }

    // --- findTraineeTrainings ---

    @Test
    void shouldDelegateTraineeTrainingsWithFilters() {
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 2, 1);
        List<Training> expected = List.of(new Training());
        when(trainingRepository.findByTrainee(TRAINEE, from, to, "John", "Fitness")).thenReturn(expected);
        assertSame(expected, service.findTraineeTrainings(TRAINEE, from, to, "John", "Fitness"));
        verify(traineeService).findByUsername(TRAINEE);
    }

    @Test
    void shouldTreatBlankFiltersAsAbsent() {
        service.findTraineeTrainings(TRAINEE, null, null, " ", "");
        verify(trainingRepository).findByTrainee(TRAINEE, null, null, null, null);
    }

    @Test
    void shouldRejectInvertedDateRange() {
        assertThrows(IllegalArgumentException.class, () -> service.findTraineeTrainings(
                TRAINEE, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 1, 1), null, null));
        verifyNoInteractions(traineeService, trainingRepository);
    }

    @Test
    void shouldNotQueryTraineeTrainingsWhenTraineeDoesNotExist() {
        when(traineeService.findByUsername("Ghost.Trainee"))
                .thenThrow(new ResourceNotFoundException("Trainee not found: Ghost.Trainee"));
        assertThrows(ResourceNotFoundException.class,
                () -> service.findTraineeTrainings("Ghost.Trainee", null, null, null, null));
        verifyNoInteractions(trainingRepository);
    }

    // --- findTrainerTrainings ---

    @Test
    void shouldDelegateTrainerTrainingsWithFilters() {
        LocalDate from = LocalDate.of(2026, 1, 1);
        List<Training> expected = List.of(new Training());
        when(trainingRepository.findByTrainer(TRAINER, from, null, "Jane")).thenReturn(expected);
        assertSame(expected, service.findTrainerTrainings(TRAINER, from, null, "Jane"));
        verify(trainerService).findByUsername(TRAINER);
    }

    @Test
    void shouldNotQueryTrainerTrainingsWhenTrainerDoesNotExist() {
        when(trainerService.findByUsername("Ghost.Trainer"))
                .thenThrow(new ResourceNotFoundException("Trainer not found: Ghost.Trainer"));
        assertThrows(ResourceNotFoundException.class,
                () -> service.findTrainerTrainings("Ghost.Trainer", null, null, null));
        verifyNoInteractions(trainingRepository);
    }

    private TrainingType type(String name) {
        TrainingType type = new TrainingType();
        type.setTrainingTypeName(name);
        return type;
    }

    // --- prometheus ---

    @Test
    void shouldIncrementTrainingsCreatedCounter() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        service.setMeterRegistry(registry);
        Trainee trainee = new Trainee();
        Trainer trainer = new Trainer();
        trainer.setSpecialization(type("Fitness"));
        when(traineeService.findByUsername(TRAINEE)).thenReturn(trainee);
        when(trainerService.findByUsername(TRAINER)).thenReturn(trainer);
        when(trainingRepository.save(any(Training.class))).thenAnswer(inv -> inv.getArgument(0));

        service.create(TRAINEE, TRAINER, "Morning Run", DATE, 60);

        assertEquals(1.0, registry.get("gymcrm.trainings.created").counter().count());
    }
}