package com.oyko.patrimony.presentation.api.request;

import jakarta.validation.constraints.DecimalMin;

import java.math.BigDecimal;

public record UpdateLiabilityRequest(
    String nom,
    String type,
    String preteur,
    @DecimalMin("0.01") BigDecimal capitalInitial,
    @DecimalMin("0") BigDecimal capitalRestant,
    BigDecimal tauxInteret,
    @DecimalMin("0") BigDecimal mensualite,
    Integer jourPrelevement,
    String notes
) {
}
