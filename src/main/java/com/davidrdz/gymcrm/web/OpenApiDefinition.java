package com.davidrdz.gymcrm.web;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;

@OpenAPIDefinition(info = @Info(
        title = "Gym CRM API",
        version = "v1",
        description = "REST API for managing trainees, trainers and trainings"))
@SecurityScheme(
        name = OpenApiDefinition.BEARER_AUTH,
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "JWT returned by the registration and login endpoints")
public final class OpenApiDefinition {
    public static final String BEARER_AUTH = "bearerAuth";

    private OpenApiDefinition() {
    }
}