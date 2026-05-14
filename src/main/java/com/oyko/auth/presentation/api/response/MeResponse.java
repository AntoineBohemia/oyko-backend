package com.oyko.auth.presentation.api.response;

import java.util.UUID;

public record MeResponse(
    UUID id,
    String email,
    String prenom,
    String nom,
    boolean onboardingCompleted
) {
}
