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

import static org.junit.jupiter.api.Assertions.*;

@SpringJUnitConfig(AppConfig.class)
@Transactional
class TraineeRepositoryTest {
    @Autowired private SessionFactory sessionFactory;
    @Autowired private TraineeRepository repository;
    @Autowired private UserRepository userRepository;
    @Autowired private TrainerRepository trainerRepository;
    @Autowired private TrainingTypeRepository trainingTypeRepository;

    @Test
    void shouldFindTraineeByUsername() {
        Trainee trainee = newTrainee();
        repository.save(trainee);
        assertTrue(repository.findByUsername("Jane.Doe").isPresent());
    }

    @Test
    void shouldReturnEmptyWhenUsernameDoesNotExist() {
        assertTrue(repository.findByUsername("Nobody.Test").isEmpty());
    }

    @Test
    void shouldFindTraineeById() {
        Trainee trainee = newTrainee();
        repository.save(trainee);
        flushAndClear();
        Long id = trainee.getId();
        assertTrue(repository.findById(id).isPresent());
    }

    @Test
    void shouldUpdateTrainee() {
        Trainee trainee = newTrainee();
        repository.save(trainee);
        flushAndClear();

        trainee.getUser().setActive(false);
        repository.update(trainee);
        flushAndClear();

        Trainee updated = repository.findById(trainee.getId()).orElseThrow();
        assertFalse(updated.getUser().isActive());
    }

    @Test
    void shouldDeleteTrainee() {
        Trainee trainee = newTrainee();
        repository.save(trainee);
        flushAndClear();

        Long id = trainee.getId();
        Trainee deleted = repository.findById(id).orElseThrow();
        repository.delete(deleted);
        flushAndClear();

        assertTrue(repository.findById(id).isEmpty());
        assertFalse(userRepository.existsByUsername("Jane.Doe"));
    }

    @Test
    void shouldDetectTraineeByFullName() {
        repository.save(newTrainee());
        flushAndClear();
        assertTrue(repository.existsByFirstNameAndLastName("Jane", "Doe"));
        assertFalse(repository.existsByFirstNameAndLastName("Jane", "Smith"));
    }

    @Test
    void shouldLoadTrainersTogetherWithTrainee() {
        Trainee trainee = newTrainee();
        trainee.getTrainers().add(saveTrainer("John", "Smith"));
        trainee.getTrainers().add(saveTrainer("Anna", "Lee"));
        repository.save(trainee);
        flushAndClear();

        Trainee found = repository.findByUsernameWithTrainers("Jane.Doe").orElseThrow();
        sessionFactory.getCurrentSession().clear();

        assertEquals(2, found.getTrainers().size());
        assertTrue(found.getTrainers().stream()
                .allMatch(trainer -> trainer.getSpecialization().getTrainingTypeName() != null));
    }

    @Test
    void shouldLoadTraineeWithoutTrainers() {
        repository.save(newTrainee());
        flushAndClear();

        Trainee found = repository.findByUsernameWithTrainers("Jane.Doe").orElseThrow();

        assertTrue(found.getTrainers().isEmpty());
    }

    private Trainer saveTrainer(String firstName, String lastName) {
        User user = new User();
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setUsername(firstName + "." + lastName);
        user.setPassword("secret12345");
        user.setActive(true);
        Trainer trainer = new Trainer();
        trainer.setUser(user);
        trainer.setSpecialization(trainingTypeRepository.findByName("Fitness").orElseThrow());
        return trainerRepository.save(trainer);
    }

    private Trainee newTrainee() {
        User user = new User();
        user.setFirstName("Jane");
        user.setLastName("Doe");
        user.setUsername("Jane.Doe");
        user.setPassword("secret12345");
        user.setActive(true);

        Trainee trainee = new Trainee();
        trainee.setUser(user);
        return trainee;
    }

    private void flushAndClear() {
        sessionFactory.getCurrentSession().flush();
        sessionFactory.getCurrentSession().clear();
    }
}
