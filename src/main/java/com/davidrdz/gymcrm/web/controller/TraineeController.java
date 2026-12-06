package com.davidrdz.gymcrm.web.controller;

import com.davidrdz.gymcrm.entity.Trainee;
import com.davidrdz.gymcrm.facade.GymCrmFacade;
import com.davidrdz.gymcrm.web.dto.RegistrationResponse;
import com.davidrdz.gymcrm.web.dto.TraineeRegistrationRequest;
import com.davidrdz.gymcrm.web.security.PublicEndpoint;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/trainees")
@Tag(name = "Trainees", description = "Trainee registration and profile management")
public class TraineeController {
    private final GymCrmFacade facade;

    public TraineeController(GymCrmFacade facade) {
        this.facade = facade;
    }

    @PublicEndpoint
    @PostMapping
    @Operation(summary = "Register a new trainee",
            description = "Creates a trainee profile and returns the generated username and password. "
                    + "Does not require authentication.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Trainee registered"),
            @ApiResponse(responseCode = "400", description = "Invalid request data",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "A trainer with the same name is already registered",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<RegistrationResponse> register(@Valid @RequestBody TraineeRegistrationRequest request) {
        Trainee created = facade.createTrainee(request.toEntity());
        RegistrationResponse body = RegistrationResponse.from(created.getUser());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{username}")
                .buildAndExpand(body.username())
                .toUri();
        return ResponseEntity.created(location).body(body);
    }
}