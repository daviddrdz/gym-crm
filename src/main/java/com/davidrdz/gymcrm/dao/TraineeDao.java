package com.davidrdz.gymcrm.dao;

import com.davidrdz.gymcrm.model.Trainee;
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
public class TraineeDao {
    private static final Logger log = LoggerFactory.getLogger(TraineeDao.class);

    private Map<Long, Trainee> storage;
    private AtomicLong sequence;

    @Autowired
    public void setStorage(@Qualifier("traineeStorage") Map<Long, Trainee> storage) {
        this.storage = storage;
        long maxId = storage.keySet().stream()
                .mapToLong(Long::longValue).max()
                .orElse(0L);
        this.sequence = new AtomicLong(maxId);
    }

    public Trainee create(Trainee trainee) {
        if (trainee.getUserId() != null) {
            throw new IllegalArgumentException("A new trainee must not have an ID");
        }
        trainee.setUserId(sequence.incrementAndGet());
        storage.put(trainee.getUserId(), trainee);
        log.info("Trainee {} created", trainee.getUserId());
        return trainee;
    }

    public Optional<Trainee> findById(Long id) {
        log.debug("Finding trainee by id {}", id);
        return Optional.ofNullable(storage.get(id));
    }

    public List<Trainee> findAll() {
        log.debug("Finding all trainees");
        return List.copyOf(storage.values());
    }

    public Trainee update(Trainee trainee) {
        Long id = trainee.getUserId();
        if (id == null || storage.replace(id, trainee) == null) {
            throw new NoSuchElementException("Trainee not found");
        }
        log.info("Trainee {} updated", trainee.getUserId());
        return trainee;
    }

    public boolean delete(Long id) {
        if (id == null || storage.remove(id) == null) {
            return false;
        }
        log.info("Trainee {} deleted", id);
        return true;
    }
}
