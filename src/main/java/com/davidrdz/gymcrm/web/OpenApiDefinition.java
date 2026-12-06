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
        name = OpenApiDefinition.BASIC_AUTH,
        type = SecuritySchemeType.HTTP,
        scheme = "basic",
        description = "Username and password of a registered trainee or trainer")
public final class OpenApiDefinition {
    public static final String BASIC_AUTH = "basicAuth";

    private OpenApiDefinition() {
    }
}