package com.oyko.recurring.presentation.api.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record RecurringChargeListResponse(
    List<RecurringChargeResponse> chargesFixes,
    List<TimelineEntry> timeline,
    List<CategoryBreakdown> repartitionCategories,
    Totals totaux
) {

    public record TimelineEntry(LocalDate date, String nom, BigDecimal montant) {
    }

    public record CategoryBreakdown(UUID categorieId, String categorieNom, BigDecimal coutMensuel) {
    }

    public record Totals(BigDecimal totalMensuel, BigDecimal totalAnnuel) {
    }
}
