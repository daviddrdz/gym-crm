package com.davidrdz.gymcrm.web.dto;

import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.User;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;

@Schema(description = "Basic data of a trainer")
public record TrainerSummaryResponse(
        @Schema(example = "John.Smith") String username,
        @Schema(example = "John") String firstName,
        @Schema(example = "Smith") String lastName,
        TrainingTypeResponse specialization) {

    public static TrainerSummaryResponse from(Trainer trainer) {
        User user = trainer.getUser();
        return new TrainerSummaryResponse(user.getUsername(), user.getFirstName(), user.getLastName(),
                TrainingTypeResponse.from(trainer.getSpecialization()));
    }

    public static List<TrainerSummaryResponse> listOf(Collection<Trainer> trainers) {
        return trainers.stream()
                .map(TrainerSummaryResponse::from)
                .sorted(Comparator.comparing(TrainerSummaryResponse::username))
                .toList();
    }
}
