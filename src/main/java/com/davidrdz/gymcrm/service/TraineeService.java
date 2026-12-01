package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.dao.TraineeDao;
import com.davidrdz.gymcrm.model.Trainee;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;

@Service
public class TraineeService {
    private static final Logger log = LoggerFactory.getLogger(TraineeService.class);
    private TraineeDao traineeDao;
    private UsernameGenerator usernameGenerator;
    private PasswordGenerator passwordGenerator;

    @Autowired
    public void setTraineeDao(TraineeDao traineeDao) {
        this.traineeDao = traineeDao;
    }

    @Autowired
    public void setUsernameGenerator(UsernameGenerator usernameGenerator) {
        this.usernameGenerator = usernameGenerator;
    }

    @Autowired
    public void setPasswordGenerator(PasswordGenerator passwordGenerator) {
        this.passwordGenerator = passwordGenerator;
    }

    public Trainee create(Trainee trainee) {
        validate(trainee);
        if (trainee.getUserId() != null) {
            throw new IllegalArgumentException("A new trainee must not have an ID");
        }
        trainee.setUsername(usernameGenerator.generate(
                trainee.getFirstName(), trainee.getLastName()));
        trainee.setPassword(passwordGenerator.generate());
        trainee.setActive(true);

        Trainee created = traineeDao.create(trainee);
        log.info("Trainee profile {} created", created.getUserId());
        return created;
    }

    public Trainee update(Trainee trainee) {
        validate(trainee);
        Trainee existing = findById(trainee.getUserId())
                .orElseThrow(() -> new NoSuchElementException(
                        "Trainee not found with ID " + trainee.getUserId()));
        trainee.setUsername(existing.getUsername());
        trainee.setPassword(existing.getPassword());

        Trainee updated = traineeDao.update(trainee);
        log.info("Trainee profile {} updated", updated.getUserId());
        return updated;
    }

    public Optional<Trainee> findById(Long id) {
        Objects.requireNonNull(id, "ID is required");
        return traineeDao.findById(id);
    }

    public List<Trainee> findAll() {
        return traineeDao.findAll();
    }

    public boolean delete(Long id) {
        Objects.requireNonNull(id, "ID is required");
        if (traineeDao.delete(id)) {
            log.info("Trainee profile {} deleted", id);
            return true;
        } else {
            return false;
        }
    }

    private void validate(Trainee trainee) {
        Objects.requireNonNull(trainee, "Trainee is required");
        Validations.requireText(trainee.getFirstName(), "First name");
        Validations.requireText(trainee.getLastName(), "Last name");
    }
}
