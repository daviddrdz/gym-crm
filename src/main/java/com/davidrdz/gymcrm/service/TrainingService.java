package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.entity.Trainee;
import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.Training;
import com.davidrdz.gymcrm.entity.TrainingType;
import com.davidrdz.gymcrm.repository.TrainerRepository;
import com.davidrdz.gymcrm.repository.TrainingRepository;
import com.davidrdz.gymcrm.repository.TrainingTypeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

@Service
public class TrainingService {
    private static final Logger log = LoggerFactory.getLogger(TrainingService.class);

    private TrainingRepository trainingRepository;
    private TrainerRepository trainerRepository;
    private TrainingTypeRepository trainingTypeRepository;
    private AuthenticationService authenticationService;

    @Autowired
    public void setTrainingRepository(TrainingRepository trainingRepository) {
        this.trainingRepository = trainingRepository;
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

    @Transactional
    public Training create(String traineeUsername, String traineePassword, String trainerUsername,
                           String trainingName, String trainingTypeName,
                           LocalDate trainingDate, Integer durationMinutes) {
        Trainee trainee = authenticationService.authenticateTrainee(traineeUsername, traineePassword);
        Validations.requireText(trainerUsername, "Trainer username");
        Validations.requireText(trainingName, "Training name");
        Validations.requireText(trainingTypeName, "Training type");
        Objects.requireNonNull(trainingDate, "Training date is required");
        Objects.requireNonNull(durationMinutes, "Training duration is required");
        if (durationMinutes <= 0) {
            throw new IllegalArgumentException("Training duration must be positive");
        }

        Trainer trainer = trainerRepository.findByUsername(trainerUsername)
                .orElseThrow(() -> new NoSuchElementException("Trainer not found: " + trainerUsername));
        TrainingType type = trainingTypeRepository.findByName(trainingTypeName)
                .orElseThrow(() -> new NoSuchElementException("Training type not found: " + trainingTypeName));

        Training training = new Training();
        training.setTrainee(trainee);
        training.setTrainer(trainer);
        training.setTrainingType(type);
        training.setTrainingName(trainingName);
        training.setTrainingDate(trainingDate);
        training.setTrainingDuration(durationMinutes);

        Training created = trainingRepository.save(training);
        log.info("Training '{}' created for trainee {} with trainer {}",
                trainingName, traineeUsername, trainerUsername);
        return created;
    }

    @Transactional(readOnly = true)
    public List<Training> findTraineeTrainings(String username, String password,
                                               LocalDate from, LocalDate to,
                                               String trainerName, String trainingTypeName) {
        authenticationService.authenticateTrainee(username, password);
        validateDateRange(from, to);
        return trainingRepository.findByTrainee(username, from, to,
                blankToNull(trainerName), blankToNull(trainingTypeName));
    }

    @Transactional(readOnly = true)
    public List<Training> findTrainerTrainings(String username, String password,
                                               LocalDate from, LocalDate to, String traineeName) {
        authenticationService.authenticateTrainer(username, password);
        validateDateRange(from, to);
        return trainingRepository.findByTrainer(username, from, to, blankToNull(traineeName));
    }

    private static void validateDateRange(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException("'from' date must not be after 'to' date");
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}