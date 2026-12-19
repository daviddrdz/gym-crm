package com.davidrdz.gymcrm.web.controller;

import com.davidrdz.gymcrm.entity.Trainee;
import com.davidrdz.gymcrm.entity.User;
import com.davidrdz.gymcrm.facade.GymCrmFacade;
import com.davidrdz.gymcrm.service.Registered;
import com.davidrdz.gymcrm.web.OpenApiDefinition;
import com.davidrdz.gymcrm.web.dto.RegistrationResponse;
import com.davidrdz.gymcrm.web.dto.StatusUpdateRequest;
import com.davidrdz.gymcrm.web.dto.TraineeProfileResponse;
import com.davidrdz.gymcrm.web.dto.TraineeRegistrationRequest;
import com.davidrdz.gymcrm.web.dto.TraineeTrainingResponse;
import com.davidrdz.gymcrm.web.dto.TraineeUpdateRequest;
import com.davidrdz.gymcrm.web.dto.TrainerSummaryResponse;
import com.davidrdz.gymcrm.web.dto.TrainersUpdateRequest;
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
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/api/v1/trainees")
@Tag(name = "Trainees", description = "Trainee registration and profile management")
public class TraineeController {
    private final GymCrmFacade facade;

    public TraineeController(GymCrmFacade facade) {
        this.facade = facade;
    }

    @PostMapping
    @Operation(summary = "Register a new trainee",
            description = "Creates a trainee profile and returns the generated username and password plus a JWT "
                    + "to send as Bearer token. The password is shown only once. Does not require authentication.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Trainee registered"),
            @ApiResponse(responseCode = "400", description = "Invalid request data",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "A trainer with the same name is already registered",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<RegistrationResponse> register(@Valid @RequestBody TraineeRegistrationRequest request) {
        Registered<Trainee> registered = facade.createTrainee(request.toEntity());
        User user = registered.profile().getUser();
        RegistrationResponse body = RegistrationResponse.from(
                user, registered.rawPassword(), facade.issueToken(user.getUsername()));
        return ResponseEntity.created(Locations.ofChild(body.username())).body(body);
    }

    @GetMapping("/{username}")
    @SecurityRequirement(name = OpenApiDefinition.BEARER_AUTH)
    @Operation(summary = "Get trainee profile")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Profile found"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid credentials",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Trying to access another user's profile",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Trainee not found",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public TraineeProfileResponse getProfile(
            @Parameter(description = "Trainee username", example = "Jane.Doe") @PathVariable String username) {
        return TraineeProfileResponse.from(facade.findTraineeByUsername(username));
    }

    @PutMapping("/{username}")
    @SecurityRequirement(name = OpenApiDefinition.BEARER_AUTH)
    @Operation(summary = "Update trainee profile",
            description = "Replaces the editable profile data. The username cannot be changed.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Profile updated"),
            @ApiResponse(responseCode = "400", description = "Invalid request data",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Missing or invalid credentials",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Trying to update another user's profile",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Trainee not found",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public TraineeProfileResponse updateProfile(
            @Parameter(description = "Trainee username", example = "Jane.Doe") @PathVariable String username,
            @Valid @RequestBody TraineeUpdateRequest request) {
        return TraineeProfileResponse.from(facade.updateTrainee(username, request.toEntity()));
    }

    @DeleteMapping("/{username}")
    @SecurityRequirement(name = OpenApiDefinition.BEARER_AUTH)
    @Operation(summary = "Delete trainee profile",
            description = "Hard-deletes the trainee and, in cascade, all of their trainings.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Profile deleted", content = @Content),
            @ApiResponse(responseCode = "401", description = "Missing or invalid credentials",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Trying to delete another user's profile",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Trainee not found",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<Void> deleteProfile(
            @Parameter(description = "Trainee username", example = "Jane.Doe") @PathVariable String username) {
        facade.deleteTrainee(username);
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/{username}/status")
    @SecurityRequirement(name = OpenApiDefinition.BEARER_AUTH)
    @Operation(summary = "Activate or deactivate trainee",
            description = "Sets the activation status of the trainee. Not idempotent: "
                    + "requesting the status the profile already has returns 409.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Status changed", content = @Content),
            @ApiResponse(responseCode = "400", description = "Invalid request data",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Missing or invalid credentials",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Trying to change another user's status",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Trainee not found",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "The trainee already has the requested status",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<Void> changeStatus(
            @Parameter(description = "Trainee username", example = "Jane.Doe") @PathVariable String username,
            @Valid @RequestBody StatusUpdateRequest request) {
        facade.changeTraineeStatus(username, request.isActive());
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{username}/available-trainers")
    @SecurityRequirement(name = OpenApiDefinition.BEARER_AUTH)
    @Operation(summary = "List available trainers",
            description = "Returns the active trainers that are not assigned to the trainee, ordered by username.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Available trainers found",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = TrainerSummaryResponse.class)))),
            @ApiResponse(responseCode = "401", description = "Missing or invalid credentials",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Trying to access another user's data",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Trainee not found",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public List<TrainerSummaryResponse> getAvailableTrainers(
            @Parameter(description = "Trainee username", example = "Jane.Doe") @PathVariable String username) {
        return TrainerSummaryResponse.listOf(facade.findUnassignedTrainers(username));
    }

    @PutMapping("/{username}/trainers")
    @SecurityRequirement(name = OpenApiDefinition.BEARER_AUTH)
    @Operation(summary = "Replace trainee's trainers",
            description = "Replaces the whole list of trainers assigned to the trainee and returns the new list.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Trainers updated",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = TrainerSummaryResponse.class)))),
            @ApiResponse(responseCode = "400", description = "Invalid request data",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Missing or invalid credentials",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Trying to change another user's trainers",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Trainee or some trainer not found",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public List<TrainerSummaryResponse> updateTrainers(
            @Parameter(description = "Trainee username", example = "Jane.Doe") @PathVariable String username,
            @Valid @RequestBody TrainersUpdateRequest request) {
        return TrainerSummaryResponse.listOf(facade.updateTraineeTrainers(username, request.trainerUsernames()));
    }

    @GetMapping("/{username}/trainings")
    @SecurityRequirement(name = OpenApiDefinition.BEARER_AUTH)
    @Operation(summary = "List trainee trainings",
            description = "Returns the trainings of the trainee ordered by date. All filters are optional and combinable.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Trainings found",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = TraineeTrainingResponse.class)))),
            @ApiResponse(responseCode = "400", description = "Malformed date or 'periodFrom' after 'periodTo'",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Missing or invalid credentials",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Trying to access another user's data",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Trainee not found",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public List<TraineeTrainingResponse> getTrainings(
            @Parameter(description = "Trainee username", example = "Jane.Doe")
            @PathVariable String username,
            @Parameter(description = "Earliest training date, inclusive (yyyy-MM-dd)", example = "2026-01-01")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodFrom,
            @Parameter(description = "Latest training date, inclusive (yyyy-MM-dd)", example = "2026-03-31")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodTo,
            @Parameter(description = "Trainer first name (exact match)", example = "John")
            @RequestParam(required = false) String trainerName,
            @Parameter(description = "Training type name", example = "Fitness")
            @RequestParam(required = false) String trainingType) {
        return facade.findTraineeTrainings(username, periodFrom, periodTo, trainerName, trainingType).stream()
                .map(TraineeTrainingResponse::from)
                .toList();
    }
}