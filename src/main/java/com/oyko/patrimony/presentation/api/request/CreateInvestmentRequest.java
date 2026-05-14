package com.oyko.patrimony.presentation.api.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateInvestmentRequest(
    @NotBlank String nom,
    String ticker,
    @NotBlank String type,
    String plateforme,
    BigDecimal quantite,
    @DecimalMin("0") BigDecimal prixAchatUnitaire,
    @DecimalMin("0") BigDecimal montantAchat,
    @NotNull @DecimalMin("0") BigDecimal prixActuel,
    LocalDate dateAchat,
    String notes
) {
}
