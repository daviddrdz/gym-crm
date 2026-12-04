package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.entity.Trainee;
import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.User;
import com.davidrdz.gymcrm.exception.InvalidCredentialsException;
import com.davidrdz.gymcrm.repository.TraineeRepository;
import com.davidrdz.gymcrm.repository.TrainerRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Service
public class TraineeService {
    private static final Logger log = LoggerFactory.getLogger(TraineeService.class);

    private TraineeRepository traineeRepository;
    private TrainerRepository trainerRepository;
    private AuthenticationService authenticationService;
    private UsernameGenerator usernameGenerator;
    private PasswordGenerator passwordGenerator;

    @Autowired
    public void setTraineeRepository(TraineeRepository traineeRepository) {
        this.traineeRepository = traineeRepository;
    }

    @Autowired
    public void setTrainerRepository(TrainerRepository trainerRepository) {
        this.trainerRepository = trainerRepository;
    }

    @Autowired
    public void setAuthenticationService(AuthenticationService authenticationService) {
        this.authenticationService = authenticationService;
    }

    @Autowired
    public void setUsernameGenerator(UsernameGenerator usernameGenerator) {
        this.usernameGenerator = usernameGenerator;
    }

    @Autowired
    public void setPasswordGenerator(PasswordGenerator passwordGenerator) {
        this.passwordGenerator = passwordGenerator;
    }

    public boolean matchCredentials(String username, String password) {
        try {
            authenticationService.authenticateTrainee(username, password);
            return true;
        } catch (InvalidCredentialsException e) {
            return false;
        }
    }

    @Transactional
    public Trainee create(Trainee trainee) {
        validateNew(trainee);
        User user = trainee.getUser();
        user.setUsername(usernameGenerator.generate(user.getFirstName(), user.getLastName()));
        user.setPassword(passwordGenerator.generate());
        user.setActive(true);
        Trainee created = traineeRepository.save(trainee);
        log.info("Trainee profile created for {}", user.getUsername());
        return created;
    }

    @Transactional(readOnly = true)
    public Trainee findByUsername(String username, String password) {
        return authenticationService.authenticateTrainee(username, password);
    }

    @Transactional
    public void changePassword(String username, String oldPassword, String newPassword) {
        Trainee trainee = authenticationService.authenticateTrainee(username, oldPassword);
        Validations.requireText(newPassword, "New password");
        trainee.getUser().setPassword(newPassword);
        log.info("Password changed for trainee {}", username);
    }

    @Transactional
    public Trainee update(String username, String password, Trainee changes) {
        Trainee trainee = authenticationService.authenticateTrainee(username, password);
        validateProfile(changes);
        User user = trainee.getUser();
        user.setFirstName(changes.getUser().getFirstName());
        user.setLastName(changes.getUser().getLastName());
        trainee.setDateOfBirth(changes.getDateOfBirth());
        trainee.setAddress(changes.getAddress());
        log.info("Trainee profile updated for {}", username);
        return trainee;
    }

    @Transactional
    public boolean toggleActive(String username, String password) {
        Trainee trainee = authenticationService.authenticateTrainee(username, password);
        User user = trainee.getUser();
        user.setActive(!user.isActive());
        log.info("Trainee {} is now {}", username, user.isActive() ? "active" : "inactive");
        return user.isActive();
    }

    @Transactional
    public void delete(String username, String password) {
        Trainee trainee = authenticationService.authenticateTrainee(username, password);
        traineeRepository.delete(trainee);
        log.info("Trainee profile deleted for {}", username);
    }

    @Transactional
    public void updateTrainers(String username, String password,
                               Collection<String> trainerUsernames) {
        Trainee trainee = authenticationService.authenticateTrainee(username, password);
        Objects.requireNonNull(trainerUsernames, "Trainer usernames are required");

        Set<String> requested = new HashSet<>(trainerUsernames);
        List<Trainer> found = trainerRepository.findByUsernames(requested);

        Set<String> foundUsernames = found.stream()
                .map(trainer -> trainer.getUser().getUsername())
                .collect(Collectors.toSet());
        Set<String> missing = new TreeSet<>(requested);
        missing.removeAll(foundUsernames);
        if (!missing.isEmpty()) {
            throw new NoSuchElementException("Trainers not found: " + missing);
        }

        trainee.getTrainers().clear();
        trainee.getTrainers().addAll(found);
        log.info("Trainers of trainee {} updated ({} assigned)", username, found.size());
    }

    private void validateProfile(Trainee trainee) {
        Objects.requireNonNull(trainee, "Trainee is required");
        Objects.requireNonNull(trainee.getUser(), "User data is required");
        Validations.requireText(trainee.getUser().getFirstName(), "First name");
        Validations.requireText(trainee.getUser().getLastName(), "Last name");
    }

    private void validateNew(Trainee trainee) {
        validateProfile(trainee);
        if (trainee.getId() != null) {
            throw new IllegalArgumentException("A new trainee must not have an ID");
        }
    }
}