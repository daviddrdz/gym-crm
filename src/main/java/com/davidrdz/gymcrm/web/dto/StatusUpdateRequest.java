package com.davidrdz.gymcrm.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Desired activation status of a profile")
public record StatusUpdateRequest(
        @Schema(description = "true to activate, false to deactivate", example = "false")
        @NotNull Boolean isActive) {
}