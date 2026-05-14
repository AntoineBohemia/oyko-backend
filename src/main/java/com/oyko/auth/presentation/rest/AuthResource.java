package com.oyko.auth.presentation.rest;

import com.oyko.auth.domain.service.AuthService;
import com.oyko.auth.presentation.api.request.LoginRequest;
import com.oyko.auth.presentation.api.request.RefreshRequest;
import com.oyko.auth.presentation.api.request.RegisterRequest;
import com.oyko.auth.presentation.api.response.MeResponse;
import com.oyko.auth.presentation.api.response.TokenResponse;
import com.oyko.shared.presentation.api.response.MessageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/v1/auth", produces = MediaType.APPLICATION_JSON_VALUE)
public class AuthResource {

    private final AuthService authService;

    public AuthResource(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirements(value = {})
    @Operation(summary = "Register a new user")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "User created"),
        @ApiResponse(responseCode = "400", description = "Validation error"),
        @ApiResponse(responseCode = "409", description = "Email already exists")
    })
    public MessageResponse register(@Valid @RequestBody RegisterRequest request) {
        authService.register(request.email(), request.password(), request.prenom(), request.nom());
        return new MessageResponse("Vérifiez votre email");
    }

    @PostMapping("/login")
    @SecurityRequirements(value = {})
    @Operation(summary = "Authenticate and get tokens")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Login successful"),
        @ApiResponse(responseCode = "401", description = "Invalid credentials"),
        @ApiResponse(responseCode = "403", description = "Email not verified")
    })
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        var result = authService.login(request.email(), request.password());
        return toTokenResponse(result);
    }

    @PostMapping("/refresh")
    @SecurityRequirements(value = {})
    @Operation(summary = "Refresh access token")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Tokens refreshed"),
        @ApiResponse(responseCode = "400", description = "Invalid or expired refresh token")
    })
    public TokenResponse refreshTokens(@Valid @RequestBody RefreshRequest request) {
        var result = authService.refresh(request.refreshToken());
        return toTokenResponse(result);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirements(value = {})
    @Operation(summary = "Revoke refresh token")
    public void logout(@RequestBody RefreshRequest request) {
        authService.logout(request.refreshToken());
    }

    @GetMapping("/verify")
    @SecurityRequirements(value = {})
    @Operation(summary = "Verify email address")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Email verified"),
        @ApiResponse(responseCode = "400", description = "Invalid token"),
        @ApiResponse(responseCode = "410", description = "Token expired")
    })
    public MessageResponse verifyEmail(@RequestParam String token) {
        authService.verifyEmail(token);
        return new MessageResponse("Email vérifié avec succès");
    }

    @PostMapping("/auto-verify")
    @SecurityRequirements(value = {})
    @Operation(summary = "Auto-verify email (dev/demo only)")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Email verified"),
        @ApiResponse(responseCode = "404", description = "User not found")
    })
    public MessageResponse autoVerify(@RequestBody java.util.Map<String, String> body) {
        authService.autoVerifyEmail(body.get("email"));
        return new MessageResponse("Email vérifié automatiquement");
    }

    @PostMapping("/resend-verification")
    @SecurityRequirements(value = {})
    @Operation(summary = "Resend verification email")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "If email exists and is not verified, a verification email is sent"),
        @ApiResponse(responseCode = "429", description = "Too many requests")
    })
    public MessageResponse resendVerification(@RequestBody java.util.Map<String, String> body) {
        authService.resendVerification(body.get("email"));
        return new MessageResponse("Si cette adresse existe, un email a été envoyé.");
    }

    private TokenResponse toTokenResponse(AuthService.LoginResult result) {
        var user = result.user();
        var meResponse = new MeResponse(
            user.id(), user.email(), user.firstName(), user.lastName(), user.onboardingCompleted()
        );
        return new TokenResponse(meResponse, result.accessToken(), result.refreshToken());
    }
}
