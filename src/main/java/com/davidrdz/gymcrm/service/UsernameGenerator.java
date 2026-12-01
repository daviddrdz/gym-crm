package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.dao.TraineeDao;
import com.davidrdz.gymcrm.dao.TrainerDao;
import com.davidrdz.gymcrm.model.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
public class UsernameGenerator {
    private TrainerDao trainerDao;
    private TraineeDao traineeDao;

    @Autowired
    public void setTrainerDao(TrainerDao trainerDao) {
        this.trainerDao = trainerDao;
    }

    @Autowired
    public void setTraineeDao(TraineeDao traineeDao) {
        this.traineeDao = traineeDao;
    }

    public String generate(String firstName, String lastName) {
        String base = firstName.strip() + "." + lastName.strip();
        Set<String> taken = Stream.concat(
                trainerDao.findAll().stream(),
                traineeDao.findAll().stream())
                .map(User::getUsername)
                .collect(Collectors.toSet());
        String username = base;
        int serial = 1;
        while (taken.contains(username)) {
            username = base + serial++;
        }
        return username;
    }
}
