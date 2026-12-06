package com.davidrdz.gymcrm.web.dto;

import com.davidrdz.gymcrm.entity.Training;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

@Schema(description = "Training of a trainee")
public record TraineeTrainingResponse(
        @Schema(example = "Morning Run") String trainingName,
        @Schema(example = "2026-01-10") LocalDate trainingDate,
        TrainingTypeResponse trainingType,
        @Schema(description = "Duration in minutes", example = "60") Integer trainingDuration,
        @Schema(example = "John Smith") String trainerName) {

    public static TraineeTrainingResponse from(Training training) {
        return new TraineeTrainingResponse(training.getTrainingName(), training.getTrainingDate(),
                TrainingTypeResponse.from(training.getTrainingType()), training.getTrainingDuration(),
                training.getTrainer().getUser().fullName());
    }
}
