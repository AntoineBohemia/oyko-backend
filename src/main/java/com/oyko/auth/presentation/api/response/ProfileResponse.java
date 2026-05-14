package com.oyko.auth.presentation.api.response;

import java.math.BigDecimal;
import java.util.UUID;

public record ProfileResponse(
    UUID id,
    String email,
    String prenom,
    String nom,
    BigDecimal revenusMensuels,
    BigDecimal objectifEpargne,
    String modeGestion,
    boolean onboardingCompleted
) {
}
