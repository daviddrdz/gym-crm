package com.davidrdz.gymcrm.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@Schema(description = "Data of a new training")
public record AddTrainingRequest(
        @Schema(example = "Jane.Doe") @NotBlank String traineeUsername,
        @Schema(example = "John.Smith") @NotBlank String trainerUsername,
        @Schema(example = "Morning Run") @NotBlank @Size(max = 255) String trainingName,
        @Schema(example = "2026-01-10") @NotNull LocalDate trainingDate,
        @Schema(description = "Duration in minutes", example = "60") @NotNull @Positive Integer trainingDuration) {

    public boolean involves(String username) {
        return username.equals(traineeUsername) || username.equals(trainerUsername);
    }
}