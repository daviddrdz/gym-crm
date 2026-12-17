package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.entity.Trainee;
import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.Training;
import com.davidrdz.gymcrm.exception.ValidationException;
import com.davidrdz.gymcrm.repository.TrainingRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class TrainingService {
    private static final Logger log = LoggerFactory.getLogger(TrainingService.class);

    private TrainingRepository trainingRepository;
    private TraineeService traineeService;
    private TrainerService trainerService;
    private Counter trainingsCreatedCounter;

    @Autowired
    public void setTrainingRepository(TrainingRepository trainingRepository) {
        this.trainingRepository = trainingRepository;
    }

    @Autowired
    public void setTraineeService(TraineeService traineeService) {
        this.traineeService = traineeService;
    }

    @Autowired
    public void setTrainerService(TrainerService trainerService) {
        this.trainerService = trainerService;
    }

    @Autowired
    public void setMeterRegistry(MeterRegistry meterRegistry) {
        this.trainingsCreatedCounter = Counter.builder("gymcrm.trainings.created")
                .description("Number of trainings created")
                .register(meterRegistry);
    }

    @Transactional
    public Training create(String traineeUsername, String trainerUsername,
                           String trainingName, LocalDate trainingDate, Integer durationMinutes) {
        Validations.requireText(traineeUsername, "Trainee username");
        Validations.requireText(trainerUsername, "Trainer username");
        Validations.requireText(trainingName, "Training name");
        Validations.requireNonNull(trainingDate, "Training date");
        Validations.requireNonNull(durationMinutes, "Training duration");
        if (durationMinutes <= 0) {
            throw new ValidationException("Training duration must be positive");
        }

        Trainee trainee = traineeService.findByUsername(traineeUsername);
        Trainer trainer = trainerService.findByUsername(trainerUsername);

        Training training = new Training();
        training.setTrainee(trainee);
        training.setTrainer(trainer);
        training.setTrainingType(trainer.getSpecialization());
        training.setTrainingName(trainingName);
        training.setTrainingDate(trainingDate);
        training.setTrainingDuration(durationMinutes);

        Training created = trainingRepository.save(training);
        trainingsCreatedCounter.increment();
        log.info("Training '{}' created for trainee {} with trainer {}",
                trainingName, traineeUsername, trainerUsername);
        return created;
    }

    @Transactional(readOnly = true)
    public List<Training> findTraineeTrainings(String username, LocalDate from, LocalDate to,
                                               String trainerName, String trainingTypeName) {
        validateDateRange(from, to);
        traineeService.findByUsername(username);
        return trainingRepository.findByTrainee(username, from, to,
                blankToNull(trainerName), blankToNull(trainingTypeName));
    }

    @Transactional(readOnly = true)
    public List<Training> findTrainerTrainings(String username, LocalDate from, LocalDate to,
                                               String traineeName) {
        validateDateRange(from, to);
        trainerService.findByUsername(username);
        return trainingRepository.findByTrainer(username, from, to, blankToNull(traineeName));
    }

    private static void validateDateRange(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new ValidationException("'from' date must not be after 'to' date");
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}