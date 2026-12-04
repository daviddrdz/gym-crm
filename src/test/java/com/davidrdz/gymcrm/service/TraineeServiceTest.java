package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.entity.Trainee;
import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.User;
import com.davidrdz.gymcrm.exception.ConflictException;
import com.davidrdz.gymcrm.exception.InvalidCredentialsException;
import com.davidrdz.gymcrm.repository.TraineeRepository;
import com.davidrdz.gymcrm.repository.TrainerRepository;
import org.checkerframework.checker.units.qual.A;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TraineeServiceTest {
    private static final String USERNAME = "Jane.Doe";
    private static final String PASSWORD = "secret12345";

    @Mock private TraineeRepository traineeRepository;
    @Mock private TrainerRepository trainerRepository;
    @Mock private AuthenticationService authenticationService;
    @Mock private UsernameGenerator usernameGenerator;
    @Mock private PasswordGenerator passwordGenerator;
    @Mock private UserStatusService userStatusService;

    private TraineeService service;

    @BeforeEach
    void setUp() {
        service = new TraineeService();
        service.setTraineeRepository(traineeRepository);
        service.setTrainerRepository(trainerRepository);
        service.setAuthenticationService(authenticationService);
        service.setUsernameGenerator(usernameGenerator);
        service.setPasswordGenerator(passwordGenerator);
        service.setUserStatusService(userStatusService);
    }

    // --- create ---

    @Test
    void shouldCreateTraineeWithGeneratedCredentials() {
        Trainee trainee = newTrainee("Jane", "Doe");
        when(usernameGenerator.generate("Jane", "Doe")).thenReturn(USERNAME);
        when(passwordGenerator.generate()).thenReturn("abcde12345");
        when(traineeRepository.save(trainee)).thenReturn(trainee);

        Trainee created = service.create(trainee);

        assertEquals(USERNAME, created.getUser().getUsername());
        assertEquals("abcde12345", created.getUser().getPassword());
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

    // --- matchCredentials ---

    @Test
    void shouldReturnTrueWhenCredentialsMatch() {
        when(authenticationService.authenticateTrainee(USERNAME, PASSWORD))
                .thenReturn(existingTrainee());

        assertTrue(service.matchCredentials(USERNAME, PASSWORD));
    }

    @Test
    void shouldReturnFalseWhenCredentialsDoNotMatch() {
        when(authenticationService.authenticateTrainee(USERNAME, "wrong"))
                .thenThrow(new InvalidCredentialsException("Invalid username or password"));

        assertFalse(service.matchCredentials(USERNAME, "wrong"));
    }

    // --- findByUsername ---

    @Test
    void shouldReturnAuthenticatedTrainee() {
        Trainee trainee = existingTrainee();
        when(authenticationService.authenticateTrainee(USERNAME, PASSWORD)).thenReturn(trainee);

        assertSame(trainee, service.findByUsername(USERNAME, PASSWORD));
    }

    // --- changePassword ---

    @Test
    void shouldChangePassword() {
        Trainee trainee = existingTrainee();
        when(authenticationService.authenticateTrainee(USERNAME, PASSWORD)).thenReturn(trainee);

        service.changePassword(USERNAME, PASSWORD, "newPass123");

        assertEquals("newPass123", trainee.getUser().getPassword());
    }

    @Test
    void shouldRejectBlankNewPassword() {
        Trainee trainee = existingTrainee();
        when(authenticationService.authenticateTrainee(USERNAME, PASSWORD)).thenReturn(trainee);

        assertThrows(IllegalArgumentException.class,
                () -> service.changePassword(USERNAME, PASSWORD, " "));
        assertEquals(PASSWORD, trainee.getUser().getPassword());
    }

    @Test
    void shouldPropagateAuthenticationFailureOnChangePassword() {
        when(authenticationService.authenticateTrainee(USERNAME, "wrong"))
                .thenThrow(new InvalidCredentialsException("Invalid username or password"));

        assertThrows(InvalidCredentialsException.class,
                () -> service.changePassword(USERNAME, "wrong", "newPass123"));
    }

    // --- update ---

    @Test
    void shouldUpdateProfileFields() {
        Trainee trainee = existingTrainee();
        when(authenticationService.authenticateTrainee(USERNAME, PASSWORD)).thenReturn(trainee);
        Trainee changes = newTrainee("Janet", "Smith");
        changes.setAddress("Main St 1");
        changes.setDateOfBirth(LocalDate.of(1995, 5, 20));
        changes.getUser().setActive(false);

        Trainee updated = service.update(USERNAME, PASSWORD, changes);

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
        Trainee trainee = existingTrainee();
        when(authenticationService.authenticateTrainee(USERNAME, PASSWORD)).thenReturn(trainee);

        assertThrows(IllegalArgumentException.class,
                () -> service.update(USERNAME, PASSWORD, newTrainee("", "Doe")));
        assertEquals("Jane", trainee.getUser().getFirstName());
    }

    @Test
    void shouldKeepStatusWhenUpdateSendsSameValueTwice() {
        Trainee trainee = existingTrainee();
        when(authenticationService.authenticateTrainee(USERNAME, PASSWORD)).thenReturn(trainee);
        Trainee changes = newTrainee("Jane", "Doe");
        changes.getUser().setActive(true);

        service.update(USERNAME, PASSWORD, changes);
        Trainee updated = service.update(USERNAME, PASSWORD, changes);

        assertTrue(updated.getUser().isActive());
    }

    // --- changeStatus ---

    @Test
    void shouldDelegateStatusChangeToUserStatusService() {
        Trainee trainee = existingTrainee();
        when(authenticationService.authenticateTrainee(USERNAME, PASSWORD)).thenReturn(trainee);
        service.changeStatus(USERNAME, PASSWORD, false);
        verify(userStatusService).changeStatus(trainee.getUser(), false);
    }

    @Test
    void shouldNotChangeStatusWhenAuthenticationFails() {
        when(authenticationService.authenticateTrainee(USERNAME, "wrong"))
                .thenThrow(new InvalidCredentialsException("Invalid username or password"));
        assertThrows(InvalidCredentialsException.class,
                () -> service.changeStatus(USERNAME, "wrong", false));
        verifyNoInteractions(userStatusService);
    }

    // --- delete ---

    @Test
    void shouldDeleteAuthenticatedTrainee() {
        Trainee trainee = existingTrainee();
        when(authenticationService.authenticateTrainee(USERNAME, PASSWORD)).thenReturn(trainee);

        service.delete(USERNAME, PASSWORD);

        verify(traineeRepository).delete(trainee);
    }

    @Test
    void shouldNotDeleteWhenAuthenticationFails() {
        when(authenticationService.authenticateTrainee(USERNAME, "wrong"))
                .thenThrow(new InvalidCredentialsException("Invalid username or password"));

        assertThrows(InvalidCredentialsException.class, () -> service.delete(USERNAME, "wrong"));
        verifyNoInteractions(traineeRepository);
    }

    // --- updateTrainers ---

    @Test
    void shouldReplaceTrainers() {
        Trainee trainee = existingTrainee();
        trainee.getTrainers().add(newTrainer("Old.Trainer"));
        Trainer john = newTrainer("John.Smith");
        when(authenticationService.authenticateTrainee(USERNAME, PASSWORD)).thenReturn(trainee);
        when(trainerRepository.findByUsernames(Set.of("John.Smith"))).thenReturn(List.of(john));

        service.updateTrainers(USERNAME, PASSWORD, List.of("John.Smith"));

        assertEquals(Set.of(john), trainee.getTrainers());
    }

    @Test
    void shouldFailWhenSomeTrainerDoesNotExist() {
        Trainee trainee = existingTrainee();
        Trainer old = newTrainer("Old.Trainer");
        trainee.getTrainers().add(old);
        when(authenticationService.authenticateTrainee(USERNAME, PASSWORD)).thenReturn(trainee);
        when(trainerRepository.findByUsernames(Set.of("John.Smith", "Ghost.Trainer")))
                .thenReturn(List.of(newTrainer("John.Smith")));

        NoSuchElementException e = assertThrows(NoSuchElementException.class,
                () -> service.updateTrainers(USERNAME, PASSWORD, List.of("John.Smith", "Ghost.Trainer")));

        assertTrue(e.getMessage().contains("Ghost.Trainer"));
        assertEquals(Set.of(old), trainee.getTrainers());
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