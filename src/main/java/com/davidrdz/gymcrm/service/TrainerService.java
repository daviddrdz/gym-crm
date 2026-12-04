package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.TrainingType;
import com.davidrdz.gymcrm.entity.User;
import com.davidrdz.gymcrm.exception.InvalidCredentialsException;
import com.davidrdz.gymcrm.repository.TrainerRepository;
import com.davidrdz.gymcrm.repository.TrainingTypeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

@Service
public class TrainerService {
    private static final Logger log = LoggerFactory.getLogger(TrainerService.class);

    private TrainerRepository trainerRepository;
    private TrainingTypeRepository trainingTypeRepository;
    private AuthenticationService authenticationService;
    private UsernameGenerator usernameGenerator;
    private PasswordGenerator passwordGenerator;

    @Autowired
    public void setTrainerRepository(TrainerRepository trainerRepository) {
        this.trainerRepository = trainerRepository;
    }

    @Autowired
    public void setTrainingTypeRepository(TrainingTypeRepository trainingTypeRepository) {
        this.trainingTypeRepository = trainingTypeRepository;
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

    @Transactional
    public Trainer create(Trainer trainer) {
        validateNew(trainer);
        trainer.setSpecialization(resolveSpecialization(trainer.getSpecialization()));

        User user = trainer.getUser();
        user.setUsername(usernameGenerator.generate(user.getFirstName(), user.getLastName()));
        user.setPassword(passwordGenerator.generate());
        user.setActive(true);

        Trainer created = trainerRepository.save(trainer);
        log.info("Trainer profile created for {}", user.getUsername());
        return created;
    }

    public boolean matchCredentials(String username, String password) {
        try {
            authenticationService.authenticateTrainer(username, password);
            return true;
        } catch (InvalidCredentialsException e) {
            return false;
        }
    }

    @Transactional(readOnly = true)
    public Trainer findByUsername(String username, String password) {
        return authenticationService.authenticateTrainer(username, password);
    }

    @Transactional
    public void changePassword(String username, String oldPassword, String newPassword) {
        Trainer trainer = authenticationService.authenticateTrainer(username, oldPassword);
        Validations.requireText(newPassword, "New password");
        trainer.getUser().setPassword(newPassword);
        log.info("Password changed for trainer {}", username);
    }

    @Transactional
    public Trainer update(String username, String password, Trainer changes) {
        Trainer trainer = authenticationService.authenticateTrainer(username, password);
        validateProfile(changes);
        TrainingType specialization = resolveSpecialization(changes.getSpecialization());

        User user = trainer.getUser();
        user.setFirstName(changes.getUser().getFirstName());
        user.setLastName(changes.getUser().getLastName());
        trainer.setSpecialization(specialization);

        log.info("Trainer profile updated for {}", username);
        return trainer;
    }

    @Transactional
    public boolean toggleActive(String username, String password) {
        Trainer trainer = authenticationService.authenticateTrainer(username, password);
        User user = trainer.getUser();
        user.setActive(!user.isActive());

        log.info("Trainer {} is now {}", username, user.isActive() ? "active" : "inactive");
        return user.isActive();
    }

    @Transactional(readOnly = true)
    public List<Trainer> findUnassignedTrainers(String traineeUsername, String traineePassword) {
        authenticationService.authenticateTrainee(traineeUsername, traineePassword);
        return trainerRepository.findNotAssignedToTrainee(traineeUsername);
    }

    private TrainingType resolveSpecialization(TrainingType specialization) {
        String name = specialization.getTrainingTypeName();
        return trainingTypeRepository.findByName(name)
                .orElseThrow(() -> new NoSuchElementException("Training type not found: " + name));
    }

    private void validateProfile(Trainer trainer) {
        Objects.requireNonNull(trainer, "Trainer is required");
        Objects.requireNonNull(trainer.getUser(), "User data is required");
        Validations.requireText(trainer.getUser().getFirstName(), "First name");
        Validations.requireText(trainer.getUser().getLastName(), "Last name");
        Objects.requireNonNull(trainer.getSpecialization(), "Specialization is required");
        Validations.requireText(trainer.getSpecialization().getTrainingTypeName(), "Specialization");
    }

    private void validateNew(Trainer trainer) {
        validateProfile(trainer);
        if (trainer.getId() != null) {
            throw new IllegalArgumentException("A new trainer must not have an ID");
        }
    }
}