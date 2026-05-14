package com.oyko.budget.domain.service;

import com.oyko.auth.domain.service.AuthService;
import com.oyko.category.domain.service.CategoryService;
import com.oyko.recurring.domain.entity.RecurringCharge;
import com.oyko.recurring.domain.service.RecurringChargeService;
import com.oyko.transaction.domain.service.TransactionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class BudgetService {

    private final AuthService authService;
    private final CategoryService categoryService;
    private final RecurringChargeService recurringChargeService;
    private final TransactionService transactionService;

    public BudgetService(AuthService authService,
                          CategoryService categoryService,
                          RecurringChargeService recurringChargeService,
                          TransactionService transactionService) {
        this.authService = authService;
        this.categoryService = categoryService;
        this.recurringChargeService = recurringChargeService;
        this.transactionService = transactionService;
    }

    public record BudgetData(
        com.oyko.auth.domain.entity.User profile,
        java.util.List<com.oyko.category.domain.entity.Category> enveloppes,
        java.util.List<ChargeFixeData> chargesFixes,
        java.util.List<com.oyko.transaction.domain.entity.Transaction> transactions,
        long totalChargesFixesCents
    ) {
    }

    public record ChargeFixeData(RecurringCharge charge, boolean preleve) {
    }

    public BudgetData getBudget(UUID userId, int month, int year) {
        var profile = authService.getCurrentUser(userId);

        var categories = categoryService.listCategories(userId).stream()
            .filter(c -> !c.income() && c.monthlyBudgetCents() != null)
            .toList();

        var allCharges = recurringChargeService.listCharges(userId);
        var activeCharges = allCharges.stream().filter(RecurringCharge::active).toList();

        var today = LocalDate.now();
        var chargesFixes = activeCharges.stream()
            .map(c -> {
                boolean preleve = today.getYear() == year && today.getMonthValue() == month
                    && c.dayOfMonth() != null && c.dayOfMonth() <= today.getDayOfMonth();
                return new ChargeFixeData(c, preleve);
            })
            .toList();

        var ym = YearMonth.of(year, month);
        var startDate = ym.atDay(1);
        var endDate = ym.atEndOfMonth();
        var txPage = transactionService.listTransactions(
            userId, null, startDate, endDate, null, null, null, 1000, 0);

        long totalChargesFixesCents = activeCharges.stream()
            .mapToLong(c -> c.amountCents())
            .sum();

        return new BudgetData(profile, categories, chargesFixes, txPage.transactions(), totalChargesFixesCents);
    }
}
