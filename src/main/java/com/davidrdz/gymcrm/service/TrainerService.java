package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.TrainingType;
import com.davidrdz.gymcrm.entity.User;
import com.davidrdz.gymcrm.exception.ConflictException;
import com.davidrdz.gymcrm.exception.InvalidCredentialsException;
import com.davidrdz.gymcrm.exception.ResourceNotFoundException;
import com.davidrdz.gymcrm.repository.TraineeRepository;
import com.davidrdz.gymcrm.repository.TrainerRepository;
import com.davidrdz.gymcrm.repository.TrainingTypeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TrainerService {
    private static final Logger log = LoggerFactory.getLogger(TrainerService.class);

    private TraineeRepository traineeRepository;
    private TrainerRepository trainerRepository;
    private TrainingTypeRepository trainingTypeRepository;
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

    @Autowired
    public void setUserStatusService(UserStatusService userStatusService) {
        this.userStatusService = userStatusService;
    }

    @Transactional
    public Trainer create(Trainer trainer) {
        validateNew(trainer);
        ensureNotRegisteredAsTrainee(trainer.getUser());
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
    public Trainer findByUsername(String username) {
        return getTrainer(username);
    }

    @Transactional
    public Trainer update(String username, Trainer changes) {
        validateProfile(changes);
        Trainer trainer = getTrainer(username);

        User user = trainer.getUser();
        user.setFirstName(changes.getUser().getFirstName());
        user.setLastName(changes.getUser().getLastName());
        user.setActive(changes.getUser().isActive());

        log.info("Trainer profile updated for {}", username);
        return trainer;
    }

    @Transactional(readOnly = true)
    public List<Trainer> findUnassignedTrainers(String traineeUsername) {
        Validations.requireText(traineeUsername, "Trainee username");
        if (traineeRepository.findByUsername(traineeUsername).isEmpty()) {
            throw new ResourceNotFoundException("Trainee not found: " + traineeUsername);
        }
        return trainerRepository.findActiveNotAssignedToTrainee(traineeUsername);
    }

    @Transactional
    public void changeStatus(String username, boolean active) {
        userStatusService.changeStatus(getTrainer(username).getUser(), active);
    }

    private void ensureNotRegisteredAsTrainee(User user) {
        if (traineeRepository.existsByFirstNameAndLastName(user.getFirstName(), user.getLastName())) {
            throw new ConflictException("A trainee with the same name is already registered");
        }
    }

    private TrainingType resolveSpecialization(TrainingType specialization) {
        String name = specialization.getTrainingTypeName();
        return trainingTypeRepository.findByName(name)
                .orElseThrow(() -> new ResourceNotFoundException("Training type not found: " + name));
    }

    private void validateProfile(Trainer trainer) {
        Validations.requireNonNull(trainer, "Trainer");
        Validations.requireNonNull(trainer.getUser(), "User data");
        Validations.requireText(trainer.getUser().getFirstName(), "First name");
        Validations.requireText(trainer.getUser().getLastName(), "Last name");
    }

    private void validateNew(Trainer trainer) {
        validateProfile(trainer);
        Validations.requireNonNull(trainer.getSpecialization(), "Specialization");
        Validations.requireText(trainer.getSpecialization().getTrainingTypeName(), "Specialization");
        if (trainer.getId() != null) {
            throw new IllegalArgumentException("A new trainer must not have an ID");
        }
    }

    private Trainer getTrainer(String username) {
        Validations.requireText(username, "Username");
        return trainerRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Trainer not found: " + username));
    }
}