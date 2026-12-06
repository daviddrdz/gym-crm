package com.davidrdz.gymcrm.repository;

import com.davidrdz.gymcrm.config.AppConfig;
import com.davidrdz.gymcrm.entity.TrainingType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringJUnitConfig(AppConfig.class)
@Transactional
class TrainingTypeRepositoryTest {
    @Autowired private TrainingTypeRepository repository;

    @Test
    void shouldFindSeededTypeByName() {
        assertTrue(repository.findByName("Fitness").isPresent());
    }

    @Test
    void shouldReturnEmptyWhenNameDoesNotExist() {
        assertTrue(repository.findByName("Nope").isEmpty());
    }

    @Test
    void shouldFindAllSeededTypes() {
        assertFalse(repository.findAll().isEmpty());
    }

    @Test
    void shouldFindTrainingTypeById() {
        TrainingType fitness = repository.findByName("Fitness").orElseThrow();

        TrainingType found = repository.findById(fitness.getId()).orElseThrow();

        assertEquals("Fitness", found.getTrainingTypeName());
    }

    @Test
    void shouldReturnEmptyForUnknownId() {
        assertTrue(repository.findById(999_999L).isEmpty());
    }
}
