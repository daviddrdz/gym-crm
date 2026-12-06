package com.davidrdz.gymcrm.web.controller;

import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.facade.GymCrmFacade;
import com.davidrdz.gymcrm.web.dto.RegistrationResponse;
import com.davidrdz.gymcrm.web.dto.TrainerRegistrationRequest;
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
@RequestMapping("/api/v1/trainers")
@Tag(name = "Trainers", description = "Trainer registration and profile management")
public class TrainerController {
    private final GymCrmFacade facade;

    public TrainerController(GymCrmFacade facade) {
        this.facade = facade;
    }

    @PublicEndpoint
    @PostMapping
    @Operation(summary = "Register a new trainer",
            description = "Creates a trainer profile and returns the generated username and password. "
                    + "Does not require authentication.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Trainer registered"),
            @ApiResponse(responseCode = "400", description = "Invalid request data",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Specialization (training type) not found",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "A trainee with the same name is already registered",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<RegistrationResponse> register(@Valid @RequestBody TrainerRegistrationRequest request) {
        Trainer created = facade.createTrainer(request.toEntity());
        RegistrationResponse body = RegistrationResponse.from(created.getUser());
        return ResponseEntity.created(Locations.ofChild(body.username())).body(body);
    }
}
