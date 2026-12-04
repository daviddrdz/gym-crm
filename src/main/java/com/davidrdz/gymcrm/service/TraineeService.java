package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.entity.Trainee;
import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.User;
import com.davidrdz.gymcrm.exception.ConflictException;
import com.davidrdz.gymcrm.exception.InvalidCredentialsException;
import com.davidrdz.gymcrm.repository.TraineeRepository;
import com.davidrdz.gymcrm.repository.TrainerRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class TraineeService {
    private static final Logger log = LoggerFactory.getLogger(TraineeService.class);

    private TraineeRepository traineeRepository;
    private TrainerRepository trainerRepository;
    private AuthenticationService authenticationService;
    private UsernameGenerator usernameGenerator;
    private PasswordGenerator passwordGenerator;
    private UserStatusService userStatusService;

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

    @Autowired
    public void setUserStatusService(UserStatusService userStatusService) {
        this.userStatusService = userStatusService;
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
        ensureNotRegisteredAsTrainer(user);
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
        user.setActive(changes.getUser().isActive());
        log.info("Trainee profile updated for {}", username);
        return trainee;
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
        Validations.requireNonNull(trainerUsernames, "Trainer usernames");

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

    @Transactional
    public void changeStatus(String username, String password, boolean active) {
        Trainee trainee = authenticationService.authenticateTrainee(username, password);
        userStatusService.changeStatus(trainee.getUser(), active);
    }

    private void ensureNotRegisteredAsTrainer(User user) {
        if (trainerRepository.existsByFirstNameAndLastName(user.getFirstName(), user.getLastName())) {
            throw new ConflictException("A trainer with the same name is already registered");
        }
    }

    private void validateProfile(Trainee trainee) {
        Validations.requireNonNull(trainee, "Trainee");
        Validations.requireNonNull(trainee.getUser(), "User data");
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