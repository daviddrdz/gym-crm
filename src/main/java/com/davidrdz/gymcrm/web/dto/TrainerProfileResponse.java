package com.davidrdz.gymcrm.web.dto;

import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.User;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Comparator;
import java.util.List;

@Schema(description = "Trainer profile with the assigned trainees")
public record TrainerProfileResponse(
        @Schema(example = "John.Smith") String username,
        @Schema(example = "John") String firstName,
        @Schema(example = "Smith") String lastName,
        TrainingTypeResponse specialization,
        @Schema(example = "true") Boolean isActive,
        List<TraineeSummaryResponse> trainees) {

    public static TrainerProfileResponse from(Trainer trainer) {
        User user = trainer.getUser();
        List<TraineeSummaryResponse> trainees = trainer.getTrainees().stream()
                .map(TraineeSummaryResponse::from)
                .sorted(Comparator.comparing(TraineeSummaryResponse::username))
                .toList();
        return new TrainerProfileResponse(user.getUsername(), user.getFirstName(), user.getLastName(),
                TrainingTypeResponse.from(trainer.getSpecialization()), user.isActive(), trainees);
    }
}
