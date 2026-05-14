package com.oyko.patrimony.presentation.api.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateLiabilityRequest(
    @NotBlank String nom,
    @NotBlank String type,
    String preteur,
    @NotNull @DecimalMin("0.01") BigDecimal capitalInitial,
    @NotNull @DecimalMin("0") BigDecimal capitalRestant,
    BigDecimal tauxInteret,
    @DecimalMin("0") BigDecimal mensualite,
    LocalDate dateDebut,
    LocalDate dateFin,
    Integer jourPrelevement,
    String notes
) {
}
