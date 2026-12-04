package com.davidrdz.gymcrm.facade;

import com.davidrdz.gymcrm.entity.Trainee;
import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.Training;
import com.davidrdz.gymcrm.entity.TrainingType;
import com.davidrdz.gymcrm.service.TraineeService;
import com.davidrdz.gymcrm.service.TrainerService;
import com.davidrdz.gymcrm.service.TrainingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;
import java.util.Collection;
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

    public boolean matchTrainerCredentials(String username, String password) {
        log.debug("Facade: match credentials of trainer {}", username);
        return trainerService.matchCredentials(username, password);
    }

    public Trainer findTrainerByUsername(String username, String password) {
        log.debug("Facade: find trainer {}", username);
        return trainerService.findByUsername(username, password);
    }

    public void changeTrainerPassword(String username, String oldPassword, String newPassword) {
        log.debug("Facade: change password of trainer {}", username);
        trainerService.changePassword(username, oldPassword, newPassword);
    }

    public Trainer updateTrainer(String username, String password, Trainer changes) {
        log.debug("Facade: update trainer {}", username);
        return trainerService.update(username, password, changes);
    }

    public boolean toggleTrainerActive(String username, String password) {
        log.debug("Facade: toggle active status of trainer {}", username);
        return trainerService.toggleActive(username, password);
    }

    public List<Trainer> findUnassignedTrainers(String traineeUsername, String traineePassword) {
        log.debug("Facade: find trainers not assigned to trainee {}", traineeUsername);
        return trainerService.findUnassignedTrainers(traineeUsername, traineePassword);
    }

    // --- Trainees ---

    public Trainee createTrainee(Trainee trainee) {
        log.debug("Facade: create trainee");
        return traineeService.create(trainee);
    }

    public boolean matchTraineeCredentials(String username, String password) {
        log.debug("Facade: match credentials of trainee {}", username);
        return traineeService.matchCredentials(username, password);
    }

    public Trainee findTraineeByUsername(String username, String password) {
        log.debug("Facade: find trainee {}", username);
        return traineeService.findByUsername(username, password);
    }

    public void changeTraineePassword(String username, String oldPassword, String newPassword) {
        log.debug("Facade: change password of trainee {}", username);
        traineeService.changePassword(username, oldPassword, newPassword);
    }

    public Trainee updateTrainee(String username, String password, Trainee changes) {
        log.debug("Facade: update trainee {}", username);
        return traineeService.update(username, password, changes);
    }

    public boolean toggleTraineeActive(String username, String password) {
        log.debug("Facade: toggle active status of trainee {}", username);
        return traineeService.toggleActive(username, password);
    }

    public void deleteTrainee(String username, String password) {
        log.debug("Facade: delete trainee {}", username);
        traineeService.delete(username, password);
    }

    public void updateTraineeTrainers(String username, String password,
                                      Collection<String> trainerUsernames) {
        log.debug("Facade: update trainers of trainee {}", username);
        traineeService.updateTrainers(username, password, trainerUsernames);
    }


    // --- Trainings ---

    public Training createTraining(String traineeUsername, String traineePassword, String trainerUsername,
                                   String trainingName, String trainingTypeName,
                                   LocalDate trainingDate, Integer durationMinutes) {
        log.debug("Facade: create training for trainee {}", traineeUsername);
        return trainingService.create(traineeUsername, traineePassword, trainerUsername,
                trainingName, trainingTypeName, trainingDate, durationMinutes);
    }

    public List<Training> findTraineeTrainings(String username, String password,
                                               LocalDate from, LocalDate to,
                                               String trainerName, String trainingTypeName) {
        log.debug("Facade: find trainings of trainee {}", username);
        return trainingService.findTraineeTrainings(username, password, from, to, trainerName, trainingTypeName);
    }

    public List<Training> findTrainerTrainings(String username, String password,
                                               LocalDate from, LocalDate to, String traineeName) {
        log.debug("Facade: find trainings of trainer {}", username);
        return trainingService.findTrainerTrainings(username, password, from, to, traineeName);
    }
}