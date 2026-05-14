package com.oyko.dashboard.presentation.rest;

import com.oyko.account.domain.entity.AccountType;
import com.oyko.dashboard.domain.service.DashboardService;
import com.oyko.dashboard.presentation.api.response.DashboardResponse;
import com.oyko.recurring.domain.entity.Frequency;
import com.oyko.transaction.domain.entity.Transaction;
import com.oyko.transaction.domain.entity.TransactionType;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.UUID;

@RestController
@RequestMapping(path = "/api/v1/dashboard", produces = MediaType.APPLICATION_JSON_VALUE)
public class DashboardResource {

    private final DashboardService dashboardService;

    public DashboardResource(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    @Operation(summary = "Get full dashboard overview")
    public DashboardResponse getDashboard(@AuthenticationPrincipal UUID userId) {
        var data = dashboardService.getDashboard(userId);

        var profile = new DashboardResponse.ProfileSummary(
            data.profile().id(),
            data.profile().firstName(),
            data.profile().lastName(),
            data.profile().monthlyIncomeCents() != null
                ? BigDecimal.valueOf(data.profile().monthlyIncomeCents()).movePointLeft(2) : null
        );

        var comptes = data.comptes().stream()
            .map(a -> new DashboardResponse.AccountSummary(
                a.id(), a.name(), a.bankName(),
                mapAccountType(a.accountType()),
                BigDecimal.valueOf(a.balanceCents()).movePointLeft(2)
            ))
            .toList();

        var categories = data.categories().stream()
            .map(c -> new DashboardResponse.CategorySummary(
                c.id(), c.name(), c.icon(), c.color(),
                c.income() ? "revenu" : "depense"
            ))
            .toList();

        var chargesFixes = data.chargesFixes().stream()
            .map(c -> new DashboardResponse.ChargeFixeSummary(
                c.id(), c.name(),
                BigDecimal.valueOf(c.amountCents()).movePointLeft(2),
                mapFrequency(c.frequency()),
                c.nextOccurrenceDate()
            ))
            .toList();

        var transactions = data.transactions().stream()
            .map(t -> new DashboardResponse.TransactionSummary(
                t.id(), t.label(),
                BigDecimal.valueOf(t.amountCents()).movePointLeft(2),
                t.transactionDate(),
                mapTransactionType(t),
                t.categoryId()
            ))
            .toList();

        var patrimoine = new DashboardResponse.PatrimoineSummary(
            BigDecimal.valueOf(data.patrimoine().totalAssetsCents()).movePointLeft(2),
            BigDecimal.valueOf(data.patrimoine().totalLiabilitiesCents()).movePointLeft(2),
            BigDecimal.valueOf(data.patrimoine().valeurNetteCents()).movePointLeft(2)
        );

        return new DashboardResponse(profile, comptes, categories, chargesFixes, transactions, patrimoine);
    }

    private String mapAccountType(AccountType type) {
        return switch (type) {
            case CHECKING -> "courant";
            case SAVINGS -> "epargne";
            case CREDIT_CARD -> "carte_credit";
            case CASH -> "cash";
            case INVESTMENT -> "investissement";
            case LOAN -> "pret";
            case OTHER -> "autre";
        };
    }

    private String mapTransactionType(Transaction tx) {
        if (tx.transactionType() == TransactionType.RECURRING) return "fixe";
        if (tx.transactionType() == TransactionType.TRANSFER) return "virement";
        if (tx.amountCents() < 0) return "depense";
        if (tx.amountCents() > 0) return "revenu";
        return "autre";
    }

    private String mapFrequency(Frequency frequency) {
        return switch (frequency) {
            case MONTHLY -> "mensuel";
            case QUARTERLY -> "trimestriel";
            case SEMI_ANNUAL -> "semestriel";
            case ANNUAL -> "annuel";
        };
    }
}
