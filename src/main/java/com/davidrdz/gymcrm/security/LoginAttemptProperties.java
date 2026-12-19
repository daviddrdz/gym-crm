package com.davidrdz.gymcrm.security;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "security.login")
public record LoginAttemptProperties(
        @DefaultValue("3") @Min(1) int maxAttempts,
        @DefaultValue("5m") @NotNull Duration blockDuration) {
}