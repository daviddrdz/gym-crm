package com.davidrdz.gymcrm.repository;

import com.davidrdz.gymcrm.config.AppConfig;
import com.davidrdz.gymcrm.entity.Trainee;
import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.User;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@SpringJUnitConfig(AppConfig.class)
@Transactional
public class TrainerRepositoryTest {
    @Autowired private SessionFactory sessionFactory;
    @Autowired private TrainerRepository repository;
    @Autowired private TrainingTypeRepository trainingTypeRepository;
    @Autowired private TraineeRepository traineeRepository;

    @Test
    void shouldFindTrainerByUsername() {
        Trainer trainer = newTrainer();
        repository.save(trainer);
        assertTrue(repository.findByUsername("John.Smith").isPresent());
    }

    @Test
    void shouldReturnEmptyWhenUsernameDoesNotExist() {
        assertTrue(repository.findByUsername("Nobody.Test").isEmpty());
    }

    @Test
    void shouldFindTrainerById() {
        Trainer trainer = newTrainer();
        repository.save(trainer);
        flushAndClear();
        Long id = trainer.getId();
        assertTrue(repository.findById(id).isPresent());
    }

    @Test
    void shouldUpdateTrainer() {
        Trainer trainer = newTrainer();
        repository.save(trainer);
        flushAndClear();

        trainer.getUser().setActive(false);
        repository.update(trainer);
        flushAndClear();

        Trainer updated = repository.findById(trainer.getId()).orElseThrow();
        assertFalse(updated.getUser().isActive());
    }

    @Test
    void shouldReturnOnlyTrainersNotAssignedToTrainee() {
        Trainee jane = saveTrainee("Jane", "Doe");
        Trainer john = saveTrainer("John", "Smith");
        saveTrainer("Anna", "Lee");
        saveTrainer("Bob", "Stone");

        jane.getTrainers().add(john);
        flushAndClear();

        List<Trainer> result = repository.findActiveNotAssignedToTrainee("Jane.Doe");

        assertEquals(List.of("Anna.Lee", "Bob.Stone"), usernames(result));
    }

    @Test
    void shouldReturnAllTrainersWhenTraineeHasNoAssignments() {
        saveTrainee("Jane", "Doe");
        saveTrainer("John", "Smith");
        saveTrainer("Anna", "Lee");
        flushAndClear();

        assertEquals(List.of("Anna.Lee", "John.Smith"),
                usernames(repository.findActiveNotAssignedToTrainee("Jane.Doe")));
    }

    @Test
    void shouldReturnEmptyWhenAllTrainersAreAssigned() {
        Trainee jane = saveTrainee("Jane", "Doe");
        jane.getTrainers().add(saveTrainer("John", "Smith"));
        jane.getTrainers().add(saveTrainer("Anna", "Lee"));
        flushAndClear();

        assertTrue(repository.findActiveNotAssignedToTrainee("Jane.Doe").isEmpty());
    }

    @Test
    void shouldNotBeAffectedByAssignmentsOfOtherTrainees() {
        Trainee jane = saveTrainee("Jane", "Doe");
        Trainee mike = saveTrainee("Mike", "Ross");
        Trainer john = saveTrainer("John", "Smith");
        Trainer anna = saveTrainer("Anna", "Lee");

        jane.getTrainers().add(john);
        mike.getTrainers().add(anna);
        flushAndClear();

        assertEquals(List.of("Anna.Lee"),
                usernames(repository.findActiveNotAssignedToTrainee("Jane.Doe")));
    }

    @Test
    void shouldFindTrainersByUsernamesIgnoringUnknownOnes() {
        saveTrainer("John", "Smith");
        saveTrainer("Anna", "Lee");
        saveTrainer("Bob", "Stone");
        flushAndClear();

        List<Trainer> result = repository.findByUsernames(
                List.of("John.Smith", "Anna.Lee", "Ghost.Trainer"));

        assertEquals(Set.of("John.Smith", "Anna.Lee"), Set.copyOf(usernames(result)));
    }

    @Test
    void shouldExcludeInactiveTrainers() {
        saveTrainee("Jane", "Doe");
        saveTrainer("John", "Smith");
        Trainer anna = saveTrainer("Anna", "Lee");
        anna.getUser().setActive(false);
        flushAndClear();
        assertEquals(List.of("John.Smith"),
                usernames(repository.findActiveNotAssignedToTrainee("Jane.Doe")));
    }

    @Test
    void shouldReturnEmptyListForEmptyUsernames() {
        assertTrue(repository.findByUsernames(List.of()).isEmpty());
    }

    @Test
    void shouldDetectTrainerByFullName() {
        saveTrainer("John", "Smith");
        flushAndClear();
        assertTrue(repository.existsByFirstNameAndLastName("John", "Smith"));
        assertFalse(repository.existsByFirstNameAndLastName("John", "Doe"));
    }

    @Test
    void shouldNotCountTraineesAsTrainers() {
        saveTrainee("Jane", "Doe");
        flushAndClear();
        assertFalse(repository.existsByFirstNameAndLastName("Jane", "Doe"));
    }

    @Test
    void shouldLoadTraineesTogetherWithTrainer() {
        Trainer john = saveTrainer("John", "Smith");
        saveTrainee("Jane", "Doe").getTrainers().add(john);
        saveTrainee("Mike", "Ross").getTrainers().add(john);
        flushAndClear();

        Trainer found = repository.findByUsernameWithTrainees("John.Smith").orElseThrow();
        sessionFactory.getCurrentSession().clear();

        assertEquals(Set.of("Jane.Doe", "Mike.Ross"), found.getTrainees().stream()
                .map(trainee -> trainee.getUser().getUsername())
                .collect(Collectors.toSet()));
    }

    @Test
    void shouldLoadTrainerWithoutTrainees() {
        saveTrainer("John", "Smith");
        flushAndClear();

        Trainer found = repository.findByUsernameWithTrainees("John.Smith").orElseThrow();

        assertTrue(found.getTrainees().isEmpty());
    }

    private Trainer newTrainer() {
        User user = new User();
        user.setFirstName("John");
        user.setLastName("Smith");
        user.setUsername("John.Smith");
        user.setPassword("secret12345");
        user.setActive(true);

        Trainer trainer = new Trainer();
        trainer.setUser(user);
        trainer.setSpecialization(trainingTypeRepository.findByName("Fitness").orElseThrow());
        return trainer;
    }

    private Trainee saveTrainee(String firstName, String lastName) {
        Trainee trainee = new Trainee();
        trainee.setUser(newUser(firstName, lastName));
        return traineeRepository.save(trainee);
    }

    private Trainer saveTrainer(String firstName, String lastName) {
        Trainer trainer = new Trainer();
        trainer.setUser(newUser(firstName, lastName));
        trainer.setSpecialization(trainingTypeRepository.findByName("Fitness").orElseThrow());
        return repository.save(trainer);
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

    private List<String> usernames(List<Trainer> trainers) {
        return trainers.stream().map(t -> t.getUser().getUsername()).toList();
    }

    private void flushAndClear() {
        sessionFactory.getCurrentSession().flush();
        sessionFactory.getCurrentSession().clear();
    }
}
