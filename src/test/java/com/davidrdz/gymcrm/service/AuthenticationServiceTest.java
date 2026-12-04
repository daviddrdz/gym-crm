package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.entity.Trainee;
import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.User;
import com.davidrdz.gymcrm.exception.InvalidCredentialsException;
import com.davidrdz.gymcrm.repository.TraineeRepository;
import com.davidrdz.gymcrm.repository.TrainerRepository;
import com.davidrdz.gymcrm.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {
    @Mock private UserRepository userRepository;
    @Mock private TraineeRepository traineeRepository;
    @Mock private TrainerRepository trainerRepository;

    private AuthenticationService service;

    @BeforeEach
    void setUp() {
        service = new AuthenticationService();
        service.setUserRepository(userRepository);
        service.setTraineeRepository(traineeRepository);
        service.setTrainerRepository(trainerRepository);
    }

    // --- any user ---

    @Test
    void shouldAuthenticateUserWithCorrectCredentials() {
        User user = newUser("Jane.Doe", "secret12345");
        when(userRepository.findByUsername("Jane.Doe")).thenReturn(Optional.of(user));
        assertSame(user, service.authenticate("Jane.Doe", "secret12345"));
    }

    @Test
    void shouldRejectUserWithWrongPassword() {
        when(userRepository.findByUsername("Jane.Doe"))
                .thenReturn(Optional.of(newUser("Jane.Doe", "secret12345")));
        assertThrows(InvalidCredentialsException.class,
                () -> service.authenticate("Jane.Doe", "wrong"));
    }

    @Test
    void shouldRejectUnknownUser() {
        when(userRepository.findByUsername("Nobody.Test")).thenReturn(Optional.empty());
        assertThrows(InvalidCredentialsException.class,
                () -> service.authenticate("Nobody.Test", "secret12345"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectBlankUsername(String username) {
        assertThrows(IllegalArgumentException.class,
                () -> service.authenticate(username, "secret12345"));
        verifyNoInteractions(userRepository);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectBlankPassword(String password) {
        assertThrows(IllegalArgumentException.class,
                () -> service.authenticate("Jane.Doe", password));
        verifyNoInteractions(userRepository);
    }

    @Test
    void shouldChangePasswordWhenOldPasswordMatches() {
        User user = newUser("Jane.Doe", "secret12345");
        when(userRepository.findByUsername("Jane.Doe")).thenReturn(Optional.of(user));
        service.changePassword("Jane.Doe", "secret12345", "newPass123");
        assertEquals("newPass123", user.getPassword());
    }

    @Test
    void shouldNotChangePasswordWhenOldPasswordIsWrong() {
        User user = newUser("Jane.Doe", "secret12345");
        when(userRepository.findByUsername("Jane.Doe")).thenReturn(Optional.of(user));
        assertThrows(InvalidCredentialsException.class,
                () -> service.changePassword("Jane.Doe", "wrong", "newPass123"));
        assertEquals("secret12345", user.getPassword());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectBlankNewPassword(String newPassword) {
        assertThrows(IllegalArgumentException.class,
                () -> service.changePassword("Jane.Doe", "secret12345", newPassword));
        verifyNoInteractions(userRepository);
    }

    // --- trainee ---

    @Test
    void shouldAuthenticateTraineeWithCorrectCredentials() {
        Trainee trainee = newTrainee("Jane.Doe", "secret12345");
        when(traineeRepository.findByUsername("Jane.Doe")).thenReturn(Optional.of(trainee));
        assertSame(trainee, service.authenticateTrainee("Jane.Doe", "secret12345"));
    }

    @Test
    void shouldRejectTraineeWithWrongPassword() {
        when(traineeRepository.findByUsername("Jane.Doe"))
                .thenReturn(Optional.of(newTrainee("Jane.Doe", "secret12345")));
        assertThrows(InvalidCredentialsException.class,
                () -> service.authenticateTrainee("Jane.Doe", "wrong"));
    }

    @Test
    void shouldRejectUnknownTrainee() {
        when(traineeRepository.findByUsername("Nobody.Test")).thenReturn(Optional.empty());
        assertThrows(InvalidCredentialsException.class,
                () -> service.authenticateTrainee("Nobody.Test", "secret12345"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectBlankTraineeUsername(String username) {
        assertThrows(IllegalArgumentException.class,
                () -> service.authenticateTrainee(username, "secret12345"));
        verifyNoInteractions(traineeRepository);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectBlankTraineePassword(String password) {
        assertThrows(IllegalArgumentException.class,
                () -> service.authenticateTrainee("Jane.Doe", password));
        verifyNoInteractions(traineeRepository);
    }

    // --- trainer ---

    @Test
    void shouldAuthenticateTrainerWithCorrectCredentials() {
        Trainer trainer = newTrainer("John.Smith", "secret12345");
        when(trainerRepository.findByUsername("John.Smith")).thenReturn(Optional.of(trainer));
        assertSame(trainer, service.authenticateTrainer("John.Smith", "secret12345"));
    }

    @Test
    void shouldRejectTrainerWithWrongPassword() {
        when(trainerRepository.findByUsername("John.Smith"))
                .thenReturn(Optional.of(newTrainer("John.Smith", "secret12345")));
        assertThrows(InvalidCredentialsException.class,
                () -> service.authenticateTrainer("John.Smith", "wrong"));
    }

    @Test
    void shouldRejectUnknownTrainer() {
        when(trainerRepository.findByUsername("Nobody.Test")).thenReturn(Optional.empty());
        assertThrows(InvalidCredentialsException.class,
                () -> service.authenticateTrainer("Nobody.Test", "secret12345"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectBlankTrainerUsername(String username) {
        assertThrows(IllegalArgumentException.class,
                () -> service.authenticateTrainer(username, "secret12345"));
        verifyNoInteractions(trainerRepository);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectBlankTrainerPassword(String password) {
        assertThrows(IllegalArgumentException.class,
                () -> service.authenticateTrainer("John.Smith", password));
        verifyNoInteractions(trainerRepository);
    }

    // --- helpers ---

    private Trainee newTrainee(String username, String password) {
        Trainee trainee = new Trainee();
        trainee.setUser(newUser(username, password));
        return trainee;
    }

    private Trainer newTrainer(String username, String password) {
        Trainer trainer = new Trainer();
        trainer.setUser(newUser(username, password));
        return trainer;
    }

    private User newUser(String username, String password) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(password);
        return user;
    }
}