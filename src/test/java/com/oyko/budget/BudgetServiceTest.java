package com.oyko.budget;

import com.oyko.auth.domain.entity.User;
import com.oyko.auth.domain.service.AuthService;
import com.oyko.budget.domain.service.BudgetService;
import com.oyko.category.domain.entity.Category;
import com.oyko.category.domain.service.CategoryService;
import com.oyko.recurring.domain.entity.Frequency;
import com.oyko.recurring.domain.entity.RecurringCharge;
import com.oyko.recurring.domain.service.RecurringChargeService;
import com.oyko.transaction.domain.service.TransactionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BudgetServiceTest {

    private AuthService authService;
    private CategoryService categoryService;
    private RecurringChargeService recurringChargeService;
    private TransactionService transactionService;
    private BudgetService budgetService;

    private static final UUID USER_ID = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        authService = mock(AuthService.class);
        categoryService = mock(CategoryService.class);
        recurringChargeService = mock(RecurringChargeService.class);
        transactionService = mock(TransactionService.class);
        budgetService = new BudgetService(authService, categoryService, recurringChargeService, transactionService);
    }

    @Test
    void shouldBuildBudgetWithData() {
        var user = new User(USER_ID, "test@oyko.space", "Test", "User", 300000L, 50000L, "BUDGET_ONLY", true, Instant.now());
        when(authService.getCurrentUser(USER_ID)).thenReturn(user);

        var cat = new Category(UUID.randomUUID(), USER_ID, "Courses", "cart", "#FF0000", false, false, 30000L, 0, Instant.now());
        when(categoryService.listCategories(USER_ID)).thenReturn(List.of(cat));

        var charge = new RecurringCharge(UUID.randomUUID(), USER_ID, "Netflix", null, 1599L,
            Frequency.MONTHLY, 15, null, null, null, true, null, null,
            LocalDate.of(2026, 5, 15), null, Instant.now());
        when(recurringChargeService.listCharges(USER_ID)).thenReturn(List.of(charge));

        when(transactionService.listTransactions(eq(USER_ID), any(), any(), any(), any(), any(), any(), anyInt(), anyInt()))
            .thenReturn(new TransactionService.TransactionPage(List.of(), 0, 1000, 0));

        var result = budgetService.getBudget(USER_ID, 5, 2026);

        assertThat(result.profile().monthlyIncomeCents()).isEqualTo(300000L);
        assertThat(result.enveloppes()).hasSize(1);
        assertThat(result.chargesFixes()).hasSize(1);
        assertThat(result.totalChargesFixesCents()).isEqualTo(1599L);
    }

    @Test
    void shouldHandleEmptyUser() {
        var user = new User(USER_ID, "test@oyko.space", "Test", "User", null, null, null, false, Instant.now());
        when(authService.getCurrentUser(USER_ID)).thenReturn(user);
        when(categoryService.listCategories(USER_ID)).thenReturn(List.of());
        when(recurringChargeService.listCharges(USER_ID)).thenReturn(List.of());
        when(transactionService.listTransactions(eq(USER_ID), any(), any(), any(), any(), any(), any(), anyInt(), anyInt()))
            .thenReturn(new TransactionService.TransactionPage(List.of(), 0, 1000, 0));

        var result = budgetService.getBudget(USER_ID, 5, 2026);

        assertThat(result.profile().monthlyIncomeCents()).isNull();
        assertThat(result.enveloppes()).isEmpty();
        assertThat(result.chargesFixes()).isEmpty();
        assertThat(result.totalChargesFixesCents()).isEqualTo(0L);
    }

    @Test
    void shouldCalculateEstPreleveCorrectly() {
        var user = new User(USER_ID, "test@oyko.space", "Test", "User", 300000L, null, null, true, Instant.now());
        when(authService.getCurrentUser(USER_ID)).thenReturn(user);
        when(categoryService.listCategories(USER_ID)).thenReturn(List.of());

        var today = LocalDate.now();
        var charge = new RecurringCharge(UUID.randomUUID(), USER_ID, "Netflix", null, 1599L,
            Frequency.MONTHLY, 1, null, null, null, true, null, null,
            LocalDate.of(today.getYear(), today.getMonthValue(), 1), null, Instant.now());
        when(recurringChargeService.listCharges(USER_ID)).thenReturn(List.of(charge));

        when(transactionService.listTransactions(eq(USER_ID), any(), any(), any(), any(), any(), any(), anyInt(), anyInt()))
            .thenReturn(new TransactionService.TransactionPage(List.of(), 0, 1000, 0));

        var result = budgetService.getBudget(USER_ID, today.getMonthValue(), today.getYear());

        assertThat(result.chargesFixes().getFirst().preleve()).isTrue();
    }
}
