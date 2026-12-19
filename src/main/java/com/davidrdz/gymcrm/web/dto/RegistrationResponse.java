package com.davidrdz.gymcrm.web.dto;

import com.davidrdz.gymcrm.entity.User;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Generated credentials and access token of a newly registered user")
public record RegistrationResponse(
        @Schema(example = "Jane.Doe") String username,
        @Schema(example = "aB3xY9kLmQ") String password,
        @Schema(example = "eyJhbGciOiJIUzI1NiJ9...") String token) {

    public static RegistrationResponse from(User user, String rawPassword, String token) {
        return new RegistrationResponse(user.getUsername(), rawPassword, token);
    }

    @Override
    public String toString() {
        return "RegistrationResponse[username=" + username + ", password=***, token=***]";
    }
}