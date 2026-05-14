package com.oyko.account;

import com.oyko.account.converter.AccountConverter;
import com.oyko.account.data.model.AccountModel;
import com.oyko.account.data.repository.AccountRepository;
import com.oyko.account.domain.entity.AccountType;
import com.oyko.account.domain.service.AccountService;
import com.oyko.shared.exception.NotFoundException;
import com.oyko.shared.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccountServiceTest {

    private AccountRepository accountRepository;
    private AccountService accountService;

    private static final UUID USER_A = UUID.randomUUID();
    private static final UUID USER_B = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        accountRepository = mock(AccountRepository.class);
        accountService = new AccountService(accountRepository, new AccountConverter());
    }

    @Test
    void shouldCreateAccount() {
        when(accountRepository.save(any(AccountModel.class))).thenAnswer(inv -> inv.getArgument(0));

        var account = accountService.createAccount(USER_A, "Compte courant", "BNP", "courant", new BigDecimal("3450.00"));

        assertThat(account.name()).isEqualTo("Compte courant");
        assertThat(account.bankName()).isEqualTo("BNP");
        assertThat(account.accountType()).isEqualTo(AccountType.CHECKING);
        assertThat(account.balanceCents()).isEqualTo(345000L);
        assertThat(account.userId()).isEqualTo(USER_A);
    }

    @Test
    void shouldListAccountsForUser() {
        var model = new AccountModel(UUID.randomUUID(), USER_A, "Livret A", "BNP", "SAVINGS", 1500000L);
        when(accountRepository.findAllByUserId(USER_A)).thenReturn(List.of(model));

        var accounts = accountService.listAccounts(USER_A);

        assertThat(accounts).hasSize(1);
        assertThat(accounts.getFirst().name()).isEqualTo("Livret A");
    }

    @Test
    void shouldThrowNotFound_whenUpdatingOtherUsersAccount() {
        UUID accountId = UUID.randomUUID();
        when(accountRepository.findByIdAndUserId(accountId, USER_A)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.updateAccount(
                USER_A, accountId, "Renamed", null, null, null))
            .isInstanceOf(NotFoundException.class)
            .hasMessageContaining("Account not found");
    }

    @Test
    void shouldThrowNotFound_whenDeletingOtherUsersAccount() {
        UUID accountId = UUID.randomUUID();
        when(accountRepository.findByIdAndUserId(accountId, USER_A)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.deleteAccount(USER_A, accountId))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void shouldSoftDeleteAccount() {
        UUID accountId = UUID.randomUUID();
        var model = new AccountModel(accountId, USER_A, "Test", "BNP", "CHECKING", 0L);
        when(accountRepository.findByIdAndUserId(accountId, USER_A)).thenReturn(Optional.of(model));
        when(accountRepository.save(any(AccountModel.class))).thenAnswer(inv -> inv.getArgument(0));

        accountService.deleteAccount(USER_A, accountId);

        assertThat(model.getDeletedAt()).isNotNull();
        verify(accountRepository).save(model);
    }

    @Test
    void shouldThrowValidation_whenAccountTypeInvalid() {
        assertThatThrownBy(() -> accountService.createAccount(
                USER_A, "Test", "BNP", "invalid_type", BigDecimal.ZERO))
            .isInstanceOf(ValidationException.class)
            .hasMessageContaining("Type must be");
    }

    @Test
    void shouldUpdateAccountPartially() {
        UUID accountId = UUID.randomUUID();
        var model = new AccountModel(accountId, USER_A, "Old Name", "BNP", "CHECKING", 100000L);
        when(accountRepository.findByIdAndUserId(accountId, USER_A)).thenReturn(Optional.of(model));
        when(accountRepository.save(any(AccountModel.class))).thenAnswer(inv -> inv.getArgument(0));

        var updated = accountService.updateAccount(USER_A, accountId, null, null, null, new BigDecimal("3200.50"));

        assertThat(updated.name()).isEqualTo("Old Name");
        assertThat(updated.balanceCents()).isEqualTo(320050L);
    }
}
