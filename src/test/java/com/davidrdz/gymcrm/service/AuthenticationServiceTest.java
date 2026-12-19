package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.entity.User;
import com.davidrdz.gymcrm.exception.InvalidCredentialsException;
import com.davidrdz.gymcrm.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);

    @Mock private UserRepository userRepository;

    private AuthenticationService service;

    @BeforeEach
    void setUp() {
        service = new AuthenticationService();
        service.setUserRepository(userRepository);
        service.setPasswordEncoder(encoder);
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
    void shouldStoreHashedNewPasswordWhenOldPasswordMatches() {
        User user = newUser("Jane.Doe", "secret12345");
        when(userRepository.findByUsername("Jane.Doe")).thenReturn(Optional.of(user));

        service.changePassword("Jane.Doe", "secret12345", "newPass123");

        assertNotEquals("newPass123", user.getPassword());
        assertTrue(encoder.matches("newPass123", user.getPassword()));
    }

    @Test
    void shouldNotChangePasswordWhenOldPasswordIsWrong() {
        User user = newUser("Jane.Doe", "secret12345");
        when(userRepository.findByUsername("Jane.Doe")).thenReturn(Optional.of(user));

        assertThrows(InvalidCredentialsException.class,
                () -> service.changePassword("Jane.Doe", "wrong", "newPass123"));

        assertTrue(encoder.matches("secret12345", user.getPassword()));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectBlankNewPassword(String newPassword) {
        assertThrows(IllegalArgumentException.class,
                () -> service.changePassword("Jane.Doe", "secret12345", newPassword));
        verifyNoInteractions(userRepository);
    }

    // --- helpers ---

    private User newUser(String username, String rawPassword) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(encoder.encode(rawPassword));
        return user;
    }
}