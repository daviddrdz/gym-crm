package com.davidrdz.gymcrm.web.dto;

import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.User;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "New profile data of a trainer")
public record TrainerUpdateRequest(
        @Schema(example = "John") @NotBlank @Size(max = 255) String firstName,
        @Schema(example = "Smith") @NotBlank @Size(max = 255) String lastName,
        @Schema(description = "Read only: accepted but ignored, the specialization cannot be changed", example = "1")
        Long specializationId,
        @Schema(example = "true") @NotNull Boolean isActive) {

    public Trainer toEntity() {
        User user = new User();
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setActive(isActive);

        Trainer trainer = new Trainer();
        trainer.setUser(user);
        return trainer;
    }
}
