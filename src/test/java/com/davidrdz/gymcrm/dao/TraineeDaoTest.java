package com.davidrdz.gymcrm.dao;

import com.davidrdz.gymcrm.model.Trainee;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

class TraineeDaoTest {
    private TraineeDao dao;

    @BeforeEach
    void setUp() {
        Trainee existing = new Trainee();
        existing.setUserId(6L);
        dao = new TraineeDao();
        dao.setStorage(new HashMap<>(Map.of(6L, existing)));
    }

    @Test
    void shouldCreateWithNextId() {
        Trainee created = dao.create(new Trainee());
        assertEquals(7L, created.getUserId());
        assertSame(created, dao.findById(7L).orElseThrow());
        assertEquals(2, dao.findAll().size());
    }

    @Test
    void shouldRejectCreateWhenIdExists() {
        Trainee trainee = new Trainee();
        trainee.setUserId(6L);
        assertThrows(IllegalArgumentException.class, () -> dao.create(trainee));
    }

    @Test
    void shouldUpdateExistingTrainee() {
        Trainee replacement = new Trainee();
        replacement.setUserId(6L);
        dao.update(replacement);
        assertSame(replacement, dao.findById(6L).orElseThrow());
    }

    @Test
    void shouldNotUpdateUnknownTrainee() {
        Trainee unknown = new Trainee();
        unknown.setUserId(777L);
        assertThrows(NoSuchElementException.class, () -> dao.update(unknown));
        assertTrue(dao.findById(777L).isEmpty());
    }

    @Test
    void shouldDeleteExistingTrainee() {
        assertTrue(dao.delete(6L));
        assertTrue(dao.findById(6L).isEmpty());
    }

    @Test
    void shouldNotDeleteUnknownTrainee() {
        assertFalse(dao.delete(777L));
    }

    @Test
    void shouldNotReuseIdAfterDelete() {
        Trainee created = dao.create(new Trainee());
        Long createdId = created.getUserId();
        dao.delete(createdId);
        Trainee newTrainee = dao.create(new Trainee());
        assertNotEquals(createdId, newTrainee.getUserId());
    }
}
