package com.oyko.dashboard;

import com.oyko.account.domain.entity.Account;
import com.oyko.account.domain.entity.AccountType;
import com.oyko.account.domain.service.AccountService;
import com.oyko.auth.domain.entity.User;
import com.oyko.auth.domain.service.AuthService;
import com.oyko.category.domain.service.CategoryService;
import com.oyko.dashboard.domain.service.DashboardService;
import com.oyko.patrimony.domain.entity.AssetType;
import com.oyko.patrimony.domain.entity.Investment;
import com.oyko.patrimony.domain.entity.Liability;
import com.oyko.patrimony.domain.entity.LiabilityType;
import com.oyko.patrimony.domain.service.InvestmentService;
import com.oyko.patrimony.domain.service.LiabilityService;
import com.oyko.recurring.domain.service.RecurringChargeService;
import com.oyko.transaction.domain.service.TransactionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DashboardServiceTest {

    private DashboardService dashboardService;

    private static final UUID USER_ID = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        var authService = mock(AuthService.class);
        var accountService = mock(AccountService.class);
        var categoryService = mock(CategoryService.class);
        var recurringChargeService = mock(RecurringChargeService.class);
        var transactionService = mock(TransactionService.class);
        var investmentService = mock(InvestmentService.class);
        var liabilityService = mock(LiabilityService.class);

        dashboardService = new DashboardService(authService, accountService, categoryService,
            recurringChargeService, transactionService, investmentService, liabilityService);

        var user = new User(USER_ID, "test@oyko.space", "Test", "User", 300000L, null, null, true, Instant.now());
        when(authService.getCurrentUser(USER_ID)).thenReturn(user);

        var account = new Account(UUID.randomUUID(), USER_ID, "Compte", "BNP", AccountType.CHECKING, null, 500000L, true, true, Instant.now());
        when(accountService.listAccounts(USER_ID)).thenReturn(List.of(account));
        when(categoryService.listCategories(USER_ID)).thenReturn(List.of());
        when(recurringChargeService.listCharges(USER_ID)).thenReturn(List.of());
        when(transactionService.listTransactions(eq(USER_ID), any(), any(), any(), any(), any(), any(), anyInt(), anyInt()))
            .thenReturn(new TransactionService.TransactionPage(List.of(), 0, 10, 0));

        var inv = new Investment(UUID.randomUUID(), USER_ID, "ETF", AssetType.ETF, null, null, 50000L, 60000L, null, null, null, null, null, Instant.now());
        when(investmentService.listInvestments(USER_ID)).thenReturn(List.of(inv));

        var liab = new Liability(UUID.randomUUID(), USER_ID, "Prêt", LiabilityType.MORTGAGE, "BNP", 20000000L, 15000000L, 325, 120000L, null, null, 5, true, null, Instant.now());
        when(liabilityService.listLiabilities(USER_ID)).thenReturn(List.of(liab));
    }

    @Test
    void shouldAggregateAllData() {
        var result = dashboardService.getDashboard(USER_ID);

        assertThat(result.profile().firstName()).isEqualTo("Test");
        assertThat(result.comptes()).hasSize(1);
        assertThat(result.patrimoine().totalAssetsCents()).isEqualTo(560000L);
        assertThat(result.patrimoine().totalLiabilitiesCents()).isEqualTo(15000000L);
        assertThat(result.patrimoine().valeurNetteCents()).isEqualTo(560000L - 15000000L);
    }

    @Test
    void shouldHandleEmptyUser() {
        var authService = mock(AuthService.class);
        var accountService = mock(AccountService.class);
        var categoryService = mock(CategoryService.class);
        var recurringChargeService = mock(RecurringChargeService.class);
        var transactionService = mock(TransactionService.class);
        var investmentService = mock(InvestmentService.class);
        var liabilityService = mock(LiabilityService.class);

        var service = new DashboardService(authService, accountService, categoryService,
            recurringChargeService, transactionService, investmentService, liabilityService);

        var user = new User(USER_ID, "new@oyko.space", "New", "User", null, null, null, false, Instant.now());
        when(authService.getCurrentUser(USER_ID)).thenReturn(user);
        when(accountService.listAccounts(USER_ID)).thenReturn(List.of());
        when(categoryService.listCategories(USER_ID)).thenReturn(List.of());
        when(recurringChargeService.listCharges(USER_ID)).thenReturn(List.of());
        when(transactionService.listTransactions(eq(USER_ID), any(), any(), any(), any(), any(), any(), anyInt(), anyInt()))
            .thenReturn(new TransactionService.TransactionPage(List.of(), 0, 10, 0));
        when(investmentService.listInvestments(USER_ID)).thenReturn(List.of());
        when(liabilityService.listLiabilities(USER_ID)).thenReturn(List.of());

        var result = service.getDashboard(USER_ID);

        assertThat(result.comptes()).isEmpty();
        assertThat(result.patrimoine().valeurNetteCents()).isEqualTo(0L);
    }
}
