package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.dao.TrainerDao;
import com.davidrdz.gymcrm.model.Trainer;
import com.davidrdz.gymcrm.model.TrainingType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TrainerServiceTest {
    @Mock
    private TrainerDao trainerDao;
    @Mock
    private UsernameGenerator  usernameGenerator;
    @Mock
    private PasswordGenerator passwordGenerator;

    private TrainerService service;
    private Trainer trainer;

    @BeforeEach
    void setUp() {
        service = new TrainerService();
        service.setTrainerDao(trainerDao);
        service.setUsernameGenerator(usernameGenerator);
        service.setPasswordGenerator(passwordGenerator);

        trainer = new Trainer();
        trainer.setFirstName("John");
        trainer.setLastName("Smith");
        trainer.setSpecialization(new TrainingType("Cardio"));
    }

    @Test
    void shouldCreateProfileWithCredentials() {
        when(usernameGenerator.generate("John", "Smith")).thenReturn("John.Smith");
        when(passwordGenerator.generate()).thenReturn("abcDE12345");
        when(trainerDao.create(trainer)).thenReturn(trainer);

        Trainer created = service.create(trainer);

        assertEquals("John.Smith", created.getUsername());
        assertEquals("abcDE12345", created.getPassword());
        assertTrue(created.isActive());
        verify(trainerDao).create(trainer);
    }

    @Test
    void shouldRejectCreateWhenIdExists() {
        trainer.setUserId(1L);
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
                service.create(trainer));
        assertEquals("A new trainer must not have an ID", exception.getMessage());
        verifyNoInteractions(trainerDao, usernameGenerator, passwordGenerator);
    }

    @Test
    void shouldKeepCredentialsOnUpdate() {
        Trainer existing = new Trainer();
        existing.setUsername("John.Smith");
        existing.setPassword("abcDE12345");
        trainer.setUserId(1L);
        when(trainerDao.findById(1L)).thenReturn(Optional.of(existing));
        when(trainerDao.update(trainer)).thenReturn(trainer);

        Trainer updated = service.update(trainer);

        assertEquals("John.Smith", updated.getUsername());
        assertEquals("abcDE12345", updated.getPassword());
    }

    @Test
    void shouldNotUpdateUnknownTrainer() {
        trainer.setUserId(99L);
        when(trainerDao.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> service.update(trainer));
        verify(trainerDao, never()).update(any());
    }
}
