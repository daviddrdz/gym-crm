package com.davidrdz.gymcrm.facade;

import com.davidrdz.gymcrm.entity.Trainee;
import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.Training;
import com.davidrdz.gymcrm.entity.TrainingType;
import com.davidrdz.gymcrm.service.AuthenticationService;
import com.davidrdz.gymcrm.service.Registered;
import com.davidrdz.gymcrm.service.TraineeService;
import com.davidrdz.gymcrm.service.TrainerService;
import com.davidrdz.gymcrm.service.TrainingService;
import com.davidrdz.gymcrm.service.TrainingTypeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

@Component
public class GymCrmFacade {
    private static final Logger log = LoggerFactory.getLogger(GymCrmFacade.class);

    private final AuthenticationService authenticationService;
    private final TrainerService trainerService;
    private final TraineeService traineeService;
    private final TrainingService trainingService;
    private final TrainingTypeService trainingTypeService;

    @Autowired
    public GymCrmFacade(AuthenticationService authenticationService, TrainerService trainerService,
                        TraineeService traineeService, TrainingService trainingService,
                        TrainingTypeService trainingTypeService) {
        this.authenticationService = authenticationService;
        this.trainerService = trainerService;
        this.traineeService = traineeService;
        this.trainingService = trainingService;
        this.trainingTypeService = trainingTypeService;
    }

    // --- Users ---

    public void changePassword(String username, String oldPassword, String newPassword) {
        log.debug("Facade: change password of user {}", username);
        authenticationService.changePassword(username, oldPassword, newPassword);
    }

    public String login(String username, String password) {
        log.debug("Facade: login of user {}", username);
        return authenticationService.login(username, password);
    }

    public String issueToken(String username) {
        log.debug("Facade: issue token for user {}", username);
        return authenticationService.issueToken(username);
    }

    // --- Training types ---

    public List<TrainingType> findAllTrainingTypes() {
        log.debug("Facade: find all training types");
        return trainingTypeService.findAll();
    }

    // --- Trainers ---

    public Registered<Trainer> createTrainer(Trainer trainer) {
        log.debug("Facade: create trainer");
        return trainerService.create(trainer);
    }

    public Trainer findTrainerByUsername(String username) {
        log.debug("Facade: find trainer {}", username);
        return trainerService.findByUsername(username);
    }

    public Trainer updateTrainer(String username, Trainer changes) {
        log.debug("Facade: update trainer {}", username);
        return trainerService.update(username, changes);
    }

    public void changeTrainerStatus(String username, boolean active) {
        log.debug("Facade: change status of trainer {} to {}", username, active);
        trainerService.changeStatus(username, active);
    }

    public List<Trainer> findUnassignedTrainers(String traineeUsername) {
        log.debug("Facade: find trainers not assigned to trainee {}", traineeUsername);
        return trainerService.findUnassignedTrainers(traineeUsername);
    }

    // --- Trainees ---

    public Registered<Trainee> createTrainee(Trainee trainee) {
        log.debug("Facade: create trainee");
        return traineeService.create(trainee);
    }

    public Trainee findTraineeByUsername(String username) {
        log.debug("Facade: find trainee {}", username);
        return traineeService.findByUsername(username);
    }

    public Trainee updateTrainee(String username, Trainee changes) {
        log.debug("Facade: update trainee {}", username);
        return traineeService.update(username, changes);
    }

    public void changeTraineeStatus(String username, boolean active) {
        log.debug("Facade: change status of trainee {} to {}", username, active);
        traineeService.changeStatus(username, active);
    }

    public void deleteTrainee(String username) {
        log.debug("Facade: delete trainee {}", username);
        traineeService.delete(username);
    }

    public List<Trainer> updateTraineeTrainers(String username, Collection<String> trainerUsernames) {
        log.debug("Facade: update trainers of trainee {}", username);
        return traineeService.updateTrainers(username, trainerUsernames);
    }

    // --- Trainings ---

    public Training createTraining(String traineeUsername, String trainerUsername, String trainingName,
                                   LocalDate trainingDate, Integer durationMinutes) {
        log.debug("Facade: create training for trainee {}", traineeUsername);
        return trainingService.create(traineeUsername, trainerUsername, trainingName, trainingDate, durationMinutes);
    }

    public List<Training> findTraineeTrainings(String username, LocalDate from, LocalDate to,
                                               String trainerName, String trainingTypeName) {
        log.debug("Facade: find trainings of trainee {}", username);
        return trainingService.findTraineeTrainings(username, from, to, trainerName, trainingTypeName);
    }

    public List<Training> findTrainerTrainings(String username, LocalDate from, LocalDate to,
                                               String traineeName) {
        log.debug("Facade: find trainings of trainer {}", username);
        return trainingService.findTrainerTrainings(username, from, to, traineeName);
    }
}