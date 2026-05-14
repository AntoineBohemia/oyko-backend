package com.oyko.auth.presentation.api.request;

import jakarta.validation.constraints.DecimalMin;

import java.math.BigDecimal;

public record UpdateProfileRequest(
    String prenom,
    String nom,
    @DecimalMin("0") BigDecimal revenusMensuels,
    @DecimalMin("0") BigDecimal objectifEpargne,
    String modeGestion
) {
}
