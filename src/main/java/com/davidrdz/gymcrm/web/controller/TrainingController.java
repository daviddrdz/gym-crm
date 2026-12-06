package com.davidrdz.gymcrm.web.controller;

import com.davidrdz.gymcrm.exception.ForbiddenException;
import com.davidrdz.gymcrm.facade.GymCrmFacade;
import com.davidrdz.gymcrm.web.OpenApiDefinition;
import com.davidrdz.gymcrm.web.dto.AddTrainingRequest;
import com.davidrdz.gymcrm.web.security.AuthenticationInterceptor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/trainings")
@Tag(name = "Trainings", description = "Training registration")
@SecurityRequirement(name = OpenApiDefinition.BASIC_AUTH)
public class TrainingController {
    private final GymCrmFacade facade;

    public TrainingController(GymCrmFacade facade) {
        this.facade = facade;
    }

    @PostMapping
    @Operation(summary = "Add training",
            description = "Registers a training between a trainee and a trainer. The training type is taken from "
                    + "the trainer's specialization. The authenticated user must be the trainee or the trainer "
                    + "of the training. Trainings cannot be updated or deleted.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Training added", content = @Content),
            @ApiResponse(responseCode = "400", description = "Invalid request data",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Missing or invalid credentials",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "The authenticated user is not part of the training",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Trainee or trainer not found",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<Void> addTraining(
            @Parameter(hidden = true)
            @RequestAttribute(AuthenticationInterceptor.AUTHENTICATED_USERNAME) String authenticatedUsername,
            @Valid @RequestBody AddTrainingRequest request) {
        if (!request.involves(authenticatedUsername)) {
            throw new ForbiddenException("You can only add trainings in which you take part");
        }
        facade.createTraining(request.traineeUsername(), request.trainerUsername(), request.trainingName(),
                request.trainingDate(), request.trainingDuration());
        return ResponseEntity.ok().build();
    }
}