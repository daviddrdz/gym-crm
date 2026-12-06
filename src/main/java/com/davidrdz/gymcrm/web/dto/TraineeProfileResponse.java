package com.davidrdz.gymcrm.web.dto;

import com.davidrdz.gymcrm.entity.Trainee;
import com.davidrdz.gymcrm.entity.User;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@Schema(description = "Trainee profile with the assigned trainers")
public record TraineeProfileResponse(
        @Schema(example = "Jane.Doe") String username,
        @Schema(example = "Jane") String firstName,
        @Schema(example = "Doe") String lastName,
        @Schema(example = "1995-05-20") LocalDate dateOfBirth,
        @Schema(example = "Main St 1") String address,
        @Schema(example = "true") Boolean isActive,
        List<TrainerSummaryResponse> trainers) {

    public static TraineeProfileResponse from(Trainee trainee) {
        User user = trainee.getUser();
        List<TrainerSummaryResponse> trainers = trainee.getTrainers().stream()
                .map(TrainerSummaryResponse::from)
                .sorted(Comparator.comparing(TrainerSummaryResponse::username))
                .toList();
        return new TraineeProfileResponse(user.getUsername(), user.getFirstName(), user.getLastName(),
                trainee.getDateOfBirth(), trainee.getAddress(), user.isActive(),
                TrainerSummaryResponse.listOf(trainee.getTrainers()));
    }
}
