package com.davidrdz.gymcrm.facade;

import com.davidrdz.gymcrm.model.Trainee;
import com.davidrdz.gymcrm.model.Trainer;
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

import java.util.Optional;
import java.util.List;
import java.time.Duration;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class GymCrmFacadeTest {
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
    void shouldDelegateUpdateTrainer() {
        Trainer trainer = new Trainer();
        Trainer expected = new Trainer();
        when(trainerService.update(trainer)).thenReturn(expected);

        assertSame(expected, facade.updateTrainer(trainer));
        verify(trainerService).update(trainer);
    }

    @Test
    void shouldDelegateFindTrainer() {
        Trainer trainer = new Trainer();
        when(trainerService.findById(1L)).thenReturn(Optional.of(trainer));
        assertSame(trainer, facade.findTrainer(1L).orElseThrow());
    }

    @Test
    void shouldDelegateFindAllTrainers() {
        Trainer trainer = new Trainer();
        when(trainerService.findAll()).thenReturn(List.of(trainer));
        assertEquals(1, facade.findAllTrainers().size());
    }

    // --- Trainee -- 

    @Test
    void shouldDelegateCreateTrainee() {
        Trainee trainee = new Trainee();
        when(traineeService.create(trainee)).thenReturn(trainee);

        assertSame(trainee, facade.createTrainee(trainee));
        verify(traineeService).create(trainee);
    }

    @Test
    void shouldDelegateUpdateTrainee() {
        Trainee trainee = new Trainee();
        Trainee expected = new Trainee();
        when(traineeService.update(trainee)).thenReturn(expected);

        assertSame(expected, facade.updateTrainee(trainee));
        verify(traineeService).update(trainee);
    }

    @Test
    void shouldDelegateFindTrainee() {
        Trainee trainee = new Trainee();
        when(traineeService.findById(1L)).thenReturn(Optional.of(trainee));
        assertSame(trainee, facade.findTrainee(1L).orElseThrow());
    }

    @Test
    void shouldDelegateFindAllTrainee() {
        Trainee trainee = new Trainee();
        when(traineeService.findAll()).thenReturn(List.of(trainee));
        assertEquals(1, facade.findAllTrainees().size());
    }

    @Test
    void shouldDelegateDeletingTrainee() {
        when(traineeService.delete(1L)).thenReturn(true);
        assertTrue(facade.deleteTrainee(1L));
        verify(traineeService).delete(1L);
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
