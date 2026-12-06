package com.davidrdz.gymcrm.web.dto;

import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.TrainingType;
import com.davidrdz.gymcrm.entity.User;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Schema(description = "Data required to register a new trainer")
public record TrainerRegistrationRequest(
        @Schema(example = "John") @NotBlank @Size(max = 255) String firstName,
        @Schema(example = "Smith") @NotBlank @Size(max = 255) String lastName,
        @Schema(description = "Id of an existing training type (see GET /api/v1/training-types)", example = "1")
        @NotNull @Positive Long specializationId) {

    public Trainer toEntity() {
        User user = new User();
        user.setFirstName(firstName);
        user.setLastName(lastName);

        TrainingType specialization = new TrainingType();
        specialization.setId(specializationId);

        Trainer trainer = new Trainer();
        trainer.setUser(user);
        trainer.setSpecialization(specialization);
        return trainer;
    }
}