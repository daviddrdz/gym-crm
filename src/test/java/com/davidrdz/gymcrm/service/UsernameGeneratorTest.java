package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.dao.TraineeDao;
import com.davidrdz.gymcrm.dao.TrainerDao;
import com.davidrdz.gymcrm.model.Trainee;
import com.davidrdz.gymcrm.model.Trainer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class UsernameGeneratorTest {
    @Mock
    private TrainerDao trainerDao;
    @Mock
    private TraineeDao traineeDao;

    private UsernameGenerator generator;

    @BeforeEach
    void setUp() {
        generator = new UsernameGenerator();
        generator.setTrainerDao(trainerDao);
        generator.setTraineeDao(traineeDao);
    }

    @Test
    void shouldUseFirstAndLastName() {
        when(trainerDao.findAll()).thenReturn(List.of());
        when(traineeDao.findAll()).thenReturn(List.of());
        assertEquals("John.Smith", generator.generate("John", "Smith"));
    }

    @Test
    void shouldAddSerialWhenTraineeHasUsername() {
        Trainee trainee = new Trainee();
        trainee.setUsername("John.Smith");
        when(trainerDao.findAll()).thenReturn(List.of());
        when(traineeDao.findAll()).thenReturn(List.of(trainee));
        assertEquals("John.Smith1", generator.generate("John", "Smith"));
    }

    @Test
    void shouldCheckBothTrainersAndTrainees() {
        Trainer trainer = new Trainer();
        trainer.setUsername("John.Smith");
        Trainee trainee = new Trainee();
        trainee.setUsername("John.Smith1");
        when(trainerDao.findAll()).thenReturn(List.of(trainer));
        when(traineeDao.findAll()).thenReturn(List.of(trainee));
        assertEquals("John.Smith2", generator.generate("John", "Smith"));
    }
}
