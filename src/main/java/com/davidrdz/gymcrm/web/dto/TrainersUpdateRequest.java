package com.davidrdz.gymcrm.web.dto;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

@Schema(description = "Complete list of trainers to assign to the trainee")
public record TrainersUpdateRequest(
        @ArraySchema(schema = @Schema(example = "John.Smith"),
                arraySchema = @Schema(description = "Usernames of the trainers. Replaces the current list; "
                        + "an empty list removes all trainers."))
        @NotNull List<@NotBlank String> trainerUsernames) {
}