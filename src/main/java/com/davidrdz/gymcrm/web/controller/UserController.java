package com.davidrdz.gymcrm.web.controller;

import com.davidrdz.gymcrm.facade.GymCrmFacade;
import com.davidrdz.gymcrm.web.OpenApiDefinition;
import com.davidrdz.gymcrm.web.dto.ChangePasswordRequest;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Users", description = "Operations common to trainees and trainers")
@SecurityRequirement(name = OpenApiDefinition.BEARER_AUTH)
public class UserController {
    private final GymCrmFacade facade;

    public UserController(GymCrmFacade facade) {
        this.facade = facade;
    }

    @PutMapping("/{username}/password")
    @Operation(summary = "Change password",
            description = "Replaces the password of the authenticated user after verifying the old one. "
                    + "Tokens already issued stay valid until they expire or the user logs out. "
                    + "Wrong old passwords count towards the login block.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Password changed", content = @Content),
            @ApiResponse(responseCode = "400", description = "Invalid request data",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Missing or invalid credentials, or wrong old password",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Trying to change another user's password",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "429", description = "Too many failed attempts: the user is blocked for 5 minutes",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<Void> changePassword(
            @Parameter(description = "Username of the authenticated user", example = "Jane.Doe")
            @PathVariable String username,
            @Valid @RequestBody ChangePasswordRequest request) {
        facade.changePassword(username, request.oldPassword(), request.newPassword());
        return ResponseEntity.ok().build();
    }
}