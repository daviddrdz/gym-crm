package com.davidrdz.gymcrm.repository;

import com.davidrdz.gymcrm.entity.Trainee;
import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.Training;
import com.davidrdz.gymcrm.entity.TrainingType;
import com.davidrdz.gymcrm.entity.User;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
public class TrainingRepositoryTest {
    @Autowired private SessionFactory sessionFactory;
    @Autowired private TrainingRepository repository;
    @Autowired private TraineeRepository traineeRepository;
    @Autowired private TrainerRepository trainerRepository;
    @Autowired private TrainingTypeRepository trainingTypeRepository;

    @BeforeEach
    void setUp() {
        Trainee jane = saveTrainee("Jane", "Doe");
        Trainee mike = saveTrainee("Mike", "Ross");
        Trainer john = saveTrainer("John", "Smith", "Fitness");
        Trainer anna = saveTrainer("Anna", "Lee", "Yoga");

        saveTraining(jane, john, "Morning Run", LocalDate.of(2026, 1, 10), "Fitness");
        saveTraining(jane, anna, "Evening Yoga", LocalDate.of(2026, 2, 15), "Yoga");
        saveTraining(jane, john, "Spring Workout", LocalDate.of(2026, 3, 20), "Fitness");
        saveTraining(mike, john, "Mike Session", LocalDate.of(2026, 1, 12), "Fitness");
        flushAndClear();
    }

    // --- findByTrainee ---

    @Test
    void shouldReturnAllTraineeTrainingsWhenNoFilters() {
        List<Training> result = repository.findByTrainee("Jane.Doe", null, null, null, null);
        assertEquals(List.of("Morning Run", "Evening Yoga", "Spring Workout"), names(result));
    }

    @Test
    void shouldFilterTraineeTrainingsByFromDate() {
        List<Training> result = repository.findByTrainee(
                "Jane.Doe", LocalDate.of(2026, 2, 1), null, null, null);
        assertEquals(List.of("Evening Yoga", "Spring Workout"), names(result));
    }

    @Test
    void shouldFilterTraineeTrainingsByToDate() {
        List<Training> result = repository.findByTrainee(
                "Jane.Doe", null, LocalDate.of(2026, 2, 1), null, null);
        assertEquals(List.of("Morning Run"), names(result));
    }

    @Test
    void shouldIncludeBoundaryDatesForTrainee() {
        List<Training> result = repository.findByTrainee(
                "Jane.Doe", LocalDate.of(2026, 1, 10), LocalDate.of(2026, 2, 15), null, null);
        assertEquals(List.of("Morning Run", "Evening Yoga"), names(result));
    }

    @Test
    void shouldFilterTraineeTrainingsByTrainerName() {
        List<Training> result = repository.findByTrainee("Jane.Doe", null, null, "Anna", null);
        assertEquals(List.of("Evening Yoga"), names(result));
    }

    @Test
    void shouldFilterTraineeTrainingsByTrainingType() {
        List<Training> result = repository.findByTrainee("Jane.Doe", null, null, null, "Yoga");
        assertEquals(List.of("Evening Yoga"), names(result));
    }

    @Test
    void shouldCombineTraineeFilters() {
        List<Training> result = repository.findByTrainee(
                "Jane.Doe", LocalDate.of(2026, 2, 1), null, "John", "Fitness");
        assertEquals(List.of("Spring Workout"), names(result));
    }

    @Test
    void shouldReturnEmptyWhenNoTraineeTrainingMatches() {
        List<Training> result = repository.findByTrainee("Jane.Doe", null, null, "Nobody", null);
        assertTrue(result.isEmpty());
    }

    // --- findByTrainer ---

    @Test
    void shouldReturnAllTrainerTrainingsWhenNoFilters() {
        List<Training> result = repository.findByTrainer("John.Smith", null, null, null);
        assertEquals(List.of("Morning Run", "Mike Session", "Spring Workout"), names(result));
    }

    @Test
    void shouldFilterTrainerTrainingsByTraineeName() {
        List<Training> result = repository.findByTrainer("John.Smith", null, null, "Mike");
        assertEquals(List.of("Mike Session"), names(result));
    }

    @Test
    void shouldFilterTrainerTrainingsByDateRange() {
        List<Training> result = repository.findByTrainer(
                "John.Smith", LocalDate.of(2026, 1, 11), LocalDate.of(2026, 3, 1), null);
        assertEquals(List.of("Mike Session"), names(result));
    }

    @Test
    void shouldCombineTrainerFilters() {
        List<Training> result = repository.findByTrainer(
                "John.Smith", LocalDate.of(2026, 2, 1), null, "Jane");
        assertEquals(List.of("Spring Workout"), names(result));
    }

    @Test
    void shouldReturnEmptyWhenNoTrainerTrainingMatches() {
        List<Training> result = repository.findByTrainer("John.Smith", null, null, "Nobody");
        assertTrue(result.isEmpty());
    }

    // --- Helpers ---

    private Trainee saveTrainee(String firstName, String lastName) {
        Trainee trainee = new Trainee();
        trainee.setUser(newUser(firstName, lastName));
        return traineeRepository.save(trainee);
    }

    private Trainer saveTrainer(String firstName, String lastName, String typeName) {
        Trainer trainer = new Trainer();
        trainer.setUser(newUser(firstName, lastName));
        trainer.setSpecialization(findType(typeName));
        return trainerRepository.save(trainer);
    }

    private Training saveTraining(Trainee trainee, Trainer trainer, String name,
                                  LocalDate date, String typeName) {
        Training training = new Training();
        training.setTrainer(trainer);
        training.setTrainee(trainee);
        training.setTrainingName(name);
        training.setTrainingDate(date);
        training.setTrainingType(findType(typeName));
        training.setTrainingDuration(60);
        return repository.save(training);
    }

    private User newUser(String firstName, String lastName) {
        User user = new User();
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setUsername(firstName + "." + lastName);
        user.setPassword("secret12345");
        user.setActive(true);
        return user;
    }

    private TrainingType findType(String typeName) {
        return trainingTypeRepository.findByName(typeName).orElseThrow();
    }

    private List<String> names(List<Training> trainings) {
        return trainings.stream().map(Training::getTrainingName).toList();
    }

    private void flushAndClear() {
        sessionFactory.getCurrentSession().flush();
        sessionFactory.getCurrentSession().clear();
    }
}
