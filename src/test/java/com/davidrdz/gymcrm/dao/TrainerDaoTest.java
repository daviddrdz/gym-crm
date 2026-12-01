package com.davidrdz.gymcrm.dao;

import com.davidrdz.gymcrm.model.Trainer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

class TrainerDaoTest {
    private TrainerDao dao;

    @BeforeEach
    void setUp() {
        Trainer existing = new Trainer();
        existing.setUserId(6L);
        dao = new TrainerDao();
        dao.setStorage(new HashMap<>(Map.of(6L, existing)));
    }

    @Test
    void shouldCreateWithNextId() {
        Trainer created = dao.create(new Trainer());
        assertEquals(7L, created.getUserId());
        assertSame(created, dao.findById(7L).orElseThrow());
        assertEquals(2, dao.findAll().size());
    }

    @Test
    void shouldRejectCreateWhenIdExists() {
        Trainer trainer = new Trainer();
        trainer.setUserId(6L);
        assertThrows(IllegalArgumentException.class, () -> dao.create(trainer));
    }

    @Test
    void shouldUpdateExistingTrainer() {
        Trainer replacement = new Trainer();
        replacement.setUserId(6L);
        dao.update(replacement);
        assertSame(replacement, dao.findById(6L).orElseThrow());
    }

    @Test
    void shouldNotUpdateUnknownTrainer() {
        Trainer unknown = new Trainer();
        unknown.setUserId(777L);
        assertThrows(NoSuchElementException.class, () -> dao.update(unknown));
        assertTrue(dao.findById(777L).isEmpty());
    }
}
