package com.davidrdz.gymcrm.init;

import com.davidrdz.gymcrm.config.AppConfig;
import com.davidrdz.gymcrm.entity.TrainingType;
import com.davidrdz.gymcrm.repository.TrainingTypeRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringJUnitConfig(AppConfig.class)
@Transactional
class TrainingTypeInitializerTest {
    @Autowired private TrainingTypeInitializer initializer;
    @Autowired private TrainingTypeRepository repository;

    @Test
    void shouldSeedAllConfiguredTypes() {
        List<String> names = repository.findAll().stream()
                .map(TrainingType::getTrainingTypeName)
                .toList();
        assertTrue(names.containsAll(List.of("Fitness", "Yoga", "Zumba", "Stretching", "Resistance")));
    }

    @Test
    void shouldNotDuplicateTypesWhenRunAgain() {
        int before = repository.findAll().size();
        initializer.afterSingletonsInstantiated();
        assertEquals(before, repository.findAll().size());
    }
}