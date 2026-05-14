package com.oyko.dashboard.presentation.api.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record DashboardResponse(
    ProfileSummary profile,
    List<AccountSummary> comptes,
    List<CategorySummary> categories,
    List<ChargeFixeSummary> chargesFixes,
    List<TransactionSummary> transactions,
    PatrimoineSummary patrimoine
) {

    public record ProfileSummary(UUID id, String prenom, String nom, BigDecimal revenusMensuels) {
    }

    public record AccountSummary(UUID id, String nom, String banque, String type, BigDecimal solde) {
    }

    public record CategorySummary(UUID id, String nom, String icone, String couleur, String type) {
    }

    public record ChargeFixeSummary(UUID id, String nom, BigDecimal montant, String frequence, LocalDate prochainPrelevement) {
    }

    public record TransactionSummary(UUID id, String description, BigDecimal montant, LocalDate date, String type, UUID categorieId) {
    }

    public record PatrimoineSummary(BigDecimal totalActifs, BigDecimal totalDettes, BigDecimal valeurNette) {
    }
}
