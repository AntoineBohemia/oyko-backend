package com.oyko.budget.presentation.api.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record BudgetResponse(
    ProfileSummary profile,
    BigDecimal revenusMois,
    List<Enveloppe> enveloppes,
    List<ChargeFix> chargesFixes,
    List<TransactionSummary> transactions,
    BigDecimal totalChargesFixes
) {

    public record ProfileSummary(UUID id, String prenom, String nom) {
    }

    public record Enveloppe(UUID categorieId, String nom, String icone, String couleur, BigDecimal budget) {
    }

    public record ChargeFix(UUID id, String nom, BigDecimal montant, String frequence, boolean estPreleve) {
    }

    public record TransactionSummary(UUID id, String description, BigDecimal montant, LocalDate date, String type) {
    }
}
