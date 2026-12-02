package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.dao.TraineeDao;
import com.davidrdz.gymcrm.dao.TrainerDao;
import com.davidrdz.gymcrm.dao.TrainingDao;
import com.davidrdz.gymcrm.model.Trainee;
import com.davidrdz.gymcrm.model.Trainer;
import com.davidrdz.gymcrm.model.Training;
import com.davidrdz.gymcrm.model.TrainingType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TrainingServiceTest {
    @Mock
    TrainerDao trainerDao;
    @Mock
    TraineeDao traineeDao;
    @Mock
    TrainingDao trainingDao;

    private TrainingService trainingService;

    @BeforeEach
    void setUp() {
        trainingService = new TrainingService();
        trainingService.setTrainingDao(trainingDao);
        trainingService.setTrainerDao(trainerDao);
        trainingService.setTraineeDao(traineeDao);
    }

    private Training createTraining(Duration duration) {
        return trainingService.create(
                2L,
                1L,
                "Morning Cardio",
                new TrainingType("Cardio"),
                LocalDate.of(2026, 12, 1),
                duration);
    }

    @Test
    void shouldCreateValidTraining() {
        when(trainerDao.findById(1L)).thenReturn(Optional.of(new Trainer()));
        when(traineeDao.findById(2L)).thenReturn(Optional.of(new Trainee()));
        when(trainingDao.create(any(Training.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Training created = createTraining(Duration.ofHours(1));

        assertEquals(2L, created.getTraineeId());
        assertEquals(1L, created.getTrainerId());
        assertEquals("Morning Cardio", created.getTrainingName());
        assertEquals(Duration.ofHours(1), created.getTrainingDuration());
        verify(trainingDao).create(created);
    }

    @Test
    void shouldRejectUnknownTrainer() {
        when(trainerDao.findById(1L)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class,
                () -> createTraining(Duration.ofHours(1)));
        verify(trainingDao, never()).create(any());
    }

    @Test
    void shouldRejectUnknownTrainee() {
        when(trainerDao.findById(1L)).thenReturn(Optional.of(new Trainer()));
        when(traineeDao.findById(2L)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class,
                () -> createTraining(Duration.ofHours(1)));
        verify(trainingDao, never()).create(any());
    }

    @Test
    void shouldRejectZeroDuration() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
                createTraining(Duration.ZERO));
        assertEquals("Duration must be positive", exception.getMessage());
        verifyNoInteractions(trainingDao);
    }

    @Test
    void shouldRejectNegativeDuration() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
                createTraining(Duration.ofHours(-1)));
        assertEquals("Duration must be positive", exception.getMessage());
        verifyNoInteractions(trainingDao);
    }

    @Test
    void shouldFindTrainingById() {
        Training expected = new Training();
        when(trainingDao.findById(1L)).thenReturn(Optional.of(expected));
        Optional<Training> result = trainingService.findById(1L);
        assertSame(expected, result.orElseThrow());
    }

    @Test
    void shouldFindAllTrainings() {
        when(trainingDao.findAll()).thenReturn(List.of(new Training()));
        assertEquals(1, trainingService.findAll().size());
    }
}
