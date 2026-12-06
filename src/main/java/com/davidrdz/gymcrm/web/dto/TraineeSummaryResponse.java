package com.davidrdz.gymcrm.web.dto;

import com.davidrdz.gymcrm.entity.Trainee;
import com.davidrdz.gymcrm.entity.User;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Basic data of a trainee")
public record TraineeSummaryResponse(
        @Schema(example = "Jane.Doe") String username,
        @Schema(example = "Jane") String firstName,
        @Schema(example = "Doe") String lastName) {

    public static TraineeSummaryResponse from(Trainee trainee) {
        User user = trainee.getUser();
        return new TraineeSummaryResponse(user.getUsername(), user.getFirstName(), user.getLastName());
    }
}
