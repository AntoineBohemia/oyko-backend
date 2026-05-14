package com.oyko.patrimony.presentation.api.request;

import jakarta.validation.constraints.DecimalMin;

import java.math.BigDecimal;

public record UpdateInvestmentRequest(
    String nom,
    String ticker,
    String type,
    String plateforme,
    BigDecimal quantite,
    @DecimalMin("0") BigDecimal prixAchatUnitaire,
    @DecimalMin("0") BigDecimal montantAchat,
    @DecimalMin("0") BigDecimal prixActuel,
    String notes
) {
}
