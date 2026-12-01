package com.davidrdz.gymcrm.facade;

import com.davidrdz.gymcrm.model.Trainee;
import com.davidrdz.gymcrm.model.Trainer;
import com.davidrdz.gymcrm.model.Training;
import com.davidrdz.gymcrm.model.TrainingType;
import com.davidrdz.gymcrm.service.TraineeService;
import com.davidrdz.gymcrm.service.TrainerService;
import com.davidrdz.gymcrm.service.TrainingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Component
public class GymCrmFacade {
    private static final Logger log = LoggerFactory.getLogger(GymCrmFacade.class);

    private final TrainerService trainerService;
    private final TraineeService traineeService;
    private final TrainingService trainingService;

    @Autowired
    public GymCrmFacade(TrainerService trainerService, TraineeService traineeService, TrainingService trainingService) {
        this.trainerService = trainerService;
        this.traineeService = traineeService;
        this.trainingService = trainingService;
    }

    // --- Trainers ---

    public Trainer createTrainer(Trainer trainer) {
        log.debug("Facade: create trainer");
        return trainerService.create(trainer);
    }

    public Trainer updateTrainer(Trainer trainer) {
        log.debug("Facade: update trainer");
        return trainerService.update(trainer);
    }

    public Optional<Trainer> findTrainer(Long id) {
        log.debug("Facade: find trainer {}", id);
        return trainerService.findById(id);
    }

    public List<Trainer> findAllTrainers() {
        log.debug("Facade: find all trainers");
        return trainerService.findAll();
    }

    // --- Trainees ---

    public Trainee createTrainee(Trainee trainee) {
        log.debug("Facade: create trainee");
        return traineeService.create(trainee);
    }

    public Trainee updateTrainee(Trainee trainee) {
        log.debug("Facade: update trainee");
        return traineeService.update(trainee);
    }

    public Optional<Trainee> findTrainee(Long id) {
        log.debug("Facade: find trainee {}", id);
        return traineeService.findById(id);
    }

    public List<Trainee> findAllTrainees() {
        log.debug("Facade: find all trainees");
        return traineeService.findAll();
    }

    public boolean deleteTrainee(Long id) {
        log.debug("Facade: delete trainee {}", id);
        return traineeService.delete(id);
    }

    // --- Training ---

    public Training createTraining(Long traineeId, Long trainerId, String name, TrainingType type, LocalDate date, Duration duration) {
        log.debug("Facade: create training");
        return trainingService.create(traineeId, trainerId, name, type, date, duration);
    }

    public Optional<Training> findTraining(Long id) {
        log.debug("Facade: find training {}", id);
        return trainingService.findById(id);
    }

    public List<Training> findAllTrainings() {
        log.debug("Facade: find all trainings");
        return trainingService.findAll();
    }
}
