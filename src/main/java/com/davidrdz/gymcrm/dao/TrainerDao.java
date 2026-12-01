package com.davidrdz.gymcrm.dao;

import com.davidrdz.gymcrm.model.Trainer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class TrainerDao {
    private static final Logger log = LoggerFactory.getLogger(TrainerDao.class);

    private Map<Long, Trainer> storage;
    private AtomicLong sequence;

    @Autowired
    public void setStorage(@Qualifier("trainerStorage") Map<Long, Trainer> storage) {
        this.storage = storage;
        long maxId = storage.keySet().stream()
                .mapToLong(Long::longValue).max()
                .orElse(0L);
        this.sequence = new AtomicLong(maxId);
    }

    public Trainer create(Trainer trainer) {
        if (trainer.getUserId() != null) {
            throw new IllegalArgumentException("A new trainer must not have an ID");
        }
        trainer.setUserId(sequence.incrementAndGet());
        storage.put(trainer.getUserId(), trainer);
        log.info("Trainer {} created", trainer.getUserId());
        return trainer;
    }

    public Optional<Trainer> findById(Long id) {
        log.debug("Finding trainer by id {}", id);
        return Optional.ofNullable(storage.get(id));
    }

    public List<Trainer> findAll() {
        log.debug("Finding all trainers");
        return List.copyOf(storage.values());
    }

    public Trainer update(Trainer trainer) {
        Long id = trainer.getUserId();
        if (id == null || storage.replace(id, trainer) == null) {
            throw new NoSuchElementException("Trainer not found");
        }
        log.info("Trainer {} updated", trainer.getUserId());
        return trainer;
    }
}
