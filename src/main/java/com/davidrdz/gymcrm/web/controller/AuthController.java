package com.davidrdz.gymcrm.web.controller;

import com.davidrdz.gymcrm.facade.GymCrmFacade;
import com.davidrdz.gymcrm.web.dto.LoginRequest;
import com.davidrdz.gymcrm.web.dto.TokenResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Login and token issuing")
public class AuthController {
    private final GymCrmFacade facade;

    public AuthController(GymCrmFacade facade) {
        this.facade = facade;
    }

    @PostMapping("/login")
    @Operation(summary = "Log in",
            description = "Verifies the username and password and returns a JWT. Send it in the "
                    + "Authorization header as 'Bearer <token>'. Does not require authentication.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Valid credentials"),
            @ApiResponse(responseCode = "400", description = "Invalid request data",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Wrong username or password",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "429",
                    description = "Too many failed attempts: the user is blocked for 5 minutes. See the Retry-After header",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return new TokenResponse(facade.login(request.username(), request.password()));
    }
}