package com.davidrdz.gymcrm.storage;

import com.davidrdz.gymcrm.model.Trainee;
import com.davidrdz.gymcrm.model.Trainer;
import com.davidrdz.gymcrm.model.Training;

import java.util.List;
import java.util.Objects;

public record InitialData(List<Trainer> trainers, List<Trainee> trainees, List<Training> trainings) {
    public InitialData {
        trainers = Objects.requireNonNullElse(trainers, List.of());
        trainees = Objects.requireNonNullElse(trainees, List.of());
        trainings = Objects.requireNonNullElse(trainings, List.of());
    }
}
