package com.oyko.budget.presentation.rest;

import com.oyko.budget.domain.service.BudgetService;
import com.oyko.budget.presentation.api.response.BudgetResponse;
import com.oyko.recurring.domain.entity.Frequency;
import com.oyko.transaction.domain.entity.TransactionType;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping(path = "/api/v1/budget", produces = MediaType.APPLICATION_JSON_VALUE)
public class BudgetResource {

    private final BudgetService budgetService;

    public BudgetResource(BudgetService budgetService) {
        this.budgetService = budgetService;
    }

    @GetMapping
    @Operation(summary = "Get monthly budget overview (defaults to current month)")
    public BudgetResponse getBudget(@AuthenticationPrincipal UUID userId,
                                    @RequestParam(required = false) Integer month,
                                    @RequestParam(required = false) Integer year) {
        if (month == null || month == 0) month = LocalDate.now().getMonthValue();
        if (year == null || year == 0) year = LocalDate.now().getYear();

        var data = budgetService.getBudget(userId, month, year);

        BigDecimal revenusMois = data.profile().monthlyIncomeCents() != null
            ? BigDecimal.valueOf(data.profile().monthlyIncomeCents()).movePointLeft(2)
            : BigDecimal.ZERO;

        var enveloppes = data.enveloppes().stream()
            .map(c -> new BudgetResponse.Enveloppe(
                c.id(), c.name(), c.icon(), c.color(),
                BigDecimal.valueOf(c.monthlyBudgetCents()).movePointLeft(2)
            ))
            .toList();

        var chargesFixes = data.chargesFixes().stream()
            .map(cf -> new BudgetResponse.ChargeFix(
                cf.charge().id(),
                cf.charge().name(),
                BigDecimal.valueOf(cf.charge().amountCents()).movePointLeft(2),
                mapFrequency(cf.charge().frequency()),
                cf.preleve()
            ))
            .toList();

        var transactions = data.transactions().stream()
            .map(t -> new BudgetResponse.TransactionSummary(
                t.id(), t.label(),
                BigDecimal.valueOf(t.amountCents()).movePointLeft(2),
                t.transactionDate(),
                mapTxType(t.transactionType(), t.amountCents())
            ))
            .toList();

        return new BudgetResponse(
            new BudgetResponse.ProfileSummary(data.profile().id(), data.profile().firstName(), data.profile().lastName()),
            revenusMois,
            enveloppes,
            chargesFixes,
            transactions,
            BigDecimal.valueOf(data.totalChargesFixesCents()).movePointLeft(2)
        );
    }

    private String mapFrequency(Frequency frequency) {
        return switch (frequency) {
            case MONTHLY -> "mensuel";
            case QUARTERLY -> "trimestriel";
            case SEMI_ANNUAL -> "semestriel";
            case ANNUAL -> "annuel";
        };
    }

    private String mapTxType(TransactionType type, long amountCents) {
        if (type == TransactionType.RECURRING) return "fixe";
        if (type == TransactionType.TRANSFER) return "virement";
        if (amountCents < 0) return "depense";
        if (amountCents > 0) return "revenu";
        return "autre";
    }
}
