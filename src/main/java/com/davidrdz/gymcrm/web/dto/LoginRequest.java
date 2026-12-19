package com.davidrdz.gymcrm.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Credentials of the user")
public record LoginRequest(
        @Schema(example = "Jane.Doe") @NotBlank String username,
        @Schema(example = "aB3xY9kLmQ") @NotBlank String password) {

    @Override
    public String toString() {
        return "LoginRequest[username=" + username + ", password=***]";
    }
}