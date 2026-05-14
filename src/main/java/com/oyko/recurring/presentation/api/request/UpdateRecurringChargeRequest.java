package com.oyko.recurring.presentation.api.request;

import jakarta.validation.constraints.DecimalMin;

import java.math.BigDecimal;
import java.util.UUID;

public record UpdateRecurringChargeRequest(
    String nom,
    String description,
    @DecimalMin("0.01") BigDecimal montant,
    String frequence,
    Integer jourDuMois,
    Integer moisDeLAnnee,
    UUID categorieId,
    UUID compteId,
    String notes
) {
}
