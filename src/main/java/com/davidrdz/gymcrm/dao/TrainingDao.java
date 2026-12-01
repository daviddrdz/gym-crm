package com.davidrdz.gymcrm.dao;

import com.davidrdz.gymcrm.model.Training;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class TrainingDao {
    private static final Logger log = LoggerFactory.getLogger(TrainingDao.class);

    private Map<Long, Training> storage;
    private AtomicLong sequence;

    @Autowired
    public void setStorage(@Qualifier("trainingStorage") Map<Long, Training> storage) {
        this.storage = storage;
        long maxId = storage.keySet().stream()
                .mapToLong(Long::longValue).max()
                .orElse(0L);
        this.sequence = new AtomicLong(maxId);
    }

    public Training create(Training training) {
        if (training.getId() != null) {
            throw new IllegalArgumentException("A new training must not have an ID");
        }
        training.setId(sequence.incrementAndGet());
        storage.put(training.getId(), training);
        log.info("Training {} created", training.getId());
        return training;
    }

    public Optional<Training> findById(Long id) {
        log.debug("Finding training by id {}", id);
        return Optional.ofNullable(storage.get(id));
    }

    public List<Training> findAll() {
        log.debug("Finding all trainings");
        return List.copyOf(storage.values());
    }
}
