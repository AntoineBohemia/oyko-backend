package com.oyko.patrimony.presentation.api.response;

import java.math.BigDecimal;
import java.util.List;

public record LiabilityListResponse(
    List<LiabilityResponse> dettes,
    Totals totaux
) {

    public record Totals(BigDecimal totalCapitalRestant, BigDecimal totalMensualites) {
    }
}
