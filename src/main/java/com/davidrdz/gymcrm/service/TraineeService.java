package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.entity.Trainee;
import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.User;
import com.davidrdz.gymcrm.exception.ConflictException;
import com.davidrdz.gymcrm.exception.ResourceNotFoundException;
import com.davidrdz.gymcrm.exception.ValidationException;
import com.davidrdz.gymcrm.repository.TraineeRepository;
import com.davidrdz.gymcrm.repository.TrainerRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Service
public class TraineeService {
    private static final Logger log = LoggerFactory.getLogger(TraineeService.class);

    private TraineeRepository traineeRepository;
    private TrainerRepository trainerRepository;
    private UsernameGenerator usernameGenerator;
    private PasswordGenerator passwordGenerator;
    private PasswordEncoder passwordEncoder;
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
    public void setUsernameGenerator(UsernameGenerator usernameGenerator) {
        this.usernameGenerator = usernameGenerator;
    }

    @Autowired
    public void setPasswordGenerator(PasswordGenerator passwordGenerator) {
        this.passwordGenerator = passwordGenerator;
    }

    @Autowired
    public void setPasswordEncoder(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    @Autowired
    public void setUserStatusService(UserStatusService userStatusService) {
        this.userStatusService = userStatusService;
    }

    @Transactional
    public Registered<Trainee> create(Trainee trainee) {
        validateNew(trainee);
        User user = trainee.getUser();
        ensureNotRegisteredAsTrainer(user);
        String rawPassword = passwordGenerator.generate();
        user.setUsername(usernameGenerator.generate(user.getFirstName(), user.getLastName()));
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setActive(true);
        Trainee created = traineeRepository.save(trainee);
        log.info("Trainee profile created for {}", user.getUsername());
        return new Registered<>(created, rawPassword);
    }

    @Transactional(readOnly = true)
    public Trainee findByUsername(String username) {
        return getTraineeWithTrainers(username);
    }

    @Transactional
    public Trainee update(String username, Trainee changes) {
        validateProfile(changes);
        Trainee trainee = getTraineeWithTrainers(username);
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
    public void delete(String username) {
        traineeRepository.delete(getTrainee(username));
        log.info("Trainee profile deleted for {}", username);
    }

    @Transactional
    public List<Trainer> updateTrainers(String username, Collection<String> trainerUsernames) {
        Validations.requireNonNull(trainerUsernames, "Trainer usernames");
        Trainee trainee = getTrainee(username);

        Set<String> requested = new HashSet<>(trainerUsernames);
        List<Trainer> found = trainerRepository.findByUsernames(requested);

        Set<String> foundUsernames = found.stream()
                .map(trainer -> trainer.getUser().getUsername())
                .collect(Collectors.toSet());
        Set<String> missing = new TreeSet<>(requested);
        missing.removeAll(foundUsernames);
        if (!missing.isEmpty()) {
            throw new ResourceNotFoundException("Trainers not found: " + missing);
        }

        trainee.getTrainers().clear();
        trainee.getTrainers().addAll(found);
        log.info("Trainers of trainee {} updated ({} assigned)", username, found.size());
        return found;
    }

    @Transactional
    public void changeStatus(String username, boolean active) {
        userStatusService.changeStatus(getTrainee(username).getUser(), active);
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
            throw new ValidationException("A new trainee must not have an ID");
        }
    }

    private Trainee getTrainee(String username) {
        Validations.requireText(username, "Username");
        return traineeRepository.findByUsername(username)
                .orElseThrow(() -> traineeNotFound(username));
    }

    private Trainee getTraineeWithTrainers(String username) {
        Validations.requireText(username, "Username");
        return traineeRepository.findByUsernameWithTrainers(username)
                .orElseThrow(() -> traineeNotFound(username));
    }

    private ResourceNotFoundException traineeNotFound(String username) {
        return new ResourceNotFoundException("Trainee not found: " + username);
    }
}