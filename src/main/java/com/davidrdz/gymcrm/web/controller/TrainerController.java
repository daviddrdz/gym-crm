package com.davidrdz.gymcrm.web.controller;

import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.User;
import com.davidrdz.gymcrm.facade.GymCrmFacade;
import com.davidrdz.gymcrm.service.Registered;
import com.davidrdz.gymcrm.web.OpenApiDefinition;
import com.davidrdz.gymcrm.web.dto.RegistrationResponse;
import com.davidrdz.gymcrm.web.dto.StatusUpdateRequest;
import com.davidrdz.gymcrm.web.dto.TrainerProfileResponse;
import com.davidrdz.gymcrm.web.dto.TrainerRegistrationRequest;
import com.davidrdz.gymcrm.web.dto.TrainerTrainingResponse;
import com.davidrdz.gymcrm.web.dto.TrainerUpdateRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/trainers")
@Tag(name = "Trainers", description = "Trainer registration and profile management")
public class TrainerController {
    private final GymCrmFacade facade;

    public TrainerController(GymCrmFacade facade) {
        this.facade = facade;
    }

    @PostMapping
    @Operation(summary = "Register a new trainer",
            description = "Creates a trainer profile and returns the generated username and password plus a JWT "
                    + "to send as Bearer token. The password is shown only once. Does not require authentication.")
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
        Registered<Trainer> registered = facade.createTrainer(request.toEntity());
        User user = registered.profile().getUser();
        RegistrationResponse body = RegistrationResponse.from(
                user, registered.rawPassword(), facade.issueToken(user.getUsername()));
        return ResponseEntity.created(Locations.ofChild(body.username())).body(body);
    }

    @GetMapping("/{username}")
    @SecurityRequirement(name = OpenApiDefinition.BEARER_AUTH)
    @Operation(summary = "Get trainer profile")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Profile found"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid credentials",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Trying to access another user's profile",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Trainer not found",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public TrainerProfileResponse getProfile(
            @Parameter(description = "Trainer username", example = "John.Smith") @PathVariable String username) {
        return TrainerProfileResponse.from(facade.findTrainerByUsername(username));
    }

    @PutMapping("/{username}")
    @SecurityRequirement(name = OpenApiDefinition.BEARER_AUTH)
    @Operation(summary = "Update trainer profile",
            description = "Replaces the editable profile data. The username and the specialization cannot be changed.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Profile updated"),
            @ApiResponse(responseCode = "400", description = "Invalid request data",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Missing or invalid credentials",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Trying to update another user's profile",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Trainer not found",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public TrainerProfileResponse updateProfile(
            @Parameter(description = "Trainer username", example = "John.Smith") @PathVariable String username,
            @Valid @RequestBody TrainerUpdateRequest request) {
        return TrainerProfileResponse.from(facade.updateTrainer(username, request.toEntity()));
    }

    @PatchMapping("/{username}/status")
    @SecurityRequirement(name = OpenApiDefinition.BEARER_AUTH)
    @Operation(summary = "Activate or deactivate trainer",
            description = "Sets the activation status of the trainer. Not idempotent: "
                    + "requesting the status the profile already has returns 409. "
                    + "Inactive trainers are not offered as available trainers to trainees.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Status changed", content = @Content),
            @ApiResponse(responseCode = "400", description = "Invalid request data",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Missing or invalid credentials",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Trying to change another user's status",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Trainer not found",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "The trainer already has the requested status",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<Void> changeStatus(
            @Parameter(description = "Trainer username", example = "John.Smith") @PathVariable String username,
            @Valid @RequestBody StatusUpdateRequest request) {
        facade.changeTrainerStatus(username, request.isActive());
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{username}/trainings")
    @SecurityRequirement(name = OpenApiDefinition.BEARER_AUTH)
    @Operation(summary = "List trainer trainings",
            description = "Returns the trainings given by the trainer ordered by date. All filters are optional and combinable.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Trainings found",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = TrainerTrainingResponse.class)))),
            @ApiResponse(responseCode = "400", description = "Malformed date or 'periodFrom' after 'periodTo'",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Missing or invalid credentials",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Trying to access another user's data",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Trainer not found",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public List<TrainerTrainingResponse> getTrainings(
            @Parameter(description = "Trainer username", example = "John.Smith")
            @PathVariable String username,
            @Parameter(description = "Earliest training date, inclusive (yyyy-MM-dd)", example = "2026-01-01")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodFrom,
            @Parameter(description = "Latest training date, inclusive (yyyy-MM-dd)", example = "2026-03-31")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodTo,
            @Parameter(description = "Trainee first name (exact match)", example = "Jane")
            @RequestParam(required = false) String traineeName) {
        return facade.findTrainerTrainings(username, periodFrom, periodTo, traineeName).stream()
                .map(TrainerTrainingResponse::from)
                .toList();
    }
}
