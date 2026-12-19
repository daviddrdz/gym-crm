package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.entity.User;
import com.davidrdz.gymcrm.exception.InvalidCredentialsException;
import com.davidrdz.gymcrm.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthenticationService {
    private static final Logger log = LoggerFactory.getLogger(AuthenticationService.class);

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;

    @Autowired
    public void setUserRepository(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Autowired
    public void setPasswordEncoder(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public User authenticate(String username, String password) {
        Validations.requireText(username, "Username");
        Validations.requireText(password, "Password");
        return userRepository.findByUsername(username)
                .filter(user -> passwordEncoder.matches(password, user.getPassword()))
                .orElseThrow(() -> invalidCredentials(username));
    }

    @Transactional
    public void changePassword(String username, String oldPassword, String newPassword) {
        Validations.requireText(newPassword, "New password");
        User user = authenticate(username, oldPassword);
        user.setPassword(passwordEncoder.encode(newPassword));
        log.info("Password changed for user {}", username);
    }

    private InvalidCredentialsException invalidCredentials(String username) {
        log.warn("Failed authentication attempt for {}", username);
        return new InvalidCredentialsException("Invalid username or password");
    }
}