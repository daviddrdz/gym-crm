package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.entity.Trainee;
import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.User;
import com.davidrdz.gymcrm.exception.ConflictException;
import com.davidrdz.gymcrm.exception.ResourceNotFoundException;
import com.davidrdz.gymcrm.repository.TraineeRepository;
import com.davidrdz.gymcrm.repository.TrainerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TraineeServiceTest {
    private static final String USERNAME = "Jane.Doe";
    private static final String PASSWORD = "secret12345";

    @Mock private TraineeRepository traineeRepository;
    @Mock private TrainerRepository trainerRepository;
    @Mock private UsernameGenerator usernameGenerator;
    @Mock private PasswordGenerator passwordGenerator;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private UserStatusService userStatusService;

    private TraineeService service;

    @BeforeEach
    void setUp() {
        service = new TraineeService();
        service.setTraineeRepository(traineeRepository);
        service.setTrainerRepository(trainerRepository);
        service.setUsernameGenerator(usernameGenerator);
        service.setPasswordGenerator(passwordGenerator);
        service.setPasswordEncoder(passwordEncoder);
        service.setUserStatusService(userStatusService);
    }

    // --- create ---

    @Test
    void shouldCreateTraineeWithGeneratedCredentials() {
        Trainee trainee = newTrainee("Jane", "Doe");
        when(usernameGenerator.generate("Jane", "Doe")).thenReturn(USERNAME);
        when(passwordGenerator.generate()).thenReturn("abcde12345");
        when(passwordEncoder.encode("abcde12345")).thenReturn("hashed");
        when(traineeRepository.save(trainee)).thenReturn(trainee);

        Registered<Trainee> registered = service.create(trainee);

        Trainee created = registered.profile();
        assertEquals(USERNAME, created.getUser().getUsername());
        assertEquals("hashed", created.getUser().getPassword());
        assertEquals("abcde12345", registered.rawPassword());
        assertTrue(created.getUser().isActive());
    }

    @Test
    void shouldRejectBlankFirstNameOnCreate() {
        assertThrows(IllegalArgumentException.class,
                () -> service.create(newTrainee(" ", "Doe")));
        verifyNoInteractions(traineeRepository);
    }

    @Test
    void shouldRejectMissingUserOnCreate() {
        assertThrows(IllegalArgumentException.class, () -> service.create(new Trainee()));
        verifyNoInteractions(traineeRepository);
    }

    @Test
    void shouldRejectTraineeWithIdOnCreate() {
        Trainee trainee = newTrainee("Jane", "Doe");
        trainee.setId(1L);

        assertThrows(IllegalArgumentException.class, () -> service.create(trainee));
        verifyNoInteractions(traineeRepository);
    }

    @Test
    void shouldRejectTraineeWhenTrainerWithSameNameExists() {
        when(trainerRepository.existsByFirstNameAndLastName("Jane", "Doe")).thenReturn(true);
        assertThrows(ConflictException.class, () -> service.create(newTrainee("Jane", "Doe")));
        verifyNoInteractions(usernameGenerator, passwordGenerator, traineeRepository);
    }

    // --- findByUsername ---

    @Test
    void shouldReturnTrainee() {
        Trainee trainee = existingTrainee();
        when(traineeRepository.findByUsernameWithTrainers(USERNAME)).thenReturn(Optional.of(trainee));
        assertSame(trainee, service.findByUsername(USERNAME));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectBlankUsername(String username) {
        assertThrows(IllegalArgumentException.class, () -> service.findByUsername(username));
        verifyNoInteractions(traineeRepository);
    }

    // --- update ---

    @Test
    void shouldUpdateProfileFields() {
        Trainee trainee = existingTrainee();
        when(traineeRepository.findByUsernameWithTrainers(USERNAME)).thenReturn(Optional.of(trainee));
        Trainee changes = newTrainee("Janet", "Smith");
        changes.setAddress("Main St 1");
        changes.setDateOfBirth(LocalDate.of(1995, 5, 20));
        changes.getUser().setActive(false);

        Trainee updated = service.update(USERNAME, changes);

        assertEquals("Janet", updated.getUser().getFirstName());
        assertEquals("Smith", updated.getUser().getLastName());
        assertEquals("Main St 1", updated.getAddress());
        assertEquals(LocalDate.of(1995, 5, 20), updated.getDateOfBirth());
        assertEquals(USERNAME, updated.getUser().getUsername());
        assertEquals(PASSWORD, updated.getUser().getPassword());
        assertFalse(updated.getUser().isActive());
    }

    @Test
    void shouldRejectBlankFirstNameOnUpdate() {
        assertThrows(IllegalArgumentException.class,
                () -> service.update(USERNAME, newTrainee("", "Doe")));
        verifyNoInteractions(traineeRepository);
    }

    @Test
    void shouldKeepStatusWhenUpdateSendsSameValueTwice() {
        Trainee trainee = existingTrainee();
        when(traineeRepository.findByUsernameWithTrainers(USERNAME)).thenReturn(Optional.of(trainee));
        Trainee changes = newTrainee("Jane", "Doe");
        changes.getUser().setActive(true);

        service.update(USERNAME, changes);
        Trainee updated = service.update(USERNAME, changes);

        assertTrue(updated.getUser().isActive());
    }

    // --- changeStatus ---

    @Test
    void shouldDelegateStatusChangeToUserStatusService() {
        Trainee trainee = existingTrainee();
        when(traineeRepository.findByUsername(USERNAME)).thenReturn(Optional.of(trainee));
        service.changeStatus(USERNAME, false);
        verify(userStatusService).changeStatus(trainee.getUser(), false);
    }

    @Test
    void shouldNotChangeStatusWhenTraineeDoesNotExist() {
        when(traineeRepository.findByUsername("Ghost.Trainee")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> service.changeStatus("Ghost.Trainee", false));
        verifyNoInteractions(userStatusService);
    }

    // --- delete ---

    @Test
    void shouldDeleteTrainee() {
        Trainee trainee = existingTrainee();
        when(traineeRepository.findByUsername(USERNAME)).thenReturn(Optional.of(trainee));
        service.delete(USERNAME);
        verify(traineeRepository).delete(trainee);
    }

    @Test
    void shouldNotDeleteWhenTraineeDoesNotExist() {
        when(traineeRepository.findByUsername("Ghost.Trainee")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.delete("Ghost.Trainee"));
        verify(traineeRepository, never()).delete(any());
    }

    // --- updateTrainers ---

    @Test
    void shouldReplaceTrainers() {
        Trainee trainee = existingTrainee();
        trainee.getTrainers().add(newTrainer("Old.Trainer"));
        Trainer john = newTrainer("John.Smith");
        when(traineeRepository.findByUsername(USERNAME)).thenReturn(Optional.of(trainee));
        when(trainerRepository.findByUsernames(Set.of("John.Smith"))).thenReturn(List.of(john));

        List<Trainer> assigned = service.updateTrainers(USERNAME, List.of("John.Smith"));

        assertEquals(Set.of(john), trainee.getTrainers());
        assertEquals(List.of(john), assigned);
    }

    @Test
    void shouldFailWhenSomeTrainerDoesNotExist() {
        Trainee trainee = existingTrainee();
        Trainer old = newTrainer("Old.Trainer");
        trainee.getTrainers().add(old);
        when(traineeRepository.findByUsername(USERNAME)).thenReturn(Optional.of(trainee));
        when(trainerRepository.findByUsernames(Set.of("John.Smith", "Ghost.Trainer")))
                .thenReturn(List.of(newTrainer("John.Smith")));

        ResourceNotFoundException e = assertThrows(ResourceNotFoundException.class,
                () -> service.updateTrainers(USERNAME, List.of("John.Smith", "Ghost.Trainer")));

        assertTrue(e.getMessage().contains("Ghost.Trainer"));
        assertEquals(Set.of(old), trainee.getTrainers());
    }

    @Test
    void shouldKeepSameTrainersWhenSameListIsSentTwice() {
        Trainee trainee = existingTrainee();
        Trainer john = newTrainer("John.Smith");
        when(traineeRepository.findByUsername(USERNAME)).thenReturn(Optional.of(trainee));
        when(trainerRepository.findByUsernames(Set.of("John.Smith"))).thenReturn(List.of(john));

        service.updateTrainers(USERNAME, List.of("John.Smith"));
        service.updateTrainers(USERNAME, List.of("John.Smith"));

        assertEquals(Set.of(john), trainee.getTrainers());
    }

    // --- helpers ---

    private Trainee newTrainee(String firstName, String lastName) {
        User user = new User();
        user.setFirstName(firstName);
        user.setLastName(lastName);
        Trainee trainee = new Trainee();
        trainee.setUser(user);
        return trainee;
    }

    private Trainee existingTrainee() {
        Trainee trainee = newTrainee("Jane", "Doe");
        trainee.setId(1L);
        trainee.getUser().setUsername(USERNAME);
        trainee.getUser().setPassword(PASSWORD);
        trainee.getUser().setActive(true);
        return trainee;
    }

    private Trainer newTrainer(String username) {
        User user = new User();
        user.setUsername(username);
        Trainer trainer = new Trainer();
        trainer.setUser(user);
        return trainer;
    }
}