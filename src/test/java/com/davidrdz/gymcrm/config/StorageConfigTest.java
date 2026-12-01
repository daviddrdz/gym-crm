package com.davidrdz.gymcrm.config;

import com.davidrdz.gymcrm.model.Trainee;
import com.davidrdz.gymcrm.model.Trainer;
import com.davidrdz.gymcrm.model.Training;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertNotSame;

@SpringJUnitConfig(AppConfig.class)
public class StorageConfigTest {
    @Autowired
    @Qualifier("trainerStorage")
    private Map<Long, Trainer> trainerStorage;

    @Autowired
    @Qualifier("traineeStorage")
    private Map<Long, Trainee> traineeStorage;

    @Autowired
    @Qualifier("trainingStorage")
    private Map<Long, Training> trainingStorage;

    @Test
    void shouldCreateSeparateStorages() {
        assertNotSame(trainerStorage, traineeStorage);
        assertNotSame(trainerStorage, trainingStorage);
        assertNotSame(traineeStorage, trainingStorage);
    }
}
