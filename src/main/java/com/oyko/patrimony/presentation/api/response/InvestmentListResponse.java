package com.oyko.patrimony.presentation.api.response;

import java.math.BigDecimal;
import java.util.List;

public record InvestmentListResponse(
    List<InvestmentResponse> investissements,
    Totals totaux,
    List<TypeBreakdown> repartitionParType
) {

    public record Totals(BigDecimal valeurTotale, BigDecimal totalInvesti,
                          BigDecimal plusValueTotale, BigDecimal plusValuePercent) {
    }

    public record TypeBreakdown(String type, BigDecimal valeur, BigDecimal pourcentage) {
    }
}
