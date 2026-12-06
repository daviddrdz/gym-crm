package com.davidrdz.gymcrm.web.controller;

import com.davidrdz.gymcrm.web.OpenApiDefinition;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Credential verification")
@SecurityRequirement(name = OpenApiDefinition.BASIC_AUTH)
public class AuthController {

    @GetMapping("/login")
    @Operation(summary = "Log in",
            description = "Verifies the username and password sent in the Authorization header (HTTP Basic). "
                    + "Returns 200 with an empty body when the credentials are valid.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Valid credentials", content = @Content),
            @ApiResponse(responseCode = "401", description = "Missing or invalid credentials",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<Void> login() {
        return ResponseEntity.ok().build();
    }
}