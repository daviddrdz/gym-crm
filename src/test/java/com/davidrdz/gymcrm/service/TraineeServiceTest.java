package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.dao.TraineeDao;
import com.davidrdz.gymcrm.model.Trainee;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TraineeServiceTest {
    @Mock
    private TraineeDao traineeDao;
    @Mock
    private UsernameGenerator  usernameGenerator;
    @Mock
    private PasswordGenerator passwordGenerator;

    private TraineeService service;
    private Trainee trainee;

    @BeforeEach
    void setUp() {
        service = new TraineeService();
        service.setTraineeDao(traineeDao);
        service.setUsernameGenerator(usernameGenerator);
        service.setPasswordGenerator(passwordGenerator);

        trainee = new Trainee();
        trainee.setFirstName("John");
        trainee.setLastName("Smith");
    }

    @Test
    void shouldCreateProfileWithCredentials() {
        when(usernameGenerator.generate("John", "Smith")).thenReturn("John.Smith");
        when(passwordGenerator.generate()).thenReturn("abcDE12345");
        when(traineeDao.create(trainee)).thenReturn(trainee);

        Trainee created = service.create(trainee);

        assertEquals("John.Smith", created.getUsername());
        assertEquals("abcDE12345", created.getPassword());
        assertTrue(created.isActive());
        verify(traineeDao).create(trainee);
    }

    @Test
    void shouldRejectCreateWhenIdExists() {
        trainee.setUserId(1L);
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
                service.create(trainee));
        assertEquals("A new trainee must not have an ID", exception.getMessage());
        verifyNoInteractions(traineeDao, usernameGenerator, passwordGenerator);
    }

    @Test
    void shouldKeepCredentialsOnUpdate() {
        Trainee existing = new Trainee();
        existing.setUsername("John.Smith");
        existing.setPassword("abcDE12345");
        trainee.setUserId(1L);
        when(traineeDao.findById(1L)).thenReturn(Optional.of(existing));
        when(traineeDao.update(trainee)).thenReturn(trainee);

        Trainee updated = service.update(trainee);

        assertEquals("John.Smith", updated.getUsername());
        assertEquals("abcDE12345", updated.getPassword());
    }

    @Test
    void shouldNotUpdateUnknownTrainee() {
        trainee.setUserId(99L);
        when(traineeDao.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> service.update(trainee));
        verify(traineeDao, never()).update(any());
    }

    @Test
    void shouldDeleteTrainee() {
        when(traineeDao.delete(1L)).thenReturn(true);
        assertTrue(service.delete(1L));
        verify(traineeDao).delete(1L);
    }

    @Test
    void shouldNotDeleteUnknownTrainee() {
        when(traineeDao.delete(99L)).thenReturn(false);
        assertFalse(service.delete(99L));
        verify(traineeDao).delete(99L);
    }
}
