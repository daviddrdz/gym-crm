package com.davidrdz.gymcrm.repository;

import com.davidrdz.gymcrm.config.AppConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
}
