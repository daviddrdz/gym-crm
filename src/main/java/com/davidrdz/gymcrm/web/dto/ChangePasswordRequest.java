package com.davidrdz.gymcrm.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Current and new password of the user")
public record ChangePasswordRequest(
        @Schema(example = "aB3xY9kLmQ") @NotBlank String oldPassword,
        @Schema(example = "myNewPassword123") @NotBlank @Size(max = 255) String newPassword) {

    @Override
    public String toString() {
        return "ChangePasswordRequest[oldPassword=***, newPassword=***]";
    }
}