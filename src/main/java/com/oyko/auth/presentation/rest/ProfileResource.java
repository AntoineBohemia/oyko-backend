package com.oyko.auth.presentation.rest;

import com.oyko.auth.domain.service.AuthService;
import com.oyko.auth.presentation.api.request.ResetDataRequest;
import com.oyko.auth.presentation.api.request.UpdateProfileRequest;
import com.oyko.auth.presentation.api.response.MeResponse;
import com.oyko.auth.presentation.api.response.ProfileResponse;
import com.oyko.shared.presentation.api.response.MessageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.UUID;

@RestController
@RequestMapping(path = "/api/v1", produces = MediaType.APPLICATION_JSON_VALUE)
public class ProfileResource {

    private final AuthService authService;

    public ProfileResource(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/me")
    @Operation(summary = "Get current user summary")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "OK"),
        @ApiResponse(responseCode = "401", description = "Authentication required")
    })
    public MeResponse getCurrentUser(@AuthenticationPrincipal UUID userId) {
        var user = authService.getCurrentUser(userId);
        return new MeResponse(user.id(), user.email(), user.firstName(), user.lastName(), user.onboardingCompleted());
    }

    @GetMapping("/profile")
    @Operation(summary = "Get full user profile")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "OK"),
        @ApiResponse(responseCode = "401", description = "Authentication required")
    })
    public ProfileResponse getProfile(@AuthenticationPrincipal UUID userId) {
        var user = authService.getCurrentUser(userId);
        return new ProfileResponse(
            user.id(),
            user.email(),
            user.firstName(),
            user.lastName(),
            centsToEuros(user.monthlyIncomeCents()),
            centsToEuros(user.savingsGoalCents()),
            mapManagementModeToFrench(user.managementMode()),
            user.onboardingCompleted()
        );
    }

    @PutMapping("/profile")
    @Operation(summary = "Update user profile")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Profile updated"),
        @ApiResponse(responseCode = "400", description = "Validation error"),
        @ApiResponse(responseCode = "401", description = "Authentication required")
    })
    public ProfileResponse updateProfile(@AuthenticationPrincipal UUID userId,
                                         @Valid @RequestBody UpdateProfileRequest request) {
        var user = authService.updateProfile(userId, request.prenom(), request.nom(),
            request.revenusMensuels(), request.objectifEpargne(), request.modeGestion());
        return new ProfileResponse(
            user.id(),
            user.email(),
            user.firstName(),
            user.lastName(),
            centsToEuros(user.monthlyIncomeCents()),
            centsToEuros(user.savingsGoalCents()),
            mapManagementModeToFrench(user.managementMode()),
            user.onboardingCompleted()
        );
    }

    @PostMapping("/profile/reset")
    @Operation(summary = "Reset all user data")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Data reset"),
        @ApiResponse(responseCode = "400", description = "Invalid password"),
        @ApiResponse(responseCode = "401", description = "Authentication required")
    })
    public MessageResponse resetData(@AuthenticationPrincipal UUID userId,
                                     @Valid @RequestBody ResetDataRequest request) {
        authService.resetData(userId, request.password());
        return new MessageResponse("Données réinitialisées");
    }

    private BigDecimal centsToEuros(Long cents) {
        if (cents == null) return null;
        return BigDecimal.valueOf(cents).movePointLeft(2);
    }

    private String mapManagementModeToFrench(String dbMode) {
        if (dbMode == null) return null;
        return switch (dbMode) {
            case "BUDGET_ONLY" -> "budget";
            case "PATRIMONY_ONLY" -> "patrimoine";
            case "FULL" -> "complet";
            default -> dbMode;
        };
    }
}
