package com.davidrdz.gymcrm.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "JWT to send in the Authorization header as 'Bearer <token>'")
public record TokenResponse(@Schema(example = "eyJhbGciOiJIUzI1NiJ9...") String token) {

    @Override
    public String toString() {
        return "TokenResponse[token=***]";
    }
}