package com.davidrdz.gymcrm.web.dto;

import com.davidrdz.gymcrm.entity.User;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Generated credentials of a newly registered user")
public record RegistrationResponse(
        @Schema(example = "Jane.Doe") String username,
        @Schema(example = "aB3xY9kLmQ") String password) {

    public static RegistrationResponse from(User user, String rawPassword) {
        return new RegistrationResponse(user.getUsername(), rawPassword);
    }

    @Override
    public String toString() {
        return "RegistrationResponse[username=" + username + ", password=***]";
    }
}