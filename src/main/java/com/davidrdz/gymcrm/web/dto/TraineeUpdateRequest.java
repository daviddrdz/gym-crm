package com.davidrdz.gymcrm.web.dto;

import com.davidrdz.gymcrm.entity.Trainee;
import com.davidrdz.gymcrm.entity.User;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@Schema(description = "New profile data of a trainee")
public record TraineeUpdateRequest(
        @Schema(example = "Jane") @NotBlank @Size(max = 255) String firstName,
        @Schema(example = "Doe") @NotBlank @Size(max = 255) String lastName,
        @Schema(example = "1995-05-20") @Past LocalDate dateOfBirth,
        @Schema(example = "Main St 1") @Size(max = 255) String address,
        @Schema(example = "true") @NotNull Boolean isActive) {

    public Trainee toEntity() {
        User user = new User();
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setActive(isActive);

        Trainee trainee = new Trainee();
        trainee.setUser(user);
        trainee.setDateOfBirth(dateOfBirth);
        trainee.setAddress(address);
        return trainee;
    }
}
