package com.davidrdz.gymcrm.web.controller;

import com.davidrdz.gymcrm.facade.GymCrmFacade;
import com.davidrdz.gymcrm.web.OpenApiDefinition;
import com.davidrdz.gymcrm.web.dto.TrainingTypeResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/training-types")
@Tag(name = "Training types", description = "Read-only catalog of training types")
@SecurityRequirement(name = OpenApiDefinition.BEARER_AUTH)
public class TrainingTypeController {
    private final GymCrmFacade facade;

    public TrainingTypeController(GymCrmFacade facade) {
        this.facade = facade;
    }

    @GetMapping
    @Operation(summary = "List all training types",
            description = "Returns the constant list of training types, ordered by id.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Training types found",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = TrainingTypeResponse.class)))),
            @ApiResponse(responseCode = "401", description = "Missing or invalid credentials",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public List<TrainingTypeResponse> getTrainingTypes() {
        return facade.findAllTrainingTypes().stream()
                .map(TrainingTypeResponse::from)
                .toList();
    }
}