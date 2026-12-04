package com.davidrdz.gymcrm.repository;

import com.davidrdz.gymcrm.config.AppConfig;
import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.User;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringJUnitConfig(AppConfig.class)
@Transactional
public class TrainerRepositoryTest {
    @Autowired private SessionFactory sessionFactory;
    @Autowired private TrainerRepository repository;
    @Autowired private TrainingTypeRepository trainingTypeRepository;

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

    private void flushAndClear() {
        sessionFactory.getCurrentSession().flush();
        sessionFactory.getCurrentSession().clear();
    }
}
