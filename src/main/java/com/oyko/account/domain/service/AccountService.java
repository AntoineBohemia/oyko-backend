package com.oyko.account.domain.service;

import com.oyko.account.converter.AccountConverter;
import com.oyko.account.data.model.AccountModel;
import com.oyko.account.data.repository.AccountRepository;
import com.oyko.account.domain.entity.Account;
import com.oyko.account.domain.entity.AccountType;
import com.oyko.shared.exception.NotFoundException;
import com.oyko.shared.exception.ValidationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class AccountService {

    private final AccountRepository accountRepository;
    private final AccountConverter accountConverter;

    public AccountService(AccountRepository accountRepository, AccountConverter accountConverter) {
        this.accountRepository = accountRepository;
        this.accountConverter = accountConverter;
    }

    @Transactional(readOnly = true)
    public List<Account> listAccounts(UUID userId) {
        return accountRepository.findAllByUserId(userId).stream()
            .map(accountConverter::toDomain)
            .toList();
    }

    public Account createAccount(UUID userId, String name, String bankName,
                                 String accountType, BigDecimal balanceEuros) {
        AccountType type = parseAccountType(accountType);

        var model = new AccountModel(
            UUID.randomUUID(),
            userId,
            name,
            bankName,
            type.name(),
            toCents(balanceEuros)
        );

        accountRepository.save(model);
        return accountConverter.toDomain(model);
    }

    public Account updateAccount(UUID userId, UUID accountId, String name, String bankName,
                                 String accountType, BigDecimal balanceEuros) {
        var model = findOwnedAccount(userId, accountId);

        if (name != null) {
            model.setName(name);
        }
        if (bankName != null) {
            model.setBankName(bankName);
        }
        if (accountType != null) {
            model.setAccountType(parseAccountType(accountType).name());
        }
        if (balanceEuros != null) {
            model.setBalanceCents(toCents(balanceEuros));
        }

        model.setUpdatedAt(Instant.now());
        accountRepository.save(model);
        return accountConverter.toDomain(model);
    }

    public void deleteAccount(UUID userId, UUID accountId) {
        var model = findOwnedAccount(userId, accountId);
        model.setDeletedAt(Instant.now());
        model.setUpdatedAt(Instant.now());
        accountRepository.save(model);
    }

    private AccountModel findOwnedAccount(UUID userId, UUID accountId) {
        return accountRepository.findByIdAndUserId(accountId, userId)
            .orElseThrow(() -> new NotFoundException("ACCOUNT_NOT_FOUND", "Account not found"));
    }

    private AccountType parseAccountType(String frenchType) {
        return switch (frenchType) {
            case "courant" -> AccountType.CHECKING;
            case "epargne" -> AccountType.SAVINGS;
            case "carte_credit" -> AccountType.CREDIT_CARD;
            case "cash" -> AccountType.CASH;
            case "investissement" -> AccountType.INVESTMENT;
            case "pret" -> AccountType.LOAN;
            case "autre" -> AccountType.OTHER;
            default -> throw new ValidationException("INVALID_ACCOUNT_TYPE",
                "Type must be: courant, epargne, carte_credit, cash, investissement, pret, or autre");
        };
    }

    private long toCents(BigDecimal euros) {
        return euros.movePointRight(2).longValueExact();
    }
}
