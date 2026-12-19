package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.entity.User;
import com.davidrdz.gymcrm.exception.InvalidCredentialsException;
import com.davidrdz.gymcrm.exception.TooManyLoginAttemptsException;
import com.davidrdz.gymcrm.repository.UserRepository;
import com.davidrdz.gymcrm.security.JwtService;
import com.davidrdz.gymcrm.security.LoginAttemptService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);

    @Mock private UserRepository userRepository;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private JwtService jwtService;
    @Mock private LoginAttemptService loginAttemptService;

    private AuthenticationService service;

    @BeforeEach
    void setUp() {
        service = new AuthenticationService();
        service.setUserRepository(userRepository);
        service.setPasswordEncoder(encoder);
        service.setAuthenticationManager(authenticationManager);
        service.setJwtService(jwtService);
        service.setLoginAttemptService(loginAttemptService);
    }

    // --- login ---

    @Test
    void shouldReturnTokenWhenCredentialsAreValid() {
        when(jwtService.generateToken("Jane.Doe")).thenReturn("jwt-token");

        assertEquals("jwt-token", service.login("Jane.Doe", "secret12345"));

        ArgumentCaptor<Authentication> captor = ArgumentCaptor.forClass(Authentication.class);
        verify(authenticationManager).authenticate(captor.capture());
        assertEquals("Jane.Doe", captor.getValue().getPrincipal());
        assertEquals("secret12345", captor.getValue().getCredentials());
    }

    @Test
    void shouldRejectWrongCredentialsWithoutIssuingToken() {
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThrows(InvalidCredentialsException.class, () -> service.login("Jane.Doe", "wrong"));
        verifyNoInteractions(jwtService);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectBlankUsername(String username) {
        assertThrows(IllegalArgumentException.class, () -> service.login(username, "secret12345"));
        verifyNoInteractions(authenticationManager, jwtService, loginAttemptService);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectBlankPassword(String password) {
        assertThrows(IllegalArgumentException.class, () -> service.login("Jane.Doe", password));
        verifyNoInteractions(authenticationManager, jwtService, loginAttemptService);
    }

    // --- brute force protection ---

    @Test
    void shouldRecordFailureWhenCredentialsAreWrong() {
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThrows(InvalidCredentialsException.class, () -> service.login("Jane.Doe", "wrong"));

        verify(loginAttemptService).recordFailure("Jane.Doe");
        verify(loginAttemptService, never()).recordSuccess(any());
    }

    @Test
    void shouldClearFailuresAfterSuccessfulLogin() {
        service.login("Jane.Doe", "secret12345");

        verify(loginAttemptService).recordSuccess("Jane.Doe");
        verify(loginAttemptService, never()).recordFailure(any());
    }

    @Test
    void shouldNotCheckCredentialsWhileUserIsBlocked() {
        doThrow(new TooManyLoginAttemptsException(300))
                .when(loginAttemptService).checkNotBlocked("Jane.Doe");

        assertThrows(TooManyLoginAttemptsException.class,
                () -> service.login("Jane.Doe", "secret12345"));

        verifyNoInteractions(authenticationManager, jwtService);
        verify(loginAttemptService, never()).recordFailure(any());
    }

    // --- issueToken ---

    @Test
    void shouldIssueTokenForRegisteredUser() {
        when(jwtService.generateToken("Jane.Doe")).thenReturn("jwt-token");

        assertEquals("jwt-token", service.issueToken("Jane.Doe"));
        verifyNoInteractions(authenticationManager, loginAttemptService);
    }

    // --- changePassword ---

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
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThrows(InvalidCredentialsException.class,
                () -> service.changePassword("Jane.Doe", "wrong", "newPass123"));

        verifyNoInteractions(userRepository);
        verify(loginAttemptService).recordFailure("Jane.Doe");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectBlankNewPassword(String newPassword) {
        assertThrows(IllegalArgumentException.class,
                () -> service.changePassword("Jane.Doe", "secret12345", newPassword));
        verifyNoInteractions(authenticationManager, userRepository, loginAttemptService);
    }

    // --- helpers ---

    private User newUser(String username, String rawPassword) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(encoder.encode(rawPassword));
        return user;
    }
}