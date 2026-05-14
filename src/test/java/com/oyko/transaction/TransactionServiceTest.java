package com.oyko.transaction;

import com.oyko.account.domain.entity.Account;
import com.oyko.account.domain.entity.AccountType;
import com.oyko.account.domain.service.AccountService;
import com.oyko.category.data.repository.CategoryRepository;
import com.oyko.shared.exception.NotFoundException;
import com.oyko.shared.exception.ValidationException;
import com.oyko.transaction.converter.TransactionConverter;
import com.oyko.transaction.data.model.TransactionModel;
import com.oyko.transaction.data.repository.TransactionRepository;
import com.oyko.transaction.domain.entity.TransactionType;
import com.oyko.transaction.domain.service.TransactionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TransactionServiceTest {

    private TransactionRepository transactionRepository;
    private AccountService accountService;
    private CategoryRepository categoryRepository;
    private TransactionService transactionService;

    private static final UUID USER_ID = UUID.randomUUID();
    private static final UUID ACCOUNT_ID = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        transactionRepository = mock(TransactionRepository.class);
        accountService = mock(AccountService.class);
        categoryRepository = mock(CategoryRepository.class);
        transactionService = new TransactionService(
            transactionRepository, new TransactionConverter(), accountService, categoryRepository);

        when(accountService.listAccounts(USER_ID)).thenReturn(List.of(
            new Account(ACCOUNT_ID, USER_ID, "Compte", "BNP", AccountType.CHECKING, null, 100000L, true, true, Instant.now())
        ));
    }

    @Test
    void shouldCreateTransaction() {
        when(transactionRepository.save(any(TransactionModel.class))).thenAnswer(inv -> inv.getArgument(0));

        var tx = transactionService.createTransaction(
            USER_ID, ACCOUNT_ID, -5000L, LocalDate.now(), "Courses", "DEBIT", null, null, null);

        assertThat(tx.amountCents()).isEqualTo(-5000L);
        assertThat(tx.label()).isEqualTo("Courses");
        assertThat(tx.transactionType()).isEqualTo(TransactionType.DEBIT);
    }

    @Test
    void shouldThrowNotFound_whenAccountNotOwned() {
        UUID otherAccount = UUID.randomUUID();

        assertThatThrownBy(() -> transactionService.createTransaction(
                USER_ID, otherAccount, -1000L, LocalDate.now(), "Test", "DEBIT", null, null, null))
            .isInstanceOf(NotFoundException.class)
            .hasMessageContaining("Account not found");
    }

    @Test
    void shouldThrowNotFound_whenCategoryNotExists() {
        UUID fakeCategoryId = UUID.randomUUID();
        when(categoryRepository.existsById(fakeCategoryId)).thenReturn(false);

        assertThatThrownBy(() -> transactionService.createTransaction(
                USER_ID, ACCOUNT_ID, -1000L, LocalDate.now(), "Test", "DEBIT", fakeCategoryId, null, null))
            .isInstanceOf(NotFoundException.class)
            .hasMessageContaining("Category not found");
    }

    @Test
    void shouldListTransactionsWithPagination() {
        var model = new TransactionModel(UUID.randomUUID(), ACCOUNT_ID, -5000L, LocalDate.now(), "Test", "DEBIT");
        when(transactionRepository.findByFilters(any(), any(), any(), any(), any(), any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of(model)));

        var result = transactionService.listTransactions(USER_ID, null, null, null, null, null, null, 20, 0);

        assertThat(result.transactions()).hasSize(1);
        assertThat(result.total()).isEqualTo(1);
    }

    @Test
    void shouldImportWithIdempotence() {
        when(transactionRepository.existsByAccountIdAndExternalId(ACCOUNT_ID, "ext-1")).thenReturn(true);
        when(transactionRepository.existsByAccountIdAndExternalId(ACCOUNT_ID, "ext-2")).thenReturn(false);
        when(transactionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var entries = List.of(
            new TransactionService.ImportEntry("ext-1", -1000L, LocalDate.now(), "Dup", "DEBIT", null, null),
            new TransactionService.ImportEntry("ext-2", -2000L, LocalDate.now(), "New", "DEBIT", null, null)
        );

        var result = transactionService.importTransactions(USER_ID, ACCOUNT_ID, entries);

        assertThat(result.imported()).isEqualTo(1);
        assertThat(result.skipped()).isEqualTo(1);
    }

    @Test
    void shouldSoftDeleteTransaction() {
        var model = new TransactionModel(UUID.randomUUID(), ACCOUNT_ID, -5000L, LocalDate.now(), "Test", "DEBIT");
        when(transactionRepository.findByAccountIdInAndId(List.of(ACCOUNT_ID), model.getId()))
            .thenReturn(Optional.of(model));
        when(transactionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        transactionService.deleteTransaction(USER_ID, model.getId());

        assertThat(model.getDeletedAt()).isNotNull();
        verify(transactionRepository).save(model);
    }

    @Test
    void shouldBulkDelete() {
        var model1 = new TransactionModel(UUID.randomUUID(), ACCOUNT_ID, -1000L, LocalDate.now(), "T1", "DEBIT");
        var model2 = new TransactionModel(UUID.randomUUID(), ACCOUNT_ID, -2000L, LocalDate.now(), "T2", "DEBIT");
        when(transactionRepository.findByAccountIdInAndId(List.of(ACCOUNT_ID), model1.getId()))
            .thenReturn(Optional.of(model1));
        when(transactionRepository.findByAccountIdInAndId(List.of(ACCOUNT_ID), model2.getId()))
            .thenReturn(Optional.of(model2));
        when(transactionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        transactionService.bulkDeleteTransactions(USER_ID, List.of(model1.getId(), model2.getId()));

        assertThat(model1.getDeletedAt()).isNotNull();
        assertThat(model2.getDeletedAt()).isNotNull();
    }

    @Test
    void shouldThrowValidation_whenInvalidType() {
        assertThatThrownBy(() -> transactionService.createTransaction(
                USER_ID, ACCOUNT_ID, -1000L, LocalDate.now(), "Test", "INVALID", null, null, null))
            .isInstanceOf(ValidationException.class);
    }
}
