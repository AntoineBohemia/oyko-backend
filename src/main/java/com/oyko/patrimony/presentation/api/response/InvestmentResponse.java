package com.oyko.patrimony.presentation.api.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record InvestmentResponse(
    UUID id,
    String nom,
    String ticker,
    String type,
    String plateforme,
    BigDecimal quantite,
    BigDecimal prixAchatUnitaire,
    BigDecimal valeurActuelle,
    BigDecimal valeurAchat,
    BigDecimal plusValue,
    BigDecimal plusValuePercent,
    LocalDate dateAchat,
    String notes
) {
}
