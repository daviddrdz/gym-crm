package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.dao.TraineeDao;
import com.davidrdz.gymcrm.dao.TrainerDao;
import com.davidrdz.gymcrm.dao.TrainingDao;
import com.davidrdz.gymcrm.model.Training;
import com.davidrdz.gymcrm.model.TrainingType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;

@Service
public class TrainingService {
    private static final Logger log = LoggerFactory.getLogger(TrainingService.class);
    private TrainingDao trainingDao;
    private TrainerDao trainerDao;
    private TraineeDao traineeDao;

    @Autowired
    public void setTrainingDao(TrainingDao trainingDao) {
        this.trainingDao = trainingDao;
    }

    @Autowired
    public void setTrainerDao(TrainerDao trainerDao) {
        this.trainerDao = trainerDao;
    }

    @Autowired
    public void setTraineeDao(TraineeDao traineeDao) {
        this.traineeDao = traineeDao;
    }

    public Training create(Long traineeId, Long trainerId, String name,
                          TrainingType type, LocalDate date, Duration duration) {
        Objects.requireNonNull(traineeId, "Trainee ID is required");
        Objects.requireNonNull(trainerId, "Trainer ID is required");
        Validations.requireText(name, "Training name");
        Objects.requireNonNull(type, "Training type is required");
        Objects.requireNonNull(date, "Training date is required");
        Objects.requireNonNull(duration, "Duration is required");

        if (duration.isNegative() || duration.isZero()) {
            throw new IllegalArgumentException("Duration must be positive");
        }
        if (trainerDao.findById(trainerId).isEmpty()) {
            throw new  NoSuchElementException("Trainer with id " + trainerId + " does not exist");
        }
        if (traineeDao.findById(traineeId).isEmpty()) {
            throw new  NoSuchElementException("Trainee with id " + traineeId + " does not exist");
        }

        Training training = new Training();
        training.setTraineeId(traineeId);
        training.setTrainerId(trainerId);
        training.setTrainingName(name);
        training.setTrainingType(type);
        training.setTrainingDate(date);
        training.setTrainingDuration(duration);

        Training created = trainingDao.create(training);
        log.info("Training with id {} created", created.getId());
        return created;
    }

    public Optional<Training> findById(Long id) {
        Objects.requireNonNull(id, "ID is required");
        return trainingDao.findById(id);
    }

    public List<Training> findAll() {
        return trainingDao.findAll();
    }
}
