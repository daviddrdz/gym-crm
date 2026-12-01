package com.davidrdz.gymcrm.storage;

import com.davidrdz.gymcrm.config.AppConfig;
import com.davidrdz.gymcrm.model.Trainee;
import com.davidrdz.gymcrm.model.Trainer;
import com.davidrdz.gymcrm.model.Training;
import com.davidrdz.gymcrm.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringJUnitConfig(AppConfig.class)
@TestPropertySource(properties = "storage.init.file=classpath:data/test-data.json")
public class StorageLoadingTest {
    @Autowired
    @Qualifier("trainerStorage")
    private Map<Long, Trainer> trainers;

    @Autowired
    @Qualifier("traineeStorage")
    private Map<Long, Trainee> trainees;

    @Autowired
    @Qualifier("trainingStorage")
    private Map<Long, Training> trainings;

    @Test
    void shouldLoadAllStorages() {
        assertEquals(1, trainers.size());
        assertEquals(1, trainees.size());
        assertEquals(1, trainings.size());
        assertEquals("Test.Trainer", trainers.get(1L).getUsername());
    }
}
