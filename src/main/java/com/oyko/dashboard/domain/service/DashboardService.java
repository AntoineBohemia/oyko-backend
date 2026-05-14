package com.oyko.dashboard.domain.service;

import com.oyko.account.domain.entity.Account;
import com.oyko.account.domain.service.AccountService;
import com.oyko.auth.domain.entity.User;
import com.oyko.auth.domain.service.AuthService;
import com.oyko.category.domain.entity.Category;
import com.oyko.category.domain.service.CategoryService;
import com.oyko.patrimony.domain.service.InvestmentService;
import com.oyko.patrimony.domain.service.LiabilityService;
import com.oyko.recurring.domain.entity.RecurringCharge;
import com.oyko.recurring.domain.service.RecurringChargeService;
import com.oyko.transaction.domain.entity.Transaction;
import com.oyko.transaction.domain.service.TransactionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final AuthService authService;
    private final AccountService accountService;
    private final CategoryService categoryService;
    private final RecurringChargeService recurringChargeService;
    private final TransactionService transactionService;
    private final InvestmentService investmentService;
    private final LiabilityService liabilityService;

    public DashboardService(AuthService authService, AccountService accountService,
                             CategoryService categoryService, RecurringChargeService recurringChargeService,
                             TransactionService transactionService, InvestmentService investmentService,
                             LiabilityService liabilityService) {
        this.authService = authService;
        this.accountService = accountService;
        this.categoryService = categoryService;
        this.recurringChargeService = recurringChargeService;
        this.transactionService = transactionService;
        this.investmentService = investmentService;
        this.liabilityService = liabilityService;
    }

    public record DashboardData(
        User profile,
        List<Account> comptes,
        List<Category> categories,
        List<RecurringCharge> chargesFixes,
        List<Transaction> transactions,
        PatrimonyTotals patrimoine
    ) {
    }

    public record PatrimonyTotals(long totalAssetsCents, long totalLiabilitiesCents, long valeurNetteCents) {
    }

    public DashboardData getDashboard(UUID userId) {
        var profile = authService.getCurrentUser(userId);
        var comptes = accountService.listAccounts(userId);
        var categories = categoryService.listCategories(userId);
        var chargesFixes = recurringChargeService.listCharges(userId);

        var txPage = transactionService.listTransactions(
            userId, null, null, null, null, null, null, 10, 0);

        long totalAccountsCents = comptes.stream().mapToLong(a -> a.balanceCents()).sum();

        var investments = investmentService.listInvestments(userId);
        long totalAssets = totalAccountsCents + investments.stream().mapToLong(i -> i.currentValueCents()).sum();

        var liabilities = liabilityService.listLiabilities(userId);
        long totalLiabilities = liabilities.stream().mapToLong(l -> l.currentAmountCents()).sum();

        return new DashboardData(
            profile, comptes, categories, chargesFixes, txPage.transactions(),
            new PatrimonyTotals(totalAssets, totalLiabilities, totalAssets - totalLiabilities)
        );
    }
}
