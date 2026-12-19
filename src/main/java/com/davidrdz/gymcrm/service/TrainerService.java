package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.TrainingType;
import com.davidrdz.gymcrm.entity.User;
import com.davidrdz.gymcrm.exception.ConflictException;
import com.davidrdz.gymcrm.exception.ResourceNotFoundException;
import com.davidrdz.gymcrm.exception.ValidationException;
import com.davidrdz.gymcrm.repository.TraineeRepository;
import com.davidrdz.gymcrm.repository.TrainerRepository;
import com.davidrdz.gymcrm.repository.TrainingTypeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TrainerService {
    private static final Logger log = LoggerFactory.getLogger(TrainerService.class);

    private TraineeRepository traineeRepository;
    private TrainerRepository trainerRepository;
    private TrainingTypeRepository trainingTypeRepository;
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
    public void setTrainingTypeRepository(TrainingTypeRepository trainingTypeRepository) {
        this.trainingTypeRepository = trainingTypeRepository;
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
    public Registered<Trainer> create(Trainer trainer) {
        validateNew(trainer);
        ensureNotRegisteredAsTrainee(trainer.getUser());
        trainer.setSpecialization(resolveSpecialization(trainer.getSpecialization()));

        User user = trainer.getUser();
        String rawPassword = passwordGenerator.generate();
        user.setUsername(usernameGenerator.generate(user.getFirstName(), user.getLastName()));
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setActive(true);

        Trainer created = trainerRepository.save(trainer);
        log.info("Trainer profile created for {}", user.getUsername());
        return new Registered<>(created, rawPassword);
    }

    @Transactional(readOnly = true)
    public Trainer findByUsername(String username) {
        return getTrainerWithTrainees(username);
    }

    @Transactional
    public Trainer update(String username, Trainer changes) {
        validateProfile(changes);
        Trainer trainer = getTrainerWithTrainees(username);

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
        Long id = specialization.getId();
        return trainingTypeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Training type not found: " + id));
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
        Validations.requireNonNull(trainer.getSpecialization().getId(), "Specialization");
        if (trainer.getId() != null) {
            throw new ValidationException("A new trainer must not have an ID");
        }
    }

    private Trainer getTrainer(String username) {
        Validations.requireText(username, "Username");
        return trainerRepository.findByUsername(username)
                .orElseThrow(() -> trainerNotFound(username));
    }

    private Trainer getTrainerWithTrainees(String username) {
        Validations.requireText(username, "Username");
        return trainerRepository.findByUsernameWithTrainees(username)
                .orElseThrow(() -> trainerNotFound(username));
    }

    private ResourceNotFoundException trainerNotFound(String username) {
        return new ResourceNotFoundException("Trainer not found: " + username);
    }
}