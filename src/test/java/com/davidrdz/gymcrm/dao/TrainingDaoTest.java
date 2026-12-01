package com.davidrdz.gymcrm.dao;

import com.davidrdz.gymcrm.model.Training;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TrainingDaoTest {
    private TrainingDao dao;

    @BeforeEach
    void setUp() {
        Training existing = new Training();
        existing.setId(6L);
        dao = new TrainingDao();
        dao.setStorage(new HashMap<>(Map.of(6L, existing)));
    }

    @Test
    void shouldCreateWithNextId() {
        Training created = dao.create(new Training());
        assertEquals(7L, created.getId());
        assertSame(created, dao.findById(7L).orElseThrow());
        assertEquals(2, dao.findAll().size());
    }

    @Test
    void shouldRejectCreateWhenIdExists() {
        Training training = new Training();
        training.setId(6L);
        assertThrows(IllegalArgumentException.class, () -> dao.create(training));
    }

    @Test
    void shouldReturnEmptyWhenTrainingDoesNotExist() {
        assertTrue(dao.findById(777L).isEmpty());
    }
}
