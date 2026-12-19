package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.entity.User;
import com.davidrdz.gymcrm.exception.InvalidCredentialsException;
import com.davidrdz.gymcrm.repository.UserRepository;
import com.davidrdz.gymcrm.security.JwtService;
import com.davidrdz.gymcrm.security.LoginAttemptService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthenticationService {
    private static final Logger log = LoggerFactory.getLogger(AuthenticationService.class);

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private AuthenticationManager authenticationManager;
    private JwtService jwtService;
    private LoginAttemptService loginAttemptService;

    @Autowired
    public void setUserRepository(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Autowired
    public void setPasswordEncoder(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    @Autowired
    public void setAuthenticationManager(AuthenticationManager authenticationManager) {
        this.authenticationManager = authenticationManager;
    }

    @Autowired
    public void setJwtService(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Autowired
    public void setLoginAttemptService(LoginAttemptService loginAttemptService) {
        this.loginAttemptService = loginAttemptService;
    }

    public String login(String username, String password) {
        verifyCredentials(username, password);
        log.info("User {} logged in", username);
        return jwtService.generateToken(username);
    }

    public String issueToken(String username) {
        return jwtService.generateToken(username);
    }

    @Transactional
    public void changePassword(String username, String oldPassword, String newPassword) {
        Validations.requireText(newPassword, "New password");
        verifyCredentials(username, oldPassword);
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> invalidCredentials(username));
        user.setPassword(passwordEncoder.encode(newPassword));
        log.info("Password changed for user {}", username);
    }

    private void verifyCredentials(String username, String password) {
        Validations.requireText(username, "Username");
        Validations.requireText(password, "Password");
        loginAttemptService.checkNotBlocked(username);
        try {
            authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(username, password));
        } catch (BadCredentialsException e) {
            loginAttemptService.recordFailure(username);
            throw invalidCredentials(username);
        }
        loginAttemptService.recordSuccess(username);
    }

    private InvalidCredentialsException invalidCredentials(String username) {
        log.warn("Failed authentication attempt for {}", username);
        return new InvalidCredentialsException("Invalid username or password");
    }
}