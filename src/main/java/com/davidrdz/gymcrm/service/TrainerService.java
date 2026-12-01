package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.dao.TrainerDao;
import com.davidrdz.gymcrm.model.Trainer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;

@Service
public class TrainerService {
    private static final Logger log = LoggerFactory.getLogger(TrainerService.class);
    private TrainerDao trainerDao;
    private UsernameGenerator usernameGenerator;
    private PasswordGenerator passwordGenerator;

    @Autowired
    public void setTrainerDao(TrainerDao trainerDao) {
        this.trainerDao = trainerDao;
    }

    @Autowired
    public void setUsernameGenerator(UsernameGenerator usernameGenerator) {
        this.usernameGenerator = usernameGenerator;
    }

    @Autowired
    public void setPasswordGenerator(PasswordGenerator passwordGenerator) {
        this.passwordGenerator = passwordGenerator;
    }

    public Trainer create(Trainer trainer) {
        validate(trainer);
        if (trainer.getUserId() != null) {
            throw new IllegalArgumentException("A new trainer must not have an ID");
        }
        trainer.setUsername(usernameGenerator.generate(
                trainer.getFirstName(), trainer.getLastName()));
        trainer.setPassword(passwordGenerator.generate());
        trainer.setActive(true);

        Trainer created = trainerDao.create(trainer);
        log.info("Trainer profile {} created", created.getUserId());
        return created;
    }

    public Trainer update(Trainer trainer) {
        validate(trainer);
        Trainer existing = findById(trainer.getUserId())
                .orElseThrow(() -> new NoSuchElementException(
                        "Trainer not found with ID " + trainer.getUserId()));
        trainer.setUsername(existing.getUsername());
        trainer.setPassword(existing.getPassword());

        Trainer updated = trainerDao.update(trainer);
        log.info("Trainer profile {} updated", updated.getUserId());
        return updated;
    }

    public Optional<Trainer> findById(Long id) {
        Objects.requireNonNull(id, "ID is required");
        return trainerDao.findById(id);
    }

    public List<Trainer> findAll() {
        return trainerDao.findAll();
    }

    private void validate(Trainer trainer) {
        Objects.requireNonNull(trainer, "Trainer is required");
        Validations.requireText(trainer.getFirstName(), "First name");
        Validations.requireText(trainer.getLastName(), "Last name");
        Objects.requireNonNull(trainer.getSpecialization(), "Specialization is required");
    }
}