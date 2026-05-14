package com.oyko.transaction.domain.service;

import com.oyko.account.domain.service.AccountService;
import com.oyko.category.data.repository.CategoryRepository;
import com.oyko.shared.exception.NotFoundException;
import com.oyko.shared.exception.ValidationException;
import com.oyko.transaction.converter.TransactionConverter;
import com.oyko.transaction.data.model.TransactionModel;
import com.oyko.transaction.data.repository.TransactionRepository;
import com.oyko.transaction.domain.entity.Transaction;
import com.oyko.transaction.domain.entity.TransactionType;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final TransactionConverter transactionConverter;
    private final AccountService accountService;
    private final CategoryRepository categoryRepository;

    public TransactionService(TransactionRepository transactionRepository,
                               TransactionConverter transactionConverter,
                               AccountService accountService,
                               CategoryRepository categoryRepository) {
        this.transactionRepository = transactionRepository;
        this.transactionConverter = transactionConverter;
        this.accountService = accountService;
        this.categoryRepository = categoryRepository;
    }

    public record TransactionPage(List<Transaction> transactions, long total, int limit, int offset) {
    }

    @Transactional(readOnly = true)
    public TransactionPage listTransactions(UUID userId, String period,
                                             LocalDate startDate, LocalDate endDate,
                                             UUID categoryId, UUID accountId,
                                             String search, int limit, int offset) {
        var accountIds = getAccountIds(userId, accountId);
        if (accountIds.isEmpty()) {
            return new TransactionPage(List.of(), 0, limit, offset);
        }

        if (period != null && !period.isBlank()) {
            var range = PeriodResolver.resolve(period);
            startDate = range.start();
            endDate = range.end();
        }

        var page = transactionRepository.findByFilters(
            accountIds, categoryId, startDate, endDate, search,
            PageRequest.of(offset / Math.max(limit, 1), Math.max(limit, 1))
        );

        var transactions = page.getContent().stream()
            .map(transactionConverter::toDomain)
            .toList();

        return new TransactionPage(transactions, page.getTotalElements(), limit, offset);
    }

    public Transaction createTransaction(UUID userId, UUID accountId, long amountCents,
                                          LocalDate transactionDate, String label,
                                          String transactionType, UUID categoryId,
                                          String counterpartyName, String notes) {
        verifyAccountOwnership(userId, accountId);

        if (categoryId != null && !categoryRepository.existsById(categoryId)) {
            throw new NotFoundException("CATEGORY_NOT_FOUND", "Category not found");
        }

        TransactionType type = parseTransactionType(transactionType);

        var model = new TransactionModel(
            UUID.randomUUID(), accountId, amountCents, transactionDate, label, type.name()
        );
        model.setCategoryId(categoryId);
        model.setCounterpartyName(counterpartyName);
        model.setNotes(notes);

        transactionRepository.save(model);
        return transactionConverter.toDomain(model);
    }

    public record ImportResult(int imported, int skipped) {
    }

    public ImportResult importTransactions(UUID userId, UUID accountId,
                                            List<ImportEntry> entries) {
        verifyAccountOwnership(userId, accountId);

        if (entries.size() > 1000) {
            throw new ValidationException("TOO_MANY_TRANSACTIONS", "Maximum 1000 transactions per import");
        }

        int imported = 0;
        int skipped = 0;

        for (var entry : entries) {
            if (entry.externalId() != null &&
                transactionRepository.existsByAccountIdAndExternalId(accountId, entry.externalId())) {
                skipped++;
                continue;
            }

            var model = new TransactionModel(
                UUID.randomUUID(), accountId, entry.amountCents(),
                entry.transactionDate(), entry.label(), entry.transactionType()
            );
            model.setExternalId(entry.externalId());
            model.setCategoryId(entry.categoryId());
            model.setCounterpartyName(entry.counterpartyName());
            transactionRepository.save(model);
            imported++;
        }

        return new ImportResult(imported, skipped);
    }

    public record ImportEntry(String externalId, long amountCents, LocalDate transactionDate,
                               String label, String transactionType, UUID categoryId,
                               String counterpartyName) {
    }

    public Transaction updateTransaction(UUID userId, UUID transactionId, UUID categoryId) {
        var accountIds = getAllAccountIds(userId);
        var model = transactionRepository.findByAccountIdInAndId(accountIds, transactionId)
            .orElseThrow(() -> new NotFoundException("TRANSACTION_NOT_FOUND", "Transaction not found"));

        if (categoryId != null && !categoryRepository.existsById(categoryId)) {
            throw new NotFoundException("CATEGORY_NOT_FOUND", "Category not found");
        }

        model.setCategoryId(categoryId);
        model.setUpdatedAt(Instant.now());
        transactionRepository.save(model);
        return transactionConverter.toDomain(model);
    }

    public void deleteTransaction(UUID userId, UUID transactionId) {
        var accountIds = getAllAccountIds(userId);
        var model = transactionRepository.findByAccountIdInAndId(accountIds, transactionId)
            .orElseThrow(() -> new NotFoundException("TRANSACTION_NOT_FOUND", "Transaction not found"));

        model.setDeletedAt(Instant.now());
        model.setUpdatedAt(Instant.now());
        transactionRepository.save(model);
    }

    public void bulkDeleteTransactions(UUID userId, List<UUID> transactionIds) {
        var accountIds = getAllAccountIds(userId);
        for (UUID txId : transactionIds) {
            transactionRepository.findByAccountIdInAndId(accountIds, txId)
                .ifPresent(model -> {
                    model.setDeletedAt(Instant.now());
                    model.setUpdatedAt(Instant.now());
                    transactionRepository.save(model);
                });
        }
    }

    private List<UUID> getAccountIds(UUID userId, UUID specificAccountId) {
        if (specificAccountId != null) {
            verifyAccountOwnership(userId, specificAccountId);
            return List.of(specificAccountId);
        }
        return getAllAccountIds(userId);
    }

    private List<UUID> getAllAccountIds(UUID userId) {
        return accountService.listAccounts(userId).stream()
            .map(a -> a.id())
            .toList();
    }

    private void verifyAccountOwnership(UUID userId, UUID accountId) {
        var accounts = accountService.listAccounts(userId);
        boolean owned = accounts.stream().anyMatch(a -> a.id().equals(accountId));
        if (!owned) {
            throw new NotFoundException("ACCOUNT_NOT_FOUND", "Account not found");
        }
    }

    private TransactionType parseTransactionType(String type) {
        try {
            return TransactionType.valueOf(type.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ValidationException("INVALID_TRANSACTION_TYPE",
                "Type must be one of: DEBIT, CREDIT, TRANSFER, FEE, INTEREST, REFUND, RECURRING, OTHER");
        }
    }
}
