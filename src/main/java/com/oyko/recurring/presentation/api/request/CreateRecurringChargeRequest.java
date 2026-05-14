package com.oyko.recurring.presentation.api.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record CreateRecurringChargeRequest(
    @NotBlank String nom,
    String description,
    @NotNull @DecimalMin("0.01") BigDecimal montant,
    @NotBlank String frequence,
    Integer jourDuMois,
    Integer moisDeLAnnee,
    UUID categorieId,
    UUID compteId,
    LocalDate dateDebut,
    LocalDate dateFin,
    String notes
) {
}
