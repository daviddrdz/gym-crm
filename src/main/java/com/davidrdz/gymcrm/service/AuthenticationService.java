package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.entity.Trainee;
import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.User;
import com.davidrdz.gymcrm.exception.InvalidCredentialsException;
import com.davidrdz.gymcrm.repository.TraineeRepository;
import com.davidrdz.gymcrm.repository.TrainerRepository;
import com.davidrdz.gymcrm.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthenticationService {
    private static final Logger log = LoggerFactory.getLogger(AuthenticationService.class);

    private TraineeRepository traineeRepository;
    private TrainerRepository trainerRepository;
    private UserRepository userRepository;

    @Autowired
    public void setTraineeRepository(TraineeRepository traineeRepository) {
        this.traineeRepository = traineeRepository;
    }

    @Autowired
    public void setTrainerRepository(TrainerRepository trainerRepository) {
        this.trainerRepository = trainerRepository;
    }

    @Autowired
    public void setUserRepository(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public Trainee authenticateTrainee(String username, String password) {
        Validations.requireText(username, "Username");
        Validations.requireText(password, "Password");
        return traineeRepository.findByUsername(username)
                .filter(t -> t.getUser().getPassword().equals(password))
                .orElseThrow(() -> invalidCredentials("trainee", username));
    }

    @Transactional(readOnly = true)
    public Trainer authenticateTrainer(String username, String password) {
        Validations.requireText(username, "Username");
        Validations.requireText(password, "Password");
        return trainerRepository.findByUsername(username)
                .filter(t -> t.getUser().getPassword().equals(password))
                .orElseThrow(() -> invalidCredentials("trainer", username));
    }

    @Transactional(readOnly = true)
    public User authenticate(String username, String password) {
        Validations.requireText(username, "Username");
        Validations.requireText(password, "Password");
        return userRepository.findByUsername(username)
                .filter(user -> user.getPassword().equals(password))
                .orElseThrow(() -> invalidCredentials("user", username));
    }

    @Transactional
    public void changePassword(String username, String oldPassword, String newPassword) {
        Validations.requireText(newPassword, "New password");
        User user = authenticate(username, oldPassword);
        user.setPassword(newPassword);
        log.info("Password changed for user {}", username);
    }

    private InvalidCredentialsException invalidCredentials(String role, String username) {
        log.warn("Failed authentication attempt for {} {}", role, username);
        return new InvalidCredentialsException("Invalid username or password");
    }
}
